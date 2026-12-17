package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.ai.GeminiCareerRepository
import com.example.data.model.ApplicationStatus
import com.example.data.model.JobListing
import com.example.data.model.ThemeMode
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettingsState
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.UserContentRepository
import com.example.data.repository.signOut
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.screens.AiCareerAssistantScreen
import com.example.ui.screens.ApplicationsScreen
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.CvBuilderScreen
import com.example.ui.screens.DashboardHomeScreen
import com.example.ui.screens.EmployerHubScreen
import com.example.ui.screens.FreelanceMarketplaceScreen
import com.example.ui.screens.JobsMarketplaceScreen
import com.example.ui.screens.LegalDocType
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.MessagesNotificationsScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SuperAdminDashboardScreen
import com.example.ui.screens.UserSettingsScreen
import com.example.ui.theme.WorkBridgeTheme
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkBridgeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

internal enum class MainTab(
    val key: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Filled.Home, Icons.Outlined.Home),
    JOBS("jobs", Icons.Filled.Work, Icons.Outlined.WorkOutline),
    FREELANCE("freelance", Icons.Filled.Handyman, Icons.Outlined.Handyman),
    AI("ai", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    APPLICATIONS("applications", Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
    MESSAGES("messages", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    PROFILE("profile", Icons.Filled.Person, Icons.Outlined.PersonOutline)
}

internal enum class OverlayRoute {
    NONE,
    CV_BUILDER,
    EMPLOYER_HUB,
    ADMIN_DASHBOARD,
    USER_SETTINGS
}

@Composable
fun WorkBridgeRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { UserPreferencesRepository(context.applicationContext) }
    val settings by prefsRepo.settings.collectAsStateWithLifecycle(initialValue = UserSettingsState())

    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isDemoMode by rememberSaveable { mutableStateOf(false) }
    var demoInitialTarget by rememberSaveable { mutableStateOf("home") }
    var preAuthLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isDemoMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    WorkBridgeTheme(darkTheme = useDarkTheme) {
        val signedInUser = currentUser
        if (signedInUser == null) {
            val legalDoc = preAuthLegalDoc
            if (legalDoc != null) {
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        LegalDocumentScreen(
                            docType = legalDoc,
                            alreadyAccepted = settings.acceptedLegalPolicy,
                            onBack = { preAuthLegalDoc = null },
                            onAccept = {
                                scope.launch { prefsRepo.setAcceptedLegalPolicy(true) }
                            }
                        )
                    }
                }
            } else if (isDemoMode) {
                DemoWorkBridgeShell(
                    initialTarget = demoInitialTarget,
                    prefsRepo = prefsRepo,
                    settings = settings,
                    onAuthSuccess = {
                        isDemoMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onExitDemo = { isDemoMode = false }
                )
            } else {
                AuthLandingScreen(
                    onAuthSuccess = {
                        isDemoMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onEnterDemo = { target ->
                        demoInitialTarget = target
                        isDemoMode = true
                    },
                    onOpenLegal = { doc -> preAuthLegalDoc = doc }
                )
            }
        } else {
            key(signedInUser.uid) {
                AuthenticatedWorkBridgeShell(
                    firebaseUser = signedInUser,
                    prefsRepo = prefsRepo,
                    settings = settings
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWorkBridgeShell(
    firebaseUser: FirebaseUser,
    prefsRepo: UserPreferencesRepository,
    settings: UserSettingsState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: WorkBridgeViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                WorkBridgeViewModel(
                    userRepo = UserContentRepository(db, Firebase.auth),
                    marketRepo = MarketplaceRepository(db, Firebase.auth),
                    aiRepo = GeminiCareerRepository(),
                    currentUserId = firebaseUser.uid,
                    currentUserEmail = firebaseUser.email.orEmpty(),
                    currentUserDisplayName = firebaseUser.displayName.orEmpty(),
                    currentUserPhotoUrl = firebaseUser.photoUrl?.toString().orEmpty()
                )
            }
        }
    )

    val staffRole by viewModel.effectiveStaffRole.collectAsStateWithLifecycle()
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val isOwnerEmailPendingMigration = remember(firebaseUser.email, staffRole) {
        firebaseUser.email.equals(WorkBridgeCatalog.OWNER_ADMIN_EMAIL, ignoreCase = true) && staffRole == null
    }
    val dynamicCategories = remember(platformConfig.categories) {
        WorkBridgeCatalog.effectiveJobCategories(platformConfig)
    }

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeJobsState by viewModel.activeJobs.collectAsStateWithLifecycle()
    val myJobsState by viewModel.myJobs.collectAsStateWithLifecycle()
    val savedJobsState by viewModel.savedJobs.collectAsStateWithLifecycle()
    val myAppsState by viewModel.myApplications.collectAsStateWithLifecycle()
    val employerAppsState by viewModel.employerApplications.collectAsStateWithLifecycle()
    val resumesState by viewModel.resumes.collectAsStateWithLifecycle()
    val myCompaniesState by viewModel.myCompanies.collectAsStateWithLifecycle()
    val freelanceProjectsState by viewModel.freelanceProjects.collectAsStateWithLifecycle()
    val freelancerProfilesState by viewModel.freelancerProfiles.collectAsStateWithLifecycle()
    val myProposalsState by viewModel.myProposals.collectAsStateWithLifecycle()
    val clientProposalsState by viewModel.clientProposals.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviews.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReports.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminCompaniesState by viewModel.adminCompanies.collectAsStateWithLifecycle()
    val adminJobsState by viewModel.adminJobs.collectAsStateWithLifecycle()
    val adminAppsState by viewModel.adminApplications.collectAsStateWithLifecycle()
    val adminProjectsState by viewModel.adminFreelanceProjects.collectAsStateWithLifecycle()
    val adminFreelancersState by viewModel.adminFreelancers.collectAsStateWithLifecycle()
    val adminAssignmentsState by viewModel.adminAssignments.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogs.collectAsStateWithLifecycle()

    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val chatTurns by viewModel.chatTurns.collectAsStateWithLifecycle()
    val chatStreamingState by viewModel.chatStreamingState.collectAsStateWithLifecycle()
    val aiToolState by viewModel.aiToolState.collectAsStateWithLifecycle()
    val jobMatchState by viewModel.jobMatchState.collectAsStateWithLifecycle()
    val scamRiskState by viewModel.scamRiskState.collectAsStateWithLifecycle()
    val cvSuggestionState by viewModel.cvSuggestionState.collectAsStateWithLifecycle()
    val aiSearchState by viewModel.aiSearchState.collectAsStateWithLifecycle()
    val aiJobDraftState by viewModel.aiJobDraftState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var overlayRoute by rememberSaveable { mutableStateOf(OverlayRoute.NONE) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }
    var pendingSelectedJob by remember { mutableStateOf<JobListing?>(null) }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Loading your WorkBridge workspace...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ErrorBannerCard(pState.message)
                    OutlinedButton(onClick = { signOut(credentialManager, scope) }) {
                        Text("Sign Out")
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                OnboardingProfileScreen(
                    currentUserId = firebaseUser.uid,
                    initialName = firebaseUser.displayName.orEmpty(),
                    initialEmail = firebaseUser.email.orEmpty(),
                    initialPhotoUrl = firebaseUser.photoUrl?.toString().orEmpty(),
                    isBusy = isBusy,
                    onSaveProfile = { newProfile ->
                        viewModel.saveUserProfile(newProfile, isNew = true) {
                            scope.launch {
                                prefsRepo.setLanguageCode(newProfile.language)
                                prefsRepo.setPreferredCurrency(newProfile.currency)
                            }
                        }
                    }
                )
            } else if ((profile.isSuspended() && staffRole != UserRole.SUPER_ADMIN) ||
                (platformConfig.maintenanceMode && staffRole?.isStaffRole() != true)
            ) {
                val suspended = profile.isSuspended() && staffRole != UserRole.SUPER_ADMIN
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { inner ->
                    val legalDoc = activeLegalDoc
                    if (legalDoc != null) {
                        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
                            LegalDocumentScreen(
                                docType = legalDoc,
                                alreadyAccepted = settings.acceptedLegalPolicy,
                                onBack = { activeLegalDoc = null },
                                onAccept = {
                                    scope.launch { prefsRepo.setAcceptedLegalPolicy(true) }
                                    viewModel.showActionMessage("${legalDoc.title} accepted.")
                                }
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(inner)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.widthIn(max = 480.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                EmptyStateCard(
                                    icon = Icons.Filled.Block,
                                    title = if (suspended) "Account Suspended" else "Scheduled Maintenance",
                                    message = if (suspended) {
                                        "Your WorkBridge account is currently suspended by platform administration. Review our Terms & Rules or sign out."
                                    } else {
                                        "WorkBridge is currently undergoing scheduled maintenance by platform administrators. Please check back shortly."
                                    }
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Button(onClick = { activeLegalDoc = LegalDocType.TERMS_AND_CONDITIONS }) {
                                            Text("View Terms & Rules")
                                        }
                                        OutlinedButton(onClick = { signOut(credentialManager, scope) }) {
                                            Text("Sign Out")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val activeJobs = (activeJobsState as? UiState.Success)?.data ?: emptyList()
                val savedJobs = (savedJobsState as? UiState.Success)?.data ?: emptyList()
                val myApps = (myAppsState as? UiState.Success)?.data ?: emptyList()
                val employerApps = (employerAppsState as? UiState.Success)?.data ?: emptyList()
                val myJobs = (myJobsState as? UiState.Success)?.data ?: emptyList()
                val myCompanies = (myCompaniesState as? UiState.Success)?.data ?: emptyList()
                val freelanceProjects = (freelanceProjectsState as? UiState.Success)?.data ?: emptyList()
                val myProposals = (myProposalsState as? UiState.Success)?.data ?: emptyList()
                val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
                val resumes = (resumesState as? UiState.Success)?.data ?: emptyList()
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
                                            modifier = Modifier.testTag("nav_${tab.key}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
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
                                            modifier = Modifier.testTag("rail_${tab.key}")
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
                                        LegalDocumentScreen(
                                            docType = legalDoc,
                                            alreadyAccepted = settings.acceptedLegalPolicy,
                                            onBack = { activeLegalDoc = null },
                                            onAccept = {
                                                scope.launch { prefsRepo.setAcceptedLegalPolicy(true) }
                                                viewModel.showActionMessage("${legalDoc.title} accepted.")
                                            }
                                        )
                                    } else {
                                        when (overlayRoute) {
                                            OverlayRoute.USER_SETTINGS -> {
                                                UserSettingsScreen(
                                                    profile = profile,
                                                    isDemoMode = false,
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
                                                    onAuthSuccess = {},
                                                    onAuthMessage = { msg -> viewModel.showActionMessage(msg) },
                                                    onSignOut = { signOut(credentialManager, scope) }
                                                )
                                            }
                                            OverlayRoute.CV_BUILDER -> {
                                                CvBuilderScreen(
                                                    profile = profile,
                                                    resumesState = resumesState,
                                                    cvSuggestionState = cvSuggestionState,
                                                    isBusy = isBusy,
                                                    onBack = {
                                                        viewModel.clearCvSuggestion()
                                                        overlayRoute = OverlayRoute.NONE
                                                    },
                                                    onSaveResume = { resume -> viewModel.saveResume(resume) },
                                                    onDeleteResume = { id -> viewModel.deleteResume(id) },
                                                    onImproveWithAi = { resume, role -> viewModel.improveCvWithAi(resume, role) },
                                                    onClearSuggestion = { viewModel.clearCvSuggestion() },
                                                    onMessage = { msg -> viewModel.showActionMessage(msg) }
                                                )
                                            }
                                            OverlayRoute.EMPLOYER_HUB -> {
                                                EmployerHubScreen(
                                                    profile = profile,
                                                    myCompaniesState = myCompaniesState,
                                                    myJobsState = myJobsState,
                                                    employerAppsState = employerAppsState,
                                                    scamRiskState = scamRiskState,
                                                    categories = dynamicCategories,
                                                    isBusy = isBusy,
                                                    onBack = {
                                                        viewModel.clearJobAnalyses()
                                                        overlayRoute = OverlayRoute.NONE
                                                    },
                                                    onCreateCompany = { comp, onDone -> viewModel.createCompany(comp, onDone) },
                                                    onPublishJob = { job, onDone -> viewModel.publishJob(job, onDone) },
                                                    onUpdateJobStatus = { jobId, status -> viewModel.updateJobStatus(jobId, status) },
                                                    onDeleteJob = { jobId -> viewModel.deleteJob(jobId) },
                                                    onCheckJobScam = { t, c, d -> viewModel.checkScamRisk(t, c, d) }
                                                )
                                            }
                                            OverlayRoute.ADMIN_DASHBOARD -> {
                                                val verifiedStaffRole = staffRole
                                                if (verifiedStaffRole != null) {
                                                    SuperAdminDashboardScreen(
                                                        staffRole = verifiedStaffRole,
                                                        currentUserId = firebaseUser.uid,
                                                        usersState = adminUsersState,
                                                        companiesState = adminCompaniesState,
                                                        jobsState = adminJobsState,
                                                        reportsState = adminReportsState,
                                                        applicationsState = adminAppsState,
                                                        freelanceProjectsState = adminProjectsState,
                                                        freelancersState = adminFreelancersState,
                                                        adminAssignmentsState = adminAssignmentsState,
                                                        auditLogsState = auditLogsState,
                                                        platformConfig = platformConfig,
                                                        isBusy = isBusy,
                                                        onBack = { overlayRoute = OverlayRoute.NONE },
                                                        onVerifyCompany = { id, status, name -> viewModel.adminVerifyCompany(id, status, name) },
                                                        onUpdateCompanyStatus = { comp, status -> viewModel.adminUpdateCompanyStatus(comp, status) },
                                                        onModerateJob = { job, status, flag, note -> viewModel.adminModerateJob(job, status, flag, note) },
                                                        onEditJob = { job, done -> viewModel.adminEditJob(job, done) },
                                                        onDeleteJob = { job -> viewModel.adminDeleteJob(job) },
                                                        onResolveReport = { id, status, title -> viewModel.adminResolveReport(id, status, title) },
                                                        onUpdateUserStatus = { user, status -> viewModel.adminUpdateUserStatus(user, status) },
                                                        onAssignUserRole = { user, role -> viewModel.superAdminAssignUserRole(user, role) },
                                                        onUpdateAdminStatus = { assign, role, status -> viewModel.superAdminUpdateAdminStatus(assign, role, status) },
                                                        onRevokeAdmin = { assign -> viewModel.superAdminRevokeAdmin(assign) },
                                                        onModerateFreelanceProject = { proj, status -> viewModel.adminModerateFreelanceProject(proj, status) },
                                                        onModerateFreelancer = { fp, status -> viewModel.adminModerateFreelancer(fp, status) },
                                                        onSavePlatformConfig = { cfg -> viewModel.superAdminUpdatePlatformConfig(cfg) }
                                                    )
                                                } else {
                                                    overlayRoute = OverlayRoute.NONE
                                                }
                                            }
                                            OverlayRoute.NONE -> {
                                                when (currentTab) {
                                                    MainTab.HOME -> {
                                                        DashboardHomeScreen(
                                                            profile = profile,
                                                            jobs = activeJobs,
                                                            savedJobs = savedJobs,
                                                            myApplications = myApps,
                                                            employerApplications = employerApps,
                                                            myJobs = myJobs,
                                                            myCompanies = myCompanies,
                                                            freelanceProjects = freelanceProjects,
                                                            myProposals = myProposals,
                                                            notifications = notifications,
                                                            staffRole = staffRole,
                                                            isBusy = isBusy,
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
                                                            onNavigateToAdmin = {
                                                                if (staffRole != null) overlayRoute = OverlayRoute.ADMIN_DASHBOARD
                                                            },
                                                            onNavigateToProfile = { currentTab = MainTab.PROFILE },
                                                            onOpenSettings = { overlayRoute = OverlayRoute.USER_SETTINGS },
                                                            onOpenLegal = { doc -> activeLegalDoc = doc },
                                                            onLoadSampleData = { viewModel.loadSampleOpportunities() }
                                                        )
                                                    }
                                                    MainTab.JOBS -> {
                                                        JobsMarketplaceScreen(
                                                            jobsState = activeJobsState,
                                                            savedJobs = savedJobs,
                                                            resumes = resumes,
                                                            filters = filters,
                                                            jobMatchState = jobMatchState,
                                                            scamRiskState = scamRiskState,
                                                            aiSearchState = aiSearchState,
                                                            aiJobDraftState = aiJobDraftState,
                                                            categories = dynamicCategories,
                                                            isBusy = isBusy,
                                                            initialSelectedJob = pendingSelectedJob,
                                                            onConsumeInitialJob = { pendingSelectedJob = null },
                                                            onUpdateFilters = { viewModel.updateFilters(it) },
                                                            onLoadMore = { viewModel.loadMoreJobs() },
                                                            onToggleSave = { job, saved -> viewModel.toggleSaveJob(job, saved) },
                                                            onApply = { job, resumeId, cover, onDone ->
                                                                viewModel.submitJobApplication(job, resumeId, cover, onDone)
                                                            },
                                                            onAnalyzeMatch = { job -> viewModel.analyzeJobMatch(job) },
                                                            onCheckScamRisk = { job ->
                                                                viewModel.checkScamRisk(job.title, job.companyName, job.description)
                                                            },
                                                            onClearAnalyses = { viewModel.clearJobAnalyses() },
                                                            onReportJob = { job, reason, details, aiNote ->
                                                                viewModel.submitReport("JOB", job.id, job.title, reason, details, aiNote)
                                                            },
                                                            onMessageEmployer = { job, text ->
                                                                viewModel.startOrSendMessage(
                                                                    recipientId = job.ownerId,
                                                                    recipientName = job.companyName,
                                                                    contextTitle = job.title,
                                                                    body = text
                                                                ) {
                                                                    currentTab = MainTab.MESSAGES
                                                                }
                                                            },
                                                            onLoadSampleData = { viewModel.loadSampleOpportunities() },
                                                            onAiSearch = { q -> viewModel.runAiJobSearch(q) },
                                                            onClearAiSearch = { viewModel.clearAiJobSearch() },
                                                            onQuickUploadJob = { compName, job, onDone ->
                                                                viewModel.quickUploadJob(compName, job, onDone)
                                                            },
                                                            onParseJobWithAi = { raw -> viewModel.parseJobTextWithAi(raw) },
                                                            onClearAiJobDraft = { viewModel.clearAiJobDraft() }
                                                        )
                                                    }
                                                    MainTab.FREELANCE -> {
                                                        FreelanceMarketplaceScreen(
                                                            currentUserId = firebaseUser.uid,
                                                            profile = profile,
                                                            projectsState = freelanceProjectsState,
                                                            freelancersState = freelancerProfilesState,
                                                            myProposalsState = myProposalsState,
                                                            clientProposalsState = clientProposalsState,
                                                            reviewsState = reviewsState,
                                                            isBusy = isBusy,
                                                            onCreateProject = { proj, onDone ->
                                                                viewModel.createFreelanceProject(proj, onDone)
                                                            },
                                                            onSaveFreelancerProfile = { fp, onDone ->
                                                                viewModel.saveFreelancerProfile(fp, onDone)
                                                            },
                                                            onSubmitProposal = { proj, cover, bid, days, onDone ->
                                                                viewModel.submitProposal(proj, cover, bid, days, onDone)
                                                            },
                                                            onUpdateProposalStatus = { propId, status ->
                                                                viewModel.updateProposalStatus(propId, status)
                                                            },
                                                            onSubmitReview = { targetUid, rating, comment, onDone ->
                                                                viewModel.submitReview(targetUid, rating, comment, onDone)
                                                            },
                                                            onMessageUser = { targetUid, targetName, title, text ->
                                                                viewModel.startOrSendMessage(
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
                                                            jobs = activeJobs,
                                                            chatTurns = chatTurns,
                                                            chatStreamingState = chatStreamingState,
                                                            toolState = aiToolState,
                                                            onSendChat = { msg -> viewModel.sendAiChatMessage(msg) },
                                                            onRunTool = { prompt -> viewModel.runAiCareerTool(prompt) }
                                                        )
                                                    }
                                                    MainTab.APPLICATIONS -> {
                                                        ApplicationsScreen(
                                                            profile = profile,
                                                            myAppsState = myAppsState,
                                                            employerAppsState = employerAppsState,
                                                            savedJobsState = savedJobsState,
                                                            onWithdrawApplication = { app ->
                                                                viewModel.updateApplicationStatus(app, ApplicationStatus.WITHDRAWN)
                                                            },
                                                            onUpdateApplicationStatus = { app, status, notes, interview ->
                                                                viewModel.updateApplicationStatus(app, status, notes, interview)
                                                            },
                                                            onRemoveSavedJob = { saved ->
                                                                viewModel.toggleSaveJob(
                                                                    JobListing(
                                                                        id = saved.jobId,
                                                                        title = saved.jobTitle,
                                                                        companyName = saved.companyName
                                                                    ),
                                                                    currentlySaved = true
                                                                )
                                                            },
                                                            onMessageUser = { targetUid, targetName, title, text ->
                                                                viewModel.startOrSendMessage(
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
                                                            currentUserId = firebaseUser.uid,
                                                            conversationsState = conversationsState,
                                                            notificationsState = notificationsState,
                                                            observeMessages = { convId -> viewModel.observeMessages(convId) },
                                                            onSendMessage = { conv, body, attachment ->
                                                                viewModel.sendMessageInConversation(conv, body, attachment)
                                                            },
                                                            onMarkNotificationRead = { notifId ->
                                                                viewModel.markNotificationRead(notifId)
                                                            }
                                                        )
                                                    }
                                                    MainTab.PROFILE -> {
                                                        ProfileSettingsScreen(
                                                            profile = profile,
                                                            themeMode = settings.themeMode,
                                                            languageCode = settings.languageCode,
                                                            staffRole = staffRole,
                                                            isOwnerEmailPendingMigration = isOwnerEmailPendingMigration,
                                                            isDemoMode = false,
                                                            isBusy = isBusy,
                                                            onSaveProfile = { updated ->
                                                                viewModel.saveUserProfile(updated, isNew = false) {
                                                                    scope.launch {
                                                                        prefsRepo.setPreferredCurrency(updated.currency)
                                                                    }
                                                                }
                                                            },
                                                            onChangeTheme = { mode ->
                                                                scope.launch { prefsRepo.setThemeMode(mode) }
                                                            },
                                                            onChangeLanguage = { code ->
                                                                scope.launch { prefsRepo.setLanguageCode(code) }
                                                            },
                                                            onOpenCvBuilder = { overlayRoute = OverlayRoute.CV_BUILDER },
                                                            onOpenEmployerHub = { overlayRoute = OverlayRoute.EMPLOYER_HUB },
                                                            onOpenUserSettings = { overlayRoute = OverlayRoute.USER_SETTINGS },
                                                            onOpenLegal = { doc -> activeLegalDoc = doc },
                                                            onOpenAdminDashboard = {
                                                                if (staffRole != null) overlayRoute = OverlayRoute.ADMIN_DASHBOARD
                                                            },
                                                            onSignOut = { signOut(credentialManager, scope) }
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
    }
}
