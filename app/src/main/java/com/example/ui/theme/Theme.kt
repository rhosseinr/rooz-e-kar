package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppColorPalette
import com.example.data.ThemeSettings

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private fun buildLightColorScheme(palette: AppColorPalette): ColorScheme = when (palette) {
    AppColorPalette.COBALT -> lightColorScheme(
        primary = CobaltPrimary,
        onPrimary = CobaltOnPrimary,
        primaryContainer = CobaltPrimaryContainer,
        onPrimaryContainer = CobaltOnPrimaryContainer,
        secondary = TealSecondary,
        onSecondary = TealOnSecondary,
        secondaryContainer = TealSecondaryContainer,
        onSecondaryContainer = TealOnSecondaryContainer,
        tertiary = AmberTertiary,
        onTertiary = AmberOnTertiary,
        tertiaryContainer = AmberTertiaryContainer,
        onTertiaryContainer = AmberOnTertiaryContainer,
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = LightSurfaceContainerLowest,
        surfaceContainerLow = LightSurfaceContainerLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        surfaceContainerHighest = LightSurfaceContainerHighest,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        error = OverdueRed,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
    )
    AppColorPalette.EMERALD -> lightColorScheme(
        primary = Color(0xFF0E7A53),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFCFF4E2),
        onPrimaryContainer = Color(0xFF002114),
        secondary = Color(0xFF3E6373),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC9E9F7),
        onSecondaryContainer = Color(0xFF001F2A),
        tertiary = Color(0xFFB56E1D),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE4C4),
        onTertiaryContainer = Color(0xFF3B1E00),
        background = Color(0xFFF4F8F6),
        onBackground = Color(0xFF141E19),
        surface = Color(0xFFF9FCFA),
        onSurface = Color(0xFF141E19),
        surfaceVariant = Color(0xFFDEE9E3),
        onSurfaceVariant = Color(0xFF42524A),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFEEF5F1),
        surfaceContainer = Color(0xFFE7F0EB),
        surfaceContainerHigh = Color(0xFFE0EAE4),
        surfaceContainerHighest = Color(0xFFD8E4DD),
        outline = Color(0xFF6B7D74),
        outlineVariant = Color(0xFFCAD8D0),
        error = OverdueRed,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
    )
    AppColorPalette.VIOLET -> lightColorScheme(
        primary = Color(0xFF6442D6),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE8DEFF),
        onPrimaryContainer = Color(0xFF21005E),
        secondary = Color(0xFF625B71),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE8DEF8),
        onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Color(0xFF9C4164),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFD9E3),
        onTertiaryContainer = Color(0xFF3E001E),
        background = Color(0xFFF8F5FC),
        onBackground = Color(0xFF1B1823),
        surface = Color(0xFFFCF9FF),
        onSurface = Color(0xFF1B1823),
        surfaceVariant = Color(0xFFE7E1F2),
        onSurfaceVariant = Color(0xFF494359),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF3EEFA),
        surfaceContainer = Color(0xFFECE6F5),
        surfaceContainerHigh = Color(0xFFE6DFF0),
        surfaceContainerHighest = Color(0xFFDFD7EA),
        outline = Color(0xFF766E87),
        outlineVariant = Color(0xFFD1C8E0),
        error = OverdueRed,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
    )
    AppColorPalette.ROSE -> lightColorScheme(
        primary = Color(0xFFBA2D52),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFD9E0),
        onPrimaryContainer = Color(0xFF3F0016),
        secondary = Color(0xFF74565E),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFD9E2),
        onSecondaryContainer = Color(0xFF2B151B),
        tertiary = Color(0xFF9E5A1E),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE1C6),
        onTertiaryContainer = Color(0xFF331800),
        background = Color(0xFFFDF6F7),
        onBackground = Color(0xFF22191B),
        surface = Color(0xFFFFF9FA),
        onSurface = Color(0xFF22191B),
        surfaceVariant = Color(0xFFF2DFE3),
        onSurfaceVariant = Color(0xFF564247),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF9EEF0),
        surfaceContainer = Color(0xFFF4E7EA),
        surfaceContainerHigh = Color(0xFFEEE0E3),
        surfaceContainerHighest = Color(0xFFE8D8DC),
        outline = Color(0xFF876E74),
        outlineVariant = Color(0xFFE0C8CD),
        error = OverdueRed,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
    )
    AppColorPalette.AMBER -> lightColorScheme(
        primary = Color(0xFFA86200),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE3B8),
        onPrimaryContainer = Color(0xFF351D00),
        secondary = Color(0xFF6F5B40),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFAE0BE),
        onSecondaryContainer = Color(0xFF261905),
        tertiary = Color(0xFF346B5C),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFC2F0E2),
        onTertiaryContainer = Color(0xFF002018),
        background = Color(0xFFFDF8F1),
        onBackground = Color(0xFF201B14),
        surface = Color(0xFFFFFBF5),
        onSurface = Color(0xFF201B14),
        surfaceVariant = Color(0xFFF0E4D2),
        onSurfaceVariant = Color(0xFF524738),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF8F1E7),
        surfaceContainer = Color(0xFFF3EBDF),
        surfaceContainerHigh = Color(0xFFEDE4D7),
        surfaceContainerHighest = Color(0xFFE6DCCE),
        outline = Color(0xFF82735F),
        outlineVariant = Color(0xFFDDD0BE),
        error = OverdueRed,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
    )
    AppColorPalette.TEAL -> lightColorScheme(
        primary = Color(0xFF006D6C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFBDF2F0),
        onPrimaryContainer = Color(0xFF002020),
        secondary = Color(0xFF4A6363),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCCE8E7),
        onSecondaryContainer = Color(0xFF051F1F),
        tertiary = Color(0xFF4B607C),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD3E4FF),
        onTertiaryContainer = Color(0xFF031C35),
        background = Color(0xFFF3F8F8),
        onBackground = Color(0xFF141D1D),
        surface = Color(0xFFF8FCFC),
        onSurface = Color(0xFF141D1D),
        surfaceVariant = Color(0xFFDAE8E7),
        onSurfaceVariant = Color(0xFF3F4F4F),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFECF4F4),
        surfaceContainer = Color(0xFFE5EEED),
        surfaceContainerHigh = Color(0xFFDFE8E8),
        surfaceContainerHighest = Color(0xFFD8E2E2),
        outline = Color(0xFF6B7C7C),
        outlineVariant = Color(0xFFC8D7D6),
        error = OverdueRed,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
    )
}

