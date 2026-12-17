package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Company
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.ReportItem
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.ui.components.DropdownSelector
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.ScamProtectionBanner
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VerificationBadge
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.UiState

@Composable
fun ProfileSettingsScreen(
    profile: UserProfile?,
    themeMode: ThemeMode,
    languageCode: String,
    isVerifiedAdmin: Boolean,
    isBusy: Boolean,
    onSaveProfile: (UserProfile) -> Unit,
    onChangeTheme: (ThemeMode) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onOpenCvBuilder: () -> Unit,
    onOpenEmployerHub: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    val availableRoles = remember(isVerifiedAdmin) {
        if (isVerifiedAdmin) UserRole.entries else UserRole.entries.filter { it != UserRole.ADMIN }
    }

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var role by remember(profile?.role) { mutableStateOf(profile?.roleEnum() ?: UserRole.JOB_SEEKER) }
    var headline by remember(profile?.headline) { mutableStateOf(profile?.headline ?: "") }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio ?: "") }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone ?: "") }
    var country by remember(profile?.country) { mutableStateOf(profile?.country ?: "Ethiopia") }
    var city by remember(profile?.city) { mutableStateOf(profile?.city ?: "") }
    var currency by remember(profile?.currency) { mutableStateOf(profile?.currency ?: "USD") }
    var timezone by remember(profile?.timezone) { mutableStateOf(profile?.timezone ?: "UTC") }
    var expLevel by remember(profile?.experienceLevel) { mutableStateOf(profile?.experienceLevel ?: "Mid-Level") }
    var eduLevel by remember(profile?.educationLevel) { mutableStateOf(profile?.educationLevel ?: "Bachelor's Degree") }
    var skillsRaw by remember(profile?.skills) { mutableStateOf(profile?.skills?.joinToString(", ") ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Profile & Global Settings", style = MaterialTheme.typography.headlineSmall)

        // Quick Module Links
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onOpenCvBuilder, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("CV Builder")
            }
            FilledTonalButton(onClick = onOpenEmployerHub, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.BusinessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Employer Hub")
            }
        }
        if (isVerifiedAdmin) {
            Button(
                onClick = onOpenAdminDashboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_admin_dashboard_btn")
            ) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open Administrator Dashboard")
            }
        }

        // Appearance & Language
        WorkBridgeCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Appearance & Localization", style = MaterialTheme.typography.titleMedium)
                DropdownSelector(
                    label = "Theme Mode",
                    options = ThemeMode.entries.map { it.label },
                    selected = themeMode.label,
                    onSelected = { label ->
                        val chosen = ThemeMode.entries.firstOrNull { it.label == label } ?: ThemeMode.SYSTEM
                        onChangeTheme(chosen)
                    }
                )
                DropdownSelector(
                    label = "Language (Architecture Ready)",
                    options = WorkBridgeCatalog.supportedLanguages.map { "${it.code} · ${it.nativeName} (${it.englishName})" },
                    selected = WorkBridgeCatalog.supportedLanguages.firstOrNull { it.code == languageCode }
                        ?.let { "${it.code} · ${it.nativeName} (${it.englishName})" } ?: "en · English (English)",
                    onSelected = { chosen -> onChangeLanguage(chosen.substringBefore(" ·").trim()) }
                )
            }
        }

        // Profile Details Form
        WorkBridgeCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Account & Career Profile", style = MaterialTheme.typography.titleMedium)
                DropdownSelector(
                    label = "Role",
                    options = availableRoles.map { it.label },
                    selected = role.label,
                    onSelected = { label ->
                        role = availableRoles.firstOrNull { it.label == label } ?: UserRole.JOB_SEEKER
                    }
                )
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = headline, onValueChange = { headline = it }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("International Phone") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector("Country", WorkBridgeCatalog.countries, country, { country = it }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector("Currency", WorkBridgeCatalog.currencies, currency, { currency = it }, modifier = Modifier.weight(1f))
                    DropdownSelector("Experience", WorkBridgeCatalog.experienceLevels, expLevel, { expLevel = it }, modifier = Modifier.weight(1f))
                }
                DropdownSelector("Education", WorkBridgeCatalog.educationLevels, eduLevel, { eduLevel = it })
                DropdownSelector("Time Zone", WorkBridgeCatalog.timezones, timezone, { timezone = it })
                OutlinedTextField(value = skillsRaw, onValueChange = { skillsRaw = it }, label = { Text("Skills (comma separated)") }, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        if (profile != null) {
                            onSaveProfile(
                                profile.copy(
                                    displayName = displayName.trim().ifBlank { profile.displayName },
                                    role = role.name,
                                    headline = headline.trim(),
                                    bio = bio.trim(),
                                    phone = phone.trim(),
                                    country = country,
                                    city = city.trim(),
                                    currency = currency,
                                    timezone = timezone,
                                    language = languageCode,
                                    experienceLevel = expLevel,
                                    educationLevel = eduLevel,
                                    skills = skillsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                )
                            )
                        }
                    },
                    enabled = !isBusy && displayName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_profile_button")
                ) {
                    Text("Save Profile Changes")
                }
            }
        }

        ScamProtectionBanner(verified = false, scamFlag = false)

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DangerRed)
            Spacer(Modifier.width(8.dp))
            Text("Sign Out", color = DangerRed)
        }

        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    usersState: UiState<List<UserProfile>>,
    companiesState: UiState<List<Company>>,
    jobsState: UiState<List<JobListing>>,
    reportsState: UiState<List<ReportItem>>,
    applicationsState: UiState<List<JobApplication>>,
    onBack: () -> Unit,
    onVerifyCompany: (String, String) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onFlagOrPauseJob: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val companies = (companiesState as? UiState.Success)?.data ?: emptyList()
    val jobs = (jobsState as? UiState.Success)?.data ?: emptyList()
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()
    val apps = (applicationsState as? UiState.Success)?.data ?: emptyList()

    val pendingCompanies = companies.filter { it.verificationStatus == "PENDING" }
    val openReports = reports.filter { it.status == "OPEN" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Administrator Dashboard") },
            windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Live Platform Metrics", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Users", users.size.toString(), Icons.Filled.People, ElectricBlue, Modifier.weight(1f))
                    StatTile("Active Jobs", jobs.size.toString(), Icons.Filled.WorkOutline, TealAccent, Modifier.weight(1f))
                    StatTile("Pending Co.", pendingCompanies.size.toString(), Icons.Filled.VerifiedUser, WarningAmber, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Open Reports", openReports.size.toString(), Icons.Filled.ReportProblem, DangerRed, Modifier.weight(1f))
                    StatTile("Companies", companies.size.toString(), Icons.Filled.BusinessCenter, SuccessGreen, Modifier.weight(1f))
                    StatTile("Apps (Yours)", apps.size.toString(), Icons.Filled.Shield, ElectricBlue, Modifier.weight(1f))
                }
            }

            if (reportsState is UiState.Error) {
                item { ErrorBannerCard(reportsState.message) }
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                Text("Pending Company Verifications (${pendingCompanies.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(pendingCompanies, key = { it.id }) { comp ->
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
                            Text(comp.name, style = MaterialTheme.typography.titleSmall)
                            VerificationBadge(verified = false)
                        }
                        Text("${comp.industry} · ${comp.country} · ${comp.website}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onVerifyCompany(comp.id, "VERIFIED") }) { Text("Approve") }
                            OutlinedButton(onClick = { onVerifyCompany(comp.id, "REJECTED") }) { Text("Reject") }
                        }
                    }
                }
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                Text("Moderation Reports (${reports.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(reports, key = { it.id }) { rep ->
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
                            Text("${rep.targetType}: ${rep.targetTitle}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(rep.status, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text("Reason: ${rep.reason}", style = MaterialTheme.typography.bodySmall)
                        if (rep.details.isNotBlank()) {
                            Text("Details: ${rep.details}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (rep.aiRiskSummary.isNotBlank()) {
                            Text("AI Risk Note: ${rep.aiRiskSummary}", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                        }
                        if (rep.status == "OPEN") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    if (rep.targetType == "JOB") onFlagOrPauseJob(rep.targetId, "FLAGGED")
                                    onResolveReport(rep.id, "ACTION_TAKEN")
                                }) { Text("Flag & Action") }
                                OutlinedButton(onClick = { onResolveReport(rep.id, "DISMISSED") }) { Text("Dismiss") }
                            }
                        }
                    }
                }
            }
        }
    }
}
