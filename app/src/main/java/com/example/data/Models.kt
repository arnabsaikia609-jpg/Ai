package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameType(val label: String, val shortLabel: String, val roomIdLabel: String) {
    PUBG("PUBG / BGMI", "PUBG", "Custom Room ID"),
    FREE_FIRE("Free Fire", "FF", "Custom Room ID"),
    LUDO("Ludo", "LUDO", "Room Code");

    companion object {
        fun fromRaw(raw: String): GameType =
            entries.firstOrNull { it.name == raw } ?: PUBG
    }

    fun maps(): List<String> = when (this) {
        PUBG -> listOf("Erangel", "Miramar", "Sanhok", "Livik", "Vikendi", "Warehouse TDM")
        FREE_FIRE -> listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "NexTerra", "Clash Squad")
        LUDO -> listOf("Classic Board", "Quick Mode", "Arrow Master", "Royal Pass")
    }

    fun modes(): List<String> = when (this) {
        PUBG -> listOf("Squad", "Duo", "Solo", "TDM 4v4")
        FREE_FIRE -> listOf("Squad", "Duo", "Solo", "Clash Squad 4v4")
        LUDO -> listOf("1v1 Duel", "4-Player Classic", "Team-Up 2v2")
    }

    fun supportsPassword(): Boolean = this != LUDO
}

enum class TournamentStatus(val label: String) {
    OPEN("Open"),
    LOCKED("Locked"),
    LIVE("Live"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): TournamentStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class RoomState(val label: String) {
    PENDING("Room Pending"),
    DRAFT("Staged (Hidden)"),
    RELEASED("Room Released");

    companion object {
        fun fromRaw(raw: String): RoomState =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

val SERVER_REGIONS = listOf("India / BGMI", "Asia", "MENA", "Europe", "North America", "Global")

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val pubgIgn: String = "",
    val pubgUid: String = "",
    val freeFireIgn: String = "",
    val freeFireUid: String = "",
    val ludoIgn: String = "",
    val ludoId: String = "",
    val arenaCoins: Long = 500L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlayerStats(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val favoriteGame: String = GameType.PUBG.name,
    val visibility: String = "PUBLIC",
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val points: Long = 0L,
    val pubgPoints: Long = 0L,
    val freeFirePoints: Long = 0L,
    val ludoPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val hostUserId: String = "",
    val hostName: String = "",
    val game: String = GameType.PUBG.name,
    val title: String = "",
    val mapName: String = "",
    val mode: String = "",
    val rules: String = "",
    val status: String = TournamentStatus.OPEN.name,
    val roomState: String = RoomState.PENDING.name,
    val visibility: String = "PUBLIC",
    val maxSlots: Long = 24L,
    val slotsFilled: Long = 0L,
    val entryCoins: Long = 0L,
    val prizeCoins: Long = 0L,
    val startTimeEpochMs: Long = 0L,
    val participantUids: List<String> = emptyList(),
    val winnerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun gameType(): GameType = GameType.fromRaw(game)
    fun statusEnum(): TournamentStatus = TournamentStatus.fromRaw(status)
    fun roomStateEnum(): RoomState = RoomState.fromRaw(roomState)
    fun isParticipant(uid: String): Boolean = uid in participantUids
    fun isHost(uid: String): Boolean = hostUserId == uid
}

@Keep
@IgnoreExtraProperties
data class Registration(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hostUserId: String = "",
    val tournamentId: String = "",
    val ign: String = "",
    val gameUid: String = "",
    val teamName: String = "",
    val slotNumber: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomVault(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val hostUserId: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val serverRegion: String = "India / BGMI",
    val hostNotes: String = "",
    val released: Boolean = false,
    @ServerTimestamp val releasedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface VaultAccessState {
    data object Loading : VaultAccessState
    data object NotConfigured : VaultAccessState
    data object LockedNotRegistered : VaultAccessState
    data object LockedAwaitingHost : VaultAccessState
    data class Unlocked(val vault: RoomVault) : VaultAccessState
    data class Error(val message: String) : VaultAccessState
}
