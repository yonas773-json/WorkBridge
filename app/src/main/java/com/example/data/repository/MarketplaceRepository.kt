package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminAssignment
import com.example.data.model.ApplicationStatus
import com.example.data.model.AuditLogEntry
import com.example.data.model.Company
import com.example.data.model.FreelanceProject
import com.example.data.model.FreelancerProfile
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.PlatformConfig
import com.example.data.model.Proposal
import com.example.data.model.ReportItem
import com.example.data.model.ReviewItem
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkplaceType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.wrapFirestoreFlow(uid: String, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- JOBS ---
    fun observeActiveJobs(): Flow<List<JobListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("jobs")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { it.toObjects(JobListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "jobs")
        )
    }

    fun observeMyJobs(): Flow<List<JobListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("jobs")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { it.toObjects(JobListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "jobs")
        )
    }

    suspend fun createJob(job: JobListing, initialStatus: String = "ACTIVE"): Result<String> {
        val ref = db.collection("jobs").document()
        return try {
            val uid = requireUserId()
            require(job.title.trim().length >= 2) { "Job title is too short." }
            require(job.description.trim().length >= 10) { "Description must be at least 10 characters." }
            require(job.companyId.isNotBlank()) { "Please select or create a company first." }
            val safeStatus = if (initialStatus == "PENDING_APPROVAL") "PENDING_APPROVAL" else "ACTIVE"
            val payload = mapOf(
                "ownerId" to uid,
                "companyId" to job.companyId,
                "companyName" to job.companyName.trim().take(120),
                "companyVerified" to job.companyVerified,
                "title" to job.title.trim().take(160),
                "category" to job.category.ifBlank { "Software Development" }.take(80),
                "country" to job.country.ifBlank { "Global / Remote" }.take(80),
                "city" to job.city.trim().take(80),
                "workplaceType" to WorkplaceType.safeFrom(job.workplaceType).name,
                "employmentType" to job.employmentType.ifBlank { "Full-time" }.take(40),
                "experienceLevel" to job.experienceLevel.ifBlank { "Mid-Level" }.take(50),
                "educationLevel" to job.educationLevel.ifBlank { "Any / Skills-Based" }.take(60),
                "salaryMin" to job.salaryMin.coerceAtLeast(0L),
                "salaryMax" to job.salaryMax.coerceAtLeast(0L),
                "currency" to job.currency.ifBlank { "USD" }.take(12),
                "description" to job.description.trim().take(4000),
                "responsibilities" to job.responsibilities.take(20),
                "qualifications" to job.qualifications.take(20),
                "requiredSkills" to job.requiredSkills.take(25),
                "applicationDeadline" to job.applicationDeadline.take(60),
                "applicationMethod" to job.applicationMethod.ifBlank { "Apply directly on WorkBridge" }.take(120),
                "scamRiskFlag" to job.scamRiskFlag,
                "scamRiskNote" to job.scamRiskNote.take(400),
                "sampleListing" to job.sampleListing,
                "status" to safeStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateJobStatus(jobId: String, newStatus: String): Result<Unit> {
        val path = "jobs/$jobId"
        return try {
            requireUserId()
            db.collection("jobs").document(jobId)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJob(jobId: String): Result<Unit> {
        val path = "jobs/$jobId"
        return try {
            requireUserId()
            db.collection("jobs").document(jobId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- COMPANIES ---
    fun observeActiveCompanies(): Flow<List<Company>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("companies")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { it.toObjects(Company::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "companies")
        )
    }

    fun observeMyCompanies(): Flow<List<Company>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("companies")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { it.toObjects(Company::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "companies")
        )
    }

    suspend fun createCompany(company: Company): Result<String> {
        val ref = db.collection("companies").document()
        return try {
            val uid = requireUserId()
            require(company.name.trim().length >= 2) { "Company name must be at least 2 characters." }
            val payload = mapOf(
                "ownerId" to uid,
                "name" to company.name.trim().take(120),
                "industry" to company.industry.ifBlank { "Information Technology" }.take(80),
                "country" to company.country.ifBlank { "Global / Remote" }.take(80),
                "city" to company.city.trim().take(80),
                "website" to company.website.trim().take(300),
                "description" to company.description.trim().take(2000),
                "size" to company.size.ifBlank { "11-50" }.take(40),
                "logoUrl" to company.logoUrl.trim().take(600),
                "verificationStatus" to "PENDING",
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- APPLICATIONS ---
    fun observeMyApplications(): Flow<List<JobApplication>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("applications")
                .whereEqualTo("applicantId", uid)
                .snapshots()
                .map { it.toObjects(JobApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "applications")
        )
    }

    fun observeEmployerApplications(): Flow<List<JobApplication>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("applications")
                .whereEqualTo("employerId", uid)
                .snapshots()
                .map { it.toObjects(JobApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "applications")
        )
    }

    suspend fun submitApplication(
        job: JobListing,
        applicantName: String,
        applicantEmail: String,
        resumeId: String,
        coverLetter: String
    ): Result<String> {
        val ref = db.collection("applications").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "jobId" to job.id,
                "jobTitle" to job.title.take(160),
                "companyName" to job.companyName.take(120),
                "applicantId" to uid,
                "applicantName" to applicantName.ifBlank { "WorkBridge Candidate" }.take(120),
                "applicantEmail" to applicantEmail.take(160),
                "employerId" to job.ownerId,
                "resumeId" to resumeId.take(128),
                "coverLetter" to coverLetter.trim().take(3000),
                "status" to ApplicationStatus.SUBMITTED.name,
                "employerNotes" to "",
                "interviewNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateApplicationStatus(
        applicationId: String,
        newStatus: ApplicationStatus,
        employerNotes: String? = null,
        interviewNote: String? = null
    ): Result<Unit> {
        val path = "applications/$applicationId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (employerNotes != null) updates["employerNotes"] = employerNotes.take(1000)
            if (interviewNote != null) updates["interviewNote"] = interviewNote.take(500)
            db.collection("applications").document(applicationId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- FREELANCE MARKETPLACE ---
    fun observeActiveFreelanceProjects(): Flow<List<FreelanceProject>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("freelance_projects")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { it.toObjects(FreelanceProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "freelance_projects")
        )
    }

    fun observeActiveFreelancerProfiles(): Flow<List<FreelancerProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("freelancer_profiles")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { it.toObjects(FreelancerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "freelancer_profiles")
        )
    }

    fun observeMyProposals(): Flow<List<Proposal>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("proposals")
                .whereEqualTo("freelancerId", uid)
                .snapshots()
                .map { it.toObjects(Proposal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "proposals")
        )
    }

    fun observeClientProposals(): Flow<List<Proposal>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("proposals")
                .whereEqualTo("clientId", uid)
                .snapshots()
                .map { it.toObjects(Proposal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "proposals")
        )
    }

    suspend fun createFreelanceProject(project: FreelanceProject): Result<String> {
        val ref = db.collection("freelance_projects").document()
        return try {
            val uid = requireUserId()
            require(project.title.trim().length >= 2) { "Project title is required." }
            require(project.description.trim().length >= 10) { "Description must be at least 10 characters." }
            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to project.ownerName.ifBlank { "WorkBridge Client" }.take(120),
                "title" to project.title.trim().take(160),
                "category" to project.category.ifBlank { "Programming" }.take(80),
                "description" to project.description.trim().take(3500),
                "budgetMin" to project.budgetMin.coerceAtLeast(0L),
                "budgetMax" to project.budgetMax.coerceAtLeast(0L),
                "currency" to project.currency.ifBlank { "USD" }.take(12),
                "skills" to project.skills.take(20),
                "milestones" to project.milestones.take(15),
                "sampleProject" to project.sampleProject,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun upsertFreelancerProfile(profile: FreelancerProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("freelancer_profiles").document(uid)
        return try {
            val currentUid = requireUserId()
            require(profile.serviceTitle.trim().length >= 2) { "Service title is required." }
            val existing = ref.get().await()
            if (!existing.exists()) {
                ref.set(
                    mapOf(
                        "ownerId" to currentUid,
                        "displayName" to profile.displayName.ifBlank { "Freelancer" }.take(120),
                        "serviceTitle" to profile.serviceTitle.trim().take(140),
                        "category" to profile.category.ifBlank { "Programming" }.take(80),
                        "bio" to profile.bio.trim().take(1500),
                        "hourlyRate" to profile.hourlyRate.coerceAtLeast(0L),
                        "currency" to profile.currency.ifBlank { "USD" }.take(12),
                        "country" to profile.country.take(80),
                        "skills" to profile.skills.take(25),
                        "portfolioLinks" to profile.portfolioLinks.take(10),
                        "ratingAvg" to 0.0,
                        "reviewCount" to 0L,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "displayName" to profile.displayName.ifBlank { "Freelancer" }.take(120),
                        "serviceTitle" to profile.serviceTitle.trim().take(140),
                        "category" to profile.category.ifBlank { "Programming" }.take(80),
                        "bio" to profile.bio.trim().take(1500),
                        "hourlyRate" to profile.hourlyRate.coerceAtLeast(0L),
                        "currency" to profile.currency.ifBlank { "USD" }.take(12),
                        "country" to profile.country.take(80),
                        "skills" to profile.skills.take(25),
                        "portfolioLinks" to profile.portfolioLinks.take(10),
                        "status" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun submitProposal(
        project: FreelanceProject,
        freelancerName: String,
        coverLetter: String,
        bidAmount: Long,
        deliveryDays: Long
    ): Result<String> {
        val ref = db.collection("proposals").document()
        return try {
            val uid = requireUserId()
            require(coverLetter.trim().length >= 5) { "Cover letter must be at least 5 characters." }
            val payload = mapOf(
                "projectId" to project.id,
                "projectTitle" to project.title.take(160),
                "clientId" to project.ownerId,
                "freelancerId" to uid,
                "freelancerName" to freelancerName.ifBlank { "Freelancer" }.take(120),
                "coverLetter" to coverLetter.trim().take(2500),
                "bidAmount" to bidAmount.coerceAtLeast(0L),
                "currency" to project.currency.ifBlank { "USD" }.take(12),
                "deliveryDays" to deliveryDays.coerceIn(1L, 365L),
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateProposalStatus(proposalId: String, newStatus: String): Result<Unit> {
        val path = "proposals/$proposalId"
        return try {
            requireUserId()
            db.collection("proposals").document(proposalId)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- REPORTS & REVIEWS ---
    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String,
        details: String,
        aiRiskSummary: String = ""
    ): Result<String> {
        val ref = db.collection("reports").document()
        return try {
            val uid = requireUserId()
            require(reason.trim().length >= 2) { "Report reason is required." }
            val payload = mutableMapOf<String, Any>(
                "reporterId" to uid,
                "targetType" to targetType,
                "targetId" to targetId,
                "targetTitle" to targetTitle.take(160),
                "reason" to reason.trim().take(120),
                "details" to details.trim().take(1500),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (aiRiskSummary.isNotBlank()) {
                payload["aiRiskSummary"] = aiRiskSummary.take(1000)
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeActiveReviews(): Flow<List<ReviewItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reviews")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { it.toObjects(ReviewItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "reviews")
        )
    }

    suspend fun submitReview(targetUserId: String, reviewerName: String, rating: Long, comment: String): Result<Unit> {
        val ref = db.collection("reviews").document()
        return try {
            val uid = requireUserId()
            require(targetUserId != uid) { "You cannot review yourself." }
            require(comment.trim().length >= 2) { "Please add a short review comment." }
            val payload = mapOf(
                "targetUserId" to targetUserId,
                "reviewerId" to uid,
                "reviewerName" to reviewerName.ifBlank { "WorkBridge User" }.take(120),
                "rating" to rating.coerceIn(1L, 5L),
                "comment" to comment.trim().take(1000),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- STAFF & SUPER ADMIN OBSERVABILITY & RBAC OPERATIONS ---
    fun observeAdminReports(): Flow<List<ReportItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { it.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "reports")
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "users")
        )
    }

    fun observeAllCompaniesForAdmin(): Flow<List<Company>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("companies")
                .snapshots()
                .map { it.toObjects(Company::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "companies")
        )
    }

    fun observeAllJobsForAdmin(): Flow<List<JobListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("jobs")
                .snapshots()
                .map { it.toObjects(JobListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "jobs")
        )
    }

    fun observeAllApplicationsForAdmin(): Flow<List<JobApplication>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("applications")
                .snapshots()
                .map { it.toObjects(JobApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "applications")
        )
    }

    fun observeAllFreelanceProjectsForAdmin(): Flow<List<FreelanceProject>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("freelance_projects")
                .snapshots()
                .map { it.toObjects(FreelanceProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "freelance_projects")
        )
    }

    fun observeAllFreelancersForAdmin(): Flow<List<FreelancerProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("freelancer_profiles")
                .snapshots()
                .map { it.toObjects(FreelancerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "freelancer_profiles")
        )
    }

    fun observeAdminAssignments(): Flow<List<AdminAssignment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { it.toObjects(AdminAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "admins")
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapFirestoreFlow(uid, "audit_logs")
        )
    }

    private suspend fun writeAuditLogInternal(
        actorRole: UserRole,
        action: String,
        targetType: String,
        targetId: String,
        targetLabel: String,
        details: String
    ) {
        if (!actorRole.isStaffRole()) return
        val uid = auth.currentUser?.uid ?: return
        val email = auth.currentUser?.email.orEmpty()
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorId" to uid,
                    "actorEmail" to email.take(160),
                    "actorRole" to actorRole.name,
                    "action" to action.take(80),
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.ifBlank { "platform" }.take(128),
                    "targetLabel" to targetLabel.take(160),
                    "details" to details.take(600),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Best-effort log; primary RBAC rule already validated operation.
        }
    }

    suspend fun adminVerifyCompany(
        companyId: String,
        verificationStatus: String,
        actorRole: UserRole = UserRole.ADMIN,
        companyName: String = companyId
    ): Result<Unit> {
        val path = "companies/$companyId"
        return try {
            requireUserId()
            require(actorRole.canManageCompanies()) { "Insufficient permissions to verify companies." }
            db.collection("companies").document(companyId)
                .update(mapOf("verificationStatus" to verificationStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "COMPANY_$verificationStatus",
                targetType = "COMPANY",
                targetId = companyId,
                targetLabel = companyName,
                details = "Set verificationStatus=$verificationStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCompanyStatus(
        actorRole: UserRole,
        company: Company,
        newStatus: String
    ): Result<Unit> {
        val path = "companies/${company.id}"
        return try {
            requireUserId()
            require(actorRole.canManageCompanies()) { "Insufficient permissions to suspend/activate companies." }
            db.collection("companies").document(company.id)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "COMPANY_STATUS_$newStatus",
                targetType = "COMPANY",
                targetId = company.id,
                targetLabel = company.name,
                details = "Changed company status to $newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminModerateJob(
        actorRole: UserRole,
        job: JobListing,
        newStatus: String,
        scamFlag: Boolean? = null,
        scamNote: String? = null
    ): Result<Unit> {
        val path = "jobs/${job.id}"
        return try {
            requireUserId()
            if (actorRole == UserRole.MODERATOR) {
                require(newStatus in listOf("FLAGGED", "PAUSED", "PENDING_APPROVAL")) {
                    "Moderators can only flag or pause listings."
                }
            } else {
                require(actorRole.canManageJobs()) { "Insufficient permissions to update jobs." }
            }
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (scamFlag != null) updates["scamRiskFlag"] = scamFlag
            if (scamNote != null) updates["scamRiskNote"] = scamNote.take(400)
            db.collection("jobs").document(job.id).update(updates).await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "JOB_$newStatus",
                targetType = "JOB",
                targetId = job.id,
                targetLabel = job.title,
                details = "Changed job status from ${job.status} to $newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminEditJob(
        actorRole: UserRole,
        job: JobListing
    ): Result<Unit> {
        val path = "jobs/${job.id}"
        return try {
            requireUserId()
            require(actorRole.canManageJobs()) { "Insufficient permissions to edit jobs." }
            require(job.title.trim().length >= 2) { "Title is too short." }
            require(job.description.trim().length >= 10) { "Description must be at least 10 characters." }
            db.collection("jobs").document(job.id).update(
                mapOf(
                    "title" to job.title.trim().take(160),
                    "category" to job.category.ifBlank { "Software Development" }.take(80),
                    "country" to job.country.ifBlank { "Global / Remote" }.take(80),
                    "workplaceType" to WorkplaceType.safeFrom(job.workplaceType).name,
                    "salaryMin" to job.salaryMin.coerceAtLeast(0L),
                    "salaryMax" to job.salaryMax.coerceAtLeast(0L),
                    "description" to job.description.trim().take(4000),
                    "status" to job.status,
                    "companyVerified" to job.companyVerified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "EDIT_JOB",
                targetType = "JOB",
                targetId = job.id,
                targetLabel = job.title,
                details = "Admin edited listing (${job.category}, status=${job.status})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteJob(actorRole: UserRole, job: JobListing): Result<Unit> {
        val path = "jobs/${job.id}"
        return try {
            requireUserId()
            require(actorRole.canDeleteJobs()) { "Insufficient permissions to delete jobs." }
            db.collection("jobs").document(job.id).delete().await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "DELETE_JOB",
                targetType = "JOB",
                targetId = job.id,
                targetLabel = job.title,
                details = "Deleted job from ${job.companyName}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(
        reportId: String,
        newStatus: String,
        actorRole: UserRole = UserRole.ADMIN,
        targetTitle: String = reportId
    ): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            require(actorRole.canModerateContent()) { "Insufficient permissions to resolve reports." }
            db.collection("reports").document(reportId)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "REPORT_$newStatus",
                targetType = "REPORT",
                targetId = reportId,
                targetLabel = targetTitle,
                details = "Updated moderation report to $newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserStatus(
        actorRole: UserRole,
        targetUser: UserProfile,
        newStatus: String
    ): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            val actorUid = requireUserId()
            require(actorRole.canManageUsers()) { "Insufficient permissions to suspend/activate users." }
            require(targetUser.userId != actorUid) { "Cannot suspend your own active admin account." }
            if (!actorRole.isSuperAdmin()) {
                require(!targetUser.roleEnum().isStaffRole()) { "Only Super Admin can modify administrator accounts." }
            }
            db.collection("users").document(targetUser.userId)
                .update(mapOf("accountStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = if (newStatus == "SUSPENDED") "SUSPEND_USER" else "ACTIVATE_USER",
                targetType = "USER",
                targetId = targetUser.userId,
                targetLabel = targetUser.displayName,
                details = "Changed accountStatus to $newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun superAdminAssignUserRole(
        actorRole: UserRole,
        targetUser: UserProfile,
        newRole: UserRole
    ): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            val actorUid = requireUserId()
            require(actorRole.canManageAdmins()) { "Only Super Admin can change user roles." }
            require(targetUser.userId != actorUid) { "Cannot change your own Super Admin role from the UI." }
            require(newRole != UserRole.SUPER_ADMIN) { "Super Admin role can only be granted via server migration." }
            db.collection("users").document(targetUser.userId)
                .update(mapOf("role" to newRole.name, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            val adminRef = db.collection("admins").document(targetUser.userId)
            val existingAdmin = adminRef.get().await()
            if (newRole == UserRole.ADMIN || newRole == UserRole.MODERATOR) {
                if (existingAdmin.exists()) {
                    adminRef.update(
                        mapOf(
                            "displayName" to targetUser.displayName.ifBlank { "Staff Member" }.take(120),
                            "role" to newRole.name,
                            "status" to "ACTIVE",
                            "assignedBy" to actorUid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    adminRef.set(
                        mapOf(
                            "userId" to targetUser.userId,
                            "email" to targetUser.email.ifBlank { "${targetUser.userId}@workbridge.local" }.take(160),
                            "displayName" to targetUser.displayName.ifBlank { "Staff Member" }.take(120),
                            "role" to newRole.name,
                            "status" to "ACTIVE",
                            "assignedBy" to actorUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (existingAdmin.exists()) {
                adminRef.delete().await()
            }
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "ASSIGN_ROLE_${newRole.name}",
                targetType = "USER",
                targetId = targetUser.userId,
                targetLabel = targetUser.displayName,
                details = "Updated role from ${targetUser.role} to ${newRole.name}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun superAdminUpdateAdminStatus(
        actorRole: UserRole,
        assignment: AdminAssignment,
        newRole: UserRole,
        newStatus: String
    ): Result<Unit> {
        val path = "admins/${assignment.userId}"
        return try {
            val actorUid = requireUserId()
            require(actorRole.canManageAdmins()) { "Only Super Admin can manage administrators." }
            require(assignment.userId != actorUid && assignment.roleEnum() != UserRole.SUPER_ADMIN) {
                "Founder Super Admin account cannot be modified here."
            }
            require(newRole in UserRole.assignableStaffRoles) { "Role must be ADMIN or MODERATOR." }
            db.collection("admins").document(assignment.userId).update(
                mapOf(
                    "displayName" to assignment.displayName.ifBlank { "Staff Member" }.take(120),
                    "role" to newRole.name,
                    "status" to newStatus,
                    "assignedBy" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(assignment.userId)
                .update(mapOf("role" to newRole.name, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "ADMIN_STATUS_$newStatus",
                targetType = "ADMIN",
                targetId = assignment.userId,
                targetLabel = assignment.displayName,
                details = "Set staff role=${newRole.name}, status=$newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun superAdminRevokeAdmin(actorRole: UserRole, assignment: AdminAssignment): Result<Unit> {
        val path = "admins/${assignment.userId}"
        return try {
            val actorUid = requireUserId()
            require(actorRole.canManageAdmins()) { "Only Super Admin can revoke administrators." }
            require(assignment.userId != actorUid && assignment.roleEnum() != UserRole.SUPER_ADMIN) {
                "Founder Super Admin cannot be revoked."
            }
            db.collection("admins").document(assignment.userId).delete().await()
            db.collection("users").document(assignment.userId)
                .update(mapOf("role" to UserRole.JOB_SEEKER.name, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "REVOKE_ADMIN",
                targetType = "ADMIN",
                targetId = assignment.userId,
                targetLabel = assignment.displayName,
                details = "Revoked ${assignment.role} access"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminModerateFreelanceProject(
        actorRole: UserRole,
        project: FreelanceProject,
        newStatus: String
    ): Result<Unit> {
        val path = "freelance_projects/${project.id}"
        return try {
            requireUserId()
            require(actorRole.canManageJobs()) { "Insufficient permissions to moderate freelance projects." }
            db.collection("freelance_projects").document(project.id)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "FREELANCE_PROJECT_$newStatus",
                targetType = "PROJECT",
                targetId = project.id,
                targetLabel = project.title,
                details = "Set freelance project status=$newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminModerateFreelancer(
        actorRole: UserRole,
        freelancer: FreelancerProfile,
        newStatus: String
    ): Result<Unit> {
        val path = "freelancer_profiles/${freelancer.ownerId}"
        return try {
            requireUserId()
            require(actorRole.canManageUsers()) { "Insufficient permissions to moderate freelancers." }
            db.collection("freelancer_profiles").document(freelancer.ownerId)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "FREELANCER_$newStatus",
                targetType = "FREELANCER",
                targetId = freelancer.ownerId,
                targetLabel = freelancer.displayName,
                details = "Set freelancer profile status=$newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun superAdminUpdatePlatformConfig(
        actorRole: UserRole,
        config: PlatformConfig
    ): Result<Unit> {
        val path = "system_config/platform"
        return try {
            val uid = requireUserId()
            require(actorRole.canManageSystemConfig()) { "Only Super Admin can update platform configuration." }
            val cleanCats = config.categories.map { it.trim() }.filter { it.length >= 2 }.distinct().take(40)
            require(cleanCats.isNotEmpty()) { "At least one job category is required." }
            db.collection("system_config").document("platform").set(
                mapOf(
                    "categories" to cleanCats,
                    "aiSearchEnabled" to config.aiSearchEnabled,
                    "aiCareerMentorEnabled" to config.aiCareerMentorEnabled,
                    "aiCvCoachEnabled" to config.aiCvCoachEnabled,
                    "aiScamCheckEnabled" to config.aiScamCheckEnabled,
                    "requireJobApproval" to config.requireJobApproval,
                    "maintenanceMode" to config.maintenanceMode,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLogInternal(
                actorRole = actorRole,
                action = "UPDATE_PLATFORM_CONFIG",
                targetType = "SYSTEM",
                targetId = "platform",
                targetLabel = "Platform & AI Config",
                details = "Categories=${cleanCats.size}, aiSearch=${config.aiSearchEnabled}, jobApproval=${config.requireJobApproval}, maintenance=${config.maintenanceMode}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- EXPLICIT DEMO DATA SEEDING (CLEARLY LABELED AS SAMPLE DATA) ---
    suspend fun seedClearlyLabeledSampleOpportunities(userDisplayName: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val sampleCompanyId = "sample_company_$uid".take(120)
            val compRef = db.collection("companies").document(sampleCompanyId)
            if (!compRef.get().await().exists()) {
                compRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to "Sample Global Tech Hub",
                        "industry" to "Software Development",
                        "country" to "Global / Remote",
                        "city" to "Remote Worldwide",
                        "website" to "https://example.org",
                        "description" to "Clearly labeled sample employer profile for exploring WorkBridge workflows.",
                        "size" to "51-200",
                        "verificationStatus" to "PENDING",
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val sampleJobs = listOf(
                mapOf(
                    "ownerId" to uid,
                    "companyId" to sampleCompanyId,
                    "companyName" to "Sample Global Tech Hub",
                    "companyVerified" to false,
                    "title" to "[Sample] Junior Android & Kotlin Developer",
                    "category" to "Software Development",
                    "country" to "Global / Remote",
                    "city" to "Addis Ababa / Remote",
                    "workplaceType" to "REMOTE",
                    "employmentType" to "Full-time",
                    "experienceLevel" to "Junior (1-2 yrs)",
                    "educationLevel" to "Any / Skills-Based",
                    "salaryMin" to 28000L,
                    "salaryMax" to 45000L,
                    "currency" to "USD",
                    "description" to "Sample demonstration vacancy: Collaborate across international time zones to build accessible mobile tools using Jetpack Compose and Kotlin.",
                    "responsibilities" to listOf("Build responsive Compose screens", "Write clean unit tests", "Collaborate asynchronously"),
                    "qualifications" to listOf("Kotlin fundamentals", "Git workflow", "Strong communication"),
                    "requiredSkills" to listOf("Kotlin", "Jetpack Compose", "Firebase", "REST APIs"),
                    "applicationDeadline" to "2027-03-31",
                    "applicationMethod" to "Apply directly on WorkBridge",
                    "scamRiskFlag" to false,
                    "scamRiskNote" to "",
                    "sampleListing" to true,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "ownerId" to uid,
                    "companyId" to sampleCompanyId,
                    "companyName" to "Sample Global Tech Hub",
                    "companyVerified" to false,
                    "title" to "[Sample] Multilingual AI Data Annotation Specialist",
                    "category" to "Data Annotation",
                    "country" to "Kenya",
                    "city" to "Nairobi / Remote",
                    "workplaceType" to "REMOTE",
                    "employmentType" to "Contract",
                    "experienceLevel" to "Entry / Fresh Graduate",
                    "educationLevel" to "Any / Skills-Based",
                    "salaryMin" to 1200L,
                    "salaryMax" to 2200L,
                    "currency" to "USD",
                    "description" to "Sample demonstration vacancy: Evaluate and curate high-quality multilingual datasets for global AI systems. Flexible remote hours.",
                    "responsibilities" to listOf("Annotate text quality", "Verify translation accuracy", "Document edge cases"),
                    "qualifications" to listOf("Fluency in English plus Amharic, Oromo, Swahili, Arabic, or French"),
                    "requiredSkills" to listOf("Data Annotation", "Linguistics", "Attention to Detail"),
                    "applicationDeadline" to "2027-04-15",
                    "applicationMethod" to "Apply directly on WorkBridge",
                    "scamRiskFlag" to false,
                    "scamRiskNote" to "",
                    "sampleListing" to true,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            sampleJobs.forEach { payload ->
                db.collection("jobs").document().set(payload).await()
            }

            db.collection("freelance_projects").document().set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to userDisplayName.ifBlank { "Sample Client" },
                    "title" to "[Sample] Mobile UI/UX Localization & Design Audit",
                    "category" to "Graphic Design",
                    "description" to "Sample freelance project: Review onboarding screens for international accessibility, RTL support, and low-bandwidth clarity.",
                    "budgetMin" to 250L,
                    "budgetMax" to 450L,
                    "currency" to "USD",
                    "skills" to listOf("UI/UX Design", "Localization", "Accessibility"),
                    "milestones" to listOf("Audit report (40%)", "Updated Figma components (60%)"),
                    "sampleProject" to true,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "sample_seed")
            Result.failure(e)
        }
    }

    suspend fun uploadCuratedJobsPack(
        userDisplayName: String,
        isVerifiedAdmin: Boolean
    ): Result<Int> {
        return try {
            val uid = requireUserId()
            val partnerCompanyId = "partner_company_$uid".take(120)
            val compRef = db.collection("companies").document(partnerCompanyId)
            val existingComp = compRef.get().await()
            var compVerified = existingComp.getString("verificationStatus") == "VERIFIED"
            if (!existingComp.exists()) {
                compRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to if (isVerifiedAdmin) "WorkBridge Verified Partners" else "${userDisplayName.ifBlank { "Global" }} Hiring Hub",
                        "industry" to "Information Technology",
                        "country" to "Global / Remote",
                        "city" to "Remote Worldwide",
                        "website" to "https://workbridge.global",
                        "description" to "Curated global employment partner organization on WorkBridge.",
                        "size" to "51-200",
                        "verificationStatus" to "PENDING",
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (isVerifiedAdmin && !compVerified) {
                compRef.update(
                    mapOf(
                        "verificationStatus" to "VERIFIED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                compVerified = true
            }

            val templates = com.example.data.model.WorkBridgeCatalog.curatedVerifiedJobsBlueprint
            templates.forEach { tpl ->
                val payload = mapOf(
                    "ownerId" to uid,
                    "companyId" to partnerCompanyId,
                    "companyName" to tpl.companyName,
                    "companyVerified" to compVerified,
                    "title" to tpl.title,
                    "category" to tpl.category,
                    "country" to tpl.country,
                    "city" to tpl.city,
                    "workplaceType" to tpl.workplaceType,
                    "employmentType" to tpl.employmentType,
                    "experienceLevel" to tpl.experienceLevel,
                    "educationLevel" to tpl.educationLevel,
                    "salaryMin" to tpl.salaryMin,
                    "salaryMax" to tpl.salaryMax,
                    "currency" to tpl.currency,
                    "description" to tpl.description,
                    "responsibilities" to tpl.responsibilities,
                    "qualifications" to tpl.qualifications,
                    "requiredSkills" to tpl.requiredSkills,
                    "applicationDeadline" to tpl.applicationDeadline,
                    "applicationMethod" to tpl.applicationMethod,
                    "scamRiskFlag" to false,
                    "scamRiskNote" to "",
                    "sampleListing" to tpl.sampleListing,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("jobs").document().set(payload).await()
            }
            Result.success(templates.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "curated_jobs_upload")
            Result.failure(e)
        }
    }

    suspend fun quickUploadJob(
        companyNameInput: String,
        job: JobListing,
        existingCompanies: List<Company>,
        isVerifiedAdmin: Boolean,
        requireJobApproval: Boolean = false
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val trimmedCompany = companyNameInput.trim().ifBlank { job.companyName.trim() }
            require(trimmedCompany.length >= 2) { "Company name must be at least 2 characters." }

            val matched = existingCompanies.firstOrNull {
                it.id == job.companyId || it.name.equals(trimmedCompany, ignoreCase = true)
            }
            val companyId: String
            var companyVerified: Boolean
            val resolvedCompanyName: String
            if (matched != null) {
                companyId = matched.id
                resolvedCompanyName = matched.name
                companyVerified = matched.verificationStatus == "VERIFIED"
            } else {
                val createdId = createCompany(
                    Company(
                        name = trimmedCompany,
                        industry = job.category.ifBlank { "Information Technology" },
                        country = job.country.ifBlank { "Global / Remote" },
                        city = job.city,
                        description = "Registered on WorkBridge via Quick Job Upload."
                    )
                ).getOrThrow()
                companyId = createdId
                resolvedCompanyName = trimmedCompany
                companyVerified = false
                if (isVerifiedAdmin) {
                    adminVerifyCompany(createdId, "VERIFIED", UserRole.ADMIN, trimmedCompany)
                    companyVerified = true
                }
            }

            val initialStatus = if (requireJobApproval && !isVerifiedAdmin) "PENDING_APPROVAL" else "ACTIVE"
            createJob(
                job = job.copy(
                    ownerId = uid,
                    companyId = companyId,
                    companyName = resolvedCompanyName,
                    companyVerified = companyVerified
                ),
                initialStatus = initialStatus
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
