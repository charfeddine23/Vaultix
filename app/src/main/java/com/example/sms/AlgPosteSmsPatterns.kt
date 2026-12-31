package com.example.sms

import java.util.Locale
import kotlin.math.roundToLong

internal object AlgPosteSmsPatterns {

    val debitKeywords = listOf(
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

    val outgoingTransferPhrases = listOf(
        "vers le compte", "vers rip", "vers ccp", "vers compte", "vers carte",
        "من حسابكم إلى", "من حسابك إلى", "من حسابكم الى", "من حسابك الى"
    )

    val versWordRegex = Regex("""\bvers\b""", RegexOption.IGNORE_CASE)
    val arabicOutgoingTransferRegex = Regex(
        """(?:تم\s+)?تحويل[^\r\n]{0,60}(?:إلى|الى|لحساب)(?!\s*(?:حسابك|حسابكم))"""
    )
    val frenchOutgoingTransferRegex = Regex(
        """\b(?:virement|transfert|transfer)\b[^\r\n]{0,60}\b(?:vers|to)\b(?!\s*votre)"""
    )

    val creditKeywords = listOf(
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

    val explicitFeeKeywords = listOf(
        "frais", "taxe", "taxes", "commission", "timbre", "tva", "agios",
        "cotisation", "redevance", "prelevement fiscal", "prélèvement fiscal",
        "ضريبة", "الضريبة", "ضرائب", "رسم", "رسوم", "عمولة", "اقتطاع", "طابع", "مصاريف بنكية"
    )

    val explicitFailureKeywords = listOf(
        "echoue", "échoué", "echouee", "échouée", "echec", "échec",
        "non abouti", "non aboutie", "refuse", "refusé", "refusee", "refusée",
        "rejet", "rejete", "rejeté", "rejetee", "rejetée",
        "failed", "declined", "unsuccessful", "rejected",
        "فشل", "فشلت", "فاشل", "فاشلة", "مرفوض", "مرفوضة", "رفض",
        "لم تتم", "غير مكتمل", "غير مكتملة", "تعذر"
    )

    val strongReversalKeywords = listOf(
        "annulation", "annule", "annulé", "annulee", "annulée",
        "extourne", "extourné", "restitution", "restitue", "restitué",
        "rejet", "rejete", "rejeté", "rejetee", "rejetée",
        "reversed", "reversal", "cancelled", "canceled", "chargeback",
        "إلغاء", "الغاء", "ملغاة", "ملغى", "ملغي", "رجوع", "إرجاع", "ارجاع"
    )

    val softRefundKeywords = listOf(
        "remboursement", "rembourse", "remboursé", "remboursee", "remboursée",
        "refund", "refunded", "استرجاع", "تم استرجاع", "تعويض"
    )

    val balanceContextMarkers = listOf(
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

    val prioritizedBalanceCurrencyRegex = Regex(
        """$PRIORITIZED_BALANCE_LABELS[^\r\n]{0,60}?$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)\s*$CURRENCY_PATTERN(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    val prioritizedBalanceNoCurrencyRegex = Regex(
        """$PRIORITIZED_BALANCE_LABELS$IMMEDIATE_CONNECTORS$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)(?:\s*$CURRENCY_PATTERN)?""",
        RegexOption.IGNORE_CASE
    )

    val genericBalanceCurrencyRegex = Regex(
        """$GENERIC_BALANCE_LABELS[^\r\n]{0,60}?$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)\s*$CURRENCY_PATTERN(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    val genericBalanceNoCurrencyRegex = Regex(
        """$GENERIC_BALANCE_LABELS$IMMEDIATE_CONNECTORS$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)(?:\s*$CURRENCY_PATTERN)?""",
        RegexOption.IGNORE_CASE
    )

    val reversedBalanceRegex = Regex(
        """$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX\s*$CURRENCY_PATTERN\s*(?:est\s+(?:votre\s+)?(?:nouveau\s+)?solde|هو\s*رصيدك)""",
        RegexOption.IGNORE_CASE
    )

    val previousBalanceCurrencyRegex = Regex(
        """$PREVIOUS_BALANCE_LABELS[^\r\n]{0,50}?$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)\s*$CURRENCY_PATTERN(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    val previousBalanceNoCurrencyRegex = Regex(
        """$PREVIOUS_BALANCE_LABELS$IMMEDIATE_CONNECTORS$BALANCE_NUM_BOUNDARY$SIGN_PREFIX$NUMBER_PATTERN$TRAILING_SIGN_SUFFIX(?![ \t]*[/:\-]\d)(?:\s*$CURRENCY_PATTERN)?""",
        RegexOption.IGNORE_CASE
    )

    val otpNonTransactionMarkers = listOf(
        "code otp", "otp", "code de confirmation", "code de verification",
        "code de vérification", "mot de passe", "رمز التحقق", "كود التفعيل", "كلمة السر"
    )

    val signedAmountRegex = Regex(
        """([+-])[ \t\u00A0]*$NUMBER_PATTERN(?![ \t]*[/:\-]\d)(?:[ \t\u00A0]*($CURRENCY_PATTERN))?""",
        RegexOption.IGNORE_CASE
    )

    val currencyAmountRegex = Regex(
        """(?<![0-9/:\-])$NUMBER_PATTERN(?![ \t]*[/:\-]\d)[ \t\u00A0]*($CURRENCY_PATTERN)(?![\p{L}])""",
        RegexOption.IGNORE_CASE
    )

    fun rangesOverlap(a: IntRange, b: IntRange): Boolean =
        a.first <= b.last && b.first <= a.last

    fun isInsideBalanceLabel(lowerText: String, matchStart: Int): Boolean {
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

    fun classifyMetadata(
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

    fun parseFlexibleAmount(rawNumber: String): Double? {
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

    fun roundTwoDecimals(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    fun formatCompactAmount(value: Double): String =
        if (value % 1.0 == 0.0) String.format(Locale.US, "%,.0f", value)
        else String.format(Locale.US, "%,.2f", value)

    fun normalizeArabicDigits(input: String): String {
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
