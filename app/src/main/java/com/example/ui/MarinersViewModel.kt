package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChantType
import com.example.data.model.ChatMessage
import com.example.data.model.ClubMatch
import com.example.data.model.CompetitionType
import com.example.data.model.LeagueStandingRow
import com.example.data.model.LiveBriefing
import com.example.data.model.MatchStatus
import com.example.data.model.SupporterProfile
import com.example.data.repository.ChatRepository
import com.example.data.repository.LiveStreamEvent
import com.example.data.repository.MarinersAiRepository
import com.example.data.repository.MarinersSeedData
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MarinersVM"

sealed interface LiveBriefingUiState {
    data object Loading : LiveBriefingUiState
    data class Streaming(val partialText: String) : LiveBriefingUiState
    data class Success(val briefing: LiveBriefing) : LiveBriefingUiState
    data class Error(val message: String) : LiveBriefingUiState
}

sealed interface GroundedSyncState {
    data object Idle : GroundedSyncState
    data object Loading : GroundedSyncState
    data class Success(val briefing: LiveBriefing) : GroundedSyncState
    data class Error(val message: String) : GroundedSyncState
}

sealed interface ChatMessagesUiState {
    data object Loading : ChatMessagesUiState
    data class Success(val messages: List<ChatMessage>) : ChatMessagesUiState
    data class Error(val message: String) : ChatMessagesUiState
}

enum class FixtureTimelineFilter(val label: String) {
    ALL("All"),
    UPCOMING("Upcoming"),
    RESULTS("Results")
}

enum class StandingsSortColumn(val label: String) {
    RANK("Rank"),
    PLAYED("MP"),
    GOAL_DIFF("GD"),
    POINTS("PTS")
}

