package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val subtitle: String) {
    SUPER_ADMIN("Super Admin", "Full platform authority, admins, settings & analytics"),
    ADMIN("Administrator", "Manage companies, job approvals, users, and reports"),
    MODERATOR("Moderator", "Review reports and flag suspicious listings"),
    EMPLOYER("Employer", "Register companies, post vacancies, and hire talent"),
    JOB_SEEKER("Job Seeker", "Find global roles, build CVs, and track applications"),
    FREELANCER("Freelancer", "Offer services, bid on projects, and grow globally"),
    RECRUITER("Recruiter", "Source candidates and manage hiring pipelines");

    fun isStaffRole(): Boolean = this == SUPER_ADMIN || this == ADMIN || this == MODERATOR
    fun isSuperAdmin(): Boolean = this == SUPER_ADMIN
    fun canManageCompanies(): Boolean = this == SUPER_ADMIN || this == ADMIN
    fun canManageUsers(): Boolean = this == SUPER_ADMIN || this == ADMIN
    fun canManageJobs(): Boolean = this == SUPER_ADMIN || this == ADMIN
    fun canDeleteJobs(): Boolean = this == SUPER_ADMIN || this == ADMIN
    fun canModerateContent(): Boolean = this == SUPER_ADMIN || this == ADMIN || this == MODERATOR
    fun canManageAdmins(): Boolean = this == SUPER_ADMIN
    fun canManageSystemConfig(): Boolean = this == SUPER_ADMIN
    fun canViewAuditLogs(): Boolean = this == SUPER_ADMIN

    companion object {
        val selfSelectableRoles: List<UserRole> = listOf(JOB_SEEKER, EMPLOYER, FREELANCER)
        val assignableStaffRoles: List<UserRole> = listOf(ADMIN, MODERATOR)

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
    MINIMAL("Global Minimal", "ATS-friendly crisp typography"),
    CREATIVE_ACCENT("Creative Indigo", "Modern sidebar accent with bold skill tags"),
    ACADEMIC_CLASSIC("Classic Serif", "Formal scholarly & corporate layout");

    companion object {
        fun safeFrom(raw: String?): CvTemplateStyle =
            entries.firstOrNull { it.name == raw } ?: EXECUTIVE
    }
}

data class CvPresetTemplate(
    val id: String,
    val title: String,
    val roleLabel: String,
    val style: CvTemplateStyle,
    val summary: String,
    val skills: List<String>,
    val experiences: List<String>,
    val educations: List<String>,
    val projects: List<String>,
    val certifications: List<String>,
    val languages: List<String>
)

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
    val accountStatus: String = "ACTIVE",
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
    fun isSuspended(): Boolean = accountStatus == "SUSPENDED"
}

