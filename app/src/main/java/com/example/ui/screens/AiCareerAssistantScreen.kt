package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.JobListing
import com.example.data.model.UserProfile
import com.example.ui.components.DropdownSelector
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.viewmodel.AiChatTurn
import com.example.ui.viewmodel.AiUiState

@Composable
fun AiCareerAssistantScreen(
    profile: UserProfile?,
    jobs: List<JobListing>,
    chatTurns: List<AiChatTurn>,
    chatStreamingState: AiUiState,
    toolState: AiUiState,
    onSendChat: (String) -> Unit,
    onRunTool: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var promptInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(DeepNavy, ElectricBlue)))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ai_career),
                contentDescription = "WorkBridge AI Career Mentor",
                contentScale = ContentScale.Crop,
                alpha = 0.35f,
                modifier = Modifier.matchParentSize()
            )
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFF99F6E4),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "WorkBridge AI Career Mentor",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        "CV coaching, cover letters, interview prep & global career paths",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Chat Mentor") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Career Toolkit") })
        }

        if (selectedTab == 0) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (chatTurns.isEmpty()) {
                        item {
                            WorkBridgeCard {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Ask anything about your global career", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Try one of these prompts or type your own question below:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            "Ask me 5 mock interview questions for a remote role",
                                            "What skills should I learn next for global remote work?",
                                            "How do I write a strong international CV summary?",
                                            "Explain how to spot remote job scams"
                                        ).forEach { suggestion ->
                                            AssistChip(
                                                onClick = { onSendChat(suggestion) },
                                                label = { Text(suggestion) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(chatTurns) { turn ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (turn.isUser) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth(0.88f)
                            ) {
                                Text(
                                    text = turn.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (turn.isUser) MaterialTheme.colorScheme.onSecondary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    when (chatStreamingState) {
                        is AiUiState.Loading -> {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Thinking...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        is AiUiState.Streaming -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    Text(
                                        text = chatStreamingState.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                        is AiUiState.Error -> {
                            item { ErrorBannerCard(chatStreamingState.message) }
                        }
                        else -> {}
                    }
                }

                // Chat Input Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            placeholder = { Text("Ask WorkBridge AI Mentor...") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_chat_input"),
                            maxLines = 3
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val text = promptInput.trim()
                                if (text.isNotBlank()) {
                                    promptInput = ""
                                    onSendChat(text)
                                }
                            },
                            enabled = promptInput.isNotBlank() && chatStreamingState !is AiUiState.Loading && chatStreamingState !is AiUiState.Streaming,
                            modifier = Modifier.testTag("ai_chat_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send AI prompt",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        } else {
            // Career Toolkit Tab
            var targetRole by remember { mutableStateOf(profile?.headline?.ifBlank { "Remote Software Developer" } ?: "Remote Software Developer") }
            var selectedJobTitle by remember { mutableStateOf(jobs.firstOrNull()?.title ?: "Custom Role") }
            var interviewAnswer by remember { mutableStateOf("") }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = targetRole,
                    onValueChange = { targetRole = it },
                    label = { Text("Target Role / Goal") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (jobs.isNotEmpty()) {
                    DropdownSelector(
                        label = "Select Live Job Context",
                        options = jobs.map { it.title },
                        selected = selectedJobTitle,
                        onSelected = { selectedJobTitle = it }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val job = jobs.firstOrNull { it.title == selectedJobTitle }
                            val prompt = """
                                Write a concise, authentic cover letter for ${profile?.displayName ?: "the candidate"} applying for ${job?.title ?: targetRole} at ${job?.companyName ?: "an international company"}.
                                Candidate Skills: ${profile?.skills?.joinToString(", ") ?: "Adaptable problem solver"}
                                Candidate Country: ${profile?.country ?: "Global"}
                                Job Details: ${job?.description ?: targetRole}
                            """.trimIndent()
                            onRunTool(prompt)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Cover Letter") }

                    Button(
                        onClick = {
                            val prompt = """
                                Create a practical 90-day career development and skill roadmap for a ${profile?.experienceLevel ?: "Motivated"} professional in ${profile?.country ?: "an emerging market"} targeting $targetRole.
                                Current skills: ${profile?.skills?.joinToString(", ") ?: "Foundational skills"}.
                            """.trimIndent()
                            onRunTool(prompt)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Career Plan") }
                }

                OutlinedTextField(
                    value = interviewAnswer,
                    onValueChange = { interviewAnswer = it },
                    label = { Text("Paste a practice interview answer for AI feedback") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val prompt = if (interviewAnswer.isBlank()) {
                            "Generate 6 realistic interview questions (behavioral + technical) and strong answer frameworks for $targetRole."
                        } else {
                            "Evaluate this interview answer for a $targetRole position and give specific, encouraging feedback and a stronger sample phrasing:\n$interviewAnswer"
                        }
                        onRunTool(prompt)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (interviewAnswer.isBlank()) "Generate Interview Questions" else "Get Interview Feedback")
                }

                when (toolState) {
                    is AiUiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generating with Gemini AI...")
                        }
                    }
                    is AiUiState.Streaming -> {
                        WorkBridgeCard {
                            Text(
                                text = toolState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is AiUiState.Success -> {
                        WorkBridgeCard {
                            Text(
                                text = toolState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is AiUiState.Error -> ErrorBannerCard(toolState.message)
                    AiUiState.Idle -> {}
                }
            }
        }
    }
}
