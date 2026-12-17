package com.example.data.ai

import android.util.Log
import com.example.data.model.JobListing
import com.example.data.model.Resume
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiCareerRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class JobMatchAnalysis(
    val matchScore: Int,
    val strengths: List<String>,
    val skillGaps: List<String>,
    val applicationTips: List<String>,
    val requirementSummary: String
)

data class ScamRiskAssessment(
    val riskLevel: String,
    val suspicious: Boolean,
    val redFlags: List<String>,
    val advice: String
)

data class CvImprovementSuggestion(
    val improvedSummary: String,
    val recommendedSkills: List<String>,
    val bulletImprovements: List<String>
)

class GeminiCareerRepository {

    private val systemPrompt = content {
        text(
            "You are WorkBridge AI Career Mentor, an inclusive, practical, encouraging career strategist helping job seekers, freelancers, interns, and employers worldwide—including talent in emerging markets—succeed in global remote and local employment. Never fabricate personal experience; focus on actionable, truthful, culturally respectful guidance."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemPrompt,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val jobMatchSchema = Schema.obj(
        properties = mapOf(
            "matchScore" to Schema.integer("Estimated skill match percentage 0-100"),
            "strengths" to Schema.array(Schema.string(), "Candidate strengths matching the job"),
            "skillGaps" to Schema.array(Schema.string(), "Missing or weak skills to develop"),
            "applicationTips" to Schema.array(Schema.string(), "Actionable tips to tailor application"),
            "requirementSummary" to Schema.string("Plain-language explanation of the role requirements")
        )
    )

    private val primaryJobMatchModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, jobMatchSchema)
    }

    private val fallbackJobMatchModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, jobMatchSchema)
    }

    private val scamSchema = Schema.obj(
        properties = mapOf(
            "riskLevel" to Schema.enumeration(listOf("LOW", "MEDIUM", "HIGH"), "Overall risk tier"),
            "suspicious" to Schema.boolean("True if strong recruitment scam indicators are found"),
            "redFlags" to Schema.array(Schema.string(), "Specific scam or policy indicators detected"),
            "advice" to Schema.string("Clear safety advice reminding user never to pay recruitment fees")
        )
    )

    private val primaryScamModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, scamSchema)
    }

    private val fallbackScamModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, scamSchema)
    }

    private val cvImproveSchema = Schema.obj(
        properties = mapOf(
            "improvedSummary" to Schema.string("Polished, impact-focused professional summary"),
            "recommendedSkills" to Schema.array(Schema.string(), "Relevant high-value skills to highlight"),
            "bulletImprovements" to Schema.array(Schema.string(), "Actionable experience bullet rewrites")
        )
    )

    private val primaryCvModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, cvImproveSchema)
    }

    private val fallbackCvModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, cvImproveSchema)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryChatModel,
        fallback: GenerativeModel = fallbackChatModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamChatReply(history: List<Content>, userMessage: String): Flow<String> = flow {
        val fullText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }
    }

    fun streamTextPrompt(prompt: String): Flow<String> = flow {
        val fullText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }
    }

    suspend fun analyzeJobMatch(job: JobListing, profile: UserProfile?): JobMatchAnalysis {
        val prompt = """
            Compare this candidate profile with the job listing and explain the requirements clearly:
            Candidate Role: ${profile?.role ?: "Job Seeker"}
            Candidate Headline: ${profile?.headline ?: "N/A"}
            Candidate Experience: ${profile?.experienceLevel ?: "N/A"}
            Candidate Education: ${profile?.educationLevel ?: "N/A"}
            Candidate Skills: ${profile?.skills?.joinToString(", ") ?: "None listed"}
            
            Job Title: ${job.title}
            Company: ${job.companyName} (${job.locationDisplay()})
            Category: ${job.category}
            Employment Type: ${job.employmentType}, Experience: ${job.experienceLevel}, Education: ${job.educationLevel}
            Required Skills: ${job.requiredSkills.joinToString(", ")}
            Description: ${job.description}
        """.trimIndent()

        val jsonStr = runWithFallback(primaryJobMatchModel, fallbackJobMatchModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val json = JSONObject(jsonStr)
        val strengthsArr = json.optJSONArray("strengths")
        val gapsArr = json.optJSONArray("skillGaps")
        val tipsArr = json.optJSONArray("applicationTips")
        return JobMatchAnalysis(
            matchScore = json.optInt("matchScore", 65).coerceIn(0, 100),
            strengths = List(strengthsArr?.length() ?: 0) { strengthsArr!!.getString(it) },
            skillGaps = List(gapsArr?.length() ?: 0) { gapsArr!!.getString(it) },
            applicationTips = List(tipsArr?.length() ?: 0) { tipsArr!!.getString(it) },
            requirementSummary = json.optString("requirementSummary", "")
        )
    }

    suspend fun assessScamRisk(jobTitle: String, companyName: String, description: String): ScamRiskAssessment {
        val prompt = """
            Evaluate this job posting for recruitment scam indicators (e.g., upfront training/visa/application fees, requests for bank/passport/ID numbers early, unrealistic guaranteed income, off-platform Telegram/WhatsApp-only payment demands):
            Title: $jobTitle
            Company: $companyName
            Description: $description
        """.trimIndent()

        val jsonStr = runWithFallback(primaryScamModel, fallbackScamModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val json = JSONObject(jsonStr)
        val flagsArr = json.optJSONArray("redFlags")
        return ScamRiskAssessment(
            riskLevel = json.optString("riskLevel", "LOW"),
            suspicious = json.optBoolean("suspicious", false),
            redFlags = List(flagsArr?.length() ?: 0) { flagsArr!!.getString(it) },
            advice = json.optString("advice", "Always verify employers and never pay recruitment fees.")
        )
    }

    suspend fun improveCv(resume: Resume, targetRole: String): CvImprovementSuggestion {
        val prompt = """
            Improve this CV for the target role: ${targetRole.ifBlank { "Global Remote Professional" }}.
            Candidate Name: ${resume.fullName}
            Current Summary: ${resume.summary}
            Current Skills: ${resume.skills.joinToString(", ")}
            Experiences: ${resume.experiences.joinToString(" | ")}
            Projects: ${resume.projects.joinToString(" | ")}
            Keep claims honest and concise.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryCvModel, fallbackCvModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val json = JSONObject(jsonStr)
        val skillsArr = json.optJSONArray("recommendedSkills")
        val bulletsArr = json.optJSONArray("bulletImprovements")
        return CvImprovementSuggestion(
            improvedSummary = json.optString("improvedSummary", resume.summary),
            recommendedSkills = List(skillsArr?.length() ?: 0) { skillsArr!!.getString(it) },
            bulletImprovements = List(bulletsArr?.length() ?: 0) { bulletsArr!!.getString(it) }
        )
    }
}
