package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.ai.ScamRiskAssessment
import com.example.data.model.ApplicationStatus
import com.example.data.model.Company
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.SavedJob
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.data.model.WorkplaceType
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VerificationBadge
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.UiState

@Composable
fun ApplicationsScreen(
    profile: UserProfile?,
    myAppsState: UiState<List<JobApplication>>,
    employerAppsState: UiState<List<JobApplication>>,
    savedJobsState: UiState<List<SavedJob>>,
    onWithdrawApplication: (JobApplication) -> Unit,
    onUpdateApplicationStatus: (JobApplication, ApplicationStatus, String?, String?) -> Unit,
    onRemoveSavedJob: (SavedJob) -> Unit,
    onMessageUser: (String, String, String, String) -> Unit,
    onOpenEmployerHub: () -> Unit
) {
    val isEmployer = profile?.roleEnum() == UserRole.EMPLOYER || profile?.roleEnum() == UserRole.RECRUITER
    var selectedTab by remember { mutableIntStateOf(if (isEmployer) 2 else 0) }
    var employerStatusFilter by remember { mutableStateOf("ALL") }
    var interviewTarget by remember { mutableStateOf<JobApplication?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Applied") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Saved") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Hiring") })
        }

        when (selectedTab) {
            0 -> {
                when (myAppsState) {
                    is UiState.Loading -> CenterSpinner()
                    is UiState.Error -> PaddingError(myAppsState.message)
                    is UiState.Success -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (myAppsState.data.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Send,
                                        title = "No applications yet",
                                        message = "Apply to jobs in Find Jobs to track status updates from Submitted to Interview and Offer."
                                    )
                                }
                            } else {
                                items(myAppsState.data, key = { it.id }) { app ->
                                    val st = app.statusEnum()
                                    val colors = applicationStatusColors(st)
                                    WorkBridgeCard {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(app.jobTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                                StatusPill(st.label, colors.first, colors.second)
                                            }
                                            Text(app.companyName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                            if (app.interviewNote.isNotBlank()) {
                                                Text("Interview Note: ${app.interviewNote}", style = MaterialTheme.typography.bodySmall, color = TealAccent)
                                            }
                                            if (app.coverLetter.isNotBlank()) {
                                                Text(app.coverLetter, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                                            }
                                            if (!st.isTerminal()) {
                                                OutlinedButton(onClick = { onWithdrawApplication(app) }) {
                                                    Text("Withdraw Application")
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
            1 -> {
                when (savedJobsState) {
                    is UiState.Loading -> CenterSpinner()
                    is UiState.Error -> PaddingError(savedJobsState.message)
                    is UiState.Success -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (savedJobsState.data.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Bookmark,
                                        title = "No saved jobs",
                                        message = "Bookmark vacancies while browsing Find Jobs to revisit them anytime."
                                    )
                                }
                            } else {
                                items(savedJobsState.data, key = { it.id }) { saved ->
                                    WorkBridgeCard {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(saved.jobTitle, style = MaterialTheme.typography.titleMedium)
                                                Text(saved.companyName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                                Text("${saved.location} · ${saved.salarySummary}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            IconButton(onClick = { onRemoveSavedJob(saved) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove saved job")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Applicant Pipeline", style = MaterialTheme.typography.titleMedium)
                        FilledTonalButton(onClick = onOpenEmployerHub) {
                            Icon(Icons.Filled.BusinessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Employer Hub")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (listOf("ALL") + ApplicationStatus.entries.map { it.name }).forEach { st ->
                            FilterChip(
                                selected = employerStatusFilter == st,
                                onClick = { employerStatusFilter = st },
                                label = { Text(if (st == "ALL") "All" else ApplicationStatus.safeFrom(st).label) }
                            )
                        }
                    }
                    when (employerAppsState) {
                        is UiState.Loading -> CenterSpinner()
                        is UiState.Error -> PaddingError(employerAppsState.message)
                        is UiState.Success -> {
                            val filtered = employerAppsState.data.filter {
                                employerStatusFilter == "ALL" || it.status == employerStatusFilter
                            }
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (filtered.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Filled.BusinessCenter,
                                            title = "No candidate applications yet",
                                            message = "Register a company and publish vacancies in Employer Hub to review applicants."
                                        ) {
                                            Button(onClick = onOpenEmployerHub) { Text("Open Employer Hub") }
                                        }
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { app ->
                                        val st = app.statusEnum()
                                        val colors = applicationStatusColors(st)
                                        WorkBridgeCard {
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
                                                        Text(app.applicantName, style = MaterialTheme.typography.titleMedium)
                                                        Text("For: ${app.jobTitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                                    }
                                                    StatusPill(st.label, colors.first, colors.second)
                                                }
                                                if (app.coverLetter.isNotBlank()) {
                                                    Text(app.coverLetter, style = MaterialTheme.typography.bodySmall)
                                                }
                                                if (!st.isTerminal()) {
                                                    Row(
                                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        FilledTonalButton(onClick = {
                                                            onUpdateApplicationStatus(app, ApplicationStatus.SHORTLISTED, null, null)
                                                        }) { Text("Shortlist") }
                                                        Button(onClick = { interviewTarget = app }) { Text("Invite Interview") }
                                                        FilledTonalButton(onClick = {
                                                            onUpdateApplicationStatus(app, ApplicationStatus.ACCEPTED, null, null)
                                                        }) { Text("Accept") }
                                                        OutlinedButton(onClick = {
                                                            onUpdateApplicationStatus(app, ApplicationStatus.REJECTED, null, null)
                                                        }) { Text("Reject") }
                                                        IconButton(onClick = {
                                                            onMessageUser(
                                                                app.applicantId,
                                                                app.applicantName,
                                                                app.jobTitle,
                                                                "Hi ${app.applicantName}, regarding your application for ${app.jobTitle}:"
                                                            )
                                                        }) {
                                                            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = "Message applicant")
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
                }
            }
        }
    }

    interviewTarget?.let { app ->
        var note by remember { mutableStateOf("We would love to invite you for a 30-minute video interview this week.") }
        AlertDialog(
            onDismissRequest = { interviewTarget = null },
            title = { Text("Send Interview Invitation") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Schedule & Interview Link / Instructions") },
                    minLines = 3
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateApplicationStatus(app, ApplicationStatus.INTERVIEW, null, note)
                    interviewTarget = null
                }) { Text("Send Invitation") }
            },
            dismissButton = {
                TextButton(onClick = { interviewTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployerHubScreen(
    profile: UserProfile?,
    myCompaniesState: UiState<List<Company>>,
    myJobsState: UiState<List<JobListing>>,
    employerAppsState: UiState<List<JobApplication>>,
    scamRiskState: UiState<ScamRiskAssessment>?,
    categories: List<String> = WorkBridgeCatalog.jobCategories,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateCompany: (Company, () -> Unit) -> Unit,
    onPublishJob: (JobListing, () -> Unit) -> Unit,
    onUpdateJobStatus: (String, String) -> Unit,
    onDeleteJob: (String) -> Unit,
    onCheckJobScam: (String, String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showCreateCompany by remember { mutableStateOf(false) }
    var showCreateJob by remember { mutableStateOf(false) }

    val companies = (myCompaniesState as? UiState.Success)?.data ?: emptyList()
    val jobs = (myJobsState as? UiState.Success)?.data ?: emptyList()
    val apps = (employerAppsState as? UiState.Success)?.data ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Employer & Company Hub") },
            windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Recruitment Analytics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile("Companies", companies.size.toString(), Icons.Filled.BusinessCenter, ElectricBlue, Modifier.weight(1f))
                    StatTile("Vacancies", jobs.size.toString(), Icons.Filled.PostAdd, TealAccent, Modifier.weight(1f))
                    StatTile("Applicants", apps.size.toString(), Icons.Filled.EventAvailable, SuccessGreen, Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = { showCreateCompany = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("register_company_btn")
                    ) {
                        Icon(Icons.Filled.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Register Company")
                    }
                    Button(
                        onClick = { showCreateJob = true },
                        enabled = companies.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("publish_job_btn")
                    ) {
                        Icon(Icons.Filled.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Post Job")
                    }
                }
            }

            item { Text("Your Registered Companies", style = MaterialTheme.typography.titleMedium) }
            if (companies.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.AddBusiness,
                        title = "No companies registered",
                        message = "Register your organization first to publish verified or pending job vacancies."
                    )
                }
            } else {
                items(companies, key = { it.id }) { comp ->
                    WorkBridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(comp.name, style = MaterialTheme.typography.titleMedium)
                                VerificationBadge(verified = comp.verificationStatus == "VERIFIED")
                            }
                            Text("${comp.industry} · ${comp.city}, ${comp.country}", style = MaterialTheme.typography.bodySmall)
                            Text("Verification status: ${comp.verificationStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { Text("Your Published Vacancies", style = MaterialTheme.typography.titleMedium) }
            items(jobs, key = { it.id }) { job ->
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(job.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(job.status, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text("${job.companyName} · ${job.formattedSalary()}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateJobStatus(job.id, if (job.status == "ACTIVE") "PAUSED" else "ACTIVE")
                                }
                            ) {
                                Text(if (job.status == "ACTIVE") "Pause" else "Activate")
                            }
                            TextButton(onClick = { onDeleteJob(job.id) }) {
                                Text("Delete", color = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCompany) {
        var name by remember { mutableStateOf("") }
        var industry by remember { mutableStateOf(categories.firstOrNull() ?: WorkBridgeCatalog.jobCategories.first()) }
        var country by remember { mutableStateOf(profile?.country ?: "Global / Remote") }
        var city by remember { mutableStateOf("") }
        var website by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var logoUriText by remember { mutableStateOf("") }

        val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                logoUriText = uri.toString().take(500)
            }
        }

        AlertDialog(
            onDismissRequest = { showCreateCompany = false },
            title = { Text("Register Company") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Company Name") }, singleLine = true)
                    DropdownSelector("Industry", categories, industry, { industry = it })
                    DropdownSelector("Country", WorkBridgeCatalog.countries, country, { country = it })
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true)
                    OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Official Website") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Company Description") }, minLines = 2)
                    OutlinedButton(onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(if (logoUriText.isBlank()) "Pick Company Logo (Photo Picker)" else "Logo Selected")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCompany(
                            Company(
                                name = name,
                                industry = industry,
                                country = country,
                                city = city,
                                website = website,
                                description = desc,
                                logoUrl = logoUriText
                            )
                        ) { showCreateCompany = false }
                    },
                    enabled = !isBusy && name.trim().length >= 2
                ) { Text("Register") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCompany = false }) { Text("Cancel") }
            }
        )
    }

    if (showCreateJob && companies.isNotEmpty()) {
        var selectedCompanyName by remember { mutableStateOf(companies.first().name) }
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(categories.firstOrNull() ?: WorkBridgeCatalog.jobCategories.first()) }
        var country by remember { mutableStateOf(profile?.country ?: "Global / Remote") }
        var city by remember { mutableStateOf("") }
        var workplace by remember { mutableStateOf(WorkplaceType.REMOTE.name) }
        var empType by remember { mutableStateOf(WorkBridgeCatalog.employmentTypes.first()) }
        var expLevel by remember { mutableStateOf(WorkBridgeCatalog.experienceLevels[2]) }
        var eduLevel by remember { mutableStateOf(WorkBridgeCatalog.educationLevels.first()) }
        var currency by remember { mutableStateOf(profile?.currency ?: "USD") }
        var salMin by remember { mutableStateOf("") }
        var salMax by remember { mutableStateOf("") }
        var skillsRaw by remember { mutableStateOf("") }
        var deadline by remember { mutableStateOf("2027-06-30") }
        var desc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateJob = false },
            title = { Text("Publish Global Vacancy") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DropdownSelector("Company", companies.map { it.name }, selectedCompanyName, { selectedCompanyName = it })
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job Title") }, singleLine = true)
                    DropdownSelector("Category", categories, category, { category = it })
                    DropdownSelector("Workplace", WorkplaceType.entries.map { it.name }, workplace, { workplace = it })
                    DropdownSelector("Employment Type", WorkBridgeCatalog.employmentTypes, empType, { empType = it })
                    DropdownSelector("Experience", WorkBridgeCatalog.experienceLevels, expLevel, { expLevel = it })
                    DropdownSelector("Education", WorkBridgeCatalog.educationLevels, eduLevel, { eduLevel = it })
                    DropdownSelector("Country", WorkBridgeCatalog.countries, country, { country = it })
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = salMin, onValueChange = { salMin = it.filter { c -> c.isDigit() } }, label = { Text("Min Salary") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = salMax, onValueChange = { salMax = it.filter { c -> c.isDigit() } }, label = { Text("Max Salary") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    DropdownSelector("Currency", WorkBridgeCatalog.currencies, currency, { currency = it })
                    OutlinedTextField(value = skillsRaw, onValueChange = { skillsRaw = it }, label = { Text("Required Skills (comma separated)") })
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Application Deadline") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (min 10 chars)") }, minLines = 3)

                    FilledTonalButton(
                        onClick = { onCheckJobScam(title, selectedCompanyName, desc) },
                        enabled = desc.length >= 10
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run AI Compliance Check")
                    }
                    if (scamRiskState is UiState.Success) {
                        Text(
                            "Risk Tier: ${scamRiskState.data.riskLevel} · ${scamRiskState.data.advice}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val comp = companies.firstOrNull { it.name == selectedCompanyName } ?: companies.first()
                        val risk = (scamRiskState as? UiState.Success)?.data
                        onPublishJob(
                            JobListing(
                                companyId = comp.id,
                                companyName = comp.name,
                                companyVerified = comp.verificationStatus == "VERIFIED",
                                title = title,
                                category = category,
                                country = country,
                                city = city,
                                workplaceType = workplace,
                                employmentType = empType,
                                experienceLevel = expLevel,
                                educationLevel = eduLevel,
                                salaryMin = salMin.toLongOrNull() ?: 0L,
                                salaryMax = salMax.toLongOrNull() ?: 0L,
                                currency = currency,
                                description = desc,
                                requiredSkills = skillsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                applicationDeadline = deadline,
                                scamRiskFlag = risk?.suspicious ?: false,
                                scamRiskNote = risk?.redFlags?.joinToString("; ").orEmpty()
                            )
                        ) { showCreateJob = false }
                    },
                    enabled = !isBusy && title.trim().length >= 2 && desc.trim().length >= 10
                ) { Text("Publish Job") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateJob = false }) { Text("Cancel") }
            }
        )
    }
}

private fun applicationStatusColors(status: ApplicationStatus): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> {
    return when (status) {
        ApplicationStatus.ACCEPTED -> SuccessGreenContainer to SuccessGreen
        ApplicationStatus.INTERVIEW, ApplicationStatus.SHORTLISTED -> WarningAmberContainer to WarningAmber
        ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN -> DangerRedContainer to DangerRed
        else -> androidx.compose.ui.graphics.Color(0xFFDBEAFE) to ElectricBlue
    }
}

@Composable
private fun CenterSpinner() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) { CircularProgressIndicator() }
}

@Composable
private fun PaddingError(msg: String) {
    Column(modifier = Modifier.padding(16.dp)) { ErrorBannerCard(msg) }
}
