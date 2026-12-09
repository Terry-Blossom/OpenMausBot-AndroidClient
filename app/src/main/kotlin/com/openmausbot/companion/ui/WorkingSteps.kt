package com.openmausbot.companion.ui

import com.openmausbot.companion.core.Message
import com.openmausbot.companion.core.ThreadRuntimeStatus
import com.openmausbot.companion.core.ToolActivity
import com.openmausbot.companion.core.ToolStep

enum class WorkingStepState { RUNNING, DONE, FAILED }

data class WorkingStep(
    val id: String,
    val label: String,
    val state: WorkingStepState,
    val detail: String? = null,
)

data class WorkingDetails(
    val steps: List<WorkingStep>,
    val tailLines: List<String>,
)

object WorkingSteps {
    fun build(
        rawTranscript: List<Message>,
        runtimeStatus: ThreadRuntimeStatus?,
        maxSteps: Int = 4,
        isJa: Boolean,
    ): WorkingDetails {
        val lastUserIndex = rawTranscript.indexOfLast { msg ->
            msg.role == Message.Role.USER && msg.kind == Message.Kind.TEXT && msg.steered != true
        }
        val currentTurn = if (lastUserIndex >= 0) {
            rawTranscript.subList(lastUserIndex + 1, rawTranscript.size)
        } else {
            rawTranscript
        }

        val steps = mutableListOf<WorkingStep>()
        val knownItemIds = mutableSetOf<String>()

        currentTurn.forEach { msg ->
            val tool = msg.tool
            if (msg.kind == Message.Kind.ACTIVITY && msg.comm == null && tool != null && tool.rescue != true) {
                val itemId = tool.itemId?.trim()?.takeIf { it.isNotEmpty() }
                if (itemId != null) knownItemIds += itemId
                steps += mapToolActivity(msg.id, tool, isJa)
            }
        }

        if (runtimeStatus != null) {
            val liveItemId = runtimeStatus.itemId?.trim()?.takeIf { it.isNotEmpty() }
            val hasLiveContent = !runtimeStatus.activity.isNullOrBlank() ||
                !runtimeStatus.tool.isNullOrBlank() ||
                !runtimeStatus.target.isNullOrBlank() ||
                !runtimeStatus.file.isNullOrBlank()
            val shouldAppendLive = when {
                liveItemId != null -> liveItemId !in knownItemIds && hasLiveContent
                else -> hasLiveContent && steps.none { it.state == WorkingStepState.RUNNING }
            }
            if (shouldAppendLive) {
                val label = formatStepLabel(
                    activity = runtimeStatus.activity,
                    toolName = runtimeStatus.tool,
                    file = runtimeStatus.file,
                    target = runtimeStatus.target,
                    fallbackLabel = null,
                    isJa = isJa,
                )
                val detail = pickDetail(
                    detail = runtimeStatus.detail,
                    target = runtimeStatus.target,
                    file = runtimeStatus.file,
                    label = label,
                )
                steps += WorkingStep(
                    id = liveItemId ?: "live",
                    label = label,
                    state = WorkingStepState.RUNNING,
                    detail = detail,
                )
            }
        }

        val cappedSteps = if (maxSteps > 0) steps.takeLast(maxSteps) else emptyList()
        val tailLines = runtimeStatus?.tailLines.orEmpty()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }

