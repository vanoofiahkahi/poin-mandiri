package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.vanoofiahkahi.remindplus.R
import io.github.vanoofiahkahi.remindplus.Store

/* Sistem desain remind+ (sama dengan css/app.css): gelap modern beraksen neon, atau terang bersih. */

@Immutable
data class Pal(
    val dark: Boolean, val bg: Color, val surface: Color, val surface2: Color, val surface3: Color, val line: Color, val line2: Color,
    val text: Color, val text2: Color, val text3: Color, val brand: Color, val brandSoft: Color, val brandLine: Color,
    val mint: Color, val mintSoft: Color, val warn: Color, val warnSoft: Color, val danger: Color, val dangerSoft: Color,
    val a0: Color, val g2: Color, val g3: Color
) {
    val grad: Brush get() = Brush.linearGradient(listOf(a0, g2, g3))
    fun tone(t: String) = when (t) { "mint" -> mint; "warn" -> warn; "danger" -> danger; else -> brand }
    fun toneSoft(t: String) = when (t) { "mint" -> mintSoft; "warn" -> warnSoft; "danger" -> dangerSoft; else -> brandSoft }
}

private fun rgb(r: Int, g: Int, b: Int) = Color(r, g, b)
data class Accent(val a0: Color, val a1: Color, val a2: Color, val g2: Color, val g3: Color)
val ACCENTS = linkedMapOf(
    "ungu" to Accent(rgb(123, 92, 255), rgb(106, 77, 255), rgb(140, 116, 255), rgb(78, 107, 255), rgb(31, 201, 162)),
    "biru" to Accent(rgb(59, 130, 246), rgb(29, 99, 235), rgb(96, 165, 250), rgb(6, 160, 225), rgb(45, 212, 191)),
    "hijau" to Accent(rgb(16, 185, 129), rgb(4, 140, 98), rgb(52, 211, 153), rgb(13, 148, 136), rgb(132, 204, 22)),
    "pink" to Accent(rgb(236, 72, 153), rgb(214, 36, 120), rgb(244, 114, 182), rgb(168, 85, 247), rgb(251, 113, 133)),
    "oranye" to Accent(rgb(249, 115, 22), rgb(216, 80, 10), rgb(251, 146, 60), rgb(239, 68, 68), rgb(245, 170, 11)),
    "merah" to Accent(rgb(239, 68, 68), rgb(214, 34, 34), rgb(248, 113, 113), rgb(225, 29, 72), rgb(249, 115, 22)))
val ACCENT_N = linkedMapOf("ungu" to "Ungu", "biru" to "Biru", "hijau" to "Hijau", "pink" to "Pink", "oranye" to "Oranye", "merah" to "Merah")

fun pal(dark: Boolean, acc: Accent): Pal = if (dark) Pal(true,
    Color(0xFF090A0F), Color(0xFF12141C), Color(0xFF171A24), Color(0xFF1E2230), Color(0xFF232838), Color(0xFF2E3447),
    Color(0xFFF3F4F9), Color(0xFFA6ABC0), Color(0xFF6F758C), acc.a2, acc.a2.copy(alpha = .15f), acc.a2.copy(alpha = .35f),
    Color(0xFF2EE6A6), Color(0x1F2EE6A6), Color(0xFFFFB547), Color(0x1FFFB547), Color(0xFFFF6B71), Color(0x21FF6B71), acc.a0, acc.g2, acc.g3)
else Pal(false,
    Color(0xFFF4F5FA), Color(0xFFFFFFFF), Color(0xFFF7F8FC), Color(0xFFEEF0F7), Color(0xFFE3E6EF), Color(0xFFD5D9E5),
    Color(0xFF0E1020), Color(0xFF565B72), Color(0xFF8A8FA6), acc.a1, acc.a1.copy(alpha = .10f), acc.a1.copy(alpha = .24f),
    Color(0xFF0FA67A), Color(0xFFE0F7EF), Color(0xFFC26A00), Color(0xFFFFF2DE), Color(0xFFDC3B44), Color(0xFFFDEBEC), acc.a0, acc.g2, acc.g3)

