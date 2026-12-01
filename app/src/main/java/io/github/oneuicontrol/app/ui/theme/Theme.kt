package io.github.oneuicontrol.app.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Neutrals from the v0.5 design (warm grey, light only). */
object Ink {
    val paper = Color(0xFFF5F3F2)
    val surface = Color(0xFFFEFEFD)
    val surface2 = Color(0xFFEDEBE9)
    val ink = Color(0xFF1B1715)
    val ink2 = Color(0xFF5C5754)
    val ink3 = Color(0xFF8C8886)
    val line = Color(0xFFE4E2E0)
    val snack = Color(0xFF2A2523)
    val snackInk = Color(0xFFF3F1F0)
    val okOnDark = Color(0xFF7FD394)
}

/** Fixed status hues, independent of the wallpaper accent. */
@Immutable
enum class Tone(val graphic: Color, val ink: Color, val soft: Color) {
    OK(Color(0xFF32A155), Color(0xFF006E30), Color(0xFFD9F6DD)),
    WARN(Color(0xFFEBA42C), Color(0xFFA86100), Color(0xFFFEEFCF)),
    RISK(Color(0xFFDB373A), Color(0xFFB71824), Color(0xFFFFE7E6)),
    INFO(Color(0xFF3883D1), Color(0xFF0E5CAF), Color(0xFFDEEFFF)),
    STRICT(Color(0xFF7D5CC7), Color(0xFF6441A9), Color(0xFFEEE9FF)),
    IDLE(Color(0xFFA8A49F), Color(0xFF59544F), Color(0xFFEAE7E5))
}

/** The wallpaper colour One UI hands to apps; terracotta when the system has none. */
@Immutable
data class Accent(val main: Color, val ink: Color, val soft: Color)

private val TerracottaAccent = Accent(Color(0xFFCB713F), Color(0xFFA1481C), Color(0xFFFDE4D4))

val LocalAccent = staticCompositionLocalOf { TerracottaAccent }

@Composable
fun OneUICareTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val accent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = dynamicLightColorScheme(ctx)
        Accent(dyn.primary, dyn.primary, dyn.primaryContainer)
    } else {
        TerracottaAccent
    }
    val scheme = lightColorScheme(
        primary = accent.main,
        onPrimary = Color.White,
        primaryContainer = accent.soft,
        onPrimaryContainer = accent.ink,
        background = Ink.paper,
        onBackground = Ink.ink,
        surface = Ink.surface,
        onSurface = Ink.ink,
        surfaceVariant = Ink.surface2,
        onSurfaceVariant = Ink.ink2,
        surfaceContainerLow = Ink.surface,
        surfaceContainer = Ink.surface,
        surfaceContainerHigh = Ink.surface,
        outline = Ink.ink3,
        outlineVariant = Ink.line
    )
    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
