package com.taskflow.app.data.model

import java.security.SecureRandom
import java.util.Random

data class LocalAccount(
    val accountId: String,
    val displayName: String = DEFAULT_NAME,
    val role: String = "",
    val avatarColorHex: Long = DEFAULT_COLOR,
    val authToken: String = ""
) {
    val initials: String
        get() {
            val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                parts.isEmpty() -> "TF"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
            }
        }

    val memberLabel: String
        get() = AccountIds.formatMember(displayName, accountId)

    companion object {
        const val DEFAULT_NAME = "Pengguna TaskFlow"
        const val DEFAULT_COLOR = 0xFF6735E8L
    }
}

data class PlanMember(
    val name: String,
    val accountId: String?
) {
    fun format(): String = AccountIds.formatMember(name, accountId)
}

object AccountIds {
    private val EIGHT_DIGITS = Regex("^\\d{8}$")
    private val MEMBER_WITH_ID = Regex("""^(.+?)\s*\(#(\d{8})\)$""")

    fun isValid(raw: String): Boolean = EIGHT_DIGITS.matches(raw.trim())

    fun normalizeDigits(raw: String): String = raw.filter { it.isDigit() }.take(8)

    fun generate(random: Random = SecureRandom()): String =
        (10_000_000 + random.nextInt(90_000_000)).toString()

    fun generateAuthToken(random: Random = SecureRandom()): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun formatSpaced(id: String): String {
        val clean = id.trim()
        return if (isValid(clean)) "${clean.take(4)} ${clean.takeLast(4)}" else clean
    }

    fun formatMember(name: String, accountId: String?): String {
        val cleanName = name.trim()
        val cleanId = accountId?.trim()?.takeIf(::isValid)
        return when {
            cleanName.isNotEmpty() && cleanId != null -> "$cleanName (#$cleanId)"
            cleanId != null -> "Anggota (#$cleanId)"
            else -> cleanName
        }
    }

    fun parseMember(raw: String): PlanMember {
        val trimmed = raw.trim()
        val match = MEMBER_WITH_ID.matchEntire(trimmed)
        if (match != null) {
            return PlanMember(name = match.groupValues[1].trim(), accountId = match.groupValues[2])
        }
        if (isValid(trimmed)) {
            return PlanMember(name = "Anggota", accountId = trimmed)
        }
        return PlanMember(name = trimmed, accountId = null)
    }
}
