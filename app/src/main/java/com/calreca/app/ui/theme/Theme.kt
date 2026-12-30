package com.calreca.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calreca.app.R
import com.calreca.app.domain.model.TextScaleOption
import com.calreca.app.domain.model.ThemeModeOption

// Expressive Botanical Emerald + Spiced Areca Palette (high surface contrast for M3E groups)
private val EmeraldPrimaryLight = Color(0xFF0E5A36)
private val EmeraldOnPrimaryLight = Color(0xFFFFFFFF)
private val EmeraldPrimaryContainerLight = Color(0xFFB6F0CA)
private val EmeraldOnPrimaryContainerLight = Color(0xFF002110)

private val SpiceSecondaryLight = Color(0xFFA24B00)
private val SpiceOnSecondaryLight = Color(0xFFFFFFFF)
private val SpiceSecondaryContainerLight = Color(0xFFFFDBC2)
private val SpiceOnSecondaryContainerLight = Color(0xFF351400)

private val BerryTertiaryLight = Color(0xFF8C3648)
private val BerryOnTertiaryLight = Color(0xFFFFFFFF)
private val BerryTertiaryContainerLight = Color(0xFFFFD9DF)
private val BerryOnTertiaryContainerLight = Color(0xFF3A0716)

// Intentional tonal step between canvas and white segmented items
private val CanvasLight = Color(0xFFF3EFE8)
private val SurfaceLowestLight = Color(0xFFFFFFFF)
private val SurfaceLowLight = Color(0xFFECE7DF)
private val SurfaceContainerLight = Color(0xFFE6E0D7)
private val SurfaceHighLight = Color(0xFFDFD8CE)
private val SurfaceHighestLight = Color(0xFFD7CFC4)
private val OnSurfaceLight = Color(0xFF1A1916)
private val OnSurfaceVariantLight = Color(0xFF504B44)
private val OutlineLight = Color(0xFF807A71)
private val OutlineVariantLight = Color(0xFFD1C9BD)

private val EmeraldPrimaryDark = Color(0xFF8DE0AC)
private val EmeraldOnPrimaryDark = Color(0xFF00391D)
private val EmeraldPrimaryContainerDark = Color(0xFF054B2A)
private val EmeraldOnPrimaryContainerDark = Color(0xFFB6F0CA)

private val SpiceSecondaryDark = Color(0xFFFFB782)
private val SpiceOnSecondaryDark = Color(0xFF552200)
private val SpiceSecondaryContainerDark = Color(0xFF773400)
private val SpiceOnSecondaryContainerDark = Color(0xFFFFDBC2)

private val BerryTertiaryDark = Color(0xFFFFB1C0)
private val BerryOnTertiaryDark = Color(0xFF551125)
private val BerryTertiaryContainerDark = Color(0xFF712235)
private val BerryOnTertiaryContainerDark = Color(0xFFFFD9DF)

private val CanvasDark = Color(0xFF0F1310)
private val SurfaceLowestDark = Color(0xFF1A201B)
private val SurfaceLowDark = Color(0xFF161B17)
private val SurfaceContainerDark = Color(0xFF1F2620)
private val SurfaceHighDark = Color(0xFF283029)
private val SurfaceHighestDark = Color(0xFF323C34)
private val OnSurfaceDark = Color(0xFFECEAE3)
private val OnSurfaceVariantDark = Color(0xFFC4C1B8)
private val OutlineDark = Color(0xFF8E8C83)
private val OutlineVariantDark = Color(0xFF424943)

private val ExpressiveLightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = EmeraldOnPrimaryLight,
    primaryContainer = EmeraldPrimaryContainerLight,
    onPrimaryContainer = EmeraldOnPrimaryContainerLight,
    secondary = SpiceSecondaryLight,
    onSecondary = SpiceOnSecondaryLight,
    secondaryContainer = SpiceSecondaryContainerLight,
    onSecondaryContainer = SpiceOnSecondaryContainerLight,
    tertiary = BerryTertiaryLight,
    onTertiary = BerryOnTertiaryLight,
    tertiaryContainer = BerryTertiaryContainerLight,
    onTertiaryContainer = BerryOnTertiaryContainerLight,
    background = CanvasLight,
    onBackground = OnSurfaceLight,
    surface = CanvasLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceContainerLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceLowestLight,
    surfaceContainerLow = SurfaceLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceHighLight,
    surfaceContainerHighest = SurfaceHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight
)

