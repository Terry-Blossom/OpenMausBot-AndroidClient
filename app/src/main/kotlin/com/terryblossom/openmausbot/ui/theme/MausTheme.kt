package com.terryblossom.openmausbot.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

object MausColors {
    val PageDark = Color(0xFF141414)
    val SheetDark = Color(0xFF1E1E1E)
    val BotBubbleDark = Color(0xFF212121)
    val CardDark = Color(0xFF2C2C2E)
    val RaisedButtonDark = Color(0xFF3D3D42)
    val SecondaryTextDark = Color(0xFF95959B)
    val HairlineDark = Color(0x1FFFFFFF)

    val PageLight = Color(0xFFF7F7F8)
    val SheetLight = Color(0xFFFFFFFF)
    val BotBubbleLight = Color(0xFFEEEEF0)
    val CardLight = Color(0xFFE8E8EC)
    val SecondaryTextLight = Color(0xFF636369)

    val UnreadBlue = Color(0xFF116DD2)
    val BrandGreen = Color(0xFF009957)
    val WarningAmber = Color(0xFFF59E0B)
    val DangerRed = Color(0xFFEF4444)
}

object MausMotion {
    const val ScreenEnterMs = 100
    const val ScreenExitMs = 80
    const val FolderRevealMs = 230
    const val FolderFoldMs = 130
    val EaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EaseIn = CubicBezierEasing(0.7f, 0f, 0.84f, 0f)
}

private val DarkScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondary = MausColors.BrandGreen,
    onSecondary = Color.White,
    tertiary = MausColors.UnreadBlue,
    background = MausColors.PageDark,
    onBackground = Color.White,
    surface = MausColors.SheetDark,
    onSurface = Color.White,
    surfaceVariant = MausColors.CardDark,
    onSurfaceVariant = MausColors.SecondaryTextDark,
    surfaceContainer = MausColors.BotBubbleDark,
    surfaceContainerHigh = MausColors.CardDark,
    outline = MausColors.HairlineDark,
    error = MausColors.DangerRed
)

private val LightScheme = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    secondary = MausColors.BrandGreen,
    onSecondary = Color.White,
    tertiary = MausColors.UnreadBlue,
    background = MausColors.PageLight,
    onBackground = Color(0xFF111111),
    surface = MausColors.SheetLight,
    onSurface = Color(0xFF111111),
    surfaceVariant = MausColors.CardLight,
    onSurfaceVariant = MausColors.SecondaryTextLight,
    surfaceContainer = MausColors.BotBubbleLight,
    surfaceContainerHigh = MausColors.CardLight,
    error = MausColors.DangerRed
)

@Composable
fun MausTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}

fun Modifier.pressScaleFeedback(pressed: Boolean): Modifier = composed {
    val scale = animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
