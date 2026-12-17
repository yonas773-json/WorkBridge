package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.WorkBridgeCatalog
import com.example.data.preferences.UserSettingsState
import com.example.data.repository.GoogleSignInButton
import com.example.data.repository.openAddGoogleAccountSettings
import com.example.ui.components.DropdownSelector
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TealAccent

enum class LegalDocType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_AND_CONDITIONS("Terms & Conditions")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSettingsScreen(
    profile: UserProfile?,
    isDemoMode: Boolean,
    settings: UserSettingsState,
    onBack: () -> Unit,
    onChangeTheme: (ThemeMode) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onChangeCurrency: (String) -> Unit,
    onToggleJobAlerts: (Boolean) -> Unit,
    onToggleInterviewAlerts: (Boolean) -> Unit,
    onToggleMessageAlerts: (Boolean) -> Unit,
    onTogglePublicProfile: (Boolean) -> Unit,
    onToggleRecruiterMessages: (Boolean) -> Unit,
    onToggleAiMatching: (Boolean) -> Unit,
    onToggleLowBandwidth: (Boolean) -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showSalaryConverter by remember { mutableStateOf(false) }
    var showSafetyGuide by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("User Settings & Privacy") },
            windowInsets = WindowInsets(0),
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
            // Account & Authentication Section
            item {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Account & Login", style = MaterialTheme.typography.titleMedium)
                        }
                        if (isDemoMode) {
                            Text(
                                "You are currently in Local Demo Mode. Sign in with Google to sync CVs, applications, and messages across devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GoogleSignInButton(
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = onAuthMessage,
                                label = "Sign in with Google to Sync"
                            )
                            OutlinedButton(
                                onClick = {
                                    if (!openAddGoogleAccountSettings(context)) {
                                        onAuthMessage("Open device Settings > Accounts to add a Google account.")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Add Google Account on Device")
                            }
                        } else {
                            Text(
                                text = profile?.displayName?.ifBlank { "WorkBridge Member" } ?: "WorkBridge Member",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${profile?.email.orEmpty()} · Role: ${profile?.roleEnum()?.label ?: "Member"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (settings.acceptedLegalPolicy) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Privacy Policy & Terms acknowledged", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }

            // Display, Localization & Bandwidth
            item {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Display, Region & Accessibility", style = MaterialTheme.typography.titleMedium)
                        }
                        DropdownSelector(
                            label = "Theme Mode",
                            options = ThemeMode.entries.map { it.label },
                            selected = settings.themeMode.label,
                            onSelected = { label ->
                                val mode = ThemeMode.entries.firstOrNull { it.label == label } ?: ThemeMode.SYSTEM
                                onChangeTheme(mode)
                            }
                        )
                        DropdownSelector(
                            label = "Interface Language",
                            options = WorkBridgeCatalog.supportedLanguages.map { "${it.code} · ${it.nativeName} (${it.englishName})" },
                            selected = WorkBridgeCatalog.supportedLanguages.firstOrNull { it.code == settings.languageCode }
                                ?.let { "${it.code} · ${it.nativeName} (${it.englishName})" } ?: "en · English (English)",
                            onSelected = { chosen -> onChangeLanguage(chosen.substringBefore(" ·").trim()) }
                        )
                        DropdownSelector(
                            label = "Preferred Currency",
                            options = WorkBridgeCatalog.currencies,
                            selected = settings.preferredCurrency,
                            onSelected = onChangeCurrency
                        )
                        SettingsSwitchRow(
                            title = "Low-Bandwidth Compact Mode",
                            subtitle = "Minimize heavy visuals on metered mobile networks",
                            checked = settings.lowBandwidthMode,
                            onCheckedChange = onToggleLowBandwidth
                        )
                    }
                }
            }

            // Notification Preferences
            item {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Notification Preferences", style = MaterialTheme.typography.titleMedium)
                        }
                        SettingsSwitchRow(
                            title = "Job Match Alerts",
                            subtitle = "Notify when new global vacancies match your skills",
                            checked = settings.jobAlertsEnabled,
                            onCheckedChange = onToggleJobAlerts
                        )
                        HorizontalDivider()
                        SettingsSwitchRow(
                            title = "Interview & Application Updates",
                            subtitle = "Immediate alerts for shortlists and interview invites",
                            checked = settings.interviewAlertsEnabled,
                            onCheckedChange = onToggleInterviewAlerts
                        )
                        HorizontalDivider()
                        SettingsSwitchRow(
                            title = "Messages & Freelance Proposals",
                            subtitle = "Real-time notifications for employer and client messages",
                            checked = settings.messageAlertsEnabled,
                            onCheckedChange = onToggleMessageAlerts
                        )
                    }
                }
            }

            // Privacy Controls
            item {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Privacy & Visibility Controls", style = MaterialTheme.typography.titleMedium)
                        }
                        SettingsSwitchRow(
                            title = "Public Talent Profile",
                            subtitle = "Allow verified employers and clients to discover your profile",
                            checked = settings.publicTalentProfile,
                            onCheckedChange = onTogglePublicProfile
                        )
                        HorizontalDivider()
                        SettingsSwitchRow(
                            title = "Allow Direct Recruiter Messages",
                            subtitle = "Let employers contact you via WorkBridge secure messaging",
                            checked = settings.allowRecruiterMessages,
                            onCheckedChange = onToggleRecruiterMessages
                        )
                        HorizontalDivider()
                        SettingsSwitchRow(
                            title = "AI Career & Skill Matching",
                            subtitle = "Use your listed skills to compute match scores with Gemini AI",
                            checked = settings.aiSkillMatchingEnabled,
                            onCheckedChange = onToggleAiMatching
                        )
                    }
                }
            }

            // Career & Safety Tools
            item {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Global Tools & Safety", style = MaterialTheme.typography.titleMedium)
                        SettingsLinkRow(
                            icon = Icons.Filled.Calculate,
                            title = "Global Salary & Rate Converter",
                            subtitle = "Compare salaries & freelance hourly rates across 10 currencies",
                            onClick = { showSalaryConverter = true },
                            testTag = "open_salary_converter_row"
                        )
                        HorizontalDivider()
                        SettingsLinkRow(
                            icon = Icons.Filled.Shield,
                            title = "Anti-Scam & Safety Center",
                            subtitle = "Learn how WorkBridge protects global job seekers",
                            onClick = { showSafetyGuide = true },
                            testTag = "open_safety_center_row"
                        )
                        HorizontalDivider()
                        SettingsLinkRow(
                            icon = Icons.Filled.Share,
                            title = "Export Profile Summary",
                            subtitle = "Share or back up your WorkBridge profile information",
                            onClick = {
                                val summary = buildString {
                                    appendLine("WorkBridge Profile Summary")
                                    appendLine("Name: ${profile?.displayName ?: "Member"}")
                                    appendLine("Role: ${profile?.roleEnum()?.label ?: "Job Seeker"}")
                                    appendLine("Country: ${profile?.country ?: "Global"} (${profile?.currency ?: "USD"})")
                                    appendLine("Headline: ${profile?.headline.orEmpty()}")
                                    appendLine("Skills: ${profile?.skills?.joinToString(", ").orEmpty()}")
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "WorkBridge Profile Export")
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Profile Summary"))
                            },
                            testTag = "export_profile_summary_row"
                        )
                    }
                }
            }

            // Legal: Privacy Policy & Terms and Conditions
            item {
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Legal, Privacy & Policies", style = MaterialTheme.typography.titleMedium)
                        SettingsLinkRow(
                            icon = Icons.Filled.PrivacyTip,
                            title = "Privacy Policy",
                            subtitle = "How WorkBridge protects your personal & CV data",
                            onClick = { onOpenLegal(LegalDocType.PRIVACY_POLICY) },
                            testTag = "settings_privacy_policy_row"
                        )
                        HorizontalDivider()
                        SettingsLinkRow(
                            icon = Icons.Filled.Gavel,
                            title = "Terms & Conditions",
                            subtitle = "Platform conduct, anti-scam rules & marketplace terms",
                            onClick = { onOpenLegal(LegalDocType.TERMS_AND_CONDITIONS) },
                            testTag = "settings_terms_conditions_row"
                        )
                    }
                }
            }

            // Sign Out / Exit Demo
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DangerRed)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isDemoMode) "Exit Demo Mode (Return to Login)" else "Sign Out", color = DangerRed)
                }
            }
        }
    }

    if (showSalaryConverter) {
        SalaryConverterDialog(
            initialCurrency = settings.preferredCurrency,
            onDismiss = { showSalaryConverter = false }
        )
    }

    if (showSafetyGuide) {
        SafetyCenterDialog(onDismiss = { showSafetyGuide = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(
    docType: LegalDocType,
    alreadyAccepted: Boolean,
    onBack: () -> Unit,
    onAccept: () -> Unit
) {
    BackHandler(onBack = onBack)

    val sections = remember(docType) {
        if (docType == LegalDocType.PRIVACY_POLICY) {
            listOf(
                "1. Information We Collect" to
                    "WorkBridge collects only the information you choose to provide: your Google account name, email address, profile photo, selected role, location/currency preferences, CV builder records, job applications, freelance proposals, and in-app messages.",
                "2. How We Use Your Data" to
                    "Your information is used strictly to connect you with employment and freelance opportunities, power your CV exports, deliver application status notifications, and run optional AI career assistance when you request it.",
                "3. Zero-Trust Security & Access Controls" to
                    "All user CVs, saved jobs, and personal notifications are isolated per authenticated user ID via Firebase Authentication and database security rules. Private records are never shared or sold to data brokers or third-party advertisers.",
                "4. AI Career Mentor Data Handling" to
                    "When you ask the Gemini AI Career Assistant to review a CV, analyze a job match, or generate interview prep, only the text you submit for that request is processed to generate your response.",
                "5. Your Privacy Rights & Controls" to
                    "You control whether your talent profile appears in directories, whether recruiters may message you directly, and you can edit or delete CVs, withdraw applications, export your profile summary, or sign out at any time.",
                "6. Global Accessibility & Contact" to
                    "WorkBridge is built to support users globally, including developing regions. For privacy questions or account deletion requests, contact WorkBridge Trust & Privacy Support inside the Administrator Moderation channel."
            )
        } else {
            listOf(
                "1. Acceptance of Terms" to
                    "By signing in or using the WorkBridge platform, you agree to comply with these Terms & Conditions and all applicable local and international labor, privacy, and anti-fraud laws.",
                "2. Equal Opportunity & Global Access" to
                    "WorkBridge prohibits discrimination based on country of origin, race, gender, religion, disability, or socioeconomic status. Employers and clients must evaluate candidates fairly on merit and stated qualifications.",
                "3. Zero-Fee Recruitment & Anti-Scam Rule" to
                    "Employers and recruiters MUST NEVER charge job seekers application fees, visa processing fees, training deposits, or equipment charges. Violations result in immediate listing flagging and account suspension.",
                "4. Employer Verification & Accuracy" to
                    "Employers must register authentic organizations and provide truthful salary ranges, role requirements, and deadlines. Unverified employers display an explicit caution badge until reviewed by moderators.",
                "5. Freelance Milestones & Payment Notice" to
                    "WorkBridge supports freelance project scoping, milestone tracking, and proposal management. Financial payouts and escrow settlements are arranged externally by client and freelancer unless a regulated payment processor is enabled.",
                "6. AI Career Assistant Disclaimer" to
                    "AI-generated CV suggestions, match scores, interview feedback, and scam risk assessments are advisory tools. Users must independently verify job offers, contracts, and legal obligations before accepting work."
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(docType.title) },
            windowInsets = WindowInsets(0),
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
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "WorkBridge Global Opportunities Platform",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${docType.title} · Effective December 2026 · Version 1.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            items(sections.size) { index ->
                val (heading, body) = sections[index]
                WorkBridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        onAccept()
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("accept_legal_doc_btn")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (alreadyAccepted) "Acknowledged (Return)" else "I Understand & Accept")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun SalaryConverterDialog(
    initialCurrency: String,
    onDismiss: () -> Unit
) {
    // Approximate reference USD exchange rates for quick international offer comparison
    val usdRates = remember {
        mapOf(
            "USD" to 1.0,
            "EUR" to 0.92,
            "GBP" to 0.79,
            "CAD" to 1.38,
            "AED" to 3.67,
            "ETB" to 125.0,
            "KES" to 129.0,
            "NGN" to 1580.0,
            "ZAR" to 18.1,
            "INR" to 84.5
        )
    }

    var amountText by remember { mutableStateOf("2500") }
    var fromCurrency by remember { mutableStateOf(if (initialCurrency in usdRates) initialCurrency else "USD") }
    var toCurrency by remember { mutableStateOf(if (fromCurrency == "USD") "ETB" else "USD") }

    val rawAmount = amountText.toDoubleOrNull() ?: 0.0
    val usdEquivalent = rawAmount / (usdRates[fromCurrency] ?: 1.0)
    val converted = usdEquivalent * (usdRates[toCurrency] ?: 1.0)
    val hourlyEstimate = converted / 160.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Global Salary Estimator") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Quickly compare monthly remote salaries or freelance budgets across global currencies (approximate reference rates).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Monthly Amount ($fromCurrency)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "From",
                        options = WorkBridgeCatalog.currencies,
                        selected = fromCurrency,
                        onSelected = { fromCurrency = it },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = "To",
                        options = WorkBridgeCatalog.currencies,
                        selected = toCurrency,
                        onSelected = { toCurrency = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "$toCurrency %,.2f / month".format(converted),
                            style = MaterialTheme.typography.titleMedium,
                            color = TealAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Annual: $toCurrency %,.0f · ~%.2f / hr (160h/mo)".format(converted * 12, hourlyEstimate),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun SafetyCenterDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("WorkBridge Safety & Anti-Scam Guide") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Protect yourself when applying globally:", style = MaterialTheme.typography.titleSmall)
                Text("1. Never pay upfront fees for job applications, background checks, laptops, or visa sponsorships.", style = MaterialTheme.typography.bodySmall)
                Text("2. Look for the green Verified badge on employers and review AI Scam Risk Check insights.", style = MaterialTheme.typography.bodySmall)
                Text("3. Keep early communication inside WorkBridge Messages—avoid moving immediately to unknown messaging apps.", style = MaterialTheme.typography.bodySmall)
                Text("4. Never share bank PINs, OTP codes, or national ID photos before verifying an official contract.", style = MaterialTheme.typography.bodySmall)
                Text("5. Use the flag icon on any suspicious listing to alert WorkBridge moderators.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Got It") }
        }
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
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
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
