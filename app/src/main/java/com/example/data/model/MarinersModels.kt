package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SupporterProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = ROOM_ID,
    val senderId: String = "",
    val authorName: String = "",
    val authorType: String = AUTHOR_FAN,
    val text: String = "",
    val chantJoyCount: Long = 0L,
    val chantSabujCount: Long = 0L,
    val chantMarinersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val ROOM_ID = "mariners_den"
        const val AUTHOR_FAN = "fan"
        const val AUTHOR_PUNDIT = "pundit"
    }
}

enum class ChantType(val label: String, val fieldName: String) {
    JOY_MB("Joy Mohun Bagan!", "chantJoyCount"),
    SABUJ_MAROON("Sabuj Maroon!", "chantSabujCount"),
    GO_MARINERS("Go Mariners!", "chantMarinersCount")
}

data class GroundingSource(
    val title: String,
    val uri: String
)

data class LiveBriefing(
    val markdownContent: String,
    val searchQueries: List<String>,
    val sources: List<GroundingSource>,
    val searchEntryPointHtml: String? = null,
    val updatedAtLabel: String
)

enum class CompetitionType(val displayName: String, val shortCode: String) {
    ALL("All", "ALL"),
    ISL("Indian Super League", "ISL"),
    DURAND("Durand Cup", "DUR"),
    AFC("AFC Champions League Two", "AFC")
}

enum class MatchStatus {
    UPCOMING,
    LIVE,
    COMPLETED
}

data class ClubMatch(
    val id: String,
    val competition: CompetitionType,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: Int? = null,
    val awayScore: Int? = null,
    val dateLabel: String,
    val kickoffOrStatus: String,
    val venue: String,
    val status: MatchStatus,
    val highlightNote: String = ""
)

data class LeagueStandingRow(
    val rank: Int,
    val clubName: String,
    val shortName: String,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val goalDifference: Int,
    val points: Int,
    val form: List<String>,
    val mbsgClub: Boolean = false
)
