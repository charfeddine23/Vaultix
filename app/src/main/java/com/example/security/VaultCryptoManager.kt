package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.InvalidKeyException
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

fun List<Int>.toPatternHash(): String = joinToString("-")

/**
 * Cryptographic storage & credential-hashing helpers for Vaultix:
 * - Encrypts sensitive local credentials (Vault keys, CCP profiles, card PAN/CVC) at rest
 *   using Android Keystore AES-256-GCM when available, with seamless backward-compatibility
 *   for legacy plaintext values created before encryption was enabled.
 * - Salted SHA-256 hashing with constant-time comparison for unlock pattern verification.
 */
object VaultCryptoManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "SaleryPulseVaultAesKey_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val ENC_PREFIX = "v1_gcm$"
    private const val HASH_PREFIX = "sha256$"

    private val secureRandom = SecureRandom()

    @Volatile
    private var cachedAesKey: SecretKey? = null

    @Volatile
    var lastCryptoWarning: String? = null
        private set

    @Volatile
    var isPlaintextFallbackActive: Boolean = false
        private set

    fun encryptSensitive(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        if (plaintext.startsWith(ENC_PREFIX)) return plaintext
        val secretKey = getOrCreateAesKey() ?: run {
            isPlaintextFallbackActive = true
            return plaintext
        }
        return try {
            encryptWithKey(plaintext, secretKey).also { isPlaintextFallbackActive = false }
        } catch (firstError: Exception) {
            cachedAesKey = null
            if (firstError is KeyPermanentlyInvalidatedException ||
                firstError is InvalidKeyException ||
                firstError is UnrecoverableKeyException
            ) {
                deleteAesKeyEntry()
            }
            try {
                val refreshedKey = getOrCreateAesKey(forceRegenerate = firstError is KeyPermanentlyInvalidatedException)
                    ?: run {
                        isPlaintextFallbackActive = true
                        return plaintext
                    }
                encryptWithKey(plaintext, refreshedKey).also { isPlaintextFallbackActive = false }
            } catch (retryError: Exception) {
                isPlaintextFallbackActive = true
                recordCryptoWarning("Encryption failed, keeping plaintext fallback", retryError)
                plaintext
            }
        }
    }

    private fun encryptWithKey(plaintext: String, secretKey: SecretKey): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        lastCryptoWarning = null
        return "$ENC_PREFIX$ivB64$$ctB64"
    }

    fun decryptSensitive(stored: String): String = decryptSensitiveOrNull(stored).orEmpty()

    fun decryptSensitiveOrNull(stored: String): String? {
        if (stored.isEmpty()) return ""
        if (!stored.startsWith(ENC_PREFIX)) return stored // Legacy plaintext migration compatibility
        val payload = stored.removePrefix(ENC_PREFIX)
        val parts = payload.split('$')
        if (parts.size != 2) return null
        val secretKey = getOrCreateAesKey() ?: return null
        return try {
            decryptWithKey(parts[0], parts[1], secretKey)
        } catch (_: Exception) {
            cachedAesKey = null
            try {
                val refreshedKey = getOrCreateAesKey() ?: return null
                decryptWithKey(parts[0], parts[1], refreshedKey)
            } catch (e: Exception) {
                recordCryptoWarning("Decryption failed", e)
                null
            }
        }
    }

    private fun decryptWithKey(ivB64: String, ctB64: String, secretKey: SecretKey): String? {
        val iv = Base64.decode(ivB64, Base64.DEFAULT)
        if (iv.size != GCM_IV_BYTES) return null
        val ct = Base64.decode(ctB64, Base64.DEFAULT)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), StandardCharsets.UTF_8)
    }

    private fun deleteAesKeyEntry() {
        cachedAesKey = null
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
    }

    private fun getOrCreateAesKey(forceRegenerate: Boolean = false): SecretKey? {
        if (!forceRegenerate) {
            cachedAesKey?.let { return it }
        } else {
            deleteAesKeyEntry()
        }
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            if (!forceRegenerate) {
                try {
                    (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let {
                        cachedAesKey = it
                        return it
                    }
                } catch (_: UnrecoverableKeyException) {
                    keyStore.deleteEntry(KEY_ALIAS)
                }
            }

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey().also { cachedAesKey = it }
        } catch (e: Exception) {
            // Headless JVM unit test environments without AndroidKeyStore safely return null
            recordCryptoWarning("AndroidKeyStore unavailable", e)
            null
        }
    }

    private fun recordCryptoWarning(message: String, error: Exception) {
        lastCryptoWarning = "$message: ${error.javaClass.simpleName}"
        if (com.example.BuildConfig.DEBUG) {
            runCatching { android.util.Log.w("VaultCryptoManager", message, error) }
        }
    }

    fun isSaltedPatternHash(storedHash: String): Boolean = storedHash.startsWith(HASH_PREFIX)

    fun hashPattern(rawPattern: String): String {
        if (rawPattern.isBlank()) return ""
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val digest = sha256PatternBytes(salt, rawPattern)
        return "$HASH_PREFIX${salt.toHex()}$${digest.toHex()}"
    }

    fun verifyPattern(rawPattern: String, storedHash: String): Boolean {
        if (rawPattern.isBlank() || storedHash.isBlank()) return false
        if (!storedHash.startsWith(HASH_PREFIX)) {
            // Constant-time check for legacy raw stored patterns ("0-1-2-5-8")
            val candidateBytes = rawPattern.toByteArray(StandardCharsets.UTF_8)
            val storedBytes = storedHash.toByteArray(StandardCharsets.UTF_8)
            return MessageDigest.isEqual(candidateBytes, storedBytes)
        }
        val payload = storedHash.removePrefix(HASH_PREFIX)
        val parts = payload.split('$')
        if (parts.size != 2) return false
        val salt = parts[0].fromHexOrNull() ?: return false
        val expectedDigest = parts[1].fromHexOrNull() ?: return false
        val actualDigest = sha256PatternBytes(salt, rawPattern)
        return MessageDigest.isEqual(actualDigest, expectedDigest)
    }

    private fun sha256PatternBytes(salt: ByteArray, rawPattern: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update("VaultixPatternV1:".toByteArray(StandardCharsets.UTF_8))
        md.update(salt)
        md.update(rawPattern.toByteArray(StandardCharsets.UTF_8))
        return md.digest()
    }

    fun sha256Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(input.toByteArray(StandardCharsets.UTF_8)).toHex()
    }

    /**
     * Converts a cloud document ID (either `tx_123` / `debt_123` or an arbitrary Web string/UUID)
     * into a deterministic positive 63-bit Room primary key without 32-bit hash collisions.
     */
    fun stablePositiveEntityId(
        rawId: String,
        prefix: String,
        seenIds: MutableSet<Long>
    ): Long {
        val clean = rawId.trim()
        val numeric = clean.removePrefix(prefix).toLongOrNull()
        if (numeric != null && numeric > 0L && seenIds.add(numeric)) {
            return numeric
        }
        val md = MessageDigest.getInstance("SHA-256")
        var attempt = 0
        while (true) {
            val seed = if (attempt == 0) clean else "$clean#$attempt"
            val digest = md.digest(seed.toByteArray(StandardCharsets.UTF_8))
            var value = 0L
            for (i in 0 until 8) {
                value = (value shl 8) or (digest[i].toLong() and 0xFFL)
            }
            val positive = (value and Long.MAX_VALUE).let { if (it == 0L) 1L else it }
            if (seenIds.add(positive)) {
                return positive
            }
            attempt++
        }
    }

    fun isEncryptedBackupEnvelope(rawText: String): Boolean {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith("{")) return false
        return try {
            org.json.JSONObject(trimmed).optString("vaultixBackupFormat") == BACKUP_FORMAT_ID
        } catch (_: Exception) {
            false
        }
    }

    fun encryptBackupWithPassphrase(plaintextJson: String, passphrase: String): String {
        require(passphrase.isNotBlank()) { "Passphrase must not be blank" }
        val salt = ByteArray(BACKUP_SALT_BYTES)
        val iv = ByteArray(GCM_IV_BYTES)
        secureRandom.nextBytes(salt)
        secureRandom.nextBytes(iv)

        val key = deriveBackupKey(passphrase, salt, BACKUP_KDF_ITERATIONS)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(BACKUP_AAD.toByteArray(StandardCharsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintextJson.toByteArray(StandardCharsets.UTF_8))

        return org.json.JSONObject().apply {
            put("vaultixBackupFormat", BACKUP_FORMAT_ID)
            put("kdf", BACKUP_KDF_ALGO)
            put("iterations", BACKUP_KDF_ITERATIONS)
            put("saltB64", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("ivB64", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ciphertextB64", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }.toString(2)
    }

    fun decryptBackupWithPassphrase(envelopeJson: String, passphrase: String): String? {
        if (passphrase.isBlank()) return null
        val trimmed = envelopeJson.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_ENCRYPTED_ENVELOPE_CHARS) return null
        return try {
            val root = org.json.JSONObject(trimmed)
            if (root.optString("vaultixBackupFormat") != BACKUP_FORMAT_ID) return null
            val kdf = root.optString("kdf")
            if (kdf != BACKUP_KDF_ALGO) return null
            val iterations = root.optInt("iterations", 0)
            if (iterations !in 10_000..1_000_000) return null

            val salt = Base64.decode(root.getString("saltB64"), Base64.DEFAULT)
            val iv = Base64.decode(root.getString("ivB64"), Base64.DEFAULT)
            val ciphertext = Base64.decode(root.getString("ciphertextB64"), Base64.DEFAULT)
            if (salt.size != BACKUP_SALT_BYTES || iv.size != GCM_IV_BYTES || ciphertext.isEmpty()) {
                return null
            }

            val key = deriveBackupKey(passphrase, salt, iterations)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(BACKUP_AAD.toByteArray(StandardCharsets.UTF_8))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun deriveBackupKey(
        passphrase: String,
        salt: ByteArray,
        iterations: Int
    ): javax.crypto.spec.SecretKeySpec {
        val factory = javax.crypto.SecretKeyFactory.getInstance(BACKUP_KDF_ALGO)
        val spec = javax.crypto.spec.PBEKeySpec(
            passphrase.toCharArray(),
            salt,
            iterations,
            BACKUP_KEY_BITS
        )
        val keyBytes = try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
    }

    fun isCloudSecretsEnvelope(rawText: String): Boolean {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith("{")) return false
        return try {
            org.json.JSONObject(trimmed).optString("vaultixCloudSecretsFormat") == CLOUD_SECRETS_FORMAT_ID
        } catch (_: Exception) {
            false
        }
    }

    fun encryptCloudVaultSecrets(plaintextJson: String, uid: String): String {
        val cleanUid = uid.trim()
        require(cleanUid.isNotEmpty()) { "UID must not be blank" }
        val salt = ByteArray(BACKUP_SALT_BYTES)
        val iv = ByteArray(GCM_IV_BYTES)
        secureRandom.nextBytes(salt)
        secureRandom.nextBytes(iv)

        val key = deriveCloudUidKey(cleanUid, salt)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD("$CLOUD_SECRETS_AAD_PREFIX:$cleanUid".toByteArray(StandardCharsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintextJson.toByteArray(StandardCharsets.UTF_8))

        return org.json.JSONObject().apply {
            put("vaultixCloudSecretsFormat", CLOUD_SECRETS_FORMAT_ID)
            put("saltB64", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("ivB64", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ciphertextB64", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }.toString()
    }

    fun decryptCloudVaultSecrets(envelopeJson: String, uid: String): String? {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return null
        val trimmed = envelopeJson.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_ENCRYPTED_ENVELOPE_CHARS) return null
        return try {
            val root = org.json.JSONObject(trimmed)
            if (root.optString("vaultixCloudSecretsFormat") != CLOUD_SECRETS_FORMAT_ID) return null
            val salt = Base64.decode(root.getString("saltB64"), Base64.DEFAULT)
            val iv = Base64.decode(root.getString("ivB64"), Base64.DEFAULT)
            val ciphertext = Base64.decode(root.getString("ciphertextB64"), Base64.DEFAULT)
            if (salt.size != BACKUP_SALT_BYTES || iv.size != GCM_IV_BYTES || ciphertext.isEmpty()) {
                return null
            }
            val key = deriveCloudUidKey(cleanUid, salt)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD("$CLOUD_SECRETS_AAD_PREFIX:$cleanUid".toByteArray(StandardCharsets.UTF_8))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun encryptCloudText(plaintext: String, uid: String): String {
        if (plaintext.isEmpty()) return ""
        val cleanUid = uid.trim()
        require(cleanUid.isNotEmpty()) { "UID must not be blank" }
        val salt = ByteArray(BACKUP_SALT_BYTES)
        val iv = ByteArray(GCM_IV_BYTES)
        secureRandom.nextBytes(salt)
        secureRandom.nextBytes(iv)
        val key = deriveCloudUidKey(cleanUid, salt)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD("$CLOUD_TEXT_AAD_PREFIX:$cleanUid".toByteArray(StandardCharsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        return CLOUD_TEXT_PREFIX +
            Base64.encodeToString(salt, Base64.NO_WRAP) + "$" +
            Base64.encodeToString(iv, Base64.NO_WRAP) + "$" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    fun decryptCloudText(encoded: String, uid: String): String? {
        if (encoded.isEmpty()) return ""
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return null
        if (!encoded.startsWith(CLOUD_TEXT_PREFIX)) return encoded
        val parts = encoded.removePrefix(CLOUD_TEXT_PREFIX).split('$')
        if (parts.size != 3) return null
        return try {
            val salt = Base64.decode(parts[0], Base64.DEFAULT)
            val iv = Base64.decode(parts[1], Base64.DEFAULT)
            val ciphertext = Base64.decode(parts[2], Base64.DEFAULT)
            if (salt.size != BACKUP_SALT_BYTES || iv.size != GCM_IV_BYTES || ciphertext.isEmpty()) return null
            val key = deriveCloudUidKey(cleanUid, salt)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD("$CLOUD_TEXT_AAD_PREFIX:$cleanUid".toByteArray(StandardCharsets.UTF_8))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun encryptWebPinEnvelope(pin: String, uid: String): Map<String, Any> {
        val cleanPin = pin.trim()
        val cleanUid = uid.trim().ifEmpty { "guest" }
        require(cleanPin.length >= 4) { "Sync PIN must be at least 4 characters" }

        val salt = ByteArray(BACKUP_SALT_BYTES)
        val iv = ByteArray(GCM_IV_BYTES)
        secureRandom.nextBytes(salt)
        secureRandom.nextBytes(iv)

        val bits = deriveWebPinBits(cleanPin, salt, WEB_PIN_ITERATIONS)
        val verifier = try {
            MessageDigest.getInstance("SHA-256").apply {
                update(bits)
                update(cleanUid.toByteArray(StandardCharsets.UTF_8))
            }.digest()
        } catch (e: Exception) {
            bits.fill(0)
            throw e
        }

        val ct = try {
            val key = javax.crypto.spec.SecretKeySpec(bits, "AES")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(WEB_PIN_AAD.toByteArray(StandardCharsets.UTF_8))
            cipher.doFinal("{\"ok\":true}".toByteArray(StandardCharsets.UTF_8))
        } finally {
            bits.fill(0)
        }

        return mapOf(
            "format" to WEB_PIN_FORMAT_ID,
            "kdf" to WEB_PIN_KDF_ALGO,
            "iterations" to WEB_PIN_ITERATIONS,
            "saltB64" to Base64.encodeToString(salt, Base64.NO_WRAP),
            "ivB64" to Base64.encodeToString(iv, Base64.NO_WRAP),
            "ciphertextB64" to Base64.encodeToString(ct, Base64.NO_WRAP),
            "pinVerifierB64" to Base64.encodeToString(verifier, Base64.NO_WRAP),
            "updatedEpochMs" to System.currentTimeMillis()
        )
    }

    fun decryptWebPinEnvelope(pin: String, uid: String, envelope: Map<String, Any?>?): String? {
        if (envelope == null) return null
        val cleanPin = pin.trim()
        val cleanUid = uid.trim().ifEmpty { "guest" }
        if (cleanPin.isEmpty()) return null
        return try {
            if (envelope["format"] != WEB_PIN_FORMAT_ID) return null
            if (envelope["kdf"] != WEB_PIN_KDF_ALGO) return null
            val iterations = (envelope["iterations"] as? Number)?.toInt() ?: return null
            if (iterations !in 100_000..1_000_000) return null
            val salt = Base64.decode(envelope["saltB64"] as? String ?: return null, Base64.DEFAULT)
            val iv = Base64.decode(envelope["ivB64"] as? String ?: return null, Base64.DEFAULT)
            val ct = Base64.decode(envelope["ciphertextB64"] as? String ?: return null, Base64.DEFAULT)
            val expectedVerifier = Base64.decode(envelope["pinVerifierB64"] as? String ?: return null, Base64.DEFAULT)
            if (salt.size != BACKUP_SALT_BYTES || iv.size != GCM_IV_BYTES || ct.isEmpty()) return null

            val bits = deriveWebPinBits(cleanPin, salt, iterations)
            try {
                val actualVerifier = MessageDigest.getInstance("SHA-256").apply {
                    update(bits)
                    update(cleanUid.toByteArray(StandardCharsets.UTF_8))
                }.digest()
                if (!MessageDigest.isEqual(actualVerifier, expectedVerifier)) return null
                val key = javax.crypto.spec.SecretKeySpec(bits, "AES")
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.updateAAD(WEB_PIN_AAD.toByteArray(StandardCharsets.UTF_8))
                String(cipher.doFinal(ct), StandardCharsets.UTF_8)
            } finally {
                bits.fill(0)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun deriveWebPinBits(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val factory = javax.crypto.SecretKeyFactory.getInstance(BACKUP_KDF_ALGO)
        val spec = javax.crypto.spec.PBEKeySpec(
            pin.toCharArray(),
            salt,
            iterations,
            BACKUP_KEY_BITS
        )
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun deriveCloudUidKey(uid: String, salt: ByteArray): javax.crypto.spec.SecretKeySpec {
        val hmac = javax.crypto.Mac.getInstance("HmacSHA256")
        hmac.init(javax.crypto.spec.SecretKeySpec(salt, "HmacSHA256"))
        val prk = hmac.doFinal(("$CLOUD_KEY_CONTEXT:$uid").toByteArray(StandardCharsets.UTF_8))
        hmac.init(javax.crypto.spec.SecretKeySpec(prk, "HmacSHA256"))
        val okm = hmac.doFinal(byteArrayOf(0x01))
        return javax.crypto.spec.SecretKeySpec(okm, "AES")
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHexOrNull(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { idx ->
                substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }

    private const val BACKUP_FORMAT_ID = "VAULTIX_ENC_V1"
    private const val BACKUP_KDF_ALGO = "PBKDF2WithHmacSHA256"
    private const val BACKUP_KDF_ITERATIONS = 120_000
    private const val BACKUP_SALT_BYTES = 16
    private const val BACKUP_KEY_BITS = 256
    private const val BACKUP_AAD = "VaultixBackupV1"
    private const val MAX_ENCRYPTED_ENVELOPE_CHARS = 14 * 1024 * 1024

    private const val WEB_PIN_FORMAT_ID = "VAULTIX_WEB_GCM_V1"
    private const val WEB_PIN_KDF_ALGO = "PBKDF2-SHA256"
    private const val WEB_PIN_ITERATIONS = 150_000
    private const val WEB_PIN_AAD = "vaultix:web:v1:aes-256-gcm"

    private const val CLOUD_SECRETS_FORMAT_ID = "VAULTIX_CLOUD_SECRETS_V1"
    private const val CLOUD_SECRETS_AAD_PREFIX = "VaultixCloudSecretsV1"
    private const val CLOUD_TEXT_PREFIX = "v1_cloud$"
    private const val CLOUD_TEXT_AAD_PREFIX = "VaultixCloudTextV1"
    private const val CLOUD_KEY_CONTEXT = "VaultixCloudEnvelopeDomainV1"
}
