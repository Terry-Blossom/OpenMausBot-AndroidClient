package com.openmausbot.companion.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.openmausbot.companion.MainActivity
import com.openmausbot.companion.R

private const val CHIEF_CALL_SHORTCUT_ID = "call_chief_of_staff"

private fun buildChiefCallShortcut(
    context: Context,
    chiefName: String?,
    isJa: Boolean,
): ShortcutInfoCompat {
    val label = if (!chiefName.isNullOrBlank()) {
        if (isJa) "${chiefName}に電話" else "Call $chiefName"
    } else {
        if (isJa) "秘書に電話" else "Call Chief of Staff"
    }
    val longLabel = if (!chiefName.isNullOrBlank()) {
        if (isJa) "${chiefName}と音声通話" else "Voice call with $chiefName"
    } else {
        if (isJa) "秘書と音声通話" else "Voice call with Chief of Staff"
    }
    val intent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_CALL_CHIEF_OF_STAFF
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    return ShortcutInfoCompat.Builder(context, CHIEF_CALL_SHORTCUT_ID)
        .setShortLabel(label)
        .setLongLabel(longLabel)
        .setIcon(IconCompat.createWithResource(context, R.drawable.ic_phone))
        .setIntent(intent)
        .build()
}

internal fun updateChiefCallShortcut(
    context: Context,
    chiefName: String?,
    isJa: Boolean,
) {
    runCatching {
        val shortcut = buildChiefCallShortcut(context, chiefName, isJa)
        ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
    }
}

internal fun pinChiefCallShortcut(
    context: Context,
    chiefName: String?,
    isJa: Boolean,
): Boolean {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
    val shortcut = buildChiefCallShortcut(context, chiefName, isJa)
    return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
}
