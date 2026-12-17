package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiJobSearchResult
import com.example.data.ai.CvImprovementSuggestion
import com.example.data.ai.GeminiCareerRepository
import com.example.data.ai.JobMatchAnalysis
import com.example.data.ai.ParsedJobDraft
import com.example.data.ai.ScamRiskAssessment
import com.example.data.model.AdminAssignment
import com.example.data.model.ApplicationStatus
import com.example.data.model.AuditLogEntry
import com.example.data.model.ChatMessage
import com.example.data.model.Company
import com.example.data.model.Conversation
import com.example.data.model.FreelanceProject
import com.example.data.model.FreelancerProfile
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.NotificationItem
import com.example.data.model.PlatformConfig
import com.example.data.model.Proposal
import com.example.data.model.ReportItem
import com.example.data.model.Resume
import com.example.data.model.ReviewItem
import com.example.data.model.SavedJob
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.UserContentRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class AiChatTurn(
    val isUser: Boolean,
    val text: String
)

data class JobSearchFilters(
    val query: String = "",
    val category: String = "All",
    val country: String = "All",
    val workplace: String = "All",
    val employmentType: String = "All",
    val experienceLevel: String = "All",
    val educationLevel: String = "All",
    val minSalary: Long = 0L,
    val verifiedOnly: Boolean = false,
    val pageLimit: Int = 10
)

