package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApplicationStatus
import com.example.data.model.Company
import com.example.data.model.FreelanceProject
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.NotificationItem
import com.example.data.model.Proposal
import com.example.data.model.SavedJob
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SampleDataBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkillChipsWrap
import com.example.ui.components.StatTile
import com.example.ui.components.VerificationBadge
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber

@Composable
fun DashboardHomeScreen(
    profile: UserProfile?,
    jobs: List<JobListing>,
    savedJobs: List<SavedJob>,
    myApplications: List<JobApplication>,
    employerApplications: List<JobApplication>,
    myJobs: List<JobListing>,
    myCompanies: List<Company>,
    freelanceProjects: List<FreelanceProject>,
    myProposals: List<Proposal>,
    notifications: List<NotificationItem>,
    staffRole: UserRole? = null,
    isBusy: Boolean,
    onNavigateToJobs: () -> Unit,
    onSelectJob: (JobListing) -> Unit,
    onNavigateToFreelance: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToApplications: () -> Unit,
    onNavigateToCvBuilder: () -> Unit,
    onNavigateToEmployerHub: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    onLoadSampleData: () -> Unit
) {
    val role = staffRole ?: (profile?.roleEnum() ?: UserRole.JOB_SEEKER)
    val completion = profile?.completionPercent ?: 25
    val interviewsCount = myApplications.count { it.statusEnum() == ApplicationStatus.INTERVIEW }
    val unreadNotifications = notifications.count { !it.read }
    var showCareerPathsDialog by remember { mutableStateOf(false) }
    var showSalaryConverter by remember { mutableStateOf(false) }

    val recommendedJobs = remember(jobs, profile) {
        val userSkills = profile?.skills?.map { it.lowercase() }?.toSet() ?: emptySet()
        if (userSkills.isEmpty()) {
            jobs.take(3)
        } else {
            jobs.sortedByDescending { job ->
                job.requiredSkills.count { skill -> userSkills.any { skill.lowercase().contains(it) || it.contains(skill.lowercase()) } }
            }.take(3)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome & Profile Completion Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(DeepNavy, Color(0xFF1D4ED8)))
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_bridge),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.25f,
                    modifier = Modifier.matchParentSize()
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = role.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF99F6E4),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (unreadNotifications > 0) {
                                Surface(
                                    color = TealAccent,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "$unreadNotifications Alerts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "User settings",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Welcome back, ${profile?.displayName?.ifBlank { "Member" } ?: "Member"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${profile?.country ?: "Global"} · ${profile?.currency ?: "USD"} · Connecting Talent. Creating Opportunities.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Profile Completion",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Text(
                            text = "$completion%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF99F6E4),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { completion / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = TealAccent,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                    if (completion < 90) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(onClick = onNavigateToProfile) {
                            Text("Complete Profile")
                        }
                    }
                }
            }
        }

        // Quick Action Shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onNavigateToCvBuilder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_cv_builder_btn")
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CV Builder", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onNavigateToAi,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_ai_mentor_btn")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Mentor", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showSalaryConverter = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_salary_converter_btn")
                ) {
                    Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salary Estimator", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_privacy_settings_btn")
                ) {
                    Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Settings & Legal", maxLines = 1)
                }
            }
        }

        if (role == UserRole.EMPLOYER || role == UserRole.RECRUITER || staffRole != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNavigateToEmployerHub,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_employer_hub_btn")
                    ) {
                        Icon(Icons.Filled.BusinessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Employer Hub")
                    }
                    if (staffRole != null) {
                        OutlinedButton(
                            onClick = onNavigateToAdmin,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_admin_btn")
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when (staffRole) {
                                    UserRole.SUPER_ADMIN -> "Super Admin"
                                    UserRole.MODERATOR -> "Mod Queue"
                                    else -> "Admin Panel"
                                }
                            )
                        }
                    }
                }
            }
        }

        // Real Live Database Counters (no fake platform stats!)
        item {
            when (role) {
                UserRole.EMPLOYER, UserRole.RECRUITER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "My Vacancies",
                            value = myJobs.size.toString(),
                            icon = Icons.Filled.WorkOutline,
                            accent = ElectricBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToEmployerHub
                        )
                        StatTile(
                            label = "Applicants",
                            value = employerApplications.size.toString(),
                            icon = Icons.AutoMirrored.Filled.Send,
                            accent = TealAccent,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToApplications
                        )
                        StatTile(
                            label = "Companies",
                            value = myCompanies.size.toString(),
                            icon = Icons.Filled.BusinessCenter,
                            accent = SuccessGreen,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToEmployerHub
                        )
                    }
                }
                UserRole.FREELANCER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Open Projects",
                            value = freelanceProjects.size.toString(),
                            icon = Icons.Filled.WorkOutline,
                            accent = ElectricBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToFreelance
                        )
                        StatTile(
                            label = "My Proposals",
                            value = myProposals.size.toString(),
                            icon = Icons.AutoMirrored.Filled.Send,
                            accent = TealAccent,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToFreelance
                        )
                        StatTile(
                            label = "Saved Jobs",
                            value = savedJobs.size.toString(),
                            icon = Icons.Filled.Bookmark,
                            accent = WarningAmber,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToApplications
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Applied",
                            value = myApplications.size.toString(),
                            icon = Icons.AutoMirrored.Filled.Send,
                            accent = ElectricBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToApplications
                        )
                        StatTile(
                            label = "Saved Jobs",
                            value = savedJobs.size.toString(),
                            icon = Icons.Filled.Bookmark,
                            accent = TealAccent,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToApplications
                        )
                        StatTile(
                            label = "Interviews",
                            value = interviewsCount.toString(),
                            icon = Icons.Filled.EventAvailable,
                            accent = SuccessGreen,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToApplications
                        )
                    }
                }
            }
        }

        // Empty marketplace helper (explicitly labeled sample data option)
        if (jobs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.WorkOutline,
                    title = "No live vacancies posted yet",
                    message = "You can post a real vacancy in Employer Hub, or load clearly labeled sample demonstration listings to explore WorkBridge."
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onLoadSampleData,
                            enabled = !isBusy
                        ) {
                            Text("Load Sample Data")
                        }
                        OutlinedButton(onClick = onNavigateToEmployerHub) {
                            Text("Post Vacancy")
                        }
                    }
                }
            }
        } else {
            item {
                SectionHeader(
                    title = "Recommended for You",
                    subtitle = "Matched to your skills and global preferences",
                    trailing = {
                        FilledTonalButton(onClick = onNavigateToJobs) {
                            Text("See All (${jobs.size})")
                        }
                    }
                )
            }
            items(recommendedJobs, key = { it.id }) { job ->
                WorkBridgeCard(onClick = { onSelectJob(job) }) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = job.companyName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (job.sampleListing) SampleDataBadge()
                                VerificationBadge(verified = job.companyVerified)
                            }
                        }
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${job.locationDisplay()} · ${job.employmentType}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = job.formattedSalary(),
                            style = MaterialTheme.typography.titleSmall,
                            color = TealAccent
                        )
                        SkillChipsWrap(job.requiredSkills, maxShow = 4)
                    }
                }
            }
        }

        // Career Paths & Skill Suggestions Card
        item {
            SectionHeader(
                title = "Career Growth & Skill Paths",
                subtitle = "Personalized global career momentum"
            )
            Spacer(Modifier.height(6.dp))
            WorkBridgeCard(onClick = { showCareerPathsDialog = true }) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = "Career growth",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Explore Global Remote Career Paths",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tap to explore in-demand global tracks, skill paths, and AI interview roadmaps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { onOpenLegal(LegalDocType.PRIVACY_POLICY) }) {
                    Text("Privacy Policy")
                }
                TextButton(onClick = { onOpenLegal(LegalDocType.TERMS_AND_CONDITIONS) }) {
                    Text("Terms & Conditions")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showSalaryConverter) {
        SalaryConverterDialog(
            initialCurrency = profile?.currency ?: "USD",
            onDismiss = { showSalaryConverter = false }
        )
    }

    if (showCareerPathsDialog) {
        val tracks = listOf(
            "Mobile & Cloud Developer" to "Kotlin, Jetpack Compose, Firebase, REST APIs, Git",
            "AI Data & Prompt Specialist" to "Multilingual Evaluation, Data Annotation, Ethics, Fact-Checking",
            "Global Customer Success" to "CRM Tools, Written Communication, SaaS Onboarding, Analytics",
            "UI/UX & Product Design" to "Figma, Design Systems, Accessibility (WCAG), Prototyping"
        )
        AlertDialog(
            onDismissRequest = { showCareerPathsDialog = false },
            title = { Text("Recommended Career Paths") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tracks.forEach { (track, skills) ->
                        WorkBridgeCard(
                            onClick = {
                                showCareerPathsDialog = false
                                onNavigateToAi()
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(track, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                                Text("Key skills: $skills", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showCareerPathsDialog = false
                    onNavigateToAi()
                }) { Text("Open AI Career Mentor") }
            },
            dismissButton = {
                TextButton(onClick = { showCareerPathsDialog = false }) { Text("Close") }
            }
        )
    }
}
