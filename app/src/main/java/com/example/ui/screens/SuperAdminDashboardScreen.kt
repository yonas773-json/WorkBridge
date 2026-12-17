package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAssignment
import com.example.data.model.AuditLogEntry
import com.example.data.model.Company
import com.example.data.model.FreelanceProject
import com.example.data.model.FreelancerProfile
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.PlatformConfig
import com.example.data.model.ReportItem
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.data.model.WorkplaceType
import com.example.ui.components.DropdownSelector
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.UiState

private enum class AdminSection(val label: String) {
    OVERVIEW("Overview"),
    USERS_TALENT("Users & Talent"),
    COMPANIES_JOBS("Companies & Jobs"),
    REPORTS("Reports"),
    ADMINS("Admins & RBAC"),
    PLATFORM_AI("Platform & AI"),
    AUDIT_LOGS("Audit Logs")
}

private data class PendingConfirmAction(
    val title: String,
    val message: String,
    val actionLabel: String,
    val destructive: Boolean,
    val onConfirm: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminDashboardScreen(
    staffRole: UserRole,
    currentUserId: String,
    usersState: UiState<List<UserProfile>>,
    companiesState: UiState<List<Company>>,
    jobsState: UiState<List<JobListing>>,
    reportsState: UiState<List<ReportItem>>,
    applicationsState: UiState<List<JobApplication>>,
    freelanceProjectsState: UiState<List<FreelanceProject>>,
    freelancersState: UiState<List<FreelancerProfile>>,
    adminAssignmentsState: UiState<List<AdminAssignment>>,
    auditLogsState: UiState<List<AuditLogEntry>>,
    platformConfig: PlatformConfig,
    isBusy: Boolean,
    onBack: () -> Unit,
    onVerifyCompany: (String, String, String) -> Unit,
    onUpdateCompanyStatus: (Company, String) -> Unit,
    onModerateJob: (JobListing, String, Boolean?, String?) -> Unit,
    onEditJob: (JobListing, () -> Unit) -> Unit,
    onDeleteJob: (JobListing) -> Unit,
    onResolveReport: (String, String, String) -> Unit,
    onUpdateUserStatus: (UserProfile, String) -> Unit,
    onAssignUserRole: (UserProfile, UserRole) -> Unit,
    onUpdateAdminStatus: (AdminAssignment, UserRole, String) -> Unit,
    onRevokeAdmin: (AdminAssignment) -> Unit,
    onModerateFreelanceProject: (FreelanceProject, String) -> Unit,
    onModerateFreelancer: (FreelancerProfile, String) -> Unit,
    onSavePlatformConfig: (PlatformConfig) -> Unit
) {
    BackHandler(onBack = onBack)

    val sections = remember(staffRole) {
        buildList {
            add(AdminSection.OVERVIEW)
            if (staffRole.canManageUsers()) add(AdminSection.USERS_TALENT)
            if (staffRole.canModerateContent()) add(AdminSection.COMPANIES_JOBS)
            if (staffRole.canModerateContent()) add(AdminSection.REPORTS)
            if (staffRole.canManageAdmins()) add(AdminSection.ADMINS)
            if (staffRole.canManageSystemConfig()) add(AdminSection.PLATFORM_AI)
            if (staffRole.canViewAuditLogs()) add(AdminSection.AUDIT_LOGS)
        }
    }

    var activeSection by remember(staffRole) { mutableStateOf(AdminSection.OVERVIEW) }
    var pendingConfirm by remember { mutableStateOf<PendingConfirmAction?>(null) }
    var editingJob by remember { mutableStateOf<JobListing?>(null) }

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val companies = (companiesState as? UiState.Success)?.data ?: emptyList()
    val jobs = (jobsState as? UiState.Success)?.data ?: emptyList()
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()
    val apps = (applicationsState as? UiState.Success)?.data ?: emptyList()
    val projects = (freelanceProjectsState as? UiState.Success)?.data ?: emptyList()
    val freelancers = (freelancersState as? UiState.Success)?.data ?: emptyList()

    val requestConfirm: (String, String, String, Boolean, () -> Unit) -> Unit = { t, m, l, d, cb ->
        pendingConfirm = PendingConfirmAction(t, m, l, d, cb)
    }

    val topTitle = when (staffRole) {
        UserRole.SUPER_ADMIN -> "Super Admin Console"
        UserRole.ADMIN -> "Administrator Dashboard"
        UserRole.MODERATOR -> "Moderation Queue"
        else -> "Admin Console"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(topTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    StatusPill(
                        label = staffRole.name,
                        containerColor = if (staffRole.isSuperAdmin()) DeepNavy else ElectricBlue,
                        contentColor = Color.White
                    )
                }
            },
            windowInsets = WindowInsets(0),
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sections.forEach { sec ->
                FilterChip(
                    selected = activeSection == sec,
                    onClick = { activeSection = sec },
                    label = { Text(sec.label) },
                    modifier = Modifier.testTag("admin_tab_${sec.name}")
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSection) {
                AdminSection.OVERVIEW -> AdminOverviewTab(
                    staffRole = staffRole,
                    users = users,
                    companies = companies,
                    jobs = jobs,
                    reports = reports,
                    apps = apps,
                    freelancers = freelancers,
                    onJumpTo = { sec -> if (sec in sections) activeSection = sec }
                )
                AdminSection.USERS_TALENT -> AdminUsersAndTalentTab(
                    staffRole = staffRole,
                    currentUserId = currentUserId,
                    usersState = usersState,
                    freelancers = freelancers,
                    freelanceProjects = projects,
                    isBusy = isBusy,
                    onRequestConfirm = requestConfirm,
                    onUpdateUserStatus = onUpdateUserStatus,
                    onModerateFreelancer = onModerateFreelancer,
                    onModerateFreelanceProject = onModerateFreelanceProject
                )
                AdminSection.COMPANIES_JOBS -> AdminCompaniesAndJobsTab(
                    staffRole = staffRole,
                    companies = companies,
                    jobs = jobs,
                    isBusy = isBusy,
                    onRequestConfirm = requestConfirm,
                    onVerifyCompany = { comp, status -> onVerifyCompany(comp.id, status, comp.name) },
                    onUpdateCompanyStatus = onUpdateCompanyStatus,
                    onModerateJob = onModerateJob,
                    onOpenEditJob = { editingJob = it },
                    onDeleteJob = onDeleteJob
                )
                AdminSection.REPORTS -> AdminReportsTab(
                    reportsState = reportsState,
                    jobs = jobs,
                    isBusy = isBusy,
                    onFlagJob = onModerateJob,
                    onResolveReport = onResolveReport
                )
                AdminSection.ADMINS -> SuperAdminRolesTab(
                    currentUserId = currentUserId,
                    adminsState = adminAssignmentsState,
                    users = users,
                    isBusy = isBusy,
                    onRequestConfirm = requestConfirm,
                    onUpdateAdminStatus = onUpdateAdminStatus,
                    onRevokeAdmin = onRevokeAdmin,
                    onAssignUserRole = onAssignUserRole
                )
                AdminSection.PLATFORM_AI -> SuperAdminPlatformConfigTab(
                    config = platformConfig,
                    isBusy = isBusy,
                    onRequestConfirm = requestConfirm,
                    onSaveConfig = onSavePlatformConfig
                )
                AdminSection.AUDIT_LOGS -> SuperAdminAuditLogsTab(
                    auditLogsState = auditLogsState
                )
            }
        }
    }

    pendingConfirm?.let { confirm ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = { Text(confirm.title) },
            text = { Text(confirm.message) },
            confirmButton = {
                Button(
                    colors = if (confirm.destructive) {
                        ButtonDefaults.buttonColors(containerColor = DangerRed)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    onClick = {
                        confirm.onConfirm()
                        pendingConfirm = null
                    },
                    modifier = Modifier.testTag("confirm_destructive_admin_btn")
                ) { Text(confirm.actionLabel) }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { Text("Cancel") }
            }
        )
    }

    editingJob?.let { target ->
        AdminEditJobDialog(
            job = target,
            categories = WorkBridgeCatalog.effectiveJobCategories(platformConfig),
            isBusy = isBusy,
            onSave = { updated -> onEditJob(updated) { editingJob = null } },
            onDismiss = { editingJob = null }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    staffRole: UserRole,
    users: List<UserProfile>,
    companies: List<Company>,
    jobs: List<JobListing>,
    reports: List<ReportItem>,
    apps: List<JobApplication>,
    freelancers: List<FreelancerProfile>,
    onJumpTo: (AdminSection) -> Unit
) {
    val activeUsers = users.count { !it.isSuspended() }
    val suspendedUsers = users.count { it.isSuspended() }
    val employersCount = users.count { it.roleEnum() == UserRole.EMPLOYER || it.roleEnum() == UserRole.RECRUITER }
    val verifiedCompanies = companies.count { it.verificationStatus == "VERIFIED" }
    val pendingCompanies = companies.count { it.verificationStatus == "PENDING" }
    val pendingJobs = jobs.count { it.status == "PENDING_APPROVAL" }
    val openReports = reports.count { it.status == "OPEN" }

    val ecosystemBars = remember(users, companies, jobs, apps, freelancers) {
        listOf(
            ChartBarMetric("Users", users.size.coerceAtLeast(0), ElectricBlue),
            ChartBarMetric("Employers", employersCount, DeepNavy),
            ChartBarMetric("Freelancers", freelancers.size, TealAccent),
            ChartBarMetric("Companies", companies.size, SuccessGreen),
            ChartBarMetric("Jobs", jobs.size, WarningAmber),
            ChartBarMetric("Apps", apps.size, Color(0xFF7C3AED))
        )
    }

    val categoryBars = remember(jobs) {
        val grouped = jobs.groupingBy { it.category.ifBlank { "Other" } }.eachCount()
            .entries.sortedByDescending { it.value }.take(5)
        val palette = listOf(ElectricBlue, TealAccent, SuccessGreen, WarningAmber, DeepNavy)
        grouped.mapIndexed { idx, (cat, count) ->
            ChartBarMetric(cat.take(12), count, palette[idx % palette.size])
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Platform Health & KPIs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (staffRole.canManageUsers()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Total Users", users.size.toString(), Icons.Filled.People, ElectricBlue, Modifier.weight(1f)) {
                        onJumpTo(AdminSection.USERS_TALENT)
                    }
                    StatTile("Active Users", activeUsers.toString(), Icons.Filled.CheckCircle, SuccessGreen, Modifier.weight(1f))
                    StatTile("Suspended", suspendedUsers.toString(), Icons.Filled.Block, DangerRed, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Employers", employersCount.toString(), Icons.Filled.BusinessCenter, DeepNavy, Modifier.weight(1f))
                    StatTile("Verified Co.", verifiedCompanies.toString(), Icons.Filled.VerifiedUser, TealAccent, Modifier.weight(1f)) {
                        onJumpTo(AdminSection.COMPANIES_JOBS)
                    }
                    StatTile("Freelancers", freelancers.size.toString(), Icons.Filled.Handyman, ElectricBlue, Modifier.weight(1f))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Total Jobs", jobs.size.toString(), Icons.Filled.WorkOutline, ElectricBlue, Modifier.weight(1f)) {
                    onJumpTo(AdminSection.COMPANIES_JOBS)
                }
                StatTile("Pending Jobs", pendingJobs.toString(), Icons.Filled.HourglassTop, WarningAmber, Modifier.weight(1f)) {
                    onJumpTo(AdminSection.COMPANIES_JOBS)
                }
                StatTile("Reported", openReports.toString(), Icons.Filled.ReportProblem, DangerRed, Modifier.weight(1f)) {
                    onJumpTo(AdminSection.REPORTS)
                }
            }
        }
        if (staffRole.canManageJobs()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Applications", apps.size.toString(), Icons.AutoMirrored.Filled.Assignment, TealAccent, Modifier.weight(1f))
                    StatTile("Pending Co.", pendingCompanies.toString(), Icons.Filled.BusinessCenter, WarningAmber, Modifier.weight(1f)) {
                        onJumpTo(AdminSection.COMPANIES_JOBS)
                    }
                    StatTile(
                        "Verify Rate",
                        if (companies.isEmpty()) "0%" else "${(verifiedCompanies * 100) / companies.size}%",
                        Icons.AutoMirrored.Filled.TrendingUp,
                        SuccessGreen,
                        Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            InteractiveAnalyticsChartCard(
                title = "Platform Growth & Ecosystem Analytics",
                subtitle = "Tap any bar to inspect live collection totals",
                bars = ecosystemBars
            )
        }
        if (categoryBars.isNotEmpty()) {
            item {
                InteractiveAnalyticsChartCard(
                    title = "Top Job Categories Breakdown",
                    subtitle = "Tap a category bar for active & pending counts",
                    bars = categoryBars
                )
            }
        }
    }
}

private data class ChartBarMetric(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
private fun InteractiveAnalyticsChartCard(
    title: String,
    subtitle: String,
    bars: List<ChartBarMetric>
) {
    var selectedIdx by remember(bars) { mutableIntStateOf(0) }
    val maxCount = (bars.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val selectedBar = bars.getOrNull(selectedIdx)

    WorkBridgeCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (selectedBar != null) {
                Surface(
                    color = selectedBar.color.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${selectedBar.label}: ${selectedBar.count} records",
                        style = MaterialTheme.typography.labelLarge,
                        color = selectedBar.color,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEachIndexed { index, bar ->
                    val ratio = bar.count.toFloat() / maxCount.toFloat()
                    val isSelected = index == selectedIdx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedIdx = index },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = bar.count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        Spacer(Modifier.height(4.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                        ) {
                            val barHeight = (size.height * ratio).coerceAtLeast(8f)
                            drawRoundRect(
                                color = if (isSelected) bar.color else bar.color.copy(alpha = 0.55f),
                                topLeft = Offset(x = size.width * 0.15f, y = size.height - barHeight),
                                size = Size(width = size.width * 0.7f, height = barHeight),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = bar.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEditJobDialog(
    job: JobListing,
    categories: List<String>,
    isBusy: Boolean,
    onSave: (JobListing) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(job.id) { mutableStateOf(job.title) }
    var category by remember(job.id) { mutableStateOf(job.category.ifBlank { categories.first() }) }
    var workplace by remember(job.id) { mutableStateOf(job.workplaceType) }
    var status by remember(job.id) { mutableStateOf(job.status) }
    var salMin by remember(job.id) { mutableStateOf(job.salaryMin.toString()) }
    var salMax by remember(job.id) { mutableStateOf(job.salaryMax.toString()) }
    var verified by remember(job.id) { mutableStateOf(job.companyVerified) }
    var desc by remember(job.id) { mutableStateOf(job.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Job Listing") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job Title") }, singleLine = true)
                DropdownSelector("Category", categories, category, { category = it })
                DropdownSelector("Workplace", WorkplaceType.entries.map { it.name }, workplace, { workplace = it })
                DropdownSelector("Listing Status", listOf("ACTIVE", "PENDING_APPROVAL", "PAUSED", "FLAGGED", "SUSPENDED", "REJECTED"), status, { status = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = salMin, onValueChange = { salMin = it.filter(Char::isDigit) }, label = { Text("Min Salary") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = salMax, onValueChange = { salMax = it.filter(Char::isDigit) }, label = { Text("Max Salary") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = verified, onCheckedChange = { verified = it })
                    Text("Verified Employer Badge", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 3)
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && title.trim().length >= 2 && desc.trim().length >= 10,
                onClick = {
                    onSave(
                        job.copy(
                            title = title.trim(),
                            category = category,
                            workplaceType = workplace,
                            status = status,
                            salaryMin = salMin.toLongOrNull() ?: 0L,
                            salaryMax = salMax.toLongOrNull() ?: 0L,
                            companyVerified = verified,
                            description = desc.trim()
                        )
                    )
                }
            ) { Text("Save Changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
