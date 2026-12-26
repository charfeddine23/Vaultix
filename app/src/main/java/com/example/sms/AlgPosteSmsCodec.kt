package com.example.sms

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object AlgPosteSmsCodec {
    private const val MAX_PROCESSED_KEYS = 2000
    private const val MAX_PENDING_ITEMS = 120
    private const val MAX_SNAPSHOT_ITEMS = 200
    private const val MAX_TAX_ITEMS = 120
    private const val MAX_FAILED_ITEMS = 120

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val suggestionListAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, SmsSuggestionEntry::class.java)
        moshi.adapter<List<SmsSuggestionEntry>>(type)
    }

    private val snapshotListAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, SmsBalanceSnapshot::class.java)
        moshi.adapter<List<SmsBalanceSnapshot>>(type)
    }

    private val taxListAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, SmsTaxAnomalyEntry::class.java)
        moshi.adapter<List<SmsTaxAnomalyEntry>>(type)
    }

    private val failedListAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, SmsFailedTransactionEntry::class.java)
        moshi.adapter<List<SmsFailedTransactionEntry>>(type)
    }

    private val stringListAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, String::class.java)
        moshi.adapter<List<String>>(type)
    }

    fun parseSuggestions(json: String): List<SmsSuggestionEntry> {
        if (json.isBlank()) return emptyList()
        return try {
            suggestionListAdapter.fromJson(json)
                ?.filter { it.id.isNotBlank() && it.amount > 0.0 }
                ?.sortedByDescending { it.receivedAtMillis }
                ?.take(MAX_PENDING_ITEMS)
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeSuggestions(list: List<SmsSuggestionEntry>): String {
        return try {
            suggestionListAdapter.toJson(
                list.distinctBy { it.id }
                    .sortedByDescending { it.receivedAtMillis }
                    .take(MAX_PENDING_ITEMS)
            )
        } catch (_: Exception) {
            "[]"
        }
    }

    fun parseBalanceHistory(json: String): List<SmsBalanceSnapshot> {
        if (json.isBlank()) return emptyList()
        return try {
            snapshotListAdapter.fromJson(json)
                ?.filter { it.id.isNotBlank() && it.balance.isFinite() }
                ?.sortedBy { it.timestampMillis }
                ?.takeLast(MAX_SNAPSHOT_ITEMS)
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeBalanceHistory(list: List<SmsBalanceSnapshot>): String {
        return try {
            snapshotListAdapter.toJson(
                list.distinctBy { it.id }
                    .sortedBy { it.timestampMillis }
                    .takeLast(MAX_SNAPSHOT_ITEMS)
            )
        } catch (_: Exception) {
            "[]"
        }
    }

    fun parseTaxAnomalies(json: String): List<SmsTaxAnomalyEntry> {
        if (json.isBlank()) return emptyList()
        return try {
            taxListAdapter.fromJson(json)
                ?.filter {
                    it.id.isNotBlank() &&
                        it.taxAmount > 0.0 &&
                        (it.isRecordedAsExpense || it.taxAmount <= AlgPosteSmsAnalyzer.MAX_CAUGHT_TAX_AMOUNT_DZD)
                }
                ?.sortedByDescending { it.detectedAtMillis }
                ?.take(MAX_TAX_ITEMS)
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeTaxAnomalies(list: List<SmsTaxAnomalyEntry>): String {
        return try {
            taxListAdapter.toJson(
                list.distinctBy { it.id }
                    .sortedByDescending { it.detectedAtMillis }
                    .take(MAX_TAX_ITEMS)
            )
        } catch (_: Exception) {
            "[]"
        }
    }

    fun parseFailedTransactions(json: String): List<SmsFailedTransactionEntry> {
        if (json.isBlank()) return emptyList()
        return try {
            failedListAdapter.fromJson(json)
                ?.filter { it.id.isNotBlank() }
                ?.sortedByDescending { it.recoveredTimestampMillis }
                ?.take(MAX_FAILED_ITEMS)
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeFailedTransactions(list: List<SmsFailedTransactionEntry>): String {
        return try {
            failedListAdapter.toJson(
                list.distinctBy { it.id }
                    .sortedByDescending { it.recoveredTimestampMillis }
                    .take(MAX_FAILED_ITEMS)
            )
        } catch (_: Exception) {
            "[]"
        }
    }

    private const val MAX_PROCESSED_JSON_CHARS = 95_000

    /** Normalizes any suggestion/log key variant down to its single canonical base ID. */
    fun canonicalSmsKey(rawId: String): String =
        rawId.trim()
            .removePrefix("added_log_")
            .removePrefix("bal_op_")
            .trim()

    /** Checks whether a suggestion/message ID is already handled via processed keys or saved transaction sourceSmsId. */
    fun isProcessedKey(
        rawId: String,
        processedKeys: Set<String>,
        addedSourceSmsIds: Set<String> = emptySet()
    ): Boolean {
        val base = canonicalSmsKey(rawId)
        if (base.isEmpty()) return false
        if (base in addedSourceSmsIds) return true
        return rawId in processedKeys ||
            base in processedKeys ||
            "bal_op_$base" in processedKeys ||
            "added_log_$base" in processedKeys
    }

    /** Preserves unique keys as a union, collapsing redundant bal_op_ duplicates while keeping legacy added_log_ badges. */
    fun parseProcessedKeys(json: String): Set<String> {
        if (json.isBlank()) return emptySet()
        return try {
            stringListAdapter.fromJson(json)
                ?.mapNotNull { it.trim().takeIf { k -> k.isNotEmpty() } }
                ?.toSet()
                ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun mergeProcessedKeysJson(firstJson: String, secondJson: String): String {
        val merged = LinkedHashSet<String>()
        parseProcessedKeys(firstJson).forEach { merged.add(it) }
        parseProcessedKeys(secondJson).forEach { merged.add(it) }
        return encodeProcessedKeys(merged)
    }

    fun encodeProcessedKeys(keys: Collection<String>): String {
        return try {
            val normalized = LinkedHashSet<String>()
            for (raw in keys) {
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) continue
                // Keep legacy added_log_ prefix so Balance Log "Added" badges keep working for older records.
                if (trimmed.startsWith("added_log_")) {
                    normalized.add(trimmed)
                } else {
                    val base = canonicalSmsKey(trimmed)
                    if (base.isNotEmpty()) normalized.add(base)
                }
            }
            val capped = normalized.toList().takeLast(MAX_PROCESSED_KEYS)
            var result = stringListAdapter.toJson(capped)
            if (result.length > MAX_PROCESSED_JSON_CHARS) {
                val trimmedList = capped.toMutableList()
                while (trimmedList.isNotEmpty() && result.length > MAX_PROCESSED_JSON_CHARS) {
                    trimmedList.removeAt(0)
                    result = stringListAdapter.toJson(trimmedList)
                }
            }
            result
        } catch (_: Exception) {
            "[]"
        }
    }
}
