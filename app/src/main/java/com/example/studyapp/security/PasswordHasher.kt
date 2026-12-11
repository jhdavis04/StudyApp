package com.example.studyapp.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Salted, slow password hashing with PBKDF2-HMAC-SHA256 (built into Android, API 26+).
 * Click the link at the bottom of this comment to see what those mean.
 *
 * Stored format:  pbkdf2_sha256$<iterations>$<salt base64>$<hash base64>
 *
 * The iteration count and salt are saved inside the string, so verify() keeps working
 * on old hashes even if ITERATIONS is changed later.
 *
 * Hashing is deliberately slow (a few hundred ms), so call it off the main thread.
 *
 * Source:
 *      OWASP Password Storage Cheat Sheet: PBKDF2 parameters and salting
 *      https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
 */

object PasswordHasher {
    private const val PREFIX = "pbkdf2_sha256"
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"   // API 26+
    private const val ITERATIONS = 600_000   // OWASP's recommended count for PBKDF2-HMAC-SHA256
    private const val SALT_BYTES = 16        // 128 bits, the NIST minimum
    private const val HASH_BITS = 256        // matches SHA-256's output size

    // Cryptographically secure random generator for salts
    private val random = SecureRandom()

    /** Hashes a password with a fresh random salt. Same password -> different output every time. */
    fun hash(password: String): String {
        // A unique random salt per password defeats precomputed lookup tables
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val hash = pbkdf2(password, salt, ITERATIONS, HASH_BITS)
        val b64 = Base64.getEncoder()   // java.util.Base64, API 26+
        return "$PREFIX\$$ITERATIONS\$${b64.encodeToString(salt)}\$${b64.encodeToString(hash)}"
    }

    /** True if [password] matches a string produced by [hash]. Malformed input returns false. */
    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split('$')
        if (parts.size != 4 || parts[0] != PREFIX) return false

        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations <= 0) return false

        val (salt, expected) = try {
            val b64 = Base64.getDecoder()
            b64.decode(parts[2]) to b64.decode(parts[3])
        } catch (e: IllegalArgumentException) {   // thrown on invalid Base64
            return false
        }
        if (salt.isEmpty() || expected.isEmpty()) return false

        // Re-derive with the same salt and iteration count, then compare
        val actual = pbkdf2(password, salt, iterations, expected.size * 8)
        // Constant-time comparison, so timing doesn't leak how many bytes matched
        return MessageDigest.isEqual(actual, expected)
    }

    // PBKDF2(PRF = HMAC-SHA256, password, salt, iterations, key length) as defined in
    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int, bits: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, bits)
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()   // wipe the copied password chars from memory
        }
    }
}
