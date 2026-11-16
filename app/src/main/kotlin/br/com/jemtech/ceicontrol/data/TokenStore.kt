package br.com.jemtech.ceicontrol.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Guarda o refresh token CIFRADO (AES-GCM) com uma chave do Android Keystore.
 * A chave fica no hardware seguro do aparelho e nunca sai dele; nas preferências
 * só fica o texto cifrado. O access token não é salvo: vive só na memória.
 */
class TokenStore(context: Context) {
  private val prefs = context.getSharedPreferences("sessao", Context.MODE_PRIVATE)

  private fun chave(): SecretKey {
    val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
    val gerador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    gerador.init(
      KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build(),
    )
    return gerador.generateKey()
  }

  fun salvar(refreshToken: String) {
    val cifra = Cipher.getInstance(TRANSFORMACAO).apply { init(Cipher.ENCRYPT_MODE, chave()) }
    val cifrado = cifra.doFinal(refreshToken.toByteArray(Charsets.UTF_8))
    prefs.edit()
      .putString(K_IV, Base64.encodeToString(cifra.iv, Base64.NO_WRAP))
      .putString(K_TOKEN, Base64.encodeToString(cifrado, Base64.NO_WRAP))
      .apply()
  }

  fun ler(): String? {
    val iv = prefs.getString(K_IV, null) ?: return null
    val token = prefs.getString(K_TOKEN, null) ?: return null
    return try {
      val cifra = Cipher.getInstance(TRANSFORMACAO).apply {
        init(Cipher.DECRYPT_MODE, chave(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
      }
      String(cifra.doFinal(Base64.decode(token, Base64.NO_WRAP)), Charsets.UTF_8)
    } catch (e: Exception) {
      limpar() // chave perdida ou dado adulterado: força novo login
      null
    }
  }

  fun limpar() {
    prefs.edit().remove(K_IV).remove(K_TOKEN).apply()
  }

  private companion object {
    const val ALIAS = "ceicontrol_refresh_token"
    const val TRANSFORMACAO = "AES/GCM/NoPadding"
    const val K_IV = "rt_iv"
    const val K_TOKEN = "rt"
  }
}
