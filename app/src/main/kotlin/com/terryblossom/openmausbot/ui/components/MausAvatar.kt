package com.terryblossom.openmausbot.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.openmausbot.client.core.BotStatus
import com.terryblossom.openmausbot.ui.theme.MausColors

@Composable
fun MausAvatar(
    accentHex: Long,
    status: BotStatus,
    isChiefOfStaff: Boolean = false,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "maus_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val baseColor = Color(accentHex)
    val ringColor = when (status) {
        BotStatus.WORKING, BotStatus.THINKING -> MausColors.BrandGreen.copy(alpha = pulse)
        BotStatus.WAITING_APPROVAL -> MausColors.WarningAmber
        BotStatus.OFFLINE, BotStatus.PAUSED -> MausColors.SecondaryTextDark.copy(alpha = 0.5f)
        BotStatus.IDLE -> baseColor.copy(alpha = 0.35f)
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val r = this.size.minDimension / 2f
            // Ears
            drawCircle(
                color = baseColor.copy(alpha = 0.85f),
                radius = r * 0.28f,
                center = Offset(r * 0.42f, r * 0.40f)
            )
            drawCircle(
                color = baseColor.copy(alpha = 0.85f),
                radius = r * 0.28f,
                center = Offset(r * 1.58f, r * 0.40f)
            )
            // Head
            drawCircle(
                color = Color(0xFF232326),
                radius = r * 0.76f,
                center = Offset(r, r * 1.08f)
            )
            drawCircle(
                color = ringColor,
                radius = r * 0.76f,
                center = Offset(r, r * 1.08f),
                style = Stroke(width = r * 0.10f)
            )
            // Eyes
            drawCircle(
                color = Color.White,
                radius = r * 0.10f,
                center = Offset(r * 0.76f, r * 1.04f)
            )
            drawCircle(
                color = Color.White,
                radius = r * 0.10f,
                center = Offset(r * 1.24f, r * 1.04f)
            )
        }

        if (isChiefOfStaff) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.34f)
                    .clip(CircleShape)
                    .background(MausColors.PageDark)
                    .border(1.dp, MausColors.BrandGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Chief of Staff",
                    tint = MausColors.BrandGreen,
                    modifier = Modifier.size(size * 0.22f)
                )
            }
        }
    }
}
