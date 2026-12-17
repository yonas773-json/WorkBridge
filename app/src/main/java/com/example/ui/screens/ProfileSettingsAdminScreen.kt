package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.data.repository.GoogleSignInButton
import com.example.ui.components.DropdownSelector
import com.example.ui.components.ScamProtectionBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.VerificationBadge
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun ProfileSettingsScreen(
    profile: UserProfile?,
    themeMode: ThemeMode,
    languageCode: String,
    staffRole: UserRole? = null,
    isOwnerEmailPendingMigration: Boolean = false,
    isDemoMode: Boolean = false,
    isBusy: Boolean,
    onSaveProfile: (UserProfile) -> Unit,
    onChangeTheme: (ThemeMode) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onOpenCvBuilder: () -> Unit,
    onOpenEmployerHub: () -> Unit,
    onOpenUserSettings: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onAuthSuccess: () -> Unit = {},
    onAuthError: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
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

    var showSalaryConverter by remember { mutableStateOf(false) }

    val effectiveRole = staffRole ?: (profile?.roleEnum() ?: UserRole.JOB_SEEKER)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Profile & Global Settings", style = MaterialTheme.typography.headlineSmall)

        if (isDemoMode) {
            WorkBridgeCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Demo Workspace Active", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Sign in with Google anytime to save your CVs, job applications, and messages to the cloud.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GoogleSignInButton(
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError,
                        label = "Sign in with Google"
                    )
                }
            }
        }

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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenUserSettings,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_user_settings_btn")
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("User Settings")
            }
            OutlinedButton(
                onClick = { showSalaryConverter = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_salary_converter_btn")
            ) {
                Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salary Estimator")
            }
        }

        if (staffRole != null) {
            val adminBtnLabel = when (staffRole) {
                UserRole.SUPER_ADMIN -> "Open Super Admin Console"
                UserRole.ADMIN -> "Open Administrator Dashboard"
                UserRole.MODERATOR -> "Open Moderation Queue"
                else -> "Open Admin Console"
            }
            Button(
                onClick = onOpenAdminDashboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("open_admin_dashboard_btn")
            ) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(adminBtnLabel)
            }
        } else if (isOwnerEmailPendingMigration) {
            WorkBridgeCard {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Migration pending",
                        tint = WarningAmber
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Owner Account Pending Server Grant",
                            style = MaterialTheme.typography.titleSmall,
                            color = WarningAmber
                        )
                        Text(
                            text = "Zero-trust policy: Signing in with the designated owner email does not auto-grant Super Admin rights. Provision the backend grant via scripts/assign_super_admin.mjs to unlock the Super Admin Console.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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

        // Profile Details Form (read-only Role & Status — cannot self-escalate!)
        WorkBridgeCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Account & Career Profile", style = MaterialTheme.typography.titleMedium)

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("readonly_role_banner")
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Role managed by backend",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Assigned Role: ${effectiveRole.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            val suspended = profile?.isSuspended() == true
                            StatusPill(
                                label = if (suspended) "SUSPENDED" else "ACTIVE",
                                containerColor = if (suspended) DangerRedContainer else SuccessGreenContainer,
                                contentColor = if (suspended) DangerRed else SuccessGreen
                            )
                        }
                        if (profile?.verified == true) {
                            VerificationBadge(verified = true)
                        }
                        Text(
                            text = "Roles are protected by server-side access policies and cannot be altered from the frontend.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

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

        // Privacy Policy & Terms and Conditions Card
        WorkBridgeCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Legal, Privacy & Terms", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { onOpenLegal(LegalDocType.PRIVACY_POLICY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_privacy_policy_btn")
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Privacy Policy")
                    }
                    FilledTonalButton(
                        onClick = { onOpenLegal(LegalDocType.TERMS_AND_CONDITIONS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_terms_btn")
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Terms & Rules")
                    }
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
            Text(if (isDemoMode) "Exit Demo Mode" else "Sign Out", color = DangerRed)
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showSalaryConverter) {
        SalaryConverterDialog(
            initialCurrency = profile?.currency ?: "USD",
            onDismiss = { showSalaryConverter = false }
        )
    }
}
