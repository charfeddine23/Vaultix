package com.example

import com.example.sms.AlgPosteSmsCodec
import com.example.viewmodel.buildTransactionDedupeKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsDedupUnitTest {

    @Test
    fun canonicalSmsKey_stripsKnownPrefixes() {
        assertEquals("abc123", AlgPosteSmsCodec.canonicalSmsKey("abc123"))
        assertEquals("abc123", AlgPosteSmsCodec.canonicalSmsKey("bal_op_abc123"))
        assertEquals("abc123", AlgPosteSmsCodec.canonicalSmsKey("added_log_abc123"))
        assertEquals("abc123", AlgPosteSmsCodec.canonicalSmsKey("  added_log_bal_op_abc123  "))
    }

    @Test
    fun isProcessedKey_matchesViaSourceSmsIdEvenWhenProcessedKeysEmpty() {
        val addedSourceSmsIds = setOf("deadbeef01234567")
        assertTrue(AlgPosteSmsCodec.isProcessedKey("deadbeef01234567", emptySet(), addedSourceSmsIds))
        assertTrue(AlgPosteSmsCodec.isProcessedKey("bal_op_deadbeef01234567", emptySet(), addedSourceSmsIds))
        assertFalse(AlgPosteSmsCodec.isProcessedKey("other99999999999", emptySet(), addedSourceSmsIds))
    }

    @Test
    fun mergeProcessedKeysJson_unionsTwoDevicesAndPreservesLegacyAddedBadge() {
        val cloudJson = "[\"k1\",\"bal_op_k2\",\"added_log_k3\"]"
        val localJson = "[\"k2\",\"k4\"]"
        val merged = AlgPosteSmsCodec.parseProcessedKeys(
            AlgPosteSmsCodec.mergeProcessedKeysJson(cloudJson, localJson)
        )
        assertTrue("k1" in merged)
        assertTrue("k2" in merged)
        assertTrue("added_log_k3" in merged)
        assertTrue("k4" in merged)
        assertFalse("bal_op_k2" in merged)
    }

    @Test
    fun encodeProcessedKeys_supportsMoreThan125OperationsAndCapsAt2000() {
        val keys = (1..2100).map { "sms_%04d".format(it) }
        val encoded = AlgPosteSmsCodec.encodeProcessedKeys(keys)
        val parsed = AlgPosteSmsCodec.parseProcessedKeys(encoded)
        assertEquals(2000, parsed.size)
        assertFalse("sms_0001" in parsed)
        assertTrue("sms_2100" in parsed)
    }

    @Test
    fun buildTransactionDedupeKey_usesSourceSmsIdWhenPresent() {
        val k1 = buildTransactionDedupeKey("EXPENSE", 500.0, "food", "Old Title", 1000L, "sms_xyz")
        val k2 = buildTransactionDedupeKey("EXPENSE", 500.0, "other", "Edited Title", 2000L, "sms_xyz")
        assertEquals(k1, k2)
    }

    @Test
    fun mergeCloudAndLocalSettings_filtersAlreadyProcessedSuggestionsOnReconnect() {
        val cloud = com.example.data.UserSettings(
            processedSmsKeysJson = "[\"sms_done_1\"]",
            pendingSmsSuggestionsJson = "[]"
        )
        val staleLocalPending = AlgPosteSmsCodec.encodeSuggestions(
            listOf(
                com.example.sms.SmsSuggestionEntry(
                    id = "bal_op_sms_done_1",
                    isExpense = true,
                    amount = 1500.0,
                    suggestedCategory = "other",
                    suggestedTitleEn = "Alg Post Balance Operation",
                    receivedAtMillis = 1000L,
                    rawBody = "test"
                ),
                com.example.sms.SmsSuggestionEntry(
                    id = "sms_new_2",
                    isExpense = false,
                    amount = 3000.0,
                    suggestedCategory = "salary",
                    suggestedTitleEn = "Alg Post Balance Operation",
                    receivedAtMillis = 2000L,
                    rawBody = "test2"
                )
            )
        )
        val local = com.example.data.UserSettings(
            processedSmsKeysJson = "[]",
            pendingSmsSuggestionsJson = staleLocalPending
        )
        val merged = com.example.cloud.CloudPendingSyncCache.mergeCloudAndLocalSettings(
            cloud = cloud,
            localPending = local,
            preferLocalAppearance = false,
            dirtyFields = setOf("pendingSmsSuggestionsJson")
        )
        val remaining = AlgPosteSmsCodec.parseSuggestions(merged.pendingSmsSuggestionsJson)
        assertEquals(1, remaining.size)
        assertEquals("sms_new_2", remaining.first().id)
    }
}
