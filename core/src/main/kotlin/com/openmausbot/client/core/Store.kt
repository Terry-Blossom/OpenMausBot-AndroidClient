package com.openmausbot.client.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class MausUiState(
    val isPaired: Boolean = false,
    val activeConnection: SavedConnection? = null,
    val activeEndpoint: EndpointCandidate? = null,
    val isConnected: Boolean = false,
    val bots: List<BotSummary> = SampleCatalog.defaultBots,
    val folders: List<BotFolder> = SampleCatalog.defaultFolders,
    val threadsByBot: Map<String, List<ThreadSummary>> = SampleCatalog.defaultThreads,
    val messagesByThread: Map<String, List<ChatMessage>> = SampleCatalog.defaultMessages,
    val queuedSends: List<QueuedSend> = emptyList(),
    val routines: List<RoutineItem> = SampleCatalog.defaultRoutines,
    val connectedApps: List<ConnectedAppItem> = SampleCatalog.defaultApps,
    val usage: UsageMetrics = UsageMetrics(activeBots = 4, cloudComputerMinutesUsed = 142)
)

class MausStore {
    private val _state = MutableStateFlow(MausUiState())
    val state: StateFlow<MausUiState> = _state.asStateFlow()

    fun setPairedConnection(connection: SavedConnection, endpoint: EndpointCandidate?) {
        _state.update {
            it.copy(
                isPaired = true,
                activeConnection = connection,
                activeEndpoint = endpoint,
                isConnected = endpoint != null
            )
        }
    }

    fun clearPairing() {
        _state.update {
            it.copy(
                isPaired = false,
                activeConnection = null,
                activeEndpoint = null,
                isConnected = false
            )
        }
    }

    fun toggleFolder(folderId: String) {
        _state.update { current ->
            current.copy(
                folders = current.folders.map { folder ->
                    if (folder.id == folderId) folder.copy(isExpanded = !folder.isExpanded) else folder
                }
            )
        }
    }

    fun enqueueAndSend(threadId: String, text: String): String {
        val now = System.currentTimeMillis()
        val localId = UUID.randomUUID().toString()
        val msg = ChatMessage(
            id = localId,
            threadId = threadId,
            senderName = "You",
            role = MessageRole.USER,
            text = text,
            timestampEpochMs = now
        )
        val queued = QueuedSend(
            localId = localId,
            threadId = threadId,
            text = text,
            createdAtEpochMs = now,
            isSending = true
        )
        _state.update { current ->
            val existing = current.messagesByThread[threadId].orEmpty()
            current.copy(
                messagesByThread = current.messagesByThread + (threadId to (existing + msg)),
                queuedSends = current.queuedSends + queued
            )
        }
        return localId
    }

    fun markSendSucceeded(localId: String, serverMessage: ChatMessage? = null) {
        _state.update { current ->
            val nextQueue = current.queuedSends.filterNot { it.localId == localId }
            val nextMessages = if (serverMessage != null) {
                val list = current.messagesByThread[serverMessage.threadId].orEmpty().map {
                    if (it.id == localId) serverMessage else it
                }
                current.messagesByThread + (serverMessage.threadId to list)
            } else {
                current.messagesByThread
            }
            current.copy(queuedSends = nextQueue, messagesByThread = nextMessages)
        }
    }

    fun markSendFailed(localId: String, error: String) {
        _state.update { current ->
            current.copy(
                queuedSends = current.queuedSends.map {
                    if (it.localId == localId) it.copy(isSending = false, error = error) else it
                }
            )
        }
    }

    fun upsertMessage(message: ChatMessage) {
        _state.update { current ->
            val existing = current.messagesByThread[message.threadId].orEmpty()
            val updated = if (existing.any { it.id == message.id }) {
                existing.map { if (it.id == message.id) message else it }
            } else {
                existing + message
            }
            current.copy(messagesByThread = current.messagesByThread + (message.threadId to updated))
        }
    }

    fun applyServerSync(
        bots: List<BotSummary>? = null,
        routines: List<RoutineItem>? = null,
        apps: List<ConnectedAppItem>? = null
    ) {
        _state.update { current ->
            current.copy(
                bots = bots ?: current.bots,
                routines = routines ?: current.routines,
                connectedApps = apps ?: current.connectedApps
            )
        }
    }

    fun resolveApproval(threadId: String, messageId: String, approved: Boolean) {
        _state.update { current ->
            val updated = current.messagesByThread[threadId].orEmpty().map { msg ->
                if (msg.id == messageId && msg.approvalRequest != null) {
                    msg.copy(
                        approvalRequest = msg.approvalRequest.copy(
                            resolved = true,
                            approved = approved
                        )
                    )
                } else {
                    msg
                }
            }
            current.copy(messagesByThread = current.messagesByThread + (threadId to updated))
        }
    }

    fun answerQuestion(threadId: String, messageId: String, option: String) {
        _state.update { current ->
            val updated = current.messagesByThread[threadId].orEmpty().map { msg ->
                if (msg.id == messageId && msg.questionCard != null) {
                    msg.copy(questionCard = msg.questionCard.copy(selectedOption = option))
                } else {
                    msg
                }
            }
            current.copy(messagesByThread = current.messagesByThread + (threadId to updated))
        }
    }

