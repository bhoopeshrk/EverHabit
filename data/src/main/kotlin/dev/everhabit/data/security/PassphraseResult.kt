package dev.everhabit.data.security

/**
 * Outcome of asking for the database passphrase. A failed unwrap is never converted into a fresh
 * key: the app must fail closed instead of opening an empty database over existing user data.
 */
sealed interface PassphraseResult {

    class Available(val passphrase: ByteArray) : PassphraseResult

    data class Unavailable(
        val reason: Reason,
        val detail: String? = null,
    ) : PassphraseResult

    enum class Reason {
        KEYSTORE_KEY_MISSING,
        ENVELOPE_MISSING,
        ENVELOPE_MALFORMED,
        UNWRAP_FAILED,
        KEYSTORE_ERROR,
    }
}