@Keep
@IgnoreExtraProperties
data class AdminAssignment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.MODERATOR.name,
    val status: String = "ACTIVE",
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.safeFrom(role)
    fun isActiveStaff(): Boolean = status == "ACTIVE" && roleEnum().isStaffRole()
}

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    val categories: List<String> = WorkBridgeCatalog.jobCategories,
    val aiSearchEnabled: Boolean = true,
    val aiCareerMentorEnabled: Boolean = true,
    val aiCvCoachEnabled: Boolean = true,
    val aiScamCheckEnabled: Boolean = true,
    val requireJobApproval: Boolean = false,
    val maintenanceMode: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorEmail: String = "",
    val actorRole: String = UserRole.SUPER_ADMIN.name,
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val targetLabel: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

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
    const val OWNER_ADMIN_EMAIL = "yonasinternetexam2@gmail.com"
    const val BOOTSTRAPPED_ADMIN_EMAIL = OWNER_ADMIN_EMAIL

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

    fun effectiveJobCategories(config: PlatformConfig?): List<String> =
        config?.categories?.filter { it.isNotBlank() }?.ifEmpty { jobCategories } ?: jobCategories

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

    val cvPresetTemplates: List<CvPresetTemplate> = listOf(
        CvPresetTemplate(
            id = "tpl_software",
            title = "Software & Mobile Engineer CV",
            roleLabel = "Software Development",
            style = CvTemplateStyle.EXECUTIVE,
            summary = "Results-driven software engineer experienced in building reliable mobile and cloud applications with clean architecture, automated testing, and async remote collaboration.",
            skills = listOf("Kotlin", "Jetpack Compose", "REST APIs", "Firebase", "Git", "Unit Testing"),
            experiences = listOf(
                "Mobile Software Engineer — Built responsive Material 3 features and reduced crash rate by 35%.",
                "Junior Developer — Delivered API integrations and agile sprints across distributed teams."
            ),
            educations = listOf("B.Sc. in Computer Science / Software Engineering"),
            projects = listOf("Cross-Timezone Task Tracker — Offline-first mobile client with cloud sync"),
            certifications = listOf("Google Associate Android Developer (Preparation)"),
            languages = listOf("English (Fluent)")
        ),
        CvPresetTemplate(
            id = "tpl_ai_data",
            title = "AI & Data Annotation CV",
            roleLabel = "AI & Data Science",
            style = CvTemplateStyle.MODERN_TEAL,
            summary = "Detail-oriented AI quality evaluator and data analyst skilled in multilingual prompt grading, rubric adherence, dataset auditing, and structured reporting.",
            skills = listOf("Data Annotation", "LLM Evaluation", "Python", "SQL", "Linguistics", "Quality Assurance"),
            experiences = listOf(
                "AI Data Evaluation Specialist — Reviewed 2,500+ multilingual model outputs with 98% QA accuracy.",
                "Research Assistant — Cleaned and labeled structured datasets for NLP benchmarks."
            ),
            educations = listOf("Bachelor's Degree in Information Systems or Linguistics"),
            projects = listOf("Multilingual Rubric Benchmark — Curated culturally accurate evaluation prompts"),
            certifications = listOf("Data Ethics & AI Safety Fundamentals"),
            languages = listOf("English (Fluent)", "Regional Native Language")
        ),
        CvPresetTemplate(
            id = "tpl_customer_success",
            title = "Remote Customer Success CV",
            roleLabel = "Customer Service",
            style = CvTemplateStyle.MINIMAL,
            summary = "Empathetic remote support and operations specialist experienced in SaaS onboarding, ticket resolution, SLA compliance, and multilingual customer advocacy.",
            skills = listOf("Customer Success", "CRM", "Zendesk", "Written Communication", "Onboarding", "Problem Solving"),
            experiences = listOf(
                "Customer Success Associate — Maintained 96% CSAT across 60+ daily global support tickets.",
                "Operations Coordinator — Authored self-serve help guides reducing repeat inquiries by 22%."
            ),
            educations = listOf("B.A. in Business Administration or Communications"),
            projects = listOf("Global Onboarding Playbook — Standardized async walkthrough templates"),
            certifications = listOf("HubSpot Customer Service Certification"),
            languages = listOf("English (Fluent)")
        ),
        CvPresetTemplate(
            id = "tpl_design",
            title = "UI/UX & Product Design CV",
            roleLabel = "Design",
            style = CvTemplateStyle.CREATIVE_ACCENT,
            summary = "Human-centered product designer creating accessible, high-contrast web and mobile interfaces tailored for diverse global bandwidths and screen sizes.",
            skills = listOf("Figma", "Design Systems", "Accessibility", "Wireframing", "User Research", "Prototyping"),
            experiences = listOf(
                "Product Designer — Designed responsive mobile workflows and unified Material 3 token libraries.",
                "UI Freelancer — Delivered interactive prototypes for 6 international startup launches."
            ),
            educations = listOf("B.Des / Certificate in Human-Computer Interaction"),
            projects = listOf("Accessible Job Portal Redesign — Improved contrast & 48dp touch compliance"),
            certifications = listOf("Google UX Design Professional Certificate"),
            languages = listOf("English (Fluent)")
        ),
        CvPresetTemplate(
            id = "tpl_finance",
            title = "Finance & Business Analyst CV",
            roleLabel = "Finance",
            style = CvTemplateStyle.ACADEMIC_CLASSIC,
            summary = "Analytical finance and operations professional proficient in multi-currency budgeting, financial modeling, compliance reporting, and executive dashboards.",
            skills = listOf("Financial Modeling", "Excel / Sheets", "SQL", "Multi-Currency Reconciliation", "Budgeting", "Reporting"),
            experiences = listOf(
                "Financial Analyst — Built monthly cash-flow forecasts across USD, EUR, and local currencies.",
                "Accounts Associate — Audited vendor invoices and streamlined month-end close by 3 days."
            ),
            educations = listOf("B.Sc. in Accounting, Finance, or Economics"),
            projects = listOf("FX Variance Tracker — Automated weekly exchange-rate sensitivity sheet"),
            certifications = listOf("Financial Modeling & Valuation Analyst (FMVA)"),
            languages = listOf("English (Fluent)")
        ),
        CvPresetTemplate(
            id = "tpl_graduate",
            title = "Fresh Graduate & Intern CV",
            roleLabel = "Entry / Internship",
            style = CvTemplateStyle.MINIMAL,
            summary = "Motivated recent graduate with strong academic foundation, hands-on capstone projects, volunteer leadership, and readiness for remote international internships.",
            skills = listOf("Research", "Teamwork", "Digital Literacy", "Google Workspace", "Time Management", "Adaptability"),
            experiences = listOf(
                "University Tech & Career Club Coordinator — Organized peer CV workshops for 120+ students.",
                "Summer Project Intern — Supported documentation, QA testing, and weekly sprint demos."
            ),
            educations = listOf("Bachelor's Degree (2025/2026 Graduate)"),
            projects = listOf("Community Skills Directory — Capstone web/mobile prototype"),
            certifications = listOf("Career Readiness & Remote Collaboration Certificate"),
            languages = listOf("English (Professional)")
        )
    )

    val curatedVerifiedJobsBlueprint: List<JobListing> = listOf(
        JobListing(
            id = "verified_job_1",
            ownerId = "workbridge_verified_partner",
            companyId = "verified_co_1",
            companyName = "Horizon Global Engineering",
            companyVerified = true,
            title = "Kotlin & Jetpack Compose Mobile Engineer",
            category = "Software Development",
            country = "Global / Remote",
            city = "Worldwide Remote",
            workplaceType = WorkplaceType.REMOTE.name,
            employmentType = "Full-time",
            experienceLevel = "Mid-Level (3-5 yrs)",
            educationLevel = "Any / Skills-Based",
            salaryMin = 38000L,
            salaryMax = 62000L,
            currency = "USD",
            description = "Verified remote role: Build accessible Material 3 Android experiences in Kotlin and Jetpack Compose with asynchronous engineering teams across Africa, Europe, and the Americas.",
            responsibilities = listOf("Architect Compose screens & ViewModels", "Integrate Firebase & REST backends", "Write automated unit tests"),
            qualifications = listOf("Strong Kotlin & Coroutines", "Jetpack Compose & Material 3", "Clear written English"),
            requiredSkills = listOf("Kotlin", "Jetpack Compose", "Firebase", "REST APIs", "Git"),
            applicationDeadline = "2027-08-30",
            sampleListing = true
        ),
        JobListing(
            id = "verified_job_2",
            ownerId = "workbridge_verified_partner",
            companyId = "verified_co_1",
            companyName = "Atlas Multilingual AI Lab",
            companyVerified = true,
            title = "Multilingual AI Evaluation & Data Specialist",
            category = "Data Annotation",
            country = "Ethiopia",
            city = "Addis Ababa / Remote",
            workplaceType = WorkplaceType.REMOTE.name,
            employmentType = "Contract",
            experienceLevel = "Entry / Fresh Graduate",
            educationLevel = "Any / Skills-Based",
            salaryMin = 1400L,
            salaryMax = 2600L,
            currency = "USD",
            description = "Verified remote opportunity: Evaluate LLM responses for factual accuracy, safety, and cultural nuance in English, Amharic, Afaan Oromo, Arabic, or French.",
            responsibilities = listOf("Grade AI responses against rubrics", "Write gold-standard multilingual completions", "Flag model hallucinations"),
            qualifications = listOf("Fluency in English + 1 regional language", "Analytical reading & writing"),
            requiredSkills = listOf("Data Annotation", "LLM Evaluation", "Linguistics", "Quality Assurance"),
            applicationDeadline = "2027-07-15",
            sampleListing = true
        ),
        JobListing(
            id = "verified_job_3",
            ownerId = "workbridge_verified_partner",
            companyId = "verified_co_1",
            companyName = "Meridian Cloud Systems",
            companyVerified = true,
            title = "Junior Cloud & Python Backend Developer",
            category = "Artificial Intelligence",
            country = "Kenya",
            city = "Nairobi / Remote",
            workplaceType = WorkplaceType.REMOTE.name,
            employmentType = "Full-time",
            experienceLevel = "Junior (1-2 yrs)",
            educationLevel = "Bachelor's Degree",
            salaryMin = 26000L,
            salaryMax = 42000L,
            currency = "USD",
            description = "Verified position: Develop scalable Python microservices, API endpoints, and AI search indexing pipelines for international SaaS clients.",
            responsibilities = listOf("Build FastAPI/Python endpoints", "Optimize SQL & Firestore queries", "Collaborate in daily async standups"),
            qualifications = listOf("Python & SQL proficiency", "REST API design", "Cloud deployment fundamentals"),
            requiredSkills = listOf("Python", "SQL", "REST APIs", "Cloud", "Docker"),
            applicationDeadline = "2027-09-01",
            sampleListing = true
        ),
        JobListing(
            id = "verified_job_4",
            ownerId = "workbridge_verified_partner",
            companyId = "verified_co_1",
            companyName = "NorthStar Remote Operations",
            companyVerified = true,
            title = "Remote Customer Success & Onboarding Specialist",
            category = "Customer Service",
            country = "United Kingdom",
            city = "London / Remote",
            workplaceType = WorkplaceType.HYBRID.name,
            employmentType = "Full-time",
            experienceLevel = "Junior (1-2 yrs)",
            educationLevel = "Any / Skills-Based",
            salaryMin = 24000L,
            salaryMax = 35000L,
            currency = "GBP",
            description = "Verified employer role: Guide global business customers through platform onboarding, troubleshoot workflows, and maintain 95%+ satisfaction.",
            responsibilities = listOf("Host onboarding calls", "Resolve CRM & chat inquiries", "Publish knowledge-base guides"),
            qualifications = listOf("Clear empathetic communication", "CRM or support desk experience"),
            requiredSkills = listOf("Customer Success", "CRM", "Written Communication", "Onboarding"),
            applicationDeadline = "2027-08-10",
            sampleListing = true
        ),
        JobListing(
            id = "verified_job_5",
            ownerId = "workbridge_verified_partner",
            companyId = "verified_co_1",
            companyName = "Kestrel Product Studio",
            companyVerified = true,
            title = "UI/UX Accessibility & Design Systems Designer",
            category = "Design",
            country = "Germany",
            city = "Berlin / Remote",
            workplaceType = WorkplaceType.REMOTE.name,
            employmentType = "Contract",
            experienceLevel = "Mid-Level (3-5 yrs)",
            educationLevel = "Any / Skills-Based",
            salaryMin = 32000L,
            salaryMax = 48000L,
            currency = "EUR",
            description = "Verified studio contract: Craft accessible mobile and web design systems in Figma with WCAG contrast, localization readiness, and developer handoff specs.",
            responsibilities = listOf("Maintain Figma component tokens", "Conduct usability reviews", "Partner with Compose/React engineers"),
            qualifications = listOf("Strong portfolio of mobile/web systems", "Figma & accessibility knowledge"),
            requiredSkills = listOf("Figma", "Design Systems", "Accessibility", "Prototyping"),
            applicationDeadline = "2027-07-30",
            sampleListing = true
        ),
        JobListing(
            id = "verified_job_6",
            ownerId = "workbridge_verified_partner",
            companyId = "verified_co_1",
            companyName = "Global Impact Finance Group",
            companyVerified = true,
            title = "Remote Financial & Operations Analyst (Intern / Entry)",
            category = "Finance",
            country = "United Arab Emirates",
            city = "Dubai / Remote",
            workplaceType = WorkplaceType.REMOTE.name,
            employmentType = "Internship",
            experienceLevel = "Entry / Fresh Graduate",
            educationLevel = "Bachelor's Degree",
            salaryMin = 1500L,
            salaryMax = 2400L,
            currency = "USD",
            description = "Verified paid remote internship: Support multi-currency expense tracking, weekly KPI dashboards, and vendor reconciliation for cross-border remote teams.",
            responsibilities = listOf("Prepare weekly KPI spreadsheets", "Reconcile multi-currency invoices", "Assist quarterly forecasts"),
            qualifications = listOf("Spreadsheet & analytical skills", "Detail-oriented graduate in Finance/Economics"),
            requiredSkills = listOf("Excel / Sheets", "Financial Modeling", "SQL", "Reporting"),
            applicationDeadline = "2027-06-30",
            sampleListing = true
        )
    )
}
