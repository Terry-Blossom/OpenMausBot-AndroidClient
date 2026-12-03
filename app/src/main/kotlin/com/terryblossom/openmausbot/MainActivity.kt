package com.terryblossom.openmausbot

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.terryblossom.openmausbot.ui.screens.CallScreen
import com.terryblossom.openmausbot.ui.screens.ChatScreen
import com.terryblossom.openmausbot.ui.screens.ComputerScreen
import com.terryblossom.openmausbot.ui.screens.ConnectedAppsScreen
import com.terryblossom.openmausbot.ui.screens.OnboardingPairingScreen
import com.terryblossom.openmausbot.ui.screens.RosterScreen
import com.terryblossom.openmausbot.ui.screens.SettingsScreen
import com.terryblossom.openmausbot.ui.screens.TasksRoutinesScreen
import com.terryblossom.openmausbot.ui.theme.MausColors
import com.terryblossom.openmausbot.ui.theme.MausMotion
import com.terryblossom.openmausbot.ui.theme.MausTheme
import kotlinx.coroutines.launch

sealed interface AppRoute {
    data object Pairing : AppRoute
    data object Roster : AppRoute
    data class Chat(val botId: String, val threadId: String) : AppRoute
    data class Call(val botId: String) : AppRoute
    data class Computer(val botId: String) : AppRoute
    data object Routines : AppRoute
    data object ConnectedApps : AppRoute
    data object Settings : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as OpenMausApp

        setContent {
            MausTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MausColors.PageDark
                ) {
                    MausRootNav(
                        app = app,
                        initialThreadId = intent?.getStringExtra("threadId"),
                        initialSharedText = intent?.getStringExtra("sharedText")
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun MausRootNav(
    app: OpenMausApp,
    initialThreadId: String?,
    initialSharedText: String?
) {
    val uiState by app.store.state.collectAsState()
    val scope = rememberCoroutineScope()

    var route by remember(uiState.isPaired) {
        mutableStateOf<AppRoute>(
            when {
                !uiState.isPaired -> AppRoute.Pairing
                initialThreadId != null -> {
                    val botId = uiState.threadsByBot.entries
                        .firstOrNull { (_, list) -> list.any { it.id == initialThreadId } }?.key
                        ?: uiState.bots.first().id
                    AppRoute.Chat(botId, initialThreadId)
                }
                else -> AppRoute.Roster
            }
        )
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            (fadeIn(tween(MausMotion.ScreenEnterMs)) + slideInHorizontally(tween(MausMotion.ScreenEnterMs)) { it / 16 })
                .togetherWith(fadeOut(tween(MausMotion.ScreenExitMs)) + slideOutHorizontally(tween(MausMotion.ScreenExitMs)) { -it / 24 })
        },
        label = "root_nav"
    ) { currentRoute ->
        when (currentRoute) {
            is AppRoute.Pairing -> OnboardingPairingScreen(
                onPairSubmit = { raw ->
                    scope.launch {
                        app.pairFromRawInput(raw).onSuccess {
                            route = AppRoute.Roster
                        }
                    }
                },
                onUseDemoWorkspace = {
                    app.store.setPairedConnection(
                        com.openmausbot.client.core.SavedConnection(
                            id = "demo-mac",
                            hostName = "MacBook-Pro.local",
                            lanUrl = "http://192.168.1.10:3120",
                            tailscaleUrl = "https://mac.tailnet.ts.net"
                        ),
                        com.openmausbot.client.core.EndpointCandidate(
                            com.openmausbot.client.core.TransportKind.LAN,
                            "http://192.168.1.10:3120"
                        )
                    )
                    route = AppRoute.Roster
                }
            )

            is AppRoute.Roster -> RosterScreen(
                state = uiState,
                onOpenBot = { bot ->
                    val threadId = uiState.threadsByBot[bot.id]?.firstOrNull()?.id ?: "t-${bot.id}-main"
                    if (!initialSharedText.isNullOrBlank()) {
                        app.sendMessage(threadId, initialSharedText)
                    }
                    route = AppRoute.Chat(bot.id, threadId)
                },
                onToggleFolder = { app.store.toggleFolder(it) },
                onOpenApps = { route = AppRoute.ConnectedApps },
                onOpenRoutines = { route = AppRoute.Routines },
                onOpenSettings = { route = AppRoute.Settings }
            )

            is AppRoute.Chat -> {
                val bot = uiState.bots.firstOrNull { it.id == currentRoute.botId } ?: uiState.bots.first()
                val messages = uiState.messagesByThread[currentRoute.threadId].orEmpty()
                ChatScreen(
                    bot = bot,
                    threadId = currentRoute.threadId,
                    messages = messages,
                    onBack = { route = AppRoute.Roster },
                    onSend = { text -> app.sendMessage(currentRoute.threadId, text) },
                    onApprove = { msgId, approved ->
                        val approvalId = messages.firstOrNull { it.id == msgId }?.approvalRequest?.id
                        app.resolveApproval(currentRoute.threadId, msgId, approvalId, approved)
                    },
                    onAnswerQuestion = { msgId, option ->
                        val questionId = messages.firstOrNull { it.id == msgId }?.questionCard?.id
                        app.answerQuestion(currentRoute.threadId, msgId, questionId, option)
                    },
                    onStartCall = { route = AppRoute.Call(bot.id) },
                    onOpenComputer = { route = AppRoute.Computer(bot.id) }
                )
            }

            is AppRoute.Call -> {
                val bot = uiState.bots.firstOrNull { it.id == currentRoute.botId } ?: uiState.bots.first()
                CallScreen(
                    bot = bot,
                    onEndCall = {
                        val threadId = uiState.threadsByBot[bot.id]?.firstOrNull()?.id ?: "t-${bot.id}-main"
                        route = AppRoute.Chat(bot.id, threadId)
                    }
                )
            }

            is AppRoute.Computer -> {
                val bot = uiState.bots.firstOrNull { it.id == currentRoute.botId } ?: uiState.bots.first()
                ComputerScreen(
                    bot = bot,
                    onBack = {
                        val threadId = uiState.threadsByBot[bot.id]?.firstOrNull()?.id ?: "t-${bot.id}-main"
                        route = AppRoute.Chat(bot.id, threadId)
                    }
                )
            }

            is AppRoute.Routines -> TasksRoutinesScreen(
                routines = uiState.routines,
                onToggleRoutine = { app.store.toggleRoutine(it) },
                onBack = { route = AppRoute.Roster }
            )

            is AppRoute.ConnectedApps -> ConnectedAppsScreen(
                apps = uiState.connectedApps,
                onBack = { route = AppRoute.Roster }
            )

            is AppRoute.Settings -> SettingsScreen(
                state = uiState,
                onBack = { route = AppRoute.Roster },
                onRepairQr = { route = AppRoute.Pairing },
                onUnpair = {
                    scope.launch {
                        app.unpairAll()
                        route = AppRoute.Pairing
                    }
                }
            )
        }
    }
}
