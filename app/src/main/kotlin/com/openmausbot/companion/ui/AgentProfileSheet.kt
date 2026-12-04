package com.openmausbot.companion.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.openmausbot.companion.R
import com.openmausbot.companion.avatar.AvatarImagePicker
import com.openmausbot.companion.avatar.AvatarImageRules
import com.openmausbot.companion.avatar.PreparedAvatar
import com.openmausbot.companion.core.AvatarCrop
import com.openmausbot.companion.core.Bot
import com.openmausbot.companion.core.forTask
import com.openmausbot.companion.core.BotProfilePatch
import com.openmausbot.companion.core.ConfigStatus
import com.openmausbot.companion.core.Instance
import com.openmausbot.companion.core.ModelSelection
import com.openmausbot.companion.core.Voice
import com.openmausbot.companion.core.VoiceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The paired-safe subset of bot settings — the port of
 * `ios/App/AgentProfileView.swift`.
 *
 * The model, identity, avatar, notifications and the renderer-neutral voice
 * choice. Shared provider keys stay on the computer: this sheet sees the model
 * catalog and configured / not configured, and offers no field that could
 * carry a key.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AgentProfileSheet(
    bot: Bot,
    onDismiss: () -> Unit,
    onOpenOverview: (String) -> Unit = {},
    onOpenComputer: (String) -> Unit = {},
    onOpenConnectedApps: () -> Unit = {},
    onOpenRoutines: () -> Unit = {},
    onShare: () -> Unit = {},
    onSelectThread: ((Bot) -> Unit)? = null,
) {
    val environment = LocalCompanion.current
    val session = environment.session
    val state by session.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val player = environment.voicePreview

    // The record the sheet was opened on, so the form has an origin even after
    // the fleet drops the agent; `current` is what every action is applied to.
    val opened = remember { bot }
    val current = state.bot(opened.id) ?: opened
    val currentTask = current.forTask(opened.threadId)

    var form by rememberSaveable(stateSaver = ProfileFormSaver) {
        mutableStateOf(ProfileForm.of(opened))
    }
    var baseline by rememberSaveable(stateSaver = ProfileFormSaver) {
        mutableStateOf(ProfileForm.of(opened))
    }
    var prompt by rememberSaveable { mutableStateOf("") }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var config by remember { mutableStateOf<ConfigStatus?>(null) }
    var busy by remember { mutableStateOf(false) }
    var switchingEngine by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }

    // The Model section. The draft survives rotation; the catalog is reloaded.
    var instances by remember { mutableStateOf<List<Instance>>(emptyList()) }
    var modelsLoaded by remember { mutableStateOf(false) }
    var savedModel by remember { mutableStateOf(opened.modelSelection) }
    var selectedInstanceId by rememberSaveable { mutableStateOf(opened.modelSelection.instanceId) }
    var selectedModelId by rememberSaveable { mutableStateOf(opened.modelSelection.model) }
    // "" is the engine default; the picker has no null row.
    var selectedEffort by rememberSaveable { mutableStateOf(opened.modelSelection.effort.orEmpty()) }
    val selectedInstance = instances.firstOrNull { it.instanceId == selectedInstanceId }
    val modelDraft = ModelSelection(selectedInstanceId, selectedModelId, selectedEffort.ifEmpty { null })

    fun liveBot(): Bot = session.state.value.bot(opened.id) ?: opened

    fun showModel(selection: ModelSelection) {
        selectedInstanceId = selection.instanceId
        selectedModelId = selection.model
        selectedEffort = selection.effort.orEmpty()
    }

    LaunchedEffect(Unit) {
        val loaded = coroutineScope {
            val status = async { session.configStatus() }
            val options = async { session.voiceOptions() }
            val catalog = async { session.modelInstances() }
            Triple(status.await(), options.await(), catalog.await())
        }
        config = loaded.first
        voices = loaded.second
        instances = loaded.third
        modelsLoaded = true
        // A stored "speak replies" that nothing can speak is turned off before
        // the toggle is ever drawn.
        form = ProfileRules.applyLoadedConfig(form, loaded.first)
    }

    // One preview at a time, and none that outlives this sheet.
    DisposableEffect(lifecycleOwner) {
        player.bind(lifecycleOwner)
        onDispose { player.unbind(lifecycleOwner) }
    }
    LaunchedEffect(Unit) {
        player.playbackErrors.collect { session.actionError = it }
    }

    val pickImage = rememberLauncherForActivityResult(
        remember { AvatarImagePicker.contract() },
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            try {
                when (val prepared = AvatarImagePicker.read(context.contentResolver, uri)) {
                    is PreparedAvatar.Rejected -> session.actionError = prepared.message
                    is PreparedAvatar.Ready -> {
                        val intended = AvatarImageRules.intendedUploadCrop(form.crop)
                        val updated = session.uploadAvatar(
                            data = prepared.data,
                            mime = prepared.mime,
                            forBot = liveBot(),
                            crop = intended,
                        )
                        if (updated != null) {
                            val crop = updated.avatarCrop ?: intended
                            form = form.copy(crop = crop)
                            baseline = baseline.copy(crop = crop)
                        }
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        if (!editing) {
            val isJa = environment.chatPreferences.language.collectAsState().value == com.openmausbot.companion.storage.AppLanguage.JA
            val strings = LocalAppStrings.current
            var profileTab by rememberSaveable { mutableStateOf(0) }
            var showAllThreads by rememberSaveable { mutableStateOf(false) }
            var pickingModel by remember { mutableStateOf(false) }
            var pickingEffort by remember { mutableStateOf(false) }
            var editingProfileDialog by remember { mutableStateOf(false) }
            var overview by remember(current.id) { mutableStateOf<com.openmausbot.companion.core.BotOverview?>(null) }
            LaunchedEffect(current.id) {
                overview = session.loadOverview(current.id)
            }
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChromeButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        onClick = onDismiss,
                        size = 40.dp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChromeButton(
                            icon = Icons.Filled.Share,
                            contentDescription = "Share",
                            onClick = onShare,
                            size = 40.dp,
                        )
                        ChromeButton(
                            icon = Icons.Filled.MoreVert,
                            contentDescription = if (isJa) "編集" else "Edit",
                            onClick = { editingProfileDialog = true },
                            size = 40.dp,
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BotAvatar(
                        bot = current,
                        size = 76.dp,
                        state = MausState.IDLE,
                        contentDescription = current.name,
                    )
                    Text(
                        text = current.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (current.title.isNotBlank()) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryTint,
                        )
                    }

                    // PC-style 3-tab segmented pill: 詳細 | ライブラリ | コンピューター
                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val tabs = listOf(strings.detailsTab, strings.libraryTab, strings.computerTab)
                        tabs.forEachIndexed { idx, label ->
                            val selected = profileTab == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
                                    .clickable { profileTab = idx }
                                    .padding(horizontal = 16.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else secondaryTint,
                                )
                            }
                        }
                    }
                }

                when (profileTab) {
                    0 -> {
                        // 詳細 tab — matches PC bot inspector panel
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val effortLabel = current.modelSelection.effort?.replaceFirstChar { it.uppercase() } ?: "Medium"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { pickingModel = true }
                                    .padding(horizontal = 6.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.modelLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                ProviderBadge(
                                    provider = "${current.modelSelection.instanceId} ${current.modelSelection.model}",
                                    size = 16.dp,
                                )
                                Text(
                                    text = "${current.modelSelection.model.take(18)} · $effortLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = secondaryTint,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = secondaryTint,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { pickingEffort = true }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.reasoningLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = effortLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            val skillCount = overview?.does?.size ?: 0
                            val routineCount = overview?.recent?.size ?: 0
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.memoryLabel,
                                trailing = null,
                                onClick = { onOpenOverview(current.id) },
                            )
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.skillsLabel,
                                trailing = if (skillCount > 0) (if (isJa) "${skillCount} 件" else "$skillCount") else strings.noneLabel,
                                onClick = { onOpenOverview(current.id) },
                            )
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.workFolderLabel,
                                trailing = strings.privateLabel,
                                onClick = { onOpenOverview(current.id) },
                            )
                            ProfileNavRow(
                                iconPainter = painterResource(R.drawable.ic_schedule),
                                title = strings.routinesLabel,
                                trailing = if (routineCount > 0) (if (isJa) "${routineCount} 件" else "$routineCount") else strings.noneLabel,
                                onClick = {
                                    onDismiss()
                                    onOpenRoutines()
                                },
                            )
                        }

                        HorizontalDivider(color = AppColors.hairline)

                        // 会話 section
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = strings.conversationsLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = secondaryTint,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                            ProfileNavRow(
                                icon = Icons.Filled.AddCircle,
                                title = strings.newConversation,
                                trailing = null,
                                onClick = {
                                    scope.launch {
                                        session.createTask(current, null)?.let { created ->
                                            onSelectThread?.invoke(created) ?: onDismiss()
                                        }
                                    }
                                },
                            )
                            val threads = remember(current) {
                                val all = current.tasks.orEmpty().filter { it.archivedAt == null }
                                val main = all.firstOrNull { it.threadId == current.threadId }
                                val rest = all.filter { it.threadId != current.threadId }.sortedByDescending { it.createdAt }
                                listOfNotNull(main) + rest
                            }
                            val visibleList = if (showAllThreads) threads else threads.take(3)
                            visibleList.forEach { task ->
                                val isMain = task.threadId == current.threadId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isMain) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f) else Color.Transparent)
                                        .clickable {
                                            val target = current.forTask(task.threadId) ?: current
                                            onSelectThread?.invoke(target) ?: onDismiss()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = task.title.takeIf { it.isNotBlank() } ?: "Untitled",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isMain) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isMain) {
                                        Text(
                                            text = "★ Main",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = secondaryTint,
                                        )
                                    }
                                }
                            }
                            if (threads.size > 3 && !showAllThreads) {
                                TextButton(onClick = { showAllThreads = true }) {
                                    Text(if (isJa) "さらに ${threads.size - 3} 件を表示" else "Show ${threads.size - 3} more")
                                }
                            }
                        }

                        HorizontalDivider(color = AppColors.hairline)

                        // この会話 section
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.thisConversation,
                                style = MaterialTheme.typography.labelLarge,
                                color = secondaryTint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                            ProfileNavRow(
                                icon = Icons.Filled.AddCircle,
                                title = strings.startFresh,
                                trailing = null,
                                onClick = {
                                    scope.launch {
                                        session.createTask(current, null)?.let { created ->
                                            onSelectThread?.invoke(created) ?: onDismiss()
                                        }
                                    }
                                },
                            )
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.usageLabel,
                                trailing = null,
                                onClick = { onOpenOverview(current.id) },
                            )
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.activityLabel,
                                trailing = null,
                                onClick = { onOpenOverview(current.id) },
                            )
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.inspectorLabel,
                                trailing = null,
                                onClick = { onOpenOverview(current.id) },
                            )
                        }
                    }
                    1 -> {
                        // ライブラリ tab
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(Dp.Hairline, AppColors.hairline, RoundedCornerShape(16.dp)),
                        ) {
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.memoryLabel,
                                trailing = null,
                                onClick = { onOpenOverview(current.id) },
                            )
                            HorizontalDivider(color = AppColors.hairline)
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.skillsLabel,
                                trailing = null,
                                onClick = { onOpenOverview(current.id) },
                            )
                            HorizontalDivider(color = AppColors.hairline)
                            ProfileNavRow(
                                icon = Icons.Filled.Info,
                                title = strings.workFolderLabel,
                                trailing = strings.privateLabel,
                                onClick = { onOpenOverview(current.id) },
                            )
                        }
                    }
                    else -> {
                        // コンピューター tab
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(Dp.Hairline, AppColors.hairline, RoundedCornerShape(16.dp)),
                        ) {
                            ProfileNavRow(
                                iconPainter = painterResource(R.drawable.ic_display),
                                title = strings.computerTab,
                                trailing = if (current.busy == true) "Working" else "Idle",
                                onClick = {
                                    onDismiss()
                                    onOpenComputer(current.id)
                                },
                            )
                            HorizontalDivider(color = AppColors.hairline)
                            ProfileNavRow(
                                iconPainter = painterResource(R.drawable.ic_connect_apps),
                                title = strings.connectedApps,
                                trailing = null,
                                onClick = {
                                    onDismiss()
                                    onOpenConnectedApps()
                                },
                            )
                        }
                    }
                }

                if (pickingModel) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { pickingModel = false },
                        title = { Text(strings.modelLabel) },
                        text = {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 360.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (!modelsLoaded) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    instances.forEach { inst ->
                                        Text(
                                            text = inst.displayName?.takeIf { it.isNotBlank() } ?: inst.instanceId,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = secondaryTint,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                        )
                                        inst.models.options.forEach { model ->
                                            val isSelected = current.modelSelection.instanceId == inst.instanceId &&
                                                current.modelSelection.model == model.id
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                                    .clickable {
                                                        pickingModel = false
                                                        scope.launch {
                                                            session.updateModel(
                                                                ModelSelection(
                                                                    instanceId = inst.instanceId,
                                                                    model = model.id,
                                                                    effort = current.modelSelection.effort,
                                                                ),
                                                                forBot = current,
                                                            )
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                ProviderBadge(provider = "${inst.instanceId} ${model.id}", size = 16.dp)
                                                Text(
                                                    text = model.label.ifBlank { model.id },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (isSelected) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            TextButton(onClick = { pickingModel = false }) { Text(strings.cancel) }
                        },
                    )
                }

                if (pickingEffort) {
                    val options = listOf(
                        "low" to (if (isJa) "低 (Low)" else "Low"),
                        "medium" to (if (isJa) "中 (Medium)" else "Medium"),
                        "high" to (if (isJa) "高 (High)" else "High"),
                        "" to (if (isJa) "デフォルト" else "Default"),
                    )
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { pickingEffort = false },
                        title = { Text(strings.reasoningLabel) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                options.forEach { (value, label) ->
                                    val isSelected = current.modelSelection.effort.orEmpty() == value
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                            .clickable {
                                                pickingEffort = false
                                                scope.launch {
                                                    session.updateModel(
                                                        current.modelSelection.copy(effort = value.ifEmpty { null }),
                                                        forBot = current,
                                                    )
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(label, modifier = Modifier.weight(1f))
                                        if (isSelected) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            TextButton(onClick = { pickingEffort = false }) { Text(strings.cancel) }
                        },
                    )
                }

                if (editingProfileDialog) {
                    var nameDraft by remember(current.id) { mutableStateOf(current.name) }
                    var titleDraft by remember(current.id) { mutableStateOf(current.title) }
                    var notifDraft by remember(current.id) { mutableStateOf(current.notifications) }
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { editingProfileDialog = false },
                        title = { Text(if (isJa) "ボットを編集" else "Edit bot") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    label = { Text(strings.name) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = titleDraft,
                                    onValueChange = { titleDraft = it },
                                    label = { Text(if (isJa) "役割" else "Role") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(strings.notifications)
                                    Switch(checked = notifDraft, onCheckedChange = { notifDraft = it })
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    editingProfileDialog = false
                                    scope.launch {
                                        session.updateProfile(
                                            BotProfilePatch(
                                                name = nameDraft.trim().takeIf { it.isNotEmpty() && it != current.name },
                                                title = titleDraft.trim().takeIf { it != current.title },
                                                notifications = notifDraft.takeIf { it != current.notifications },
                                            ),
                                            forBot = current,
                                        )
                                    }
                                },
                            ) { Text(strings.save) }
                        },
                        dismissButton = {
                            TextButton(onClick = { editingProfileDialog = false }) { Text(strings.cancel) }
                        },
                    )
                }
            }
            return@ModalBottomSheet
        }

        Box {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    TextButton(
                        onClick = { editing = false },
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Text("Back")
                    }
                    Text(
                        text = "Bot settings",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                FormSection(header = null) {
                    ActionRow(
                        text = "What this bot does",
                        icon = Icons.Filled.Info,
                        onClick = { onOpenOverview(bot.id) },
                    )
                }

                FormSection(header = "Model", footer = ModelRules.FOOTER) {
                    val instanceChoices = ModelRules.instanceChoices(instances, savedModel)
                    if (!modelsLoaded) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = MIN_TOUCH_TARGET),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(ModelRules.LOADING, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        }
                    } else if (instanceChoices.isEmpty()) {
                        IconNote(text = ModelRules.NONE_AVAILABLE, icon = Icons.Filled.Warning)
                    } else {
                        val providerRows = buildList {
                            if (ModelRules.providerMissing(instances, selectedInstanceId)) {
                                add(
                                    VoiceChoice(
                                        id = selectedInstanceId,
                                        label = ModelRules.CURRENT_PROVIDER_UNAVAILABLE,
                                        detail = null,
                                        enabled = false,
                                    ),
                                )
                            }
                            instanceChoices.forEach {
                                add(
                                    VoiceChoice(
                                        id = it.instanceId,
                                        label = ModelRules.instanceLabel(it),
                                        detail = null,
                                        enabled = it.snapshot.isAvailable,
                                    ),
                                )
                            }
                        }
                        ChoicePicker(
                            label = "Provider",
                            choices = providerRows,
                            selected = selectedInstanceId,
                            onSelect = { id ->
                                val instance = instances.firstOrNull { it.instanceId == id }
                                if (instance != null) showModel(ModelRules.defaultsFor(instance, savedModel))
                            },
                        )
                        ChoicePicker(
                            label = "Model",
                            choices = ModelRules.modelChoices(selectedInstance, selectedModelId).map {
                                VoiceChoice(id = it.id, label = it.label, detail = null, enabled = true)
                            },
                            selected = selectedModelId,
                            enabled = selectedInstance?.snapshot?.isAvailable == true,
                            onSelect = { selectedModelId = it },
                        )
                        val effortLevels = ModelRules.effortLevels(selectedInstance)
                        if (effortLevels.isNotEmpty()) {
                            ChoicePicker(
                                label = "Reasoning effort",
                                choices = buildList {
                                    add(VoiceChoice(id = "", label = ModelRules.DEFAULT_EFFORT_LABEL, detail = null, enabled = true))
                                    effortLevels.forEach {
                                        add(VoiceChoice(id = it, label = ModelRules.effortLabel(it), detail = null, enabled = true))
                                    }
                                },
                                selected = selectedEffort,
                                onSelect = { selectedEffort = it },
                            )
                        }
                        ModelRules.note(currentTask?.busy, selectedInstance)?.let { note ->
                            IconNote(text = note, icon = Icons.Filled.Info)
                        }
                        ActionRow(
                            text = "Apply model",
                            icon = Icons.Filled.Check,
                            enabled = !busy && currentTask != null && ModelRules.canApply(
                                loaded = modelsLoaded,
                                botBusy = currentTask?.busy,
                                instance = selectedInstance,
                                draft = modelDraft,
                                saved = savedModel,
                            ),
                            onClick = {
                                scope.launch {
                                    busy = true
                                    try {
                                        val target = liveBot().forTask(opened.threadId) ?: return@launch
                                        val updated = session.updateModel(modelDraft, target)
                                        if (updated != null) {
                                            savedModel = updated.modelSelection
                                            showModel(updated.modelSelection)
                                        }
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                        )
                    }
                }

                FormSection(header = "Avatar", footer = ProfileRules.AVATAR_FOOTER) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BotAvatar(
                            bot = current,
                            size = 112.dp,
                            state = MausState.HAPPY,
                            contentDescription = "${current.name} avatar",
                        )
                    }

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth().height(MIN_TOUCH_TARGET),
                    ) {
                        AvatarCrop.entries.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = form.crop == option,
                                onClick = { form = form.copy(crop = option) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = AvatarCrop.entries.size,
                                ),
                            ) {
                                Text(ProfileRules.cropLabel(option))
                            }
                        }
                    }

                    ActionRow(
                        text = "Upload image",
                        icon = Icons.Filled.AddCircle,
                        enabled = !busy,
                        onClick = { pickImage.launch(AvatarImagePicker.request()) },
                    )

                    if (current.avatarUrl != null) {
                        ActionRow(
                            text = "Use mascot",
                            icon = Icons.Filled.Delete,
                            enabled = !busy,
                            destructive = true,
                            onClick = {
                                scope.launch {
                                    busy = true
                                    try {
                                        val updated = session.updateProfile(
                                            BotProfilePatch(
                                                avatarUrl = BotProfilePatch.AvatarURL.Clear,
                                                avatarCrop = AvatarCrop.MASCOT,
                                            ),
                                            liveBot(),
                                        )
                                        if (updated != null) {
                                            val crop = updated.avatarCrop ?: AvatarCrop.MASCOT
                                            form = form.copy(crop = crop)
                                            baseline = baseline.copy(crop = crop)
                                        }
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                        )
                    }
                }

                FormSection(
                    header = "Generate an avatar",
                    footer = ProfileRules.generateFooter(config),
                ) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Art direction") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ActionRow(
                        text = "Generate on computer",
                        painter = R.drawable.ic_sparkles,
                        enabled = ProfileRules.canGenerate(busy, config, prompt),
                        onClick = {
                            scope.launch {
                                busy = true
                                try {
                                    val intended = AvatarImageRules.intendedUploadCrop(form.crop)
                                    val generated = session.generateAvatar(
                                        ProfileRules.generatePrompt(prompt),
                                        liveBot(),
                                    ) ?: return@launch
                                    // Generation picks a safe crop server-side;
                                    // the selector is the user's explicit choice,
                                    // so persist it against the returned
                                    // attachment rather than leaving the two out
                                    // of sync.
                                    val updated = session.updateProfile(
                                        BotProfilePatch(avatarCrop = intended),
                                        generated,
                                    )
                                    val crop = if (updated != null) {
                                        updated.avatarCrop ?: intended
                                    } else {
                                        // Generation itself succeeded: reflect its
                                        // authoritative fallback rather than
                                        // claiming the requested crop was saved.
                                        generated.avatarCrop ?: AvatarCrop.MASCOT
                                    }
                                    form = form.copy(crop = crop)
                                    baseline = baseline.copy(crop = crop)
                                } finally {
                                    busy = false
                                }
                            }
                        },
                    )
                }

                FormSection(header = "Identity") {
                    OutlinedTextField(
                        value = form.name,
                        onValueChange = { form = form.copy(name = it) },
                        label = { Text("Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = form.title,
                        onValueChange = { form = form.copy(title = it) },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = form.description,
                        onValueChange = { form = form.copy(description = it) },
                        label = { Text("What this agent does") },
                        minLines = 3,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SwitchRow(
                        label = "Agent notifications",
                        checked = form.notifications,
                        onCheckedChange = { form = form.copy(notifications = it) },
                    )
                }

                VoiceSection(
                    config = config,
                    switching = switchingEngine,
                    onSwitchEngine = { next ->
                        // The desktop's Voice engine group: one field of the
                        // ordinary config write, then a fresh voice list,
                        // because every engine names its own voices.
                        if (switchingEngine || config?.voiceProvider == next) return@VoiceSection
                        scope.launch {
                            switchingEngine = true
                            try {
                                val updated = session.switchVoiceProvider(next)
                                if (updated != null) {
                                    val (resetForm, resetBaseline) = ProfileRules.afterVoiceProviderSwitch(
                                        form = form,
                                        baseline = baseline,
                                        config = updated,
                                    )
                                    form = resetForm
                                    baseline = resetBaseline
                                    config = updated
                                    // Never render or preview the previous
                                    // provider's identifiers while reloading.
                                    voices = emptyList()
                                    voices = session.voiceOptions()
                                }
                            } finally {
                                switchingEngine = false
                            }
                        }
                    },
                ) {
                    ChoicePicker(
                        label = "Voice",
                        choices = ProfileRules.voiceChoices(config, voices, form.voice),
                        selected = form.voice,
                        onSelect = { form = form.copy(voice = it) },
                    )
                    SwitchRow(
                        label = "Speak replies",
                        checked = form.speakReplies,
                        enabled = ProfileRules.selectedVoiceCanSpeak(config, form.voice),
                        onCheckedChange = { form = form.copy(speakReplies = it) },
                    )
                    ActionRow(
                        text = "Preview voice",
                        painter = R.drawable.ic_volume_up,
                        enabled = ProfileRules.canPreview(busy, config, form.voice),
                        onClick = {
                            scope.launch {
                                if (!ProfileRules.selectedVoiceCanSpeak(config, form.voice)) {
                                    session.actionError = ProfileRules.PREVIEW_REFUSED
                                    return@launch
                                }
                                busy = true
                                try {
                                    val data = session.previewVoice(form.voice, liveBot())
                                        ?: return@launch
                                    // `rememberCoroutineScope` dispatches on
                                    // main, and starting a preview reaches
                                    // MediaPlayer.prepare(), which blocks
                                    // until the source is decodable. The
                                    // controller serialises every transition
                                    // on its own lock and its callbacks are
                                    // delivered on the main Looper, so it is
                                    // safe to start from a worker; the result
                                    // lands back on main to be reported.
                                    val failure = withContext(Dispatchers.IO) {
                                        player.play(data)
                                    }
                                    failure?.let { session.actionError = it }
                                } finally {
                                    busy = false
                                }
                            }
                        },
                    )
                    ProfileRules.pickAVoiceHint(config, form.voice)?.let { hint ->
                        IconNote(text = hint, icon = Icons.Filled.Info)
                    }
                }

                FormSection(header = null) {
                    ActionRow(
                        text = "Save profile changes",
                        enabled = ProfileRules.canSave(form, busy),
                        onClick = {
                            scope.launch {
                                busy = true
                                val updated = session.updateProfile(
                                    ProfileRules.patch(form, baseline, config),
                                    liveBot(),
                                )
                                if (updated != null) {
                                    form = ProfileForm.of(updated)
                                    baseline = ProfileForm.of(updated)
                                }
                                busy = false
                            }
                        },
                    )
                }
            }

            if (busy) {
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(44.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
/** A SwiftUI `Picker` as Material draws one: a read-only field that opens a menu. */
@Composable
internal fun ChoicePicker(
    label: String,
    choices: List<VoiceChoice>,
    selected: String,
    onSelect: (String) -> Unit,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = choices.firstOrNull { it.id == selected }?.label.orEmpty()
    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(choice.label)
                            choice.detail?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = secondaryTint)
                            }
                        }
                    },
                    enabled = choice.enabled,
                    onClick = {
                        expanded = false
                        onSelect(choice.id)
                    },
                )
            }
        }
    }
}

