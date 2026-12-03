package com.terryblossom.openmausbot.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmausbot.client.core.ApprovalRequest
import com.openmausbot.client.core.BotSummary
import com.openmausbot.client.core.ChatMessage
import com.openmausbot.client.core.MessageRole
import com.openmausbot.client.core.QuestionCardData
import com.terryblossom.openmausbot.ui.components.MausAvatar
import com.terryblossom.openmausbot.ui.theme.MausColors

@Composable
fun ChatScreen(
    bot: BotSummary,
    threadId: String,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onApprove: (String, Boolean) -> Unit,
    onAnswerQuestion: (String, String) -> Unit,
    onStartCall: () -> Unit,
    onOpenComputer: () -> Unit
) {
    var draft by remember(threadId) { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MausColors.PageDark)
            .safeDrawingPadding()
            .imePadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 74.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == MessageRole.USER
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isUser) MausColors.CardDark else MausColors.BotBubbleDark)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    msg.approvalRequest?.let { approval ->
                        Spacer(Modifier.height(6.dp))
                        ApprovalCardView(
                            approval = approval,
                            onApprove = { onApprove(msg.id, true) },
                            onDeny = { onApprove(msg.id, false) }
                        )
                    }
                    msg.questionCard?.let { question ->
                        Spacer(Modifier.height(6.dp))
                        QuestionCardView(
                            question = question,
                            onSelect = { opt -> onAnswerQuestion(msg.id, opt) }
                        )
                    }
                }
            }
        }

        // Top floating header
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RoundChromeButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(20.dp))
            }

            Row(
                modifier = Modifier
                    .height(43.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MausColors.CardDark)
                    .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(22.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MausAvatar(accentHex = bot.accentHex, status = bot.status, size = 26.dp)
                Column {
                    Text(bot.name, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(bot.model, color = MausColors.SecondaryTextDark, style = MaterialTheme.typography.labelSmall)
                }
            }

            Box {
                RoundChromeButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = "More", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    containerColor = MausColors.CardDark
                ) {
                    DropdownMenuItem(
                        text = { Text("Voice Call", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, tint = Color.White) },
                        onClick = {
                            showMenu = false
                            onStartCall()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Computer Screen", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Computer, contentDescription = null, tint = Color.White) },
                        onClick = {
                            showMenu = false
                            onOpenComputer()
                        }
                    )
                }
            }
        }

        // Bottom Grok-style pill composer
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MausColors.CardDark)
                .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(28.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MausColors.RaisedButtonDark)
                    .clickable { onOpenComputer() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Attach or Computer", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                cursorBrush = SolidColor(Color.White),
                decorationBox = { inner ->
                    if (draft.isEmpty()) {
                        Text("Message ${bot.name}...", color = MausColors.SecondaryTextDark, fontSize = 15.sp)
                    }
                    inner()
                }
            )

            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Dictate",
                tint = MausColors.SecondaryTextDark,
                modifier = Modifier.size(20.dp)
            )

            val hasText = draft.isNotBlank()
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        if (hasText) {
                            onSend(draft.trim())
                            draft = ""
                        } else {
                            onStartCall()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (hasText) Icons.AutoMirrored.Filled.Send else Icons.Default.GraphicEq,
                    contentDescription = if (hasText) "Send" else "Voice Call",
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ApprovalCardView(
    approval: ApprovalRequest,
    onApprove: () -> Unit,
    onDeny: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MausColors.CardDark)
            .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(approval.title, color = Color.White, fontWeight = FontWeight.SemiBold)
        Text(
            text = approval.commandOrAction,
            color = MausColors.BrandGreen,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall
        )
        if (approval.detail.isNotBlank()) {
            Text(approval.detail, color = MausColors.SecondaryTextDark, style = MaterialTheme.typography.bodySmall)
        }
        if (approval.resolved) {
            Text(
                text = if (approval.approved == true) "Approved" else "Denied",
                color = if (approval.approved == true) MausColors.BrandGreen else MausColors.DangerRed,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Approve")
                }
                OutlinedButton(onClick = onDeny, shape = RoundedCornerShape(20.dp)) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Deny", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun QuestionCardView(
    question: QuestionCardData,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MausColors.CardDark)
            .border(1.dp, MausColors.HairlineDark, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(question.prompt, color = Color.White, fontWeight = FontWeight.Medium)
        question.options.forEach { option ->
            val selected = question.selectedOption == option
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) MausColors.UnreadBlue else MausColors.RaisedButtonDark)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(option, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
