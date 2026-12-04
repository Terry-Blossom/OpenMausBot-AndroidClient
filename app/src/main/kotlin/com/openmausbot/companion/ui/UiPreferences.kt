package com.openmausbot.companion.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.openmausbot.companion.R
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
 * Exact PC provider SVG icon shown beside a bot's name or model selector.
 */
@Composable
internal fun ProviderBadge(
    provider: String?,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    val key = provider?.trim()?.lowercase().orEmpty()
    val monoTint = MaterialTheme.colorScheme.onSurfaceVariant
    val drawableAndTint: Pair<Int, Color>? = when {
        "antigravity" in key -> R.drawable.ic_provider_antigravity to monoTint
        "anthropic" in key || "claude" in key -> R.drawable.ic_provider_claude to Color(0xFFD97757)
        "openai" in key || "codex" in key || "gpt" in key -> R.drawable.ic_provider_openai to monoTint
        "xai" in key || "grok" in key -> R.drawable.ic_provider_grok to monoTint
        "opencode" in key -> R.drawable.ic_provider_opencode to monoTint
        "cursor" in key -> R.drawable.ic_provider_cursor to monoTint
        else -> null
    }
    if (drawableAndTint != null) {
        Icon(
            painter = painterResource(drawableAndTint.first),
            contentDescription = null,
            tint = drawableAndTint.second,
            modifier = modifier.size(size),
        )
    } else if ("gemini" in key || "google" in key) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val p = Path().apply {
                moveTo(cx, h * 0.04f)
                quadraticTo(cx, cy, w * 0.96f, cy)
                quadraticTo(cx, cy, cx, h * 0.96f)
                quadraticTo(cx, cy, w * 0.04f, cy)
                quadraticTo(cx, cy, cx, h * 0.04f)
                close()
            }
            drawPath(p, color = Color(0xFF4285F4))
        }
    } else {
        Icon(
            painter = painterResource(R.drawable.ic_provider_antigravity),
            contentDescription = null,
            tint = monoTint.copy(alpha = 0.7f),
            modifier = modifier.size(size),
        )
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