/**
 * The Voice section: its words, and which of them stand in for the picker.
 *
 * Both come from one [ProfileRules.voiceCopy] call, so the branch and the
 * sentence explaining it cannot disagree. This exists as its own composable
 * because the defect it guards lives in the composition rather than in any
 * value a rule returns — the screen once drew a correct sentence in the wrong
 * slot with the whole suite green — and, like `DataTableCard`, the assertion
 * has to be over what is mounted. `VoiceSectionWiringTest` mounts exactly this.
 *
 * The engine picker rides above the branch: like the desktop's Voice engine
 * group it is drawn in every state, because switching away is how you repair
 * an engine whose credential is missing.
 */
@Composable
internal fun VoiceSection(
    config: ConfigStatus?,
    switching: Boolean = false,
    onSwitchEngine: (VoiceProvider) -> Unit = {},
    canSpeak: @Composable () -> Unit,
) {
    val copy = ProfileRules.voiceCopy(config)
    FormSection(header = "Voice", footer = copy.footer) {
        ChoicePicker(
            label = "Voice engine",
            choices = ProfileRules.providerChoices(),
            selected = (config?.voiceProvider ?: VoiceProvider.ELEVENLABS).wire,
            onSelect = { next -> onSwitchEngine(VoiceProvider.fromWire(next)) },
            enabled = !switching,
        )
        if (copy.unconfiguredNotice != null) {
            IconNote(text = copy.unconfiguredNotice, painter = R.drawable.ic_volume_off)
        } else {
            canSpeak()
        }
    }
}

