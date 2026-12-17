package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.NotificationItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TealSoft
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MessagesNotificationsScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    notificationsState: UiState<List<NotificationItem>>,
    observeMessages: (String) -> Flow<UiState<List<ChatMessage>>>,
    onSendMessage: (Conversation, String, String) -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeConversation by remember { mutableStateOf<Conversation?>(null) }

    if (activeConversation != null) {
        BackHandler { activeConversation = null }
        ConversationThreadView(
            currentUserId = currentUserId,
            conversation = activeConversation!!,
            observeMessages = observeMessages,
            onBack = { activeConversation = null },
            onSend = { body, attachment -> onSendMessage(activeConversation!!, body, attachment) }
        )
        return
    }

    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Messages") })
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(if (unreadCount > 0) "Notifications ($unreadCount)" else "Notifications") }
            )
        }

        if (selectedTab == 0) {
            when (conversationsState) {
                is UiState.Loading -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) { CircularProgressIndicator() }
                is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorBannerCard(conversationsState.message) }
                is UiState.Success -> {
                    val list = conversationsState.data.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (list.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.ChatBubbleOutline,
                                    title = "No conversations yet",
                                    message = "Start a conversation directly from any job listing, applicant card, or freelancer profile."
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { conv ->
                                val otherIndex = conv.participantIds.indexOfFirst { it != currentUserId }
                                val otherName = if (otherIndex >= 0 && otherIndex < conv.participantNames.size) {
                                    conv.participantNames[otherIndex]
                                } else {
                                    conv.participantNames.firstOrNull() ?: "WorkBridge Contact"
                                }
                                WorkBridgeCard(onClick = { activeConversation = conv }) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(otherName, style = MaterialTheme.typography.titleMedium)
                                            conv.updatedAt?.let { ts ->
                                                Text(
                                                    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(ts.toDate()),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (conv.contextTitle.isNotBlank()) {
                                            Text(conv.contextTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        }
                                        Text(conv.lastMessage, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (notificationsState) {
                is UiState.Loading -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) { CircularProgressIndicator() }
                is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorBannerCard(notificationsState.message) }
                is UiState.Success -> {
                    val items = notificationsState.data.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (items.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Notifications,
                                    title = "All caught up",
                                    message = "Application status changes, interview invitations, and message alerts appear here."
                                )
                            }
                        } else {
                            items(items, key = { it.id }) { notif ->
                                WorkBridgeCard(
                                    onClick = { if (!notif.read) onMarkNotificationRead(notif.id) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(
                                                label = notif.category,
                                                containerColor = if (!notif.read) TealSoft else MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = if (!notif.read) TealAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!notif.read) {
                                                Text("Tap to mark read", style = MaterialTheme.typography.labelSmall, color = TealAccent)
                                            }
                                        }
                                        Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                        Text(notif.body, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationThreadView(
    currentUserId: String,
    conversation: Conversation,
    observeMessages: (String) -> Flow<UiState<List<ChatMessage>>>,
    onBack: () -> Unit,
    onSend: (String, String) -> Unit
) {
    val messagesFlow = remember(conversation.id) { observeMessages(conversation.id) }
    val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    var messageText by remember { mutableStateOf("") }
    var attachmentLabel by remember { mutableStateOf("") }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val safeName = (uri.lastPathSegment ?: "image_attachment").replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
            attachmentLabel = "Validated media: $safeName"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(conversation.contextTitle.ifBlank { "Conversation" }, maxLines = 1) },
            windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        when (val st = messagesState) {
            is UiState.Loading -> Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) { CircularProgressIndicator() }
            is UiState.Error -> Column(Modifier.weight(1f).padding(16.dp)) { ErrorBannerCard(st.message) }
            is UiState.Success -> {
                val sorted = st.data.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sorted, key = { it.id }) { msg ->
                        val mine = msg.senderId == currentUserId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (mine) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth(0.84f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = msg.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (mine) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (msg.attachmentName.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Attachment: ${msg.attachmentName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (mine) MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.85f) else TealAccent
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        msg.createdAt?.let { ts ->
                                            Text(
                                                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(ts.toDate()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (mine) MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.75f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (mine) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Filled.DoneAll,
                                                contentDescription = "Sent",
                                                tint = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.85f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (attachmentLabel.isNotBlank()) {
            Surface(color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = attachmentLabel,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Filled.AttachFile, contentDescription = "Attach validated image")
                }
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text("Write a secure message...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        val trimmed = messageText.trim()
                        if (trimmed.isNotBlank()) {
                            onSend(trimmed, attachmentLabel)
                            messageText = ""
                            attachmentLabel = ""
                        }
                    },
                    enabled = messageText.isNotBlank(),
                    modifier = Modifier.testTag("chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}
