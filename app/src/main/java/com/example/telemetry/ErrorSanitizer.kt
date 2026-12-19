package com.example.telemetry

import java.security.MessageDigest

/**
 * Pure-JVM privacy sanitizer for developer telemetry reports.
 * Redacts emails, card/CCP/RIP numbers, phone numbers, monetary amounts, raw SMS bodies,
 * and credentials before any report is written to local queue or uploaded to Firestore.
 */
object ErrorSanitizer {
    const val MAX_ERROR_TYPE_LEN = 120
    const val MAX_MESSAGE_LEN = 600
    const val MAX_STACK_LEN = 3500
    const val MAX_SCREEN_LEN = 80
    const val MAX_VERSION_LEN = 32
    const val MAX_DEVICE_LEN = 80

    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")
    private val VALID_EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val SECRET_KV_REGEX = Regex(
        "(?i)\\b(password|passwd|pwd|pin|cvc|cvv|secret|token|apikey|api_key|api-key|authorization|cookie|iban|rip|ccp|pan|cardnumber|card_number|rawbody|raw_body|smsbody|sms_body|sms|otp|passcode)\\b\\s*([:=])\\s*(\"[^\"]*\"|'[^']*'|[^\\s,;})]+)"
    )
    private val BEARER_REGEX = Regex("(?i)\\b(bearer)\\s+[A-Za-z0-9._\\-+/=]+")
    private val AMOUNT_REGEX = Regex(
        "(?i)(?:\\b\\d{1,3}(?:[\\s.,]\\d{3})*(?:[.,]\\d{1,2})?\\s*(?:dzd|da|usd|eur|usdt|دج|دينار)\\b|(?:\\$|€)\\s*\\d+(?:[.,]\\d{1,2})?)"
    )
    private val ALGERIA_PHONE_REGEX = Regex("(?:\\+213|00213|0)[567](?:[\\s\\-]?\\d){8}")
    private val LONG_NUMBER_REGEX = Regex("\\b\\d(?:[\\s\\-]?\\d){7,}\\b")
    private val HIGH_ENTROPY_TOKEN_REGEX = Regex("(?<![A-Za-z0-9._])[A-Za-z0-9+/=_-]{32,}(?![A-Za-z0-9._])")
    private val CONTROL_CHARS_REGEX = Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]")

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(raw: String): Boolean {
        val email = normalizeEmail(raw)
        return email.length in 5..254 && VALID_EMAIL_REGEX.matches(email)
    }

    fun sanitizeErrorType(raw: String?): String {
        val cleaned = raw.orEmpty()
            .replace(CONTROL_CHARS_REGEX, "")
            .trim()
            .ifBlank { "UnknownError" }
        return sanitizeText(cleaned, MAX_ERROR_TYPE_LEN)
    }

    fun sanitizeMessage(raw: String?): String {
        return sanitizeText(raw.orEmpty(), MAX_MESSAGE_LEN)
    }

    fun sanitizeStackTrace(raw: String?): String {
        val trimmedLines = raw.orEmpty()
            .lineSequence()
            .take(45)
            .joinToString("\n")
        return sanitizeText(trimmedLines, MAX_STACK_LEN)
    }

    fun sanitizeScreen(raw: String?): String {
        val clean = raw.orEmpty()
            .replace(Regex("[^a-zA-Z0-9_\\-/]"), "_")
            .trim()
            .ifBlank { "unknown" }
        return clean.take(MAX_SCREEN_LEN)
    }

    fun sanitizeShortField(raw: String?, maxLen: Int, fallback: String = "unknown"): String {
        val clean = raw.orEmpty()
            .replace(CONTROL_CHARS_REGEX, "")
            .trim()
            .ifBlank { fallback }
        return sanitizeText(clean, maxLen)
    }

    fun sanitizeText(input: String, maxLen: Int): String {
        if (input.isBlank()) return ""
        var s = input.replace(CONTROL_CHARS_REGEX, " ")
        s = SECRET_KV_REGEX.replace(s) { m -> "${m.groupValues[1]}${m.groupValues[2]}[redacted]" }
        s = BEARER_REGEX.replace(s) { m -> "${m.groupValues[1]} [redacted]" }
        s = EMAIL_REGEX.replace(s, "[email]")
        s = AMOUNT_REGEX.replace(s, "[amount]")
        s = ALGERIA_PHONE_REGEX.replace(s, "[phone]")
        s = LONG_NUMBER_REGEX.replace(s, "[number]")
        s = HIGH_ENTROPY_TOKEN_REGEX.replace(s, "[token]")
        return s.trim().take(maxLen)
    }

    fun extractTopAppFrame(stackTrace: String): String {
        val lines = stackTrace.lineSequence().map { it.trim() }.toList()
        return lines.firstOrNull { it.startsWith("at com.example.") }
            ?: lines.firstOrNull { it.startsWith("at ") }
            ?: lines.firstOrNull().orEmpty()
    }

    fun computeFingerprint(errorType: String, topFrame: String, screen: String): String {
        val basis = "${errorType.lowercase()}|${topFrame.take(180)}|${screen.lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(basis.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }
}
