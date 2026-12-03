package com.terryblossom.openmausbot.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import com.openmausbot.client.core.BotSummary
import com.terryblossom.openmausbot.ui.theme.MausColors

@Composable
fun ComputerScreen(
    bot: BotSummary,
    onBack: () -> Unit
) {
    var takeControl by remember { mutableStateOf(false) }
    var remoteInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MausColors.PageDark)
            .safeDrawingPadding()
            .imePadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RoundChromeButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(bot.computerName ?: "Cloud Computer", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Live View • ${bot.name}", color = MausColors.SecondaryTextDark, style = MaterialTheme.typography.labelSmall)
            }
            Button(
                onClick = { takeControl = !takeControl },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (takeControl) MausColors.BrandGreen else MausColors.CardDark,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MausColors.BotBubbleDark)
                .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Computer, contentDescription = null, tint = MausColors.SecondaryTextDark, modifier = Modifier.size(48.dp))
                Text(
                    text = if (takeControl) "Interactive Takeover Active" else "Observing ${bot.computerName ?: "Remote Desktop"}",
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Tap elements or type below to send keystrokes",
                    color = MausColors.SecondaryTextDark,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        OutlinedTextField(
            value = remoteInput,
            onValueChange = { remoteInput = it },
            placeholder = { Text("Send keyboard / IME text to computer...") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White,
                unfocusedBorderColor = MausColors.HairlineDark,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )
    }
}
