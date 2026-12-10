package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

object PasswordHasher {
  private const val ITERATIONS = 10_000
  private const val SALT_BYTES = 16

  fun generateSalt(): String {
    val bytes = ByteArray(SALT_BYTES)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hashPassword(password: String, saltBase64: String): String {
    val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
    val md = MessageDigest.getInstance("SHA-256")
    md.update(salt)
    var digest = md.digest(password.toByteArray(Charsets.UTF_8))
    repeat(ITERATIONS - 1) {
      md.reset()
      digest = md.digest(digest)
    }
    return Base64.encodeToString(digest, Base64.NO_WRAP)
  }

  fun verifyPassword(password: String, saltBase64: String, expectedHash: String): Boolean {
    val computed = hashPassword(password, saltBase64)
    val a = computed.toByteArray(Charsets.UTF_8)
    val b = expectedHash.toByteArray(Charsets.UTF_8)
    return MessageDigest.isEqual(a, b)
  }
}
