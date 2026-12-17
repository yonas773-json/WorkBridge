package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ApplicationStatus
import com.example.data.model.Company
import com.example.data.model.FreelanceProject
import com.example.data.model.FreelancerProfile
import com.example.data.model.JobApplication
import com.example.data.model.JobListing
import com.example.data.model.Proposal
import com.example.data.model.ReportItem
import com.example.data.model.ReviewItem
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

    suspend fun createJob(job: JobListing): Result<String> {
        val ref = db.collection("jobs").document()
        return try {
            val uid = requireUserId()
            require(job.title.trim().length >= 2) { "Job title is too short." }
            require(job.description.trim().length >= 10) { "Description must be at least 10 characters." }
            require(job.companyId.isNotBlank()) { "Please select or create a company first." }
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

    // --- ADMIN OBSERVABILITY & MODERATION (GATED BY isAdmin() IN RULES) ---
    fun observeAdminReports(): Flow<List<ReportItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { it.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "reports")
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<com.example.data.model.UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { it.toObjects(com.example.data.model.UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, "users")
        )
    }

    suspend fun adminVerifyCompany(companyId: String, verificationStatus: String): Result<Unit> {
        val path = "companies/$companyId"
        return try {
            requireUserId()
            db.collection("companies").document(companyId)
                .update(mapOf("verificationStatus" to verificationStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, newStatus: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId)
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
}
