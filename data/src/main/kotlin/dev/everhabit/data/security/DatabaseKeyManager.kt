package dev.everhabit.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Produces the SQLCipher passphrase for the app database.
 *
 * - 32 random bytes from [SecureRandom], never derived from user input.
 * - Wrapped with a non-exportable AndroidKeyStore AES-256-GCM key.
 * - Only `version | ivLength | iv | ciphertext` is persisted. The raw passphrase is never written
 *   to preferences, logs, or the envelope file.
 * - Any unwrap failure returns [PassphraseResult.Unavailable]; the key is never silently replaced
 *   and no empty database is created over existing data.
 *
 * Validated by the Phase 0 spike (`spikes/encryption`).
 */
class DatabaseKeyManager(
    private val envelopeFile: File,
    private val databaseFile: File,
    private val keystore: KeyStore = loadAndroidKeyStore(),
    private val random: SecureRandom = SecureRandom(),
) {

    fun obtainPassphrase(): PassphraseResult = try {
        if (envelopeFile.exists()) {
            unwrapExistingEnvelope()
        } else {
            createFirstTimeEnvelope()
        }
    } catch (e: IOException) {
        PassphraseResult.Unavailable(PassphraseResult.Reason.KEYSTORE_ERROR, e.detailOrClass())
    } catch (e: GeneralSecurityException) {
        PassphraseResult.Unavailable(PassphraseResult.Reason.KEYSTORE_ERROR, e.detailOrClass())
    }

    private fun unwrapExistingEnvelope(): PassphraseResult {
        if (!keystore.containsAlias(KEY_ALIAS)) {
            return PassphraseResult.Unavailable(PassphraseResult.Reason.KEYSTORE_KEY_MISSING)
        }
        val envelope = runCatching { readEnvelope() }.getOrElse {
            return PassphraseResult.Unavailable(
                PassphraseResult.Reason.ENVELOPE_MALFORMED,
                it.detailOrClass(),
            )
        }
        val key = keystore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: return PassphraseResult.Unavailable(PassphraseResult.Reason.KEYSTORE_KEY_MISSING)

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, envelope.iv))
            PassphraseResult.Available(cipher.doFinal(envelope.wrapped))
        } catch (e: AEADBadTagException) {
            PassphraseResult.Unavailable(PassphraseResult.Reason.UNWRAP_FAILED, e.detailOrClass())
        } catch (e: GeneralSecurityException) {
            PassphraseResult.Unavailable(PassphraseResult.Reason.UNWRAP_FAILED, e.detailOrClass())
        }
    }

    private fun createFirstTimeEnvelope(): PassphraseResult {
        if (databaseFile.exists()) {
            return PassphraseResult.Unavailable(PassphraseResult.Reason.ENVELOPE_MISSING)
        }

        val key = existingOrNewKey()
        val passphrase = ByteArray(PASSPHRASE_SIZE_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        check(iv.size == IV_SIZE_BYTES) { "unexpected GCM IV size ${iv.size}" }
        writeEnvelope(iv, cipher.doFinal(passphrase))
        return PassphraseResult.Available(passphrase)
    }

    private fun existingOrNewKey(): SecretKey {
        if (keystore.containsAlias(KEY_ALIAS)) {
            return keystore.getKey(KEY_ALIAS, null) as SecretKey
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return generator.generateKey()
    }

    private fun readEnvelope(): Envelope {
        val bytes = envelopeFile.readBytes()
        require(bytes.size > HEADER_SIZE_BYTES) { "envelope too short: ${bytes.size}" }
        require(bytes[0].toInt() == FORMAT_VERSION) { "unknown format version ${bytes[0]}" }
        val ivLength = bytes[1].toInt() and 0xFF
        require(ivLength == IV_SIZE_BYTES) { "unexpected IV length $ivLength" }
        require(bytes.size > HEADER_SIZE_BYTES + ivLength) { "envelope truncated" }
        return Envelope(
            iv = bytes.copyOfRange(HEADER_SIZE_BYTES, HEADER_SIZE_BYTES + ivLength),
            wrapped = bytes.copyOfRange(HEADER_SIZE_BYTES + ivLength, bytes.size),
        )
    }

    private fun writeEnvelope(iv: ByteArray, wrapped: ByteArray) {
        val payload = ByteArray(HEADER_SIZE_BYTES + iv.size + wrapped.size)
        payload[0] = FORMAT_VERSION.toByte()
        payload[1] = iv.size.toByte()
        iv.copyInto(payload, HEADER_SIZE_BYTES)
        wrapped.copyInto(payload, HEADER_SIZE_BYTES + iv.size)

        envelopeFile.parentFile?.mkdirs()
        val temp = File(envelopeFile.parentFile, envelopeFile.name + ".tmp")
        temp.writeBytes(payload)
        if (!temp.renameTo(envelopeFile)) {
            envelopeFile.delete()
            check(temp.renameTo(envelopeFile)) { "could not persist key envelope" }
        }
    }

    private data class Envelope(val iv: ByteArray, val wrapped: ByteArray)

    companion object {
        const val KEY_ALIAS = "everhabit_db_wrap_v1"
        const val PASSPHRASE_SIZE_BYTES = 32

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_SIZE_BYTES = 12
        private const val FORMAT_VERSION = 1
        private const val HEADER_SIZE_BYTES = 2

        fun envelopeFile(filesDir: File): File = File(filesDir, "dbkey.bin")

        fun loadAndroidKeyStore(): KeyStore =
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }
}

private fun Throwable.detailOrClass(): String = message ?: this::class.java.simpleName
