package com.terryblossom.openmausbot.lifecycle

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.openmausbot.client.core.ChatMessage
import com.terryblossom.openmausbot.OpenMausApp
import com.terryblossom.openmausbot.notifications.LocalNotificationPoster
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.sse.EventSource

class AlwaysOnConnectionService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private var sseJob: Job? = null
    private var activeEventSource: EventSource? = null

    override fun onCreate() {
        super.onCreate()
        LocalNotificationPoster.ensureChannels(this)
        val notification = NotificationCompat.Builder(this, LocalNotificationPoster.CHANNEL_CONNECTION)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("MausBot Connected")
            .setContentText("Listening for bot replies and approval requests")
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startEventStreamLoop()
        return START_STICKY
    }

    private fun startEventStreamLoop() {
        if (sseJob?.isActive == true) return
        val app = application as? OpenMausApp ?: return
        sseJob = serviceScope.launch {
            var backoffMs = 2_000L
            while (true) {
                val state = app.store.state.value
                val conn = state.activeConnection
                val endpoint = state.activeEndpoint
                val token = conn?.let { app.tokenStore.getToken(it.id) }
                if (conn == null || conn.id == "demo-mac" || endpoint == null || token == null) {
                    delay(5_000L)
                    continue
                }
                var failed = false
                val done = kotlinx.coroutines.CompletableDeferred<Unit>()
                activeEventSource = app.transport.openEventStream(
                    baseUrl = endpoint.baseUrl,
                    token = token,
                    onEvent = { eventType, data ->
                        backoffMs = 2_000L
                        handleSseEvent(app, eventType, data)
                    },
                    onFailure = {
                        failed = true
                        done.complete(Unit)
                    }
                )
                done.await()
                activeEventSource?.cancel()
                activeEventSource = null
                if (failed) {
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
                }
            }
        }
    }

    private fun handleSseEvent(app: OpenMausApp, eventType: String, data: String) {
        if (eventType == "message" || eventType == "reply" || eventType == "approval_request" || eventType == "question") {
            runCatching { json.decodeFromString<ChatMessage>(data) }.onSuccess { msg ->
                app.store.upsertMessage(msg)
                val title = if (msg.approvalRequest != null) {
                    "Approval needed: ${msg.senderName}"
                } else {
                    msg.senderName
                }
                LocalNotificationPoster.postBotEvent(this, title, msg.text, msg.threadId)
            }
        }
    }

    override fun onDestroy() {
        activeEventSource?.cancel()
        sseJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, AlwaysOnConnectionService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AlwaysOnConnectionService::class.java))
        }
    }
}

class AlwaysOnBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            AlwaysOnConnectionService.start(context)
        }
    }
}
