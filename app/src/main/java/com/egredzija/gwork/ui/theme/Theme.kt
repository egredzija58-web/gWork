package com.egredzija.gwork.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.egredzija.gwork.data.ThemeMode

/** Adwaita (GTK4 / libadwaita) paleta. */
data class Adw(
    val dark: Boolean,
    val window: Color,
    val header: Color,
    val card: Color,
    val text: Color,
    val dim: Color,
    val faint: Color,
    val separator: Color,
    val button: Color,
    val buttonActive: Color,
    val accent: Color,
    val accentText: Color,
    val destructive: Color,
    val success: Color,
)

val Accents = listOf(
    "Plava" to 0xFF3584E4, "Tirkizna" to 0xFF2190A4, "Zelena" to 0xFF3A944A, "Žuta" to 0xFFC88800,
    "Ubuntu narančasta" to 0xFFE95420, "Crvena" to 0xFFE62D42, "Ružičasta" to 0xFFD56199,
    "Ljubičasta" to 0xFF9141AC, "Siva" to 0xFF6F8396,
)

fun adwColors(dark: Boolean, accent: Color): Adw = if (!dark) Adw(
    dark = false,
    window = Color(0xFFFAFAFB), header = Color(0xFFFFFFFF), card = Color(0xFFFFFFFF),
    text = Color(0xFF2E2E32), dim = Color(0xFF66666B), faint = Color(0xFF8B8B90),
    separator = Color(0x12000006), button = Color(0x14000006), buttonActive = Color(0x29000006),
    accent = accent, accentText = accent, destructive = Color(0xFFC01C28), success = Color(0xFF1B7A4F),
) else Adw(
    dark = true,
    window = Color(0xFF222226), header = Color(0xFF2E2E32), card = Color(0xFF333337),
    text = Color(0xFFFFFFFF), dim = Color(0xFFA8A8AD), faint = Color(0xFF77777C),
    separator = Color(0x17FFFFFF), button = Color(0x1AFFFFFF), buttonActive = Color(0x33FFFFFF),
    accent = accent, accentText = lerpAccent(accent),
    destructive = Color(0xFFFF7B63), success = Color(0xFF8FF0A4),
)

private fun lerpAccent(c: Color): Color = Color(
    red = c.red + (1f - c.red) * 0.35f, green = c.green + (1f - c.green) * 0.35f,
    blue = c.blue + (1f - c.blue) * 0.35f, alpha = 1f,
)

val LocalAdw = staticCompositionLocalOf { adwColors(false, Color(0xFF3584E4)) }

@Composable
fun GWorkTheme(mode: ThemeMode, accent: Long, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val a = adwColors(dark, Color(accent))
    val scheme = if (dark) darkColorScheme(
        primary = a.accent, onPrimary = Color.White, background = a.window, surface = a.card,
        onBackground = a.text, onSurface = a.text, surfaceVariant = a.card, onSurfaceVariant = a.dim,
        outline = a.dim, surfaceContainerHigh = a.card, surfaceContainer = a.card,
    ) else lightColorScheme(
        primary = a.accent, onPrimary = Color.White, background = a.window, surface = a.card,
        onBackground = a.text, onSurface = a.text, surfaceVariant = Color(0xFFEBEBED), onSurfaceVariant = a.dim,
        outline = a.dim, surfaceContainerHigh = a.card, surfaceContainer = a.card,
    )
    val base = TextStyle(color = a.text)
    val typo = Typography(
        titleLarge = base.copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
        titleMedium = base.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
        bodyLarge = base.copy(fontSize = 15.sp),
        bodyMedium = base.copy(fontSize = 14.sp),
        bodySmall = base.copy(fontSize = 13.sp),
        labelLarge = base.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        labelSmall = base.copy(fontSize = 12.sp),
    )
    CompositionLocalProvider(LocalAdw provides a) {
        MaterialTheme(colorScheme = scheme, typography = typo, content = content)
    }
}
