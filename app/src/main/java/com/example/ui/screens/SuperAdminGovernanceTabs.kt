package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAssignment
import com.example.data.model.AuditLogEntry
import com.example.data.model.PlatformConfig
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
internal fun SuperAdminRolesTab(
    currentUserId: String,
    adminsState: UiState<List<AdminAssignment>>,
    users: List<UserProfile>,
    isBusy: Boolean,
    onRequestConfirm: (title: String, message: String, actionLabel: String, destructive: Boolean, onConfirm: () -> Unit) -> Unit,
    onUpdateAdminStatus: (AdminAssignment, UserRole, String) -> Unit,
    onRevokeAdmin: (AdminAssignment) -> Unit,
    onAssignUserRole: (UserProfile, UserRole) -> Unit
) {
    var candidateQuery by remember { mutableStateOf("") }
    val admins = (adminsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (adminsState is UiState.Error) {
            item { ErrorBannerCard(adminsState.message) }
        }

        item {
            WorkBridgeCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = TealAccent)
                        Text("Zero-Trust RBAC Governance Matrix", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("• SUPER_ADMIN: Full platform control, assign admins, categories, AI toggles, audit logs", style = MaterialTheme.typography.bodySmall)
                    Text("• ADMIN: Verify/suspend companies, approve/edit/delete jobs, suspend users", style = MaterialTheme.typography.bodySmall)
                    Text("• MODERATOR: Review reports and flag or pause suspicious job listings", style = MaterialTheme.typography.bodySmall)
                    Text("• EMPLOYER / JOB_SEEKER / FREELANCER: Marketplace access only (no role self-escalation)", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Text("Assigned Administrators & Moderators (${admins.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(admins, key = { it.userId }) { admin ->
            val isFounder = admin.roleEnum() == UserRole.SUPER_ADMIN || admin.userId == currentUserId
            WorkBridgeCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(admin.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(admin.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(
                                admin.roleEnum().label,
                                if (admin.roleEnum() == UserRole.SUPER_ADMIN) DeepNavy else ElectricBlue,
                                androidx.compose.ui.graphics.Color.White
                            )
                            StatusPill(
                                admin.status,
                                if (admin.status == "ACTIVE") SuccessGreenContainer else DangerRedContainer,
                                if (admin.status == "ACTIVE") SuccessGreen else DangerRed
                            )
                        }
                    }
                    if (!isFounder) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val toggledRole = if (admin.roleEnum() == UserRole.ADMIN) UserRole.MODERATOR else UserRole.ADMIN
                            FilledTonalButton(
                                enabled = !isBusy,
                                onClick = {
                                    onRequestConfirm(
                                        "Change Staff Role?",
                                        "Change ${admin.displayName} from ${admin.roleEnum().label} to ${toggledRole.label}?",
                                        "Update Role",
                                        false
                                    ) { onUpdateAdminStatus(admin, toggledRole, admin.status) }
                                }
                            ) { Text("Make ${toggledRole.label}") }

                            val nextStatus = if (admin.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = {
                                    onRequestConfirm(
                                        if (nextStatus == "SUSPENDED") "Suspend Staff Member?" else "Activate Staff Member?",
                                        "Set ${admin.displayName}'s administrative access to $nextStatus?",
                                        if (nextStatus == "SUSPENDED") "Suspend" else "Activate",
                                        nextStatus == "SUSPENDED"
                                    ) { onUpdateAdminStatus(admin, admin.roleEnum(), nextStatus) }
                                }
                            ) { Text(if (admin.status == "ACTIVE") "Suspend" else "Activate") }

                            TextButton(
                                enabled = !isBusy,
                                onClick = {
                                    onRequestConfirm(
                                        "Revoke Admin Access?",
                                        "Remove ${admin.displayName} from /admins and revert their role to Job Seeker?",
                                        "Revoke",
                                        true
                                    ) { onRevokeAdmin(admin) }
                                }
                            ) { Text("Revoke", color = DangerRed) }
                        }
                    } else {
                        Text(
                            "Protected Owner Super Admin grant (server-migrated).",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealAccent
                        )
                    }
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(Modifier.height(4.dp))
            Text("Grant Staff Privileges to Registered User", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = candidateQuery,
                onValueChange = { candidateQuery = it },
                placeholder = { Text("Search registered users by name or email...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("super_admin_assign_search")
            )
        }

        val candidates = users.filter { u ->
            u.userId != currentUserId &&
                u.roleEnum() != UserRole.SUPER_ADMIN &&
                (candidateQuery.isBlank() ||
                    u.displayName.lowercase().contains(candidateQuery.trim().lowercase()) ||
                    u.email.lowercase().contains(candidateQuery.trim().lowercase()))
        }.take(15)

        if (candidates.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.AdminPanelSettings, "No matching candidates", "Registered users appear here for role assignment.") }
        } else {
            items(candidates, key = { "cand_${it.userId}" }) { user ->
                WorkBridgeCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("${user.email.ifBlank { user.userId }} · Current: ${user.roleEnum().label}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    onRequestConfirm(
                                        "Promote to Administrator?",
                                        "Grant ADMIN privileges to ${user.displayName} (${user.email})?",
                                        "Grant Admin",
                                        false
                                    ) { onAssignUserRole(user, UserRole.ADMIN) }
                                }
                            ) { Text("Assign Admin") }
                            FilledTonalButton(
                                enabled = !isBusy,
                                onClick = {
                                    onRequestConfirm(
                                        "Promote to Moderator?",
                                        "Grant MODERATOR privileges to ${user.displayName} (${user.email})?",
                                        "Grant Moderator",
                                        false
                                    ) { onAssignUserRole(user, UserRole.MODERATOR) }
                                }
                            ) { Text("Assign Moderator") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SuperAdminPlatformConfigTab(
    config: PlatformConfig,
    isBusy: Boolean,
    onRequestConfirm: (title: String, message: String, actionLabel: String, destructive: Boolean, onConfirm: () -> Unit) -> Unit,
    onSaveConfig: (PlatformConfig) -> Unit
) {
    var categories by remember(config.categories) { mutableStateOf(config.categories.ifEmpty { WorkBridgeCatalog.jobCategories }) }
    var newCategory by remember { mutableStateOf("") }
    var aiSearch by remember(config.aiSearchEnabled) { mutableStateOf(config.aiSearchEnabled) }
    var aiMentor by remember(config.aiCareerMentorEnabled) { mutableStateOf(config.aiCareerMentorEnabled) }
    var aiCvCoach by remember(config.aiCvCoachEnabled) { mutableStateOf(config.aiCvCoachEnabled) }
    var aiScam by remember(config.aiScamCheckEnabled) { mutableStateOf(config.aiScamCheckEnabled) }
    var requireApproval by remember(config.requireJobApproval) { mutableStateOf(config.requireJobApproval) }
    var maintenance by remember(config.maintenanceMode) { mutableStateOf(config.maintenanceMode) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WorkBridgeCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Job Categories (${categories.size})", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { categories = WorkBridgeCatalog.jobCategories }) { Text("Reset Defaults") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCategory,
                            onValueChange = { newCategory = it },
                            label = { Text("Add Category") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("new_category_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                val cleaned = newCategory.trim()
                                if (cleaned.length >= 2 && cleaned !in categories) {
                                    categories = categories + cleaned
                                    newCategory = ""
                                }
                            },
                            enabled = newCategory.trim().length >= 2,
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add category")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    if (categories.size > 1) categories = categories.filterNot { it == cat }
                                },
                                label = { Text(cat) },
                                trailingIcon = {
                                    if (categories.size > 1) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove $cat", modifier = Modifier.size(16.dp))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            WorkBridgeCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gemini AI Feature Controls", style = MaterialTheme.typography.titleMedium)
                    ConfigSwitchRow("AI Smart Job Search & Match", "Semantic ranking & skill matching", aiSearch) { aiSearch = it }
                    ConfigSwitchRow("AI Career Mentor & Chat", "Streaming career advice & interview prep", aiMentor) { aiMentor = it }
                    ConfigSwitchRow("AI CV Coach", "Resume enhancement suggestions", aiCvCoach) { aiCvCoach = it }
                    ConfigSwitchRow("AI Scam Risk Detection", "Automated job listing fraud checks", aiScam) { aiScam = it }
                }
            }
        }

        item {
            WorkBridgeCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Platform Governance", style = MaterialTheme.typography.titleMedium)
                    ConfigSwitchRow("Require Job Approval", "Queue new non-staff listings as PENDING_APPROVAL", requireApproval) { requireApproval = it }
                    ConfigSwitchRow("Maintenance Mode", "Restrict non-staff workspaces during updates", maintenance) { maintenance = it }
                }
            }
        }

        item {
            val nextConfig = PlatformConfig(
                categories = categories,
                aiSearchEnabled = aiSearch,
                aiCareerMentorEnabled = aiMentor,
                aiCvCoachEnabled = aiCvCoach,
                aiScamCheckEnabled = aiScam,
                requireJobApproval = requireApproval,
                maintenanceMode = maintenance
            )
            Button(
                enabled = !isBusy && categories.isNotEmpty(),
                onClick = {
                    if (maintenance && !config.maintenanceMode) {
                        onRequestConfirm(
                            "Enable Maintenance Mode?",
                            "Non-administrative users will see a maintenance notice until you disable Maintenance Mode.",
                            "Enable & Save",
                            true
                        ) { onSaveConfig(nextConfig) }
                    } else {
                        onSaveConfig(nextConfig)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_platform_config_btn")
            ) {
                Text("Save Platform & AI Configuration")
            }
        }
    }
}

