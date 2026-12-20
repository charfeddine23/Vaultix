package com.example.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import java.util.Locale

object AlgPosteSmsInboxScanner {

    fun hasSmsPermissions(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun readIncomingSmsMessages(
        context: Context,
        maxRowsToInspect: Int
    ): List<RawAlgPosteSms> {
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val result = mutableListOf<RawAlgPosteSms>()
        val dedup = HashSet<String>()

        fun readUri(uri: android.net.Uri, selection: String?, selectionArgs: Array<String>?) {
            if (result.size >= maxRowsToInspect) return
            try {
                context.contentResolver.query(
                    uri,
                    projection,
                    selection,
                    selectionArgs,
                    "${Telephony.Sms.DATE} DESC"
                )?.use { cursor ->
                    val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                    val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                    val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)

                    var inspected = 0
                    while (cursor.moveToNext() && inspected < maxRowsToInspect && result.size < maxRowsToInspect) {
                        inspected++
                        val sender = if (addrIdx != -1) cursor.getString(addrIdx).orEmpty() else ""
                        val body = if (bodyIdx != -1) cursor.getString(bodyIdx).orEmpty() else ""
                        val dateMillis = if (dateIdx != -1) cursor.getLong(dateIdx) else System.currentTimeMillis()
                        if (body.isBlank()) continue
                        val key = "${sender.trim().lowercase(Locale.US)}|${dateMillis / 1000L}|${body.trim()}"
                        if (dedup.add(key)) {
                            result.add(RawAlgPosteSms(sender, body, dateMillis))
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        readUri(Telephony.Sms.Inbox.CONTENT_URI, null, null)
        if (result.isEmpty()) {
            // Fallback for OEM ROMs where Inbox URI returns empty: query main SMS provider excluding Sent/Draft/Outbox
            readUri(
                Telephony.Sms.CONTENT_URI,
                "${Telephony.Sms.TYPE} NOT IN (2, 3, 4, 5, 6)",
                null
            )
        }
        return result
    }

    fun scanAllRawAlgPosteSms(
        context: Context,
        maxRowsToInspect: Int = 500
    ): List<RawAlgPosteSms> {
        if (!hasSmsPermissions(context)) return emptyList()
        return readIncomingSmsMessages(context, maxRowsToInspect)
            .filter { AlgPosteSmsAnalyzer.isAlgPosteMessage(it.sender, it.body) }
    }

    fun scanInboxWithBalances(
        context: Context,
        maxRowsToInspect: Int = 500,
        minTimestampMillis: Long = 0L,
        applyMinTimestampToSnapshots: Boolean = false
    ): InboxScanResult {
        if (!hasSmsPermissions(context)) {
            return InboxScanResult(emptyList(), emptyList(), emptyList())
        }

        val suggestions = mutableListOf<SmsSuggestionEntry>()
        val snapshots = mutableListOf<SmsBalanceSnapshot>()
        val matchedRawMessages = mutableListOf<RawAlgPosteSms>()
        val rawMessages = readIncomingSmsMessages(context, maxRowsToInspect)

        for (sms in rawMessages) {
            if (!AlgPosteSmsAnalyzer.isAlgPosteMessage(sms.sender, sms.body)) continue
            matchedRawMessages.add(sms)

            val includeSuggestion = minTimestampMillis <= 0L || sms.dateMillis > minTimestampMillis
            if (includeSuggestion) {
                AlgPosteSmsAnalyzer.parseSms(
                    sender = sms.sender,
                    body = sms.body,
                    timestampMillis = sms.dateMillis,
                    allowAnySenderForManualTest = false
                )?.let { suggestions.add(it) }
            }

            val includeSnapshot = !applyMinTimestampToSnapshots ||
                minTimestampMillis <= 0L ||
                sms.dateMillis > minTimestampMillis
            if (includeSnapshot) {
                AlgPosteSmsAnalyzer.parseBalanceSnapshot(
                    sender = sms.sender,
                    body = sms.body,
                    timestampMillis = sms.dateMillis,
                    allowAnySenderForManualTest = false
                )?.let { snapshots.add(it) }
            }
        }

        return InboxScanResult(
            suggestions = suggestions.distinctBy { it.id }.sortedByDescending { it.receivedAtMillis },
            snapshots = snapshots.distinctBy { it.id }.sortedBy { it.timestampMillis },
            rawMessages = matchedRawMessages.sortedBy { it.dateMillis }
        )
    }

    fun scanAllBalanceSnapshots(
        context: Context,
        maxRowsToInspect: Int = 500
    ): List<SmsBalanceSnapshot> {
        if (!hasSmsPermissions(context)) return emptyList()
        val rawMessages = readIncomingSmsMessages(context, maxRowsToInspect)
        val snapshots = mutableListOf<SmsBalanceSnapshot>()
        for (sms in rawMessages) {
            if (!AlgPosteSmsAnalyzer.isAlgPosteMessage(sms.sender, sms.body)) continue
            AlgPosteSmsAnalyzer.parseBalanceSnapshot(
                sender = sms.sender,
                body = sms.body,
                timestampMillis = sms.dateMillis,
                allowAnySenderForManualTest = false
            )?.let { snapshots.add(it) }
        }
        return snapshots.distinctBy { it.id }.sortedBy { it.timestampMillis }
    }
}
