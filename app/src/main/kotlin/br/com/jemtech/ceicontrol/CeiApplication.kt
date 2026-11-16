package br.com.jemtech.ceicontrol

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import br.com.jemtech.ceicontrol.data.ApiClient
import br.com.jemtech.ceicontrol.data.TokenStore

/** Um único cliente da API para o app inteiro (um único estado de sessão). */
class CeiApplication : Application() {
  lateinit var api: ApiClient
    private set

  override fun onCreate() {
    super.onCreate()
    api = ApiClient(BuildConfig.API_URL, TokenStore(this))
  }
}

@Composable
fun rememberApi(): ApiClient = (LocalContext.current.applicationContext as CeiApplication).api