@Composable
private fun ConfigSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun SuperAdminAuditLogsTab(
    auditLogsState: UiState<List<AuditLogEntry>>
) {
    var query by remember { mutableStateOf("") }
    val logs = (auditLogsState as? UiState.Success)?.data ?: emptyList()
    val filtered = logs.filter {
        val q = query.trim().lowercase()
        q.isBlank() ||
            it.action.lowercase().contains(q) ||
            it.targetLabel.lowercase().contains(q) ||
            it.details.lowercase().contains(q) ||
            it.actorEmail.lowercase().contains(q)
    }
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Filter audit logs by action, actor, or target...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
        if (auditLogsState is UiState.Error) {
            Column(Modifier.padding(16.dp)) { ErrorBannerCard(auditLogsState.message) }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filtered.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.History, "No audit activity yet", "Administrative actions are recorded here immutably.") }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    val timeLabel = entry.createdAt?.toDate()?.let { formatter.format(it) } ?: "Pending timestamp"
                    WorkBridgeCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(entry.action, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                StatusPill(entry.actorRole, WarningAmberContainer, WarningAmber)
                            }
                            Text("${entry.targetType}: ${entry.targetLabel.ifBlank { entry.targetId }}", style = MaterialTheme.typography.titleSmall)
                            if (entry.details.isNotBlank()) {
                                Text(entry.details, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("By ${entry.actorEmail.ifBlank { entry.actorId }} · $timeLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
