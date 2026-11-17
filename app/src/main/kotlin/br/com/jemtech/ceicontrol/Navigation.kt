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
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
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
import br.com.jemtech.ceicontrol.ui.EventoFormScreen
import br.com.jemtech.ceicontrol.ui.FornecedorFormScreen
import br.com.jemtech.ceicontrol.ui.ProdutoFormScreen
import br.com.jemtech.ceicontrol.ui.ServicoFormScreen
import br.com.jemtech.ceicontrol.ui.UsuarioFormScreen
import br.com.jemtech.ceicontrol.ui.PainelScreen
import br.com.jemtech.ceicontrol.ui.ProdutosScreen
import kotlinx.coroutines.launch
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import br.com.jemtech.ceicontrol.ui.ItemMenu
import br.com.jemtech.ceicontrol.ui.LocalAbrirMenu
import br.com.jemtech.ceicontrol.ui.MenuLateral
import br.com.jemtech.ceicontrol.ui.UsuariosScreen
import br.com.jemtech.ceicontrol.ui.theme.PreferenciaTema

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
    is EstadoSessao.Logado -> key(e.usuario.id) { EscopoDaSessao { AreaLogada(api, e.usuario) } }
  }
}

/**
 * ViewModels presos à sessão, e não à Activity: ao sair (ou trocar de conta)
 * eles são descartados. Sem isso, contatos e conversas do usuário anterior
 * apareciam para o próximo a entrar no mesmo aparelho.
 */
@Composable
private fun EscopoDaSessao(conteudo: @Composable () -> Unit) {
  val dono = remember {
    object : ViewModelStoreOwner {
      override val viewModelStore = ViewModelStore()
    }
  }
  DisposableEffect(dono) { onDispose { dono.viewModelStore.clear() } }
  CompositionLocalProvider(LocalViewModelStoreOwner provides dono) { conteudo() }
}

@Composable
private fun AreaLogada(api: ApiClient, usuario: Usuario) {
  val pilha = rememberNavBackStack(Painel)
  val escopo = rememberCoroutineScope()
  val voltar: () -> Unit = { pilha.removeLastOrNull() }
  val gaveta = rememberDrawerState(DrawerValue.Closed)
  val contexto = LocalContext.current
  val escuro = PreferenciaTema.escuro ?: isSystemInDarkTheme()

  // Item do menu correspondente à tela principal aberta (para destacar no menu)
  val atual = when (pilha.lastOrNull { it !is Conversa && it !is FormEvento && it !is FormProduto && it !is FormServico && it !is FormFornecedor && it !is FormUsuario }) {
    Painel -> ItemMenu.Painel
    Usuarios -> ItemMenu.Usuarios
    Produtos -> ItemMenu.Produtos
    Fornecedores -> ItemMenu.Fornecedores
    Agenda -> ItemMenu.Agenda
    Contatos -> ItemMenu.Comunicacao
    else -> null
  }

  // Escolher no menu leva à tela principal, sempre "em cima" do painel (voltar = painel)
  fun irPara(item: ItemMenu) {
    pilha.clear()
    pilha.add(Painel)
    when (item) {
      ItemMenu.Painel -> Unit
      ItemMenu.Usuarios -> pilha.add(Usuarios)
      ItemMenu.Produtos -> pilha.add(Produtos)
      ItemMenu.Fornecedores -> pilha.add(Fornecedores)
      ItemMenu.Agenda -> pilha.add(Agenda)
      ItemMenu.Comunicacao -> pilha.add(Contatos)
    }
    escopo.launch { gaveta.close() }
  }

  ModalNavigationDrawer(
    drawerState = gaveta,
    drawerContent = {
      MenuLateral(
        usuario = usuario,
        atual = atual,
        escuro = escuro,
        onEscolher = ::irPara,
        onAlternarTema = { PreferenciaTema.definir(contexto, !escuro) },
        onSair = { escopo.launch { gaveta.close(); api.logout() } },
      )
    },
  ) {
    CompositionLocalProvider(LocalAbrirMenu provides { escopo.launch { gaveta.open() } }) {
      Navegacao(api, usuario, pilha, voltar, onSair = { escopo.launch { api.logout() } })
    }
  }
}

@Composable
private fun Navegacao(
  api: ApiClient,
  usuario: Usuario,
  pilha: androidx.navigation3.runtime.NavBackStack<androidx.navigation3.runtime.NavKey>,
  voltar: () -> Unit,
  onSair: () -> Unit,
) {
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
          onSair = onSair,
        )
      }
      entry<Agenda> {
        AgendaScreen(api, usuario, onVoltar = voltar, onNovoEvento = { pilha.add(FormEvento()) }, onEditarEvento = { pilha.add(FormEvento(it)) })
      }
      entry<FormEvento> { k -> EventoFormScreen(api, k.evento, onVoltar = voltar, onConcluido = voltar) }
      entry<Contatos> { ContatosScreen(api, onVoltar = voltar, onAbrir = { c -> pilha.add(Conversa(c.id, c.nome, c.perfil)) }) }
      entry<Conversa> { k -> ConversaScreen(api, Contato(k.id, k.nome, k.perfil), onVoltar = voltar) }
      entry<Produtos> {
        ProdutosScreen(
          api, usuario.perfil, onVoltar = voltar,
          onEditarProduto = { pilha.add(FormProduto(it)) },
          onEditarServico = { pilha.add(FormServico(it)) },
        )
      }
      entry<FormProduto> { k -> ProdutoFormScreen(api, k.produto, onVoltar = voltar, onConcluido = voltar) }
      entry<FormServico> { k -> ServicoFormScreen(api, k.servico, onVoltar = voltar, onConcluido = voltar) }
      entry<Fornecedores> { FornecedoresScreen(api, onVoltar = voltar, onEditar = { pilha.add(FormFornecedor(it)) }) }
      entry<FormFornecedor> { k -> FornecedorFormScreen(api, k.fornecedor, onVoltar = voltar, onConcluido = voltar) }
      entry<Usuarios> { UsuariosScreen(api, onVoltar = voltar, onEditar = { pilha.add(FormUsuario(it)) }) }
      entry<FormUsuario> { k -> UsuarioFormScreen(api, k.usuario, meuId = usuario.id, onVoltar = voltar, onConcluido = voltar) }
    },
  )
}