private fun buildDarkColorScheme(palette: AppColorPalette): ColorScheme = when (palette) {
    AppColorPalette.COBALT -> darkColorScheme(
        primary = DarkPrimary,
        onPrimary = DarkOnPrimary,
        primaryContainer = DarkPrimaryContainer,
        onPrimaryContainer = DarkOnPrimaryContainer,
        secondary = DarkSecondary,
        onSecondary = DarkOnSecondary,
        secondaryContainer = DarkSecondaryContainer,
        onSecondaryContainer = DarkOnSecondaryContainer,
        tertiary = DarkTertiary,
        onTertiary = DarkOnTertiary,
        tertiaryContainer = DarkTertiaryContainer,
        onTertiaryContainer = DarkOnTertiaryContainer,
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = DarkSurfaceContainerLowest,
        surfaceContainerLow = DarkSurfaceContainerLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        surfaceContainerHighest = DarkSurfaceContainerHighest,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        error = OverdueRedDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
    )
    AppColorPalette.EMERALD -> darkColorScheme(
        primary = Color(0xFF7CE0B5),
        onPrimary = Color(0xFF003824),
        primaryContainer = Color(0xFF005236),
        onPrimaryContainer = Color(0xFFCFF4E2),
        secondary = Color(0xFFA7CEDA),
        onSecondary = Color(0xFF0D3442),
        secondaryContainer = Color(0xFF264C5A),
        onSecondaryContainer = Color(0xFFC9E9F7),
        tertiary = Color(0xFFFFB96E),
        onTertiary = Color(0xFF472700),
        tertiaryContainer = Color(0xFF693B00),
        onTertiaryContainer = Color(0xFFFFE4C4),
        background = Color(0xFF0E1512),
        onBackground = Color(0xFFE3EBE7),
        surface = Color(0xFF111916),
        onSurface = Color(0xFFE3EBE7),
        surfaceVariant = Color(0xFF222D28),
        onSurfaceVariant = Color(0xFF9EB0A6),
        surfaceContainerLowest = Color(0xFF090F0C),
        surfaceContainerLow = Color(0xFF161F1B),
        surfaceContainer = Color(0xFF1C2622),
        surfaceContainerHigh = Color(0xFF232E29),
        surfaceContainerHighest = Color(0xFF2B3832),
        outline = Color(0xFF6E8076),
        outlineVariant = Color(0xFF2E3C35),
        error = OverdueRedDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
    )
    AppColorPalette.VIOLET -> darkColorScheme(
        primary = Color(0xFFCFBCFF),
        onPrimary = Color(0xFF350998),
        primaryContainer = Color(0xFF4C25B4),
        onPrimaryContainer = Color(0xFFE8DEFF),
        secondary = Color(0xFFCCC2DC),
        onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458),
        onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Color(0xFFFFB0C8),
        onTertiary = Color(0xFF5E1133),
        tertiaryContainer = Color(0xFF7E294C),
        onTertiaryContainer = Color(0xFFFFD9E3),
        background = Color(0xFF121018),
        onBackground = Color(0xFFE8E2F0),
        surface = Color(0xFF15131C),
        onSurface = Color(0xFFE8E2F0),
        surfaceVariant = Color(0xFF272233),
        onSurfaceVariant = Color(0xFFACA3BD),
        surfaceContainerLowest = Color(0xFF0C0A11),
        surfaceContainerLow = Color(0xFF1B1823),
        surfaceContainer = Color(0xFF211E2B),
        surfaceContainerHigh = Color(0xFF282434),
        surfaceContainerHighest = Color(0xFF322D40),
        outline = Color(0xFF78708A),
        outlineVariant = Color(0xFF383247),
        error = OverdueRedDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
    )
    AppColorPalette.ROSE -> darkColorScheme(
        primary = Color(0xFFFFB2C1),
        onPrimary = Color(0xFF660026),
        primaryContainer = Color(0xFF8F1439),
        onPrimaryContainer = Color(0xFFFFD9E0),
        secondary = Color(0xFFE3BDC6),
        onSecondary = Color(0xFF422930),
        secondaryContainer = Color(0xFF5B3F46),
        onSecondaryContainer = Color(0xFFFFD9E2),
        tertiary = Color(0xFFFFB87B),
        onTertiary = Color(0xFF512700),
        tertiaryContainer = Color(0xFF733B08),
        onTertiaryContainer = Color(0xFFFFE1C6),
        background = Color(0xFF161012),
        onBackground = Color(0xFFEEE0E3),
        surface = Color(0xFF1A1315),
        onSurface = Color(0xFFEEE0E3),
        surfaceVariant = Color(0xFF2E2225),
        onSurfaceVariant = Color(0xFFBBA3A8),
        surfaceContainerLowest = Color(0xFF100B0C),
        surfaceContainerLow = Color(0xFF1F171A),
        surfaceContainer = Color(0xFF261D20),
        surfaceContainerHigh = Color(0xFF2E2327),
        surfaceContainerHighest = Color(0xFF382B30),
        outline = Color(0xFF8A7076),
        outlineVariant = Color(0xFF423136),
        error = OverdueRedDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
    )
    AppColorPalette.AMBER -> darkColorScheme(
        primary = Color(0xFFFFBA66),
        onPrimary = Color(0xFF4E2A00),
        primaryContainer = Color(0xFF734100),
        onPrimaryContainer = Color(0xFFFFE3B8),
        secondary = Color(0xFFDDC3A1),
        onSecondary = Color(0xFF3E2D16),
        secondaryContainer = Color(0xFF56432A),
        onSecondaryContainer = Color(0xFFFAE0BE),
        tertiary = Color(0xFF9AD3C4),
        onTertiary = Color(0xFF00382E),
        tertiaryContainer = Color(0xFF1B5245),
        onTertiaryContainer = Color(0xFFC2F0E2),
        background = Color(0xFF15120D),
        onBackground = Color(0xFFEDE4D8),
        surface = Color(0xFF191510),
        onSurface = Color(0xFFEDE4D8),
        surfaceVariant = Color(0xFF2D261D),
        onSurfaceVariant = Color(0xFFB8AB99),
        surfaceContainerLowest = Color(0xFF0F0C08),
        surfaceContainerLow = Color(0xFF1E1913),
        surfaceContainer = Color(0xFF251F18),
        surfaceContainerHigh = Color(0xFF2D261E),
        surfaceContainerHighest = Color(0xFF372F26),
        outline = Color(0xFF867764),
        outlineVariant = Color(0xFF40362B),
        error = OverdueRedDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
    )
    AppColorPalette.TEAL -> darkColorScheme(
        primary = Color(0xFF6AD9D7),
        onPrimary = Color(0xFF003736),
        primaryContainer = Color(0xFF00504F),
        onPrimaryContainer = Color(0xFFBDF2F0),
        secondary = Color(0xFFB0CCCB),
        onSecondary = Color(0xFF1B3535),
        secondaryContainer = Color(0xFF324B4B),
        onSecondaryContainer = Color(0xFFCCE8E7),
        tertiary = Color(0xFFB2C8EA),
        onTertiary = Color(0xFF1B324C),
        tertiaryContainer = Color(0xFF334863),
        onTertiaryContainer = Color(0xFFD3E4FF),
        background = Color(0xFF0D1414),
        onBackground = Color(0xFFE0ECEC),
        surface = Color(0xFF101818),
        onSurface = Color(0xFFE0ECEC),
        surfaceVariant = Color(0xFF212D2D),
        onSurfaceVariant = Color(0xFF9CB0B0),
        surfaceContainerLowest = Color(0xFF080E0E),
        surfaceContainerLow = Color(0xFF151E1E),
        surfaceContainer = Color(0xFF1B2525),
        surfaceContainerHigh = Color(0xFF222D2D),
        surfaceContainerHighest = Color(0xFF2A3737),
        outline = Color(0xFF6A7D7D),
        outlineVariant = Color(0xFF2E3C3C),
        error = OverdueRedDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
    )
}

