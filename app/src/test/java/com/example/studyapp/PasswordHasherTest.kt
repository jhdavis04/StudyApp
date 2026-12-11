package com.example.studyapp

import com.example.studyapp.security.PasswordHasher
import com.example.studyapp.viewmodel.SEED_PASSWORD_HASH
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local unit tests for PasswordHasher. Can't see the visible hashed passwords,
 * so making a few tests felt appropriate.
 *
 * Source:
 *      Android Developers, "Build local unit tests" (src/test/, JUnit 4)
 *      https://developer.android.com/training/testing/local-tests
 *
 *      & same one from PasswordHasher.kt
 */

class PasswordHasherTest {
    @Test
    fun correctPassword_verifies() {
        val hash = PasswordHasher.hash("CdawgSaldivar")
        assertTrue(PasswordHasher.verify("CdawgSaldivar", hash))
    }

    @Test
    fun wrongPassword_fails() {
        val hash = PasswordHasher.hash("CdawgSaldivar")
        assertFalse(PasswordHasher.verify("BdawgSaldivar", hash))
        assertFalse(PasswordHasher.verify("Cdawgsaldivar", hash))   // case matters
    }

    @Test
    fun hash_isNotPlainText() {
        val hash = PasswordHasher.hash("CdawgSaldivar")
        assertFalse(hash.contains("CdawgSaldivar"))
    }

    // Same password hashed twice must differ, because each hash gets its own salt 
    @Test
    fun samePassword_getsDifferentSalt() {
        assertNotEquals(PasswordHasher.hash("CdawgSaldivar"), PasswordHasher.hash("CdawgSaldivar"))
    }

    @Test
    fun malformedStoredHash_returnsFalse() {
        assertFalse(PasswordHasher.verify("1234", "1234"))                    // old plain-text style
        assertFalse(PasswordHasher.verify("1234", ""))
        assertFalse(PasswordHasher.verify("1234", "pbkdf2_sha256\$abc\$x\$y"))  // bad iteration count
        assertFalse(PasswordHasher.verify("1234", "pbkdf2_sha256\$1\$!!\$??"))  // bad base64
    }

    // Guards the precomputed hash in MainViewModel so the "Ed" test login keeps working
    @Test
    fun seededTestAccountHash_matches1234() {
        assertTrue(PasswordHasher.verify("1234", SEED_PASSWORD_HASH))
    }
}