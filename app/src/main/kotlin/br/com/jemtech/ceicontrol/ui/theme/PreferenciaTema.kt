package br.com.jemtech.ceicontrol.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Modo claro/escuro escolhido no menu (igual ao botão do site).
 * null = segue o tema do celular. Fica salvo entre aberturas do app.
 */
object PreferenciaTema {
  private const val ARQUIVO = "preferencias"
  private const val CHAVE = "tema_escuro"

  var escuro: Boolean? by mutableStateOf(null)
    private set

  fun carregar(context: Context) {
    val prefs = context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE)
    escuro = if (prefs.contains(CHAVE)) prefs.getBoolean(CHAVE, false) else null
  }

  fun definir(context: Context, valor: Boolean) {
    escuro = valor
    context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE).edit().putBoolean(CHAVE, valor).apply()
  }
}
