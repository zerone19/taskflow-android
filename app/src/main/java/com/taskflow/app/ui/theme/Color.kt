package com.taskflow.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.taskflow.app.data.model.AppTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// === Warna dari design/taskflow/DESIGN.md (frontmatter YAML) ===

// Primary — Electric Indigo
val ElectricIndigo = Color(0xFF3525CD)
val ElectricIndigoContainer = Color(0xFF4F46E5)
val OnElectricIndigoContainer = Color(0xFFDAD7FF)
val InversePrimary = Color(0xFFC3C0FF)

// Secondary — Teal
val Teal = Color(0xFF006A61)
val TealContainer = Color(0xFF86F2E4)
val OnTealContainer = Color(0xFF006F66)

// Tertiary
val SlateBlue = Color(0xFF004C76)
val OnSlateBlue = Color(0xFFFFFFFF)
val SlateBlueContainer = Color(0xFF00659A)
val OnSlateBlueContainer = Color(0xFFBEDFFF)

// Error
val CrimsonRed = Color(0xFFBA1A1A)
val OnCrimsonRed = Color(0xFFFFFFFF)
val CrimsonContainer = Color(0xFFFFDAD6)
val OnCrimsonContainer = Color(0xFF93000A)

// Surfaces
val WarmSlateBackground = Color(0xFFFAF8FF)
val PureWhite = Color(0xFFFFFFFF)
val OnWarmSlate = Color(0xFF131B2E)
val OnWarmSlateVariant = Color(0xFF464555)
val InverseSurface = Color(0xFF283044)
val InverseOnSurface = Color(0xFFEEF0FF)
val OutlineGrey = Color(0xFF777587)
val OutlineVariantGrey = Color(0xFFC7C4D8)
val SurfaceTintIndigo = Color(0xFF4D44E3)

// Surface containers (light mode)
val SurfaceContainerLowest = Color(0xFFFFFFFF)
val SurfaceContainerLow = Color(0xFFF2F3FF)
val SurfaceContainer = Color(0xFFEAEDFF)
val SurfaceContainerHigh = Color(0xFFE2E7FF)
val SurfaceContainerHighest = Color(0xFFDAE2FD)
val SurfaceVariantWarm = Color(0xFFDAE2FD)

// Dark mode surfaces (dari DESIGN.md section Surface Elevation System)
val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1E293B)
val DarkSurfaceContainerLow = Color(0xFF161F30)
val DarkSurfaceContainer = Color(0xFF243248)
val DarkSurfaceContainerHigh = Color(0xFF334155)
val DarkOnSurface = Color(0xFFE2E8F0)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)

// Priority semantic colors
val PriorityHigh = Color(0xFFEF4444)
val PriorityMedium = Color(0xFFF59E0B)
val PriorityLow = Color(0xFF10B981)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6735E8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEAE3FF),
    onPrimaryContainer = Color(0xFF311376),
    secondary = Color(0xFF6133CE),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEAE3FF),
    onSecondaryContainer = Color(0xFF311376),
    tertiary = Color(0xFF7B46ED),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEAE3FF),
    onTertiaryContainer = Color(0xFF311376),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1C152B),
    surface = Color(0xFFF7F5FF),
    onSurface = Color(0xFF1C152B),
    onSurfaceVariant = Color(0xFF564E69),
    outline = Color(0xFF766D89),
    outlineVariant = Color(0xFFE1DBEE),
    surfaceContainerLow = Color(0xFFF9F8FF),
    surfaceContainer = Color(0xFFEFEAF9),
    surfaceContainerHigh = Color(0xFFEAE4FA),
    surfaceContainerHighest = Color(0xFFE4DDF6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC2A7FF),
    onPrimary = Color(0xFF2B006C),
    primaryContainer = Color(0xFF432784),
    onPrimaryContainer = Color(0xFFEEE6FF),
    secondary = Color(0xFFC2A7FF),
    onSecondary = Color(0xFF2B006C),
    secondaryContainer = Color(0xFF432784),
    onSecondaryContainer = Color(0xFFEEE6FF),
    tertiary = Color(0xFF7441EA),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF432784),
    onTertiaryContainer = Color(0xFFEEE6FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFAF7FF),
    surface = Color(0xFF15131B),
    onSurface = Color(0xFFFAF7FF),
    onSurfaceVariant = Color(0xFFC9C2D9),
    outline = Color(0xFF9C92B0),
    outlineVariant = Color(0xFF383344),
    surfaceContainerLow = Color(0xFF18151F),
    surfaceContainer = Color(0xFF26212F),
    surfaceContainerHigh = Color(0xFF312B3C),
    surfaceContainerHighest = Color(0xFF40384F),
)

