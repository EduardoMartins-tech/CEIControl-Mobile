package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.jemtech.ceicontrol.data.ApiClient
import br.com.jemtech.ceicontrol.data.ROTULO_PERFIL
import br.com.jemtech.ceicontrol.data.Usuario
import br.com.jemtech.ceicontrol.data.mensagemAmigavel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Gestão de Usuários (só admin): lista; toque para editar, "+" para cadastrar.
class UsuariosViewModel(private val api: ApiClient) : ViewModel() {
  private val _carga = MutableStateFlow<Carga<List<Usuario>>>(Carga.Carregando)
  val carga = _carga.asStateFlow()

  fun carregar() {
    if (_carga.value !is Carga.Ok) _carga.value = Carga.Carregando
    viewModelScope.launch {
      _carga.value = try { Carga.Ok(api.usuarios()) } catch (e: Exception) { Carga.Erro(e.mensagemAmigavel()) }
    }
  }
}

@Composable
fun UsuariosScreen(api: ApiClient, onVoltar: () -> Unit, onEditar: (Usuario?) -> Unit) {
  val vm: UsuariosViewModel = viewModel(key = "usuarios") { UsuariosViewModel(api) }
  val carga by vm.carga.collectAsStateWithLifecycle()
  androidx.compose.runtime.LaunchedEffect(Unit) { vm.carregar() }

  Tela(
    titulo = "Gestão de Usuários",
    onVoltar = onVoltar,
    principal = true,
    botaoFlutuante = { BotaoNovo("Novo usuário") { onEditar(null) } },
  ) { padding ->
    Box(Modifier.padding(padding).fillMaxSize()) {
      ConteudoCarga(carga, onTentarDeNovo = vm::carregar) { lista ->
        if (lista.isEmpty()) Vazio("Nenhum usuário cadastrado.")
        else LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items(lista, key = { it.id }) { u ->
            val cores = MaterialTheme.colorScheme
            val (fundo, cor) = when (u.perfil) {
              "admin" -> cores.primaryContainer to cores.primary
              "usuario" -> cores.secondaryContainer to cores.secondary
              else -> cores.tertiaryContainer to cores.tertiary
            }
            Card(
              onClick = { onEditar(u) },
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = cores.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                  Text(u.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text(u.email, style = MaterialTheme.typography.bodySmall, color = cores.onSurfaceVariant)
                }
                Etiqueta(ROTULO_PERFIL[u.perfil] ?: u.perfil, fundo, cor)
              }
            }
          }
        }
      }
    }
  }
}