    fun toggleRoutine(routineId: String) {
        _state.update { current ->
            current.copy(
                routines = current.routines.map { r ->
                    if (r.id == routineId) r.copy(enabled = !r.enabled) else r
                }
            )
        }
    }
}

object SampleCatalog {
    val defaultFolders = listOf(
        BotFolder(id = "f-needs-you", name = "Needs you", isExpanded = true),
        BotFolder(id = "f-team", name = "Engineering & Ops", isExpanded = true)
    )

    val defaultBots = listOf(
        BotSummary(
            id = "bot-chief",
            name = "Chief of Staff",
            role = "Coordinator",
            engine = BotEngine.CLAUDE,
            model = "claude-opus-4-5",
            status = BotStatus.IDLE,
            statusLine = "All 4 bots synced • 1 approval waiting",
            isChiefOfStaff = true,
            unreadCount = 1,
            pendingApprovalCount = 1,
            accentHex = 0xFF009957,
            computerName = "MacBook-Pro.local"
        ),
        BotSummary(
            id = "bot-dev",
            name = "Maus Dev",
            role = "Full-stack Engineer",
            engine = BotEngine.CODEX,
            model = "gpt-5.1-codex",
            status = BotStatus.WORKING,
            statusLine = "Running gradle :app:assembleRelease...",
            folderId = "f-needs-you",
            unreadCount = 2,
            pendingApprovalCount = 1,
            accentHex = 0xFF116DD2,
            computerName = "Boat Cloud Linux"
        ),
        BotSummary(
            id = "bot-research",
            name = "Grok Scout",
            role = "Live Web & X Analyst",
            engine = BotEngine.GROK,
            model = "grok-4",
            status = BotStatus.IDLE,
            statusLine = "Morning briefing ready",
            folderId = "f-team",
            accentHex = 0xFF8B5CF6,
            computerName = "MacBook-Pro.local"
        ),
        BotSummary(
            id = "bot-ops",
            name = "Inbox & Ops",
            role = "Gmail / Calendar / Slack",
            engine = BotEngine.GEMINI,
            model = "gemini-2.5-pro",
            status = BotStatus.IDLE,
            statusLine = "3 routines scheduled today",
            folderId = "f-team",
            accentHex = 0xFFF59E0B,
            computerName = "Boat Cloud Linux"
        )
    )

    val defaultThreads = mapOf(
        "bot-chief" to listOf(
            ThreadSummary("t-chief-main", "bot-chief", "Main", isPinned = true, unreadCount = 1)
        ),
        "bot-dev" to listOf(
            ThreadSummary("t-dev-main", "bot-dev", "Android Client Restructure", isPinned = true, unreadCount = 2)
        ),
        "bot-research" to listOf(
            ThreadSummary("t-res-main", "bot-research", "Daily Tech Digest")
        ),
        "bot-ops" to listOf(
            ThreadSummary("t-ops-main", "bot-ops", "Morning Triage")
        )
    )

    val defaultMessages = mapOf(
        "t-dev-main" to listOf(
            ChatMessage(
                id = "m-1",
                threadId = "t-dev-main",
                senderName = "Maus Dev",
                role = MessageRole.BOT,
                text = "Android クライアントの再構成を完了しました。リリースビルドを実行する前に、以下のコマンド実行を承認してください。",
                timestampEpochMs = 1764750000000L,
                approvalRequest = ApprovalRequest(
                    id = "apr-1",
                    title = "Run Gradle Release Build",
                    commandOrAction = "./gradlew :app:assembleRelease",
                    detail = "Builds signed APK using configured release keystore on Boat Cloud Linux.",
                    riskLevel = "low"
                )
            ),
            ChatMessage(
                id = "m-2",
                threadId = "t-dev-main",
                senderName = "Maus Dev",
                role = MessageRole.BOT,
                text = "どの接続方式を優先しますか？",
                timestampEpochMs = 1764750050000L,
                questionCard = QuestionCardData(
                    id = "q-1",
                    prompt = "Preferred transport when outside home Wi-Fi",
                    options = listOf("Tailscale first", "Encrypted Relay", "Ask every time")
                )
            )
        )
    )

    val defaultRoutines = listOf(
        RoutineItem("r-1", "bot-ops", "Inbox & Ops", "Morning Brief (Gmail + Calendar)", "Every day 08:00", true, "OK"),
        RoutineItem("r-2", "bot-research", "Grok Scout", "AI & Android Release Watch", "Mon-Fri 09:30", true, "OK"),
        RoutineItem("r-3", "bot-dev", "Maus Dev", "Nightly PR & CI Health Check", "Every night 23:00", false, "Paused")
    )

    val defaultApps = listOf(
        ConnectedAppItem("app-gmail", "Gmail", "Productivity", true, "Connected via Composio"),
        ConnectedAppItem("app-github", "GitHub", "Developer", true, "Terry-Blossom"),
        ConnectedAppItem("app-slack", "Slack", "Communication", false, null),
        ConnectedAppItem("app-notion", "Notion", "Knowledge", true, "Workspace synced")
    )
}