val LocalPal = staticCompositionLocalOf { pal(true, ACCENTS["ungu"]!!) }

object Look {
    val theme = mutableStateOf(Store.prefs.getString("theme", "auto") ?: "auto")
    val accent = mutableStateOf(Store.prefs.getString("accent", "ungu") ?: "ungu")
    val lite = mutableStateOf(Store.prefs.getBoolean("lite", false))
    val motion = mutableStateOf(Store.prefs.getBoolean("motion", true))
    val aurora = mutableStateOf(Store.prefs.getBoolean("egg", false))
    fun setTheme(v: String) { theme.value = v; Store.prefs.edit().putString("theme", v).apply() }
    fun setAccent(v: String) { accent.value = v; Store.prefs.edit().putString("accent", v).apply() }
    fun setLite(v: Boolean) { lite.value = v; Store.prefs.edit().putBoolean("lite", v).apply() }
    fun setMotion(v: Boolean) { motion.value = v; Store.prefs.edit().putBoolean("motion", v).apply() }
    fun setAurora(v: Boolean) { aurora.value = v; Store.prefs.edit().putBoolean("egg", v).apply() }
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Jakarta = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w -> Font(R.font.jakarta, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w))) })

@Composable
fun RemindTheme(forceDark: Boolean = false, content: @Composable () -> Unit) {
    val sys = isSystemInDarkTheme()
    val dark = forceDark || when (Look.theme.value) { "dark" -> true; "light" -> false; else -> sys }
    val p = pal(dark, ACCENTS[Look.accent.value] ?: ACCENTS["ungu"]!!)
    val base = TextStyle(fontFamily = Jakarta, color = p.text, fontSize = 15.sp)
    val typo = Typography(
        bodyLarge = base.copy(fontSize = 16.sp), bodyMedium = base, bodySmall = base.copy(fontSize = 13.sp),
        titleLarge = base.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), titleMedium = base.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
        titleSmall = base.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), labelLarge = base.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
        labelMedium = base.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), labelSmall = base.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.copy(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold), headlineMedium = base.copy(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold))
    val cs: ColorScheme = if (dark) darkColorScheme(primary = p.brand, onPrimary = Color.White, surface = p.surface, onSurface = p.text, background = p.bg, onBackground = p.text,
        surfaceVariant = p.surface2, onSurfaceVariant = p.text2, outline = p.line2, secondary = p.mint, error = p.danger, surfaceContainerHigh = p.surface2, surfaceContainerHighest = p.surface3, surfaceContainer = p.surface)
    else lightColorScheme(primary = p.brand, onPrimary = Color.White, surface = p.surface, onSurface = p.text, background = p.bg, onBackground = p.text,
        surfaceVariant = p.surface2, onSurfaceVariant = p.text2, outline = p.line2, secondary = p.mint, error = p.danger, surfaceContainerHigh = p.surface2, surfaceContainerHighest = p.surface3, surfaceContainer = p.surface)
    CompositionLocalProvider(LocalPal provides p) { MaterialTheme(colorScheme = cs, typography = typo, content = content) }
}

/* ---------- Ikon garis dari path SVG ---------- */
private val iconCache = HashMap<String, ImageVector>()
fun icon(name: String): ImageVector = iconCache.getOrPut(name) {
    val d = ICON_PATHS[name] ?: EXTRA_ICONS[name] ?: ICON_PATHS["spark"]!!
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(addPathNodes(d), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    }.build()
}
private val EXTRA_ICONS = mapOf("minus" to "M5 12h14", "sparkles" to "M12 3l1.8 4.7L18.5 9.5l-4.7 1.8L12 16l-1.8-4.7L5.5 9.5l4.7-1.8z")
