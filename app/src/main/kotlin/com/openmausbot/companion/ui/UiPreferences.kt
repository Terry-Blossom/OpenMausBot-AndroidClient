package com.openmausbot.companion.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal object UiPreferences {
    private const val PREFS_NAME = "openmausbot_ui_prefs"
    private const val KEY_SHOW_PROVIDER_ICONS = "show_provider_icons"

    private val _showProviderIcons = MutableStateFlow(true)
    val showProviderIcons: StateFlow<Boolean> = _showProviderIcons.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _showProviderIcons.value = prefs.getBoolean(KEY_SHOW_PROVIDER_ICONS, true)
    }

    fun setShowProviderIcons(context: Context, enabled: Boolean) {
        _showProviderIcons.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHOW_PROVIDER_ICONS, enabled)
            .apply()
    }
}

/**
 * Compact AI provider glyph shown beside a bot's name (toggleable in Settings).
 */
@Composable
internal fun ProviderBadge(
    provider: String?,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    val key = provider?.trim()?.lowercase().orEmpty()
    val tint = when {
        "anthropic" in key || "claude" in key -> Color(0xFFD97757)
        "gemini" in key || "google" in key -> Color(0xFF4285F4)
        "openai" in key || "codex" in key -> Color(0xFF10A37F)
        "antigravity" in key -> Color(0xFF6B7280)
        "xai" in key || "grok" in key -> MaterialTheme.colorScheme.onSurfaceVariant
        "opencode" in key -> Color(0xFF8B5CF6)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .size(size)
            .background(tint.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.68f)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            when {
                "antigravity" in key -> {
                    // Arch 'A' silhouette matching PC Antigravity icon
                    val p = Path().apply {
                        moveTo(w * 0.15f, h * 0.85f)
                        quadraticTo(cx, h * 0.02f, w * 0.85f, h * 0.85f)
                    }
                    drawPath(p, color = tint, style = Stroke(width = (w * 0.16f).coerceAtLeast(1.4f), cap = StrokeCap.Round))
                }
                "gemini" in key || "google" in key -> {
                    // 4-point Gemini sparkle
                    val p = Path().apply {
                        moveTo(cx, h * 0.05f)
                        quadraticTo(cx, cy, w * 0.95f, cy)
                        quadraticTo(cx, cy, cx, h * 0.95f)
                        quadraticTo(cx, cy, w * 0.05f, cy)
                        quadraticTo(cx, cy, cx, h * 0.05f)
                        close()
                    }
                    drawPath(p, color = tint)
                }
                "anthropic" in key || "claude" in key -> {
                    // Sunburst / starburst
                    val stroke = Stroke(width = (w * 0.13f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
                    drawLine(tint, Offset(cx, h * 0.10f), Offset(cx, h * 0.90f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.10f, cy), Offset(w * 0.90f, cy), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                }
                else -> {
                    // Clean hexagonal / circle node
                    drawCircle(color = tint, radius = w * 0.34f, center = Offset(cx, cy), style = Stroke(width = (w * 0.14f).coerceAtLeast(1.2f)))
                    drawCircle(color = tint, radius = w * 0.13f, center = Offset(cx, cy))
                }
            }
        }
    }
}

/** PC-style open-front Inbox tray icon. */
@Composable
internal fun InboxTrayIcon(
    tint: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = (w * 0.085f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        val outer = Path().apply {
            moveTo(w * 0.22f, h * 0.20f)
            lineTo(w * 0.78f, h * 0.20f)
            lineTo(w * 0.90f, h * 0.56f)
            lineTo(w * 0.90f, h * 0.78f)
            quadraticTo(w * 0.90f, h * 0.84f, w * 0.84f, h * 0.84f)
            lineTo(w * 0.16f, h * 0.84f)
            quadraticTo(w * 0.10f, h * 0.84f, w * 0.10f, h * 0.78f)
            lineTo(w * 0.10f, h * 0.56f)
            close()
        }
        drawPath(outer, color = tint, style = stroke)
        val tray = Path().apply {
            moveTo(w * 0.12f, h * 0.56f)
            lineTo(w * 0.34f, h * 0.56f)
            lineTo(w * 0.40f, h * 0.68f)
            lineTo(w * 0.60f, h * 0.68f)
            lineTo(w * 0.66f, h * 0.56f)
            lineTo(w * 0.88f, h * 0.56f)
        }
        drawPath(tray, color = tint, style = stroke)
    }
}
