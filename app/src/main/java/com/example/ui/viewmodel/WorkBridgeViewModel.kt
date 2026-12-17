package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CvImprovementSuggestion
import com.example.data.ai.GeminiCareerRepository
import com.example.data.ai.JobMatchAnalysis
import com.example.data.ai.ScamRiskAssessment
import com.example.data.model.ApplicationStatus
import com.example.data.model.ChatMessage
import com.example.data.model.Company
import com.example.data.model.Conversation
import com.example.data.model.FreelanceProject
import com.example.data.model.FreelancerProfile
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.NotificationItem
import com.example.data.model.Proposal
import com.example.data.model.ReportItem
import com.example.data.model.Resume
import com.example.data.model.ReviewItem
import com.example.data.model.SavedJob
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.UserContentRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
    val pageLimit: Int = 10
)

class WorkBridgeViewModel(
    private val userRepo: UserContentRepository,
    private val marketRepo: MarketplaceRepository,
    private val aiRepo: GeminiCareerRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val currentUserPhotoUrl: String,
    val isVerifiedAdmin: Boolean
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

    val adminReports: StateFlow<UiState<List<ReportItem>>> =
        if (isVerifiedAdmin) {
            marketRepo.observeAdminReports().toUiStateFlow(label = "admin reports")
        } else {
            flowOf(emptyList<ReportItem>()).toUiStateFlow(UiState.Success(emptyList()), "admin reports")
        }

    val adminUsers: StateFlow<UiState<List<UserProfile>>> =
        if (isVerifiedAdmin) {
            marketRepo.observeAllUsersForAdmin().toUiStateFlow(label = "admin users")
        } else {
            flowOf(emptyList<UserProfile>()).toUiStateFlow(UiState.Success(emptyList()), "admin users")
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
            val result = marketRepo.createJob(job)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Vacancy published globally."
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
                    _actionMessage.value = "Report submitted for human moderation review."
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

    fun adminVerifyCompany(companyId: String, status: String) {
        viewModelScope.launch {
            marketRepo.adminVerifyCompany(companyId, status)
                .onSuccess { _actionMessage.value = "Company verification: $status." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Admin action failed." }
        }
    }

    fun adminResolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            marketRepo.adminResolveReport(reportId, status)
                .onSuccess { _actionMessage.value = "Report marked $status." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Admin action failed." }
        }
    }

    fun loadSampleOpportunities() {
        viewModelScope.launch {
            _isBusy.value = true
            val myName = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserDisplayName
            marketRepo.seedClearlyLabeledSampleOpportunities(myName)
                .onSuccess { _actionMessage.value = "Loaded clearly labeled sample opportunities." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to load sample listings." }
            _isBusy.value = false
        }
    }

    // --- GEMINI AI FEATURES ---
    fun sendAiChatMessage(userMessage: String) {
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
}
