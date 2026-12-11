package com.openmausbot.companion.ui

import com.openmausbot.companion.core.Bot
import com.openmausbot.companion.core.BotProfilePatch
import com.openmausbot.companion.core.Instance
import com.openmausbot.companion.core.ModelSelection
import com.openmausbot.companion.core.Session

/**
 * Which Hermes engine and which existing bot the roster's Hermes-bot action uses.
 *
 * The phone does not start Hermes. Instances come from the computer's catalog;
 * this only chooses a row and the model id to send with the existing session calls.
 */
object HermesBotRules {
    const val NAME: String = "Hermes-bot"
    const val TITLE: String = "Hermes agent"
    const val DRIVER: String = "hermesAgent"
    const val FALLBACK_MODEL: String = "hermes-default"

    const val MISSING_JA: String =
        "このコンピューターに Hermes がありません。PC の OpenMausBot で Hermes を追加してから、もう一度押してください。"
    const val MISSING_EN: String =
        "Hermes is not on this computer. Add Hermes in OpenMausBot on the PC, then try again."

    /** Available hermesAgent first, list order preserved; otherwise the first hermesAgent. */
    fun selectInstance(instances: List<Instance>): Instance? {
        val hermes = instances.filter { it.driverKind == DRIVER }
        return hermes.firstOrNull { it.snapshot.isAvailable } ?: hermes.firstOrNull()
    }

    /**
     * Non-blank default model, otherwise the first option id, otherwise [FALLBACK_MODEL].
     * A blank string is missing, not a model id to send.
     */
    fun modelId(instance: Instance): String {
        val preferred = instance.models.defaultModel
        if (preferred.isNotBlank()) return preferred
        val option = instance.models.options.firstOrNull()?.id
        if (!option.isNullOrBlank()) return option
        return FALLBACK_MODEL
    }

    fun selection(instance: Instance): ModelSelection =
        ModelSelection(instanceId = instance.instanceId, model = modelId(instance))

    /** The first visible bot named [NAME]. A hidden bot with that name is not a match. */
    fun existingBot(bots: List<Bot>): Bot? =
        bots.firstOrNull { it.hidden != true && it.name == NAME }

    /** Only a different instance is rewritten. The same instance keeps its current model id. */
    fun needsModelUpdate(bot: Bot, instance: Instance): Boolean =
        bot.modelSelection.instanceId != instance.instanceId

    /** Name and title only. An empty description is omitted rather than sent. */
    fun profilePatch(): BotProfilePatch = BotProfilePatch(name = NAME, title = TITLE)

    fun missingMessage(isJa: Boolean): String = if (isJa) MISSING_JA else MISSING_EN

    /**
     * An empty catalog means Hermes is not installed. A catalog fetch that stored
     * a new error keeps that error, so a network failure is not reported as
     * "Hermes is not on this computer".
     */
    fun messageWhenAbsent(errorBefore: String?, errorAfter: String?, isJa: Boolean): String =
        if (errorAfter != null && errorAfter != errorBefore) errorAfter else missingMessage(isJa)
}

/**
 * Open Hermes-bot on the paired computer.
 *
 * Returns null when Hermes is absent or [Session.createBot] fails, and in both
 * cases leaves [Session.actionError] as the message to show. A failed catalog
 * fetch keeps its own error instead of the missing-Hermes message. A profile or model
 * update that fails still returns a bot so the chat opens; a failed [Session.updateModel]
 * keeps the error it stored. The returned bot is the model update when that call
 * succeeded, and otherwise the bot from create (or the existing bot).
 */
internal suspend fun openHermesBot(session: Session, isJa: Boolean): Bot? {
    val errorBefore = session.actionError
    val hermes = HermesBotRules.selectInstance(session.modelInstances())
    if (hermes == null) {
        session.actionError = HermesBotRules.messageWhenAbsent(errorBefore, session.actionError, isJa)
        return null
    }
    val selection = HermesBotRules.selection(hermes)
    val existing = HermesBotRules.existingBot(session.state.value.bots)
    if (existing != null) {
        if (!HermesBotRules.needsModelUpdate(existing, hermes)) return existing
        return session.updateModel(selection, existing) ?: existing
    }
    val created = session.createBot() ?: return null
    val profiled = session.updateProfile(HermesBotRules.profilePatch(), created)
    return session.updateModel(selection, profiled ?: created) ?: created
}
