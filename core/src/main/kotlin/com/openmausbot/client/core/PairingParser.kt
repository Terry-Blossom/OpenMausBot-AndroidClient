package com.openmausbot.client.core

import kotlinx.serialization.json.Json
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object PairingParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(raw: String): Result<PairingPayload> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty pairing input"))
        }
        return if (trimmed.startsWith("{")) {
            runCatching { json.decodeFromString(PairingPayload.serializer(), trimmed) }
        } else if (trimmed.startsWith("openmausbot://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            parseUri(trimmed)
        } else {
            Result.failure(IllegalArgumentException("Unsupported pairing format"))
        }
    }

    private fun parseUri(uriString: String): Result<PairingPayload> = runCatching {
        val uri = URI(uriString)
        val params = (uri.rawQuery ?: "")
            .split("&")
            .filter { it.contains("=") }
            .associate { part ->
                val idx = part.indexOf('=')
                val key = decode(part.substring(0, idx))
                val value = decode(part.substring(idx + 1))
                key to value
            }

        val token = params["token"] ?: params["code"]
            ?: throw IllegalArgumentException("Missing pairing token in link")
        val hostId = params["hostId"] ?: params["id"] ?: "pc-host"
        val hostName = params["hostName"] ?: params["name"] ?: "My Computer"

        PairingPayload(
            hostId = hostId,
            hostName = hostName,
            lanUrl = params["lan"] ?: params["lanUrl"],
            tailscaleUrl = params["tailscale"] ?: params["tailscaleUrl"],
            relayUrl = params["relay"] ?: params["relayUrl"],
            token = token,
            fingerprint = params["fp"] ?: params["fingerprint"]
        )
    }

    private fun decode(s: String): String = URLDecoder.decode(s, StandardCharsets.UTF_8.name())
}
