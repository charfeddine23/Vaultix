package com.example.cloud

import com.example.data.CardHubOrder
import com.example.data.CcpAccountEntry
import com.example.data.HubVaultCodec
import com.example.data.UserSettings
import com.example.data.VaultKeyEntry
import com.example.sms.AlgPosteSmsCodec

/**
 * Pure merging logic for reconciling unsynced offline/local [UserSettings] edits
 * with freshly pulled cloud snapshots.
 */
internal object CloudPendingSyncMerger {

    private fun isDefaultCardHolder(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.isEmpty() || trimmed.equals("CARDHOLDER", ignoreCase = true)
    }

    fun mergeVaultKeysJson(
        cloudJson: String,
        localJson: String,
        deletedIds: Set<String> = emptySet()
    ): String {
        val cloudList = HubVaultCodec.parseVaultKeys(cloudJson).filterNot { it.id in deletedIds }
        val localList = HubVaultCodec.parseVaultKeys(localJson)
        if (localList.isEmpty()) return if (cloudList.isEmpty()) "[]" else HubVaultCodec.encodeVaultKeys(cloudList)
        if (cloudList.isEmpty()) return HubVaultCodec.encodeVaultKeys(localList)

        val mergedById = LinkedHashMap<String, VaultKeyEntry>(cloudList.size + localList.size)
        val seenContent = HashSet<String>(cloudList.size + localList.size)

        fun contentSig(entry: VaultKeyEntry): String =
            "${entry.label.trim().lowercase()}|${entry.username.trim().lowercase()}|${entry.secretValue.trim()}"

        for (entry in cloudList) {
            mergedById[entry.id] = entry
            seenContent.add(contentSig(entry))
        }
        for (entry in localList) {
            val sig = contentSig(entry)
            if (mergedById.containsKey(entry.id)) {
                mergedById[entry.id] = entry
                seenContent.add(sig)
            } else if (seenContent.add(sig)) {
                mergedById[entry.id] = entry
            }
        }
        return HubVaultCodec.encodeVaultKeys(mergedById.values.toList())
    }

    fun mergeCcpAccountsJson(
        cloudJson: String,
        localJson: String,
        deletedIds: Set<String> = emptySet()
    ): String {
        val cloudList = HubVaultCodec.parseCcpAccounts(cloudJson).filterNot { it.id in deletedIds }
        val localList = HubVaultCodec.parseCcpAccounts(localJson)
        if (localList.isEmpty()) return if (cloudList.isEmpty()) "[]" else HubVaultCodec.encodeCcpAccounts(cloudList)
        if (cloudList.isEmpty()) return HubVaultCodec.encodeCcpAccounts(localList)

        val mergedById = LinkedHashMap<String, CcpAccountEntry>(cloudList.size + localList.size)
        val seenContent = HashSet<String>(cloudList.size + localList.size)

        fun contentSig(entry: CcpAccountEntry): String =
            "${entry.holderName.trim().lowercase()}|${entry.ccpNumber.trim()}|${entry.ripFull.trim()}"

        for (entry in cloudList) {
            mergedById[entry.id] = entry
            seenContent.add(contentSig(entry))
        }
        for (entry in localList) {
            val sig = contentSig(entry)
            if (mergedById.containsKey(entry.id)) {
                mergedById[entry.id] = entry
                seenContent.add(sig)
            } else if (seenContent.add(sig) && mergedById.size < HubVaultCodec.MAX_CCP_PROFILES) {
                mergedById[entry.id] = entry
            }
        }
        return HubVaultCodec.encodeCcpAccounts(mergedById.values.toList())
    }

