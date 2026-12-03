package com.terryblossom.openmausbot

import android.app.Application
import com.openmausbot.client.core.FailoverResolver
import com.openmausbot.client.core.MausStore
import com.openmausbot.client.core.PairingParser
import com.openmausbot.client.core.SavedConnection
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
        store.setPairedConnection(target, best ?: target.orderedEndpoints().firstOrNull())
        if (connectionStore.alwaysOnEnabledFlow.first()) {
            AlwaysOnConnectionService.start(this)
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
