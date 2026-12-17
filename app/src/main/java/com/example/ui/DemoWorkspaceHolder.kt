package com.example.ui

import com.example.data.ai.AiJobSearchResult
import com.example.data.ai.CvImprovementSuggestion
import com.example.data.ai.GeminiCareerRepository
import com.example.data.ai.JobMatchAnalysis
import com.example.data.ai.ParsedJobDraft
import com.example.data.ai.ScamRiskAssessment
import com.example.data.model.ApplicationStatus
import com.example.data.model.ChatMessage
import com.example.data.model.Company
import com.example.data.model.Conversation
import com.example.data.model.CvTemplateStyle
import com.example.data.model.FreelanceProject
import com.example.data.model.FreelancerProfile
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.NotificationItem
import com.example.data.model.Proposal
import com.example.data.model.Resume
import com.example.data.model.ReviewItem
import com.example.data.model.SavedJob
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.data.model.WorkplaceType
import com.example.ui.viewmodel.AiChatTurn
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.JobSearchFilters
import com.example.ui.viewmodel.UiState
import com.google.firebase.Timestamp
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * In-memory interactive preview state used exclusively when the user explores WorkBridge
 * without a Google session (for example, on an emulator without Play Store credentials).
 * Zero unauthenticated Firestore reads or writes occur here.
 */
