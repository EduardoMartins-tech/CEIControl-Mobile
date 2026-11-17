package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Estado de uma tela que carrega dados da API. */
sealed interface Carga<out T> {
  data object Carregando : Carga<Nothing>
  data class Ok<T>(val dados: T) : Carga<T>
  data class Erro(val mensagem: String) : Carga<Nothing>
}

/** Mostra carregando / erro com "tentar de novo" / conteúdo. */
@Composable
fun <T> ConteudoCarga(carga: Carga<T>, onTentarDeNovo: () -> Unit, conteudo: @Composable (T) -> Unit) {
  when (carga) {
    Carga.Carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    is Carga.Erro -> Column(
      Modifier.fillMaxSize().padding(32.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(carga.mensagem, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
      Button(onClick = onTentarDeNovo) { Text("Tentar de novo") }
    }
    is Carga.Ok -> conteudo(carga.dados)
  }
}

@Composable
fun Etiqueta(texto: String, fundo: Color, cor: Color, modifier: Modifier = Modifier) {
  Surface(color = fundo, shape = RoundedCornerShape(50), modifier = modifier) {
    Text(
      texto,
      color = cor,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )
  }
}

@Composable
fun Vazio(texto: String) {
  Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
    Text(texto, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
  }
}

/** Ícone Lucide (os mesmos do site), convertido para res/drawable/ic_*.xml. */
@Composable
fun Icone(
  @androidx.annotation.DrawableRes res: Int,
  modifier: Modifier = Modifier,
  descricao: String? = null,
  cor: Color = androidx.compose.material3.LocalContentColor.current,
  tamanho: androidx.compose.ui.unit.Dp = 20.dp,
) {
  androidx.compose.material3.Icon(
    painter = androidx.compose.ui.res.painterResource(res),
    contentDescription = descricao,
    tint = cor,
    modifier = modifier.then(Modifier.size(tamanho)),
  )
}

/** Botão flutuante padrão de cadastro ("+ Novo …"), igual em todas as listas. */
@Composable
fun BotaoNovo(rotulo: String, onClick: () -> Unit) {
  androidx.compose.material3.ExtendedFloatingActionButton(onClick = onClick) {
    Icone(br.com.jemtech.ceicontrol.R.drawable.ic_plus, tamanho = 18.dp)
    Text(rotulo, modifier = Modifier.padding(start = 8.dp))
  }
}

/** Ícone pequeno + texto, como "🕒 14:00" mas com o ícone do site. */
@Composable
fun LinhaComIcone(@androidx.annotation.DrawableRes res: Int, texto: String) {
  androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
    Icone(res, cor = MaterialTheme.colorScheme.onSurfaceVariant, tamanho = 14.dp)
    Text(
      texto,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 4.dp),
    )
  }
}

// ---------- formatação ----------

private val brl = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))

/** "25.90" → "R$ 25,90" */
fun formatarPreco(preco: String?): String = preco?.toBigDecimalOrNull()?.let { brl.format(it) } ?: "—"

private val MESES = listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

/** "2026-05-20" → Triple("20", "mai", "2026"). Lido como texto: não passa por fuso horário. */
fun partesDaData(iso: String): Triple<String, String, String> {
  val (ano, mes, dia) = iso.split("-")
  return Triple(dia, MESES[mes.toInt() - 1], ano)
}

private val horaFmt = DateTimeFormatter.ofPattern("HH:mm")
private val diaHoraFmt = DateTimeFormatter.ofPattern("dd/MM HH:mm")

/** dataEnvio ISO (UTC) → "14:05" se for hoje, "12/11 14:05" se for outro dia, no fuso do celular. */
fun formatarEnvio(iso: String?): String {
  if (iso == null) return ""
  return try {
    val local = Instant.parse(iso).atZone(ZoneId.systemDefault())
    if (local.toLocalDate() == LocalDate.now()) local.format(horaFmt) else local.format(diaHoraFmt)
  } catch (_: Exception) {
    ""
  }
}
