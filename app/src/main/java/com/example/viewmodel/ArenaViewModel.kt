package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameType
import com.example.data.PlayerStats
import com.example.data.Tournament
import com.example.data.TournamentRepository
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.unwrapFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArenaViewModel(
    private val repository: TournamentRepository,
    val currentUserId: String,
    val fallbackDisplayName: String,
) : ViewModel() {

    private val _selectedGameFilter = MutableStateFlow<GameType?>(null)
    val selectedGameFilter: StateFlow<GameType?> = _selectedGameFilter.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow<TournamentStatus?>(null)
    val selectedStatusFilter: StateFlow<TournamentStatus?> = _selectedStatusFilter.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val publicTournaments: StateFlow<UiState<List<Tournament>>> =
        repository.observePublicTournaments(currentUserId)
            .map<List<Tournament>, UiState<List<Tournament>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing tournaments", firestoreError ?: error)
                emit(UiState.Error((firestoreError ?: error).unwrapFirestoreMessage("Unable to load tournaments.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val joinedTournaments: StateFlow<UiState<List<Tournament>>> =
        repository.observeJoinedTournaments(currentUserId)
            .map<List<Tournament>, UiState<List<Tournament>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).unwrapFirestoreMessage("Unable to load joined matches.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val hostedTournaments: StateFlow<UiState<List<Tournament>>> =
        repository.observeHostedTournaments(currentUserId)
            .map<List<Tournament>, UiState<List<Tournament>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).unwrapFirestoreMessage("Unable to load hosted matches.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).unwrapFirestoreMessage("Unable to load profile.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val leaderboard: StateFlow<UiState<List<PlayerStats>>> =
        repository.observeLeaderboard(currentUserId)
            .map<List<PlayerStats>, UiState<List<PlayerStats>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).unwrapFirestoreMessage("Unable to load leaderboard.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(fallbackDisplayName)
            _isAdmin.value = repository.checkIsAdmin(currentUserId)
        }
    }

    fun selectGameFilter(game: GameType?) {
        _selectedGameFilter.value = game
    }

    fun selectStatusFilter(status: TournamentStatus?) {
        _selectedStatusFilter.value = status
    }

    fun createTournament(
        game: GameType,
        title: String,
        mapName: String,
        mode: String,
        rules: String,
        maxSlots: Long,
        entryCoins: Long,
        prizeCoins: Long,
        startTimeEpochMs: Long,
        initialRoomId: String,
        initialRoomPassword: String,
        initialServerRegion: String,
        initialHostNotes: String,
        onCreated: (String) -> Unit,
    ) {
        val hostName = (userProfile.value as? UiState.Success)?.data?.displayName
            ?.takeIf { it.isNotBlank() } ?: fallbackDisplayName
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createTournament(
                game = game,
                title = title,
                mapName = mapName,
                mode = mode,
                rules = rules,
                maxSlots = maxSlots,
                entryCoins = entryCoins,
                prizeCoins = prizeCoins,
                startTimeEpochMs = startTimeEpochMs,
                hostName = hostName,
                initialRoomId = initialRoomId,
                initialRoomPassword = initialRoomPassword,
                initialServerRegion = initialServerRegion,
                initialHostNotes = initialHostNotes,
            )
            _isBusy.value = false
            result.onSuccess { id ->
                _messages.tryEmit("Tournament created!")
                onCreated(id)
            }.onFailure { err ->
                _messages.tryEmit(err.unwrapFirestoreMessage("Could not create tournament."))
            }
        }
    }

    fun seedStarterTournaments() {
        val hostName = (userProfile.value as? UiState.Success)?.data?.displayName
            ?.takeIf { it.isNotBlank() } ?: fallbackDisplayName
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedStarterTournaments(hostName)
            _isBusy.value = false
            result.onSuccess { count ->
                _messages.tryEmit("Added $count starter lobbies (PUBG, Free Fire & Ludo).")
            }.onFailure { err ->
                _messages.tryEmit(err.unwrapFirestoreMessage("Could not create starter lobbies."))
            }
        }
    }

    fun updateProfile(
        displayName: String,
        pubgIgn: String,
        pubgUid: String,
        freeFireIgn: String,
        freeFireUid: String,
        ludoIgn: String,
        ludoId: String,
        favoriteGame: GameType,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserProfile(
                displayName = displayName,
                pubgIgn = pubgIgn,
                pubgUid = pubgUid,
                freeFireIgn = freeFireIgn,
                freeFireUid = freeFireUid,
                ludoIgn = ludoIgn,
                ludoId = ludoId,
                favoriteGame = favoriteGame,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Game handles saved.")
            }.onFailure { err ->
                _messages.tryEmit(err.unwrapFirestoreMessage("Could not save profile."))
            }
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    private companion object {
        const val TAG = "ArenaVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
