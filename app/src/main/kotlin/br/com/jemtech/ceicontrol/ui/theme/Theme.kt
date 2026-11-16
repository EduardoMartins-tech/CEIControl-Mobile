package br.com.jemtech.ceicontrol.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Claro = lightColorScheme(
  primary = VerdeCei,
  onPrimary = Color.White,
  primaryContainer = VerdeClaro,
  onPrimaryContainer = VerdeEscuro,
  secondary = AzulEducador,
  secondaryContainer = AzulEducadorClaro,
  tertiary = Ambar,
  tertiaryContainer = AmbarClaro,
  background = FundoClaro,
  onBackground = TextoClaro,
  surface = CartaoClaro,
  onSurface = TextoClaro,
  surfaceVariant = Color(0xFFEDF2F7),
  onSurfaceVariant = TextoSecundarioClaro,
  error = Vermelho,
  // Sem estes, o Material usa um lilás padrão no menu, diálogos e calendário
  surfaceContainerLowest = Color.White,
  surfaceContainerLow = Color(0xFFF7FAFA),
  surfaceContainer = Color(0xFFF1F5F5),
  surfaceContainerHigh = Color(0xFFEBF0F0),
  surfaceContainerHighest = Color(0xFFE5EBEB),
)

private val Escuro = darkColorScheme(
  primary = VerdeCei,
  onPrimary = Color.White,
  primaryContainer = Color(0xFF0F3D36),
  onPrimaryContainer = Color(0xFFB2EBE1),
  secondary = AzulEducador,
  secondaryContainer = Color(0xFF1C3350),
  tertiary = Color(0xFFFBBF24),
  tertiaryContainer = Color(0xFF3D2F0A),
  background = FundoEscuro,
  onBackground = TextoEscuro,
  surface = CartaoEscuro,
  onSurface = TextoEscuro,
  surfaceVariant = Color(0xFF2D3748),
  onSurfaceVariant = TextoSecundarioEscuro,
  error = Color(0xFFF87171),
  surfaceContainerLowest = Color(0xFF0E0E0E),
  surfaceContainerLow = Color(0xFF1A1A1A),
  surfaceContainer = Color(0xFF1E1E1E),
  surfaceContainerHigh = Color(0xFF262626),
  surfaceContainerHighest = Color(0xFF2E2E2E),
)

@Composable
fun CEIControlTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = if (darkTheme) Escuro else Claro, typography = Typography, content = content)
}
