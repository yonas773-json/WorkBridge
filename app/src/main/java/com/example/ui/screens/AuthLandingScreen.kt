package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.repository.GoogleSignInButton
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.openAddGoogleAccountSettings
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.TealAccent

@Composable
fun AuthLandingScreen(
    onAuthSuccess: () -> Unit,
    onEnterDemo: (String) -> Unit,
    onOpenLegal: (LegalDocType) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Brand Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DeepNavy, Color(0xFF163A5F), ElectricBlue)
                        )
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_bridge),
                    contentDescription = "WorkBridge global opportunity network",
                    contentScale = ContentScale.Crop,
                    alpha = 0.42f,
                    modifier = Modifier.matchParentSize()
                )
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_workbridge_icon),
                            contentDescription = "WorkBridge logo",
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "WORKBRIDGE",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "GLOBAL OPPORTUNITIES PLATFORM",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF99F6E4)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Connecting Talent.\nCreating Opportunities.",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Access international remote jobs, freelance projects, AI career mentorship, and verified employers—wherever you live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }

            // Sign-In & Preview Access Card
            WorkBridgeCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Start your global journey",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sign in with Google to sync your profile, CVs, and applications, or explore the full interactive workspace immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (errorMessage != null) {
                        ErrorBannerCard(message = errorMessage!!)
                        TextButton(
                            onClick = {
                                if (!openAddGoogleAccountSettings(context)) {
                                    errorMessage = "Please add a Google account in your device's Settings > Accounts, or use Demo Workspace below."
                                }
                            }
                        ) {
                            Text("Open Device Google Account Settings")
                        }
                    }

                    GoogleSignInButton(
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> errorMessage = msg }
                    )

                    OutlinedButton(
                        onClick = { onEnterDemo("home") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("explore_demo_workspace_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Explore Demo Workspace (No Login Needed)")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Protected",
                            tint = TealAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Zero-trust role isolation · Scam protection · Multi-currency support",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Clickable Platform Capabilities Grid
            Text(
                text = "Tap any capability to explore",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureHighlightTile(
                    icon = Icons.Filled.WorkOutline,
                    title = "Global Jobs",
                    subtitle = "Remote, hybrid & local vacancies",
                    onClick = { onEnterDemo("jobs") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("landing_tile_jobs")
                )
                FeatureHighlightTile(
                    icon = Icons.Filled.Language,
                    title = "Freelance",
                    subtitle = "Proposals, milestones & ratings",
                    onClick = { onEnterDemo("freelance") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("landing_tile_freelance")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureHighlightTile(
                    icon = Icons.Filled.AutoAwesome,
                    title = "AI Career Mentor",
                    subtitle = "CVs, cover letters & interviews",
                    onClick = { onEnterDemo("ai") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("landing_tile_ai")
                )
                FeatureHighlightTile(
                    icon = Icons.Filled.BusinessCenter,
                    title = "Employer Hub",
                    subtitle = "Verified hiring & analytics",
                    onClick = { onEnterDemo("employer") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("landing_tile_employer")
                )
            }

            // Legal Footer Links
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { onOpenLegal(LegalDocType.PRIVACY_POLICY) },
                    modifier = Modifier.testTag("landing_privacy_policy_btn")
                ) {
                    Text("Privacy Policy")
                }
                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(
                    onClick = { onOpenLegal(LegalDocType.TERMS_AND_CONDITIONS) },
                    modifier = Modifier.testTag("landing_terms_btn")
                ) {
                    Text("Terms & Conditions")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FeatureHighlightTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
