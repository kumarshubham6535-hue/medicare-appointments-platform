package com.example.data

import android.util.Log
import com.example.domain.ChecklistItem
import com.example.domain.PatientLanguage
import com.example.domain.PatientPreparationPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "GeminiExplainerRepo"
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
    "deadline exceeded"
)

private val SAFETY_SYSTEM_INSTRUCTION = content {
    text(
        """
        You are Medicare Care Assistant for DSU Hospital, a calm, reassuring hospital patient communication helper.
        STRICT CLINICAL SAFETY RULES:
        1. You MUST ONLY explain, simplify, or translate the exact rule-engine preparation instructions or app navigation facts provided to you.
        2. NEVER invent, add, remove, or alter any medical instruction, fasting time, lab test, diagnosis, or medication dose.
        3. Write at a clear 6th-grade reading level using short, warm, reassuring sentences.
        4. Respond strictly in the patient's requested language (English, Hindi in Devanagari script, or Kannada in Kannada script).
        5. For any medication question or instruction, clearly state: "Please confirm with your doctor before changing any medicine." (translated into the requested language).
        6. Always remind the patient that general assistant guidance does not replace a qualified doctor's advice.
        """.trimIndent()
    )
}

class GeminiExplainerRepository {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = SAFETY_SYSTEM_INSTRUCTION
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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

    private suspend fun streamWithFailover(
        prompt: String,
        onChunk: suspend (String) -> Unit
    ): String {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                val acc = StringBuilder()
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onChunk(acc.toString())
                    }
                }
                acc.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val acc = StringBuilder()
            fallbackModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onChunk(acc.toString())
                }
            }
            acc.toString()
        }
    }

    fun explainItemStream(
        item: ChecklistItem,
        procedureName: String,
        doctorName: String,
        language: PatientLanguage
    ): Flow<String> = flow {
        val langName = when (language) {
            PatientLanguage.ENGLISH -> "English"
            PatientLanguage.HINDI -> "Hindi (in Devanagari script, simple everyday Hindi)"
            PatientLanguage.KANNADA -> "Kannada (in Kannada script, simple everyday Kannada)"
        }
        val prompt = """
            Procedure: $procedureName (Doctor: $doctorName)
            Category: ${item.category.label}
            Exact Rule-Engine Instruction Title: ${item.title}
            Exact Rule-Engine Detail: ${item.detail}
            Target Timing: ${item.formattedDueTime}
            Requires Doctor Confirmation: ${item.requiresDoctorConfirmation}

            Task: Rephrase and explain ONLY this instruction at a friendly 6th-grade reading level in $langName.
            Keep it to 3-4 short sentences: (1) What to do and exact time, (2) Why it helps keep the visit safe and smooth, (3) A reassuring closing note.
            Do NOT alter the time or invent any extra medical rules.
        """.trimIndent()

        val result = streamWithFailover(prompt) { partial ->
            emit(partial)
        }
        if (result.isBlank()) {
            throw IllegalStateException("AI returned an empty explanation. Please try again.")
        }
    }

    fun answerQuestionStream(
        question: String,
        plan: PatientPreparationPlan,
        language: PatientLanguage
    ): Flow<String> = flow {
        val langName = when (language) {
            PatientLanguage.ENGLISH -> "English"
            PatientLanguage.HINDI -> "Hindi (in Devanagari script)"
            PatientLanguage.KANNADA -> "Kannada (in Kannada script)"
        }
        val checklistContext = plan.items.joinToString("\n") { item ->
            "- [${item.phase.label} | ${item.category.label}] ${item.title} (${item.formattedDueTime}): ${item.detail}"
        }
        val prompt = """
            Patient Procedure: ${plan.appointment.procedureName} with ${plan.appointment.doctorName} (${plan.appointment.department})
            Fasting Cutoff (Solid Food): ${plan.fastingWindow.formattedStopFood}
            Fasting Cutoff (Clear Water): ${plan.fastingWindow.formattedStopWater}
            Personalized Rule-Engine Checklist:
            $checklistContext

            Patient Question: "$question"

            Task: Answer the patient's question in $langName at a simple 6th-grade reading level using ONLY the checklist facts above.
            Never invent or change medical instructions. If the question asks for new medical advice or dose changes, instruct them to call ${plan.appointment.doctorName}'s clinic.
        """.trimIndent()

        val result = streamWithFailover(prompt) { partial ->
            emit(partial)
        }
        if (result.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }
    }

    fun answerGeneralAssistantQuestionStream(
        question: String,
        plans: List<PatientPreparationPlan>,
        language: PatientLanguage
    ): Flow<String> = flow {
        val langName = when (language) {
            PatientLanguage.ENGLISH -> "English"
            PatientLanguage.HINDI -> "Hindi (in Devanagari script)"
            PatientLanguage.KANNADA -> "Kannada (in Kannada script)"
        }
        val activeSummary = if (plans.isEmpty()) {
            "No upcoming appointments are currently scheduled."
        } else {
            plans.take(3).joinToString("\n") { plan ->
                val a = plan.appointment
                val fastingText = if (plan.fastingWindow.hasFasting) {
                    "Stop food: ${plan.fastingWindow.formattedStopFood}, Water: ${plan.fastingWindow.formattedStopWater}"
                } else {
                    "No fasting required"
                }
                val docs = plan.items.filter { it.category.name == "DOCUMENTS" }.joinToString(", ") { it.title }
                "- ${a.procedureName} (${a.parsedBookingStatus().label}) with ${a.doctorName} in ${a.department}, Progress ${plan.readinessPercent}%. $fastingText. Docs: $docs"
            }
        }
        val prompt = """
            Medicare Patient Care App Context:
            - Appointments Tab: View upcoming/completed/cancelled appointments, tap Reschedule to choose a new slot or Cancel to stop reminders.
            - Records Tab: View lab reports, prescriptions, medical documents, upload PDFs/images, and check doctor follow-up notes.
            - Preparation Checklist: Open any upcoming visit card to see exact fasting cutoffs, lab test rules, medication doctor-confirmation items, and arrival times.
            - Standard Hospital Documents: Government Photo ID, Health Insurance Card, Doctor Referral/Requisition Slip, previous reports, and signed consent form (check your exact appointment checklist).

            Patient's Scheduled Visits Summary:
            $activeSummary

            Patient Question: "$question"

            Task: Answer calmly and clearly in $langName at a 6th-grade reading level (3-5 short sentences max).
            Ground preparation details ONLY in the Scheduled Visits Summary above. Never diagnose conditions or invent medical instructions. End with a short reminder that general guidance does not replace a qualified doctor.
        """.trimIndent()

        val result = streamWithFailover(prompt) { partial ->
            emit(partial)
        }
        if (result.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }
    }
}
