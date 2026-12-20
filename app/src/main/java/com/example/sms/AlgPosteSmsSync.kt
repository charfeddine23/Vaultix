package com.example.sms

import com.example.data.ArchivedAlgPosteSmsEntity
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object AlgPosteSmsAnalyzer {

    /**
     * Caught Tax ignores any balance discrepancy or explicit fee above 1,000 DZD,
     * since larger jumps indicate unlogged transfers/withdrawals or missing SMS rather than taxes.
     */
    const val MAX_CAUGHT_TAX_AMOUNT_DZD = 1000.0

    fun computeAnnualTaxesSummary(
        taxes: List<SmsTaxAnomalyEntry>,
        referenceNowMillis: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): AnnualSmsTaxesSummary {
        val cal = java.util.Calendar.getInstance(timeZone).apply {
            timeInMillis = referenceNowMillis
        }
        val currentYear = cal.get(java.util.Calendar.YEAR)
        val startCal = java.util.Calendar.getInstance(timeZone).apply {
            clear()
            set(currentYear, java.util.Calendar.JANUARY, 1, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val endCal = java.util.Calendar.getInstance(timeZone).apply {
            clear()
            set(currentYear + 1, java.util.Calendar.JANUARY, 1, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val yearStartMillis = startCal.timeInMillis
        val nextYearStartMillis = endCal.timeInMillis

        val yearEntries = taxes.filter { entry ->
            entry.taxAmount > 0.0 &&
                entry.detectedAtMillis >= yearStartMillis &&
                entry.detectedAtMillis < nextYearStartMillis
        }
        val total = yearEntries.sumOf { it.taxAmount }
        val recorded = yearEntries.filter { it.isRecordedAsExpense }.sumOf { it.taxAmount }
        val unrecorded = (total - recorded).coerceAtLeast(0.0)

        return AnnualSmsTaxesSummary(
            year = currentYear,
            referenceStartDateLabel = "1.1.$currentYear",
            yearStartMillis = yearStartMillis,
            totalYearTaxesDzd = (total * 100.0).roundToLong() / 100.0,
            yearTaxCount = yearEntries.size,
            recordedYearTaxesDzd = (recorded * 100.0).roundToLong() / 100.0,
            unrecordedYearTaxesDzd = (unrecorded * 100.0).roundToLong() / 100.0
        )
    }

    private val debitKeywords = listOf(
        "retrait", "retire", "retiré", "retirer", "gab", "dab",
        "débit", "debit", "débité", "debite",
        "prélevé", "preleve", "prélèvement", "prelevement",
        "paiement", "payement", "e-paiement", "epaiement", "tpe", "achat",
        "virement emis", "virement émis", "virement effectue", "virement effectué",
        "transfert effectue", "transfert effectué", "transfert envoye", "transfert envoyé",
        "transfert sortant", "émis", "emis", "envoyé", "envoye",
        "frais", "commission", "facture", "cotisation", "taxe", "taxes", "timbre", "agios", "redevance",
        "recharge", "flexy", "baridipay", "mobipost",
        "withdrawn", "withdrawal", "debited", "payment", "purchase", "deducted", "sent to",
        "سحب", "مسحوب", "سحبت", "تم سحب", "خصم", "تم خصم", "حسم", "اقتطاع", "تم اقتطاع",
        "دفع", "تم دفع", "تسديد", "سداد", "شراء", "صرف", "تحويل صادر", "تحويل إلى", "تحويل الى",
        "إرسال", "ارسال", "فاتورة", "ضريبة", "ضرائب", "رسوم", "رسم", "عمولة", "شحن", "تعبئة", "فليكسي"
    )

    private val outgoingTransferPhrases = listOf(
        "vers le compte", "vers rip", "vers ccp", "vers compte", "vers carte",
        "من حسابكم إلى", "من حسابك إلى", "من حسابكم الى", "من حسابك الى"
    )

    private val versWordRegex = Regex("""\bvers\b""", RegexOption.IGNORE_CASE)
    private val arabicOutgoingTransferRegex = Regex(
        """(?:تم\s+)?تحويل[^\r\n]{0,60}(?:إلى|الى|لحساب)(?!\s*(?:حسابك|حسابكم))"""
    )
    private val frenchOutgoingTransferRegex = Regex(
        """\b(?:virement|transfert|transfer)\b[^\r\n]{0,60}\b(?:vers|to)\b(?!\s*votre)"""
    )

    private val creditKeywords = listOf(
        "crédit", "credit", "crédité", "credite", "credited",
        "versement", "alimentation", "alimenté", "alimente",
        "virement reçu", "virement recu", "transfert reçu", "transfert recu",
        "reçu", "recu", "received", "incoming", "en votre faveur", "vers votre compte",
        "salaire", "paie", "salary", "pension", "allocation", "bourse",
        "dépôt", "depot", "deposit", "deposited",
        "remboursement", "refund", "virement entrant", "transfert entrant",
        "bonification", "encaissement", "top up", "top-up",
        "إيداع", "ايداع", "تم إيداع", "تم ايداع", "تحويل وارد", "وارد",
        "استلام", "تم استلام", "راتب", "أجرة", "منحة", "معاش", "تقاعد", "مستحقات",
        "إضافة", "تمت إضافة", "تمت اضافة", "رصيد مضاف", "مبلغ مضاف",
        "دخول رصيد", "دخول", "إلى حسابكم", "الى حسابكم", "إلى حسابك", "الى حسابك",
        "في حسابكم", "في حسابك",
        "استرجاع", "تعويض", "تغذية الحساب", "صب"
    )

    private val explicitFeeKeywords = listOf(
        "frais", "taxe", "taxes", "commission", "timbre", "tva", "agios",
        "cotisation", "redevance", "prelevement fiscal", "prélèvement fiscal",
        "ضريبة", "الضريبة", "ضرائب", "رسم", "رسوم", "عمولة", "اقتطاع", "طابع", "مصاريف بنكية"
    )

    internal val explicitFailureKeywords = listOf(
        "echoue", "échoué", "echouee", "échouée", "echec", "échec",
        "non abouti", "non aboutie", "refuse", "refusé", "refusee", "refusée",
        "rejet", "rejete", "rejeté", "rejetee", "rejetée",
        "failed", "declined", "unsuccessful", "rejected",
        "فشل", "فشلت", "فاشل", "فاشلة", "مرفوض", "مرفوضة", "رفض",
        "لم تتم", "غير مكتمل", "غير مكتملة", "تعذر"
    )

    internal val strongReversalKeywords = listOf(
        "annulation", "annule", "annulé", "annulee", "annulée",
        "extourne", "extourné", "restitution", "restitue", "restitué",
        "rejet", "rejete", "rejeté", "rejetee", "rejetée",
        "reversed", "reversal", "cancelled", "canceled", "chargeback",
        "إلغاء", "الغاء", "ملغاة", "ملغى", "ملغي", "رجوع", "إرجاع", "ارجاع"
    )

    internal val softRefundKeywords = listOf(
        "remboursement", "rembourse", "remboursé", "remboursee", "remboursée",
        "refund", "refunded", "استرجاع", "تم استرجاع", "تعويض"
    )

    private val balanceContextMarkers = listOf(
        "nouveau solde", "solde disponible", "solde actuel", "solde comptable",
        "solde courant", "solde ccp", "solde final", "solde restant",
        "n.solde", "solde", "balance", "avoir",
        "الرصيد الجديد", "الرصيد الحالي", "الرصيد المتاح", "الرصيد المتوفر",
        "الرصيد البريدي", "الرصيد المتبقي", "الرصيد", "رصيدك الحالي", "رصيدكم", "رصيدك", "رصيد"
    )

    private const val CURRENCY_PATTERN = """(?:DA|DZD|DZ|د\.?\s*ج|دج|دينار)"""
    private const val NUMBER_PATTERN =
        """([0-9]+(?:[ \t\u00A0.,][0-9]{3})*(?:[.,][0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)"""
    private const val SIGN_PREFIX = """(?:(-)[ \t\u00A0]*)?"""
    private const val TRAILING_SIGN_SUFFIX = """(?<![ \t\u00A0])(-)?(?![0-9])"""
    private const val BALANCE_NUM_BOUNDARY = """(?<![0-9])(?<![0-9][:/\-])"""
    private const val PRIORITIZED_BALANCE_LABELS =
        """(?:nouveau\s+solde|solde\s+(?:disponible|actuel|comptable|courant|final|net|restant|apr[eè]s\s+op[eé]ration)|n\.?\s*solde|الرصيد\s+(?:الجديد|الحالي|المتاح|المتوفر|المتبقي|البريدي|النهائي)|رصيدك\s+(?:الحالي|الجديد|المتاح)|رصيد\s+(?:الحساب|حسابك|حسابكم|البطاقة))"""
    private const val GENERIC_BALANCE_LABELS =
        """(?:(?<!ancien\s)(?<!ancien\s{2})solde(?!\s+(?:pr[eé]c[eé]dent|precedent|initial|avant|ant[eé]rieur|anterieur))(?:\s+ccp)?|balance|avoir|الرصيد(?!\s+(?:السابق|القديم))|رصيدكم|رصيدك|رصيد)"""
    private const val PREVIOUS_BALANCE_LABELS =
        """(?:ancien\s+solde|solde\s+(?:pr[eé]c[eé]dent|precedent|initial|avant|ant[eé]rieur|anterieur)|الرصيد\s+(?:السابق|القديم)|رصيدك\s+السابق)"""
    private const val IMMEDIATE_CONNECTORS =
        """(?:\s*(?:est\s+de|est|de|du|au|le|à|a|هو|الحالي|الجديد|السابق|المتاح|بـ|ب|:|=|،)\s*){0,4}"""

    private val prioritizedBalanceCurrencyRegex = Regex(
        """$PRIORITIZED_BALANCE_LABELS[^\r\n]{0,60}?$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)\s*$CURRENCY_PATTERN(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    private val prioritizedBalanceNoCurrencyRegex = Regex(
        """$PRIORITIZED_BALANCE_LABELS$IMMEDIATE_CONNECTORS$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)(?:\s*$CURRENCY_PATTERN)?""",
        RegexOption.IGNORE_CASE
    )

    private val genericBalanceCurrencyRegex = Regex(
        """$GENERIC_BALANCE_LABELS[^\r\n]{0,60}?$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)\s*$CURRENCY_PATTERN(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    private val genericBalanceNoCurrencyRegex = Regex(
        """$GENERIC_BALANCE_LABELS$IMMEDIATE_CONNECTORS$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)(?:\s*$CURRENCY_PATTERN)?""",
        RegexOption.IGNORE_CASE
    )

    private val reversedBalanceRegex = Regex(
        """$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX\s*$CURRENCY_PATTERN\s*(?:est\s+(?:votre\s+)?(?:nouveau\s+)?solde|هو\s*رصيدك)""",
        RegexOption.IGNORE_CASE
    )

    private val previousBalanceCurrencyRegex = Regex(
        """$PREVIOUS_BALANCE_LABELS[^\r\n]{0,50}?$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)\s*$CURRENCY_PATTERN(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    private val previousBalanceNoCurrencyRegex = Regex(
        """$PREVIOUS_BALANCE_LABELS$IMMEDIATE_CONNECTORS$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)(?:\s*$CURRENCY_PATTERN)?""",
        RegexOption.IGNORE_CASE
    )

    private val otpNonTransactionMarkers = listOf(
        "code otp", "otp", "code de confirmation", "code de verification",
        "code de vérification", "mot de passe", "رمز التحقق", "كود التفعيل", "كلمة السر"
    )

    private val signedAmountRegex = Regex(
        """([+-])[ \t\u00A0]*$NUMBER_PATTERN(?![ \t]*[/:\-]\d)(?:[ \t\u00A0]*($CURRENCY_PATTERN))?""",
        RegexOption.IGNORE_CASE
    )

    private val currencyAmountRegex = Regex(
        """(?<![0-9/:\-])$NUMBER_PATTERN(?![ \t]*[/:\-]\d)[ \t\u00A0]*($CURRENCY_PATTERN)(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    internal data class ExtractedBalanceMatch(
        val amount: Double,
        val range: IntRange
    )

    fun isAlgPosteSender(sender: String): Boolean {
        val norm = normalizeArabicDigits(sender)
            .lowercase(Locale.US)
            .replace(Regex("[\\s._-]+"), "")
        if (norm.isBlank()) return false
        return norm.contains("algpost") ||
            norm.contains("algeriepost") ||
            norm.contains("algériepost") ||
            norm.contains("algeriapost") ||
            norm.contains("baridi") ||
            norm.contains("edahabia") ||
            norm.contains("dahabia") ||
            norm.contains("postedz") ||
            norm.contains("postealgerie") ||
            norm == "poste" ||
            norm == "ccp" ||
            norm == "eccp" ||
            norm.contains("بريدالجزائر") ||
            norm.contains("بريدي") ||
            norm.contains("الذهبية")
    }

    fun isAlgPosteMessage(sender: String, body: String): Boolean {
        if (isAlgPosteSender(sender)) return true
        val normSender = normalizeArabicDigits(sender)
            .lowercase(Locale.US)
            .replace(Regex("[\\s._-]+"), "")
        val normBody = normalizeArabicDigits(body).lowercase(Locale.US)
        val compactBody = normBody.replace(Regex("[\\s._-]+"), "")
        if (compactBody.contains("algpost") ||
            compactBody.contains("algeriepost") ||
            compactBody.contains("algériepost") ||
            compactBody.contains("baridimob") ||
            compactBody.contains("barididz") ||
            compactBody.contains("edahabia") ||
            compactBody.contains("eccp") ||
            compactBody.contains("compteccp") ||
            compactBody.contains("soldeccp") ||
            compactBody.contains("بريدالجزائر") ||
            compactBody.contains("بريدي") ||
            compactBody.contains("البطاقةالذهبية") ||
            compactBody.contains("حسابكمالبريدي") ||
            compactBody.contains("حسابكالبريدي")
        ) {
            return true
        }
        // Carrier short numeric codes (e.g. 600 / 777 / 1530) with explicit Solde + Currency
        val isShortNumericSender = normSender.isNotBlank() &&
            normSender.all { it.isDigit() || it == '+' } &&
            normSender.length <= 6
        if (isShortNumericSender && extractBalanceFromBody(body) != null) {
            val hasCurrency = normBody.contains("da") || normBody.contains("dzd") ||
                normBody.contains("دج") || normBody.contains("د.ج") || normBody.contains("دينار")
            if (hasCurrency) return true
        }
        return false
    }

    fun buildSuggestionId(sender: String, body: String, timestampMillis: Long): String {
        val minuteBucket = timestampMillis / 60_000L
        val payload = "${sender.trim().lowercase(Locale.US)}|${body.trim()}|$minuteBucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    fun hasExplicitFeeKeyword(body: String): Boolean {
        val lower = normalizeArabicDigits(body).lowercase(Locale.US)
        return explicitFeeKeywords.any { lower.contains(it) }
    }

    fun extractBalanceFromBody(body: String): Double? {
        val normalizedBody = normalizeArabicDigits(body)
        if (normalizedBody.isBlank()) return null
        return extractBalanceMatchFromBody(normalizedBody)?.amount
    }

    private fun extractBalanceMatchFromBody(normalizedBody: String): ExtractedBalanceMatch? {
        val patterns = listOf(
            prioritizedBalanceCurrencyRegex,
            prioritizedBalanceNoCurrencyRegex,
            genericBalanceCurrencyRegex,
            genericBalanceNoCurrencyRegex,
            reversedBalanceRegex
        )
        for (regex in patterns) {
            val match = regex.findAll(normalizedBody)
                .mapNotNull { res ->
                    val isNegative = res.groupValues[1] == "-" || res.groupValues.getOrNull(3) == "-"
                    val mag = parseFlexibleAmount(res.groupValues[2]) ?: return@mapNotNull null
                    val signed = if (isNegative) -mag else mag
                    val rounded = roundTwoDecimals(signed).let {
                        if (kotlin.math.abs(it) < 0.005) 0.0 else it
                    }
                    ExtractedBalanceMatch(rounded, res.range)
                }
                .lastOrNull()
            if (match != null) return match
        }
        return null
    }

    internal fun extractPreviousBalanceMatchFromBody(normalizedBody: String): ExtractedBalanceMatch? {
        for (regex in listOf(previousBalanceCurrencyRegex, previousBalanceNoCurrencyRegex)) {
            val match = regex.findAll(normalizedBody)
                .mapNotNull { res ->
                    val isNegative = res.groupValues[1] == "-" || res.groupValues.getOrNull(3) == "-"
                    val mag = parseFlexibleAmount(res.groupValues[2]) ?: return@mapNotNull null
                    val signed = if (isNegative) -mag else mag
                    val rounded = roundTwoDecimals(signed).let {
                        if (kotlin.math.abs(it) < 0.005) 0.0 else it
                    }
                    ExtractedBalanceMatch(rounded, res.range)
                }
                .firstOrNull()
            if (match != null) return match
        }
        return null
    }

    internal fun extractUnsignedCandidateAmountOutsideBalances(normalizedBody: String): Double? {
        val currentBalRange = extractBalanceMatchFromBody(normalizedBody)?.range
        val prevBalRange = extractPreviousBalanceMatchFromBody(normalizedBody)?.range
        val lowerBody = normalizedBody.lowercase(Locale.US)

        for (match in currencyAmountRegex.findAll(normalizedBody)) {
            if (currentBalRange != null && rangesOverlap(match.range, currentBalRange)) continue
            if (prevBalRange != null && rangesOverlap(match.range, prevBalRange)) continue
            if (isInsideBalanceLabel(lowerBody, match.range.first)) continue
            val parsed = parseFlexibleAmount(match.groupValues[1]) ?: continue
            if (parsed > 0.0) return roundTwoDecimals(parsed)
        }
        return null
    }

    fun parseBalanceSnapshot(
        sender: String,
        body: String,
        timestampMillis: Long = System.currentTimeMillis(),
        allowAnySenderForManualTest: Boolean = false
    ): SmsBalanceSnapshot? {
        val trimmedSender = sender.trim().ifBlank { "ALG Poste" }
        val trimmedBody = body.trim()
        if (trimmedBody.isBlank()) return null

        val isKnownPoste = isAlgPosteMessage(trimmedSender, trimmedBody)
        val senderMatches = isKnownPoste ||
            (allowAnySenderForManualTest && (trimmedSender.isNotBlank() || trimmedBody.isNotBlank()))
        if (!senderMatches) return null

        val normalizedBody = normalizeArabicDigits(trimmedBody)
        val lowerBody = normalizedBody.lowercase(Locale.US)
        val extractedBalance = extractBalanceFromBody(normalizedBody) ?: return null

        val txParsed = parseSms(
            sender = trimmedSender,
            body = trimmedBody,
            timestampMillis = timestampMillis,
            allowAnySenderForManualTest = allowAnySenderForManualTest
        )
        val id = txParsed?.id ?: buildSuggestionId(trimmedSender, trimmedBody, timestampMillis)

        return SmsBalanceSnapshot(
            id = id,
            sender = if (isAlgPosteSender(trimmedSender)) trimmedSender else if (isKnownPoste) trimmedSender else "ALG Poste",
            balance = extractedBalance,
            transactionAmount = txParsed?.amount ?: 0.0,
            hasTransaction = txParsed != null,
            isExpense = txParsed?.isExpense ?: true,
            hasExplicitFeeKeyword = explicitFeeKeywords.any { lowerBody.contains(it) },
            timestampMillis = timestampMillis,
            rawBody = trimmedBody
        )
    }

    fun parseSms(
        sender: String,
        body: String,
        timestampMillis: Long = System.currentTimeMillis(),
        allowAnySenderForManualTest: Boolean = false
    ): SmsSuggestionEntry? {
        val trimmedSender = sender.trim().ifBlank { "ALG Poste" }
        val trimmedBody = body.trim()
        if (trimmedBody.isBlank()) return null

        val isKnownPoste = isAlgPosteMessage(trimmedSender, trimmedBody)
        val senderMatches = isKnownPoste ||
            (allowAnySenderForManualTest && (trimmedSender.isNotBlank() || trimmedBody.isNotBlank()))
        if (!senderMatches) return null

        val normalizedBody = normalizeArabicDigits(trimmedBody)
        val lowerBody = normalizedBody.lowercase(Locale.US)

        // Ignore pure OTP / authentication codes that do not contain currency amounts
        val hasCurrencyToken = lowerBody.contains(" da") ||
            lowerBody.endsWith("da") ||
            lowerBody.contains("dzd") ||
            lowerBody.contains("دج") ||
            lowerBody.contains("د.ج") ||
            lowerBody.contains("د ج") ||
            lowerBody.contains("دينار")
        if (!hasCurrencyToken && otpNonTransactionMarkers.any { lowerBody.contains(it) }) {
            return null
        }

        val hasStrongReversalKeyword = strongReversalKeywords.any { lowerBody.contains(it) }
        val hasSoftRefundKeyword = softRefundKeywords.any { lowerBody.contains(it) }
        val hasCreditKeyword = creditKeywords.any { lowerBody.contains(it) } || hasStrongReversalKeyword
        val hasDebitKeyword = debitKeywords.any { lowerBody.contains(it) } ||
            outgoingTransferPhrases.any { lowerBody.contains(it) } ||
            (!hasCreditKeyword && (
                versWordRegex.containsMatchIn(lowerBody) ||
                    arabicOutgoingTransferRegex.containsMatchIn(lowerBody) ||
                    frenchOutgoingTransferRegex.containsMatchIn(lowerBody)
                ))
        val balanceMatch = extractBalanceMatchFromBody(normalizedBody)
        val prevBalanceMatch = extractPreviousBalanceMatchFromBody(normalizedBody)
        val extractedBalance = balanceMatch?.amount
        val isExplicitFee = explicitFeeKeywords.any { lowerBody.contains(it) }

        // 1. Prioritize explicitly signed amounts (e.g. -300.00 DA or +5000.00 DA), ignoring Solde/Balance spans
        var pickedAmount: Double? = null
        var pickedIsExpense: Boolean? = null
        var matchedReason = ""

        val signedMatches = signedAmountRegex.findAll(normalizedBody).toList()
        for (match in signedMatches) {
            if (balanceMatch != null && rangesOverlap(match.range, balanceMatch.range)) continue
            if (prevBalanceMatch != null && rangesOverlap(match.range, prevBalanceMatch.range)) continue
            if (isInsideBalanceLabel(lowerBody, match.range.first)) continue
            val sign = match.groupValues[1]
            val numStr = match.groupValues[2]
            val parsed = parseFlexibleAmount(numStr) ?: continue
            if (parsed <= 0.0) continue

            // Avoid matching dates like "-2026" unless currency present or number looks like an amount
            val hasCurrency = match.groupValues[3].isNotBlank()
            if (!hasCurrency && parsed in 1900.0..2100.0 && !hasDebitKeyword && !hasCreditKeyword) continue

            pickedAmount = parsed
            val balRose = balanceMatch != null && prevBalanceMatch != null &&
                (balanceMatch.amount - prevBalanceMatch.amount) > 0.01
            pickedIsExpense = if ((hasStrongReversalKeyword || hasSoftRefundKeyword) && balRose) {
                false
            } else {
                (sign == "-")
            }
            matchedReason = if (pickedIsExpense == true) "SIGN_MINUS" else "SIGN_PLUS"
            break
        }

        // 2. Fallback to unsigned currency amount (e.g. "300.00 DA") + transaction keyword or balance delta direction
        if (pickedAmount == null) {
            val currencyMatches = currencyAmountRegex.findAll(normalizedBody).toList()
            for (match in currencyMatches) {
                if (balanceMatch != null && rangesOverlap(match.range, balanceMatch.range)) continue
                if (prevBalanceMatch != null && rangesOverlap(match.range, prevBalanceMatch.range)) continue
                if (isInsideBalanceLabel(lowerBody, match.range.first)) continue
                val parsed = parseFlexibleAmount(match.groupValues[1]) ?: continue
                if (parsed <= 0.0) continue

                if (hasStrongReversalKeyword || hasSoftRefundKeyword) {
                    val balDropped = balanceMatch != null && prevBalanceMatch != null &&
                        (balanceMatch.amount - prevBalanceMatch.amount) < -0.01
                    pickedAmount = parsed
                    pickedIsExpense = balDropped
                    matchedReason = if (balDropped) "DEBIT_KEYWORD" else "REVERSAL_CREDIT"
                    break
                } else if (hasDebitKeyword && !hasCreditKeyword) {
                    pickedAmount = parsed
                    pickedIsExpense = true
                    matchedReason = "DEBIT_KEYWORD"
                    break
                } else if (hasCreditKeyword && !hasDebitKeyword) {
                    pickedAmount = parsed
                    pickedIsExpense = false
                    matchedReason = "CREDIT_KEYWORD"
                    break
                } else if (hasDebitKeyword && hasCreditKeyword) {
                    val firstDebitIdx = debitKeywords.mapNotNull { kw ->
                        lowerBody.indexOf(kw).takeIf { it >= 0 }
                    }.minOrNull() ?: Int.MAX_VALUE
                    val firstCreditIdx = creditKeywords.mapNotNull { kw ->
                        lowerBody.indexOf(kw).takeIf { it >= 0 }
                    }.minOrNull() ?: Int.MAX_VALUE
                    pickedAmount = parsed
                    pickedIsExpense = firstDebitIdx <= firstCreditIdx
                    matchedReason = if (pickedIsExpense == true) "DEBIT_KEYWORD" else "CREDIT_KEYWORD"
                    break
                } else if (balanceMatch != null && prevBalanceMatch != null) {
                    val balDelta = balanceMatch.amount - prevBalanceMatch.amount
                    if (kotlin.math.abs(balDelta) >= 0.01) {
                        pickedAmount = parsed
                        pickedIsExpense = balDelta < 0.0
                        matchedReason = if (pickedIsExpense == true) "BALANCE_DECREASE" else "BALANCE_INCREASE"
                        break
                    }
                }
            }
        }

        val finalAmount = pickedAmount ?: return null
        val finalIsExpense = pickedIsExpense ?: return null

        val (category, titleAr, titleEn) = classifyMetadata(lowerBody, finalIsExpense, isExplicitFee)
        val id = buildSuggestionId(trimmedSender, trimmedBody, timestampMillis)

        return SmsSuggestionEntry(
            id = id,
            sender = if (isAlgPosteSender(trimmedSender)) trimmedSender else if (isKnownPoste) trimmedSender else "ALG Poste",
            rawBody = trimmedBody,
            amount = roundTwoDecimals(finalAmount),
            isExpense = finalIsExpense,
            suggestedCategory = category,
            suggestedTitleAr = titleAr,
            suggestedTitleEn = titleEn,
            receivedAtMillis = timestampMillis,
            matchedReason = matchedReason,
            extractedBalance = extractedBalance,
            previousBalance = prevBalanceMatch?.amount,
            hasExplicitFeeKeyword = isExplicitFee
        )
    }

    fun analyzeFailedTransactions(
        snapshots: List<SmsBalanceSnapshot>,
        existingEntries: List<SmsFailedTransactionEntry> = emptyList(),
        dismissedIds: Set<String> = emptySet()
    ): FailedTransactionAnalysisResult =
        AlgPosteSmsAnomalyEngine.analyzeFailedTransactions(snapshots, existingEntries, dismissedIds)

    fun detectTaxAnomalies(
        snapshots: List<SmsBalanceSnapshot>,
        existingAnomalies: List<SmsTaxAnomalyEntry> = emptyList(),
        failedAnalysis: FailedTransactionAnalysisResult = analyzeFailedTransactions(snapshots)
    ): List<SmsTaxAnomalyEntry> =
        AlgPosteSmsAnomalyEngine.detectTaxAnomalies(snapshots, existingAnomalies, failedAnalysis)

    fun detectBalanceOperationSuggestions(
        snapshots: List<SmsBalanceSnapshot>,
        minTimestampMillis: Long = 0L,
        excludedSmsIds: Set<String> = analyzeFailedTransactions(snapshots).excludedSuggestionSmsIds
    ): List<SmsSuggestionEntry> =
        AlgPosteSmsAnomalyEngine.detectBalanceOperationSuggestions(snapshots, minTimestampMillis, excludedSmsIds)

    fun toArchivedEntity(
        sender: String,
        body: String,
        timestampMillis: Long = System.currentTimeMillis(),
        captureSource: String = "INBOX",
        allowAnySenderForManualTest: Boolean = false
    ): ArchivedAlgPosteSmsEntity? {
        val trimmedSender = sender.trim().ifBlank { "ALG Poste" }
        val trimmedBody = body.trim()
        if (trimmedBody.isBlank()) return null

        val isKnownPoste = isAlgPosteMessage(trimmedSender, trimmedBody)
        if (!isKnownPoste && !allowAnySenderForManualTest) return null

        val normalizedBody = normalizeArabicDigits(trimmedBody)
        val lowerBody = normalizedBody.lowercase(Locale.US)
        val parsedTx = parseSms(
            sender = trimmedSender,
            body = trimmedBody,
            timestampMillis = timestampMillis,
            allowAnySenderForManualTest = allowAnySenderForManualTest
        )
        val extractedBalance = parsedTx?.extractedBalance ?: extractBalanceFromBody(normalizedBody)
        val isFeeKeyword = parsedTx?.hasExplicitFeeKeyword ?: hasExplicitFeeKeyword(trimmedBody)
        val isOtpMessage = parsedTx == null &&
            extractedBalance == null &&
            otpNonTransactionMarkers.any { lowerBody.contains(it) }

        val matchedRule = when {
            parsedTx != null && parsedTx.matchedReason.isNotBlank() -> parsedTx.matchedReason
            extractedBalance != null -> "BALANCE_ONLY"
            isOtpMessage -> "OTP_AUTH"
            else -> "UNRECOGNIZED"
        }
        val studyStatus = when {
            parsedTx != null && extractedBalance != null -> "FULL_MATCH"
            parsedTx == null && extractedBalance != null -> "BALANCE_ONLY"
            parsedTx != null -> "AMOUNT_ONLY"
            isOtpMessage -> "OTP_IGNORED"
            else -> "NEEDS_STUDY"
        }

        return ArchivedAlgPosteSmsEntity(
            id = buildSuggestionId(trimmedSender, trimmedBody, timestampMillis),
            sender = if (isAlgPosteSender(trimmedSender) || isKnownPoste) trimmedSender else "ALG Poste",
            rawBody = trimmedBody,
            receivedAtMillis = timestampMillis,
            capturedAtMillis = System.currentTimeMillis(),
            captureSource = captureSource,
            extractedBalance = extractedBalance,
            extractedTxAmount = parsedTx?.amount,
            extractedIsExpense = parsedTx?.isExpense,
            hasExplicitFeeKeyword = isFeeKeyword,
            matchedRule = matchedRule,
            studyStatus = studyStatus
        )
    }

    fun reanalyzeArchivedEntity(existing: ArchivedAlgPosteSmsEntity): ArchivedAlgPosteSmsEntity {
        val refreshed = toArchivedEntity(
            sender = existing.sender,
            body = existing.rawBody,
            timestampMillis = existing.receivedAtMillis,
            captureSource = existing.captureSource,
            allowAnySenderForManualTest = true
        ) ?: return existing
        return existing.copy(
            extractedBalance = refreshed.extractedBalance,
            extractedTxAmount = refreshed.extractedTxAmount,
            extractedIsExpense = refreshed.extractedIsExpense,
            hasExplicitFeeKeyword = refreshed.hasExplicitFeeKeyword,
            matchedRule = refreshed.matchedRule,
            studyStatus = refreshed.studyStatus
        )
    }

    fun reconstructSnapshotsFromArchive(
        archived: List<ArchivedAlgPosteSmsEntity>
    ): List<SmsBalanceSnapshot> {
        if (archived.isEmpty()) return emptyList()
        return archived
            .sortedWith(compareBy<ArchivedAlgPosteSmsEntity> { it.receivedAtMillis }.thenBy { it.id })
            .mapNotNull { entry ->
                parseBalanceSnapshot(
                    sender = entry.sender,
                    body = entry.rawBody,
                    timestampMillis = entry.receivedAtMillis,
                    allowAnySenderForManualTest = true
                )?.copy(id = entry.id)
            }
            .distinctBy { it.id }
            .sortedBy { it.timestampMillis }
    }

    fun buildStudyReport(
        archived: List<ArchivedAlgPosteSmsEntity>,
        caughtTaxes: List<SmsTaxAnomalyEntry>
    ): ArchivedSmsStudyReport {
        val total = archived.size
        val fullCount = archived.count { it.studyStatus == "FULL_MATCH" }
        val balCount = archived.count { it.extractedBalance != null }
        val amtOnlyCount = archived.count { it.studyStatus == "AMOUNT_ONLY" }
        val otpCount = archived.count { it.studyStatus == "OTP_IGNORED" }
        val needsStudyCount = archived.count { it.studyStatus == "NEEDS_STUDY" }
        val nonOtpTotal = (total - otpCount).coerceAtLeast(0)
        val recognizedNonOtp = archived.count {
            it.studyStatus == "FULL_MATCH" ||
                it.studyStatus == "BALANCE_ONLY" ||
                it.studyStatus == "AMOUNT_ONLY"
        }
        val accuracy = if (nonOtpTotal == 0) 100
        else ((recognizedNonOtp * 100.0) / nonOtpTotal).roundToInt().coerceIn(0, 100)

        val validTaxes = caughtTaxes.filter { it.taxAmount > 0.0 && it.taxAmount <= MAX_CAUGHT_TAX_AMOUNT_DZD }
        val feeStats = validTaxes
            .groupBy { roundTwoDecimals(it.taxAmount) }
            .map { (amt, list) -> FeePatternStat(amountDzd = amt, occurrences = list.size) }
            .sortedWith(compareByDescending<FeePatternStat> { it.occurrences }.thenByDescending { it.amountDzd })
            .take(5)

        return ArchivedSmsStudyReport(
            totalArchived = total,
            fullMatchCount = fullCount,
            balanceExtractedCount = balCount,
            amountOnlyCount = amtOnlyCount,
            needsStudyCount = needsStudyCount,
            otpIgnoredCount = otpCount,
            recognitionAccuracyPercent = accuracy,
            learnedFeePatterns = feeStats,
            totalValidCaughtTaxesDzd = roundTwoDecimals(validTaxes.sumOf { it.taxAmount })
        )
    }

    private fun rangesOverlap(a: IntRange, b: IntRange): Boolean =
        a.first <= b.last && b.first <= a.last

    private fun isInsideBalanceLabel(lowerText: String, matchStart: Int): Boolean {
        val windowStart = (matchStart - 45).coerceAtLeast(0)
        var prefix = lowerText.substring(windowStart, matchStart)
        val cutIdx = listOf(". ", ";", "\n", "\r", " da", " dzd", "دج", "د.ج", "دينار")
            .mapNotNull { sep -> prefix.lastIndexOf(sep).takeIf { it >= 0 }?.plus(sep.length) }
            .maxOrNull()
        if (cutIdx != null && cutIdx <= prefix.length) {
            prefix = prefix.substring(cutIdx)
        }
        val lastMarkerEnd = balanceContextMarkers
            .mapNotNull { marker ->
                prefix.lastIndexOf(marker).takeIf { it >= 0 }?.plus(marker.length)
            }
            .maxOrNull() ?: return false
        val tailAfterMarker = prefix.substring(lastMarkerEnd)
        if (debitKeywords.any { tailAfterMarker.contains(it) } ||
            creditKeywords.any { tailAfterMarker.contains(it) }
        ) {
            return false
        }
        return true
    }

    internal fun classifyMetadata(
        lowerBody: String,
        isExpense: Boolean,
        isExplicitFee: Boolean
    ): Triple<String, String, String> {
        return if (isExpense) {
            when {
                isExplicitFee ->
                    Triple("taxes_fees", "ضرائب ورسوم (بريد الجزائر)", "Bank Tax / Fee (ALG Poste)")

                lowerBody.contains("mobilis") || lowerBody.contains("djezzy") ||
                    lowerBody.contains("ooredoo") || lowerBody.contains("internet") ||
                    lowerBody.contains("idoom") || lowerBody.contains("recharge") ||
                    lowerBody.contains("flexy") || lowerBody.contains("فليكسي") ||
                    lowerBody.contains("شحن") || lowerBody.contains("تعبئة") ->
                    Triple("internet", "شحن واتصالات (بريدي موب)", "Telecom & Recharge (BaridiMob)")

                lowerBody.contains("sonelgaz") || lowerBody.contains("ade") ||
                    lowerBody.contains("seaal") || lowerBody.contains("facture") ||
                    lowerBody.contains("فاتورة") || lowerBody.contains("تسديد") ->
                    Triple("utilities", "دفع فاتورة (بريدي موب)", "Bill Payment (BaridiMob)")

                lowerBody.contains("tpe") || lowerBody.contains("achat") ||
                    lowerBody.contains("paiement") || lowerBody.contains("payement") ||
                    lowerBody.contains("baridipay") || lowerBody.contains("شراء") ->
                    Triple("shopping", "دفع / شراء بالبطاقة (بريدي موب)", "Card Payment (BaridiMob)")

                lowerBody.contains("retrait") || lowerBody.contains("gab") ||
                    lowerBody.contains("dab") || lowerBody.contains("سحب") ->
                    Triple("other", "سحب نقدي (بريدي موب)", "ATM Withdrawal (BaridiMob)")

                lowerBody.contains("virement") || lowerBody.contains("transfert") ||
                    lowerBody.contains("تحويل") ->
                    Triple("other", "تحويل صادر (بريدي موب)", "Outgoing Transfer (BaridiMob)")

                else ->
                    Triple("other", "سحب / مصروف بريدي موب", "BaridiMob Expense (ALG Poste)")
            }
        } else {
            when {
                lowerBody.contains("salaire") || lowerBody.contains("راتب") ||
                    lowerBody.contains("paie") || lowerBody.contains("salary") ||
                    lowerBody.contains("أجرة") ->
                    Triple("salary", "راتب وارد (بريدي موب)", "Salary Credit (BaridiMob)")

                lowerBody.contains("bourse") || lowerBody.contains("allocation") ||
                    lowerBody.contains("pension") || lowerBody.contains("منحة") ||
                    lowerBody.contains("معاش") || lowerBody.contains("تقاعد") ->
                    Triple("other_income", "منحة / معاش وارد (بريدي موب)", "Grant / Pension Income (BaridiMob)")

                lowerBody.contains("remboursement") || lowerBody.contains("refund") ||
                    lowerBody.contains("استرجاع") || lowerBody.contains("تعويض") ->
                    Triple("other_income", "استرجاع مبلغ (بريدي موب)", "Refund Received (BaridiMob)")

                lowerBody.contains("virement") || lowerBody.contains("transfert") ||
                    lowerBody.contains("تحويل") ->
                    Triple("transfer", "تحويل مالي وارد (بريدي موب)", "Incoming Transfer (BaridiMob)")

                lowerBody.contains("versement") || lowerBody.contains("dépôt") ||
                    lowerBody.contains("depot") || lowerBody.contains("إيداع") ||
                    lowerBody.contains("ايداع") || lowerBody.contains("صب") ->
                    Triple("transfer", "إيداع في الحساب (بريدي موب)", "Account Deposit (BaridiMob)")

                else ->
                    Triple("other_income", "دخول رصيد / دخل بريدي موب", "BaridiMob Income (ALG Poste)")
            }
        }
    }

    internal fun parseFlexibleAmount(rawNumber: String): Double? {
        val compact = rawNumber.replace(Regex("[\\s\u00A0]+"), "").trim()
        if (compact.isEmpty()) return null

        val normalized = when {
            compact.contains(',') && compact.contains('.') -> {
                if (compact.lastIndexOf(',') > compact.lastIndexOf('.')) {
                    compact.replace(".", "").replace(',', '.')
                } else {
                    compact.replace(",", "")
                }
            }
            compact.contains(',') -> {
                val afterComma = compact.substringAfterLast(',')
                if (afterComma.length <= 2) {
                    compact.replace(',', '.')
                } else {
                    compact.replace(",", "")
                }
            }
            compact.count { it == '.' } > 1 -> compact.replace(".", "")
            else -> compact
        }
        return normalized.toDoubleOrNull()
    }

    internal fun roundTwoDecimals(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    internal fun formatCompactAmount(value: Double): String =
        if (value % 1.0 == 0.0) String.format(Locale.US, "%,.0f", value)
        else String.format(Locale.US, "%,.2f", value)

    internal fun normalizeArabicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch == '\u200E' || ch == '\u200F' || ch == '\u061C' ||
                ch in '\u202A'..'\u202E' || ch in '\u2066'..'\u2069'
            ) {
                continue
            }
            val mapped = when (ch) {
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                '٫' -> '.'
                '٬' -> ','
                '−', '–', '—' -> '-'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }
}
