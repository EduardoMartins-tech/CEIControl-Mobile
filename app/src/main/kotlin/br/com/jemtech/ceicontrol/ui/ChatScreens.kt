package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.jemtech.ceicontrol.data.ApiClient
import br.com.jemtech.ceicontrol.data.Contato
import br.com.jemtech.ceicontrol.data.Mensagem
import br.com.jemtech.ceicontrol.data.ROTULO_CHAT
import br.com.jemtech.ceicontrol.data.mensagemAmigavel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ contatos

class ContatosViewModel(private val api: ApiClient) : ViewModel() {
  private val _carga = MutableStateFlow<Carga<List<Contato>>>(Carga.Carregando)
  val carga = _carga.asStateFlow()

  init { carregar() }

  fun carregar() {
    _carga.value = Carga.Carregando
    viewModelScope.launch {
      _carga.value = try { Carga.Ok(api.contatos()) } catch (e: Exception) { Carga.Erro(e.mensagemAmigavel()) }
    }
  }
}

@Composable
fun ContatosScreen(api: ApiClient, onVoltar: () -> Unit, onAbrir: (Contato) -> Unit) {
  val vm: ContatosViewModel = viewModel(key = "contatos") { ContatosViewModel(api) }
  val carga by vm.carga.collectAsStateWithLifecycle()

  Tela(titulo = "Conversas", onVoltar = onVoltar, principal = true) { padding ->
    Box(Modifier.padding(padding).fillMaxSize()) {
      ConteudoCarga(carga, onTentarDeNovo = vm::carregar) { contatos ->
        if (contatos.isEmpty()) Vazio("Nenhum contato disponível.")
        else LazyColumn {
          items(contatos, key = { it.id }) { c ->
            Card(
              onClick = { onAbrir(c) },
              shape = RoundedCornerShape(0.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(c.nome)
                Column(Modifier.padding(start = 14.dp)) {
                  Text(c.nome, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                  Text(ROTULO_CHAT[c.perfil] ?: c.perfil, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
              }
            }
            HorizontalDivider()
          }
        }
      }
    }
  }
}

@Composable
private fun Avatar(nome: String) {
  Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape, modifier = Modifier.size(44.dp)) {
    Box(contentAlignment = Alignment.Center) {
      Text(nome.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
    }
  }
}

// ------------------------------------------------------------------ conversa

data class EstadoConversa(
  val mensagens: List<Mensagem> = emptyList(),
  val carregando: Boolean = true,
  val erroCarga: String? = null,
  val texto: String = "",
  val enviando: Boolean = false,
  val erroEnvio: String? = null,
)

class ConversaViewModel(private val api: ApiClient, private val contatoId: Int) : ViewModel() {
  private val _estado = MutableStateFlow(EstadoConversa())
  val estado = _estado.asStateFlow()

  // Cursor do polling: só avança com o que veio de uma CONSULTA ao servidor.
  // Se avançasse com a resposta do envio, uma mensagem do contato gravada entre a
  // última consulta e o meu envio (id menor que o meu) nunca seria buscada.
  private var ultimoIdConsultado = 0
  @Volatile private var buscando = false

  init {
    viewModelScope.launch {
      try {
        val conversa = api.conversa(contatoId)
        juntar(conversa.mensagens, daConsulta = true)
        _estado.update { it.copy(carregando = false) }
      } catch (e: Exception) {
        _estado.update { it.copy(carregando = false, erroCarga = e.mensagemAmigavel()) }
      }
    }
  }

  private fun juntar(novas: List<Mensagem>, daConsulta: Boolean) {
    if (novas.isEmpty()) return
    if (daConsulta) ultimoIdConsultado = maxOf(ultimoIdConsultado, novas.maxOf { it.id })
    _estado.update { atual ->
      val vistos = atual.mensagens.map { it.id }.toHashSet()
      val unicas = novas.filter { it.id !in vistos }
      if (unicas.isEmpty()) atual else atual.copy(mensagens = (atual.mensagens + unicas).sortedBy { it.id })
    }
  }

  /** Chamada a cada 2 s enquanto a tela está visível. */
  suspend fun buscarNovas() {
    if (buscando || _estado.value.carregando) return
    buscando = true
    try {
      juntar(api.conversa(contatoId, depois = ultimoIdConsultado).mensagens, daConsulta = true)
    } catch (_: Exception) {
      // sem conexão: tenta de novo no próximo ciclo
    } finally {
      buscando = false
    }
  }

  fun digitar(t: String) = _estado.update { it.copy(texto = t.take(2000)) }

  /** O texto só sai do campo depois que a API confirma (201). Em erro, continua lá. */
  fun enviar() {
    val conteudo = _estado.value.texto
    if (conteudo.isBlank() || _estado.value.enviando) return
    _estado.update { it.copy(enviando = true, erroEnvio = null) }
    viewModelScope.launch {
      try {
        val criada = api.enviarMensagem(contatoId, conteudo)
        juntar(listOf(criada), daConsulta = false)
        _estado.update { it.copy(enviando = false, texto = if (it.texto == conteudo) "" else it.texto) }
      } catch (e: Exception) {
        _estado.update { it.copy(enviando = false, erroEnvio = e.mensagemAmigavel() + " A mensagem continua no campo.") }
      }
    }
  }
}

@Composable
fun ConversaScreen(api: ApiClient, contato: Contato, onVoltar: () -> Unit) {
  val vm: ConversaViewModel = viewModel(key = "conversa-${contato.id}") { ConversaViewModel(api, contato.id) }
  val estado by vm.estado.collectAsStateWithLifecycle()
  val lista = rememberLazyListState()

  // Polling a cada 2 s, só enquanto a tela está em primeiro plano
  val ciclo = LocalLifecycleOwner.current.lifecycle
  LaunchedEffect(contato.id) {
    ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      while (true) {
        delay(2000)
        vm.buscarNovas()
      }
    }
  }
  // Rola para a última mensagem quando chega uma nova
  LaunchedEffect(estado.mensagens.size) {
    if (estado.mensagens.isNotEmpty()) lista.animateScrollToItem(estado.mensagens.lastIndex)
  }

  Tela(
    titulo = contato.nome,
    subtitulo = ROTULO_CHAT[contato.perfil],
    onVoltar = onVoltar,
    bottomBar = {
      Column(Modifier.navigationBarsPadding().imePadding().padding(8.dp)) {
        estado.erroEnvio?.let {
          Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(4.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = estado.texto,
            onValueChange = vm::digitar,
            placeholder = { Text("Digite sua mensagem…") },
            shape = RoundedCornerShape(24.dp),
            maxLines = 4,
            modifier = Modifier.weight(1f),
          )
          Button(onClick = vm::enviar, enabled = !estado.enviando && estado.texto.isNotBlank(), shape = CircleShape, contentPadding = PaddingValues(14.dp)) {
            if (estado.enviando) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            else Icone(br.com.jemtech.ceicontrol.R.drawable.ic_send, descricao = "Enviar", cor = Color.White)
          }
        }
      }
    },
  ) { padding ->
    Box(Modifier.padding(padding).fillMaxSize()) {
      when {
        estado.carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        estado.erroCarga != null -> Vazio(estado.erroCarga!!)
        estado.mensagens.isEmpty() -> Vazio("Nenhuma mensagem ainda. Diga olá!")
        else -> LazyColumn(
          state = lista,
          contentPadding = PaddingValues(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(estado.mensagens, key = { it.id }) { BolhaMensagem(it) }
        }
      }
    }
  }
}

@Composable
private fun BolhaMensagem(m: Mensagem) {
  val cores = MaterialTheme.colorScheme
  Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.enviada) Arrangement.End else Arrangement.Start) {
    Surface(
      color = if (m.enviada) cores.primary else cores.surface,
      shape = RoundedCornerShape(
        topStart = 16.dp, topEnd = 16.dp,
        bottomStart = if (m.enviada) 16.dp else 4.dp, bottomEnd = if (m.enviada) 4.dp else 16.dp,
      ),
      shadowElevation = 1.dp,
      modifier = Modifier.widthIn(max = 300.dp),
    ) {
      Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(m.mensagem, color = if (m.enviada) Color.White else cores.onSurface)
        Text(
          formatarEnvio(m.dataEnvio),
          style = MaterialTheme.typography.labelSmall,
          color = if (m.enviada) Color.White.copy(alpha = 0.75f) else cores.onSurfaceVariant,
          modifier = Modifier.align(Alignment.End),
        )
      }
    }
  }
}