class WorkBridgeViewModel(
    private val userRepo: UserContentRepository,
    private val marketRepo: MarketplaceRepository,
    private val aiRepo: GeminiCareerRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val currentUserPhotoUrl: String
) : ViewModel() {

    private companion object {
        const val TAG = "WorkBridgeVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading, label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    // Authoritative server-verified admin/moderator grant from /admins/{uid}
    val myAdminGrant: StateFlow<AdminAssignment?> =
        userRepo.observeMyAdminGrant(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Admin grant check returned null", error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null
            )

    val effectiveStaffRole: StateFlow<UserRole?> =
        myAdminGrant
            .map { grant -> if (grant != null && grant.isActiveStaff()) grant.roleEnum() else null }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null
            )

    val platformConfig: StateFlow<PlatformConfig> =
        userRepo.observePlatformConfig()
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Using default platform config", error)
                emit(PlatformConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = PlatformConfig()
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> gateByRole(
        label: String,
        predicate: (UserRole?) -> Boolean,
        source: () -> Flow<List<T>>
    ): StateFlow<UiState<List<T>>> =
        effectiveStaffRole
            .flatMapLatest { role ->
                if (predicate(role)) {
                    source()
                        .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            Log.w(TAG, "Error observing $label", rootError)
                            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
                        }
                } else {
                    flowOf(UiState.Success(emptyList()))
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(emptyList())
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        userRepo.observeUserProfile(currentUserId).toUiStateFlow(label = "profile")

    val activeJobs: StateFlow<UiState<List<JobListing>>> =
        marketRepo.observeActiveJobs().toUiStateFlow(label = "jobs")

    val myJobs: StateFlow<UiState<List<JobListing>>> =
        marketRepo.observeMyJobs().toUiStateFlow(label = "my jobs")

    val savedJobs: StateFlow<UiState<List<SavedJob>>> =
        userRepo.observeSavedJobs(currentUserId).toUiStateFlow(label = "saved jobs")

    val myApplications: StateFlow<UiState<List<JobApplication>>> =
        marketRepo.observeMyApplications().toUiStateFlow(label = "my applications")

    val employerApplications: StateFlow<UiState<List<JobApplication>>> =
        marketRepo.observeEmployerApplications().toUiStateFlow(label = "applicants")

    val resumes: StateFlow<UiState<List<Resume>>> =
        userRepo.observeResumes(currentUserId).toUiStateFlow(label = "resumes")

    val activeCompanies: StateFlow<UiState<List<Company>>> =
        marketRepo.observeActiveCompanies().toUiStateFlow(label = "companies")

    val myCompanies: StateFlow<UiState<List<Company>>> =
        marketRepo.observeMyCompanies().toUiStateFlow(label = "my companies")

    val freelanceProjects: StateFlow<UiState<List<FreelanceProject>>> =
        marketRepo.observeActiveFreelanceProjects().toUiStateFlow(label = "freelance projects")

    val freelancerProfiles: StateFlow<UiState<List<FreelancerProfile>>> =
        marketRepo.observeActiveFreelancerProfiles().toUiStateFlow(label = "freelancers")

    val myProposals: StateFlow<UiState<List<Proposal>>> =
        marketRepo.observeMyProposals().toUiStateFlow(label = "my proposals")

    val clientProposals: StateFlow<UiState<List<Proposal>>> =
        marketRepo.observeClientProposals().toUiStateFlow(label = "client proposals")

    val conversations: StateFlow<UiState<List<Conversation>>> =
        userRepo.observeConversations().toUiStateFlow(label = "conversations")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        userRepo.observeNotifications(currentUserId).toUiStateFlow(label = "notifications")

    val reviews: StateFlow<UiState<List<ReviewItem>>> =
        marketRepo.observeActiveReviews().toUiStateFlow(label = "reviews")

    // Role-gated Administrative & Moderation Streams (never subscribed without active /admins/{uid} grant)
    val adminReports: StateFlow<UiState<List<ReportItem>>> =
        gateByRole("admin reports", { it?.canModerateContent() == true }) {
            marketRepo.observeAdminReports()
        }

    val adminUsers: StateFlow<UiState<List<UserProfile>>> =
        gateByRole("admin users", { it?.canManageUsers() == true }) {
            marketRepo.observeAllUsersForAdmin()
        }

    val adminCompanies: StateFlow<UiState<List<Company>>> =
        gateByRole("admin companies", { it?.canModerateContent() == true }) {
            marketRepo.observeAllCompaniesForAdmin()
        }

    val adminJobs: StateFlow<UiState<List<JobListing>>> =
        gateByRole("admin jobs", { it?.canModerateContent() == true }) {
            marketRepo.observeAllJobsForAdmin()
        }

    val adminApplications: StateFlow<UiState<List<JobApplication>>> =
        gateByRole("admin applications", { it?.canManageJobs() == true }) {
            marketRepo.observeAllApplicationsForAdmin()
        }

    val adminFreelanceProjects: StateFlow<UiState<List<FreelanceProject>>> =
        gateByRole("admin freelance projects", { it?.canModerateContent() == true }) {
            marketRepo.observeAllFreelanceProjectsForAdmin()
        }

    val adminFreelancers: StateFlow<UiState<List<FreelancerProfile>>> =
        gateByRole("admin freelancers", { it?.canModerateContent() == true }) {
            marketRepo.observeAllFreelancersForAdmin()
        }

    val adminAssignments: StateFlow<UiState<List<AdminAssignment>>> =
        gateByRole("admin assignments", { it?.canManageAdmins() == true }) {
            marketRepo.observeAdminAssignments()
        }

    val auditLogs: StateFlow<UiState<List<AuditLogEntry>>> =
        gateByRole("audit logs", { it?.canViewAuditLogs() == true }) {
            marketRepo.observeAuditLogs()
        }

    private val _filters = MutableStateFlow(JobSearchFilters())
    val filters: StateFlow<JobSearchFilters> = _filters.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // AI Assistant States
    private val _chatTurns = MutableStateFlow<List<AiChatTurn>>(emptyList())
    val chatTurns: StateFlow<List<AiChatTurn>> = _chatTurns.asStateFlow()

    private val _chatStreamingState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val chatStreamingState: StateFlow<AiUiState> = _chatStreamingState.asStateFlow()

    private val _aiToolState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiToolState: StateFlow<AiUiState> = _aiToolState.asStateFlow()

    private val _jobMatchState = MutableStateFlow<UiState<JobMatchAnalysis>?>(null)
    val jobMatchState: StateFlow<UiState<JobMatchAnalysis>?> = _jobMatchState.asStateFlow()

    private val _scamRiskState = MutableStateFlow<UiState<ScamRiskAssessment>?>(null)
    val scamRiskState: StateFlow<UiState<ScamRiskAssessment>?> = _scamRiskState.asStateFlow()

    private val _cvSuggestionState = MutableStateFlow<UiState<CvImprovementSuggestion>?>(null)
    val cvSuggestionState: StateFlow<UiState<CvImprovementSuggestion>?> = _cvSuggestionState.asStateFlow()

    private val _aiSearchState = MutableStateFlow<UiState<AiJobSearchResult>?>(null)
    val aiSearchState: StateFlow<UiState<AiJobSearchResult>?> = _aiSearchState.asStateFlow()

    private val _aiJobDraftState = MutableStateFlow<UiState<ParsedJobDraft>?>(null)
    val aiJobDraftState: StateFlow<UiState<ParsedJobDraft>?> = _aiJobDraftState.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun showActionMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun updateFilters(transform: (JobSearchFilters) -> JobSearchFilters) {
        _filters.value = transform(_filters.value)
    }

    fun loadMoreJobs() {
        _filters.value = _filters.value.copy(pageLimit = _filters.value.pageLimit + 10)
    }

    fun observeMessages(conversationId: String): Flow<UiState<List<ChatMessage>>> =
        userRepo.observeMessages(conversationId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load messages"))
            }

    fun saveUserProfile(profile: UserProfile, isNew: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = userRepo.upsertUserProfile(profile, isNew)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Profile saved."
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save profile."
            }
        }
    }

    fun toggleSaveJob(job: JobListing, currentlySaved: Boolean) {
        viewModelScope.launch {
            val result = userRepo.toggleSaveJob(
                jobId = job.id,
                jobTitle = job.title,
                companyName = job.companyName,
                location = job.locationDisplay(),
                salarySummary = job.formattedSalary(),
                currentlySaved = currentlySaved
            )
            result.onSuccess {
                _actionMessage.value = if (currentlySaved) "Removed from saved jobs." else "Job saved."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not update saved job."
            }
        }
    }

    fun submitJobApplication(
        job: JobListing,
        resumeId: String,
        coverLetter: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val currentName = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserDisplayName
            val result = marketRepo.submitApplication(
                job = job,
                applicantName = currentName,
                applicantEmail = currentUserEmail,
                resumeId = resumeId,
                coverLetter = coverLetter
            )
            if (result.isSuccess && job.ownerId != currentUserId) {
                userRepo.sendNotification(
                    targetUserId = job.ownerId,
                    title = "New applicant for ${job.title}",
                    body = "$currentName applied via WorkBridge.",
                    category = "APPLICATION"
                )
            }
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Application submitted!"
                onSuccess()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to submit application."
            }
        }
    }

    fun updateApplicationStatus(
        application: JobApplication,
        newStatus: ApplicationStatus,
        employerNotes: String? = null,
        interviewNote: String? = null
    ) {
        viewModelScope.launch {
            val result = marketRepo.updateApplicationStatus(application.id, newStatus, employerNotes, interviewNote)
            if (result.isSuccess && application.applicantId != currentUserId) {
                val category = if (newStatus == ApplicationStatus.INTERVIEW) "INTERVIEW" else "APPLICATION"
                val extra = if (!interviewNote.isNullOrBlank()) " Note: $interviewNote" else ""
                userRepo.sendNotification(
                    targetUserId = application.applicantId,
                    title = "Application update: ${newStatus.label}",
                    body = "${application.jobTitle} at ${application.companyName} moved to ${newStatus.label}.$extra",
                    category = category
                )
            }
            result.onSuccess {
                _actionMessage.value = "Status updated to ${newStatus.label}."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not update status."
            }
        }
    }

    fun createCompany(company: Company, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = marketRepo.createCompany(company)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Company registered (Pending verification)."
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to create company."
            }
        }
    }

    fun publishJob(job: JobListing, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val isAdminStaff = effectiveStaffRole.value?.canManageJobs() == true
            val initialStatus = if (platformConfig.value.requireJobApproval && !isAdminStaff) {
                "PENDING_APPROVAL"
            } else {
                "ACTIVE"
            }
            val result = marketRepo.createJob(job, initialStatus = initialStatus)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = if (initialStatus == "PENDING_APPROVAL") {
                    "Vacancy submitted for administrator approval."
                } else {
                    "Vacancy published globally."
                }
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to publish job."
            }
        }
    }

    fun updateJobStatus(jobId: String, status: String) {
        viewModelScope.launch {
            marketRepo.updateJobStatus(jobId, status)
                .onSuccess { _actionMessage.value = "Job status updated to $status." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update job." }
        }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch {
            marketRepo.deleteJob(jobId)
                .onSuccess { _actionMessage.value = "Job deleted." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to delete job." }
        }
    }

    fun saveResume(resume: Resume, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = userRepo.saveResume(resume)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "CV saved."
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save CV."
            }
        }
    }

    fun deleteResume(resumeId: String) {
        viewModelScope.launch {
            userRepo.deleteResume(resumeId)
                .onSuccess { _actionMessage.value = "CV deleted." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete CV." }
        }
    }

    fun createFreelanceProject(project: FreelanceProject, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = marketRepo.createFreelanceProject(project)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Freelance project posted."
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to post project."
            }
        }
    }

    fun saveFreelancerProfile(profile: FreelancerProfile, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = marketRepo.upsertFreelancerProfile(profile)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Freelancer service profile published."
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save service profile."
            }
        }
    }

    fun submitProposal(
        project: FreelanceProject,
        coverLetter: String,
        bidAmount: Long,
        deliveryDays: Long,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val myName = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserDisplayName
            val result = marketRepo.submitProposal(project, myName, coverLetter, bidAmount, deliveryDays)
            if (result.isSuccess && project.ownerId != currentUserId) {
                userRepo.sendNotification(
                    targetUserId = project.ownerId,
                    title = "New freelance proposal",
                    body = "$myName submitted a proposal for ${project.title}.",
                    category = "APPLICATION"
                )
            }
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Proposal submitted!"
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to submit proposal."
            }
        }
    }

    fun updateProposalStatus(proposalId: String, status: String) {
        viewModelScope.launch {
            marketRepo.updateProposalStatus(proposalId, status)
                .onSuccess { _actionMessage.value = "Proposal $status." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update proposal." }
        }
    }

    fun startOrSendMessage(
        recipientId: String,
        recipientName: String,
        contextTitle: String,
        body: String,
        attachmentName: String = "",
        onDone: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val myName = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserDisplayName
            userRepo.startOrSendMessage(recipientId, recipientName, myName, contextTitle, body, attachmentName)
                .onSuccess { convId ->
                    _actionMessage.value = "Message sent."
                    onDone(convId)
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to send message." }
        }
    }

    fun sendMessageInConversation(conversation: Conversation, body: String, attachmentName: String = "") {
        viewModelScope.launch {
            val myName = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserDisplayName
            userRepo.sendMessageInConversation(conversation, myName, body, attachmentName)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to send message." }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            userRepo.markNotificationRead(notificationId)
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String,
        details: String,
        aiRiskSummary: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            marketRepo.submitReport(targetType, targetId, targetTitle, reason, details, aiRiskSummary)
                .onSuccess {
                    _actionMessage.value = "Report submitted for moderation review."
                    onDone()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not submit report." }
        }
    }

    fun submitReview(targetUserId: String, rating: Long, comment: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val myName = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserDisplayName
            marketRepo.submitReview(targetUserId, myName, rating, comment)
                .onSuccess {
                    _actionMessage.value = "Review published."
                    onDone()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to publish review." }
        }
    }

    // --- RBAC-GUARDED SUPER ADMIN / ADMIN / MODERATOR ACTIONS ---
    private fun requireActiveStaffRole(): UserRole? {
        val role = effectiveStaffRole.value
        if (role == null) {
            _actionMessage.value = "Unauthorized: Active administrator assignment required."
        }
        return role
    }

    fun adminVerifyCompany(companyId: String, status: String, companyName: String = companyId) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminVerifyCompany(companyId, status, actorRole, companyName)
                .onSuccess { _actionMessage.value = "Company verification updated to $status." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Admin action failed." }
            _isBusy.value = false
        }
    }

    fun adminUpdateCompanyStatus(company: Company, newStatus: String) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminUpdateCompanyStatus(actorRole, company, newStatus)
                .onSuccess { _actionMessage.value = "${company.name} marked $newStatus." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update company status." }
            _isBusy.value = false
        }
    }

    fun adminModerateJob(job: JobListing, newStatus: String, scamFlag: Boolean? = null, scamNote: String? = null) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminModerateJob(actorRole, job, newStatus, scamFlag, scamNote)
                .onSuccess { _actionMessage.value = "Job \"${job.title}\" set to $newStatus." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to moderate job." }
            _isBusy.value = false
        }
    }

    fun adminEditJob(job: JobListing, onDone: () -> Unit = {}) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminEditJob(actorRole, job)
                .onSuccess {
                    _actionMessage.value = "Updated job \"${job.title}\"."
                    onDone()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to edit job." }
            _isBusy.value = false
        }
    }

    fun adminDeleteJob(job: JobListing) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminDeleteJob(actorRole, job)
                .onSuccess { _actionMessage.value = "Deleted job \"${job.title}\"." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to delete job." }
            _isBusy.value = false
        }
    }

    fun adminResolveReport(reportId: String, status: String, targetTitle: String = reportId) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminResolveReport(reportId, status, actorRole, targetTitle)
                .onSuccess { _actionMessage.value = "Report marked $status." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Report update failed." }
            _isBusy.value = false
        }
    }

    fun adminUpdateUserStatus(targetUser: UserProfile, newStatus: String) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminUpdateUserStatus(actorRole, targetUser, newStatus)
                .onSuccess { _actionMessage.value = "${targetUser.displayName} account marked $newStatus." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update account status." }
            _isBusy.value = false
        }
    }

    fun superAdminAssignUserRole(targetUser: UserProfile, newRole: UserRole) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.superAdminAssignUserRole(actorRole, targetUser, newRole)
                .onSuccess { _actionMessage.value = "${targetUser.displayName} role updated to ${newRole.label}." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Role assignment failed." }
            _isBusy.value = false
        }
    }

    fun superAdminUpdateAdminStatus(assignment: AdminAssignment, newRole: UserRole, newStatus: String) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.superAdminUpdateAdminStatus(actorRole, assignment, newRole, newStatus)
                .onSuccess { _actionMessage.value = "Updated ${assignment.displayName} (${newRole.label} · $newStatus)." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update administrator." }
            _isBusy.value = false
        }
    }

    fun superAdminRevokeAdmin(assignment: AdminAssignment) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.superAdminRevokeAdmin(actorRole, assignment)
                .onSuccess { _actionMessage.value = "Revoked administrative access for ${assignment.displayName}." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to revoke admin." }
            _isBusy.value = false
        }
    }

    fun adminModerateFreelanceProject(project: FreelanceProject, newStatus: String) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminModerateFreelanceProject(actorRole, project, newStatus)
                .onSuccess { _actionMessage.value = "Project \"${project.title}\" marked $newStatus." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Project update failed." }
            _isBusy.value = false
        }
    }

    fun adminModerateFreelancer(freelancer: FreelancerProfile, newStatus: String) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.adminModerateFreelancer(actorRole, freelancer, newStatus)
                .onSuccess { _actionMessage.value = "Freelancer ${freelancer.displayName} marked $newStatus." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Freelancer update failed." }
            _isBusy.value = false
        }
    }

    fun superAdminUpdatePlatformConfig(config: PlatformConfig) {
        val actorRole = requireActiveStaffRole() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            marketRepo.superAdminUpdatePlatformConfig(actorRole, config)
                .onSuccess { _actionMessage.value = "Platform settings & AI controls saved." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update platform settings." }
            _isBusy.value = false
        }
    }

    fun loadSampleOpportunities() {
        viewModelScope.launch {
            _isBusy.value = true
            val myName = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserDisplayName
            val canVerify = effectiveStaffRole.value?.canManageCompanies() == true
            marketRepo.uploadCuratedJobsPack(myName, canVerify)
                .onSuccess { count ->
                    _actionMessage.value = if (canVerify) {
                        "Uploaded $count verified global jobs!"
                    } else {
                        "Uploaded $count starter global jobs (pending employer verification)."
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to upload jobs." }
            _isBusy.value = false
        }
    }

    fun quickUploadJob(companyNameInput: String, job: JobListing, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val myComps = (myCompanies.value as? UiState.Success)?.data ?: emptyList()
            val canVerify = effectiveStaffRole.value?.canManageCompanies() == true
            marketRepo.quickUploadJob(
                companyNameInput = companyNameInput,
                job = job,
                existingCompanies = myComps,
                isVerifiedAdmin = canVerify,
                requireJobApproval = platformConfig.value.requireJobApproval
            ).onSuccess {
                _actionMessage.value = when {
                    platformConfig.value.requireJobApproval && !canVerify -> "Job uploaded & queued for admin approval!"
                    canVerify -> "Verified job published globally!"
                    else -> "Job uploaded & published!"
                }
                onDone()
            }.onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to upload job." }
            _isBusy.value = false
        }
    }

    // --- GEMINI AI FEATURES (RESPECTING SUPER ADMIN FEATURE FLAGS) ---
    fun sendAiChatMessage(userMessage: String) {
        if (!platformConfig.value.aiCareerMentorEnabled) {
            _chatStreamingState.value = AiUiState.Error("AI Career Mentor is currently disabled by the platform administrator.")
            return
        }
        if (userMessage.isBlank()) return
        val historySnapshot: List<Content> = _chatTurns.value.map { turn ->
            content(if (turn.isUser) "user" else "model") { text(turn.text) }
        }
        _chatTurns.value = _chatTurns.value + AiChatTurn(isUser = true, text = userMessage.trim())
        viewModelScope.launch {
            _chatStreamingState.value = AiUiState.Loading
            var finalReply = ""
            try {
                aiRepo.streamChatReply(historySnapshot, userMessage.trim()).collect { partial ->
                    finalReply = partial
                    _chatStreamingState.value = AiUiState.Streaming(partial)
                }
                _chatTurns.value = _chatTurns.value + AiChatTurn(isUser = false, text = finalReply)
                _chatStreamingState.value = AiUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatStreamingState.value = AiUiState.Error("AI Mentor timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat error", e)
                _chatStreamingState.value = AiUiState.Error(e.localizedMessage ?: "AI Mentor unavailable.")
            }
        }
    }

    fun runAiCareerTool(prompt: String) {
        if (!platformConfig.value.aiCareerMentorEnabled) {
            _aiToolState.value = AiUiState.Error("AI Career Mentor is currently disabled by the platform administrator.")
            return
        }
        viewModelScope.launch {
            _aiToolState.value = AiUiState.Loading
            var finalText = ""
            try {
                aiRepo.streamTextPrompt(prompt).collect { partial ->
                    finalText = partial
                    _aiToolState.value = AiUiState.Streaming(partial)
                }
                _aiToolState.value = AiUiState.Success(finalText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI career tool timed out", e)
                _aiToolState.value = AiUiState.Error("Generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI career tool failed", e)
                _aiToolState.value = AiUiState.Error(e.localizedMessage ?: "AI generation failed.")
            }
        }
    }

    fun analyzeJobMatch(job: JobListing) {
        if (!platformConfig.value.aiSearchEnabled) {
            _jobMatchState.value = UiState.Error("AI job matching is disabled by the platform administrator.")
            return
        }
        viewModelScope.launch {
            _jobMatchState.value = UiState.Loading
            try {
                val profile = (userProfile.value as? UiState.Success)?.data
                val result = aiRepo.analyzeJobMatch(job, profile)
                _jobMatchState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _jobMatchState.value = UiState.Error("Analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Job match failed", e)
                _jobMatchState.value = UiState.Error(e.localizedMessage ?: "Could not analyze job match.")
            }
        }
    }

    fun checkScamRisk(jobTitle: String, companyName: String, description: String) {
        if (!platformConfig.value.aiScamCheckEnabled) {
            _scamRiskState.value = UiState.Error("AI scam detection is disabled by the platform administrator.")
            return
        }
        viewModelScope.launch {
            _scamRiskState.value = UiState.Loading
            try {
                val result = aiRepo.assessScamRisk(jobTitle, companyName, description)
                _scamRiskState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _scamRiskState.value = UiState.Error("Risk check timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scam risk check failed", e)
                _scamRiskState.value = UiState.Error(e.localizedMessage ?: "Could not run scam risk check.")
            }
        }
    }

    fun clearJobAnalyses() {
        _jobMatchState.value = null
        _scamRiskState.value = null
    }

    fun improveCvWithAi(resume: Resume, targetRole: String) {
        if (!platformConfig.value.aiCvCoachEnabled) {
            _cvSuggestionState.value = UiState.Error("AI CV Coach is currently disabled by the platform administrator.")
            return
        }
        viewModelScope.launch {
            _cvSuggestionState.value = UiState.Loading
            try {
                val result = aiRepo.improveCv(resume, targetRole)
                _cvSuggestionState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _cvSuggestionState.value = UiState.Error("CV analysis timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "CV improvement failed", e)
                _cvSuggestionState.value = UiState.Error(e.localizedMessage ?: "Failed to improve CV.")
            }
        }
    }

    fun clearCvSuggestion() {
        _cvSuggestionState.value = null
    }

    fun runAiJobSearch(query: String) {
        if (!platformConfig.value.aiSearchEnabled) {
            _aiSearchState.value = UiState.Error("AI Smart Search is currently disabled by the platform administrator.")
            return
        }
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _actionMessage.value = "Enter what kind of job you're looking for to run AI Search."
            return
        }
        val jobs = (activeJobs.value as? UiState.Success)?.data ?: emptyList()
        if (jobs.isEmpty()) {
            _actionMessage.value = "No active vacancies available yet. Upload jobs first!"
            return
        }
        val profile = (userProfile.value as? UiState.Success)?.data
        viewModelScope.launch {
            _aiSearchState.value = UiState.Loading
            try {
                val result = aiRepo.searchJobsWithAi(trimmed, profile, jobs)
                _aiSearchState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _aiSearchState.value = UiState.Error("AI search timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI job search failed", e)
                _aiSearchState.value = UiState.Error(e.localizedMessage ?: "AI job search failed.")
            }
        }
    }

    fun clearAiJobSearch() {
        _aiSearchState.value = null
    }

    fun parseJobTextWithAi(rawText: String) {
        if (!platformConfig.value.aiSearchEnabled) {
            _aiJobDraftState.value = UiState.Error("AI job extraction is disabled by the platform administrator.")
            return
        }
        if (rawText.trim().length < 15) {
            _actionMessage.value = "Paste a longer job description for AI extraction."
            return
        }
        viewModelScope.launch {
            _aiJobDraftState.value = UiState.Loading
            try {
                val parsed = aiRepo.parseJobPostFromText(rawText)
                _aiJobDraftState.value = UiState.Success(parsed)
            } catch (e: TimeoutCancellationException) {
                _aiJobDraftState.value = UiState.Error("AI extraction timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI job parsing failed", e)
                _aiJobDraftState.value = UiState.Error(e.localizedMessage ?: "Could not parse job text.")
            }
        }
    }

    fun clearAiJobDraft() {
        _aiJobDraftState.value = null
    }
}
