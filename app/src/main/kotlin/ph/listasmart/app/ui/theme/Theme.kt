package ph.listasmart.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
  primary = LedgerNavy,
  onPrimary = Color.White,
  primaryContainer = LedgerNavyContainer,
  onPrimaryContainer = LedgerNavyDark,
  secondary = UtangAmber,
  onSecondary = Color.White,
  secondaryContainer = UtangAmberContainer,
  onSecondaryContainer = UtangAmberOnContainer,
  tertiary = PaidEmerald,
  onTertiary = Color.White,
  tertiaryContainer = PaidEmeraldContainer,
  onTertiaryContainer = PaidEmeraldOnContainer,
  error = AlertCrimson,
  onError = Color.White,
  errorContainer = AlertCrimsonContainer,
  onErrorContainer = AlertCrimsonOnContainer,
  background = LedgerBgLight,
  onBackground = InkDark,
  surface = LedgerSurfaceLight,
  onSurface = InkDark,
  surfaceVariant = LedgerSurfaceVarLight,
  onSurfaceVariant = InkMuted,
  outline = BorderLight
)

private val DarkColors = darkColorScheme(
  primary = LedgerSky,
  onPrimary = LedgerNavyDark,
  primaryContainer = LedgerNavyDark,
  onPrimaryContainer = LedgerNavyContainer,
  secondary = Color(0xFFFBBF24),
  onSecondary = Color(0xFF451A03),
  secondaryContainer = Color(0xFF78350F),
  onSecondaryContainer = UtangAmberContainer,
  tertiary = Color(0xFF4ADE80),
  onTertiary = Color(0xFF052E16),
  tertiaryContainer = Color(0xFF14532D),
  onTertiaryContainer = PaidEmeraldContainer,
  error = Color(0xFFFCA5A5),
  onError = Color(0xFF7F1D1D),
  errorContainer = Color(0xFF991B1B),
  onErrorContainer = AlertCrimsonContainer,
  background = LedgerBgDark,
  onBackground = InkLight,
  surface = LedgerSurfaceDark,
  onSurface = InkLight,
  surfaceVariant = LedgerSurfaceVarDark,
  onSurfaceVariant = InkLightMuted,
  outline = Color(0xFF33475F)
)

@Composable
fun ListaSmartPHTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = if (darkTheme) DarkColors else LightColors,
    typography = ListaSmartTypography,
    content = content
  )
}
