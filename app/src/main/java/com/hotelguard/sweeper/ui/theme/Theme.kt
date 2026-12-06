package com.hotelguard.sweeper.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class EditorialTokens(
    val isDark: Boolean,
    val canvas: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val berryStart: Color,
    val berryEnd: Color,
    val darkBannerBg: Color,
    val darkBannerBorder: Color,
    val blushStart: Color,
    val blushEnd: Color,
    val pillInkBg: Color,
    val pillInkFg: Color,
    val floatingNavBg: Color,
    val floatingNavBorder: Color,
    val amberAccent: Color,
    val plumAccent: Color,
    val safeGreen: Color,
    val dangerRed: Color
) {
    val berryBrush: Brush
        get() = Brush.linearGradient(listOf(berryStart, berryEnd))

    val blushBrush: Brush
        get() = Brush.linearGradient(listOf(blushStart, blushEnd))
}

val LocalEditorialTokens = staticCompositionLocalOf {
    EditorialTokens(
        isDark = false,
        canvas = Color(0xFFF7F3EE),
        cardSurface = Color.White,
        cardBorder = Color(0xFFECE6DF),
        subtleSurface = Color(0xFFEFEAE3),
        divider = Color(0xFFECE6DF),
        textPrimary = Color(0xFF141312),
        textSecondary = Color(0xFF6F6862),
        berryStart = Color(0xFFD8005E),
        berryEnd = Color(0xFF9C0047),
        darkBannerBg = Color(0xFF0A0A0D),
        darkBannerBorder = Color(0xFF202026),
        blushStart = Color(0xFFFDEFF3),
        blushEnd = Color(0xFFF9DFE8),
        pillInkBg = Color(0xFF0D0D10),
        pillInkFg = Color.White,
        floatingNavBg = Color(0xEB353537),
        floatingNavBorder = Color.White.copy(alpha = 0.14f),
        amberAccent = Color(0xFFEBA205),
        plumAccent = Color(0xFF6A3277),
        safeGreen = Color(0xFF0E9F6E),
        dangerRed = Color(0xFFD62839)
    )
}

private val EditorialLightScheme = lightColorScheme(
    primary = Color(0xFFBD0052),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E3),
    onPrimaryContainer = Color(0xFF3E0018),
    secondary = Color(0xFF6A3277),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF4DDF8),
    onSecondaryContainer = Color(0xFF2B0036),
    tertiary = Color(0xFFEBA205),
    onTertiary = Color(0xFF261900),
    background = Color(0xFFF7F3EE),
    onBackground = Color(0xFF141312),
    surface = Color.White,
    onSurface = Color(0xFF141312),
    surfaceVariant = Color(0xFFEFEAE3),
    onSurfaceVariant = Color(0xFF6F6862),
    outline = Color(0xFFDCD5CD)
)

private val EditorialDarkScheme = darkColorScheme(
    primary = Color(0xFFFF4D8D),
    onPrimary = Color(0xFF3A0016),
    primaryContainer = Color(0xFF7D0036),
    onPrimaryContainer = Color(0xFFFFD9E3),
    secondary = Color(0xFFD5A6E2),
    onSecondary = Color(0xFF380F44),
    secondaryContainer = Color(0xFF522360),
    onSecondaryContainer = Color(0xFFF5DBFC),
    tertiary = Color(0xFFFFC145),
    onTertiary = Color(0xFF3A2600),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F2EE),
    surface = Color(0xFF141418),
    onSurface = Color(0xFFF5F2EE),
    surfaceVariant = Color(0xFF1F1F25),
    onSurfaceVariant = Color(0xFFA29C98),
    outline = Color(0xFF2C2C33)
)

private val GuardShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp)
)

private val EditorialTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 31.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun HotelGuardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> EditorialDarkScheme
        else -> EditorialLightScheme
    }

    val colorScheme = if (darkTheme) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color(0xFF141418),
            surfaceVariant = Color(0xFF1F1F25),
            onBackground = Color(0xFFF5F2EE),
            onSurface = Color(0xFFF5F2EE)
        )
    } else {
        baseScheme
    }

    val tokens = if (darkTheme) {
        EditorialTokens(
            isDark = true,
            canvas = Color.Black,
            cardSurface = Color(0xFF141418),
            cardBorder = Color(0xFF26262E),
            subtleSurface = Color(0xFF1D1D24),
            divider = Color(0xFF24242C),
            textPrimary = Color(0xFFF5F2EE),
            textSecondary = Color(0xFFA29C98),
            berryStart = Color(0xFFE91E6E),
            berryEnd = Color(0xFFA6004B),
            darkBannerBg = Color(0xFF17171D),
            darkBannerBorder = Color(0xFF2F2F38),
            blushStart = Color(0xFF25101A),
            blushEnd = Color(0xFF19121B),
            pillInkBg = Color(0xFFF5F2EE),
            pillInkFg = Color(0xFF0D0D10),
            floatingNavBg = Color(0xEB222227),
            floatingNavBorder = Color.White.copy(alpha = 0.14f),
            amberAccent = Color(0xFFE6A212),
            plumAccent = Color(0xFF7D3C8D),
            safeGreen = Color(0xFF34D399),
            dangerRed = Color(0xFFFF5C6C)
        )
    } else {
        EditorialTokens(
            isDark = false,
            canvas = Color(0xFFF7F3EE),
            cardSurface = Color.White,
            cardBorder = Color(0xFFECE6DF),
            subtleSurface = Color(0xFFEFEAE3),
            divider = Color(0xFFECE6DF),
            textPrimary = Color(0xFF141312),
            textSecondary = Color(0xFF6F6862),
            berryStart = Color(0xFFD8005E),
            berryEnd = Color(0xFF9C0047),
            darkBannerBg = Color(0xFF0A0A0D),
            darkBannerBorder = Color(0xFF222229),
            blushStart = Color(0xFFFDEFF3),
            blushEnd = Color(0xFFF9DFE8),
            pillInkBg = Color(0xFF0D0D10),
            pillInkFg = Color.White,
            floatingNavBg = Color(0xEB353537),
            floatingNavBorder = Color.White.copy(alpha = 0.14f),
            amberAccent = Color(0xFFEBA205),
            plumAccent = Color(0xFF6A3277),
            safeGreen = Color(0xFF0E9F6E),
            dangerRed = Color(0xFFD62839)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalEditorialTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EditorialTypography,
            shapes = GuardShapes,
            content = content
        )
    }
}
