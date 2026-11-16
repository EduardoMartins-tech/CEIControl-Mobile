package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.jemtech.ceicontrol.data.ROTULO_PERFIL
import br.com.jemtech.ceicontrol.data.Usuario

/** Atalho do painel: emoji (sem depender de pacote de ícones), título, texto e destino. */
private data class Atalho(val icone: Int, val titulo: String, val texto: String, val destino: Destino)

enum class Destino { Agenda, Chat, Produtos, Fornecedores }

// Mesmo conteúdo dos painéis do site (painel_admin/usuario/cliente)
private fun atalhosPara(perfil: String): List<Atalho> = when (perfil) {
  "admin" -> listOf(
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_calendar_days, "Agenda", "Eventos e cronograma escolar.", Destino.Agenda),
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_messages_square, "Comunicação", "Mensagens com educadores e responsáveis.", Destino.Chat),
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_box, "Produtos e Serviços", "Estoque e serviços contratados.", Destino.Produtos),
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_truck, "Fornecedores", "Logística e parceiros.", Destino.Fornecedores),
  )
  "usuario" -> listOf(
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_calendar_check, "Agenda Escolar", "Veja e cadastre atividades no calendário.", Destino.Agenda),
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_messages_square, "Comunicados", "Fale com os responsáveis e com a gestão.", Destino.Chat),
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_archive, "Materiais", "Consulte os materiais pedagógicos disponíveis.", Destino.Produtos),
  )
  else -> listOf(
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_calendar_days, "Agenda da CEI", "Eventos, reuniões e datas importantes.", Destino.Agenda),
    Atalho(br.com.jemtech.ceicontrol.R.drawable.ic_messages_square, "Fale com a escola", "Converse com educadores e com a gestão.", Destino.Chat),
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PainelScreen(usuario: Usuario, onAbrir: (Destino) -> Unit, onSair: () -> Unit) {
  val primeiroNome = usuario.nome.substringBefore(' ')
  val (titulo, subtitulo) = when (usuario.perfil) {
    "admin" -> "Painel Administrativo" to "Olá, bem-vindo ao centro de controle da CEI."
    "usuario" -> "Olá, Prof(a). $primeiroNome" to "Espaço de gestão pedagógica e rotina escolar."
    else -> "Bem-vindo(a), $primeiroNome!" to "Acompanhe a rotina escolar do seu filho(a)."
  }

  Scaffold(
    topBar = {
      TopAppBar(
        navigationIcon = {
          LocalAbrirMenu.current?.let { abrir ->
            androidx.compose.material3.IconButton(onClick = abrir) { Icone(br.com.jemtech.ceicontrol.R.drawable.ic_menu, descricao = "Abrir menu", tamanho = 24.dp) }
          }
        },
        title = { Text("CEIControl®", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
        actions = { TextButton(onClick = onSair) { Text("Sair", color = MaterialTheme.colorScheme.error) } },
      )
    },
  ) { padding ->
    Column(
      Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
      Text(subtitulo, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        "${usuario.nome} · ${ROTULO_PERFIL[usuario.perfil] ?: usuario.perfil}",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
      )

      atalhosPara(usuario.perfil).forEach { a ->
        Card(
          onClick = { onAbrir(a.destino) },
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.size(52.dp),
            ) {
              androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) { Icone(a.icone, cor = MaterialTheme.colorScheme.primary, tamanho = 26.dp) }
            }
            Column(Modifier.padding(start = 16.dp)) {
              Text(a.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
              Text(a.texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}
