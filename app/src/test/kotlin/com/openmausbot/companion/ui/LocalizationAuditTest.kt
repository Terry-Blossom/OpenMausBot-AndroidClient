package com.openmausbot.companion.ui

import com.openmausbot.companion.storage.AppLanguage
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationAuditTest {

    @Test
    fun `AppStrings has non-blank translations for both JA and EN`() {
        val ja = AppStrings.forLanguage(AppLanguage.JA)
        val en = AppStrings.forLanguage(AppLanguage.EN)

        assertTrue(ja.isJa)
        assertFalse(en.isJa)

        for (field in AppStrings::class.java.declaredFields) {
            if (field.type == String::class.java) {
                field.isAccessible = true
                val jaVal = field.get(ja) as String
                val enVal = field.get(en) as String
                assertTrue("JA string ${field.name} should not be blank", jaVal.isNotBlank())
                assertTrue("EN string ${field.name} should not be blank", enVal.isNotBlank())
            }
        }
        assertNotEquals(ja.settings, en.settings)
        assertNotEquals(ja.mainLabel, en.mainLabel)
    }

    @Test
    fun `UI sources do not use fragile mainLabel string comparison for language detection`() {
        val uiDir = listOf(
            File("src/main/kotlin/com/openmausbot/companion/ui"),
            File("app/src/main/kotlin/com/openmausbot/companion/ui"),
        ).firstOrNull { it.isDirectory } ?: return

        val offenders = uiDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.readText().contains("mainLabel ==") }
            .map { it.name }
            .toList()

        assertTrue(
            "Found fragile language check using mainLabel == in: $offenders",
            offenders.isEmpty(),
        )
    }
}
