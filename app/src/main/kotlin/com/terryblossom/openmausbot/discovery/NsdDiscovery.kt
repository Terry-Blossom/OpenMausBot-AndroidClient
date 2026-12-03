package com.terryblossom.openmausbot.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class DiscoveredHost(
    val serviceName: String,
    val hostAddress: String,
    val port: Int
) {
    val baseUrl: String get() = "http://$hostAddress:$port"
}

class NsdDiscovery(context: Context) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager

    fun discover(): Flow<List<DiscoveredHost>> = callbackFlow {
        val hosts = linkedMapOf<String, DiscoveredHost>()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}

            override fun onServiceFound(service: NsdServiceInfo) {
                @Suppress("DEPRECATION")
                nsdManager.resolveService(service, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val host = serviceInfo.host?.hostAddress ?: return
                        val entry = DiscoveredHost(serviceInfo.serviceName, host, serviceInfo.port)
                        hosts[serviceInfo.serviceName] = entry
                        trySend(hosts.values.toList())
                    }
                })
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                hosts.remove(service.serviceName)
                trySend(hosts.values.toList())
            }
        }

        nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose {
            runCatching { nsdManager.stopServiceDiscovery(listener) }
        }
    }

    companion object {
        const val SERVICE_TYPE = "_openmausbot._tcp."
    }
}