class MarinersViewModel(
    private val chatRepository: ChatRepository,
    private val aiRepository: MarinersAiRepository,
    private val currentUserId: String,
    defaultDisplayName: String
) : ViewModel() {

    private val _liveState = MutableStateFlow<LiveBriefingUiState>(LiveBriefingUiState.Loading)
    val liveState: StateFlow<LiveBriefingUiState> = _liveState.asStateFlow()

    private val _selectedTopic = MutableStateFlow("latest match score, news, injuries, transfers, and upcoming fixture")
    val selectedTopic: StateFlow<String> = _selectedTopic.asStateFlow()

    // Fixtures & Results state
    private val _competitionFilter = MutableStateFlow(CompetitionType.ALL)
    val competitionFilter: StateFlow<CompetitionType> = _competitionFilter.asStateFlow()

    private val _timelineFilter = MutableStateFlow(FixtureTimelineFilter.ALL)
    val timelineFilter: StateFlow<FixtureTimelineFilter> = _timelineFilter.asStateFlow()

    private val _fixturesSyncState = MutableStateFlow<GroundedSyncState>(GroundedSyncState.Idle)
    val fixturesSyncState: StateFlow<GroundedSyncState> = _fixturesSyncState.asStateFlow()

    private val _allMatches = MutableStateFlow(MarinersSeedData.clubMatches)
    val allMatches: StateFlow<List<ClubMatch>> = _allMatches.asStateFlow()

    // Points Table state
    private val _standings = MutableStateFlow(MarinersSeedData.islStandings)
    val standings: StateFlow<List<LeagueStandingRow>> = _standings.asStateFlow()

    private val _sortColumn = MutableStateFlow(StandingsSortColumn.RANK)
    val sortColumn: StateFlow<StandingsSortColumn> = _sortColumn.asStateFlow()

    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    private val _standingsSyncState = MutableStateFlow<GroundedSyncState>(GroundedSyncState.Idle)
    val standingsSyncState: StateFlow<GroundedSyncState> = _standingsSyncState.asStateFlow()

    // Fan Chat state
    val supporterProfile: StateFlow<SupporterProfile?> = chatRepository.observeProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing supporter profile", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    val chatMessagesState: StateFlow<ChatMessagesUiState> = chatRepository.observeMessages(currentUserId)
        .map<List<ChatMessage>, ChatMessagesUiState> { ChatMessagesUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing fan chat", rootError)
            emit(ChatMessagesUiState.Error(rootError.message ?: "Failed to load Mariners Fan Chat."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ChatMessagesUiState.Loading
        )

    private val _fallbackHandle = MutableStateFlow(
        defaultDisplayName.trim().takeIf { it.length >= 2 }?.take(24) ?: "MarinerFan"
    )
    val fallbackHandle: StateFlow<String> = _fallbackHandle.asStateFlow()

    private val _isSendingMessage = MutableStateFlow(false)
    val isSendingMessage: StateFlow<Boolean> = _isSendingMessage.asStateFlow()

    private val _isPunditThinking = MutableStateFlow(false)
    val isPunditThinking: StateFlow<Boolean> = _isPunditThinking.asStateFlow()

    private val _chatActionError = MutableStateFlow<String?>(null)
    val chatActionError: StateFlow<String?> = _chatActionError.asStateFlow()

    private var liveBriefingJob: Job? = null

    init {
        refreshLiveInfo()
    }

    fun refreshLiveInfo(focusTopic: String = _selectedTopic.value) {
        _selectedTopic.value = focusTopic
        liveBriefingJob?.cancel()
        liveBriefingJob = viewModelScope.launch {
            _liveState.value = LiveBriefingUiState.Loading
            try {
                aiRepository.streamLiveBriefing(focusTopic).collect { event ->
                    when (event) {
                        is LiveStreamEvent.Partial -> {
                            _liveState.value = LiveBriefingUiState.Streaming(event.text)
                        }
                        is LiveStreamEvent.Completed -> {
                            _liveState.value = LiveBriefingUiState.Success(event.briefing)
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live info fetch timed out", e)
                _liveState.value = LiveBriefingUiState.Error(
                    "Live web search timed out. Tap Refresh Live Info to try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live info fetch failed", e)
                _liveState.value = LiveBriefingUiState.Error(
                    e.localizedMessage ?: "Failed to fetch live updates."
                )
            }
        }
    }

    fun setCompetitionFilter(filter: CompetitionType) {
        _competitionFilter.value = filter
    }

    fun setTimelineFilter(filter: FixtureTimelineFilter) {
        _timelineFilter.value = filter
    }

    fun filteredMatches(): List<ClubMatch> {
        val comp = _competitionFilter.value
        val timeline = _timelineFilter.value
        return _allMatches.value.filter { match ->
            val compMatch = comp == CompetitionType.ALL || match.competition == comp
            val timeMatch = when (timeline) {
                FixtureTimelineFilter.ALL -> true
                FixtureTimelineFilter.UPCOMING -> match.status == MatchStatus.UPCOMING || match.status == MatchStatus.LIVE
                FixtureTimelineFilter.RESULTS -> match.status == MatchStatus.COMPLETED
            }
            compMatch && timeMatch
        }
    }

    fun syncFixturesFromWeb() {
        viewModelScope.launch {
            _fixturesSyncState.value = GroundedSyncState.Loading
            try {
                val compText = if (_competitionFilter.value == CompetitionType.ALL) {
                    "ISL, Durand Cup, and AFC Champions League Two"
                } else {
                    _competitionFilter.value.displayName
                }
                val briefing = aiRepository.fetchGroundedScheduleSummary(compText)
                _fixturesSyncState.value = GroundedSyncState.Success(briefing)
            } catch (e: TimeoutCancellationException) {
                _fixturesSyncState.value = GroundedSyncState.Error("Schedule sync timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Fixtures web sync failed", e)
                _fixturesSyncState.value = GroundedSyncState.Error(
                    e.localizedMessage ?: "Could not sync fixtures from the web."
                )
            }
        }
    }

    fun toggleStandingsSort(column: StandingsSortColumn) {
        if (_sortColumn.value == column) {
            _sortAscending.value = !_sortAscending.value
        } else {
            _sortColumn.value = column
            _sortAscending.value = column == StandingsSortColumn.RANK
        }
    }

    fun sortedStandings(): List<LeagueStandingRow> {
        val list = _standings.value
        val asc = _sortAscending.value
        return when (_sortColumn.value) {
            StandingsSortColumn.RANK -> if (asc) list.sortedBy { it.rank } else list.sortedByDescending { it.rank }
            StandingsSortColumn.PLAYED -> if (asc) list.sortedBy { it.played } else list.sortedByDescending { it.played }
            StandingsSortColumn.GOAL_DIFF -> if (asc) list.sortedBy { it.goalDifference } else list.sortedByDescending { it.goalDifference }
            StandingsSortColumn.POINTS -> if (asc) list.sortedBy { it.points } else list.sortedByDescending { it.points }
        }
    }

    fun syncStandingsFromWeb() {
        viewModelScope.launch {
            _standingsSyncState.value = GroundedSyncState.Loading
            try {
                val briefing = aiRepository.fetchGroundedScheduleSummary("Indian Super League (ISL) points table standings")
                _standingsSyncState.value = GroundedSyncState.Success(briefing)
            } catch (e: TimeoutCancellationException) {
                _standingsSyncState.value = GroundedSyncState.Error("Standings sync timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Standings web sync failed", e)
                _standingsSyncState.value = GroundedSyncState.Error(
                    e.localizedMessage ?: "Could not sync live standings."
                )
            }
        }
    }

    fun saveSupporterHandle(newHandle: String) {
        val trimmed = newHandle.trim()
        if (trimmed.length !in 2..24) {
            _chatActionError.value = "Supporter handle must be 2 to 24 characters."
            return
        }
        viewModelScope.launch {
            _chatActionError.value = null
            val result = chatRepository.saveUsername(trimmed)
            if (result.isSuccess) {
                _fallbackHandle.value = trimmed
            } else {
                _chatActionError.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save handle."
            }
        }
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val activeHandle = supporterProfile.value?.username?.takeIf { it.length >= 2 } ?: _fallbackHandle.value

        viewModelScope.launch {
            _chatActionError.value = null
            _isSendingMessage.value = true
            val sendResult = chatRepository.sendMessage(
                authorName = activeHandle,
                authorType = ChatMessage.AUTHOR_FAN,
                text = text
            )
            _isSendingMessage.value = false

            if (sendResult.isFailure) {
                _chatActionError.value = sendResult.exceptionOrNull()?.localizedMessage ?: "Could not send message."
                return@launch
            }

            if (text.contains("@pundit", ignoreCase = true)) {
                triggerMarinersPundit(text)
            }
        }
    }

    private fun triggerMarinersPundit(question: String) {
        viewModelScope.launch {
            _isPunditThinking.value = true
            try {
                val recent = (chatMessagesState.value as? ChatMessagesUiState.Success)
                    ?.messages
                    ?.takeLast(6)
                    ?.map { "${it.authorName}: ${it.text}" }
                    .orEmpty()

                val punditReply = aiRepository.askMarinersPundit(
                    question = question.replace("@pundit", "", ignoreCase = true).trim().ifBlank { question },
                    recentMessagesContext = recent
                )

                val postResult = chatRepository.sendMessage(
                    authorName = "Mariners Pundit AI",
                    authorType = ChatMessage.AUTHOR_PUNDIT,
                    text = punditReply
                )
                if (postResult.isFailure) {
                    _chatActionError.value = postResult.exceptionOrNull()?.localizedMessage
                        ?: "Failed to post Pundit reply."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mariners Pundit timed out", e)
                _chatActionError.value = "Mariners Pundit timed out. Please tag @pundit again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mariners Pundit failed", e)
                _chatActionError.value = e.localizedMessage ?: "Mariners Pundit could not answer right now."
            } finally {
                _isPunditThinking.value = false
            }
        }
    }

    fun reactToMessage(messageId: String, chant: ChantType) {
        viewModelScope.launch {
            val result = chatRepository.reactWithChant(messageId, chant)
            if (result.isFailure) {
                _chatActionError.value = result.exceptionOrNull()?.localizedMessage ?: "Could not add chant reaction."
            }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            val result = chatRepository.deleteMessage(messageId)
            if (result.isFailure) {
                _chatActionError.value = result.exceptionOrNull()?.localizedMessage ?: "Could not delete message."
            }
        }
    }

    fun clearChatError() {
        _chatActionError.value = null
    }
}
