package com.openmausbot.client.core

import kotlinx.serialization.Serializable

@Serializable
enum class BotStatus {
    IDLE,
    THINKING,
    WORKING,
    WAITING_APPROVAL,
    PAUSED,
    OFFLINE
}

@Serializable
enum class BotEngine(val label: String) {
    CLAUDE("Claude Code"),
    CODEX("Codex"),
    GROK("Grok CLI"),
    GEMINI("Gemini CLI"),
    OLLAMA("Ollama"),
    CUSTOM("Custom ACP")
}

@Serializable
data class BotSummary(
    val id: String,
    val name: String,
    val role: String = "Assistant",
    val engine: BotEngine = BotEngine.CLAUDE,
    val model: String = "claude-sonnet-4",
    val status: BotStatus = BotStatus.IDLE,
    val statusLine: String = "Ready",
    val isChiefOfStaff: Boolean = false,
    val folderId: String? = null,
    val unreadCount: Int = 0,
    val pendingApprovalCount: Int = 0,
    val accentHex: Long = 0xFF009957,
    val computerName: String? = null,
    val lastActivityEpochMs: Long = 0L
)

@Serializable
data class BotFolder(
    val id: String,
    val name: String,
    val isExpanded: Boolean = true
)

@Serializable
data class ThreadSummary(
    val id: String,
    val botId: String,
    val title: String,
    val isGroup: Boolean = false,
    val isPinned: Boolean = false,
    val unreadCount: Int = 0,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
enum class MessageRole {
    USER,
    BOT,
    SYSTEM
}

@Serializable
data class MessageAttachment(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val previewUrl: String? = null
)

@Serializable
data class ChatMessage(
    val id: String,
    val threadId: String,
    val senderName: String,
    val role: MessageRole,
    val text: String,
    val timestampEpochMs: Long,
    val isStreaming: Boolean = false,
    val replyToId: String? = null,
    val attachments: List<MessageAttachment> = emptyList(),
    val approvalRequest: ApprovalRequest? = null,
    val questionCard: QuestionCardData? = null
)

@Serializable
data class ApprovalRequest(
    val id: String,
    val title: String,
    val commandOrAction: String,
    val detail: String = "",
    val riskLevel: String = "medium",
    val allowAlwaysOption: Boolean = true,
    val resolved: Boolean = false,
    val approved: Boolean? = null
)

@Serializable
data class QuestionCardData(
    val id: String,
    val prompt: String,
    val options: List<String> = emptyList(),
    val selectedOption: String? = null
)

@Serializable
data class QueuedSend(
    val localId: String,
    val threadId: String,
    val text: String,
    val createdAtEpochMs: Long,
    val isSending: Boolean = true,
    val error: String? = null
)

@Serializable
data class RoutineItem(
    val id: String,
    val botId: String,
    val botName: String,
    val title: String,
    val scheduleText: String,
    val enabled: Boolean = true,
    val lastRunStatus: String = "OK"
)

@Serializable
data class ConnectedAppItem(
    val id: String,
    val name: String,
    val category: String,
    val connected: Boolean,
    val accountLabel: String? = null
)

@Serializable
data class UsageMetrics(
    val activeBots: Int = 0,
    val cloudComputerMinutesUsed: Int = 0,
    val cloudComputerMinutesLimit: Int = 600,
    val planName: String = "Local-first"
)

@Serializable
data class PairingPayload(
    val hostId: String,
    val hostName: String,
    val lanUrl: String? = null,
    val tailscaleUrl: String? = null,
    val relayUrl: String? = null,
    val token: String,
    val fingerprint: String? = null
)