private fun customDark(
    base: Color, card: Color, raised: Color, text: Color, muted: Color,
    accent: Color, action: Color, highlight: Color, error: Color
): ColorScheme = darkColorScheme(
    background = base, onBackground = text, surface = card, onSurface = text,
    surfaceVariant = raised, onSurfaceVariant = muted,
    surfaceDim = base, surfaceBright = raised, surfaceTint = accent,
    surfaceContainerLowest = base, surfaceContainerLow = card, surfaceContainer = raised,
    surfaceContainerHigh = raised, surfaceContainerHighest = raised,
    primary = accent, onPrimary = base, primaryContainer = raised, onPrimaryContainer = text,
    secondary = highlight, onSecondary = base, secondaryContainer = raised, onSecondaryContainer = text,
    tertiary = action, onTertiary = base, tertiaryContainer = raised, onTertiaryContainer = text,
    error = error, onError = base, errorContainer = raised, onErrorContainer = error,
    outline = muted, outlineVariant = raised, inverseSurface = text, inverseOnSurface = base,
    inversePrimary = card, scrim = Color.Black
)

private val Catppuccin = customDark(
    base = Color(0xFF181825), card = Color(0xFF1E1E2E), raised = Color(0xFF313244),
    text = Color(0xFFCDD6F4), muted = Color(0xFFBAC2DE), accent = Color(0xFFCBA6F7),
    action = Color(0xFFFAB387), highlight = Color(0xFF94E2D5), error = Color(0xFFF38BA8)
)
private val NightTokyo = customDark(
    base = Color(0xFF16161E), card = Color(0xFF1A1B26), raised = Color(0xFF292E42),
    text = Color(0xFFC0CAF5), muted = Color(0xFFA9B1D6), accent = Color(0xFF7AA2F7),
    action = Color(0xFF7DCFFF), highlight = Color(0xFFBB9AF7), error = Color(0xFFF7768E)
)
private val Dracula = customDark(
    base = Color(0xFF20212B), card = Color(0xFF282A36), raised = Color(0xFF44475A),
    text = Color(0xFFF8F8F2), muted = Color(0xFFD2D4E4), accent = Color(0xFFFF79C6),
    action = Color(0xFF50FA7B), highlight = Color(0xFFBD93F9), error = Color(0xFFFF8585)
)
private val Monochrome = customDark(
    base = Color(0xFF090909), card = Color(0xFF181818), raised = Color(0xFF333333),
    text = Color.White, muted = Color(0xFFCCCCCC), accent = Color.White,
    action = Color(0xFFE5E5E5), highlight = Color(0xFFAAAAAA), error = Color.White
)

internal fun AppTheme.scheme(systemDark: Boolean): ColorScheme = when (resolve(systemDark)) {
    AppTheme.LIGHT -> LightColors
    AppTheme.DARK -> DarkColors
    AppTheme.CATPPUCCIN -> Catppuccin
    AppTheme.NIGHT_TOKYO -> NightTokyo
    AppTheme.DRACULA -> Dracula
    AppTheme.MONOCHROME -> Monochrome
    AppTheme.SYSTEM -> error("System theme must be resolved")
}

internal val LocalAppTheme = staticCompositionLocalOf { AppTheme.LIGHT }

@Composable
fun TaskFlowTheme(
    theme: AppTheme = AppTheme.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalAppTheme provides theme.resolve(systemDark)) {
        MaterialTheme(
            colorScheme = theme.scheme(systemDark),
            typography = TaskFlowTypography,
            shapes = TaskFlowShapes,
            content = content
        )
    }
}
