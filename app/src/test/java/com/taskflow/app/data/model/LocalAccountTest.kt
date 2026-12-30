package com.taskflow.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class LocalAccountTest {

    @Test
    fun generateProducesValidEightDigitIdInRange() {
        val random = Random(42L)
        repeat(50) {
            val id = AccountIds.generate(random)
            assertTrue("Expected valid 8-digit ID, got: $id", AccountIds.isValid(id))
            val value = id.toInt()
            assertTrue(value in 10_000_000..99_999_999)
        }
    }

    @Test
    fun isValidAndNormalizeDigitsEnforceEightDigits() {
        assertTrue(AccountIds.isValid("12345678"))
        assertTrue(AccountIds.isValid(" 87654321 "))
        assertFalse(AccountIds.isValid("1234567"))
        assertFalse(AccountIds.isValid("123456789"))
        assertFalse(AccountIds.isValid("1234abcd"))
        assertEquals("12345678", AccountIds.normalizeDigits("12-34a56 7899"))
        assertEquals("1234 5678", AccountIds.formatSpaced("12345678"))
        assertEquals("123", AccountIds.formatSpaced("123"))
    }

    @Test
    fun formatAndParseMemberHandleNamedIdAndLegacyPlainName() {
        val formatted = AccountIds.formatMember("Kina Vance", "48291034")
        assertEquals("Kina Vance (#48291034)", formatted)

        val parsed = AccountIds.parseMember(formatted)
        assertEquals("Kina Vance", parsed.name)
        assertEquals("48291034", parsed.accountId)

        val onlyId = AccountIds.parseMember("48291034")
        assertEquals("Anggota", onlyId.name)
        assertEquals("48291034", onlyId.accountId)

        val plain = AccountIds.parseMember("Arkline")
        assertEquals("Arkline", plain.name)
        assertNull(plain.accountId)

        val account = LocalAccount(accountId = "48291034", displayName = "Kina Vance")
        assertEquals("KV", account.initials)
        assertEquals("Kina Vance (#48291034)", account.memberLabel)
    }
}
