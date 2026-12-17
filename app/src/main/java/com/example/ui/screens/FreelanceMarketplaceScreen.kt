package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FreelanceProject
import com.example.data.model.FreelancerProfile
import com.example.data.model.Proposal
import com.example.data.model.ReviewItem
import com.example.data.model.UserProfile
import com.example.data.model.WorkBridgeCatalog
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.SampleDataBadge
import com.example.ui.components.SkillChipsWrap
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkBridgeCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.UiState

@Composable
fun FreelanceMarketplaceScreen(
    currentUserId: String,
    profile: UserProfile?,
    projectsState: UiState<List<FreelanceProject>>,
    freelancersState: UiState<List<FreelancerProfile>>,
    myProposalsState: UiState<List<Proposal>>,
    clientProposalsState: UiState<List<Proposal>>,
    reviewsState: UiState<List<ReviewItem>>,
    isBusy: Boolean,
    onCreateProject: (FreelanceProject, () -> Unit) -> Unit,
    onSaveFreelancerProfile: (FreelancerProfile, () -> Unit) -> Unit,
    onSubmitProposal: (FreelanceProject, String, Long, Long, () -> Unit) -> Unit,
    onUpdateProposalStatus: (String, String) -> Unit,
    onSubmitReview: (String, Long, String, () -> Unit) -> Unit,
    onMessageUser: (String, String, String, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("All") }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var showEditServiceDialog by remember { mutableStateOf(false) }
    var proposalTargetProject by remember { mutableStateOf<FreelanceProject?>(null) }
    var reviewTargetFreelancer by remember { mutableStateOf<FreelancerProfile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Projects") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Talent") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Proposals") })
        }

        // Action & Notice Strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showCreateProjectDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("post_freelance_project_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Post Project", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showEditServiceDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_freelancer_profile_btn")
                    ) {
                        Icon(Icons.Filled.PersonOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("My Service", maxLines = 1)
                    }
                }

                if (selectedTab != 2) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (listOf("All") + WorkBridgeCatalog.freelanceCategories).forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                Text(
                    text = "Milestone terms are agreed on WorkBridge; financial payouts occur outside the app until payment compliance is enabled.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (selectedTab) {
            0 -> {
                when (projectsState) {
                    is UiState.Loading -> BoxLoading()
                    is UiState.Error -> Box(projectsState.message)
                    is UiState.Success -> {
                        val filtered = projectsState.data.filter {
                            selectedCategory == "All" || it.category == selectedCategory
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Handyman,
                                        title = "No freelance projects in this category",
                                        message = "Post a project above or switch categories."
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { proj ->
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
                                                Text(
                                                    proj.category,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                                if (proj.sampleProject) SampleDataBadge()
                                            }
                                            Text(proj.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "Client: ${proj.ownerName} · Budget: ${proj.budgetDisplay()}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TealAccent
                                            )
                                            Text(proj.description, style = MaterialTheme.typography.bodySmall)
                                            if (proj.milestones.isNotEmpty()) {
                                                Text(
                                                    "Milestones: ${proj.milestones.joinToString(" -> ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            SkillChipsWrap(proj.skills)
                                            if (proj.ownerId != currentUserId) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { proposalTargetProject = proj },
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text("Submit Proposal") }
                                                    OutlinedButton(
                                                        onClick = {
                                                            onMessageUser(
                                                                proj.ownerId,
                                                                proj.ownerName,
                                                                proj.title,
                                                                "Hi ${proj.ownerName}, I'd love to discuss your project: ${proj.title}."
                                                            )
                                                        }
                                                    ) {
                                                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = "Message client")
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
            1 -> {
                val reviews = (reviewsState as? UiState.Success)?.data ?: emptyList()
                when (freelancersState) {
                    is UiState.Loading -> BoxLoading()
                    is UiState.Error -> Box(freelancersState.message)
                    is UiState.Success -> {
                        val filtered = freelancersState.data.filter {
                            selectedCategory == "All" || it.category == selectedCategory
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.PersonOutline,
                                        title = "No freelancer profiles yet",
                                        message = "Tap 'My Service' above to publish your freelance offering globally."
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { fp ->
                                    val fpReviews = reviews.filter { it.targetUserId == fp.ownerId }
                                    val avg = if (fpReviews.isNotEmpty()) fpReviews.map { it.rating }.average() else fp.ratingAvg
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
                                                    Text(fp.displayName, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        "${fp.serviceTitle} · ${fp.category}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                                Surface(
                                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                                    shape = MaterialTheme.shapes.small
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Star,
                                                            contentDescription = "Rating",
                                                            tint = WarningAmber,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            text = if (fpReviews.isEmpty() && fp.reviewCount == 0L) "New"
                                                            else "%.1f (%d)".format(avg, fpReviews.size),
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                "${fp.currency} ${fp.hourlyRate}/hr · ${fp.country.ifBlank { "Global Remote" }}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TealAccent
                                            )
                                            if (fp.bio.isNotBlank()) {
                                                Text(fp.bio, style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (fp.portfolioLinks.isNotEmpty()) {
                                                Text(
                                                    "Portfolio: ${fp.portfolioLinks.joinToString(", ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                            SkillChipsWrap(fp.skills)
                                            if (fp.ownerId != currentUserId) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            onMessageUser(
                                                                fp.ownerId,
                                                                fp.displayName,
                                                                fp.serviceTitle,
                                                                "Hi ${fp.displayName}, I saw your ${fp.serviceTitle} service on WorkBridge."
                                                            )
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Message")
                                                    }
                                                    FilledTonalButton(
                                                        onClick = { reviewTargetFreelancer = fp },
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Review")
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
            else -> {
                val mine = (myProposalsState as? UiState.Success)?.data ?: emptyList()
                val incoming = (clientProposalsState as? UiState.Success)?.data ?: emptyList()
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Incoming Proposals (As Client)", style = MaterialTheme.typography.titleMedium)
                    }
                    if (incoming.isEmpty()) {
                        item {
                            Text(
                                "No incoming proposals on your freelance projects yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(incoming, key = { "in_${it.id}" }) { p ->
                            ProposalCard(
                                proposal = p,
                                isClientView = true,
                                onUpdateStatus = { st -> onUpdateProposalStatus(p.id, st) }
                            )
                        }
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Submitted Proposals (As Freelancer)", style = MaterialTheme.typography.titleMedium)
                    }
                    if (mine.isEmpty()) {
                        item {
                            Text(
                                "You haven't submitted any freelance proposals yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(mine, key = { "out_${it.id}" }) { p ->
                            ProposalCard(
                                proposal = p,
                                isClientView = false,
                                onUpdateStatus = { st -> onUpdateProposalStatus(p.id, st) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateProjectDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(WorkBridgeCatalog.freelanceCategories.first()) }
        var desc by remember { mutableStateOf("") }
        var budgetMin by remember { mutableStateOf("200") }
        var budgetMax by remember { mutableStateOf("600") }
        var currency by remember { mutableStateOf(profile?.currency ?: "USD") }
        var skillsRaw by remember { mutableStateOf("") }
        var milestonesRaw by remember { mutableStateOf("Discovery (30%), Delivery (70%)") }

        AlertDialog(
            onDismissRequest = { showCreateProjectDialog = false },
            title = { Text("Post Freelance Project") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Project Title") }, singleLine = true)
                    DropdownSelector("Category", WorkBridgeCatalog.freelanceCategories, category, { category = it })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Scope & Deliverables") }, minLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = budgetMin,
                            onValueChange = { budgetMin = it.filter { c -> c.isDigit() } },
                            label = { Text("Min") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = budgetMax,
                            onValueChange = { budgetMax = it.filter { c -> c.isDigit() } },
                            label = { Text("Max") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    DropdownSelector("Currency", WorkBridgeCatalog.currencies, currency, { currency = it })
                    OutlinedTextField(value = skillsRaw, onValueChange = { skillsRaw = it }, label = { Text("Skills (comma separated)") })
                    OutlinedTextField(value = milestonesRaw, onValueChange = { milestonesRaw = it }, label = { Text("Milestones (comma separated)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateProject(
                            FreelanceProject(
                                ownerName = profile?.displayName ?: "WorkBridge Client",
                                title = title,
                                category = category,
                                description = desc,
                                budgetMin = budgetMin.toLongOrNull() ?: 0L,
                                budgetMax = budgetMax.toLongOrNull() ?: 0L,
                                currency = currency,
                                skills = skillsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                milestones = milestonesRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            )
                        ) { showCreateProjectDialog = false }
                    },
                    enabled = !isBusy && title.trim().length >= 2 && desc.trim().length >= 10
                ) { Text("Publish") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProjectDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditServiceDialog) {
        var serviceTitle by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(WorkBridgeCatalog.freelanceCategories.first()) }
        var bio by remember { mutableStateOf(profile?.bio ?: "") }
        var rate by remember { mutableStateOf("25") }
        var currency by remember { mutableStateOf(profile?.currency ?: "USD") }
        var skillsRaw by remember { mutableStateOf(profile?.skills?.joinToString(", ") ?: "") }
        var portfolioRaw by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEditServiceDialog = false },
            title = { Text("Freelancer Service Profile") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = serviceTitle, onValueChange = { serviceTitle = it }, label = { Text("Service Title (e.g. Android & AI Freelancer)") })
                    DropdownSelector("Category", WorkBridgeCatalog.freelanceCategories, category, { category = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rate,
                            onValueChange = { rate = it.filter { c -> c.isDigit() } },
                            label = { Text("Hourly Rate") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        DropdownSelector("Currency", WorkBridgeCatalog.currencies, currency, { currency = it }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Service Bio") }, minLines = 3)
                    OutlinedTextField(value = skillsRaw, onValueChange = { skillsRaw = it }, label = { Text("Skills (comma separated)") })
                    OutlinedTextField(value = portfolioRaw, onValueChange = { portfolioRaw = it }, label = { Text("Portfolio Links (comma separated)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveFreelancerProfile(
                            FreelancerProfile(
                                displayName = profile?.displayName ?: "Freelancer",
                                serviceTitle = serviceTitle,
                                category = category,
                                bio = bio,
                                hourlyRate = rate.toLongOrNull() ?: 0L,
                                currency = currency,
                                country = profile?.country ?: "Global / Remote",
                                skills = skillsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                portfolioLinks = portfolioRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            )
                        ) { showEditServiceDialog = false }
                    },
                    enabled = !isBusy && serviceTitle.trim().length >= 2
                ) { Text("Save Service") }
            },
            dismissButton = {
                TextButton(onClick = { showEditServiceDialog = false }) { Text("Cancel") }
            }
        )
    }

    proposalTargetProject?.let { proj ->
        var bid by remember { mutableStateOf(proj.budgetMin.takeIf { it > 0 }?.toString() ?: "300") }
        var days by remember { mutableStateOf("7") }
        var cover by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { proposalTargetProject = null },
            title = { Text("Proposal for ${proj.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bid,
                            onValueChange = { bid = it.filter { c -> c.isDigit() } },
                            label = { Text("Bid (${proj.currency})") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = days,
                            onValueChange = { days = it.filter { c -> c.isDigit() } },
                            label = { Text("Days") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = cover,
                        onValueChange = { cover = it },
                        label = { Text("Proposal & Approach") },
                        minLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitProposal(
                            proj,
                            cover,
                            bid.toLongOrNull() ?: 0L,
                            days.toLongOrNull() ?: 7L
                        ) { proposalTargetProject = null }
                    },
                    enabled = !isBusy && cover.trim().length >= 5
                ) { Text("Send Proposal") }
            },
            dismissButton = {
                TextButton(onClick = { proposalTargetProject = null }) { Text("Cancel") }
            }
        )
    }

    reviewTargetFreelancer?.let { fp ->
        var rating by remember { mutableLongStateOf(5L) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewTargetFreelancer = null },
            title = { Text("Review ${fp.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Rating",
                        options = listOf("5", "4", "3", "2", "1"),
                        selected = rating.toString(),
                        onSelected = { rating = it.toLongOrNull() ?: 5L }
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Feedback") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSubmitReview(fp.ownerId, rating, comment) { reviewTargetFreelancer = null } },
                    enabled = comment.trim().length >= 2
                ) { Text("Publish Review") }
            },
            dismissButton = {
                TextButton(onClick = { reviewTargetFreelancer = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProposalCard(
    proposal: Proposal,
    isClientView: Boolean,
    onUpdateStatus: (String) -> Unit
) {
    val isTerminal = proposal.status in listOf("ACCEPTED", "REJECTED", "WITHDRAWN")
    val pillColors = when (proposal.status) {
        "ACCEPTED" -> SuccessGreenContainer to SuccessGreen
        "SHORTLISTED" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> WarningAmberContainer to WarningAmber
    }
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
                Text(proposal.projectTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                StatusPill(proposal.status, pillColors.first, pillColors.second)
            }
            Text(
                "${if (isClientView) "From: ${proposal.freelancerName} · " else ""}${proposal.currency} ${proposal.bidAmount} · ${proposal.deliveryDays} days",
                style = MaterialTheme.typography.labelMedium,
                color = TealAccent
            )
            Text(proposal.coverLetter, style = MaterialTheme.typography.bodySmall)
            if (!isTerminal) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isClientView) {
                        FilledTonalButton(onClick = { onUpdateStatus("SHORTLISTED") }) { Text("Shortlist") }
                        Button(onClick = { onUpdateStatus("ACCEPTED") }) { Text("Accept") }
                        TextButton(onClick = { onUpdateStatus("REJECTED") }) { Text("Reject") }
                    } else {
                        OutlinedButton(onClick = { onUpdateStatus("WITHDRAWN") }) { Text("Withdraw") }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun Box(message: String) {
    Column(modifier = Modifier.padding(16.dp)) {
        ErrorBannerCard(message)
    }
}
