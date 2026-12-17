package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.ui.components.DropdownSelector

@Composable
fun OnboardingProfileScreen(
    currentUserId: String,
    initialName: String,
    initialEmail: String,
    initialPhotoUrl: String,
    isVerifiedAdmin: Boolean,
    isBusy: Boolean,
    onSaveProfile: (UserProfile) -> Unit
) {
    val availableRoles = remember(isVerifiedAdmin) {
        if (isVerifiedAdmin) UserRole.entries else UserRole.entries.filter { it != UserRole.ADMIN }
    }

    var displayName by remember { mutableStateOf(initialName.ifBlank { "WorkBridge Member" }) }
    var selectedRole by remember {
        mutableStateOf(if (isVerifiedAdmin) UserRole.ADMIN else UserRole.JOB_SEEKER)
    }
    var headline by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Ethiopia") }
    var city by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }
    var timezone by remember { mutableStateOf(WorkBridgeCatalog.timezones.first()) }
    var language by remember { mutableStateOf("en") }
    var skillsRaw by remember { mutableStateOf("Communication, Problem Solving") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Set up your WorkBridge profile",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Choose how you want to use WorkBridge. You can switch roles or update global preferences anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Select your primary role",
                style = MaterialTheme.typography.titleSmall
            )
            availableRoles.forEach { role ->
                val selected = role == selectedRole
                Surface(
                    onClick = { selectedRole = role },
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(role.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                role.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = headline,
                onValueChange = { headline = it },
                label = { Text("Professional Headline (e.g. Full-Stack Developer / Hiring Lead)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DropdownSelector(
                    label = "Country",
                    options = WorkBridgeCatalog.countries,
                    selected = country,
                    onSelected = { country = it },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DropdownSelector(
                    label = "Currency",
                    options = WorkBridgeCatalog.currencies,
                    selected = currency,
                    onSelected = { currency = it },
                    modifier = Modifier.weight(1f)
                )
                DropdownSelector(
                    label = "Language",
                    options = WorkBridgeCatalog.supportedLanguages.map { "${it.code} · ${it.nativeName}" },
                    selected = WorkBridgeCatalog.supportedLanguages.firstOrNull { it.code == language }
                        ?.let { "${it.code} · ${it.nativeName}" } ?: "en · English",
                    onSelected = { chosen -> language = chosen.substringBefore(" ·").trim() },
                    modifier = Modifier.weight(1f)
                )
            }

            DropdownSelector(
                label = "Time Zone",
                options = WorkBridgeCatalog.timezones,
                selected = timezone,
                onSelected = { timezone = it }
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("International Phone (e.g. +251 9...)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = skillsRaw,
                onValueChange = { skillsRaw = it },
                label = { Text("Core Skills (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val skills = skillsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onSaveProfile(
                        UserProfile(
                            userId = currentUserId,
                            displayName = displayName.trim().ifBlank { "WorkBridge Member" },
                            email = initialEmail,
                            phone = phone.trim(),
                            role = selectedRole.name,
                            headline = headline.trim(),
                            country = country,
                            city = city.trim(),
                            currency = currency,
                            timezone = timezone,
                            language = language,
                            skills = skills,
                            photoUrl = initialPhotoUrl
                        )
                    )
                },
                enabled = !isBusy && displayName.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("complete_onboarding_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Launch WorkBridge Dashboard")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
