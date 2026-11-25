package cl.condominio.acceso.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores de estado (iguales en tema claro y oscuro)
object Estado {
    val Exito = Color(0xFF1E8E3E)
    val Error = Color(0xFFD93025)
    val Aviso = Color(0xFFE37400)
    val Neutro = Color(0xFF6B7280)
}

private val Claro = lightColorScheme(
    primary = Color(0xFF1A56DB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FB),
    onPrimaryContainer = Color(0xFF0B2A6B),
    secondary = Color(0xFF4B5563),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E7EB),
    onSecondaryContainer = Color(0xFF1F2328),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF1F2328),
    surface = Color.White,
    onSurface = Color(0xFF1F2328),
    surfaceVariant = Color(0xFFEFF1F4),
    onSurfaceVariant = Color(0xFF5F6B7A),
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFEFF1F4),
    outline = Color(0xFFC9CED6),
    outlineVariant = Color(0xFFE3E6EA),
    error = Color(0xFFD93025),
    onError = Color.White
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF0B2A6B),
    primaryContainer = Color(0xFF1E3A70),
    onPrimaryContainer = Color(0xFFDCE6FB),
    secondary = Color(0xFFB6BCC6),
    background = Color(0xFF121417),
    onBackground = Color(0xFFE6E8EB),
    surface = Color(0xFF1B1E22),
    onSurface = Color(0xFFE6E8EB),
    surfaceVariant = Color(0xFF262A30),
    onSurfaceVariant = Color(0xFFA3AAB4),
    surfaceContainer = Color(0xFF1B1E22),
    surfaceContainerLow = Color(0xFF1B1E22),
    surfaceContainerHigh = Color(0xFF22262B),
    surfaceContainerHighest = Color(0xFF2A2E34),
    outline = Color(0xFF3A3F46),
    outlineVariant = Color(0xFF2E3238),
    error = Color(0xFFF28B82),
    onError = Color(0xFF3C0A06)
)

@Composable
fun TemaApp(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro,
        content = contenido
    )
}