    fun mergeCloudAndLocalSettings(
        cloud: UserSettings,
        localPending: UserSettings,
        preferLocalAppearance: Boolean = false,
        dirtyFields: Set<String> = emptySet(),
        deletedVaultKeyIds: Set<String> = emptySet(),
        deletedCcpIds: Set<String> = emptySet()
    ): UserSettings {
        val mergedClassicHolder = if ("classicCardHolderName" in dirtyFields || !isDefaultCardHolder(localPending.classicCardHolderName)) {
            localPending.classicCardHolderName
        } else {
            cloud.classicCardHolderName
        }
        val mergedVisaHolder = if ("visaCardHolderName" in dirtyFields || !isDefaultCardHolder(localPending.visaCardHolderName)) {
            localPending.visaCardHolderName
        } else {
            cloud.visaCardHolderName
        }
        val mergedThirdHolder = if ("thirdCardHolderName" in dirtyFields || !isDefaultCardHolder(localPending.thirdCardHolderName)) {
            localPending.thirdCardHolderName
        } else {
            cloud.thirdCardHolderName
        }

        val mergedVaultKeys = mergeVaultKeysJson(
            cloudJson = cloud.vaultKeysJson,
            localJson = localPending.vaultKeysJson,
            deletedIds = deletedVaultKeyIds
        )
        val mergedCcpAccounts = mergeCcpAccountsJson(
            cloudJson = cloud.ccpAccountsJson,
            localJson = localPending.ccpAccountsJson,
            deletedIds = deletedCcpIds
        )

        val defaultPrefs = UserSettings()
        fun pickString(fieldKey: String, cloudVal: String, localVal: String, defaultVal: String): String =
            if (preferLocalAppearance || fieldKey in dirtyFields || (localVal.isNotBlank() && localVal != defaultVal)) localVal else cloudVal
        fun pickBool(fieldKey: String, cloudVal: Boolean, localVal: Boolean, defaultVal: Boolean): Boolean =
            if (preferLocalAppearance || fieldKey in dirtyFields || localVal != defaultVal) localVal else cloudVal
        fun pickFloat(fieldKey: String, cloudVal: Float, localVal: Float, defaultVal: Float): Float =
            if (preferLocalAppearance || fieldKey in dirtyFields || kotlin.math.abs(localVal - defaultVal) > 0.0001f) localVal else cloudVal
        fun pickNonAppearanceString(fieldKey: String, cloudVal: String, localVal: String, fallbackBlank: Boolean = true): String =
            when {
                fieldKey in dirtyFields -> localVal
                fallbackBlank -> localVal.ifBlank { cloudVal }
                else -> cloudVal
            }

        return cloud.copy(
            hasLocalAccount = true,
            firstName = pickNonAppearanceString("firstName", cloud.firstName, localPending.firstName),
            lastName = pickNonAppearanceString("lastName", cloud.lastName, localPending.lastName),
            localUsername = pickNonAppearanceString("localUsername", cloud.localUsername, localPending.localUsername),
            localWilayaCode = pickNonAppearanceString("localWilayaCode", cloud.localWilayaCode, localPending.localWilayaCode),
            localWilayaName = pickNonAppearanceString("localWilayaName", cloud.localWilayaName, localPending.localWilayaName),
            localCommuneName = pickNonAppearanceString("localCommuneName", cloud.localCommuneName, localPending.localCommuneName),
            profileAvatarPath = pickNonAppearanceString("profileAvatarPath", cloud.profileAvatarPath, localPending.profileAvatarPath),
            classicCardBankStyle = if ("classicCardBankStyle" in dirtyFields || localPending.classicCardBankStyle != defaultPrefs.classicCardBankStyle || cloud.classicCardBankStyle.isBlank()) {
                localPending.classicCardBankStyle
            } else {
                cloud.classicCardBankStyle
            },
            classicCardHolderName = mergedClassicHolder,
            classicCardNumber = pickNonAppearanceString("classicCardNumber", cloud.classicCardNumber, localPending.classicCardNumber),
            classicCardExpiry = if ("classicCardExpiry" in dirtyFields || (localPending.classicCardExpiry.isNotBlank() && (localPending.classicCardExpiry != defaultPrefs.classicCardExpiry || cloud.classicCardExpiry.isBlank()))) {
                localPending.classicCardExpiry
            } else {
                cloud.classicCardExpiry
            },
            classicCardCvc = pickNonAppearanceString("classicCardCvc", cloud.classicCardCvc, localPending.classicCardCvc),
            visaCardProvider = if ("visaCardProvider" in dirtyFields || localPending.visaCardProvider != defaultPrefs.visaCardProvider || cloud.visaCardProvider.isBlank()) {
                localPending.visaCardProvider
            } else {
                cloud.visaCardProvider
            },
            visaCardHolderName = mergedVisaHolder,
            visaCardNumber = pickNonAppearanceString("visaCardNumber", cloud.visaCardNumber, localPending.visaCardNumber),
            visaCardExpiry = if ("visaCardExpiry" in dirtyFields || (localPending.visaCardExpiry.isNotBlank() && (localPending.visaCardExpiry != defaultPrefs.visaCardExpiry || cloud.visaCardExpiry.isBlank()))) {
                localPending.visaCardExpiry
            } else {
                cloud.visaCardExpiry
            },
            visaCardCvc = pickNonAppearanceString("visaCardCvc", cloud.visaCardCvc, localPending.visaCardCvc),
            visaCardBalance = if ("visaCardBalance" in dirtyFields || (cloud.visaCardBalance == 0.0 && localPending.visaCardBalance > 0.0)) {
                localPending.visaCardBalance
            } else {
                cloud.visaCardBalance
            },
            thirdCardEnabled = if ("thirdCardEnabled" in dirtyFields) localPending.thirdCardEnabled else (cloud.thirdCardEnabled || localPending.thirdCardEnabled),
            thirdCardProvider = if ("thirdCardProvider" in dirtyFields || localPending.thirdCardProvider != defaultPrefs.thirdCardProvider || cloud.thirdCardProvider.isBlank()) {
                localPending.thirdCardProvider
            } else {
                cloud.thirdCardProvider
            },
            thirdCardHolderName = mergedThirdHolder,
            thirdCardNumber = pickNonAppearanceString("thirdCardNumber", cloud.thirdCardNumber, localPending.thirdCardNumber),
            thirdCardExpiry = if ("thirdCardExpiry" in dirtyFields || (localPending.thirdCardExpiry.isNotBlank() && (localPending.thirdCardExpiry != defaultPrefs.thirdCardExpiry || cloud.thirdCardExpiry.isBlank()))) {
                localPending.thirdCardExpiry
            } else {
                cloud.thirdCardExpiry
            },
            thirdCardCvc = pickNonAppearanceString("thirdCardCvc", cloud.thirdCardCvc, localPending.thirdCardCvc),
            thirdCardBalance = if ("thirdCardBalance" in dirtyFields || (cloud.thirdCardBalance == 0.0 && localPending.thirdCardBalance > 0.0)) {
                localPending.thirdCardBalance
            } else {
                cloud.thirdCardBalance
            },
            cardHubOrderJson = if ("cardHubOrderJson" in dirtyFields || (localPending.cardHubOrderJson.isNotBlank() && localPending.cardHubOrderJson != CardHubOrder.DEFAULT_JSON)) {
                localPending.cardHubOrderJson
            } else {
                cloud.cardHubOrderJson
            },
            vaultKeysJson = mergedVaultKeys,
            ccpAccountsJson = mergedCcpAccounts,
            salaryAmount = if ("salaryAmount" in dirtyFields || (localPending.salaryAmount != defaultPrefs.salaryAmount && cloud.salaryAmount == defaultPrefs.salaryAmount)) {
                localPending.salaryAmount
            } else {
                cloud.salaryAmount
            },
            salaryPayday = if ("salaryPayday" in dirtyFields || (localPending.salaryPayday != defaultPrefs.salaryPayday && cloud.salaryPayday == defaultPrefs.salaryPayday)) {
                localPending.salaryPayday
            } else {
                cloud.salaryPayday
            },
            salaryEmployer = if ("salaryEmployer" in dirtyFields || (localPending.salaryEmployer.isNotBlank() && localPending.salaryEmployer != defaultPrefs.salaryEmployer && cloud.salaryEmployer == defaultPrefs.salaryEmployer)) {
                localPending.salaryEmployer
            } else {
                cloud.salaryEmployer
            },
            salaryAutoCredit = if ("salaryAutoCredit" in dirtyFields || localPending.salaryAutoCredit != defaultPrefs.salaryAutoCredit) {
                localPending.salaryAutoCredit
            } else {
                cloud.salaryAutoCredit
            },
            lastCreditedMonthYear = if ("lastCreditedMonthYear" in dirtyFields) {
                localPending.lastCreditedMonthYear
            } else {
                localPending.lastCreditedMonthYear.ifBlank { cloud.lastCreditedMonthYear }
            },
            biometricEnabled = if ("biometricEnabled" in dirtyFields || localPending.biometricEnabled != defaultPrefs.biometricEnabled) {
                localPending.biometricEnabled
            } else {
                cloud.biometricEnabled
            },
            autoLockTimeoutSeconds = if ("autoLockTimeoutSeconds" in dirtyFields || (localPending.autoLockTimeoutSeconds != defaultPrefs.autoLockTimeoutSeconds && cloud.autoLockTimeoutSeconds == defaultPrefs.autoLockTimeoutSeconds)) {
                localPending.autoLockTimeoutSeconds
            } else {
                cloud.autoLockTimeoutSeconds
            },
            lastBackupTimestamp = if ("lastBackupTimestamp" in dirtyFields) {
                localPending.lastBackupTimestamp
            } else {
                maxOf(cloud.lastBackupTimestamp, localPending.lastBackupTimestamp)
            },
            savingsWalletBalance = if ("savingsWalletBalance" in dirtyFields) {
                localPending.savingsWalletBalance
            } else {
                cloud.savingsWalletBalance
            },
            savingsExternalBalance = if ("savingsExternalBalance" in dirtyFields) {
                localPending.savingsExternalBalance
            } else {
                cloud.savingsExternalBalance
            },
            savingsGoalAmount = if ("savingsGoalAmount" in dirtyFields) {
                localPending.savingsGoalAmount
            } else {
                cloud.savingsGoalAmount
            },
            savingsHistoryJson = if ("savingsHistoryJson" in dirtyFields) {
                localPending.savingsHistoryJson
            } else {
                cloud.savingsHistoryJson
            },
            includeAssetsInSavingsTotal = if ("includeAssetsInSavingsTotal" in dirtyFields || localPending.includeAssetsInSavingsTotal != defaultPrefs.includeAssetsInSavingsTotal) {
                localPending.includeAssetsInSavingsTotal
            } else {
                cloud.includeAssetsInSavingsTotal
            },
            goldAssetHoldingsJson = if ("goldAssetHoldingsJson" in dirtyFields) {
                localPending.goldAssetHoldingsJson
            } else {
                cloud.goldAssetHoldingsJson
            },
            binanceHoldingsJson = if ("binanceHoldingsJson" in dirtyFields) {
                localPending.binanceHoldingsJson
            } else {
                cloud.binanceHoldingsJson
            },
            binancePricesJson = if ("binancePricesJson" in dirtyFields || (cloud.binancePricesJson == "[]" && localPending.binancePricesJson != "[]")) {
                localPending.binancePricesJson
            } else {
                cloud.binancePricesJson
            },
            binanceLastPriceSyncMillis = if ("binanceLastPriceSyncMillis" in dirtyFields) {
                localPending.binanceLastPriceSyncMillis
            } else {
                maxOf(cloud.binanceLastPriceSyncMillis, localPending.binanceLastPriceSyncMillis)
            },
            squareMarketSnapshotJson = if ("squareMarketSnapshotJson" in dirtyFields || (cloud.squareMarketSnapshotJson.isBlank() && localPending.squareMarketSnapshotJson.isNotBlank())) {
                localPending.squareMarketSnapshotJson
            } else {
                cloud.squareMarketSnapshotJson
            },
            squareLastPriceSyncMillis = if ("squareLastPriceSyncMillis" in dirtyFields) {
                localPending.squareLastPriceSyncMillis
            } else {
                maxOf(cloud.squareLastPriceSyncMillis, localPending.squareLastPriceSyncMillis)
            },
            squareDailyBaselineJson = if ("squareDailyBaselineJson" in dirtyFields || (cloud.squareDailyBaselineJson.isBlank() && localPending.squareDailyBaselineJson.isNotBlank())) {
                localPending.squareDailyBaselineJson
            } else {
                cloud.squareDailyBaselineJson
            },
            squarePinnedIdsJson = if ("squarePinnedIdsJson" in dirtyFields || (localPending.squarePinnedIdsJson != defaultPrefs.squarePinnedIdsJson && cloud.squarePinnedIdsJson == defaultPrefs.squarePinnedIdsJson)) {
                localPending.squarePinnedIdsJson
            } else {
                cloud.squarePinnedIdsJson
            },
            squareSyncIntervalMinutes = if ("squareSyncIntervalMinutes" in dirtyFields || (localPending.squareSyncIntervalMinutes != defaultPrefs.squareSyncIntervalMinutes && cloud.squareSyncIntervalMinutes == defaultPrefs.squareSyncIntervalMinutes)) {
                localPending.squareSyncIntervalMinutes
            } else {
                cloud.squareSyncIntervalMinutes
            },
            squareEnabledSourceIdsJson = if ("squareEnabledSourceIdsJson" in dirtyFields || (localPending.squareEnabledSourceIdsJson.isNotBlank() && cloud.squareEnabledSourceIdsJson.isBlank())) {
                localPending.squareEnabledSourceIdsJson
            } else {
                cloud.squareEnabledSourceIdsJson
            },
            baridiMobSmsSyncEnabled = if ("baridiMobSmsSyncEnabled" in dirtyFields || (localPending.baridiMobSmsSyncEnabled != defaultPrefs.baridiMobSmsSyncEnabled && cloud.baridiMobSmsSyncEnabled == defaultPrefs.baridiMobSmsSyncEnabled)) {
                localPending.baridiMobSmsSyncEnabled
            } else {
                cloud.baridiMobSmsSyncEnabled
            },
            pendingSmsSuggestionsJson = run {
                val explicitFreshReset = "smsSyncBaselineTimestampMillis" in dirtyFields &&
                    localPending.smsSyncBaselineTimestampMillis > cloud.smsSyncBaselineTimestampMillis &&
                    localPending.processedSmsKeysJson.trim() in setOf("", "[]")
                val rawPendingJson = if ("pendingSmsSuggestionsJson" in dirtyFields || (cloud.pendingSmsSuggestionsJson == "[]" && localPending.pendingSmsSuggestionsJson != "[]")) {
                    localPending.pendingSmsSuggestionsJson
                } else {
                    cloud.pendingSmsSuggestionsJson
                }
                if (explicitFreshReset || rawPendingJson.isBlank() || rawPendingJson == "[]") {
                    rawPendingJson.ifBlank { "[]" }
                } else {
                    val mergedProcessedJson = AlgPosteSmsCodec.mergeProcessedKeysJson(
                        cloud.processedSmsKeysJson,
                        localPending.processedSmsKeysJson
                    )
                    val processedSet = AlgPosteSmsCodec.parseProcessedKeys(mergedProcessedJson)
                    val parsedSuggestions = AlgPosteSmsCodec.parseSuggestions(rawPendingJson)
                    val remaining = parsedSuggestions.filterNot {
                        AlgPosteSmsCodec.isProcessedKey(it.id, processedSet)
                    }
                    if (remaining.size == parsedSuggestions.size) {
                        rawPendingJson
                    } else {
                        AlgPosteSmsCodec.encodeSuggestions(remaining)
                    }
                }
            },
            processedSmsKeysJson = run {
                val explicitFreshReset = "smsSyncBaselineTimestampMillis" in dirtyFields &&
                    localPending.smsSyncBaselineTimestampMillis > cloud.smsSyncBaselineTimestampMillis &&
                    localPending.processedSmsKeysJson.trim() in setOf("", "[]")
                if (explicitFreshReset) {
                    "[]"
                } else {
                    AlgPosteSmsCodec.mergeProcessedKeysJson(
                        cloud.processedSmsKeysJson,
                        localPending.processedSmsKeysJson
                    )
                }
            },
            smsSyncBaselineTimestampMillis = if ("smsSyncBaselineTimestampMillis" in dirtyFields) {
                localPending.smsSyncBaselineTimestampMillis
            } else {
                maxOf(cloud.smsSyncBaselineTimestampMillis, localPending.smsSyncBaselineTimestampMillis)
            },
            latestSmsBalanceAmount = run {
                val cloudHasBalance = cloud.latestSmsBalanceUpdatedAt > 0L || cloud.latestSmsBalanceAmount >= 0.0
                val localHasBalance = localPending.latestSmsBalanceUpdatedAt > 0L || localPending.latestSmsBalanceAmount >= 0.0
                if ("latestSmsBalanceAmount" in dirtyFields || (!cloudHasBalance && localHasBalance)) {
                    localPending.latestSmsBalanceAmount
                } else {
                    cloud.latestSmsBalanceAmount
                }
            },
            latestSmsBalanceUpdatedAt = if ("latestSmsBalanceUpdatedAt" in dirtyFields) {
                localPending.latestSmsBalanceUpdatedAt
            } else {
                maxOf(cloud.latestSmsBalanceUpdatedAt, localPending.latestSmsBalanceUpdatedAt)
            },
            latestSmsBalanceRawSnippet = if ("latestSmsBalanceRawSnippet" in dirtyFields) {
                localPending.latestSmsBalanceRawSnippet
            } else {
                localPending.latestSmsBalanceRawSnippet.ifBlank { cloud.latestSmsBalanceRawSnippet }
            },
            smsBalanceHistoryJson = if ("smsBalanceHistoryJson" in dirtyFields || (cloud.smsBalanceHistoryJson == "[]" && localPending.smsBalanceHistoryJson != "[]")) {
                localPending.smsBalanceHistoryJson
            } else {
                cloud.smsBalanceHistoryJson
            },
            detectedSmsTaxesJson = if ("detectedSmsTaxesJson" in dirtyFields || (cloud.detectedSmsTaxesJson == "[]" && localPending.detectedSmsTaxesJson != "[]")) {
                localPending.detectedSmsTaxesJson
            } else {
                cloud.detectedSmsTaxesJson
            },
            detectedFailedSmsTransactionsJson = if ("detectedFailedSmsTransactionsJson" in dirtyFields || (cloud.detectedFailedSmsTransactionsJson == "[]" && localPending.detectedFailedSmsTransactionsJson != "[]")) {
                localPending.detectedFailedSmsTransactionsJson
            } else {
                cloud.detectedFailedSmsTransactionsJson
            },
            dismissedFailedSmsIdsJson = if ("dismissedFailedSmsIdsJson" in dirtyFields || (cloud.dismissedFailedSmsIdsJson == "[]" && localPending.dismissedFailedSmsIdsJson != "[]")) {
                localPending.dismissedFailedSmsIdsJson
            } else {
                cloud.dismissedFailedSmsIdsJson
            },
            autoAddTaxesEnabled = if ("autoAddTaxesEnabled" in dirtyFields || localPending.autoAddTaxesEnabled != defaultPrefs.autoAddTaxesEnabled) {
                localPending.autoAddTaxesEnabled
            } else {
                cloud.autoAddTaxesEnabled
            },
            autoAddTaxesBaselineMillis = if ("autoAddTaxesBaselineMillis" in dirtyFields) {
                localPending.autoAddTaxesBaselineMillis
            } else {
                maxOf(cloud.autoAddTaxesBaselineMillis, localPending.autoAddTaxesBaselineMillis)
            },
            hasCompletedPermissionsOnboarding = if ("hasCompletedPermissionsOnboarding" in dirtyFields) {
                localPending.hasCompletedPermissionsOnboarding
            } else {
                cloud.hasCompletedPermissionsOnboarding || localPending.hasCompletedPermissionsOnboarding
            },
            language = pickString("language", cloud.language, localPending.language, defaultPrefs.language),
            themeMode = pickString("themeMode", cloud.themeMode, localPending.themeMode, defaultPrefs.themeMode),
            designStyle = pickString("designStyle", cloud.designStyle, localPending.designStyle, defaultPrefs.designStyle),
            stealthMode = pickBool("stealthMode", cloud.stealthMode, localPending.stealthMode, defaultPrefs.stealthMode),
            breathingGlowEnabled = pickBool("breathingGlowEnabled", cloud.breathingGlowEnabled, localPending.breathingGlowEnabled, defaultPrefs.breathingGlowEnabled),
            screenshotProtectionEnabled = pickBool("screenshotProtectionEnabled", cloud.screenshotProtectionEnabled, localPending.screenshotProtectionEnabled, defaultPrefs.screenshotProtectionEnabled),
            amoledBlackEnabled = pickBool("amoledBlackEnabled", cloud.amoledBlackEnabled, localPending.amoledBlackEnabled, defaultPrefs.amoledBlackEnabled),
            glassIntensity = pickString("glassIntensity", cloud.glassIntensity, localPending.glassIntensity, defaultPrefs.glassIntensity),
            cornerStyle = pickString("cornerStyle", cloud.cornerStyle, localPending.cornerStyle, defaultPrefs.cornerStyle),
            fontStylePreference = pickString("fontStylePreference", cloud.fontStylePreference, localPending.fontStylePreference, defaultPrefs.fontStylePreference),
            tabularNumbersEnabled = pickBool("tabularNumbersEnabled", cloud.tabularNumbersEnabled, localPending.tabularNumbersEnabled, defaultPrefs.tabularNumbersEnabled),
            layoutDensity = pickString("layoutDensity", cloud.layoutDensity, localPending.layoutDensity, defaultPrefs.layoutDensity),
            reduceMotionEnabled = pickBool("reduceMotionEnabled", cloud.reduceMotionEnabled, localPending.reduceMotionEnabled, defaultPrefs.reduceMotionEnabled),
            powerSavingModeEnabled = pickBool("powerSavingModeEnabled", cloud.powerSavingModeEnabled, localPending.powerSavingModeEnabled, defaultPrefs.powerSavingModeEnabled),
            hapticFeedbackEnabled = pickBool("hapticFeedbackEnabled", cloud.hapticFeedbackEnabled, localPending.hapticFeedbackEnabled, defaultPrefs.hapticFeedbackEnabled),
            stealthOnLaunch = pickBool("stealthOnLaunch", cloud.stealthOnLaunch, localPending.stealthOnLaunch, defaultPrefs.stealthOnLaunch),
            liquidGlassLabEnabled = pickBool("liquidGlassLabEnabled", cloud.liquidGlassLabEnabled, localPending.liquidGlassLabEnabled, defaultPrefs.liquidGlassLabEnabled),
            liquidGlassCornerRadiusDp = pickFloat("liquidGlassCornerRadiusDp", cloud.liquidGlassCornerRadiusDp, localPending.liquidGlassCornerRadiusDp, defaultPrefs.liquidGlassCornerRadiusDp),
            liquidGlassBlurRadiusDp = pickFloat("liquidGlassBlurRadiusDp", cloud.liquidGlassBlurRadiusDp, localPending.liquidGlassBlurRadiusDp, defaultPrefs.liquidGlassBlurRadiusDp),
            liquidGlassRefractionStrength = pickFloat("liquidGlassRefractionStrength", cloud.liquidGlassRefractionStrength, localPending.liquidGlassRefractionStrength, defaultPrefs.liquidGlassRefractionStrength),
            liquidGlassEdgeFalloff = pickFloat("liquidGlassEdgeFalloff", cloud.liquidGlassEdgeFalloff, localPending.liquidGlassEdgeFalloff, defaultPrefs.liquidGlassEdgeFalloff),
            liquidGlassLensZoom = pickFloat("liquidGlassLensZoom", cloud.liquidGlassLensZoom, localPending.liquidGlassLensZoom, defaultPrefs.liquidGlassLensZoom),
            liquidGlassRefractionCurve = pickFloat("liquidGlassRefractionCurve", cloud.liquidGlassRefractionCurve, localPending.liquidGlassRefractionCurve, defaultPrefs.liquidGlassRefractionCurve),
            liquidGlassChromaticDispersion = pickFloat("liquidGlassChromaticDispersion", cloud.liquidGlassChromaticDispersion, localPending.liquidGlassChromaticDispersion, defaultPrefs.liquidGlassChromaticDispersion),
            liquidGlassSpecularStrength = pickFloat("liquidGlassSpecularStrength", cloud.liquidGlassSpecularStrength, localPending.liquidGlassSpecularStrength, defaultPrefs.liquidGlassSpecularStrength),
            liquidGlassTintAlpha = pickFloat("liquidGlassTintAlpha", cloud.liquidGlassTintAlpha, localPending.liquidGlassTintAlpha, defaultPrefs.liquidGlassTintAlpha),
            liquidGlassAccentGlowAlpha = pickFloat("liquidGlassAccentGlowAlpha", cloud.liquidGlassAccentGlowAlpha, localPending.liquidGlassAccentGlowAlpha, defaultPrefs.liquidGlassAccentGlowAlpha)
        )
    }
}
