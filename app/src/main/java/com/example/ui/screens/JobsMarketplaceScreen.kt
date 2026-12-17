package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiJobSearchResult
import com.example.data.ai.JobMatchAnalysis
import com.example.data.ai.ParsedJobDraft
import com.example.data.ai.ScamRiskAssessment
import com.example.data.model.JobListing
import com.example.data.model.Resume
import com.example.data.model.SavedJob
import com.example.data.model.WorkBridgeCatalog
import com.example.data.model.WorkplaceType
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.SampleDataBadge
import com.example.ui.components.ScamProtectionBanner
import com.example.ui.components.SkillChipsWrap
import com.example.ui.components.VerificationBadge
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.TealAccent
import com.example.ui.viewmodel.JobSearchFilters
import com.example.ui.viewmodel.UiState

@Composable
fun JobsMarketplaceScreen(
    jobsState: UiState<List<JobListing>>,
    savedJobs: List<SavedJob>,
    resumes: List<Resume>,
    filters: JobSearchFilters,
    jobMatchState: UiState<JobMatchAnalysis>?,
    scamRiskState: UiState<ScamRiskAssessment>?,
    aiSearchState: UiState<AiJobSearchResult>? = null,
    aiJobDraftState: UiState<ParsedJobDraft>? = null,
    categories: List<String> = WorkBridgeCatalog.jobCategories,
    isBusy: Boolean,
    initialSelectedJob: JobListing? = null,
    onConsumeInitialJob: () -> Unit = {},
    onUpdateFilters: ((JobSearchFilters) -> JobSearchFilters) -> Unit,
    onLoadMore: () -> Unit,
    onToggleSave: (JobListing, Boolean) -> Unit,
    onApply: (JobListing, String, String, () -> Unit) -> Unit,
    onAnalyzeMatch: (JobListing) -> Unit,
    onCheckScamRisk: (JobListing) -> Unit,
    onClearAnalyses: () -> Unit,
    onReportJob: (JobListing, String, String, String) -> Unit,
    onMessageEmployer: (JobListing, String) -> Unit,
    onLoadSampleData: () -> Unit,
    onAiSearch: (String) -> Unit = {},
    onClearAiSearch: () -> Unit = {},
    onQuickUploadJob: (String, JobListing, () -> Unit) -> Unit = { _, _, _ -> },
    onParseJobWithAi: (String) -> Unit = {},
    onClearAiJobDraft: () -> Unit = {}
) {
    var selectedJob by remember { mutableStateOf<JobListing?>(initialSelectedJob) }
    LaunchedEffect(initialSelectedJob) {
        if (initialSelectedJob != null) {
            selectedJob = initialSelectedJob
            onConsumeInitialJob()
        }
    }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showUploadJobDialog by remember { mutableStateOf(false) }

    if (selectedJob != null) {
        BackHandler {
            onClearAnalyses()
            selectedJob = null
        }
        val currentJob = selectedJob!!
        val isSaved = savedJobs.any { it.jobId == currentJob.id }
        JobDetailView(
            job = currentJob,
            isSaved = isSaved,
            resumes = resumes,
            jobMatchState = jobMatchState,
            scamRiskState = scamRiskState,
            isBusy = isBusy,
            onBack = {
                onClearAnalyses()
                selectedJob = null
            },
            onToggleSave = { onToggleSave(currentJob, isSaved) },
            onApply = { resumeId, cover, close -> onApply(currentJob, resumeId, cover, close) },
            onAnalyzeMatch = { onAnalyzeMatch(currentJob) },
            onCheckScamRisk = { onCheckScamRisk(currentJob) },
            onReport = { reason, details, aiNote ->
                onReportJob(currentJob, reason, details, aiNote)
            },
            onMessageEmployer = { text -> onMessageEmployer(currentJob, text) }
        )
        return
    }

    val savedIds = remember(savedJobs) { savedJobs.map { it.jobId }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search & Filter Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = filters.query,
                    onValueChange = { q -> onUpdateFilters { it.copy(query = q) } },
                    placeholder = { Text("AI search or role, skill, city...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (filters.query.isNotBlank() || aiSearchState != null) {
                            IconButton(onClick = {
                                onUpdateFilters { it.copy(query = "") }
                                onClearAiSearch()
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onAiSearch(filters.query) }),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("job_search_input")
                )
                Button(
                    onClick = { onAiSearch(filters.query) },
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("ai_search_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Search", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI")
                }
                FilledTonalButton(
                    onClick = { showFilterDialog = true },
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("job_filters_button")
                ) {
                    Icon(Icons.Filled.FilterList, contentDescription = "Filters")
                }
            }

            // Quick Verified, Upload, Workplace & Category chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filters.verifiedOnly,
                    onClick = { onUpdateFilters { it.copy(verifiedOnly = !it.verifiedOnly) } },
                    leadingIcon = {
                        Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Verified Only") },
                    modifier = Modifier.testTag("verified_jobs_chip")
                )
                AssistChip(
                    onClick = { showUploadJobDialog = true },
                    leadingIcon = {
                        Icon(Icons.Filled.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Upload Job") },
                    modifier = Modifier.testTag("upload_job_chip")
                )
                AssistChip(
                    onClick = onLoadSampleData,
                    enabled = !isBusy,
                    leadingIcon = {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Upload Verified Pack") },
                    modifier = Modifier.testTag("upload_verified_pack_chip")
                )
                listOf("All", "REMOTE", "HYBRID", "ONSITE").forEach { mode ->
                    FilterChip(
                        selected = filters.workplace == mode,
                        onClick = { onUpdateFilters { it.copy(workplace = mode) } },
                        label = {
                            Text(if (mode == "All") "All Workplaces" else WorkplaceType.safeFrom(mode).label)
                        }
                    )
                }
                categories.take(8).forEach { cat ->
                    FilterChip(
                        selected = filters.category == cat,
                        onClick = {
                            onUpdateFilters { it.copy(category = if (it.category == cat) "All" else cat) }
                        },
                        label = { Text(cat) }
                    )
                }
            }

            // Gemini AI Search Status / Insights Card
            when (aiSearchState) {
                is UiState.Loading -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Gemini AI is interpreting & ranking matching jobs...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is UiState.Error -> {
                    ErrorBannerCard(message = aiSearchState.message)
                }
                is UiState.Success -> {
                    val res = aiSearchState.data
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TealAccent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("AI Smart Search (${res.matchedJobs.size} ranked)", style = MaterialTheme.typography.labelLarge)
                                }
                                TextButton(onClick = onClearAiSearch) { Text("Clear AI") }
                            }
                            Text(res.searchSummary, style = MaterialTheme.typography.bodySmall)
                            if (res.suggestedSkills.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    res.suggestedSkills.forEach { sk ->
                                        AssistChip(
                                            onClick = { onUpdateFilters { it.copy(query = sk) } },
                                            label = { Text(sk) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                null -> Unit
            }
        }

        when (jobsState) {
            is UiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text("Loading global opportunities...", style = MaterialTheme.typography.bodySmall)
                }
            }
            is UiState.Error -> {
                Column(modifier = Modifier.padding(16.dp)) {
                    ErrorBannerCard(message = jobsState.message)
                }
            }
            is UiState.Success -> {
                val aiSuccess = (aiSearchState as? UiState.Success)?.data
                val aiMatchById = remember(aiSuccess) {
                    aiSuccess?.matchedJobs?.associateBy { it.jobId } ?: emptyMap()
                }
                val filtered = remember(jobsState.data, filters, aiSuccess) {
                    val base = jobsState.data.filter { job ->
                        val matchesCategory = filters.category == "All" || job.category == filters.category
                        val matchesCountry = filters.country == "All" || job.country == filters.country
                        val matchesWorkplace = filters.workplace == "All" || job.workplaceType == filters.workplace
                        val matchesEmp = filters.employmentType == "All" || job.employmentType == filters.employmentType
                        val matchesExp = filters.experienceLevel == "All" || job.experienceLevel == filters.experienceLevel
                        val matchesEdu = filters.educationLevel == "All" || job.educationLevel == filters.educationLevel
                        val matchesSalary = filters.minSalary <= 0L || job.salaryMax >= filters.minSalary || job.salaryMin >= filters.minSalary
                        val matchesVerified = !filters.verifiedOnly || job.companyVerified
                        if (aiSuccess != null) {
                            (job.id in aiMatchById || aiSuccess.matchedJobs.isEmpty()) &&
                                matchesCategory && matchesCountry && matchesWorkplace && matchesEmp && matchesExp && matchesEdu && matchesSalary && matchesVerified
                        } else {
                            val q = filters.query.trim().lowercase()
                            val matchesQuery = q.isBlank() ||
                                job.title.lowercase().contains(q) ||
                                job.companyName.lowercase().contains(q) ||
                                job.city.lowercase().contains(q) ||
                                job.country.lowercase().contains(q) ||
                                job.category.lowercase().contains(q) ||
                                job.requiredSkills.any { it.lowercase().contains(q) }
                            matchesQuery && matchesCategory && matchesCountry && matchesWorkplace && matchesEmp && matchesExp && matchesEdu && matchesSalary && matchesVerified
                        }
                    }
                    if (aiSuccess != null && aiMatchById.isNotEmpty()) {
                        base.sortedByDescending { aiMatchById[it.id]?.relevanceScore ?: 0 }
                    } else {
                        base
                    }
                }
                val paged = filtered.take(filters.pageLimit)
                val verifiedTotal = remember(jobsState.data) { jobsState.data.count { it.companyVerified } }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Showing ${paged.size} of ${filtered.size} active vacancies · $verifiedTotal verified",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.WorkOutline,
                                title = "No matching jobs found",
                                message = "Adjust your filters or load clearly labeled sample opportunities to explore."
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onUpdateFilters { JobSearchFilters() } }) {
                                        Text("Reset Filters")
                                    }
                                    if (jobsState.data.isEmpty()) {
                                        Button(onClick = onLoadSampleData, enabled = !isBusy) {
                                            Text("Load Sample Data")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(paged, key = { it.id }) { job ->
                            val isSaved = job.id in savedIds
                            WorkBridgeCard(
                                onClick = { selectedJob = job },
                                modifier = Modifier.testTag("job_card_${job.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = job.companyName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = job.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        IconButton(onClick = { onToggleSave(job, isSaved) }) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                                contentDescription = if (isSaved) "Remove bookmark" else "Save job",
                                                tint = if (isSaved) TealAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        VerificationBadge(verified = job.companyVerified)
                                        if (job.sampleListing) SampleDataBadge()
                                    }

                                    Text(
                                        text = "${job.locationDisplay()} · ${job.employmentType} · ${job.experienceLevel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = job.formattedSalary(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TealAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val aiRank = aiMatchById[job.id]
                                    if (aiRank != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = MaterialTheme.shapes.extraSmall
                                        ) {
                                            Text(
                                                text = "AI Match ${aiRank.relevanceScore}% · ${aiRank.matchReason}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    SkillChipsWrap(job.requiredSkills, maxShow = 5)
                                }
                            }
                        }

                        if (paged.size < filtered.size) {
                            item {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Load More Opportunities")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        var cat by remember { mutableStateOf(filters.category) }
        var country by remember { mutableStateOf(filters.country) }
        var emp by remember { mutableStateOf(filters.employmentType) }
        var exp by remember { mutableStateOf(filters.experienceLevel) }
        var edu by remember { mutableStateOf(filters.educationLevel) }
        var minSal by remember { mutableStateOf(if (filters.minSalary > 0L) filters.minSalary.toString() else "") }

        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Global Job Filters") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DropdownSelector(
                        label = "Job Category",
                        options = listOf("All") + categories,
                        selected = cat,
                        onSelected = { cat = it }
                    )
                    DropdownSelector(
                        label = "Country",
                        options = listOf("All") + WorkBridgeCatalog.countries,
                        selected = country,
                        onSelected = { country = it }
                    )
                    DropdownSelector(
                        label = "Employment Type",
                        options = listOf("All") + WorkBridgeCatalog.employmentTypes,
                        selected = emp,
                        onSelected = { emp = it }
                    )
                    DropdownSelector(
                        label = "Experience Level",
                        options = listOf("All") + WorkBridgeCatalog.experienceLevels,
                        selected = exp,
                        onSelected = { exp = it }
                    )
                    DropdownSelector(
                        label = "Education Level",
                        options = listOf("All") + WorkBridgeCatalog.educationLevels,
                        selected = edu,
                        onSelected = { edu = it }
                    )
                    OutlinedTextField(
                        value = minSal,
                        onValueChange = { minSal = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Minimum Salary") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateFilters {
                        it.copy(
                            category = cat,
                            country = country,
                            employmentType = emp,
                            experienceLevel = exp,
                            educationLevel = edu,
                            minSalary = minSal.toLongOrNull() ?: 0L
                        )
                    }
                    showFilterDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onUpdateFilters { JobSearchFilters() }
                    onClearAiSearch()
                    showFilterDialog = false
                }) { Text("Reset") }
            }
        )
    }

    if (showUploadJobDialog) {
        QuickUploadJobDialog(
            aiJobDraftState = aiJobDraftState,
            categories = categories,
            isBusy = isBusy,
            onParseJobWithAi = onParseJobWithAi,
            onClearAiDraft = onClearAiJobDraft,
            onUploadJob = { companyName, job ->
                onQuickUploadJob(companyName, job) {
                    onClearAiJobDraft()
                    showUploadJobDialog = false
                }
            },
            onDismiss = {
                onClearAiJobDraft()
                showUploadJobDialog = false
            }
        )
    }
}

@Composable
private fun QuickUploadJobDialog(
    aiJobDraftState: UiState<ParsedJobDraft>?,
    categories: List<String>,
    isBusy: Boolean,
    onParseJobWithAi: (String) -> Unit,
    onClearAiDraft: () -> Unit,
    onUploadJob: (String, JobListing) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var pasteRawText by remember { mutableStateOf("") }
    var companyName by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: WorkBridgeCatalog.jobCategories.first()) }
    var country by remember { mutableStateOf("Global / Remote") }
    var city by remember { mutableStateOf("Remote") }
    var workplace by remember { mutableStateOf(WorkplaceType.REMOTE.name) }
    var empType by remember { mutableStateOf(WorkBridgeCatalog.employmentTypes.first()) }
    var expLevel by remember { mutableStateOf(WorkBridgeCatalog.experienceLevels[2]) }
    var currency by remember { mutableStateOf("USD") }
    var salMin by remember { mutableStateOf("") }
    var salMax by remember { mutableStateOf("") }
    var skillsRaw by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    LaunchedEffect(aiJobDraftState) {
        if (aiJobDraftState is UiState.Success) {
            val d = aiJobDraftState.data
            title = d.title
            if (d.companyName.isNotBlank()) companyName = d.companyName
            if (d.category in WorkBridgeCatalog.jobCategories) category = d.category
            if (d.country.isNotBlank()) country = d.country
            if (d.city.isNotBlank()) city = d.city
            workplace = WorkplaceType.safeFrom(d.workplaceType).name
            if (d.employmentType in WorkBridgeCatalog.employmentTypes) empType = d.employmentType
            if (d.experienceLevel in WorkBridgeCatalog.experienceLevels) expLevel = d.experienceLevel
            if (d.currency in WorkBridgeCatalog.currencies) currency = d.currency
            if (d.salaryMin > 0L) salMin = d.salaryMin.toString()
            if (d.salaryMax > 0L) salMax = d.salaryMax.toString()
            skillsRaw = d.skills.joinToString(", ")
            desc = d.description
        }
    }

    val jobFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }?.trim().orEmpty()
            } catch (_: Exception) {
                ""
            }
            if (text.isNotBlank()) {
                pasteRawText = text.take(3500)
                onParseJobWithAi(pasteRawText)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Upload & Publish Job") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Import a job file or paste a description for Gemini AI to auto-fill, or enter fields directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { jobFilePicker.launch(arrayOf("text/plain", "text/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import File")
                    }
                    FilledTonalButton(
                        onClick = { onParseJobWithAi(pasteRawText) },
                        enabled = pasteRawText.trim().length >= 15,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI Auto-Fill")
                    }
                }
                OutlinedTextField(
                    value = pasteRawText,
                    onValueChange = { pasteRawText = it },
                    label = { Text("Optional: Paste job description for AI") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                when (aiJobDraftState) {
                    is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Extracting job fields with Gemini AI...", style = MaterialTheme.typography.bodySmall)
                    }
                    is UiState.Error -> ErrorBannerCard(aiJobDraftState.message)
                    is UiState.Success -> Text("AI filled job fields below! Review and publish.", style = MaterialTheme.typography.labelSmall, color = TealAccent)
                    null -> Unit
                }

                HorizontalDivider()
                OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text("Company / Organization Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DropdownSelector("Category", categories, category, { category = it })
                DropdownSelector("Workplace", WorkplaceType.entries.map { it.name }, workplace, { workplace = it })
                DropdownSelector("Employment Type", WorkBridgeCatalog.employmentTypes, empType, { empType = it })
                DropdownSelector("Experience", WorkBridgeCatalog.experienceLevels, expLevel, { expLevel = it })
                DropdownSelector("Country", WorkBridgeCatalog.countries, country, { country = it })
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = salMin, onValueChange = { salMin = it.filter { c -> c.isDigit() } }, label = { Text("Min Salary") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = salMax, onValueChange = { salMax = it.filter { c -> c.isDigit() } }, label = { Text("Max Salary") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                DropdownSelector("Currency", WorkBridgeCatalog.currencies, currency, { currency = it })
                OutlinedTextField(value = skillsRaw, onValueChange = { skillsRaw = it }, label = { Text("Required Skills (comma separated)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Job Description (min 10 chars)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onUploadJob(
                        companyName,
                        JobListing(
                            companyName = companyName,
                            title = title,
                            category = category,
                            country = country,
                            city = city,
                            workplaceType = workplace,
                            employmentType = empType,
                            experienceLevel = expLevel,
                            salaryMin = salMin.toLongOrNull() ?: 0L,
                            salaryMax = salMax.toLongOrNull() ?: 0L,
                            currency = currency,
                            description = desc,
                            requiredSkills = skillsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            applicationDeadline = "2027-08-30"
                        )
                    )
                },
                enabled = !isBusy && companyName.trim().length >= 2 && title.trim().length >= 2 && desc.trim().length >= 10,
                modifier = Modifier.testTag("confirm_quick_upload_job_btn")
            ) {
                Text("Upload Job")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onClearAiDraft()
                onDismiss()
            }) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JobDetailView(
    job: JobListing,
    isSaved: Boolean,
    resumes: List<Resume>,
    jobMatchState: UiState<JobMatchAnalysis>?,
    scamRiskState: UiState<ScamRiskAssessment>?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onApply: (String, String, () -> Unit) -> Unit,
    onAnalyzeMatch: () -> Unit,
    onCheckScamRisk: () -> Unit,
    onReport: (String, String, String) -> Unit,
    onMessageEmployer: (String) -> Unit
) {
    var showApplyDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showMessageDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Vacancy Details", maxLines = 1) },
            windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to jobs")
                }
            },
            actions = {
                IconButton(onClick = onToggleSave) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Save job"
                    )
                }
                IconButton(onClick = { showReportDialog = true }) {
                    Icon(Icons.Filled.Flag, contentDescription = "Report job")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WorkBridgeCard {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VerificationBadge(verified = job.companyVerified)
                        if (job.sampleListing) SampleDataBadge()
                    }
                    Text(job.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${job.companyName} · ${job.category}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        "${job.locationDisplay()} · ${job.employmentType}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = job.formattedSalary(),
                        style = MaterialTheme.typography.titleMedium,
                        color = TealAccent
                    )
                    Text(
                        text = "Experience: ${job.experienceLevel} · Education: ${job.educationLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (job.applicationDeadline.isNotBlank()) {
                        Text(
                            text = "Deadline: ${job.applicationDeadline} · Method: ${job.applicationMethod}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            ScamProtectionBanner(verified = job.companyVerified, scamFlag = job.scamRiskFlag)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showApplyDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("apply_job_button")
                ) {
                    Text("Apply Now")
                }
                OutlinedButton(
                    onClick = { showMessageDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Message")
                }
            }

            // AI Job Match & Scam Risk Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onAnalyzeMatch,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Skill Match")
                }
                FilledTonalButton(
                    onClick = onCheckScamRisk,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Scam Check")
                }
            }

            if (jobMatchState != null) {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("AI Skill Match & Requirements", style = MaterialTheme.typography.titleMedium)
                        when (jobMatchState) {
                            is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            is UiState.Error -> ErrorBannerCard(jobMatchState.message)
                            is UiState.Success -> {
                                val a = jobMatchState.data
                                Text(
                                    "Match Score: ${a.matchScore}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TealAccent
                                )
                                Text(a.requirementSummary, style = MaterialTheme.typography.bodySmall)
                                if (a.strengths.isNotEmpty()) {
                                    Text("Strengths: ${a.strengths.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (a.skillGaps.isNotEmpty()) {
                                    Text("Gaps to strengthen: ${a.skillGaps.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (a.applicationTips.isNotEmpty()) {
                                    Text("Tips: ${a.applicationTips.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            if (scamRiskState != null) {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("AI Trust & Risk Assessment", style = MaterialTheme.typography.titleMedium)
                        when (scamRiskState) {
                            is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            is UiState.Error -> ErrorBannerCard(scamRiskState.message)
                            is UiState.Success -> {
                                val r = scamRiskState.data
                                Text("Risk Tier: ${r.riskLevel} (Human review required before removal)", style = MaterialTheme.typography.labelLarge)
                                Text(r.advice, style = MaterialTheme.typography.bodySmall)
                                if (r.redFlags.isNotEmpty()) {
                                    Text("Signals: ${r.redFlags.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            WorkBridgeCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("About the Role", style = MaterialTheme.typography.titleMedium)
                    Text(job.description, style = MaterialTheme.typography.bodyMedium)
                    if (job.responsibilities.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Responsibilities", style = MaterialTheme.typography.titleSmall)
                        job.responsibilities.forEach { item ->
                            Text("• $item", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (job.qualifications.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Qualifications", style = MaterialTheme.typography.titleSmall)
                        job.qualifications.forEach { item ->
                            Text("• $item", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (job.requiredSkills.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Required Skills", style = MaterialTheme.typography.titleSmall)
                        SkillChipsWrap(job.requiredSkills, maxShow = 15)
                    }
                }
            }
        }
    }

    if (showApplyDialog) {
        var coverLetter by remember { mutableStateOf("") }
        var selectedResumeId by remember { mutableStateOf(resumes.firstOrNull()?.id ?: "") }
        val selectedTitle = resumes.firstOrNull { it.id == selectedResumeId }?.title ?: "No saved CV (profile only)"

        AlertDialog(
            onDismissRequest = { showApplyDialog = false },
            title = { Text("Apply to ${job.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (resumes.isNotEmpty()) {
                        DropdownSelector(
                            label = "Attach CV Version",
                            options = resumes.map { it.title },
                            selected = selectedTitle,
                            onSelected = { title ->
                                selectedResumeId = resumes.firstOrNull { it.title == title }?.id ?: ""
                            }
                        )
                    } else {
                        Text(
                            "Tip: Create a CV in the CV Builder to attach it to applications.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedTextField(
                        value = coverLetter,
                        onValueChange = { coverLetter = it },
                        label = { Text("Cover Letter / Pitch") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onApply(selectedResumeId, coverLetter) { showApplyDialog = false } },
                    enabled = !isBusy
                ) { Text("Submit Application") }
            },
            dismissButton = {
                TextButton(onClick = { showApplyDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Requests recruitment fee") }
        var details by remember { mutableStateOf("") }
        val aiSummary = (scamRiskState as? UiState.Success)?.data?.let {
            "${it.riskLevel}: ${it.redFlags.joinToString(", ")}"
        } ?: ""

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Suspicious Listing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DropdownSelector(
                        label = "Reason",
                        options = listOf(
                            "Requests recruitment fee",
                            "Requests sensitive personal/bank info",
                            "Duplicate or spam listing",
                            "Misleading compensation or role",
                            "Other policy concern"
                        ),
                        selected = reason,
                        onSelected = { reason = it }
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Details for moderation team") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReport(reason, details, aiSummary)
                    showReportDialog = false
                }) { Text("Submit Report") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showMessageDialog) {
        var msg by remember { mutableStateOf("Hello, I am interested in ${job.title} at ${job.companyName}.") }
        AlertDialog(
            onDismissRequest = { showMessageDialog = false },
            title = { Text("Message ${job.companyName}") },
            text = {
                OutlinedTextField(
                    value = msg,
                    onValueChange = { msg = it },
                    label = { Text("Message") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMessageEmployer(msg)
                        showMessageDialog = false
                    },
                    enabled = msg.isNotBlank()
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { showMessageDialog = false }) { Text("Cancel") }
            }
        )
    }
}
