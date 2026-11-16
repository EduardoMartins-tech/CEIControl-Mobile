package br.com.jemtech.ceicontrol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import br.com.jemtech.ceicontrol.ui.theme.CEIControlTheme
import br.com.jemtech.ceicontrol.ui.theme.PreferenciaTema

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    PreferenciaTema.carregar(this)

    enableEdgeToEdge()
    setContent {
      // Escolha feita no menu; sem escolha, segue o tema do celular
      val escuro = PreferenciaTema.escuro ?: isSystemInDarkTheme()
      CEIControlTheme(darkTheme = escuro) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { MainNavigation() }
      }
    }
  }
}
