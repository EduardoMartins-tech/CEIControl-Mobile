package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier

/** Moldura padrão das telas internas: barra com voltar + título. */
/** Abre o menu lateral (hambúrguer). Fornecido pela área logada. */
val LocalAbrirMenu = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Moldura padrão das telas: barra com título e, à esquerda,
 * ☰ (telas principais, como no site) ou ← (telas internas, ex.: uma conversa).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tela(
  titulo: String,
  onVoltar: () -> Unit,
  subtitulo: String? = null,
  principal: Boolean = false,
  acoes: @Composable RowScope.() -> Unit = {},
  botaoFlutuante: @Composable () -> Unit = {},
  bottomBar: @Composable () -> Unit = {},
  conteudo: @Composable (PaddingValues) -> Unit,
) {
  val abrirMenu = LocalAbrirMenu.current
  Scaffold(
    topBar = {
      TopAppBar(
        navigationIcon = {
          if (principal && abrirMenu != null) {
            IconButton(onClick = abrirMenu, modifier = Modifier.semantics { contentDescription = "Abrir menu" }) {
              Icone(br.com.jemtech.ceicontrol.R.drawable.ic_menu, tamanho = 24.dp)
            }
          } else {
            IconButton(onClick = onVoltar, modifier = Modifier.semantics { contentDescription = "Voltar" }) {
              Icone(br.com.jemtech.ceicontrol.R.drawable.ic_arrow_left, tamanho = 24.dp)
            }
          }
        },
        title = {
          if (subtitulo == null) {
            Text(titulo, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          } else {
            androidx.compose.foundation.layout.Column {
              Text(titulo, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(subtitulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
          }
        },
        actions = acoes,
      )
    },
    floatingActionButton = botaoFlutuante,
    bottomBar = bottomBar,
    content = conteudo,
  )
}
