package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminAssignment
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.NotificationItem
import com.example.data.model.PlatformConfig
import com.example.data.model.Resume
import com.example.data.model.SavedJob
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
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

class UserContentRepository(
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

    private fun <T> Flow<T>.wrapFirestoreFlow(uid: String, path: String, op: OperationType = OperationType.LIST): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeMyAdminGrant(userId: String): Flow<AdminAssignment?> = flow {
        val uid = requireUserId()
        if (uid != userId) throw IllegalStateException("Cross-user admin check blocked.")
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdminAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreFlow(uid, path, OperationType.GET)
        )
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = requireUserId()
        val path = "system_config/platform"
        emitAll(
            db.collection("system_config").document("platform")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PlatformConfig()
                    } else {
                        PlatformConfig()
                    }
                }
                .wrapFirestoreFlow(uid, path, OperationType.GET)
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        if (uid != userId) throw IllegalStateException("Cross-user profile read blocked.")
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreFlow(uid, path, OperationType.GET)
        )
    }

    suspend fun upsertUserProfile(profile: UserProfile, isNew: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            require(profile.displayName.isNotBlank()) { "Display name is required." }
            val completion = computeProfileCompletion(profile)
            val docRef = db.collection("users").document(currentUid)
            if (isNew) {
                // Only ordinary marketplace roles are self-selectable at onboarding.
                // Privileged roles (SUPER_ADMIN, ADMIN, MODERATOR) MUST be assigned server-side / by Super Admin.
                val requestedRole = profile.roleEnum()
                val safeRole = if (requestedRole in UserRole.selfSelectableRoles) {
                    requestedRole.name
                } else {
                    UserRole.JOB_SEEKER.name
                }
                val payload = mapOf(
                    "userId" to currentUid,
                    "displayName" to profile.displayName.trim().take(120),
                    "email" to profile.email.trim().take(160),
                    "phone" to profile.phone.trim().take(40),
                    "role" to safeRole,
                    "accountStatus" to "ACTIVE",
                    "headline" to profile.headline.trim().take(160),
                    "bio" to profile.bio.trim().take(1500),
                    "country" to profile.country.ifBlank { "Global / Remote" }.take(80),
                    "city" to profile.city.trim().take(80),
                    "currency" to profile.currency.ifBlank { "USD" }.take(12),
                    "timezone" to profile.timezone.ifBlank { "UTC" }.take(60),
                    "language" to profile.language.ifBlank { "en" }.take(30),
                    "experienceLevel" to profile.experienceLevel.take(40),
                    "educationLevel" to profile.educationLevel.take(60),
                    "skills" to profile.skills.take(30),
                    "photoUrl" to profile.photoUrl.take(600),
                    "verified" to false,
                    "completionPercent" to completion,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != "" || it == profile.displayName }
                docRef.set(payload).await()
            } else {
                // Never include role, verified, or accountStatus in self-update payload (anti-privilege-escalation).
                val updatePayload = mapOf(
                    "displayName" to profile.displayName.trim().take(120),
                    "email" to profile.email.trim().take(160),
                    "phone" to profile.phone.trim().take(40),
                    "headline" to profile.headline.trim().take(160),
                    "bio" to profile.bio.trim().take(1500),
                    "country" to profile.country.ifBlank { "Global / Remote" }.take(80),
                    "city" to profile.city.trim().take(80),
                    "currency" to profile.currency.ifBlank { "USD" }.take(12),
                    "timezone" to profile.timezone.ifBlank { "UTC" }.take(60),
                    "language" to profile.language.ifBlank { "en" }.take(30),
                    "experienceLevel" to profile.experienceLevel.take(40),
                    "educationLevel" to profile.educationLevel.take(60),
                    "skills" to profile.skills.take(30),
                    "photoUrl" to profile.photoUrl.take(600),
                    "completionPercent" to completion,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun computeProfileCompletion(p: UserProfile): Int {
        var score = 20
        if (p.displayName.isNotBlank()) score += 10
        if (p.headline.isNotBlank()) score += 15
        if (p.bio.isNotBlank()) score += 15
        if (p.phone.isNotBlank()) score += 10
        if (p.city.isNotBlank()) score += 10
        if (p.skills.isNotEmpty()) score += 20
        return score.coerceIn(0, 100)
    }

    // --- SAVED JOBS ---
    fun observeSavedJobs(userId: String): Flow<List<SavedJob>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/saved_jobs"
        emitAll(
            db.collection("users").document(uid).collection("saved_jobs")
                .snapshots()
                .map { snap -> snap.toObjects(SavedJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, path)
        )
    }

    suspend fun toggleSaveJob(
        jobId: String,
        jobTitle: String,
        companyName: String,
        location: String,
        salarySummary: String,
        currentlySaved: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/saved_jobs/$jobId"
        return try {
            val currentUid = requireUserId()
            require(jobId.isNotBlank()) { "Job ID required" }
            val ref = db.collection("users").document(currentUid).collection("saved_jobs").document(jobId)
            if (currentlySaved) {
                ref.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to currentUid,
                    "jobId" to jobId,
                    "jobTitle" to jobTitle.take(160),
                    "companyName" to companyName.take(120),
                    "location" to location.take(140),
                    "salarySummary" to salarySummary.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- RESUMES (CV BUILDER) ---
    fun observeResumes(userId: String): Flow<List<Resume>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/resumes"
        emitAll(
            db.collection("users").document(uid).collection("resumes")
                .snapshots()
                .map { snap -> snap.toObjects(Resume::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, path)
        )
    }

    suspend fun saveResume(resume: Resume): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val isNew = resume.id.isBlank()
        val docRef = if (isNew) {
            db.collection("users").document(uid).collection("resumes").document()
        } else {
            db.collection("users").document(uid).collection("resumes").document(resume.id)
        }
        return try {
            val currentUid = requireUserId()
            require(resume.title.isNotBlank() && resume.fullName.isNotBlank()) { "CV title and full name are required." }
            if (isNew) {
                val payload = mapOf(
                    "userId" to currentUid,
                    "title" to resume.title.trim().take(120),
                    "templateStyle" to resume.templateEnum().name,
                    "fullName" to resume.fullName.trim().take(120),
                    "email" to resume.email.trim().take(160),
                    "phone" to resume.phone.trim().take(40),
                    "location" to resume.location.trim().take(120),
                    "summary" to resume.summary.trim().take(2000),
                    "skills" to resume.skills.take(40),
                    "languages" to resume.languages.take(20),
                    "certifications" to resume.certifications.take(25),
                    "experiences" to resume.experiences.take(20),
                    "educations" to resume.educations.take(15),
                    "projects" to resume.projects.take(15),
                    "references" to resume.references.trim().take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "title" to resume.title.trim().take(120),
                    "templateStyle" to resume.templateEnum().name,
                    "fullName" to resume.fullName.trim().take(120),
                    "email" to resume.email.trim().take(160),
                    "phone" to resume.phone.trim().take(40),
                    "location" to resume.location.trim().take(120),
                    "summary" to resume.summary.trim().take(2000),
                    "skills" to resume.skills.take(40),
                    "languages" to resume.languages.take(20),
                    "certifications" to resume.certifications.take(25),
                    "experiences" to resume.experiences.take(20),
                    "educations" to resume.educations.take(15),
                    "projects" to resume.projects.take(15),
                    "references" to resume.references.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteResume(resumeId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/resumes/$resumeId"
        return try {
            val currentUid = requireUserId()
            require(resumeId.isNotBlank())
            db.collection("users").document(currentUid).collection("resumes").document(resumeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap -> snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, path)
        )
    }

    suspend fun sendNotification(targetUserId: String, title: String, body: String, category: String): Result<Unit> {
        val senderUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("users").document(targetUserId).collection("notifications").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to targetUserId,
                "senderId" to uid,
                "title" to title.take(160),
                "body" to body.take(500),
                "category" to category,
                "read" to false,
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/notifications/$notificationId"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid).collection("notifications").document(notificationId)
                .update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS & MESSAGES ---
    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap -> snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, path)
        )
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(uid, path)
        )
    }

    suspend fun startOrSendMessage(
        recipientId: String,
        recipientName: String,
        senderName: String,
        contextTitle: String,
        messageBody: String,
        attachmentName: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (recipientId == uid) return Result.failure(IllegalArgumentException("Cannot message yourself."))
        val pair = listOf(uid, recipientId).sorted()
        val convId = "${pair[0]}_${pair[1]}".take(128)
        val convRef = db.collection("conversations").document(convId)
        val msgRef = convRef.collection("messages").document()
        return try {
            val currentUid = requireUserId()
            require(messageBody.isNotBlank()) { "Message cannot be empty." }
            val names = if (pair[0] == currentUid) listOf(senderName, recipientName) else listOf(recipientName, senderName)
            val existingConv = convRef.get().await()
            if (!existingConv.exists()) {
                convRef.set(
                    mapOf(
                        "participantIds" to pair,
                        "participantNames" to names,
                        "contextTitle" to contextTitle.take(160),
                        "lastMessage" to messageBody.take(1000),
                        "lastSenderId" to currentUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                convRef.update(
                    mapOf(
                        "lastMessage" to messageBody.take(1000),
                        "lastSenderId" to currentUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val msgPayload = mutableMapOf<String, Any>(
                "conversationId" to convId,
                "senderId" to currentUid,
                "senderName" to senderName.take(120),
                "participantIds" to pair,
                "body" to messageBody.take(2500),
                "readBy" to listOf(currentUid),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (attachmentName.isNotBlank()) {
                msgPayload["attachmentName"] = attachmentName.take(200)
            }
            msgRef.set(msgPayload).await()

            sendNotification(
                targetUserId = recipientId,
                title = "New message from $senderName",
                body = messageBody.take(140),
                category = "MESSAGE"
            )
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessageInConversation(
        conversation: Conversation,
        senderName: String,
        body: String,
        attachmentName: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()
        return try {
            val currentUid = requireUserId()
            require(body.isNotBlank()) { "Message cannot be empty." }
            convRef.update(
                mapOf(
                    "lastMessage" to body.take(1000),
                    "lastSenderId" to currentUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val msgPayload = mutableMapOf<String, Any>(
                "conversationId" to conversation.id,
                "senderId" to currentUid,
                "senderName" to senderName.take(120),
                "participantIds" to conversation.participantIds,
                "body" to body.take(2500),
                "readBy" to listOf(currentUid),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (attachmentName.isNotBlank()) {
                msgPayload["attachmentName"] = attachmentName.take(200)
            }
            msgRef.set(msgPayload).await()

            val otherId = conversation.participantIds.firstOrNull { it != currentUid }
            if (!otherId.isNullOrBlank()) {
                sendNotification(
                    targetUserId = otherId,
                    title = "Message from $senderName",
                    body = body.take(140),
                    category = "MESSAGE"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }
}
