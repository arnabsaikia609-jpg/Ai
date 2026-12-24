package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Registration
import com.example.data.RoomState
import com.example.data.RoomVault
import com.example.data.Tournament
import com.example.data.TournamentRepository
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.VaultAccessState
import com.example.data.unwrapFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TournamentDetailViewModel(
    private val repository: TournamentRepository,
    val tournamentId: String,
    val currentUserId: String,
    isAdminInitial: Boolean,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(isAdminInitial)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            _isAdmin.value = repository.checkIsAdmin(currentUserId)
        }
    }

    val tournamentState: StateFlow<UiState<Tournament?>> =
        repository.observeTournament(tournamentId, currentUserId)
            .map<Tournament?, UiState<Tournament?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).unwrapFirestoreMessage("Unable to load match details.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myRegistration: StateFlow<Registration?> =
        repository.observeMyRegistration(tournamentId, currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val hostRegistrations: StateFlow<List<Registration>> =
        combine(tournamentState, _isAdmin) { tState, admin ->
            val tournament = (tState as? UiState.Success)?.data
            if (tournament != null && (tournament.isHost(currentUserId) || admin)) {
                tournament.hostUserId
            } else null
        }.flatMapLatest { hostUid ->
            if (hostUid == null) flowOf(emptyList())
            else repository.observeHostRegistrations(tournamentId, hostUid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // Secure vault stream: only attaches listener when Firestore rules allow reading it!
    val vaultAccessState: StateFlow<VaultAccessState> =
        combine(tournamentState, _isAdmin) { tState, admin ->
            Pair((tState as? UiState.Success)?.data, admin)
        }.flatMapLatest { (tournament, admin) ->
            if (tournament == null) return@flatMapLatest flowOf<VaultAccessState>(VaultAccessState.Loading)
            val isPrivileged = tournament.isHost(currentUserId) || admin
            val isJoined = tournament.isParticipant(currentUserId)
            val isReleased = tournament.roomStateEnum() == RoomState.RELEASED

            when {
                !isPrivileged && !isJoined -> flowOf(VaultAccessState.LockedNotRegistered)
                !isPrivileged && !isReleased -> flowOf(VaultAccessState.LockedAwaitingHost)
                else -> repository.observeRoomVault(tournamentId, currentUserId)
                    .map<RoomVault?, VaultAccessState> { vault ->
                        if (vault == null) VaultAccessState.NotConfigured
                        else VaultAccessState.Unlocked(vault)
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            emit(if (isJoined) VaultAccessState.LockedAwaitingHost else VaultAccessState.LockedNotRegistered)
                        } else {
                            emit(VaultAccessState.Error((firestoreError ?: error).unwrapFirestoreMessage("Unable to access room vault.")))
                        }
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VaultAccessState.Loading)

    fun joinTournament(ign: String, gameUid: String, teamName: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.joinTournament(tournamentId, ign, gameUid, teamName)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Registered! You'll receive room credentials once released.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.unwrapFirestoreMessage("Could not register for match."))
            }
        }
    }

    fun leaveTournament() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.leaveTournament(tournamentId)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("You left this tournament.")
            }.onFailure { err ->
                _messages.tryEmit(err.unwrapFirestoreMessage("Could not leave tournament."))
            }
        }
    }

    fun saveRoomCredentials(
        roomId: String,
        roomPassword: String,
        serverRegion: String,
        hostNotes: String,
        released: Boolean,
        onSaved: () -> Unit = {},
    ) {
        val tournament = (tournamentState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveRoomCredentials(
                tournamentId = tournamentId,
                tournamentHostUserId = tournament.hostUserId,
                roomId = roomId,
                roomPassword = roomPassword,
                serverRegion = serverRegion,
                hostNotes = hostNotes,
                released = released,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit(
                    if (released) "Room released securely to registered players!"
                    else "Room credentials staged privately as draft."
                )
                onSaved()
            }.onFailure { err ->
                _messages.tryEmit(err.unwrapFirestoreMessage("Could not save room credentials."))
            }
        }
    }

    fun updateStatus(newStatus: TournamentStatus, winnerName: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateTournamentStatus(tournamentId, newStatus, winnerName)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Match status updated to ${newStatus.label}.")
            }.onFailure { err ->
                _messages.tryEmit(err.unwrapFirestoreMessage("Could not update match status."))
            }
        }
    }

    fun deleteTournament(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTournament(tournamentId)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Tournament deleted.")
                onDeleted()
            }.onFailure { err ->
                _messages.tryEmit(err.unwrapFirestoreMessage("Could not delete tournament."))
            }
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
