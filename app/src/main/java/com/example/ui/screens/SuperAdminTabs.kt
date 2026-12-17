package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Company
import com.example.data.model.FreelanceProject
import com.example.data.model.FreelancerProfile
import com.example.data.model.JobListing
import com.example.data.model.ReportItem
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VerificationBadge
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.UiState

internal fun maskSensitiveEmail(email: String, revealed: Boolean): String {
    if (email.isBlank()) return "No email on record"
    if (revealed) return email
    val at = email.indexOf('@')
    if (at <= 1) return "***"
    val domain = email.substring(at)
    return "${email.first()}***$domain"
}

@Composable
internal fun AdminUsersAndTalentTab(
    staffRole: UserRole,
    currentUserId: String,
    usersState: UiState<List<UserProfile>>,
    freelancers: List<FreelancerProfile>,
    freelanceProjects: List<FreelanceProject>,
    isBusy: Boolean,
    onRequestConfirm: (title: String, message: String, actionLabel: String, destructive: Boolean, onConfirm: () -> Unit) -> Unit,
    onUpdateUserStatus: (UserProfile, String) -> Unit,
    onModerateFreelancer: (FreelancerProfile, String) -> Unit,
    onModerateFreelanceProject: (FreelanceProject, String) -> Unit
) {
    var subMode by remember { mutableIntStateOf(0) } // 0 = Users, 1 = Freelancers, 2 = Projects
    var query by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    var revealPii by remember { mutableStateOf(false) }

    val users = (usersState as? UiState.Success)?.data ?: emptyList()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = subMode == 0, onClick = { subMode = 0 }, label = { Text("Users (${users.size})") })
                FilterChip(selected = subMode == 1, onClick = { subMode = 1 }, label = { Text("Freelancers (${freelancers.size})") })
                FilterChip(selected = subMode == 2, onClick = { subMode = 2 }, label = { Text("Projects (${freelanceProjects.size})") })
                if (staffRole.isSuperAdmin() && subMode == 0) {
                    IconButton(onClick = { revealPii = !revealPii }) {
                        Icon(
                            imageVector = if (revealPii) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (revealPii) "Mask emails" else "Reveal user emails"
                        )
                    }
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search name, country, category, skill...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_users_search_input")
            )
            if (subMode == 0) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ALL", "JOB_SEEKER", "EMPLOYER", "FREELANCER", "RECRUITER", "SUSPENDED", "STAFF").forEach { f ->
                        FilterChip(
                            selected = roleFilter == f,
                            onClick = { roleFilter = f },
                            label = { Text(f.replace("_", " ")) }
                        )
                    }
                }
            }
        }

        if (usersState is UiState.Error && subMode == 0) {
            Column(Modifier.padding(16.dp)) { ErrorBannerCard(usersState.message) }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subMode) {
                0 -> {
                    val filtered = users.filter { u ->
                        val matchesFilter = when (roleFilter) {
                            "ALL" -> true
                            "SUSPENDED" -> u.isSuspended()
                            "STAFF" -> u.roleEnum().isStaffRole()
                            else -> u.role == roleFilter
                        }
                        val q = query.trim().lowercase()
                        val matchesQ = q.isBlank() ||
                            u.displayName.lowercase().contains(q) ||
                            u.country.lowercase().contains(q) ||
                            u.role.lowercase().contains(q) ||
                            (revealPii && u.email.lowercase().contains(q))
                        matchesFilter && matchesQ
                    }
                    if (filtered.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.People, "No matching users", "Adjust search or role filter.") }
                    } else {
                        items(filtered, key = { it.userId }) { user ->
                            val isSelf = user.userId == currentUserId
                            val isStaffTarget = user.roleEnum().isStaffRole()
                            val canModifyStatus = staffRole.canManageUsers() && !isSelf && (staffRole.isSuperAdmin() || !isStaffTarget)
                            WorkBridgeCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = user.displayName + if (isSelf) " (You)" else "",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = maskSensitiveEmail(user.email, revealPii),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            StatusPill(
                                                label = user.roleEnum().label,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            StatusPill(
                                                label = user.accountStatus,
                                                containerColor = if (user.isSuspended()) DangerRedContainer else SuccessGreenContainer,
                                                contentColor = if (user.isSuspended()) DangerRed else SuccessGreen
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${user.country}${if (user.city.isNotBlank()) ", ${user.city}" else ""} · Completion ${user.completionPercent}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (canModifyStatus) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (user.isSuspended()) {
                                                FilledTonalButton(
                                                    enabled = !isBusy,
                                                    onClick = { onUpdateUserStatus(user, "ACTIVE") }
                                                ) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Activate Account")
                                                }
                                            } else {
                                                OutlinedButton(
                                                    enabled = !isBusy,
                                                    onClick = {
                                                        onRequestConfirm(
                                                            "Suspend Account?",
                                                            "Suspend ${user.displayName}? They will be blocked from creating jobs, proposals, or applications until reactivated.",
                                                            "Suspend",
                                                            true
                                                        ) { onUpdateUserStatus(user, "SUSPENDED") }
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.Block, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Suspend", color = DangerRed)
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
                    val q = query.trim().lowercase()
                    val filtered = freelancers.filter {
                        q.isBlank() || it.displayName.lowercase().contains(q) || it.serviceTitle.lowercase().contains(q) || it.category.lowercase().contains(q)
                    }
                    items(filtered, key = { it.ownerId }) { fp ->
                        WorkBridgeCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fp.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("${fp.serviceTitle} · ${fp.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    StatusPill(
                                        fp.status,
                                        if (fp.status == "ACTIVE") SuccessGreenContainer else WarningAmberContainer,
                                        if (fp.status == "ACTIVE") SuccessGreen else WarningAmber
                                    )
                                }
                                Text("${fp.currency} ${fp.hourlyRate}/hr · ${fp.country}", style = MaterialTheme.typography.bodySmall)
                                if (staffRole.canManageUsers()) {
                                    val nextStatus = if (fp.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            if (nextStatus == "SUSPENDED") {
                                                onRequestConfirm("Suspend Freelancer?", "Hide ${fp.displayName}'s service profile from the marketplace?", "Suspend", true) {
                                                    onModerateFreelancer(fp, "SUSPENDED")
                                                }
                                            } else {
                                                onModerateFreelancer(fp, "ACTIVE")
                                            }
                                        }
                                    ) { Text(if (fp.status == "ACTIVE") "Suspend Profile" else "Activate Profile") }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val q = query.trim().lowercase()
                    val filtered = freelanceProjects.filter {
                        q.isBlank() || it.title.lowercase().contains(q) || it.ownerName.lowercase().contains(q) || it.category.lowercase().contains(q)
                    }
                    items(filtered, key = { it.id }) { proj ->
                        WorkBridgeCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(proj.title, style = MaterialTheme.typography.titleSmall)
                                        Text("Client: ${proj.ownerName} · ${proj.budgetDisplay()}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusPill(
                                        proj.status,
                                        if (proj.status == "ACTIVE") SuccessGreenContainer else DangerRedContainer,
                                        if (proj.status == "ACTIVE") SuccessGreen else DangerRed
                                    )
                                }
                                if (staffRole.canManageJobs()) {
                                    val next = if (proj.status == "SUSPENDED") "ACTIVE" else "SUSPENDED"
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            if (next == "SUSPENDED") {
                                                onRequestConfirm("Suspend Project?", "Suspend freelance project \"${proj.title}\"?", "Suspend", true) {
                                                    onModerateFreelanceProject(proj, "SUSPENDED")
                                                }
                                            } else {
                                                onModerateFreelanceProject(proj, "ACTIVE")
                                            }
                                        }
                                    ) { Text(if (proj.status == "SUSPENDED") "Restore Project" else "Suspend Project") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminCompaniesAndJobsTab(
    staffRole: UserRole,
    companies: List<Company>,
    jobs: List<JobListing>,
    isBusy: Boolean,
    onRequestConfirm: (title: String, message: String, actionLabel: String, destructive: Boolean, onConfirm: () -> Unit) -> Unit,
    onVerifyCompany: (Company, String) -> Unit,
    onUpdateCompanyStatus: (Company, String) -> Unit,
    onModerateJob: (JobListing, String, Boolean?, String?) -> Unit,
    onOpenEditJob: (JobListing) -> Unit,
    onDeleteJob: (JobListing) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Companies, 1 = Jobs
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0; statusFilter = "ALL" },
                    label = { Text("Companies (${companies.size})") }
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1; statusFilter = "ALL" },
                    label = { Text("Job Listings (${jobs.size})") }
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (mode == 0) "Search company, industry, country..." else "Search job title, company, category...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val filters = if (mode == 0) listOf("ALL", "PENDING", "VERIFIED", "REJECTED", "SUSPENDED")
            else listOf("ALL", "PENDING_APPROVAL", "ACTIVE", "FLAGGED", "PAUSED", "SUSPENDED")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filters.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.replace("_", " ")) }
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (mode == 0) {
                val filtered = companies.filter { c ->
                    val q = query.trim().lowercase()
                    val matchQ = q.isBlank() || c.name.lowercase().contains(q) || c.industry.lowercase().contains(q) || c.country.lowercase().contains(q)
                    val matchSt = when (statusFilter) {
                        "ALL" -> true
                        "SUSPENDED" -> c.status == "SUSPENDED"
                        else -> c.verificationStatus == statusFilter
                    }
                    matchQ && matchSt
                }
                items(filtered, key = { it.id }) { comp ->
                    WorkBridgeCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(comp.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    VerificationBadge(verified = comp.verificationStatus == "VERIFIED")
                                    StatusPill(
                                        comp.status,
                                        if (comp.status == "ACTIVE") SuccessGreenContainer else DangerRedContainer,
                                        if (comp.status == "ACTIVE") SuccessGreen else DangerRed
                                    )
                                }
                            }
                            Text("${comp.industry} · ${comp.country} · ${comp.website}", style = MaterialTheme.typography.bodySmall)
                            Text("Verification: ${comp.verificationStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (staffRole.canManageCompanies()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (comp.verificationStatus != "VERIFIED") {
                                        Button(enabled = !isBusy, onClick = { onVerifyCompany(comp, "VERIFIED") }) {
                                            Text("Verify")
                                        }
                                    }
                                    if (comp.verificationStatus != "REJECTED") {
                                        OutlinedButton(
                                            enabled = !isBusy,
                                            onClick = {
                                                onRequestConfirm("Reject Verification?", "Reject company verification for ${comp.name}?", "Reject", true) {
                                                    onVerifyCompany(comp, "REJECTED")
                                                }
                                            }
                                        ) { Text("Reject") }
                                    }
                                    val nextStatus = if (comp.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            if (nextStatus == "SUSPENDED") {
                                                onRequestConfirm("Suspend Company?", "Suspend ${comp.name} from the active marketplace?", "Suspend", true) {
                                                    onUpdateCompanyStatus(comp, "SUSPENDED")
                                                }
                                            } else {
                                                onUpdateCompanyStatus(comp, "ACTIVE")
                                            }
                                        }
                                    ) { Text(if (comp.status == "ACTIVE") "Suspend" else "Activate") }
                                }
                            }
                        }
                    }
                }
            } else {
                val filtered = jobs.filter { j ->
                    val q = query.trim().lowercase()
                    val matchQ = q.isBlank() || j.title.lowercase().contains(q) || j.companyName.lowercase().contains(q) || j.category.lowercase().contains(q)
                    val matchSt = statusFilter == "ALL" || j.status == statusFilter
                    matchQ && matchSt
                }
                items(filtered, key = { it.id }) { job ->
                    WorkBridgeCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(job.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${job.companyName} · ${job.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                StatusPill(
                                    job.status,
                                    when (job.status) {
                                        "ACTIVE" -> SuccessGreenContainer
                                        "PENDING_APPROVAL", "PAUSED" -> WarningAmberContainer
                                        else -> DangerRedContainer
                                    },
                                    when (job.status) {
                                        "ACTIVE" -> SuccessGreen
                                        "PENDING_APPROVAL", "PAUSED" -> WarningAmber
                                        else -> DangerRed
                                    }
                                )
                            }
                            Text("${job.locationDisplay()} · ${job.formattedSalary()}", style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (staffRole.canManageJobs()) {
                                    if (job.status != "ACTIVE") {
                                        Button(enabled = !isBusy, onClick = { onModerateJob(job, "ACTIVE", false, "") }) {
                                            Text("Approve")
                                        }
                                    }
                                    FilledTonalButton(enabled = !isBusy, onClick = { onOpenEditJob(job) }) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                }
                                if (job.status != "FLAGGED") {
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = { onModerateJob(job, "FLAGGED", true, "Flagged by ${staffRole.label}") }
                                    ) {
                                        Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Flag")
                                    }
                                }
                                if (staffRole.canManageJobs() && job.status != "SUSPENDED") {
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            onRequestConfirm("Suspend Job?", "Suspend listing \"${job.title}\"?", "Suspend", true) {
                                                onModerateJob(job, "SUSPENDED", null, null)
                                            }
                                        }
                                    ) { Text("Suspend") }
                                } else if (job.status != "PAUSED") {
                                    OutlinedButton(enabled = !isBusy, onClick = { onModerateJob(job, "PAUSED", null, null) }) {
                                        Text("Pause")
                                    }
                                }
                                if (staffRole.canDeleteJobs()) {
                                    TextButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            onRequestConfirm("Delete Job Permanently?", "Permanently delete \"${job.title}\" from ${job.companyName}? This cannot be undone.", "Delete", true) {
                                                onDeleteJob(job)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", color = DangerRed)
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

@Composable
internal fun AdminReportsTab(
    reportsState: UiState<List<ReportItem>>,
    jobs: List<JobListing>,
    isBusy: Boolean,
    onFlagJob: (JobListing, String, Boolean?, String?) -> Unit,
    onResolveReport: (String, String, String) -> Unit
) {
    var openOnly by remember { mutableStateOf(true) }
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()
    val filtered = reports.filter { !openOnly || it.status == "OPEN" }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = openOnly, onClick = { openOnly = true }, label = { Text("Open (${reports.count { it.status == "OPEN" }})") })
            FilterChip(selected = !openOnly, onClick = { openOnly = false }, label = { Text("All (${reports.size})") })
        }
        if (reportsState is UiState.Error) {
            Column(Modifier.padding(16.dp)) { ErrorBannerCard(reportsState.message) }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.ReportProblem, "No moderation reports", "All reported items have been reviewed.") }
            } else {
                items(filtered, key = { it.id }) { rep ->
                    WorkBridgeCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${rep.targetType}: ${rep.targetTitle}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                StatusPill(
                                    rep.status,
                                    if (rep.status == "OPEN") DangerRedContainer else SuccessGreenContainer,
                                    if (rep.status == "OPEN") DangerRed else SuccessGreen
                                )
                            }
                            Text("Reason: ${rep.reason}", style = MaterialTheme.typography.bodySmall)
                            if (rep.details.isNotBlank()) Text("Details: ${rep.details}", style = MaterialTheme.typography.bodySmall)
                            if (rep.aiRiskSummary.isNotBlank()) {
                                Text("AI Risk Note: ${rep.aiRiskSummary}", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                            }
                            if (rep.status == "OPEN") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                        onClick = {
                                            if (rep.targetType == "JOB") {
                                                val targetJob = jobs.firstOrNull { it.id == rep.targetId } ?: JobListing(id = rep.targetId, title = rep.targetTitle)
                                                onFlagJob(targetJob, "FLAGGED", true, "Flagged via report: ${rep.reason}")
                                            }
                                            onResolveReport(rep.id, "ACTION_TAKEN", rep.targetTitle)
                                        }
                                    ) { Text("Flag & Action") }
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = { onResolveReport(rep.id, "DISMISSED", rep.targetTitle) }
                                    ) { Text("Dismiss") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
