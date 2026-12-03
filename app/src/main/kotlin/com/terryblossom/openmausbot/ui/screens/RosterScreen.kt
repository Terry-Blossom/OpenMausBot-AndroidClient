package com.terryblossom.openmausbot.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openmausbot.client.core.BotSummary
import com.openmausbot.client.core.MausUiState
import com.terryblossom.openmausbot.ui.components.MausAvatar
import com.terryblossom.openmausbot.ui.theme.MausColors
import com.terryblossom.openmausbot.ui.theme.MausMotion

@Composable
fun RosterScreen(
    state: MausUiState,
    onOpenBot: (BotSummary) -> Unit,
    onToggleFolder: (String) -> Unit,
    onOpenApps: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var searchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddMenu by remember { mutableStateOf(false) }

    val chief = state.bots.firstOrNull { it.isChiefOfStaff }
    val filteredBots = remember(state.bots, searchQuery) {
        if (searchQuery.isBlank()) {
            state.bots.filterNot { it.isChiefOfStaff }
        } else {
            state.bots.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.statusLine.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MausColors.PageDark)
            .safeDrawingPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 72.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!searchMode && chief != null) {
                item(key = "hero") {
                    HomeHeroCard(bot = chief, onClick = { onOpenBot(chief) })
                }
            }

            if (searchQuery.isNotBlank()) {
                items(filteredBots, key = { it.id }) { bot ->
                    HomeBotRow(bot = bot, onClick = { onOpenBot(bot) })
                }
            } else {
                state.folders.forEach { folder ->
                    val folderBots = filteredBots.filter { it.folderId == folder.id }
                    if (folderBots.isNotEmpty()) {
                        item(key = "folder-${folder.id}") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleFolder(folder.id) }
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = folder.name,
                                        color = MausColors.SecondaryTextDark,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = if (folder.isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MausColors.SecondaryTextDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                AnimatedVisibility(
                                    visible = folder.isExpanded,
                                    enter = expandVertically(tween(MausMotion.FolderRevealMs, easing = MausMotion.EaseOut)),
                                    exit = shrinkVertically(tween(MausMotion.FolderFoldMs, easing = MausMotion.EaseIn))
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        folderBots.forEach { bot ->
                                            HomeBotRow(bot = bot, onClick = { onOpenBot(bot) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top floating round buttons (43dp)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundChromeButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Person, contentDescription = "Account & Settings", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Text(
                text = state.activeConnection?.hostName ?: "MausBot",
                color = MausColors.SecondaryTextDark,
                style = MaterialTheme.typography.labelMedium
            )
            Box {
                RoundChromeButton(onClick = { showAddMenu = true }) {
                    Icon(Icons.Default.Add, contentDescription = "New", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false },
                    containerColor = MausColors.CardDark
                ) {
                    DropdownMenuItem(
                        text = { Text("Routines & Tasks", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, tint = Color.White) },
                        onClick = {
                            showAddMenu = false
                            onOpenRoutines()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Connected Apps", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Apps, contentDescription = null, tint = Color.White) },
                        onClick = {
                            showAddMenu = false
                            onOpenApps()
                        }
                    )
                }
            }
        }

        // Bottom floating pill bar (Connect Apps + Search)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searchMode) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search bots or threads...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MausColors.CardDark,
                        unfocusedContainerColor = MausColors.CardDark,
                        focusedBorderColor = MausColors.HairlineDark,
                        unfocusedBorderColor = MausColors.HairlineDark,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                RoundChromeButton(onClick = {
                    searchQuery = ""
                    searchMode = false
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Search", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            } else {
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MausColors.CardDark)
                        .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(22.dp))
                        .clickable { onOpenApps() }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Apps", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MausColors.CardDark)
                        .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(22.dp))
                        .clickable { searchMode = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = MausColors.SecondaryTextDark, modifier = Modifier.size(18.dp))
                    Text("Search", color = MausColors.SecondaryTextDark, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun HomeHeroCard(bot: BotSummary, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MausColors.BotBubbleDark)
            .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 20.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MausAvatar(
            accentHex = bot.accentHex,
            status = bot.status,
            isChiefOfStaff = true,
            size = 64.dp
        )
        Text(bot.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(bot.statusLine, color = MausColors.SecondaryTextDark, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun HomeBotRow(bot: BotSummary, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MausColors.CardDark)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MausAvatar(accentHex = bot.accentHex, status = bot.status, size = 46.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = bot.name,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = bot.engine.label,
                    color = MausColors.SecondaryTextDark,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(
                text = bot.statusLine,
                color = MausColors.SecondaryTextDark,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (bot.unreadCount > 0) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MausColors.UnreadBlue),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bot.unreadCount.toString(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun RoundChromeButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(43.dp)
            .clip(CircleShape)
            .background(MausColors.CardDark)
            .border(1.dp, MausColors.HairlineDark, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
