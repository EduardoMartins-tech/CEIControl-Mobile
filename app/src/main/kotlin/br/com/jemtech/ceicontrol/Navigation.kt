package br.com.jemtech.ceicontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import br.com.jemtech.ceicontrol.data.ApiClient
import br.com.jemtech.ceicontrol.data.Contato
import br.com.jemtech.ceicontrol.data.EstadoSessao
import br.com.jemtech.ceicontrol.data.Usuario
import br.com.jemtech.ceicontrol.ui.AgendaScreen
import br.com.jemtech.ceicontrol.ui.ContatosScreen
import br.com.jemtech.ceicontrol.ui.ConversaScreen
import br.com.jemtech.ceicontrol.ui.Destino
import br.com.jemtech.ceicontrol.ui.FornecedoresScreen
import br.com.jemtech.ceicontrol.ui.LoginScreen
import br.com.jemtech.ceicontrol.ui.NovoEventoScreen
import br.com.jemtech.ceicontrol.ui.PainelScreen
import br.com.jemtech.ceicontrol.ui.ProdutosScreen
import kotlinx.coroutines.launch

/** Raiz do app: sem sessão mostra o login; com sessão, a navegação da área logada. */
@Composable
fun MainNavigation() {
  val api = rememberApi()
  val estado by api.estado.collectAsStateWithLifecycle()

  // Só na primeira abertura (o estado vive no Application e sobrevive à rotação)
  LaunchedEffect(Unit) { if (api.estado.value is EstadoSessao.Verificando) api.restaurarSessao() }

  when (val e = estado) {
    EstadoSessao.Verificando -> Column(
      Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text("CEIControl®", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      CircularProgressIndicator()
    }
    EstadoSessao.Deslogado -> LoginScreen(api)
    // key: trocar de usuário recomeça a navegação do zero
    is EstadoSessao.Logado -> key(e.usuario.id) { AreaLogada(api, e.usuario) }
  }
}

@Composable
private fun AreaLogada(api: ApiClient, usuario: Usuario) {
  val pilha = rememberNavBackStack(Painel)
  val escopo = rememberCoroutineScope()
  val voltar: () -> Unit = { pilha.removeLastOrNull() }

  NavDisplay(
    backStack = pilha,
    onBack = { pilha.removeLastOrNull() },
    entryProvider = entryProvider {
      entry<Painel> {
        PainelScreen(
          usuario = usuario,
          onAbrir = { destino ->
            pilha.add(
              when (destino) {
                Destino.Agenda -> Agenda
                Destino.Chat -> Contatos
                Destino.Produtos -> Produtos
                Destino.Fornecedores -> Fornecedores
              },
            )
          },
          onSair = { escopo.launch { api.logout() } },
        )
      }
      entry<Agenda> { AgendaScreen(api, usuario, onVoltar = voltar, onNovoEvento = { pilha.add(NovoEvento) }) }
      entry<NovoEvento> { NovoEventoScreen(api, onVoltar = voltar, onCriado = voltar) }
      entry<Contatos> { ContatosScreen(api, onVoltar = voltar, onAbrir = { c -> pilha.add(Conversa(c.id, c.nome, c.perfil)) }) }
      entry<Conversa> { k -> ConversaScreen(api, Contato(k.id, k.nome, k.perfil), onVoltar = voltar) }
      entry<Produtos> { ProdutosScreen(api, usuario.perfil, onVoltar = voltar) }
      entry<Fornecedores> { FornecedoresScreen(api, onVoltar = voltar) }
    },
  )
}
