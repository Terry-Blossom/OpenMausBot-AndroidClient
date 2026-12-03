package com.terryblossom.openmausbot.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.openmausbot.client.core.ConnectedAppItem
import com.openmausbot.client.core.MausUiState
import com.openmausbot.client.core.RoutineItem
import com.terryblossom.openmausbot.ui.theme.MausColors

@Composable
fun TasksRoutinesScreen(
    routines: List<RoutineItem>,
    onToggleRoutine: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MausColors.PageDark)
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopBar(title = "Routines & Schedules", onBack = onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(routines, key = { it.id }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MausColors.CardDark)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${item.botName} • ${item.scheduleText}",
                            color = MausColors.SecondaryTextDark,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(checked = item.enabled, onCheckedChange = { onToggleRoutine(item.id) })
                }
            }
        }
    }
}

@Composable
fun ConnectedAppsScreen(
    apps: List<ConnectedAppItem>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MausColors.PageDark)
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopBar(title = "Connected Apps & MCP", onBack = onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(apps, key = { it.id }) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MausColors.CardDark)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(app.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(
                            app.accountLabel ?: app.category,
                            color = MausColors.SecondaryTextDark,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = if (app.connected) "Connected" else "Connect",
                        color = if (app.connected) MausColors.BrandGreen else MausColors.UnreadBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: MausUiState,
    onBack: () -> Unit,
    onRepairQr: () -> Unit,
    onUnpair: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MausColors.PageDark)
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTopBar(title = "Account & Computer", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MausColors.CardDark)
                .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(state.activeConnection?.hostName ?: "Not paired", color = Color.White, fontWeight = FontWeight.Bold)
            Text(
                text = "Active Route: ${state.activeEndpoint?.kind?.displayName ?: "Offline"}",
                color = MausColors.BrandGreen,
                style = MaterialTheme.typography.bodySmall
            )
            state.activeEndpoint?.baseUrl?.let {
                Text(it, color = MausColors.SecondaryTextDark, style = MaterialTheme.typography.bodySmall)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MausColors.CardDark)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Usage (${state.usage.planName})", color = Color.White, fontWeight = FontWeight.SemiBold)
            val progress = (state.usage.cloudComputerMinutesUsed.toFloat() / state.usage.cloudComputerMinutesLimit.coerceAtLeast(1)).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = MausColors.BrandGreen,
                trackColor = MausColors.RaisedButtonDark
            )
            Text(
                "${state.usage.cloudComputerMinutesUsed} / ${state.usage.cloudComputerMinutesLimit} cloud computer mins",
                color = MausColors.SecondaryTextDark,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = onRepairQr,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
        ) {
            Text("Pair Another Computer", fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
            onClick = onUnpair,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text("Unpair & Clear Keystore Tokens", color = MausColors.DangerRed)
        }
    }
}

@Composable
private fun ScreenTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RoundChromeButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
