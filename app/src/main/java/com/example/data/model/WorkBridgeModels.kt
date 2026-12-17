package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val subtitle: String) {
    JOB_SEEKER("Job Seeker", "Find global roles, build CVs, and track applications"),
    EMPLOYER("Employer", "Register companies, post vacancies, and hire talent"),
    FREELANCER("Freelancer", "Offer services, bid on projects, and grow globally"),
    RECRUITER("Recruiter", "Source candidates and manage hiring pipelines"),
    ADMIN("Administrator", "Moderate platform trust, verifications, and analytics");

    companion object {
        fun safeFrom(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: JOB_SEEKER
    }
}

enum class WorkplaceType(val label: String) {
    REMOTE("Remote"),
    HYBRID("Hybrid"),
    ONSITE("Onsite");

    companion object {
        fun safeFrom(raw: String?): WorkplaceType =
            entries.firstOrNull { it.name == raw } ?: REMOTE
    }
}

enum class ApplicationStatus(val label: String) {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    SHORTLISTED("Shortlisted"),
    INTERVIEW("Interview"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    WITHDRAWN("Withdrawn");

    fun isTerminal(): Boolean = this == ACCEPTED || this == REJECTED || this == WITHDRAWN

    companion object {
        fun safeFrom(raw: String?): ApplicationStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class CvTemplateStyle(val label: String, val description: String) {
    EXECUTIVE("Executive Navy", "Structured header with deep navy accents"),
    MODERN_TEAL("Modern Teal", "Clean two-tone visual hierarchy"),
    MINIMAL("Global Minimal", "ATS-friendly crisp typography");

    companion object {
        fun safeFrom(raw: String?): CvTemplateStyle =
            entries.firstOrNull { it.name == raw } ?: EXECUTIVE
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.JOB_SEEKER.name,
    val headline: String = "",
    val bio: String = "",
    val country: String = "Ethiopia",
    val city: String = "",
    val currency: String = "USD",
    val timezone: String = "UTC",
    val language: String = "en",
    val experienceLevel: String = "Mid-Level",
    val educationLevel: String = "Bachelor's Degree",
    val skills: List<String> = emptyList(),
    val photoUrl: String = "",
    val verified: Boolean = false,
    val completionPercent: Int = 25,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.safeFrom(role)
}

@Keep
@IgnoreExtraProperties
data class Company(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val industry: String = "",
    val country: String = "",
    val city: String = "",
    val website: String = "",
    val description: String = "",
    val size: String = "11-50",
    val logoUrl: String = "",
    val verificationStatus: String = "PENDING",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JobListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val companyId: String = "",
    val companyName: String = "",
    val companyVerified: Boolean = false,
    val title: String = "",
    val category: String = "",
    val country: String = "",
    val city: String = "",
    val workplaceType: String = WorkplaceType.REMOTE.name,
    val employmentType: String = "Full-time",
    val experienceLevel: String = "Mid-Level",
    val educationLevel: String = "Bachelor's Degree",
    val salaryMin: Long = 0L,
    val salaryMax: Long = 0L,
    val currency: String = "USD",
    val description: String = "",
    val responsibilities: List<String> = emptyList(),
    val qualifications: List<String> = emptyList(),
    val requiredSkills: List<String> = emptyList(),
    val applicationDeadline: String = "",
    val applicationMethod: String = "Apply directly on WorkBridge",
    val scamRiskFlag: Boolean = false,
    val scamRiskNote: String = "",
    val sampleListing: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formattedSalary(): String {
        return when {
            salaryMin > 0L && salaryMax > 0L -> "$currency %,d – %,d".format(salaryMin, salaryMax)
            salaryMin > 0L -> "$currency %,d+".format(salaryMin)
            salaryMax > 0L -> "Up to $currency %,d".format(salaryMax)
            else -> "$currency Competitive"
        }
    }

    fun locationDisplay(): String {
        val place = listOf(city, country).filter { it.isNotBlank() }.joinToString(", ")
        val mode = WorkplaceType.safeFrom(workplaceType).label
        return if (place.isNotBlank()) "$place · $mode" else mode
    }
}

@Keep
@IgnoreExtraProperties
data class JobApplication(
    @DocumentId val id: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val companyName: String = "",
    val applicantId: String = "",
    val applicantName: String = "",
    val applicantEmail: String = "",
    val employerId: String = "",
    val resumeId: String = "",
    val coverLetter: String = "",
    val status: String = ApplicationStatus.SUBMITTED.name,
    val employerNotes: String = "",
    val interviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): ApplicationStatus = ApplicationStatus.safeFrom(status)
}

@Keep
@IgnoreExtraProperties
data class SavedJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val companyName: String = "",
    val location: String = "",
    val salarySummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Resume(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "My Professional CV",
    val templateStyle: String = CvTemplateStyle.EXECUTIVE.name,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val summary: String = "",
    val skills: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val certifications: List<String> = emptyList(),
    val experiences: List<String> = emptyList(),
    val educations: List<String> = emptyList(),
    val projects: List<String> = emptyList(),
    val references: String = "Available upon request",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun templateEnum(): CvTemplateStyle = CvTemplateStyle.safeFrom(templateStyle)
}

@Keep
@IgnoreExtraProperties
data class FreelanceProject(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val budgetMin: Long = 0L,
    val budgetMax: Long = 0L,
    val currency: String = "USD",
    val skills: List<String> = emptyList(),
    val milestones: List<String> = emptyList(),
    val assignedFreelancerId: String = "",
    val sampleProject: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun budgetDisplay(): String {
        return when {
            budgetMin > 0L && budgetMax > 0L -> "$currency %,d – %,d".format(budgetMin, budgetMax)
            budgetMax > 0L -> "Up to $currency %,d".format(budgetMax)
            else -> "$currency Negotiable"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FreelancerProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val displayName: String = "",
    val serviceTitle: String = "",
    val category: String = "",
    val bio: String = "",
    val hourlyRate: Long = 0L,
    val currency: String = "USD",
    val country: String = "",
    val skills: List<String> = emptyList(),
    val portfolioLinks: List<String> = emptyList(),
    val ratingAvg: Double = 0.0,
    val reviewCount: Long = 0L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Proposal(
    @DocumentId val id: String = "",
    val projectId: String = "",
    val projectTitle: String = "",
    val clientId: String = "",
    val freelancerId: String = "",
    val freelancerName: String = "",
    val coverLetter: String = "",
    val bidAmount: Long = 0L,
    val currency: String = "USD",
    val deliveryDays: Long = 7L,
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    val contextTitle: String = "",
    val lastMessage: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantIds: List<String> = emptyList(),
    val body: String = "",
    val attachmentName: String = "",
    val readBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "JOB",
    val targetId: String = "",
    val targetTitle: String = "",
    val reason: String = "",
    val details: String = "",
    val aiRiskSummary: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReviewItem(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null
)

object WorkBridgeCatalog {
    const val BOOTSTRAPPED_ADMIN_EMAIL = "yonasinternetexam2@gmail.com"

    val jobCategories = listOf(
        "Information Technology",
        "Software Development",
        "Data Science",
        "Artificial Intelligence",
        "Marketing",
        "Customer Service",
        "Engineering",
        "Healthcare",
        "Education",
        "Finance",
        "Design",
        "Administration",
        "Remote Freelancing",
        "Digital Marketing",
        "Data Annotation"
    )

    val freelanceCategories = listOf(
        "Programming",
        "Graphic Design",
        "Writing",
        "Translation",
        "Virtual Assistance",
        "Marketing",
        "Data Annotation",
        "Transcription"
    )

    val employmentTypes = listOf(
        "Full-time",
        "Part-time",
        "Contract",
        "Internship",
        "Freelance",
        "Temporary",
        "Remote"
    )

    val experienceLevels = listOf(
        "Entry / Fresh Graduate",
        "Junior (1-2 yrs)",
        "Mid-Level (3-5 yrs)",
        "Senior (5+ yrs)",
        "Lead / Principal"
    )

    val educationLevels = listOf(
        "Any / Skills-Based",
        "High School / Diploma",
        "Associate Degree",
        "Bachelor's Degree",
        "Master's Degree / PhD"
    )

    val countries = listOf(
        "Global / Remote",
        "Ethiopia",
        "Kenya",
        "Nigeria",
        "Ghana",
        "South Africa",
        "Egypt",
        "United States",
        "United Kingdom",
        "Canada",
        "Germany",
        "United Arab Emirates",
        "India",
        "Philippines",
        "Brazil"
    )

    val currencies = listOf(
        "USD", "EUR", "GBP", "ETB", "KES", "NGN", "ZAR", "CAD", "AED", "INR"
    )

    val timezones = listOf(
        "UTC",
        "Africa/Addis_Ababa (EAT, UTC+3)",
        "Africa/Nairobi (EAT, UTC+3)",
        "Africa/Lagos (WAT, UTC+1)",
        "Europe/London (GMT/BST)",
        "Europe/Berlin (CET)",
        "America/New_York (EST)",
        "America/Los_Angeles (PST)",
        "Asia/Dubai (GST, UTC+4)",
        "Asia/Kolkata (IST, UTC+5:30)"
    )

    data class LanguageOption(val code: String, val nativeName: String, val englishName: String)

    val supportedLanguages = listOf(
        LanguageOption("en", "English", "English"),
        LanguageOption("am", "አማርኛ", "Amharic"),
        LanguageOption("om", "Afaan Oromoo", "Afaan Oromo"),
        LanguageOption("ar", "العربية", "Arabic"),
        LanguageOption("fr", "Français", "French"),
        LanguageOption("es", "Español", "Spanish")
    )

    fun localizedNavLabel(languageCode: String, key: String): String {
        return when (languageCode) {
            "am" -> when (key) {
                "home" -> "መነሻ"
                "jobs" -> "ስራዎች"
                "freelance" -> "ፍሪላንስ"
                "ai" -> "AI ረዳት"
                "applications" -> "ማመልከቻ"
                "messages" -> "መልዕክት"
                "profile" -> "መገለጫ"
                else -> key
            }
            "om" -> when (key) {
                "home" -> "Mana"
                "jobs" -> "Hojii"
                "freelance" -> "Bilisummaa"
                "ai" -> "Gargaaraa AI"
                "applications" -> "Iyyannoo"
                "messages" -> "Ergaa"
                "profile" -> "Piroofaayilii"
                else -> key
            }
            "fr" -> when (key) {
                "home" -> "Accueil"
                "jobs" -> "Emplois"
                "freelance" -> "Freelance"
                "ai" -> "Assistant IA"
                "applications" -> "Candidatures"
                "messages" -> "Messages"
                "profile" -> "Profil"
                else -> key
            }
            "es" -> when (key) {
                "home" -> "Inicio"
                "jobs" -> "Empleos"
                "freelance" -> "Freelance"
                "ai" -> "Asistente IA"
                "applications" -> "Postulaciones"
                "messages" -> "Mensajes"
                "profile" -> "Perfil"
                else -> key
            }
            "ar" -> when (key) {
                "home" -> "الرئيسية"
                "jobs" -> "الوظائف"
                "freelance" -> "عمل حر"
                "ai" -> "مساعد الذكاء"
                "applications" -> "الطلبات"
                "messages" -> "الرسائل"
                "profile" -> "الملف"
                else -> key
            }
            else -> when (key) {
                "home" -> "Home"
                "jobs" -> "Find Jobs"
                "freelance" -> "Freelance"
                "ai" -> "AI Mentor"
                "applications" -> "Applications"
                "messages" -> "Messages"
                "profile" -> "Profile"
                else -> key
            }
        }
    }
}
