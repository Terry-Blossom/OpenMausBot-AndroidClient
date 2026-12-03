package com.terryblossom.openmausbot

import com.terryblossom.openmausbot.ui.theme.MausColors
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeAndPaletteTest {
    @Test
    fun `neutral dark palette matches reference values`() {
        assertEquals(0xFF141414, MausColors.PageDark.value.toLong() ushr 32)
        assertEquals(0xFF1E1E1E, MausColors.SheetDark.value.toLong() ushr 32)
        assertEquals(0xFF212121, MausColors.BotBubbleDark.value.toLong() ushr 32)
        assertEquals(0xFF2C2C2E, MausColors.CardDark.value.toLong() ushr 32)
    }
}