private val ExpressiveDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = EmeraldOnPrimaryContainerDark,
    secondary = SpiceSecondaryDark,
    onSecondary = SpiceOnSecondaryDark,
    secondaryContainer = SpiceSecondaryContainerDark,
    onSecondaryContainer = SpiceOnSecondaryContainerDark,
    tertiary = BerryTertiaryDark,
    onTertiary = BerryOnTertiaryDark,
    tertiaryContainer = BerryTertiaryContainerDark,
    onTertiaryContainer = BerryOnTertiaryContainerDark,
    background = CanvasDark,
    onBackground = OnSurfaceDark,
    surface = CanvasDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceContainerDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceLowestDark,
    surfaceContainerLow = SurfaceLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceHighDark,
    surfaceContainerHighest = SurfaceHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark
)

val CalrecaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@OptIn(ExperimentalTextApi::class)
private fun googleSansFlexRounded(weight: FontWeight): Font = Font(
    resId = R.font.google_sans_flex,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("ROND", 100f)
    )
)

private val GoogleSansFlexRoundedFamily = FontFamily(
    googleSansFlexRounded(FontWeight.Normal),
    googleSansFlexRounded(FontWeight.Medium),
    googleSansFlexRounded(FontWeight.SemiBold),
    googleSansFlexRounded(FontWeight.Bold),
    googleSansFlexRounded(FontWeight.ExtraBold)
)

private fun buildTypography(scale: Float): Typography {
    fun sp(v: Float) = (v * scale).sp
    // Cap hero display size slightly so large rupee totals stay on one clean line on narrow phones
    val displayScale = scale.coerceAtMost(1.12f)
    return Typography(
        displaySmall = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = (36f * displayScale).sp,
            lineHeight = (42f * displayScale).sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.0).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(30f),
            lineHeight = sp(36f),
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineMedium = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(26f),
            lineHeight = sp(32f),
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineSmall = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(21f),
            lineHeight = sp(27f),
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
        ),
        titleLarge = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(20f),
            lineHeight = sp(26f),
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp
        ),
        titleMedium = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(16.5f),
            lineHeight = sp(22f),
            fontWeight = FontWeight.Bold
        ),
        titleSmall = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(14.5f),
            lineHeight = sp(19f),
            fontWeight = FontWeight.Bold
        ),
        bodyLarge = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(16f),
            lineHeight = sp(22f),
            fontWeight = FontWeight.Medium
        ),
        bodyMedium = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(14f),
            lineHeight = sp(20f),
            fontWeight = FontWeight.Normal
        ),
        bodySmall = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(12.5f),
            lineHeight = sp(17f),
            fontWeight = FontWeight.Normal
        ),
        labelLarge = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(14.5f),
            lineHeight = sp(19f),
            fontWeight = FontWeight.Bold
        ),
        labelMedium = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(12.5f),
            lineHeight = sp(16f),
            fontWeight = FontWeight.Bold
        ),
        labelSmall = TextStyle(
            fontFamily = GoogleSansFlexRoundedFamily,
            fontSize = sp(11.5f),
            lineHeight = sp(15f),
            fontWeight = FontWeight.SemiBold
        )
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalrecaTheme(
    themeMode: ThemeModeOption = ThemeModeOption.LIGHT,
    textScale: TextScaleOption = TextScaleOption.NORMAL,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeModeOption.SYSTEM -> systemDark
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK -> true
    }

    val context = LocalContext.current
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ExpressiveDarkColorScheme
        else -> ExpressiveLightColorScheme
    }

    val typography = remember(textScale) { buildTypography(textScale.multiplier) }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = typography,
        shapes = CalrecaShapes,
        content = content
    )
}
