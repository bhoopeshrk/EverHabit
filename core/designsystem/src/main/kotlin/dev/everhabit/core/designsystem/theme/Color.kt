package dev.everhabit.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Botanical Bento palette (Deep Canopy). Values mirror `docs/everhabit_design_system.md` and the
 * approved Stitch design-system asset. Colour is never the only carrier of status: components pair
 * these tokens with icons and text.
 */
object Canopy {
    val Background = Color(0xFF0E1512)
    val Surface = Color(0xFF1E2C26)
    val SurfaceRaised = Color(0xFF25362F)
    val OnBackground = Color(0xFFF2F5F2)
    val OnSurfaceVariant = Color(0xFF9FB0A7)
    val Outline = Color(0xFF2A3B34)
    val OutlineStrong = Color(0xFF42544C)

    val Primary = Color(0xFF7CE0B8)
    val OnPrimary = Color(0xFF0B241A)
    val PrimaryContainer = Color(0xFF194736)
    val OnPrimaryContainer = Color(0xFFA8F0D2)

    val Secondary = Color(0xFFF2B880)
    val OnSecondary = Color(0xFF2B1906)
    val SecondaryContainer = Color(0xFF4A2D11)
    val OnSecondaryContainer = Color(0xFFFAD7B4)

    val Error = Color(0xFFFFB4AB)
    val OnError = Color(0xFF690005)
    val ErrorContainer = Color(0xFF93000A)
    val OnErrorContainer = Color(0xFFFFDAD6)
}

object Paper {
    val Background = Color(0xFFF5F8F6)
    val Surface = Color(0xFFE1EAE4)
    val SurfaceRaised = Color(0xFFFFFFFF)
    val OnBackground = Color(0xFF101B16)
    val OnSurfaceVariant = Color(0xFF42544C)
    val Outline = Color(0xFFC3D1C9)
    val OutlineStrong = Color(0xFF8FA79B)

    val Primary = Color(0xFF2E7D5B)
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = Color(0xFFBEEAD7)
    val OnPrimaryContainer = Color(0xFF0B2E20)

    val Secondary = Color(0xFF8C5319)
    val OnSecondary = Color(0xFFFFFFFF)
    val SecondaryContainer = Color(0xFFFCE0C5)
    val OnSecondaryContainer = Color(0xFF3B2005)

    val Error = Color(0xFFBA1A1A)
    val OnError = Color(0xFFFFFFFF)
    val ErrorContainer = Color(0xFFFFDAD6)
    val OnErrorContainer = Color(0xFF93000A)
}

val EverHabitDarkColorScheme = darkColorScheme(
    primary = Canopy.Primary,
    onPrimary = Canopy.OnPrimary,
    primaryContainer = Canopy.PrimaryContainer,
    onPrimaryContainer = Canopy.OnPrimaryContainer,
    secondary = Canopy.Secondary,
    onSecondary = Canopy.OnSecondary,
    secondaryContainer = Canopy.SecondaryContainer,
    onSecondaryContainer = Canopy.OnSecondaryContainer,
    background = Canopy.Background,
    onBackground = Canopy.OnBackground,
    surface = Canopy.Surface,
    onSurface = Canopy.OnBackground,
    surfaceVariant = Canopy.SurfaceRaised,
    onSurfaceVariant = Canopy.OnSurfaceVariant,
    outline = Canopy.Outline,
    outlineVariant = Canopy.OutlineStrong,
    error = Canopy.Error,
    onError = Canopy.OnError,
    errorContainer = Canopy.ErrorContainer,
    onErrorContainer = Canopy.OnErrorContainer,
)

val EverHabitLightColorScheme = lightColorScheme(
    primary = Paper.Primary,
    onPrimary = Paper.OnPrimary,
    primaryContainer = Paper.PrimaryContainer,
    onPrimaryContainer = Paper.OnPrimaryContainer,
    secondary = Paper.Secondary,
    onSecondary = Paper.OnSecondary,
    secondaryContainer = Paper.SecondaryContainer,
    onSecondaryContainer = Paper.OnSecondaryContainer,
    background = Paper.Background,
    onBackground = Paper.OnBackground,
    surface = Paper.Surface,
    onSurface = Paper.OnBackground,
    surfaceVariant = Paper.SurfaceRaised,
    onSurfaceVariant = Paper.OnSurfaceVariant,
    outline = Paper.Outline,
    outlineVariant = Paper.OutlineStrong,
    error = Paper.Error,
    onError = Paper.OnError,
    errorContainer = Paper.ErrorContainer,
    onErrorContainer = Paper.OnErrorContainer,
)
