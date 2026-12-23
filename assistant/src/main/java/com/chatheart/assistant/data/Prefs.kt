package com.chatheart.assistant.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.chatheart.assistant.claude.ClaudeChat
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** App settings. The API key is encrypted with a key that never leaves the Android Keystore. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("assistant", Context.MODE_PRIVATE)

    var apiKey: String
        get() = sp.getString(KEY_API, null)?.let { decrypt(it) } ?: ""
        set(value) {
            sp.edit().putString(KEY_API, if (value.isBlank()) null else encrypt(value.trim())).apply()
        }

    var model: String
        get() = sp.getString(KEY_MODEL, null) ?: ClaudeChat.MODELS.first().first
        set(value) = sp.edit().putString(KEY_MODEL, value).apply()

    var frameColor: Int
        get() = sp.getInt(KEY_COLOR, COLORS.first().first)
        set(value) = sp.edit().putInt(KEY_COLOR, value).apply()

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val data = Base64.encodeToString(cipher.doFinal(plain.toByteArray()), Base64.NO_WRAP)
        return "$iv:$data"
    }

    private fun decrypt(stored: String): String? = try {
        val (iv, data) = stored.split(":", limit = 2)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
        String(cipher.doFinal(Base64.decode(data, Base64.NO_WRAP)))
    } catch (e: Exception) {
        null
    }

    companion object {
        private const val KEY_API = "api_key_enc"
        private const val KEY_MODEL = "model"
        private const val KEY_COLOR = "frame_color"
        private const val ALIAS = "assistant_api_key"

        val COLORS = listOf(
            0xFFFFC107.toInt() to "เหลือง",
            0xFFFF7A1A.toInt() to "ส้ม",
            0xFF29B6F6.toInt() to "ฟ้า",
            0xFFFF4FA3.toInt() to "ชมพู",
            0xFF4CE07A.toInt() to "เขียว",
        )
    }
}
