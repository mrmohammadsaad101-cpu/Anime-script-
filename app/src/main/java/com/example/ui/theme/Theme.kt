package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ShonenAccents(
    val vermilion: Color,
    val cyan: Color,
    val gold: Color,
    val emerald: Color,
    val violet: Color,
    val inkBorder: Color
)

val LocalShonenAccents = staticCompositionLocalOf {
    ShonenAccents(
        vermilion = ShonenVermilion,
        cyan = AuraCyan,
        gold = SolarGold,
        emerald = SignalEmerald,
        violet = SignalViolet,
        inkBorder = InkOutline
    )
}

private val StudioDarkColorScheme = darkColorScheme(
    primary = ShonenVermilion,
    onPrimary = Color.White,
    primaryContainer = ShonenVermilionContainer,
    onPrimaryContainer = OnShonenVermilionContainer,
    secondary = AuraCyan,
    onSecondary = InkVoid,
    secondaryContainer = AuraCyanContainer,
    onSecondaryContainer = OnAuraCyanContainer,
    tertiary = SolarGold,
    onTertiary = InkVoid,
    tertiaryContainer = SolarGoldContainer,
    onTertiaryContainer = OnSolarGoldContainer,
    background = InkVoid,
    onBackground = PaperWhite,
    surface = InkSurface,
    onSurface = PaperWhite,
    surfaceVariant = InkSurfaceHigh,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = InkVoid,
    surfaceContainerLow = InkSurface,
    surfaceContainer = InkSurfaceHigh,
    surfaceContainerHigh = InkSurfaceHighest,
    surfaceContainerHighest = InkSurfaceHighest,
    outline = InkOutline,
    outlineVariant = InkOutlineVariant,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = OnShonenVermilionContainer
)

private val MangaLightColorScheme = lightColorScheme(
    primary = ShonenVermilionDark,
    onPrimary = Color.White,
    primaryContainer = MangaVermilionContainer,
    onPrimaryContainer = Color(0xFF410008),
    secondary = AuraCyanDark,
    onSecondary = Color.White,
    secondaryContainer = MangaCyanContainer,
    onSecondaryContainer = Color(0xFF002028),
    tertiary = Color(0xFFB37B00),
    onTertiary = Color.White,
    tertiaryContainer = MangaGoldContainer,
    onTertiaryContainer = Color(0xFF2B1B00),
    background = MangaPaper,
    onBackground = MangaInk,
    surface = MangaSurface,
    onSurface = MangaInk,
    surfaceVariant = MangaSurfaceHigh,
    onSurfaceVariant = MangaInkMuted,
    surfaceContainerLowest = MangaSurface,
    surfaceContainerLow = MangaPaper,
    surfaceContainer = MangaSurfaceHigh,
    surfaceContainerHigh = MangaSurfaceHighest,
    surfaceContainerHighest = MangaSurfaceHighest,
    outline = MangaOutline,
    outlineVariant = MangaSurfaceHighest,
    error = Color(0xFFBA1A28),
    onError = Color.White,
    errorContainer = MangaVermilionContainer,
    onErrorContainer = Color(0xFF410008)
)

// Crisp, slightly angular shonen-panel shapes (avoid mushy generic blobs)
val AnimeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun AnimeScriptTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else MangaLightColorScheme
    val accents = if (darkTheme) {
        ShonenAccents(
            vermilion = ShonenVermilion,
            cyan = AuraCyan,
            gold = SolarGold,
            emerald = SignalEmerald,
            violet = SignalViolet,
            inkBorder = InkOutline
        )
    } else {
        ShonenAccents(
            vermilion = ShonenVermilionDark,
            cyan = AuraCyanDark,
            gold = Color(0xFFC48200),
            emerald = Color(0xFF0B8A5B),
            violet = Color(0xFF6D28D9),
            inkBorder = MangaOutline
        )
    }

    CompositionLocalProvider(LocalShonenAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AnimeTypography,
            shapes = AnimeShapes,
            content = content
        )
    }
}
