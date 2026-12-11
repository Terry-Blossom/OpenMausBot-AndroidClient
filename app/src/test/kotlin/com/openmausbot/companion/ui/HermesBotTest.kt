package com.openmausbot.companion.ui

import com.openmausbot.companion.core.Bot
import com.openmausbot.companion.core.Instance
import com.openmausbot.companion.core.ModelCatalog
import com.openmausbot.companion.core.ModelOption
import com.openmausbot.companion.core.ModelSelection
import com.openmausbot.companion.core.ProviderSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Hermes-bot selection. The screen only applies what these functions return. */
class HermesBotTest {
    @Test
    fun `an available Hermes instance is chosen over an unavailable one, earlier available first`() {
        val unavailable = instance("down", available = false)
        val other = instance("codex", driverKind = "codex", available = true)
        val first = instance("first")
        val second = instance("second")
        assertEquals(
            "first",
            HermesBotRules.selectInstance(listOf(unavailable, other, first, second))?.instanceId,
        )
        assertEquals("first", HermesBotRules.selectInstance(listOf(first, second))?.instanceId)
    }

    @Test
    fun `without an available Hermes the first hermesAgent is chosen and other drivers are not`() {
        val other = instance("codex", driverKind = "codex", available = true)
        val box = instance("box", driverKind = "boxAgent", available = true)
        val first = instance("first", available = false)
        val second = instance("second", available = false)
        assertEquals("first", HermesBotRules.selectInstance(listOf(other, box, first, second))?.instanceId)
        assertNull(HermesBotRules.selectInstance(listOf(other, box)))
        assertNull(HermesBotRules.selectInstance(emptyList()))
    }

    @Test
    fun `the model id is the default, else the first option, else hermes-default`() {
        assertEquals("opus", HermesBotRules.modelId(instance("h", defaultModel = "opus", options = listOf("sonnet"))))
        assertEquals(
            "sonnet",
            HermesBotRules.modelId(instance("h", defaultModel = "", options = listOf("sonnet", "haiku"))),
        )
        assertEquals(
            "sonnet",
            HermesBotRules.modelId(instance("h", defaultModel = "  ", options = listOf("sonnet"))),
        )
        assertEquals(
            HermesBotRules.FALLBACK_MODEL,
            HermesBotRules.modelId(instance("h", defaultModel = "", options = emptyList())),
        )
        assertEquals(
            HermesBotRules.FALLBACK_MODEL,
            HermesBotRules.modelId(instance("h", defaultModel = "", options = listOf(""))),
        )
        assertEquals(
            ModelSelection("h", "opus"),
            HermesBotRules.selection(instance("h", defaultModel = "opus", options = listOf("sonnet"))),
        )
    }

    @Test
    fun `a visible Hermes-bot is existing and a hidden one with the same name is not`() {
        val hidden = bot("hidden", name = HermesBotRules.NAME, hidden = true)
        val other = bot("other", name = "Penny")
        val lowercase = bot("lower", name = "hermes-bot")
        val first = bot("first", name = HermesBotRules.NAME, hidden = false)
        val second = bot("second", name = HermesBotRules.NAME)
        assertEquals("first", HermesBotRules.existingBot(listOf(hidden, other, lowercase, first, second))?.id)
        assertNull(HermesBotRules.existingBot(listOf(hidden, other, lowercase)))
        assertNull(HermesBotRules.existingBot(emptyList()))
    }

    @Test
    fun `the profile names Hermes-bot and does not send a description`() {
        val patch = HermesBotRules.profilePatch()
        assertEquals(HermesBotRules.NAME, patch.name)
        assertEquals(HermesBotRules.TITLE, patch.title)
        assertNull(patch.description)
        assertEquals(HermesBotRules.MISSING_JA, HermesBotRules.missingMessage(isJa = true))
        assertEquals(HermesBotRules.MISSING_EN, HermesBotRules.missingMessage(isJa = false))
    }

    @Test
    fun `a catalog failure keeps its error and an empty catalog says Hermes is missing`() {
        assertEquals(
            "offline",
            HermesBotRules.messageWhenAbsent(errorBefore = null, errorAfter = "offline", isJa = true),
        )
        assertEquals(
            HermesBotRules.MISSING_JA,
            HermesBotRules.messageWhenAbsent(errorBefore = null, errorAfter = null, isJa = true),
        )
        assertEquals(
            HermesBotRules.MISSING_EN,
            HermesBotRules.messageWhenAbsent(errorBefore = "older", errorAfter = "older", isJa = false),
        )
        assertEquals(
            HermesBotRules.MISSING_JA,
            HermesBotRules.messageWhenAbsent(errorBefore = "older", errorAfter = null, isJa = true),
        )
    }

    @Test
    fun `an existing bot changes instance only when it is not already that Hermes`() {
        val hermes = instance("hermes-1")
        assertFalse(HermesBotRules.needsModelUpdate(bot("a", HermesBotRules.NAME, instanceId = "hermes-1"), hermes))
        assertTrue(HermesBotRules.needsModelUpdate(bot("b", HermesBotRules.NAME, instanceId = "other"), hermes))
        assertTrue(HermesBotRules.needsModelUpdate(bot("c", HermesBotRules.NAME, instanceId = ""), hermes))
    }

    private fun instance(
        id: String,
        driverKind: String = HermesBotRules.DRIVER,
        available: Boolean = true,
        defaultModel: String = HermesBotRules.FALLBACK_MODEL,
        options: List<String> = listOf(defaultModel),
    ) = Instance(
        instanceId = id,
        driverKind = driverKind,
        snapshot = ProviderSnapshot(state = if (available) "available" else "unavailable"),
        models = ModelCatalog(
            defaultModel = defaultModel,
            options = options.map { ModelOption(it, it) },
        ),
    )

    private fun bot(
        id: String,
        name: String,
        hidden: Boolean? = null,
        instanceId: String = "",
    ) = Bot(
        id = id,
        threadId = "thread-$id",
        name = name,
        hidden = hidden,
        modelSelection = ModelSelection(instanceId = instanceId, model = "m"),
    )
}
