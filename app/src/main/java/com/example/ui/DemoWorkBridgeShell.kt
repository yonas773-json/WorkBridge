package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ApplicationStatus
import com.example.data.model.JobListing
import com.example.data.model.WorkBridgeCatalog
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettingsState
import com.example.ui.screens.AiCareerAssistantScreen
import com.example.ui.screens.ApplicationsScreen
import com.example.ui.screens.CvBuilderScreen
import com.example.ui.screens.DashboardHomeScreen
import com.example.ui.screens.EmployerHubScreen
import com.example.ui.screens.FreelanceMarketplaceScreen
import com.example.ui.screens.JobsMarketplaceScreen
import com.example.ui.screens.LegalDocType
import com.example.ui.screens.MessagesNotificationsScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.UserSettingsScreen
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

@Composable
internal fun DemoWorkBridgeShell(
    initialTarget: String,
    prefsRepo: UserPreferencesRepository,
    settings: UserSettingsState,
    onAuthSuccess: () -> Unit,
    onExitDemo: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val demo = remember { DemoWorkspaceHolder(scope) }

    val profile by demo.profile.collectAsStateWithLifecycle()
    val companies by demo.companies.collectAsStateWithLifecycle()
    val jobs by demo.jobs.collectAsStateWithLifecycle()
    val savedJobs by demo.savedJobs.collectAsStateWithLifecycle()
    val applications by demo.applications.collectAsStateWithLifecycle()
    val resumes by demo.resumes.collectAsStateWithLifecycle()
    val freelanceProjects by demo.freelanceProjects.collectAsStateWithLifecycle()
    val freelancerProfiles by demo.freelancerProfiles.collectAsStateWithLifecycle()
    val proposals by demo.proposals.collectAsStateWithLifecycle()
    val reviews by demo.reviews.collectAsStateWithLifecycle()
    val conversations by demo.conversations.collectAsStateWithLifecycle()
    val notifications by demo.notifications.collectAsStateWithLifecycle()
    val filters by demo.filters.collectAsStateWithLifecycle()
    val actionMessage by demo.actionMessage.collectAsStateWithLifecycle()
    val chatTurns by demo.chatTurns.collectAsStateWithLifecycle()
    val chatStreamingState by demo.chatStreamingState.collectAsStateWithLifecycle()
    val aiToolState by demo.aiToolState.collectAsStateWithLifecycle()
    val jobMatchState by demo.jobMatchState.collectAsStateWithLifecycle()
    val scamRiskState by demo.scamRiskState.collectAsStateWithLifecycle()
    val cvSuggestionState by demo.cvSuggestionState.collectAsStateWithLifecycle()
    val aiSearchState by demo.aiSearchState.collectAsStateWithLifecycle()
    val aiJobDraftState by demo.aiJobDraftState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            demo.clearMessage()
        }
    }

    var currentTab by rememberSaveable(initialTarget) {
        mutableStateOf(
            when (initialTarget) {
                "jobs" -> MainTab.JOBS
                "freelance" -> MainTab.FREELANCE
                "ai" -> MainTab.AI
                else -> MainTab.HOME
            }
        )
    }
    var overlayRoute by rememberSaveable(initialTarget) {
        mutableStateOf(
            if (initialTarget == "employer") OverlayRoute.EMPLOYER_HUB else OverlayRoute.NONE
        )
    }
    var activeLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }
    var pendingSelectedJob by remember { mutableStateOf<JobListing?>(null) }

    val unreadNotifs = notifications.count { !it.read }
    val showChrome = overlayRoute == OverlayRoute.NONE && activeLegalDoc == null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && showChrome) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = WorkBridgeCatalog.localizedNavLabel(settings.languageCode, tab.key)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    val iconVec = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == MainTab.MESSAGES && unreadNotifs > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadNotifs.coerceAtMost(99).toString()) } }) {
                                            Icon(iconVec, contentDescription = label)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = label)
                                    }
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("demo_nav_${tab.key}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Demo Workspace (Local Preview · Sample Data)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(
                                onClick = onExitDemo,
                                modifier = Modifier.testTag("demo_sign_in_banner_btn")
                            ) {
                                Text("Sign In")
                            }
                        }
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (useRail && showChrome) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = WorkBridgeCatalog.localizedNavLabel(settings.languageCode, tab.key)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        val iconVec = if (selected) tab.selectedIcon else tab.unselectedIcon
                                        if (tab == MainTab.MESSAGES && unreadNotifs > 0) {
                                            BadgedBox(badge = { Badge { Text(unreadNotifs.coerceAtMost(99).toString()) } }) {
                                                Icon(iconVec, contentDescription = label)
                                            }
                                        } else {
                                            Icon(iconVec, contentDescription = label)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("demo_rail_${tab.key}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 960.dp)
                                .fillMaxSize()
                        ) {
                            val legalDoc = activeLegalDoc
                            if (legalDoc != null) {
                                com.example.ui.screens.LegalDocumentScreen(
                                    docType = legalDoc,
                                    alreadyAccepted = settings.acceptedLegalPolicy,
                                    onBack = { activeLegalDoc = null },
                                    onAccept = {
                                        scope.launch { prefsRepo.setAcceptedLegalPolicy(true) }
                                        demo.showMessage("${legalDoc.title} accepted.")
                                    }
                                )
                            } else {
                                when (overlayRoute) {
                                    OverlayRoute.USER_SETTINGS -> {
                                        UserSettingsScreen(
                                            profile = profile,
                                            isDemoMode = true,
                                            settings = settings,
                                            onBack = { overlayRoute = OverlayRoute.NONE },
                                            onChangeTheme = { mode -> scope.launch { prefsRepo.setThemeMode(mode) } },
                                            onChangeLanguage = { code -> scope.launch { prefsRepo.setLanguageCode(code) } },
                                            onChangeCurrency = { curr -> scope.launch { prefsRepo.setPreferredCurrency(curr) } },
                                            onToggleJobAlerts = { v -> scope.launch { prefsRepo.setJobAlertsEnabled(v) } },
                                            onToggleInterviewAlerts = { v -> scope.launch { prefsRepo.setInterviewAlertsEnabled(v) } },
                                            onToggleMessageAlerts = { v -> scope.launch { prefsRepo.setMessageAlertsEnabled(v) } },
                                            onTogglePublicProfile = { v -> scope.launch { prefsRepo.setPublicTalentProfile(v) } },
                                            onToggleRecruiterMessages = { v -> scope.launch { prefsRepo.setAllowRecruiterMessages(v) } },
                                            onToggleAiMatching = { v -> scope.launch { prefsRepo.setAiSkillMatchingEnabled(v) } },
                                            onToggleLowBandwidth = { v -> scope.launch { prefsRepo.setLowBandwidthMode(v) } },
                                            onOpenLegal = { doc -> activeLegalDoc = doc },
                                            onAuthSuccess = onAuthSuccess,
                                            onAuthMessage = { msg -> demo.showMessage(msg) },
                                            onSignOut = onExitDemo
                                        )
                                    }
                                    OverlayRoute.CV_BUILDER -> {
                                        CvBuilderScreen(
                                            profile = profile,
                                            resumesState = UiState.Success(resumes),
                                            cvSuggestionState = cvSuggestionState,
                                            isBusy = false,
                                            onBack = {
                                                demo.clearCvSuggestion()
                                                overlayRoute = OverlayRoute.NONE
                                            },
                                            onSaveResume = { resume -> demo.saveResume(resume) },
                                            onDeleteResume = { id -> demo.deleteResume(id) },
                                            onImproveWithAi = { resume, role -> demo.improveCv(resume, role) },
                                            onClearSuggestion = { demo.clearCvSuggestion() },
                                            onMessage = { msg -> demo.showMessage(msg) }
                                        )
                                    }
                                    OverlayRoute.EMPLOYER_HUB -> {
                                        EmployerHubScreen(
                                            profile = profile,
                                            myCompaniesState = UiState.Success(companies.filter { it.ownerId == demo.demoUid }),
                                            myJobsState = UiState.Success(jobs.filter { it.ownerId == demo.demoUid }),
                                            employerAppsState = UiState.Success(applications),
                                            scamRiskState = scamRiskState,
                                            isBusy = false,
                                            onBack = {
                                                demo.clearJobAnalyses()
                                                overlayRoute = OverlayRoute.NONE
                                            },
                                            onCreateCompany = { comp, onDone -> demo.createCompany(comp, onDone) },
                                            onPublishJob = { job, onDone -> demo.publishJob(job, onDone) },
                                            onUpdateJobStatus = { jobId, status -> demo.updateJobStatus(jobId, status) },
                                            onDeleteJob = { jobId -> demo.deleteJob(jobId) },
                                            onCheckJobScam = { t, c, d -> demo.checkScamRisk(t, c, d) }
                                        )
                                    }
                                    OverlayRoute.ADMIN_DASHBOARD -> {
                                        overlayRoute = OverlayRoute.NONE
                                    }
                                    OverlayRoute.NONE -> {
                                        when (currentTab) {
                                            MainTab.HOME -> {
                                                DashboardHomeScreen(
                                                    profile = profile,
                                                    jobs = jobs,
                                                    savedJobs = savedJobs,
                                                    myApplications = applications,
                                                    employerApplications = applications,
                                                    myJobs = jobs.filter { it.ownerId == demo.demoUid },
                                                    myCompanies = companies.filter { it.ownerId == demo.demoUid },
                                                    freelanceProjects = freelanceProjects,
                                                    myProposals = proposals,
                                                    notifications = notifications,
                                                    staffRole = null,
                                                    isBusy = false,
                                                    onNavigateToJobs = { currentTab = MainTab.JOBS },
                                                    onSelectJob = { job ->
                                                        pendingSelectedJob = job
                                                        currentTab = MainTab.JOBS
                                                    },
                                                    onNavigateToFreelance = { currentTab = MainTab.FREELANCE },
                                                    onNavigateToAi = { currentTab = MainTab.AI },
                                                    onNavigateToApplications = { currentTab = MainTab.APPLICATIONS },
                                                    onNavigateToCvBuilder = { overlayRoute = OverlayRoute.CV_BUILDER },
                                                    onNavigateToEmployerHub = { overlayRoute = OverlayRoute.EMPLOYER_HUB },
                                                    onNavigateToAdmin = {},
                                                    onNavigateToProfile = { currentTab = MainTab.PROFILE },
                                                    onOpenSettings = { overlayRoute = OverlayRoute.USER_SETTINGS },
                                                    onOpenLegal = { doc -> activeLegalDoc = doc },
                                                    onLoadSampleData = { demo.uploadVerifiedJobsPack() }
                                                )
                                            }
                                            MainTab.JOBS -> {
                                                JobsMarketplaceScreen(
                                                    jobsState = UiState.Success(jobs),
                                                    savedJobs = savedJobs,
                                                    resumes = resumes,
                                                    filters = filters,
                                                    jobMatchState = jobMatchState,
                                                    scamRiskState = scamRiskState,
                                                    aiSearchState = aiSearchState,
                                                    aiJobDraftState = aiJobDraftState,
                                                    isBusy = false,
                                                    initialSelectedJob = pendingSelectedJob,
                                                    onConsumeInitialJob = { pendingSelectedJob = null },
                                                    onUpdateFilters = { demo.updateFilters(it) },
                                                    onLoadMore = { demo.loadMoreJobs() },
                                                    onToggleSave = { job, saved -> demo.toggleSaveJob(job, saved) },
                                                    onApply = { job, resumeId, cover, onDone ->
                                                        demo.applyToJob(job, resumeId, cover, onDone)
                                                    },
                                                    onAnalyzeMatch = { job -> demo.analyzeJobMatch(job) },
                                                    onCheckScamRisk = { job -> demo.checkScamRisk(job.title, job.companyName, job.description) },
                                                    onClearAnalyses = { demo.clearJobAnalyses() },
                                                    onReportJob = { job, reason, _, _ ->
                                                        demo.showMessage("Report submitted for ${job.title} ($reason) in Demo Mode.")
                                                    },
                                                    onMessageEmployer = { job, text ->
                                                        demo.startOrSendMessage(
                                                            recipientId = job.ownerId,
                                                            recipientName = job.companyName,
                                                            contextTitle = job.title,
                                                            body = text
                                                        ) {
                                                            currentTab = MainTab.MESSAGES
                                                        }
                                                    },
                                                    onLoadSampleData = { demo.uploadVerifiedJobsPack() },
                                                    onAiSearch = { q -> demo.runAiJobSearch(q) },
                                                    onClearAiSearch = { demo.clearAiJobSearch() },
                                                    onQuickUploadJob = { compName, job, onDone ->
                                                        demo.quickUploadJob(compName, job, verifiedBadge = true, onDone = onDone)
                                                    },
                                                    onParseJobWithAi = { raw -> demo.parseJobTextWithAi(raw) },
                                                    onClearAiJobDraft = { demo.clearAiJobDraft() }
                                                )
                                            }
                                            MainTab.FREELANCE -> {
                                                FreelanceMarketplaceScreen(
                                                    currentUserId = demo.demoUid,
                                                    profile = profile,
                                                    projectsState = UiState.Success(freelanceProjects),
                                                    freelancersState = UiState.Success(freelancerProfiles),
                                                    myProposalsState = UiState.Success(proposals.filter { it.freelancerId == demo.demoUid }),
                                                    clientProposalsState = UiState.Success(proposals.filter { it.clientId == demo.demoUid }),
                                                    reviewsState = UiState.Success(reviews),
                                                    isBusy = false,
                                                    onCreateProject = { proj, onDone -> demo.createFreelanceProject(proj, onDone) },
                                                    onSaveFreelancerProfile = { fp, onDone -> demo.saveFreelancerProfile(fp, onDone) },
                                                    onSubmitProposal = { proj, cover, bid, days, onDone ->
                                                        demo.submitProposal(proj, cover, bid, days, onDone)
                                                    },
                                                    onUpdateProposalStatus = { propId, status ->
                                                        demo.updateProposalStatus(propId, status)
                                                    },
                                                    onSubmitReview = { targetUid, rating, comment, onDone ->
                                                        demo.submitReview(targetUid, rating, comment, onDone)
                                                    },
                                                    onMessageUser = { targetUid, targetName, title, text ->
                                                        demo.startOrSendMessage(
                                                            recipientId = targetUid,
                                                            recipientName = targetName,
                                                            contextTitle = title,
                                                            body = text
                                                        ) {
                                                            currentTab = MainTab.MESSAGES
                                                        }
                                                    }
                                                )
                                            }
                                            MainTab.AI -> {
                                                AiCareerAssistantScreen(
                                                    profile = profile,
                                                    jobs = jobs,
                                                    chatTurns = chatTurns,
                                                    chatStreamingState = chatStreamingState,
                                                    toolState = aiToolState,
                                                    onSendChat = { msg -> demo.sendAiChat(msg) },
                                                    onRunTool = { prompt -> demo.runAiTool(prompt) }
                                                )
                                            }
                                            MainTab.APPLICATIONS -> {
                                                ApplicationsScreen(
                                                    profile = profile,
                                                    myAppsState = UiState.Success(applications),
                                                    employerAppsState = UiState.Success(applications),
                                                    savedJobsState = UiState.Success(savedJobs),
                                                    onWithdrawApplication = { app ->
                                                        demo.updateApplicationStatus(app, ApplicationStatus.WITHDRAWN, null, null)
                                                    },
                                                    onUpdateApplicationStatus = { app, status, notes, interview ->
                                                        demo.updateApplicationStatus(app, status, notes, interview)
                                                    },
                                                    onRemoveSavedJob = { saved ->
                                                        demo.toggleSaveJob(
                                                            JobListing(id = saved.jobId, title = saved.jobTitle, companyName = saved.companyName),
                                                            currentlySaved = true
                                                        )
                                                    },
                                                    onMessageUser = { targetUid, targetName, title, text ->
                                                        demo.startOrSendMessage(
                                                            recipientId = targetUid,
                                                            recipientName = targetName,
                                                            contextTitle = title,
                                                            body = text
                                                        ) {
                                                            currentTab = MainTab.MESSAGES
                                                        }
                                                    },
                                                    onOpenEmployerHub = { overlayRoute = OverlayRoute.EMPLOYER_HUB }
                                                )
                                            }
                                            MainTab.MESSAGES -> {
                                                MessagesNotificationsScreen(
                                                    currentUserId = demo.demoUid,
                                                    conversationsState = UiState.Success(conversations),
                                                    notificationsState = UiState.Success(notifications),
                                                    observeMessages = { convId -> demo.observeMessages(convId) },
                                                    onSendMessage = { conv, body, attachment ->
                                                        demo.sendMessageInConversation(conv, body, attachment)
                                                    },
                                                    onMarkNotificationRead = { notifId -> demo.markNotificationRead(notifId) }
                                                )
                                            }
                                            MainTab.PROFILE -> {
                                                ProfileSettingsScreen(
                                                    profile = profile,
                                                    themeMode = settings.themeMode,
                                                    languageCode = settings.languageCode,
                                                    staffRole = null,
                                                    isDemoMode = true,
                                                    isBusy = false,
                                                    onSaveProfile = { updated -> demo.saveProfile(updated) },
                                                    onChangeTheme = { mode -> scope.launch { prefsRepo.setThemeMode(mode) } },
                                                    onChangeLanguage = { code -> scope.launch { prefsRepo.setLanguageCode(code) } },
                                                    onOpenCvBuilder = { overlayRoute = OverlayRoute.CV_BUILDER },
                                                    onOpenEmployerHub = { overlayRoute = OverlayRoute.EMPLOYER_HUB },
                                                    onOpenUserSettings = { overlayRoute = OverlayRoute.USER_SETTINGS },
                                                    onOpenLegal = { doc -> activeLegalDoc = doc },
                                                    onOpenAdminDashboard = {},
                                                    onAuthSuccess = onAuthSuccess,
                                                    onAuthError = { msg -> demo.showMessage(msg) },
                                                    onSignOut = onExitDemo
                                                )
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
}
