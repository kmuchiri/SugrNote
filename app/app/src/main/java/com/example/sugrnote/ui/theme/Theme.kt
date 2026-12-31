package com.example.sugrnote.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.sugrnote.data.settings.DarkThemeStyle
import com.example.sugrnote.data.settings.ThemeMode

@Immutable
data class SugrExtendedColors(
    val longActing: Color,
    val shortActing: Color,
    val foodAccent: Color,
    val exerciseAccent: Color,
    val sleepAccent: Color,
    val cardContainer: Color,
    val cardBorder: Color,
    val subtleTileContainer: Color,
    val isDark: Boolean
)

val LocalSugrColors = staticCompositionLocalOf {
    SugrExtendedColors(
        longActing = InsulinLongActingLight,
        shortActing = InsulinShortActingLight,
        foodAccent = FoodAccentLight,
        exerciseAccent = ExerciseAccentLight,
        sleepAccent = SleepAccentLight,
        cardContainer = SurfaceLightCard,
        cardBorder = Color(0x1F000000),
        subtleTileContainer = Color(0xFFECEFF4),
        isDark = false
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Gray10,
    primaryContainer = Blue40,
    secondary = Teal80,
    onSecondary = Gray10,
    tertiary = Amber80,
    background = SurfaceDark,
    surface = Gray20,
    onBackground = Gray90,
    onSurface = Gray90
)

private val LightColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Gray99,
    primaryContainer = Blue90,
    secondary = Teal40,
    onSecondary = Gray99,
    tertiary = Amber40,
    background = SurfaceLight,
    surface = Gray95,
    onBackground = Gray10,
    onSurface = Gray10
)

private val lightScrim = android.graphics.Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val darkScrim = android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b)

private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun SugrNoteTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    darkThemeStyle: DarkThemeStyle = DarkThemeStyle.STANDARD,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    DisposableEffect(isDark) {
        val activity = context.findActivity()
        activity?.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ) { isDark },
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim,
                darkScrim,
            ) { isDark },
        )
        onDispose {}
    }

    val baseColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val isOled = isDark && darkThemeStyle == DarkThemeStyle.OLED
    val colorScheme = if (isOled) {
        baseColorScheme.copy(
            background = Color.Black,
            surface = Color.Black
        )
    } else {
        baseColorScheme
    }

    val sugrColors = if (isDark) {
        SugrExtendedColors(
            longActing = InsulinLongActingDark,
            shortActing = InsulinShortActingDark,
            foodAccent = FoodAccentDark,
            exerciseAccent = ExerciseAccentDark,
            sleepAccent = SleepAccentDark,
            cardContainer = if (isOled) SurfaceOledCard else SurfaceDarkCard,
            cardBorder = colorScheme.outlineVariant.copy(alpha = if (isOled) 0.55f else 0.45f),
            subtleTileContainer = if (isOled) Color(0xFF1B1D22) else Color(0xFF2B2E34),
            isDark = true
        )
    } else {
        SugrExtendedColors(
            longActing = InsulinLongActingLight,
            shortActing = InsulinShortActingLight,
            foodAccent = FoodAccentLight,
            exerciseAccent = ExerciseAccentLight,
            sleepAccent = SleepAccentLight,
            cardContainer = SurfaceLightCard,
            cardBorder = colorScheme.outlineVariant.copy(alpha = 0.6f),
            subtleTileContainer = Color(0xFFEAEEF5),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalSugrColors provides sugrColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
