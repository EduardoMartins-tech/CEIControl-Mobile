package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import br.com.jemtech.ceicontrol.data.ApiClient
import br.com.jemtech.ceicontrol.data.mensagemAmigavel
import br.com.jemtech.ceicontrol.ui.theme.VerdeEscuro
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(api: ApiClient) {
  var email by remember { mutableStateOf("") }
  var senha by remember { mutableStateOf("") }
  var mostrarSenha by remember { mutableStateOf(false) }
  var entrando by remember { mutableStateOf(false) }
  var erro by remember { mutableStateOf<String?>(null) }
  val escopo = rememberCoroutineScope()

  fun entrar() {
    if (email.isBlank() || senha.isBlank()) {
      erro = "Preencha o e-mail e a senha."
      return
    }
    entrando = true
    erro = null
    escopo.launch {
      try {
        api.login(email.trim(), senha.trim()) // o estado da sessão muda e o app vai para o painel
      } catch (e: Exception) {
        erro = e.mensagemAmigavel()
      } finally {
        entrando = false
      }
    }
  }

  Column(
    Modifier
      .fillMaxSize()
      .background(VerdeEscuro)
      .safeDrawingPadding()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(24.dp),
    verticalArrangement = Arrangement.Center,
  ) {
    Text("CEIControl®", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Text(
      "Gestão inteligente para uma educação transformadora.",
      color = Color.White.copy(alpha = 0.8f),
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
    )

    Card(
      Modifier.fillMaxWidth(),
      colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Entrar no Sistema", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("E-mail") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = senha,
          onValueChange = { senha = it },
          label = { Text("Senha") },
          singleLine = true,
          visualTransformation = if (mostrarSenha) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { entrar() }),
          trailingIcon = {
            TextButton(onClick = { mostrarSenha = !mostrarSenha }) { Text(if (mostrarSenha) "Ocultar" else "Mostrar") }
          },
          modifier = Modifier.fillMaxWidth(),
        )
        erro?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Button(onClick = { entrar() }, enabled = !entrando, modifier = Modifier.fillMaxWidth().height(48.dp)) {
          if (entrando) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
          else Text("Entrar na plataforma")
        }
      }
    }

    Spacer(Modifier.height(24.dp))
    // Rodapé igual ao do site: logos da JEMTech e da FATEC, juntos numa faixa branca
    // (os logos têm fundo branco próprio; soltos no verde pareciam colados)
    androidx.compose.material3.Surface(
      color = Color.White,
      shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
      modifier = Modifier.align(Alignment.CenterHorizontally),
    ) {
      androidx.compose.foundation.layout.Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        androidx.compose.foundation.Image(
          painter = androidx.compose.ui.res.painterResource(br.com.jemtech.ceicontrol.R.drawable.logo_jemtech),
          contentDescription = "Logo JEMTech",
          modifier = Modifier.height(40.dp),
        )
        androidx.compose.foundation.Image(
          painter = androidx.compose.ui.res.painterResource(br.com.jemtech.ceicontrol.R.drawable.logo_fatec),
          contentDescription = "Logo FATEC",
          modifier = Modifier.height(40.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)),
        )
      }
    }
    Text(
      "Powered by JEMTech & FATEC",
      color = Color.White.copy(alpha = 0.6f),
      style = MaterialTheme.typography.labelMedium,
      modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
    )
  }
}
