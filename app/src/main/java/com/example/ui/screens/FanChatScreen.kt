package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChantType
import com.example.data.model.ChatMessage
import com.example.ui.ChatMessagesUiState
import com.example.ui.theme.ClubGold
import com.example.ui.theme.ClubGreen
import com.example.ui.theme.ClubMaroon
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun FanChatScreen(
    currentUserId: String,
    activeHandle: String,
    messagesState: ChatMessagesUiState,
    isSending: Boolean,
    isPunditThinking: Boolean,
    actionError: String?,
    onSaveHandle: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onReactWithChant: (String, ChantType) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingHandle by remember { mutableStateOf(false) }
    var handleDraft by remember(activeHandle) { mutableStateOf(activeHandle) }
    var messageDraft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messagesCount = (messagesState as? ChatMessagesUiState.Success)?.messages?.size ?: 0
    LaunchedEffect(messagesCount) {
        if (messagesCount > 0) {
            listState.animateScrollToItem(messagesCount - 1)
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Supporter Handle Header Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = ClubMaroon,
                            shape = CircleShape,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Supporter Handle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = activeHandle,
                                style = MaterialTheme.typography.titleSmall,
                                color = ClubGold
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            handleDraft = activeHandle
                            editingHandle = !editingHandle
                        },
                        modifier = Modifier.testTag("edit_username_button")
                    ) {
                        Icon(
                            imageVector = if (editingHandle) Icons.Filled.Check else Icons.Filled.Edit,
                            contentDescription = "Edit supporter username",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (editingHandle) "Close" else "Set Username",
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                AnimatedVisibility(visible = editingHandle) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = handleDraft,
                            onValueChange = { if (it.length <= 24) handleDraft = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.set_username_hint)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("username_input")
                        )
                        IconButton(
                            onClick = {
                                onSaveHandle(handleDraft)
                                editingHandle = false
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = ClubGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("save_username_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Save username"
                            )
                        }
                    }
                }
            }
        }

        // Error Banner
        AnimatedVisibility(visible = actionError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissError) {
                        Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        // Messages List
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (messagesState) {
                is ChatMessagesUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    }
                }

                is ChatMessagesUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(
                                text = messagesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is ChatMessagesUiState.Success -> {
                    if (messagesState.messages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Welcome to the Mariners Den!",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Drop a chant below or tag @pundit to ask Gemini about 1911 IFA Shield history, ISL records, or squad stats.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(messagesState.messages, key = { it.id }) { message ->
                                ChatMessageBubble(
                                    message = message,
                                    isOwnMessage = message.senderId == currentUserId &&
                                        message.authorType == ChatMessage.AUTHOR_FAN,
                                    onReact = { chant -> onReactWithChant(message.id, chant) },
                                    onDelete = { onDeleteMessage(message.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pundit AI Typing Indicator
        AnimatedVisibility(visible = isPunditThinking) {
            Surface(
                color = ClubGreen.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = ClubGold
                    )
                    Text(
                        text = "Mariners Pundit AI is checking stats & club archives…",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClubGold
                    )
                }
            }
        }

        // Quick Chants & @pundit Bar + Message Input
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            if (!messageDraft.contains("@pundit", ignoreCase = true)) {
                                messageDraft = "@pundit ${messageDraft.trimStart()}"
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = ClubGold,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.ask_pundit_chip),
                                color = ClubGold,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = ClubGreen.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, ClubGold.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("ask_pundit_chip")
                    )

                    ChantQuickChip(
                        text = stringResource(R.string.chant_joy_mb),
                        onClick = { onSendMessage("Joy Mohun Bagan! 🟢🔴") }
                    )
                    ChantQuickChip(
                        text = stringResource(R.string.chant_sabuj_maroon),
                        onClick = { onSendMessage("Sabuj Maroon Zindabad!") }
                    )
                    ChantQuickChip(
                        text = stringResource(R.string.chant_mariners),
                        onClick = { onSendMessage("Go Mariners! Let's take all 3 points!") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { if (it.length <= 1500) messageDraft = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.chat_input_hint),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        maxLines = 3,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ClubMaroon,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    IconButton(
                        onClick = {
                            val outgoing = messageDraft
                            if (outgoing.isNotBlank()) {
                                messageDraft = ""
                                onSendMessage(outgoing)
                            }
                        },
                        enabled = !isSending && messageDraft.isNotBlank(),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = ClubMaroon,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("send_chat_button")
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChantQuickChip(
    text: String,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { Text(text, style = MaterialTheme.typography.labelLarge) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = ClubMaroon.copy(alpha = 0.45f),
            labelColor = Color.White
        ),
        border = BorderStroke(1.dp, ClubMaroon)
    )
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isOwnMessage: Boolean,
    onReact: (ChantType) -> Unit,
    onDelete: () -> Unit
) {
    val isPundit = message.authorType == ChatMessage.AUTHOR_PUNDIT
    val containerColor = when {
        isPundit -> ClubGreen.copy(alpha = 0.24f)
        isOwnMessage -> ClubMaroon.copy(alpha = 0.38f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = when {
        isPundit -> ClubGold
        isOwnMessage -> ClubMaroon
        else -> MaterialTheme.colorScheme.outline
    }

    val timeString = remember(message.createdAt) {
        val date = message.createdAt?.toDate()
        if (date != null) SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date) else "Sending…"
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isOwnMessage) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isPundit) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = ClubGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = message.authorName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isPundit) ClubGold else MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = timeString,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isOwnMessage) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete message",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Club Chant Reaction Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChantReactionPill(
                        label = "Joy MB!",
                        count = message.chantJoyCount,
                        onClick = { onReact(ChantType.JOY_MB) }
                    )
                    ChantReactionPill(
                        label = "Sabuj Maroon!",
                        count = message.chantSabujCount,
                        onClick = { onReact(ChantType.SABUJ_MAROON) }
                    )
                    ChantReactionPill(
                        label = "Go Mariners!",
                        count = message.chantMarinersCount,
                        onClick = { onReact(ChantType.GO_MARINERS) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChantReactionPill(
    label: String,
    count: Long,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = if (count > 0L) "$label • $count" else label,
            style = MaterialTheme.typography.labelSmall,
            color = if (count > 0L) ClubGold else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
