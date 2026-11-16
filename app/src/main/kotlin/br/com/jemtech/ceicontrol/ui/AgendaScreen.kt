package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.jemtech.ceicontrol.data.ApiClient
import br.com.jemtech.ceicontrol.data.Evento
import br.com.jemtech.ceicontrol.data.ROTULO_PUBLICO
import br.com.jemtech.ceicontrol.data.Usuario
import br.com.jemtech.ceicontrol.data.mensagemAmigavel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset

class AgendaViewModel(private val api: ApiClient) : ViewModel() {
  private val _carga = MutableStateFlow<Carga<List<Evento>>>(Carga.Carregando)
  val carga = _carga.asStateFlow()

  fun carregar() {
    if (_carga.value !is Carga.Ok) _carga.value = Carga.Carregando
    viewModelScope.launch {
      _carga.value = try {
        Carga.Ok(api.eventos())
      } catch (e: Exception) {
        Carga.Erro(e.mensagemAmigavel())
      }
    }
  }
}

@Composable
fun AgendaScreen(api: ApiClient, usuario: Usuario, onVoltar: () -> Unit, onNovoEvento: () -> Unit) {
  val vm: AgendaViewModel = viewModel(key = "agenda") { AgendaViewModel(api) }
  val carga by vm.carga.collectAsStateWithLifecycle()
  // recarrega toda vez que a tela aparece (ex.: ao voltar do cadastro)
  LaunchedEffect(Unit) { vm.carregar() }

  val titulo = when (usuario.perfil) {
    "admin" -> "Agenda"
    "usuario" -> "Agenda Escolar"
    else -> "Agenda da CEI"
  }
  val podeCriar = usuario.perfil == "admin" || usuario.perfil == "usuario"

  Tela(
    titulo = titulo,
    principal = true,
    onVoltar = onVoltar,
    botaoFlutuante = { if (podeCriar) ExtendedFloatingActionButton(onClick = onNovoEvento) { Icone(br.com.jemtech.ceicontrol.R.drawable.ic_plus, tamanho = 18.dp); Text("Novo evento", modifier = Modifier.padding(start = 8.dp)) } },
  ) { padding ->
    Column(Modifier.padding(padding).fillMaxSize()) {
      ConteudoCarga(carga, onTentarDeNovo = vm::carregar) { eventos ->
        if (eventos.isEmpty()) {
          Vazio(if (podeCriar) "Nenhum evento cadastrado. Toque em \"Novo evento\" para criar o primeiro." else "Nenhum evento cadastrado.")
        } else {
          // Datas "AAAA-MM-DD" comparam em ordem certa como texto
          val hoje = java.time.LocalDate.now().toString()
          val (proximos, passados) = eventos.partition { it.dataEvento >= hoje }
          LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item { TituloSecao("Próximos eventos") }
            if (proximos.isEmpty()) item { Text("Nenhum evento programado.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(proximos, key = { it.id }) { CartaoEvento(it) }
            if (passados.isNotEmpty()) {
              item { TituloSecao("Eventos passados", Modifier.padding(top = 16.dp)) }
              // mais recente primeiro; esmaecidos para não competir com os próximos
              items(passados.reversed(), key = { it.id }) { CartaoEvento(it, Modifier.alpha(0.6f)) }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TituloSecao(texto: String, modifier: Modifier = Modifier) {
  Text(texto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CartaoEvento(e: Evento, modifier: Modifier = Modifier) {
  val (dia, mes, ano) = partesDaData(e.dataEvento)
  val cores = MaterialTheme.colorScheme
  val (fundoEtiqueta, corEtiqueta) = when (e.publicoAlvo) {
    "Pais" -> cores.tertiaryContainer to cores.tertiary
    "Funcionarios" -> cores.secondaryContainer to cores.secondary
    else -> cores.primaryContainer to cores.primary
  }
  Card(
    modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = cores.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(Modifier.padding(14.dp)) {
      Surface(color = cores.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.width(60.dp)) {
        Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          Text(dia, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cores.onPrimaryContainer)
          Text(mes.uppercase(), style = MaterialTheme.typography.labelMedium, color = cores.onPrimaryContainer)
          Text(ano, style = MaterialTheme.typography.labelSmall, color = cores.onPrimaryContainer.copy(alpha = 0.7f))
        }
      }
      Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(e.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Etiqueta(ROTULO_PUBLICO[e.publicoAlvo] ?: e.publicoAlvo, fundoEtiqueta, corEtiqueta)
        e.descricao?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = cores.onSurfaceVariant) }
        // Cada detalhe é um bloco: quebra inteiro para a linha de baixo, nunca no meio do nome
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          LinhaComIcone(br.com.jemtech.ceicontrol.R.drawable.ic_clock, e.horaEvento ?: "--:--")
          e.local?.let { LinhaComIcone(br.com.jemtech.ceicontrol.R.drawable.ic_map_pin, it) }
          e.autor?.let { LinhaComIcone(br.com.jemtech.ceicontrol.R.drawable.ic_user_round, it.nome) }
        }
      }
    }
  }
}

// ------------------------------------------------------------------ cadastro

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NovoEventoScreen(api: ApiClient, onVoltar: () -> Unit, onCriado: () -> Unit) {
  var titulo by remember { mutableStateOf("") }
  var descricao by remember { mutableStateOf("") }
  var data by remember { mutableStateOf("") } // AAAA-MM-DD
  var hora by remember { mutableStateOf("") }
  var local by remember { mutableStateOf("") }
  var publico by remember { mutableStateOf("Geral") }
  var escolhendoData by remember { mutableStateOf(false) }
  var salvando by remember { mutableStateOf(false) }
  var erro by remember { mutableStateOf<String?>(null) }
  val escopo = rememberCoroutineScope()

  if (escolhendoData) {
    val estado = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { escolhendoData = false },
      confirmButton = {
        TextButton(onClick = {
          // o DatePicker devolve meia-noite em UTC do dia escolhido
          estado.selectedDateMillis?.let { data = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }
          escolhendoData = false
        }) { Text("OK") }
      },
      dismissButton = { TextButton(onClick = { escolhendoData = false }) { Text("Cancelar") } },
    ) { DatePicker(state = estado) }
  }

  fun salvar() {
    erro = when {
      titulo.isBlank() -> "Informe o título."
      data.isBlank() -> "Escolha a data."
      hora.isNotBlank() && !Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(hora.trim()) -> "Hora inválida. Use HH:MM (ex.: 14:30)."
      else -> null
    }
    if (erro != null) return
    salvando = true
    escopo.launch {
      try {
        api.criarEvento(titulo.trim(), descricao.trim(), data, hora.trim(), local.trim(), publico)
        onCriado()
      } catch (e: Exception) {
        erro = e.mensagemAmigavel()
      } finally {
        salvando = false
      }
    }
  }

  Tela(titulo = "Novo Evento", onVoltar = onVoltar) { padding ->
    Column(
      Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      OutlinedTextField(titulo, { titulo = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(descricao, { descricao = it }, label = { Text("Descrição (opcional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
      OutlinedButton(onClick = { escolhendoData = true }, modifier = Modifier.fillMaxWidth()) {
        Icone(br.com.jemtech.ceicontrol.R.drawable.ic_calendar_days, tamanho = 18.dp)
        Text(if (data.isBlank()) "Escolher data" else partesDaData(data).let { (d, m, a) -> "$d $m $a" }, modifier = Modifier.padding(start = 8.dp))
      }
      // Teclado só de números (muitos não têm ":"): o app coloca o ":" sozinho. 1430 → 14:30
      OutlinedTextField(
        hora,
        { novo ->
          val digitos = novo.filter(Char::isDigit).take(4)
          hora = if (digitos.length > 2) digitos.take(2) + ":" + digitos.drop(2) else digitos
        },
        label = { Text("Hora (opcional)") },
        placeholder = { Text("14:30") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(local, { local = it }, label = { Text("Local (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Text("Público-alvo", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Geral", "Pais", "Funcionarios").forEach { p ->
          FilterChip(selected = publico == p, onClick = { publico = p }, label = { Text(ROTULO_PUBLICO[p] ?: p) })
        }
      }
      erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      Button(onClick = { salvar() }, enabled = !salvando, modifier = Modifier.fillMaxWidth()) {
        Text(if (salvando) "Salvando…" else "Cadastrar evento")
      }
    }
  }
}