fun AppColorPalette.swatchColor(dark: Boolean = false): Color = when (this) {
    AppColorPalette.COBALT -> if (dark) DarkPrimary else CobaltPrimary
    AppColorPalette.EMERALD -> if (dark) Color(0xFF7CE0B5) else Color(0xFF0E7A53)
    AppColorPalette.VIOLET -> if (dark) Color(0xFFCFBCFF) else Color(0xFF6442D6)
    AppColorPalette.ROSE -> if (dark) Color(0xFFFFB2C1) else Color(0xFFBA2D52)
    AppColorPalette.AMBER -> if (dark) Color(0xFFFFBA66) else Color(0xFFA86200)
    AppColorPalette.TEAL -> if (dark) Color(0xFF6AD9D7) else Color(0xFF006D6C)
}

private fun ColorScheme.withAmoledDark(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0D),
    surfaceContainer = Color(0xFF121216),
    surfaceContainerHigh = Color(0xFF1A1A20),
    surfaceContainerHighest = Color(0xFF24242C),
)

val RoozkarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RoozkarTheme(
    settings: ThemeSettings = ThemeSettings(),
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkColorScheme(settings.palette)
        else -> buildLightColorScheme(settings.palette)
    }
    val colorScheme = if (darkTheme && settings.amoledDark) {
        baseScheme.withAmoledDark()
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val typography = remember(settings.fontFamily) {
        buildRoozkarTypography(settings.fontFamily)
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalIsDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = RoozkarShapes,
            content = content,
        )
    }
}