class DemoWorkspaceHolder(
    private val scope: CoroutineScope,
    private val aiRepo: GeminiCareerRepository = GeminiCareerRepository()
) {
    val demoUid = "demo_local_user"

    private val _profile = MutableStateFlow(
        UserProfile(
            id = demoUid,
            userId = demoUid,
            displayName = "Alex Global",
            email = "preview@workbridge.demo",
            phone = "+251 911 000 000",
            role = UserRole.JOB_SEEKER.name,
            headline = "Mobile & Cloud Developer · Open to Global Remote",
            bio = "Passionate builder seeking remote international engineering & freelance opportunities.",
            country = "Ethiopia",
            city = "Addis Ababa",
            currency = "USD",
            timezone = "Africa/Addis_Ababa (EAT, UTC+3)",
            language = "en",
            experienceLevel = "Mid-Level (3-5 yrs)",
            educationLevel = "Bachelor's Degree",
            skills = listOf("Kotlin", "Jetpack Compose", "Firebase", "REST APIs", "Communication"),
            completionPercent = 90
        )
    )
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _companies = MutableStateFlow(
        listOf(
            Company(
                id = "demo_co_1",
                ownerId = "demo_employer_1",
                name = "[Sample] Horizon Remote Tech",
                industry = "Software Development",
                country = "Global / Remote",
                city = "London / Remote",
                website = "https://example.org",
                description = "Sample global technology partner hiring distributed engineering & AI teams.",
                verificationStatus = "VERIFIED",
                status = "ACTIVE"
            ),
            Company(
                id = "demo_co_2",
                ownerId = "demo_employer_2",
                name = "[Sample] Atlas Multilingual AI",
                industry = "Artificial Intelligence",
                country = "Kenya",
                city = "Nairobi / Remote",
                website = "https://example.org",
                description = "Sample AI evaluation and linguistic annotation studio.",
                verificationStatus = "PENDING",
                status = "ACTIVE"
            )
        )
    )
    val companies: StateFlow<List<Company>> = _companies.asStateFlow()

    private val _jobs = MutableStateFlow(WorkBridgeCatalog.curatedVerifiedJobsBlueprint)
    val jobs: StateFlow<List<JobListing>> = _jobs.asStateFlow()

    private val _savedJobs = MutableStateFlow(
        listOf(
            SavedJob(
                id = "demo_job_1",
                userId = demoUid,
                jobId = "demo_job_1",
                jobTitle = "[Sample] Kotlin & Jetpack Compose Engineer",
                companyName = "[Sample] Horizon Remote Tech",
                location = "Worldwide Remote · Remote",
                salarySummary = "USD 36,000 – 58,000"
            )
        )
    )
    val savedJobs: StateFlow<List<SavedJob>> = _savedJobs.asStateFlow()

    private val _applications = MutableStateFlow(
        listOf(
            JobApplication(
                id = "demo_app_1",
                jobId = "demo_job_1",
                jobTitle = "[Sample] Kotlin & Jetpack Compose Engineer",
                companyName = "[Sample] Horizon Remote Tech",
                applicantId = demoUid,
                applicantName = "Alex Global",
                employerId = "demo_employer_1",
                coverLetter = "Sample application demonstrating interview status tracking.",
                status = ApplicationStatus.INTERVIEW.name,
                interviewNote = "Sample invite: Thursday 14:00 UTC video intro.",
                createdAt = Timestamp.now()
            )
        )
    )
    val applications: StateFlow<List<JobApplication>> = _applications.asStateFlow()

    private val _resumes = MutableStateFlow(
        listOf(
            Resume(
                id = "demo_cv_1",
                userId = demoUid,
                title = "Global Remote Tech CV (Sample)",
                templateStyle = CvTemplateStyle.EXECUTIVE.name,
                fullName = "Alex Global",
                email = "preview@workbridge.demo",
                phone = "+251 911 000 000",
                location = "Addis Ababa, Ethiopia",
                summary = "Android & Kotlin engineer focused on accessible mobile apps and distributed remote teamwork.",
                skills = listOf("Kotlin", "Jetpack Compose", "Firebase", "Material 3", "REST APIs"),
                languages = listOf("English (Fluent)", "Amharic (Native)"),
                experiences = listOf("Mobile Developer — Remote Freelance (2023–Present): Built 4 Android Compose apps."),
                educations = listOf("B.Sc. in Computer Science"),
                projects = listOf("WorkBridge Portfolio App — Multi-currency career tracker")
            )
        )
    )
    val resumes: StateFlow<List<Resume>> = _resumes.asStateFlow()

    private val _freelanceProjects = MutableStateFlow(
        listOf(
            FreelanceProject(
                id = "demo_fp_1",
                ownerId = "demo_client_1",
                ownerName = "[Sample] Meridian Labs",
                title = "[Sample] Android Material 3 Accessibility & Localization Audit",
                category = "Programming",
                description = "Sample project: Audit Compose screens for TalkBack descriptions, 48dp touch targets, and RTL layout readiness.",
                budgetMin = 300L,
                budgetMax = 650L,
                currency = "USD",
                skills = listOf("Jetpack Compose", "Accessibility", "Localization"),
                milestones = listOf("Audit Report (40%)", "PR Fixes & QA (60%)"),
                sampleProject = true
            )
        )
    )
    val freelanceProjects: StateFlow<List<FreelanceProject>> = _freelanceProjects.asStateFlow()

    private val _freelancerProfiles = MutableStateFlow(
        listOf(
            FreelancerProfile(
                id = "demo_fl_1",
                ownerId = "demo_freelancer_1",
                displayName = "[Sample] Maya Lin",
                serviceTitle = "UI/UX & Design Systems Specialist",
                category = "Graphic Design",
                bio = "Sample freelancer profile: Crafting high-contrast responsive interfaces for global startups.",
                hourlyRate = 32L,
                currency = "USD",
                country = "Philippines",
                skills = listOf("Figma", "Design Systems", "Accessibility"),
                portfolioLinks = listOf("https://example.org/portfolio"),
                ratingAvg = 4.9,
                reviewCount = 12L
            )
        )
    )
    val freelancerProfiles: StateFlow<List<FreelancerProfile>> = _freelancerProfiles.asStateFlow()

    private val _proposals = MutableStateFlow<List<Proposal>>(emptyList())
    val proposals: StateFlow<List<Proposal>> = _proposals.asStateFlow()

    private val _reviews = MutableStateFlow<List<ReviewItem>>(emptyList())
    val reviews: StateFlow<List<ReviewItem>> = _reviews.asStateFlow()

    private val _conversations = MutableStateFlow(
        listOf(
            Conversation(
                id = "demo_conv_1",
                participantIds = listOf(demoUid, "demo_employer_1"),
                participantNames = listOf("Alex Global", "[Sample] Horizon Hiring Team"),
                contextTitle = "[Sample] Kotlin & Jetpack Compose Engineer",
                lastMessage = "Welcome to WorkBridge! Feel free to test sending a reply here.",
                lastSenderId = "demo_employer_1",
                updatedAt = Timestamp.now()
            )
        )
    )
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _messagesByConv = MutableStateFlow(
        mapOf(
            "demo_conv_1" to listOf(
                ChatMessage(
                    id = "demo_msg_1",
                    conversationId = "demo_conv_1",
                    senderId = "demo_employer_1",
                    senderName = "[Sample] Horizon Hiring Team",
                    participantIds = listOf(demoUid, "demo_employer_1"),
                    body = "Welcome to WorkBridge! Feel free to test sending a reply here.",
                    createdAt = Timestamp.now()
                )
            )
        )
    )

    private val _notifications = MutableStateFlow(
        listOf(
            NotificationItem(
                id = "demo_notif_1",
                userId = demoUid,
                senderId = "demo_employer_1",
                title = "Sample Interview Invitation",
                body = "You have a sample interview invitation for Kotlin & Jetpack Compose Engineer.",
                category = "INTERVIEW",
                read = false,
                createdAt = Timestamp.now()
            )
        )
    )
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _filters = MutableStateFlow(JobSearchFilters())
    val filters: StateFlow<JobSearchFilters> = _filters.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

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

    fun clearMessage() { _actionMessage.value = null }
    fun showMessage(msg: String) { _actionMessage.value = msg }

    fun updateFilters(transform: (JobSearchFilters) -> JobSearchFilters) {
        _filters.value = transform(_filters.value)
    }

    fun loadMoreJobs() {
        _filters.value = _filters.value.copy(pageLimit = _filters.value.pageLimit + 10)
    }

    fun saveProfile(updated: UserProfile) {
        var score = 20
        if (updated.displayName.isNotBlank()) score += 10
        if (updated.headline.isNotBlank()) score += 15
        if (updated.bio.isNotBlank()) score += 15
        if (updated.phone.isNotBlank()) score += 10
        if (updated.city.isNotBlank()) score += 10
        if (updated.skills.isNotEmpty()) score += 20
        _profile.value = updated.copy(completionPercent = score.coerceIn(0, 100))
        _actionMessage.value = "Profile updated (Demo Mode)."
    }

    fun toggleSaveJob(job: JobListing, currentlySaved: Boolean) {
        _savedJobs.value = if (currentlySaved) {
            _savedJobs.value.filterNot { it.jobId == job.id }
        } else {
            _savedJobs.value + SavedJob(
                id = job.id,
                userId = demoUid,
                jobId = job.id,
                jobTitle = job.title,
                companyName = job.companyName,
                location = job.locationDisplay(),
                salarySummary = job.formattedSalary()
            )
        }
        _actionMessage.value = if (currentlySaved) "Removed from saved jobs." else "Job saved!"
    }

    fun applyToJob(job: JobListing, resumeId: String, coverLetter: String, onDone: () -> Unit) {
        val newApp = JobApplication(
            id = "demo_app_${System.currentTimeMillis()}",
            jobId = job.id,
            jobTitle = job.title,
            companyName = job.companyName,
            applicantId = demoUid,
            applicantName = _profile.value.displayName,
            applicantEmail = _profile.value.email,
            employerId = job.ownerId,
            resumeId = resumeId,
            coverLetter = coverLetter,
            status = ApplicationStatus.SUBMITTED.name,
            createdAt = Timestamp.now()
        )
        _applications.value = listOf(newApp) + _applications.value
        _actionMessage.value = "Application submitted in Demo Mode!"
        onDone()
    }

    fun updateApplicationStatus(app: JobApplication, status: ApplicationStatus, notes: String?, interview: String?) {
        _applications.value = _applications.value.map {
            if (it.id == app.id) {
                it.copy(
                    status = status.name,
                    employerNotes = notes ?: it.employerNotes,
                    interviewNote = interview ?: it.interviewNote
                )
            } else it
        }
        _actionMessage.value = "Application updated to ${status.label}."
    }

    fun createCompany(company: Company, onDone: () -> Unit) {
        val newComp = company.copy(
            id = "demo_co_${System.currentTimeMillis()}",
            ownerId = demoUid,
            verificationStatus = "PENDING",
            status = "ACTIVE"
        )
        _companies.value = listOf(newComp) + _companies.value
        _actionMessage.value = "Company registered!"
        onDone()
    }

    fun publishJob(job: JobListing, onDone: () -> Unit) {
        val newJob = job.copy(
            id = "demo_job_${System.currentTimeMillis()}",
            ownerId = demoUid,
            status = "ACTIVE",
            createdAt = Timestamp.now()
        )
        _jobs.value = listOf(newJob) + _jobs.value
        _actionMessage.value = "Vacancy published!"
        onDone()
    }

    fun quickUploadJob(companyNameInput: String, job: JobListing, verifiedBadge: Boolean, onDone: () -> Unit) {
        val name = companyNameInput.trim().ifBlank { "Global Partner" }
        val existing = _companies.value.firstOrNull { it.name.equals(name, ignoreCase = true) }
        val compId = if (existing != null) {
            existing.id
        } else {
            val newComp = Company(
                id = "demo_co_${System.currentTimeMillis()}",
                ownerId = demoUid,
                name = name,
                industry = job.category,
                country = job.country,
                city = job.city,
                verificationStatus = if (verifiedBadge) "VERIFIED" else "PENDING",
                status = "ACTIVE"
            )
            _companies.value = listOf(newComp) + _companies.value
            newComp.id
        }
        val newJob = job.copy(
            id = "demo_job_${System.currentTimeMillis()}",
            ownerId = demoUid,
            companyId = compId,
            companyName = name,
            companyVerified = existing?.verificationStatus == "VERIFIED" || verifiedBadge,
            status = "ACTIVE",
            createdAt = Timestamp.now()
        )
        _jobs.value = listOf(newJob) + _jobs.value
        _actionMessage.value = if (newJob.companyVerified) "Verified job uploaded!" else "Job uploaded!"
        onDone()
    }

    fun uploadVerifiedJobsPack() {
        val existingIds = _jobs.value.map { it.id }.toSet()
        val missing = WorkBridgeCatalog.curatedVerifiedJobsBlueprint.filterNot { it.id in existingIds }
        if (missing.isNotEmpty()) {
            _jobs.value = missing + _jobs.value
            _actionMessage.value = "Loaded ${missing.size} verified global jobs!"
        } else {
            _actionMessage.value = "All ${WorkBridgeCatalog.curatedVerifiedJobsBlueprint.size} verified jobs are already loaded."
        }
    }

    fun updateJobStatus(jobId: String, status: String) {
        _jobs.value = _jobs.value.map { if (it.id == jobId) it.copy(status = status) else it }
        _actionMessage.value = "Job status: $status"
    }

    fun deleteJob(jobId: String) {
        _jobs.value = _jobs.value.filterNot { it.id == jobId }
        _actionMessage.value = "Job deleted."
    }

    fun saveResume(resume: Resume) {
        val isNew = resume.id.isBlank()
        if (isNew) {
            val saved = resume.copy(id = "demo_cv_${System.currentTimeMillis()}", userId = demoUid)
            _resumes.value = listOf(saved) + _resumes.value
        } else {
            _resumes.value = _resumes.value.map { if (it.id == resume.id) resume else it }
        }
        _actionMessage.value = "CV saved!"
    }

    fun deleteResume(id: String) {
        _resumes.value = _resumes.value.filterNot { it.id == id }
        _actionMessage.value = "CV deleted."
    }

    fun createFreelanceProject(project: FreelanceProject, onDone: () -> Unit) {
        val created = project.copy(id = "demo_fp_${System.currentTimeMillis()}", ownerId = demoUid)
        _freelanceProjects.value = listOf(created) + _freelanceProjects.value
        _actionMessage.value = "Freelance project posted!"
        onDone()
    }

    fun saveFreelancerProfile(fp: FreelancerProfile, onDone: () -> Unit) {
        val updated = fp.copy(id = demoUid, ownerId = demoUid)
        _freelancerProfiles.value = listOf(updated) + _freelancerProfiles.value.filterNot { it.ownerId == demoUid }
        _actionMessage.value = "Freelancer service published!"
        onDone()
    }

    fun submitProposal(proj: FreelanceProject, cover: String, bid: Long, days: Long, onDone: () -> Unit) {
        val created = Proposal(
            id = "demo_prop_${System.currentTimeMillis()}",
            projectId = proj.id,
            projectTitle = proj.title,
            clientId = proj.ownerId,
            freelancerId = demoUid,
            freelancerName = _profile.value.displayName,
            coverLetter = cover,
            bidAmount = bid,
            currency = proj.currency,
            deliveryDays = days,
            status = "SUBMITTED"
        )
        _proposals.value = listOf(created) + _proposals.value
        _actionMessage.value = "Proposal submitted!"
        onDone()
    }

    fun updateProposalStatus(propId: String, status: String) {
        _proposals.value = _proposals.value.map { if (it.id == propId) it.copy(status = status) else it }
        _actionMessage.value = "Proposal $status."
    }

    fun submitReview(targetUid: String, rating: Long, comment: String, onDone: () -> Unit) {
        _reviews.value = _reviews.value + ReviewItem(
            id = "demo_rev_${System.currentTimeMillis()}",
            targetUserId = targetUid,
            reviewerId = demoUid,
            reviewerName = _profile.value.displayName,
            rating = rating,
            comment = comment
        )
        _actionMessage.value = "Review published!"
        onDone()
    }

    fun observeMessages(convId: String): Flow<UiState<List<ChatMessage>>> =
        _messagesByConv.map { map -> UiState.Success(map[convId].orEmpty()) }

    fun startOrSendMessage(recipientId: String, recipientName: String, contextTitle: String, body: String, onDone: () -> Unit) {
        val existing = _conversations.value.firstOrNull { recipientId in it.participantIds }
        val convId = existing?.id ?: "demo_conv_${System.currentTimeMillis()}"
        val now = Timestamp.now()
        if (existing == null) {
            _conversations.value = listOf(
                Conversation(
                    id = convId,
                    participantIds = listOf(demoUid, recipientId),
                    participantNames = listOf(_profile.value.displayName, recipientName),
                    contextTitle = contextTitle,
                    lastMessage = body,
                    lastSenderId = demoUid,
                    updatedAt = now
                )
            ) + _conversations.value
        } else {
            _conversations.value = _conversations.value.map {
                if (it.id == convId) it.copy(lastMessage = body, lastSenderId = demoUid, updatedAt = now) else it
            }
        }
        val msg = ChatMessage(
            id = "demo_msg_${System.currentTimeMillis()}",
            conversationId = convId,
            senderId = demoUid,
            senderName = _profile.value.displayName,
            participantIds = listOf(demoUid, recipientId),
            body = body,
            createdAt = now
        )
        _messagesByConv.value = _messagesByConv.value + (convId to (_messagesByConv.value[convId].orEmpty() + msg))
        _actionMessage.value = "Message sent!"
        onDone()
    }

    fun sendMessageInConversation(conv: Conversation, body: String, attachment: String) {
        val now = Timestamp.now()
        _conversations.value = _conversations.value.map {
            if (it.id == conv.id) it.copy(lastMessage = body, lastSenderId = demoUid, updatedAt = now) else it
        }
        val msg = ChatMessage(
            id = "demo_msg_${System.currentTimeMillis()}",
            conversationId = conv.id,
            senderId = demoUid,
            senderName = _profile.value.displayName,
            participantIds = conv.participantIds,
            body = body,
            attachmentName = attachment,
            createdAt = now
        )
        _messagesByConv.value = _messagesByConv.value + (conv.id to (_messagesByConv.value[conv.id].orEmpty() + msg))
    }

    fun markNotificationRead(id: String) {
        _notifications.value = _notifications.value.map { if (it.id == id) it.copy(read = true) else it }
    }

    // AI methods in Demo Mode (powered by Firebase AI Logic + App Check)
    fun sendAiChat(userMessage: String) {
        if (userMessage.isBlank()) return
        val historySnapshot: List<Content> = _chatTurns.value.map { turn ->
            content(if (turn.isUser) "user" else "model") { text(turn.text) }
        }
        _chatTurns.value = _chatTurns.value + AiChatTurn(isUser = true, text = userMessage.trim())
        scope.launch {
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
                _chatStreamingState.value = AiUiState.Error("AI Mentor timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatStreamingState.value = AiUiState.Error(e.localizedMessage ?: "AI Mentor unavailable.")
            }
        }
    }

    fun runAiTool(prompt: String) {
        scope.launch {
            _aiToolState.value = AiUiState.Loading
            var finalText = ""
            try {
                aiRepo.streamTextPrompt(prompt).collect { partial ->
                    finalText = partial
                    _aiToolState.value = AiUiState.Streaming(partial)
                }
                _aiToolState.value = AiUiState.Success(finalText)
            } catch (e: TimeoutCancellationException) {
                _aiToolState.value = AiUiState.Error("Generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiToolState.value = AiUiState.Error(e.localizedMessage ?: "AI generation failed.")
            }
        }
    }

    fun analyzeJobMatch(job: JobListing) {
        scope.launch {
            _jobMatchState.value = UiState.Loading
            try {
                _jobMatchState.value = UiState.Success(aiRepo.analyzeJobMatch(job, _profile.value))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _jobMatchState.value = UiState.Error(e.localizedMessage ?: "Match analysis failed.")
            }
        }
    }

    fun checkScamRisk(title: String, company: String, desc: String) {
        scope.launch {
            _scamRiskState.value = UiState.Loading
            try {
                _scamRiskState.value = UiState.Success(aiRepo.assessScamRisk(title, company, desc))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _scamRiskState.value = UiState.Error(e.localizedMessage ?: "Risk check failed.")
            }
        }
    }

    fun improveCv(resume: Resume, targetRole: String) {
        scope.launch {
            _cvSuggestionState.value = UiState.Loading
            try {
                _cvSuggestionState.value = UiState.Success(aiRepo.improveCv(resume, targetRole))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _cvSuggestionState.value = UiState.Error(e.localizedMessage ?: "CV enhancement failed.")
            }
        }
    }

    fun clearJobAnalyses() {
        _jobMatchState.value = null
        _scamRiskState.value = null
    }

    fun clearCvSuggestion() {
        _cvSuggestionState.value = null
    }

    fun runAiJobSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _actionMessage.value = "Enter what kind of job you're looking for to run AI Search."
            return
        }
        scope.launch {
            _aiSearchState.value = UiState.Loading
            try {
                val res = aiRepo.searchJobsWithAi(trimmed, _profile.value, _jobs.value)
                _aiSearchState.value = UiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _aiSearchState.value = UiState.Error("AI search timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiSearchState.value = UiState.Error(e.localizedMessage ?: "AI job search failed.")
            }
        }
    }

    fun clearAiJobSearch() {
        _aiSearchState.value = null
    }

    fun parseJobTextWithAi(rawText: String) {
        if (rawText.trim().length < 15) {
            _actionMessage.value = "Paste a longer job description for AI extraction."
            return
        }
        scope.launch {
            _aiJobDraftState.value = UiState.Loading
            try {
                val parsed = aiRepo.parseJobPostFromText(rawText)
                _aiJobDraftState.value = UiState.Success(parsed)
            } catch (e: TimeoutCancellationException) {
                _aiJobDraftState.value = UiState.Error("AI extraction timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiJobDraftState.value = UiState.Error(e.localizedMessage ?: "Could not parse job text.")
            }
        }
    }

    fun clearAiJobDraft() {
        _aiJobDraftState.value = null
    }
}
