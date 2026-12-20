package app.teil.domain

import kotlin.random.Random

data class ParsedInvite(
  val householdId: String,
  val inviteCode: String,
)

/**
 * Pure-Kotlin encoder/decoder for Teil QR household invites (`teil://join?h=<id>&c=<code>`)
 * and readable manual invite codes.
 */
object InviteLinkCodec {
  private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

  fun generateInviteCode(random: Random = Random.Default): String {
    fun block() = (1..4).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
    return "${block()}-${block()}-${block()}"
  }

  fun encode(householdId: String, inviteCode: String): String =
    "teil://join?h=${householdId.trim()}&c=${inviteCode.trim()}"

  fun decode(raw: String): ParsedInvite? {
    val text = raw.trim()
    if (text.isEmpty()) return null

    if (text.startsWith("teil://", ignoreCase = true) || text.contains("h=")) {
      val query = text.substringAfter("?", missingDelimiterValue = text)
      val params = query.split("&").mapNotNull { part ->
        val idx = part.indexOf('=')
        if (idx <= 0) null else part.substring(0, idx).lowercase() to part.substring(idx + 1).trim()
      }.toMap()
      val h = params["h"].orEmpty()
      val c = params["c"].orEmpty()
      if (h.isNotBlank() && c.length in 8..32) {
        return ParsedInvite(householdId = h, inviteCode = c)
      }
      return null
    }

    // Fallback manual format: "<householdId>:<inviteCode>" or "<householdId> <inviteCode>"
    val parts = text.split(":", " ", "\n").map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.size == 2 && parts[1].length in 8..32) {
      return ParsedInvite(householdId = parts[0], inviteCode = parts[1])
    }
    return null
  }
}
