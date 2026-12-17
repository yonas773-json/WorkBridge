package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.CvImprovementSuggestion
import com.example.data.model.CvTemplateStyle
import com.example.data.model.Resume
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.TealAccent
import com.example.ui.viewmodel.UiState
import com.example.util.CvPdfExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CvBuilderScreen(
    profile: UserProfile?,
    resumesState: UiState<List<Resume>>,
    cvSuggestionState: UiState<CvImprovementSuggestion>?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveResume: (Resume) -> Unit,
    onDeleteResume: (String) -> Unit,
    onImproveWithAi: (Resume, String) -> Unit,
    onClearSuggestion: () -> Unit,
    onMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var editingId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("Global Tech CV") }
    var template by remember { mutableStateOf(CvTemplateStyle.EXECUTIVE) }
    var fullName by remember { mutableStateOf(profile?.displayName ?: "") }
    var email by remember { mutableStateOf(profile?.email ?: "") }
    var phone by remember { mutableStateOf(profile?.phone ?: "") }
    var location by remember {
        mutableStateOf(listOf(profile?.city.orEmpty(), profile?.country.orEmpty()).filter { it.isNotBlank() }.joinToString(", "))
    }
    var summary by remember { mutableStateOf(profile?.bio ?: "") }
    var skillsRaw by remember { mutableStateOf(profile?.skills?.joinToString(", ") ?: "") }
    var languagesRaw by remember { mutableStateOf("English") }
    var certsRaw by remember { mutableStateOf("") }
    var expRaw by remember { mutableStateOf("") }
    var eduRaw by remember { mutableStateOf("") }
    var projectsRaw by remember { mutableStateOf("") }
    var references by remember { mutableStateOf("Available upon request") }
    var targetRole by remember { mutableStateOf(profile?.headline ?: "Software Developer") }
    var showPreview by remember { mutableStateOf(false) }

    fun loadResumeIntoForm(r: Resume) {
        editingId = r.id
        title = r.title
        template = r.templateEnum()
        fullName = r.fullName
        email = r.email
        phone = r.phone
        location = r.location
        summary = r.summary
        skillsRaw = r.skills.joinToString(", ")
        languagesRaw = r.languages.joinToString(", ")
        certsRaw = r.certifications.joinToString("\n")
        expRaw = r.experiences.joinToString("\n")
        eduRaw = r.educations.joinToString("\n")
        projectsRaw = r.projects.joinToString("\n")
        references = r.references
    }

    fun buildCurrentResume(): Resume = Resume(
        id = editingId,
        userId = profile?.userId ?: "",
        title = title.ifBlank { "My CV" },
        templateStyle = template.name,
        fullName = fullName.ifBlank { "Candidate" },
        email = email,
        phone = phone,
        location = location,
        summary = summary,
        skills = skillsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() },
        languages = languagesRaw.split(",").map { it.trim() }.filter { it.isNotBlank() },
        certifications = certsRaw.lines().map { it.trim() }.filter { it.isNotBlank() },
        experiences = expRaw.lines().map { it.trim() }.filter { it.isNotBlank() },
        educations = eduRaw.lines().map { it.trim() }.filter { it.isNotBlank() },
        projects = projectsRaw.lines().map { it.trim() }.filter { it.isNotBlank() },
        references = references
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Professional CV Builder") },
            windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { showPreview = !showPreview }) {
                    Icon(Icons.Filled.Visibility, contentDescription = "Toggle CV preview")
                }
                IconButton(
                    onClick = {
                        val res = CvPdfExporter.exportAndShareResume(context, buildCurrentResume())
                        res.onSuccess { intent -> context.startActivity(intent) }
                            .onFailure { err -> onMessage(err.localizedMessage ?: "PDF export failed.") }
                    },
                    modifier = Modifier.testTag("export_cv_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export CV PDF")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Saved CV Versions Strip
            when (resumesState) {
                is UiState.Success -> {
                    if (resumesState.data.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.Description,
                            title = "Create your first global CV",
                            message = "Save multiple tailored CV versions, enhance them with Gemini AI, and export to PDF."
                        )
                    } else {
                        Text("Saved CV Versions (${resumesState.data.size})", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            resumesState.data.forEach { r ->
                                FilterChip(
                                    selected = editingId == r.id,
                                    onClick = { loadResumeIntoForm(r) },
                                    label = { Text(r.title) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { onDeleteResume(r.id) },
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete CV", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    editingId = ""
                                    title = "New CV Version"
                                }
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Version")
                            }
                        }
                    }
                }
                is UiState.Error -> ErrorBannerCard(resumesState.message)
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }

            // Template Picker
            Text("CV Template", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CvTemplateStyle.entries.forEach { style ->
                    FilterChip(
                        selected = template == style,
                        onClick = { template = style },
                        label = { Text(style.label) }
                    )
                }
            }

            if (showPreview) {
                val previewResume = buildCurrentResume()
                LiveCvPreviewCard(previewResume)
            } else {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("CV Version Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("City, Country") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Professional Summary") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expRaw, onValueChange = { expRaw = it }, label = { Text("Work Experience (one item per line)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = eduRaw, onValueChange = { eduRaw = it }, label = { Text("Education (one item per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = skillsRaw, onValueChange = { skillsRaw = it }, label = { Text("Skills (comma separated)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = projectsRaw, onValueChange = { projectsRaw = it }, label = { Text("Projects (one item per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = certsRaw, onValueChange = { certsRaw = it }, label = { Text("Certifications (one item per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = languagesRaw, onValueChange = { languagesRaw = it }, label = { Text("Languages (comma separated)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = references, onValueChange = { references = it }, label = { Text("References") }, modifier = Modifier.fillMaxWidth())
            }

            // AI Improvement Box
            OutlinedTextField(
                value = targetRole,
                onValueChange = { targetRole = it },
                label = { Text("Target Role for AI CV Enhancement") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { onImproveWithAi(buildCurrentResume(), targetRole) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Improve CV")
                }
                Button(
                    onClick = { onSaveResume(buildCurrentResume()) },
                    enabled = !isBusy && title.isNotBlank() && fullName.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_cv_button")
                ) {
                    Text(if (editingId.isBlank()) "Save CV" else "Update CV")
                }
            }

            if (cvSuggestionState != null) {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Gemini AI CV Suggestions", style = MaterialTheme.typography.titleMedium)
                        when (cvSuggestionState) {
                            is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            is UiState.Error -> ErrorBannerCard(cvSuggestionState.message)
                            is UiState.Success -> {
                                val s = cvSuggestionState.data
                                Text("Suggested Summary:", style = MaterialTheme.typography.labelLarge)
                                Text(s.improvedSummary, style = MaterialTheme.typography.bodySmall)
                                if (s.recommendedSkills.isNotEmpty()) {
                                    Text("Recommended Skills: ${s.recommendedSkills.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (s.bulletImprovements.isNotEmpty()) {
                                    Text("Bullet Ideas:", style = MaterialTheme.typography.labelLarge)
                                    s.bulletImprovements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        summary = s.improvedSummary
                                        val merged = (skillsRaw.split(",").map { it.trim() } + s.recommendedSkills)
                                            .filter { it.isNotBlank() }.distinct()
                                        skillsRaw = merged.joinToString(", ")
                                        onClearSuggestion()
                                    }) { Text("Apply to CV") }
                                    OutlinedButton(onClick = onClearSuggestion) { Text("Dismiss") }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LiveCvPreviewCard(resume: Resume) {
    val headerBg = when (resume.templateEnum()) {
        CvTemplateStyle.EXECUTIVE -> DeepNavy
        CvTemplateStyle.MODERN_TEAL -> Color(0xFF0F766E)
        CvTemplateStyle.MINIMAL -> Color(0xFF1E293B)
    }
    WorkBridgeCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(color = headerBg, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        resume.fullName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        listOf(resume.email, resume.phone, resume.location).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (resume.summary.isNotBlank()) {
                    Text("SUMMARY", style = MaterialTheme.typography.labelLarge, color = TealAccent)
                    Text(resume.summary, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                }
                if (resume.experiences.isNotEmpty()) {
                    Text("EXPERIENCE", style = MaterialTheme.typography.labelLarge, color = TealAccent)
                    resume.experiences.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    HorizontalDivider()
                }
                if (resume.educations.isNotEmpty()) {
                    Text("EDUCATION", style = MaterialTheme.typography.labelLarge, color = TealAccent)
                    resume.educations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    HorizontalDivider()
                }
                if (resume.skills.isNotEmpty()) {
                    Text("SKILLS", style = MaterialTheme.typography.labelLarge, color = TealAccent)
                    Text(resume.skills.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
