package com.example

import com.example.telemetry.ErrorSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorSanitizerUnitTest {

    @Test
    fun sanitizeMessageRedactsSensitiveFinancialAndAuthData() {
        val raw = "Failed for user alice@example.com card=6280 1234 5678 9012 " +
            "ccp=0012345678 password=SuperSecretPassword! pin:4829 cvc=999 " +
            "phone +213661234567 balance 85,000.00 DZD token=abcdefghijklmnopqrstuvwxyz0123456789 " +
            "Bearer eyJhbGciOiJIUzI1NiJ9.abcdef.123456 rawBody='Virement 5000 DA'"

        val clean = ErrorSanitizer.sanitizeMessage(raw)

        assertFalse("Email leaked: $clean", clean.contains("alice@example.com"))
        assertFalse("Card number leaked: $clean", clean.contains("6280"))
        assertFalse("Password leaked: $clean", clean.contains("SuperSecretPassword"))
        assertFalse("PIN leaked: $clean", clean.contains("4829"))
        assertFalse("CVC leaked: $clean", clean.contains("999"))
        assertFalse("Phone leaked: $clean", clean.contains("661234567"))
        assertFalse("Amount leaked: $clean", clean.contains("85,000"))
        assertFalse("Token leaked: $clean", clean.contains("abcdefghijklmnopqrstuvwxyz"))
        assertFalse("Bearer leaked: $clean", clean.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse("SMS body leaked: $clean", clean.contains("Virement 5000 DA"))
        assertTrue(clean.contains("[email]"))
        assertTrue(clean.contains("[redacted]"))
    }

    @Test
    fun sanitizeStackTraceKeepsFramePathsWhileRedactingSecretsAndBoundingSize() {
        val stack = buildString {
            appendLine("java.lang.IllegalStateException: Failed token=secretvalue123456")
            appendLine("    at com.example.cloud.VaultixCloudRepository.pushPrimary(VaultixCloudRepository.kt:120)")
            repeat(80) { idx ->
                appendLine("    at com.example.fake.Frame$idx(File.kt:$idx)")
            }
        }
        val clean = ErrorSanitizer.sanitizeStackTrace(stack)
        assertTrue(clean.contains("com.example.cloud.VaultixCloudRepository.pushPrimary"))
        assertFalse(clean.contains("secretvalue123456"))
        assertTrue(clean.length <= ErrorSanitizer.MAX_STACK_LEN)
        assertEquals(
            "at com.example.cloud.VaultixCloudRepository.pushPrimary(VaultixCloudRepository.kt:120)",
            ErrorSanitizer.extractTopAppFrame(clean)
        )
    }

    @Test
    fun emailValidationAndFingerprintBehavior() {
        assertTrue(ErrorSanitizer.isValidEmail("  Charfeddine23aa@gmail.com  "))
        assertEquals("charfeddine23aa@gmail.com", ErrorSanitizer.normalizeEmail("  Charfeddine23aa@gmail.com "))
        assertFalse(ErrorSanitizer.isValidEmail("not-an-email"))
        assertFalse(ErrorSanitizer.isValidEmail("a@b"))
        assertFalse(ErrorSanitizer.isValidEmail("user @gmail.com"))

        val fp1 = ErrorSanitizer.computeFingerprint("NullPointerException", "at com.example.A.b(A.kt:10)", "cards")
        val fp2 = ErrorSanitizer.computeFingerprint("nullpointerexception", "at com.example.A.b(A.kt:10)", "CARDS")
        assertEquals(fp1, fp2)
        assertEquals(16, fp1.length)
    }
}
