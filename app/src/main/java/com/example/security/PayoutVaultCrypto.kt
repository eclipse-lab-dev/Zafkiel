package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local AES-256-GCM encryption helper backed by AndroidKeyStore.
 * Prepends the unique random 12-byte IV directly to each ciphertext blob.
 */
class PayoutVaultCrypto {
  private val keyStore: KeyStore? by lazy {
    runCatching { KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) } }.getOrNull()
  }

  private fun getOrCreateSecretKey(): SecretKey? {
    val ks = keyStore ?: return null
    val existing =
      runCatching { ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry }.getOrNull()
    if (existing != null) return existing.secretKey

    return runCatching {
      val keyGenerator =
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
      val spec =
        KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
          )
          .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
          .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
          .setKeySize(256)
          .setRandomizedEncryptionRequired(true)
          .build()
      keyGenerator.init(spec)
      keyGenerator.generateKey()
    }.getOrNull()
  }

  fun encrypt(plaintext: String): String? {
    if (plaintext.isEmpty()) return ""
    val key = getOrCreateSecretKey() ?: return null
    return runCatching {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, key)
      val iv = cipher.iv
      require(iv.size == IV_LENGTH_BYTES)
      val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
      val combined = ByteArray(iv.size + ciphertext.size)
      System.arraycopy(iv, 0, combined, 0, iv.size)
      System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
      Base64.encodeToString(combined, Base64.NO_WRAP)
    }.getOrNull()
  }

  fun decrypt(encodedBlob: String): String? {
    if (encodedBlob.isEmpty()) return ""
    val key = getOrCreateSecretKey() ?: return null
    return runCatching {
      val combined = Base64.decode(encodedBlob, Base64.NO_WRAP)
      if (combined.size <= IV_LENGTH_BYTES) return null
      val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
      val ciphertext = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
      String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()
  }

  companion object {
    const val KEY_ALIAS = "zafkiel_payout_vault_key"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128
  }
}