        return WorkingDetails(
            steps = cappedSteps,
            tailLines = tailLines,
        )
    }

    private fun mapToolActivity(messageId: String, tool: ToolActivity, isJa: Boolean): WorkingStep {
        val state = when (tool.ok) {
            true -> WorkingStepState.DONE
            false -> WorkingStepState.FAILED
            null -> WorkingStepState.RUNNING
        }
        val step: ToolStep? = tool.step
        val label = formatStepLabel(
            activity = step?.activity,
            toolName = tool.name,
            file = step?.file,
            target = step?.target,
            fallbackLabel = tool.label,
            isJa = isJa,
        )
        val detail = pickDetail(
            detail = step?.detail,
            target = step?.target,
            file = step?.file,
            label = label,
        )
        val id = tool.itemId?.trim()?.takeIf { it.isNotEmpty() } ?: messageId
        return WorkingStep(
            id = id,
            label = label,
            state = state,
            detail = detail,
        )
    }

    private fun formatStepLabel(
        activity: String?,
        toolName: String?,
        file: String?,
        target: String?,
        fallbackLabel: String?,
        isJa: Boolean,
    ): String {
        val cleanFallback = fallbackLabel?.trim()?.takeIf { it.isNotEmpty() }
        val cleanFile = file?.trim()?.takeIf { it.isNotEmpty() }?.let(::shortFileName)
        val cleanTarget = target?.trim()?.takeIf { it.isNotEmpty() }
        val cleanActivity = activity?.trim().orEmpty()
        val cleanTool = toolName?.trim().orEmpty()

        // Prefer localized activity-based labels when a structured activity is known.
        val combined = "$cleanActivity $cleanTool".trim().lowercase()
        if (cleanActivity.isNotEmpty() || cleanFallback == null) {
            if (cleanTool.lowercase().startsWith("mcp__")) {
                val parts = cleanTool.split("__").filter { it.isNotBlank() }
                val server = parts.getOrNull(1)
                val ignored = setOf("ogb", "agents", "omb", "openmausbot", "computer", "browser", "harness")
                if (server != null && server.lowercase() !in ignored) {
                    return if (isJa) "${server} で作業" else "Working in $server"
                }
            }

            when {
                "reply" in combined || "typing" in combined ->
                    return if (isJa) "返信を作成" else "Writing reply"
                "thinking" in combined ->
                    return if (isJa) "考え中" else "Thinking"
                "readfile" in combined || "read_file" in combined || cleanActivity.equals("read", ignoreCase = true) ->
                    return if (cleanFile != null) {
                        if (isJa) "$cleanFile を確認" else "Reading $cleanFile"
                    } else {
                        if (isJa) "ファイルを確認" else "Reading file"
                    }
                "writefile" in combined || "write_file" in combined || cleanActivity.equals("write", ignoreCase = true) ->
                    return if (cleanFile != null) {
                        if (isJa) "$cleanFile を作成" else "Writing $cleanFile"
                    } else {
                        if (isJa) "ファイルを作成" else "Writing file"
                    }
                "editfile" in combined || "edit_file" in combined || "patch" in combined ||
                    cleanActivity.equals("edit", ignoreCase = true) ->
                    return if (cleanFile != null) {
                        if (isJa) "$cleanFile を編集" else "Editing $cleanFile"
                    } else {
                        if (isJa) "ファイルを編集" else "Editing file"
                    }
                "runcommand" in combined || "run_command" in combined || "bash" in combined ||
                    "shell" in combined || "command" in combined || "exec" in combined ->
                    return if (isJa) "コマンドを実行" else "Running command"
                "searchweb" in combined || "web_search" in combined || "search_web" in combined ->
                    return if (isJa) "Web を検索" else "Searching the web"
                "readpage" in combined || "openpage" in combined || "fetch" in combined ->
                    return if (isJa) "ページを確認" else "Reading page"
                "grep" in combined || "glob" in combined || "searching" in combined || "search" in combined ->
                    return if (isJa) "ファイルを検索" else "Searching files"
                "screen" in combined || "computer" in combined || "click" in combined ->
                    return if (isJa) "画面を操作" else "Using computer"
                "handoff" in combined || "team" in combined ->
                    return if (isJa) "チームと連絡" else "Checking in with team"
                "summar" in combined || "compact" in combined ->
                    return if (isJa) "会話を要約" else "Summarizing conversation"
            }
        }

        if (cleanFallback != null) return cleanFallback
        if (cleanTool.isNotEmpty()) return cleanTool
        if (cleanFile != null) return cleanFile
        if (cleanTarget != null) return cleanTarget
        if (cleanActivity.isNotEmpty()) return cleanActivity
        return if (isJa) "作業中" else "Working"
    }

    private fun pickDetail(
        detail: String?,
        target: String?,
        file: String?,
        label: String,
    ): String? {
        val cleanDetail = detail?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanDetail != null && cleanDetail != label) return cleanDetail

        val cleanTarget = target?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanTarget != null && !label.contains(cleanTarget)) return cleanTarget

        val cleanFile = file?.trim()?.takeIf { it.isNotEmpty() }?.let(::shortFileName)
        if (cleanFile != null && !label.contains(cleanFile)) return cleanFile

        return null
    }

    private fun shortFileName(path: String): String {
        val trimmed = path.trim().trimEnd('/', '\\')
        val idx = maxOf(trimmed.lastIndexOf('/'), trimmed.lastIndexOf('\\'))
        return if (idx >= 0 && idx + 1 < trimmed.length) trimmed.substring(idx + 1) else trimmed
    }
}
