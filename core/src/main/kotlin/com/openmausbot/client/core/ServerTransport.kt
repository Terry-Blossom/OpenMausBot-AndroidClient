package com.openmausbot.client.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.util.concurrent.TimeUnit

@Serializable
data class SendMessageBody(
    val threadId: String,
    val text: String,
    val replyToId: String? = null
)

@Serializable
data class ApprovalDecisionBody(
    val approved: Boolean,
    val alwaysAllow: Boolean = false
)

@Serializable
data class QuestionAnswerBody(
    val answer: String
)

@Serializable
data class ComputerInputBody(
    val action: String,
    val x: Float? = null,
    val y: Float? = null,
    val text: String? = null
)

class ServerTransport(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun healthCheck(baseUrl: String, token: String): Boolean = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/health")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun fetchBots(baseUrl: String, token: String): Result<List<BotSummary>> =
        getJson(baseUrl, "/api/bots", token)

    suspend fun fetchThreads(baseUrl: String, token: String, botId: String): Result<List<ThreadSummary>> =
        getJson(baseUrl, "/api/bots/$botId/threads", token)

    suspend fun fetchMessages(baseUrl: String, token: String, threadId: String): Result<List<ChatMessage>> =
        getJson(baseUrl, "/api/threads/$threadId/messages", token)

    suspend fun sendMessage(
        baseUrl: String,
        token: String,
        body: SendMessageBody
    ): Result<ChatMessage> = postJson(baseUrl, "/api/messages", token, json.encodeToString(body))

    suspend fun resolveApproval(
        baseUrl: String,
        token: String,
        approvalId: String,
        approved: Boolean,
        alwaysAllow: Boolean
    ): Result<Unit> = postUnit(
        baseUrl,
        "/api/approvals/$approvalId/resolve",
        token,
        json.encodeToString(ApprovalDecisionBody(approved, alwaysAllow))
    )

    suspend fun answerQuestion(
        baseUrl: String,
        token: String,
        questionId: String,
        answer: String
    ): Result<Unit> = postUnit(
        baseUrl,
        "/api/questions/$questionId/answer",
        token,
        json.encodeToString(QuestionAnswerBody(answer))
    )

    suspend fun fetchRoutines(baseUrl: String, token: String): Result<List<RoutineItem>> =
        getJson(baseUrl, "/api/routines", token)

    suspend fun fetchConnectedApps(baseUrl: String, token: String): Result<List<ConnectedAppItem>> =
        getJson(baseUrl, "/api/apps", token)

    suspend fun sendComputerInput(
        baseUrl: String,
        token: String,
        body: ComputerInputBody
    ): Result<Unit> = postUnit(baseUrl, "/api/computer/input", token, json.encodeToString(body))

    fun openEventStream(
        baseUrl: String,
        token: String,
        onEvent: (eventType: String, data: String) -> Unit,
        onFailure: (Throwable?) -> Unit
    ): EventSource {
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/events")
            .header("Authorization", "Bearer $token")
            .header("Accept", "text/event-stream")
            .build()

        return EventSources.createFactory(httpClient).newEventSource(
            req,
            object : EventSourceListener() {
                override fun onEvent(
                    eventSource: EventSource,
                    id: String?,
                    type: String?,
                    data: String
                ) {
                    onEvent(type ?: "message", data)
                }

                override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                    onFailure(t)
                }
            }
        )
    }

    private suspend inline fun <reified T> getJson(
        baseUrl: String,
        path: String,
        token: String
    ): Result<T> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}$path")
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val payload = resp.body?.string() ?: error("Empty body")
                json.decodeFromString<T>(payload)
            }
        }
    }

    private suspend inline fun <reified T> postJson(
        baseUrl: String,
        path: String,
        token: String,
        rawJson: String
    ): Result<T> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}$path")
                .header("Authorization", "Bearer $token")
                .post(rawJson.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val payload = resp.body?.string() ?: error("Empty body")
                json.decodeFromString<T>(payload)
            }
        }
    }

    private suspend fun postUnit(
        baseUrl: String,
        path: String,
        token: String,
        rawJson: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}$path")
                .header("Authorization", "Bearer $token")
                .post(rawJson.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
            }
        }
    }
}
