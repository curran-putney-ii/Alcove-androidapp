package com.example.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityUtils {
  private const val ITERATIONS = 100_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"

  // Unambiguous alphabet excluding 0, O, 1, I, L for easy reading & typing
  private const val CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
  private val secureRandom = SecureRandom()

  fun generateSalt(): String {
    val bytes = ByteArray(SALT_BYTES)
    secureRandom.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hashPassword(password: String, saltBase64: String): String {
    val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
    val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
    val factory = SecretKeyFactory.getInstance(ALGORITHM)
    val hash = factory.generateSecret(spec).encoded
    spec.clearPassword()
    return Base64.encodeToString(hash, Base64.NO_WRAP)
  }

  fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
    val candidateHash = hashPassword(password, saltBase64)
    return try {
      val a = Base64.decode(candidateHash, Base64.NO_WRAP)
      val b = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
      MessageDigest.isEqual(a, b)
    } catch (_: IllegalArgumentException) {
      false
    }
  }

  fun generateInviteCode(): String {
    val part1 = buildString(4) {
      repeat(4) { append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)]) }
    }
    val part2 = buildString(4) {
      repeat(4) { append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)]) }
    }
    return "ALV-$part1-$part2"
  }

  fun normalizeEmailInput(raw: String): String {
    val trimmed = raw.trim().lowercase()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.contains("@")) trimmed else "$trimmed${AlcoveConstants.DOMAIN_SUFFIX}"
  }

  fun normalizeHandleInput(raw: String): String {
    return raw.trim().lowercase().substringBefore("@").filter {
      it.isLetterOrDigit() || it == '.' || it == '_' || it == '-'
    }
  }

  fun isValidAlcoveHandle(handle: String): Boolean {
    if (handle.length < 2 || handle.length > 32) return false
    if (!handle.first().isLetterOrDigit() || !handle.last().isLetterOrDigit()) return false
    if (handle.contains("..")) return false
    return handle.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }
  }

  fun isValidAlcoveEmail(email: String): Boolean {
    val normalized = email.trim().lowercase()
    if (!normalized.endsWith(AlcoveConstants.DOMAIN_SUFFIX)) return false
    val handle = normalized.removeSuffix(AlcoveConstants.DOMAIN_SUFFIX)
    return isValidAlcoveHandle(handle)
  }

  fun normalizeInviteCode(raw: String): String {
    return raw.trim().uppercase().replace(" ", "")
  }

  fun computeSnippet(body: String): String {
    val collapsed = body.replace(Regex("\\s+"), " ").trim()
    return if (collapsed.length <= 140) collapsed else collapsed.take(140).trimEnd() + "…"
  }

  fun pickAvatarColorIndex(seed: String): Int {
    val hash = seed.lowercase().fold(0) { acc, c -> (acc * 31 + c.code) and 0x7FFFFFFF }
    return hash % 6
  }

  fun evaluatePasswordStrength(password: String): Int {
    if (password.isEmpty()) return 0
    var score = 0
    if (password.length >= 6) score++
    if (password.length >= 10) score++
    if (password.any { it.isDigit() } && password.any { it.isLetter() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++
    return score.coerceIn(1, 4)
  }
}
