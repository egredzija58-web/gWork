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

/** Paleta: svijetla = GNOME Adwaita (libadwaita), tamna = Ubuntu Yaru dark. */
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
    /** Boja naglaska za podloge (tipke, prekidači, označeni dan) – kao --accent-bg-color. */
    val accent: Color,
    /** Boja naglaska za tekst i ikone na neutralnoj podlozi – kao --accent-color. */
    val accentText: Color,
    val destructive: Color,
    val success: Color,
    /** Podloge oznaka (zeleno zvono, crveni broj, žuto „neodgovoreno”, tamna obavijest). */
    val successBg: Color,
    val errorBg: Color,
    val warningBg: Color,
    val toastBg: Color,
)

/** Boje naglaska kao u GNOME postavkama (Izgled → Boja naglaska), uz Ubuntu narančastu. */
val Accents = listOf(
    "Ubuntu narančasta" to 0xFFE95420,
    "Plava" to 0xFF3584E4, "Tirkizna" to 0xFF2190A4, "Zelena" to 0xFF3A944A, "Žuta" to 0xFFC88800,
    "Narančasta" to 0xFFED5B00, "Crvena" to 0xFFE62D42, "Ružičasta" to 0xFFD56199,
    "Ljubičasta" to 0xFF9141AC, "Škriljevac" to 0xFF6F8396,
)

// ---- OKLab (kao libadwaita: --accent-color = oklab(from accent-bg  min(l, 0.5) a b) / max(l, 0.85)) ----
private fun lin(c: Float) = if (c <= 0.04045f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
private fun gam(c: Float) = if (c <= 0.0031308f) 12.92f * c else (1.055f * Math.pow(c.toDouble(), 1 / 2.4) - 0.055f).toFloat()

private fun toOklab(c: Color): FloatArray {
    val r = lin(c.red); val g = lin(c.green); val b = lin(c.blue)
    val l = Math.cbrt((0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b).toDouble()).toFloat()
    val m = Math.cbrt((0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b).toDouble()).toFloat()
    val s = Math.cbrt((0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b).toDouble()).toFloat()
    return floatArrayOf(
        0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s,
        1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s,
        0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s,
    )
}

private fun fromOklab(L: Float, A: Float, B: Float): Color {
    val l = (L + 0.3963377774f * A + 0.2158037573f * B).let { it * it * it }
    val m = (L - 0.1055613458f * A - 0.0638541728f * B).let { it * it * it }
    val s = (L - 0.0894841775f * A - 1.2914855480f * B).let { it * it * it }
    val r = 4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s
    val g = -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s
    val b = -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s
    return Color(gam(r).coerceIn(0f, 1f), gam(g).coerceIn(0f, 1f), gam(b).coerceIn(0f, 1f))
}

/** Boja za tekst/ikone: u svijetloj temi tamnija (L ≤ 0,5), u tamnoj svjetlija (L ≥ 0,85) – kao GNOME. */
fun standalone(c: Color, dark: Boolean): Color {
    val (l, a, b) = toOklab(c).let { Triple(it[0], it[1], it[2]) }
    return fromOklab(if (dark) maxOf(l, 0.85f) else minOf(l, 0.5f), a, b)
}

fun adwColors(dark: Boolean, accent: Color): Adw = if (!dark) Adw(
    // GNOME Adwaita (libadwaita 1.6+)
    dark = false,
    window = Color(0xFFFAFAFB), header = Color(0xFFFFFFFF), card = Color(0xFFFFFFFF),
    text = Color(0xFF323235), dim = Color(0xFF6B6B6F), faint = Color(0xFF929296),
    separator = Color(0x12000006), button = Color(0x14000006), buttonActive = Color(0x29000006),
    accent = accent, accentText = standalone(accent, false),
    destructive = Color(0xFFC01C28), success = Color(0xFF1B7A4F),
    successBg = Color(0xFF2EC27E), errorBg = Color(0xFFE01B24), warningBg = Color(0xFFE5A50A),
    toastBg = Color(0xFF3D3D40),
) else Adw(
    // Ubuntu Yaru dark (jet #181818: prozor +8 %, traka −3 %, izbornici +2 %)
    dark = true,
    window = Color(0xFF2C2C2C), header = Color(0xFF242424), card = Color(0xFF363636),
    text = Color(0xFFF7F7F7), dim = Color(0xFFABABAB), faint = Color(0xFF7B7B7B),
    separator = Color(0x14FFFFFF), button = Color(0x14FFFFFF), buttonActive = Color(0x29FFFFFF),
    accent = accent, accentText = standalone(accent, true),
    destructive = Color(0xFFF0596B), success = Color(0xFF5BD06E),
    successBg = Color(0xFF0E8420), errorBg = Color(0xFFC7162B), warningBg = Color(0xFFF99B11),
    toastBg = Color(0xFF1D1D1D),
)

val LocalAdw = staticCompositionLocalOf { adwColors(false, Color(0xFFE95420)) }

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
        outline = a.dim, surfaceContainerHigh = a.card, surfaceContainer = Color(0xFF1D1D1D), surfaceContainerLow = a.header,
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
