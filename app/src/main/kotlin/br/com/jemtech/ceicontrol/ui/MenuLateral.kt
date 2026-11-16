package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.jemtech.ceicontrol.data.ROTULO_PERFIL
import br.com.jemtech.ceicontrol.data.Usuario

/** Itens do menu: o que aparece e para onde leva. */
enum class ItemMenu { Painel, Usuarios, Produtos, Fornecedores, Agenda, Comunicacao }

private data class Entrada(val item: ItemMenu, val icone: Int, val rotulo: String)
private data class Grupo(val titulo: String, val entradas: List<Entrada>)

// Mesmo menu por perfil do site (sidebar.php / AppLayout do React)
private fun menuPara(perfil: String): List<Grupo> = when (perfil) {
  "admin" -> listOf(
    Grupo("Principal", listOf(Entrada(ItemMenu.Painel, br.com.jemtech.ceicontrol.R.drawable.ic_chart_line, "Dashboard"))),
    Grupo(
      "Gestão Administrativa",
      listOf(
        Entrada(ItemMenu.Usuarios, br.com.jemtech.ceicontrol.R.drawable.ic_users, "Usuários"),
        Entrada(ItemMenu.Produtos, br.com.jemtech.ceicontrol.R.drawable.ic_box, "Produtos"),
        Entrada(ItemMenu.Fornecedores, br.com.jemtech.ceicontrol.R.drawable.ic_truck, "Fornecedores"),
        Entrada(ItemMenu.Agenda, br.com.jemtech.ceicontrol.R.drawable.ic_calendar_days, "Agenda"),
      ),
    ),
  )
  "usuario" -> listOf(
    Grupo("Principal", listOf(Entrada(ItemMenu.Painel, br.com.jemtech.ceicontrol.R.drawable.ic_presentation, "Minha Sala"))),
    Grupo(
      "Rotina Pedagógica",
      listOf(Entrada(ItemMenu.Agenda, br.com.jemtech.ceicontrol.R.drawable.ic_calendar_check, "Agenda Escolar"), Entrada(ItemMenu.Produtos, br.com.jemtech.ceicontrol.R.drawable.ic_archive, "Materiais")),
    ),
  )
  else -> listOf(
    Grupo("Principal", listOf(Entrada(ItemMenu.Painel, br.com.jemtech.ceicontrol.R.drawable.ic_house, "Visão Geral"))),
    Grupo("Acompanhamento Familiar", listOf(Entrada(ItemMenu.Agenda, br.com.jemtech.ceicontrol.R.drawable.ic_calendar_days, "Agenda da CEI"))),
  )
}

@Composable
fun MenuLateral(
  usuario: Usuario,
  atual: ItemMenu?,
  escuro: Boolean,
  onEscolher: (ItemMenu) -> Unit,
  onAlternarTema: () -> Unit,
  onSair: () -> Unit,
) {
  ModalDrawerSheet {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 16.dp).verticalScroll(rememberScrollState())) {
      Text(
        "CEIControl®",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
      )

      menuPara(usuario.perfil).forEach { g ->
        TituloGrupo(g.titulo)
        g.entradas.forEach { e -> ItemDoMenu(e.icone, e.rotulo, atual == e.item) { onEscolher(e.item) } }
      }

      TituloGrupo("Utilitários do Sistema")
      ItemDoMenu(br.com.jemtech.ceicontrol.R.drawable.ic_messages_square, "Comunicação", atual == ItemMenu.Comunicacao) { onEscolher(ItemMenu.Comunicacao) }
      NavigationDrawerItem(
        label = { Text("Sair", color = MaterialTheme.colorScheme.error) },
        icon = { Icone(br.com.jemtech.ceicontrol.R.drawable.ic_log_out, cor = MaterialTheme.colorScheme.error) },
        selected = false,
        onClick = onSair,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
      )

      HorizontalDivider(Modifier.padding(vertical = 16.dp))
      Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(usuario.nome, fontWeight = FontWeight.SemiBold)
        Text(ROTULO_PERFIL[usuario.perfil] ?: usuario.perfil, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      OutlinedButton(onClick = onAlternarTema, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Icone(if (escuro) br.com.jemtech.ceicontrol.R.drawable.ic_sun else br.com.jemtech.ceicontrol.R.drawable.ic_moon, tamanho = 18.dp)
        Text(if (escuro) "Modo claro" else "Modo escuro", modifier = Modifier.padding(start = 8.dp))
      }
    }
  }
}

@Composable
private fun TituloGrupo(texto: String) {
  Text(
    texto.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
  )
}

@Composable
private fun ItemDoMenu(icone: Int, rotulo: String, selecionado: Boolean, onClick: () -> Unit) {
  NavigationDrawerItem(
    label = { Text(rotulo) },
    icon = { Icone(icone) },
    selected = selecionado,
    onClick = onClick,
    colors = NavigationDrawerItemDefaults.colors(
      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
      selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ),
    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
  )
}
