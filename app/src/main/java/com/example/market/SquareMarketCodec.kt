package com.example.market

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object SquareMarketCodec {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val snapshotAdapter by lazy {
        moshi.adapter(SquareMarketSnapshot::class.java)
    }

    private val baselineAdapter by lazy {
        moshi.adapter(SquareDailyBaselineState::class.java)
    }

    private val stringSetType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter by lazy { moshi.adapter<List<String>>(stringSetType) }

    val DEFAULT_PINNED_IDS = setOf("XAU_SPOT", "XAU_24K", "XAU_18K", "EUR", "USD")
    const val DEFAULT_PINNED_JSON = "[\"XAU_SPOT\",\"XAU_24K\",\"XAU_18K\",\"EUR\",\"USD\"]"

    fun parsePinnedIds(json: String): Set<String> {
        if (json.isBlank()) return DEFAULT_PINNED_IDS
        return try {
            stringListAdapter.fromJson(json)
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: DEFAULT_PINNED_IDS
        } catch (_: Exception) {
            DEFAULT_PINNED_IDS
        }
    }

    fun encodePinnedIds(ids: Set<String>): String {
        return try {
            stringListAdapter.toJson(ids.toList())
        } catch (_: Exception) {
            DEFAULT_PINNED_JSON
        }
    }

    fun parseEnabledSourceIds(json: String): Set<String> {
        if (json.isBlank()) return SquareMarketCatalog.ALL_SOURCE_IDS
        return try {
            val parsed = stringListAdapter.fromJson(json)
                ?.map { it.trim() }
                ?.filter { it in SquareMarketCatalog.ALL_SOURCE_IDS }
                ?.toSet()
                .orEmpty()
            if (parsed.isEmpty()) SquareMarketCatalog.ALL_SOURCE_IDS else parsed
        } catch (_: Exception) {
            SquareMarketCatalog.ALL_SOURCE_IDS
        }
    }

    fun encodeEnabledSourceIds(ids: Set<String>): String {
        val clean = ids.filter { it in SquareMarketCatalog.ALL_SOURCE_IDS }.toSet()
        if (clean.isEmpty() || clean.size == SquareMarketCatalog.ALL_SOURCE_IDS.size) return ""
        return try {
            stringListAdapter.toJson(clean.toList())
        } catch (_: Exception) {
            ""
        }
    }

    fun encodeSnapshot(snapshot: SquareMarketSnapshot): String {
        return try {
            snapshotAdapter.toJson(snapshot)
        } catch (_: Exception) {
            ""
        }
    }

    fun parseSnapshot(json: String): SquareMarketSnapshot? {
        if (json.isBlank()) return null
        return try {
            val parsed = snapshotAdapter.fromJson(json) ?: return null
            if (parsed.goldKarats.isEmpty() && parsed.currencies.isEmpty()) {
                null
            } else if (parsed.usedGoldKarats.isEmpty() && parsed.goldKarats.isNotEmpty()) {
                parsed.copy(usedGoldKarats = SquareMarketCatalog.deriveUsedGoldKarats(parsed.goldKarats))
            } else {
                parsed
            }
        } catch (_: Exception) {
            null
        }
    }

    fun encodeBaselineState(state: SquareDailyBaselineState): String {
        return try {
            baselineAdapter.toJson(state)
        } catch (_: Exception) {
            ""
        }
    }

    fun parseBaselineState(json: String): SquareDailyBaselineState? {
        if (json.isBlank()) return null
        return try {
            baselineAdapter.fromJson(json)
        } catch (_: Exception) {
            null
        }
    }
}
