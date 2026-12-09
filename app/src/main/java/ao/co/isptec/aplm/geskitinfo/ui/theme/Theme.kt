package ao.co.isptec.aplm.geskitinfo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = IsptecPrimary, onPrimary = Color.White,
    secondary = IsptecAccent, onSecondary = IsptecPrimary,
    background = IsptecCanvas, onBackground = IsptecTextPrimary,
    surface = IsptecSurface, onSurface = IsptecTextPrimary,
    surfaceVariant = IsptecSurface2, outline = IsptecLine, error = IsptecError,
)

@Composable
fun GesKitInfoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, typography = GesKitTypography, content = content)
}