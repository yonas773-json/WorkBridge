package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.CvImprovementSuggestion
import com.example.data.model.CvPresetTemplate
import com.example.data.model.CvTemplateStyle
import com.example.data.model.Resume
import com.example.data.model.UserProfile
import com.example.data.model.WorkBridgeCatalog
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

    fun applyPresetTemplate(preset: CvPresetTemplate) {
        editingId = ""
        title = preset.title
        template = preset.style
        targetRole = preset.roleLabel
        summary = preset.summary
        skillsRaw = preset.skills.joinToString(", ")
        expRaw = preset.experiences.joinToString("\n")
        eduRaw = preset.educations.joinToString("\n")
        projectsRaw = preset.projects.joinToString("\n")
        certsRaw = preset.certifications.joinToString("\n")
        languagesRaw = preset.languages.joinToString(", ")
        onMessage("Loaded \"${preset.title}\" template. Customize fields & tap Save CV.")
    }

    val cvFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?.trim().orEmpty()
                if (raw.isNotBlank()) {
                    val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
                    editingId = ""
                    title = "Imported CV (${lines.firstOrNull()?.take(24) ?: "Draft"})"
                    if (fullName.isBlank() && lines.isNotEmpty()) {
                        fullName = lines.first().take(80)
                    }
                    summary = lines.take(4).joinToString(" ").take(600)
                    if (lines.size > 4) {
                        expRaw = lines.drop(4).take(12).joinToString("\n")
                    }
                    onMessage("CV imported! Review details & tap Save CV or AI Improve CV.")
                } else {
                    onMessage("Selected file had no readable text.")
                }
            } catch (e: Exception) {
                onMessage(e.localizedMessage ?: "Could not read selected file.")
            }
        }
    }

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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            resumesState.data.forEach { r ->
                                FilterChip(
                                    selected = editingId == r.id,
                                    onClick = { loadResumeIntoForm(r) },
                                    label = { Text(r.title) }
                                )
                            }
                            if (editingId.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        onDeleteResume(editingId)
                                        editingId = ""
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete selected CV"
                                    )
                                }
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

            // Ready-to-Use CV Templates & File Import
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ready-to-Use CV Templates", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(
                    onClick = { cvFilePicker.launch(arrayOf("text/plain", "text/*")) },
                    modifier = Modifier.testTag("import_cv_file_btn")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Upload CV (.txt)")
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WorkBridgeCatalog.cvPresetTemplates.forEach { preset ->
                    WorkBridgeCard(
                        onClick = { applyPresetTemplate(preset) },
                        modifier = Modifier
                            .width(210.dp)
                            .testTag("cv_preset_${preset.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = preset.roleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TealAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            Text(
                                text = "Style: ${preset.style.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Visual Layout Style Picker
            Text("CV Visual Layout Style", style = MaterialTheme.typography.titleSmall)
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
    val style = resume.templateEnum()
    val headerBg = when (style) {
        CvTemplateStyle.EXECUTIVE -> DeepNavy
        CvTemplateStyle.MODERN_TEAL -> Color(0xFF0F766E)
        CvTemplateStyle.MINIMAL -> Color(0xFF1E293B)
        CvTemplateStyle.CREATIVE_ACCENT -> Color(0xFF4338CA)
        CvTemplateStyle.ACADEMIC_CLASSIC -> Color(0xFF1E3A5F)
    }
    val previewFont = if (style == CvTemplateStyle.ACADEMIC_CLASSIC) FontFamily.Serif else FontFamily.SansSerif

    WorkBridgeCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(color = headerBg, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        resume.fullName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = previewFont),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        listOf(resume.email, resume.phone, resume.location).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFont),
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (resume.summary.isNotBlank()) {
                    Text("SUMMARY", style = MaterialTheme.typography.labelLarge, color = headerBg)
                    Text(resume.summary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFont))
                    HorizontalDivider()
                }
                if (resume.experiences.isNotEmpty()) {
                    Text("EXPERIENCE", style = MaterialTheme.typography.labelLarge, color = headerBg)
                    resume.experiences.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFont)) }
                    HorizontalDivider()
                }
                if (resume.educations.isNotEmpty()) {
                    Text("EDUCATION", style = MaterialTheme.typography.labelLarge, color = headerBg)
                    resume.educations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFont)) }
                    HorizontalDivider()
                }
                if (resume.skills.isNotEmpty()) {
                    Text("SKILLS", style = MaterialTheme.typography.labelLarge, color = headerBg)
                    Text(resume.skills.joinToString(" · "), style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFont))
                }
            }
        }
    }
}
