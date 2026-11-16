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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier

/** Moldura padrão das telas internas: barra com voltar + título. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tela(
  titulo: String,
  onVoltar: () -> Unit,
  subtitulo: String? = null,
  acoes: @Composable RowScope.() -> Unit = {},
  botaoFlutuante: @Composable () -> Unit = {},
  bottomBar: @Composable () -> Unit = {},
  conteudo: @Composable (PaddingValues) -> Unit,
) {
  Scaffold(
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(onClick = onVoltar, modifier = Modifier.semantics { contentDescription = "Voltar" }) {
            Text("←", fontSize = 24.sp)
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