/**
 * A SwiftUI `Form` section, as Material draws one: a quiet heading, a rule, the
 * rows, and the explanatory line underneath.
 */
@Composable
internal fun FormSection(
    header: String?,
    footer: String? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        header?.let {
            Text(
                text = it.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = secondaryTint,
            )
        }
        HorizontalDivider()
        content()
        footer?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium, color = secondaryTint) }
    }
}

/** A `Button` row of a Form: full width, left aligned, hit at 48 dp. */
@Composable
internal fun ActionRow(
    text: String,
    enabled: Boolean = true,
    destructive: Boolean = false,
    icon: ImageVector? = null,
    painter: Int? = null,
    onClick: () -> Unit,
) {
    val tint = when {
        !enabled -> secondaryTint.copy(alpha = 0.5f)
        destructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH_TARGET)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            painter != null -> Icon(
                painter = painterResource(painter),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = tint)
    }
}

/** A `Toggle` row: the whole line switches, and it is 48 dp tall. */
@Composable
internal fun SwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH_TARGET)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) Color.Unspecified else secondaryTint.copy(alpha = 0.5f),
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** SwiftUI's `Label(_, systemImage:)` in its quiet, informational form. */
@Composable
internal fun IconNote(
    text: String,
    icon: ImageVector? = null,
    painter: Int? = null,
    tint: Color = Color.Unspecified,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val resolved = if (tint == Color.Unspecified) secondaryTint else tint
        when {
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolved,
                modifier = Modifier.size(18.dp),
            )
            painter != null -> Icon(
                painter = painterResource(painter),
                contentDescription = null,
                tint = resolved,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = resolved)
    }
}

/** Rotation must not throw away a half-typed profile. */
private val ProfileFormSaver = listSaver<ProfileForm, Any>(
    save = {
        listOf(
            it.name,
            it.title,
            it.description,
            it.notifications,
            it.crop.name,
            it.voice,
            it.speakReplies,
        )
    },
    restore = {
        ProfileForm(
            name = it[0] as String,
            title = it[1] as String,
            description = it[2] as String,
            notifications = it[3] as Boolean,
            crop = AvatarCrop.valueOf(it[4] as String),
            voice = it[5] as String,
            speakReplies = it[6] as Boolean,
        )
    },
)

@Composable
private fun ProfileNavRow(
    title: String,
    trailing: String?,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    iconPainter: androidx.compose.ui.graphics.painter.Painter? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        } else if (iconPainter != null) {
            Icon(
                painter = iconPainter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryTint,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = secondaryTint,
            modifier = Modifier.size(18.dp),
        )
    }
}
