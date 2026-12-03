package com.openmausbot.client.core

import kotlinx.serialization.Serializable

@Serializable
enum class TransportKind(val displayName: String, val priority: Int) {
    LAN("Same Wi-Fi (LAN)", 1),
    TAILSCALE("Tailscale", 2),
    RELAY("Encrypted Relay", 3)
}

@Serializable
data class EndpointCandidate(
    val kind: TransportKind,
    val baseUrl: String
)

@Serializable
data class SavedConnection(
    val id: String,
    val hostName: String,
    val lanUrl: String? = null,
    val tailscaleUrl: String? = null,
    val relayUrl: String? = null,
    val fingerprint: String? = null,
    val lastConnectedKind: TransportKind? = null
) {
    fun orderedEndpoints(): List<EndpointCandidate> {
        val candidates = mutableListOf<EndpointCandidate>()
        lanUrl?.takeIf { it.isNotBlank() }?.let {
            candidates += EndpointCandidate(TransportKind.LAN, it.trimEnd('/'))
        }
        tailscaleUrl?.takeIf { it.isNotBlank() }?.let {
            candidates += EndpointCandidate(TransportKind.TAILSCALE, it.trimEnd('/'))
        }
        relayUrl?.takeIf { it.isNotBlank() }?.let {
            candidates += EndpointCandidate(TransportKind.RELAY, it.trimEnd('/'))
        }
        return candidates.sortedWith(
            compareBy<EndpointCandidate> { candidate ->
                if (candidate.kind == lastConnectedKind) 0 else candidate.kind.priority
            }
        )
    }
}

class FailoverResolver(
    private val probe: suspend (EndpointCandidate) -> Boolean
) {
    suspend fun resolveBest(connection: SavedConnection): EndpointCandidate? {
        for (candidate in connection.orderedEndpoints()) {
            if (runCatching { probe(candidate) }.getOrDefault(false)) {
                return candidate
            }
        }
        return null
    }
}
