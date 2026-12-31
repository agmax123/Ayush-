package com.example.data.repository

import android.util.Log
import com.example.data.model.GroundingSource
import com.example.data.model.LiveBriefing
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GroundingMetadata
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "MarinersAiRepo"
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

sealed interface LiveStreamEvent {
    data class Partial(val text: String) : LiveStreamEvent
    data class Completed(val briefing: LiveBriefing) : LiveStreamEvent
}

class MarinersAiRepository {

    private fun createSearchGroundedModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String? = null
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = systemInstructionText?.let { text ->
                content { text(text) }
            }
        )

    private val primaryLiveModel by lazy {
        createSearchGroundedModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemInstructionText = """
                You are the official matchday intelligence desk for Mohun Bagan Super Giant (MBSG) supporters.
                Always use Google Search to verify the latest match scores, live fixtures, ISL standings, injury updates, and transfer news for Mohun Bagan Super Giant.
                Format your response cleanly with crisp section headings:
                ### Latest Match & Live Status
                ### Breaking Club & Transfer News
                ### Injury & Squad Watch
                ### Next Fixture Preview
                Keep facts accurate, concise, and grounded in search results. Do not invent scores or dates.
            """.trimIndent()
        )
    }

    private val fallbackLiveModel by lazy {
        createSearchGroundedModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemInstructionText = """
                You are the official matchday intelligence desk for Mohun Bagan Super Giant (MBSG) supporters.
                Always use Google Search to verify the latest match scores, live fixtures, ISL standings, injury updates, and transfer news for Mohun Bagan Super Giant.
                Format your response cleanly with crisp section headings:
                ### Latest Match & Live Status
                ### Breaking Club & Transfer News
                ### Injury & Squad Watch
                ### Next Fixture Preview
                Keep facts accurate, concise, and grounded in search results. Do not invent scores or dates.
            """.trimIndent()
        )
    }

    private val primaryPunditModel by lazy {
        createSearchGroundedModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemInstructionText = """
                You are "Mariners Pundit", the passionate, encyclopedic club analyst and historian in the Mohun Bagan Super Giant fan chat room.
                You know MBSG's rich history since 1889 (the 1911 IFA Shield triumph, Gostha Pal, Sailen Manna, Chuni Goswami, Barreto, Sony Norde, ISL League Winners' Shield & ISL Cup wins, Durand Cup records, Kolkata Derby lore) AND can use Google Search for current season stats, players, and recent match results.
                Reply directly to the supporter in 2 to 4 punchy, knowledgeable sentences suitable for a live fan chat bubble. End occasionally with "Joy Mohun Bagan!" when appropriate.
            """.trimIndent()
        )
    }

    private val fallbackPunditModel by lazy {
        createSearchGroundedModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemInstructionText = """
                You are "Mariners Pundit", the passionate, encyclopedic club analyst and historian in the Mohun Bagan Super Giant fan chat room.
                You know MBSG's rich history since 1889 (the 1911 IFA Shield triumph, Gostha Pal, Sailen Manna, Chuni Goswami, Barreto, Sony Norde, ISL League Winners' Shield & ISL Cup wins, Durand Cup records, Kolkata Derby lore) AND can use Google Search for current season stats, players, and recent match results.
                Reply directly to the supporter in 2 to 4 punchy, knowledgeable sentences suitable for a live fan chat bubble. End occasionally with "Joy Mohun Bagan!" when appropriate.
            """.trimIndent()
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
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
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamLiveBriefing(focusTopic: String = "latest match score, news, injuries, transfers, and upcoming fixture"): Flow<LiveStreamEvent> = flow {
        val todayStr = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date())
        val prompt = """
            Today is $todayStr. Search the web for the latest real-time updates on Mohun Bagan Super Giant (MBSG) focusing on: $focusTopic.
            Include the most recent match result or live match score, current ISL / Durand Cup / AFC Champions League Two news, any player injury or transfer updates, and the upcoming match details.
        """.trimIndent()

        val result = runWithFallback(primaryLiveModel, fallbackLiveModel) { model ->
            val accumulated = StringBuilder()
            var latestGrounding: GroundingMetadata? = null

            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(LiveStreamEvent.Partial(accumulated.toString()))
                }
                val chunkMetadata = chunk.candidates.firstOrNull()?.groundingMetadata
                if (chunkMetadata != null) {
                    latestGrounding = chunkMetadata
                }
            }

            val fullText = accumulated.toString().trim()
            if (fullText.isBlank()) {
                throw IllegalStateException("Gemini returned an empty live briefing.")
            }

            val queries = latestGrounding?.webSearchQueries.orEmpty()
                .filter { it.isNotBlank() }
                .distinct()

            val sources = latestGrounding?.groundingChunks.orEmpty()
                .mapNotNull { chunk ->
                    val web = chunk.web
                    val uri = web?.uri
                    val title = web?.title
                    if (!uri.isNullOrBlank()) {
                        GroundingSource(
                            title = title?.takeIf { it.isNotBlank() } ?: uri,
                            uri = uri
                        )
                    } else null
                }
                .distinctBy { it.uri }

            val entryHtml = latestGrounding?.searchEntryPoint?.renderedContent
            val timeLabel = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

            LiveBriefing(
                markdownContent = fullText,
                searchQueries = queries,
                sources = sources,
                searchEntryPointHtml = entryHtml,
                updatedAtLabel = "Updated $timeLabel"
            )
        }

        emit(LiveStreamEvent.Completed(result))
    }

    suspend fun askMarinersPundit(
        question: String,
        recentMessagesContext: List<String>
    ): String {
        val contextBlock = if (recentMessagesContext.isNotEmpty()) {
            "Recent fan chat messages:\n${recentMessagesContext.joinToString("\n")}\n\n"
        } else {
            ""
        }
        val prompt = """
            ${contextBlock}Supporter question for @pundit: $question
        """.trimIndent()

        return runWithFallback(primaryPunditModel, fallbackPunditModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            val answer = buffer.toString().trim()
            if (answer.isBlank()) {
                throw IllegalStateException("Mariners Pundit returned an empty response.")
            }
            answer
        }
    }

    suspend fun fetchGroundedScheduleSummary(competitionLabel: String): LiveBriefing {
        val todayStr = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date())
        val prompt = """
            Today is $todayStr. Search the web for Mohun Bagan Super Giant's latest $competitionLabel fixtures, recent match scores, and current league standings or group position.
            Provide a concise bulleted summary with dates, opponents, scores/times, and current points table standing.
        """.trimIndent()

        return runWithFallback(primaryLiveModel, fallbackLiveModel) { model ->
            val buffer = StringBuilder()
            var latestGrounding: GroundingMetadata? = null
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
                val chunkMetadata = chunk.candidates.firstOrNull()?.groundingMetadata
                if (chunkMetadata != null) {
                    latestGrounding = chunkMetadata
                }
            }
            val text = buffer.toString().trim()
            if (text.isBlank()) {
                throw IllegalStateException("Unable to fetch live $competitionLabel summary.")
            }
            val queries = latestGrounding?.webSearchQueries.orEmpty().distinct()
            val sources = latestGrounding?.groundingChunks.orEmpty()
                .mapNotNull { chunk ->
                    val uri = chunk.web?.uri
                    val title = chunk.web?.title
                    if (!uri.isNullOrBlank()) {
                        GroundingSource(title = title?.ifBlank { uri } ?: uri, uri = uri)
                    } else null
                }.distinctBy { it.uri }
            val timeLabel = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            LiveBriefing(
                markdownContent = text,
                searchQueries = queries,
                sources = sources,
                searchEntryPointHtml = latestGrounding?.searchEntryPoint?.renderedContent,
                updatedAtLabel = "Synced $timeLabel"
            )
        }
    }
}
