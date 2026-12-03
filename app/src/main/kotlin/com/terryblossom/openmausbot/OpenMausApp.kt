package com.terryblossom.openmausbot

import android.app.Application
import com.openmausbot.client.core.FailoverResolver
import com.openmausbot.client.core.MausStore
import com.openmausbot.client.core.PairingParser
import com.openmausbot.client.core.SavedConnection
import com.openmausbot.client.core.SendMessageBody
import com.openmausbot.client.core.ServerTransport
import com.terryblossom.openmausbot.lifecycle.AlwaysOnConnectionService
import com.terryblossom.openmausbot.notifications.LocalNotificationPoster
import com.terryblossom.openmausbot.storage.DataStoreConnectionStore
import com.terryblossom.openmausbot.storage.KeystoreTokenStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class OpenMausApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var tokenStore: KeystoreTokenStore
        private set
    lateinit var connectionStore: DataStoreConnectionStore
        private set
    lateinit var transport: ServerTransport
        private set
    lateinit var store: MausStore
        private set

    override fun onCreate() {
        super.onCreate()
        tokenStore = KeystoreTokenStore(this)
        connectionStore = DataStoreConnectionStore(this)
        transport = ServerTransport()
        store = MausStore()
        LocalNotificationPoster.ensureChannels(this)

        appScope.launch {
            restoreSavedConnection()
        }
    }

    suspend fun restoreSavedConnection() {
        val connections = connectionStore.connectionsFlow.first()
        val activeId = connectionStore.activeConnectionIdFlow.first()
        val target = connections.firstOrNull { it.id == activeId } ?: connections.firstOrNull() ?: return
        val token = tokenStore.getToken(target.id) ?: return
        val best = FailoverResolver { candidate ->
            transport.healthCheck(candidate.baseUrl, token)
        }.resolveBest(target)
        val endpoint = best ?: target.orderedEndpoints().firstOrNull()
        store.setPairedConnection(target, endpoint)
        if (best != null) {
            syncFromServer(best.baseUrl, token)
        }
        if (connectionStore.alwaysOnEnabledFlow.first()) {
            AlwaysOnConnectionService.start(this)
        }
    }

    private suspend fun activeCredentials(): Pair<String, String>? {
        val state = store.state.value
        val conn = state.activeConnection ?: return null
        if (conn.id == "demo-mac") return null
        val endpoint = state.activeEndpoint ?: return null
        val token = tokenStore.getToken(conn.id) ?: return null
        return endpoint.baseUrl to token
    }

    suspend fun syncFromServer(baseUrl: String, token: String) {
        val bots = transport.fetchBots(baseUrl, token).getOrNull()
        val routines = transport.fetchRoutines(baseUrl, token).getOrNull()
        val apps = transport.fetchConnectedApps(baseUrl, token).getOrNull()
        store.applyServerSync(bots = bots, routines = routines, apps = apps)
    }

    fun sendMessage(threadId: String, text: String) {
        val localId = store.enqueueAndSend(threadId, text)
        appScope.launch {
            val creds = activeCredentials()
            if (creds == null) {
                store.markSendSucceeded(localId)
                return@launch
            }
            val (baseUrl, token) = creds
            transport.sendMessage(baseUrl, token, SendMessageBody(threadId = threadId, text = text))
                .onSuccess { serverMsg -> store.markSendSucceeded(localId, serverMsg) }
                .onFailure { err -> store.markSendFailed(localId, err.message ?: "Send failed") }
        }
    }

    fun resolveApproval(threadId: String, messageId: String, approvalId: String?, approved: Boolean) {
        store.resolveApproval(threadId, messageId, approved)
        if (approvalId == null) return
        appScope.launch {
            val (baseUrl, token) = activeCredentials() ?: return@launch
            transport.resolveApproval(baseUrl, token, approvalId, approved, alwaysAllow = false)
        }
    }

    fun answerQuestion(threadId: String, messageId: String, questionId: String?, option: String) {
        store.answerQuestion(threadId, messageId, option)
        if (questionId == null) return
        appScope.launch {
            val (baseUrl, token) = activeCredentials() ?: return@launch
            transport.answerQuestion(baseUrl, token, questionId, option)
        }
    }

    suspend fun pairFromRawInput(raw: String): Result<SavedConnection> {
        val parsed = PairingParser.parse(raw).getOrElse { return Result.failure(it) }
        val connection = SavedConnection(
            id = parsed.hostId,
            hostName = parsed.hostName,
            lanUrl = parsed.lanUrl,
            tailscaleUrl = parsed.tailscaleUrl,
            relayUrl = parsed.relayUrl,
            fingerprint = parsed.fingerprint
        )
        tokenStore.saveToken(connection.id, parsed.token)
        connectionStore.saveConnection(connection)
        val best = FailoverResolver { candidate ->
            transport.healthCheck(candidate.baseUrl, parsed.token)
        }.resolveBest(connection)
        store.setPairedConnection(connection, best ?: connection.orderedEndpoints().firstOrNull())
        AlwaysOnConnectionService.start(this)
        return Result.success(connection)
    }

    suspend fun unpairAll() {
        val connections = connectionStore.connectionsFlow.first()
        connections.forEach { tokenStore.deleteToken(it.id) }
        connectionStore.clearAll()
        store.clearPairing()
        AlwaysOnConnectionService.stop(this)
    }
}
