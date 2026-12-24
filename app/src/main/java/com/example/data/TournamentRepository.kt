package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ADMIN_BOOTSTRAP_EMAIL = "arnabsaikia900@gmail.com"
private const val VAULT_DOC_ID = "credentials"

class TournamentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: error
        if (expectedUid == null || auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
    }

    // --- READ STREAMS ---

    fun observePublicTournaments(userId: String): Flow<List<Tournament>> {
        val path = "tournaments"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.startTimeEpochMs }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeJoinedTournaments(userId: String): Flow<List<Tournament>> {
        val path = "tournaments"
        return db.collection(path)
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.startTimeEpochMs }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeHostedTournaments(userId: String): Flow<List<Tournament>> {
        val path = "tournaments"
        return db.collection(path)
            .whereEqualTo("hostUserId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeTournament(tournamentId: String, userId: String): Flow<Tournament?> {
        val path = "tournaments/$tournamentId"
        return db.collection("tournaments").document(tournamentId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, path, userId)
                throw error
            }
    }

    fun observeMyRegistration(tournamentId: String, userId: String): Flow<Registration?> {
        val path = "tournaments/$tournamentId/registrations/$userId"
        return db.collection("tournaments").document(tournamentId)
            .collection("registrations").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, path, userId)
                throw error
            }
    }

    fun observeHostRegistrations(tournamentId: String, hostUid: String): Flow<List<Registration>> {
        val path = "tournaments/$tournamentId/registrations"
        return db.collection("tournaments").document(tournamentId)
            .collection("registrations")
            .whereEqualTo("hostUserId", hostUid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.slotNumber }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, hostUid)
                throw error
            }
    }

    fun observeRoomVault(tournamentId: String, userId: String): Flow<RoomVault?> = flow {
        val path = "tournaments/$tournamentId/room_vault/$VAULT_DOC_ID"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("room_vault").document(VAULT_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(RoomVault::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        handleStreamError(error, OperationType.GET, path, userId)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, path, userId)
                throw error
            }
    }

    fun observeLeaderboard(userId: String): Flow<List<PlayerStats>> {
        val path = "player_stats"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PlayerStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.points }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        val user = auth.currentUser
        if (user != null && user.isEmailVerified && user.email == ADMIN_BOOTSTRAP_EMAIL) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(userId).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- MUTATIONS ---

    suspend fun ensureUserInitialized(displayNameFallback: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val profileRef = db.collection("users").document(uid)
        val statsRef = db.collection("player_stats").document(uid)
        return try {
            val cleanName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: displayNameFallback)
                .take(48)
                .ifBlank { "Player" }

            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "arenaCoins" to 500L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                profileRef.set(profilePayload).await()
            }

            val statsSnap = statsRef.get().await()
            if (!statsSnap.exists()) {
                val statsPayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "favoriteGame" to GameType.PUBG.name,
                    "visibility" to "PUBLIC",
                    "wins" to 0L,
                    "matchesPlayed" to 0L,
                    "points" to 0L,
                    "pubgPoints" to 0L,
                    "freeFirePoints" to 0L,
                    "ludoPoints" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                statsRef.set(statsPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        pubgIgn: String,
        pubgUid: String,
        freeFireIgn: String,
        freeFireUid: String,
        ludoIgn: String,
        ludoId: String,
        favoriteGame: GameType,
    ): Result<Unit> {
        val trimmedName = displayName.trim()
        if (trimmedName.isEmpty() || trimmedName.length > 50) {
            return Result.failure(IllegalArgumentException("Display name must be 1–50 characters."))
        }
        return try {
            val uid = requireUserId()
            val profileRef = db.collection("users").document(uid)
            val statsRef = db.collection("player_stats").document(uid)
            val batch = db.batch()
            batch.update(
                profileRef,
                mapOf(
                    "displayName" to trimmedName,
                    "pubgIgn" to pubgIgn.trim().take(40),
                    "pubgUid" to pubgUid.trim().take(32),
                    "freeFireIgn" to freeFireIgn.trim().take(40),
                    "freeFireUid" to freeFireUid.trim().take(32),
                    "ludoIgn" to ludoIgn.trim().take(40),
                    "ludoId" to ludoId.trim().take(32),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                statsRef,
                mapOf(
                    "displayName" to trimmedName,
                    "favoriteGame" to favoriteGame.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun createTournament(
        game: GameType,
        title: String,
        mapName: String,
        mode: String,
        rules: String,
        maxSlots: Long,
        entryCoins: Long,
        prizeCoins: Long,
        startTimeEpochMs: Long,
        hostName: String,
        initialRoomId: String = "",
        initialRoomPassword: String = "",
        initialServerRegion: String = SERVER_REGIONS.first(),
        initialHostNotes: String = "",
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3 || cleanTitle.length > 80) {
            return Result.failure(IllegalArgumentException("Title must be 3–80 characters."))
        }
        val cleanMap = mapName.trim().take(40)
        val cleanMode = mode.trim().take(30)
        if (cleanMap.length < 2 || cleanMode.length < 2) {
            return Result.failure(IllegalArgumentException("Map and mode are required."))
        }
        val clampedSlots = maxSlots.coerceIn(2L, 100L)
        val clampedEntry = entryCoins.coerceIn(0L, 10000L)
        val clampedPrize = prizeCoins.coerceIn(0L, 1000000L)
        val cleanRoomId = initialRoomId.trim()
        if (cleanRoomId.isNotEmpty() && (cleanRoomId.length < 3 || cleanRoomId.length > 40)) {
            return Result.failure(IllegalArgumentException("Room ID / Code must be 3–40 characters."))
        }

        return try {
            val uid = requireUserId()
            val docRef = db.collection("tournaments").document()
            val payload = mapOf(
                "hostUserId" to uid,
                "hostName" to hostName.trim().take(60).ifBlank { "Host" },
                "game" to game.name,
                "title" to cleanTitle,
                "mapName" to cleanMap,
                "mode" to cleanMode,
                "rules" to rules.trim().take(800),
                "status" to TournamentStatus.OPEN.name,
                "roomState" to RoomState.PENDING.name,
                "visibility" to "PUBLIC",
                "maxSlots" to clampedSlots,
                "slotsFilled" to 0L,
                "entryCoins" to clampedEntry,
                "prizeCoins" to clampedPrize,
                "startTimeEpochMs" to startTimeEpochMs.coerceAtLeast(System.currentTimeMillis()),
                "participantUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            if (cleanRoomId.isNotEmpty()) {
                saveRoomCredentials(
                    tournamentId = docRef.id,
                    tournamentHostUserId = uid,
                    roomId = cleanRoomId,
                    roomPassword = initialRoomPassword.trim().take(40),
                    serverRegion = initialServerRegion,
                    hostNotes = initialHostNotes.trim().take(400),
                    released = false,
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tournaments")
            Result.failure(e)
        }
    }

    suspend fun joinTournament(
        tournamentId: String,
        ign: String,
        gameUid: String,
        teamName: String,
    ): Result<Unit> {
        val cleanIgn = ign.trim()
        val cleanGameUid = gameUid.trim()
        val cleanTeam = teamName.trim()
        if (cleanIgn.length < 2 || cleanIgn.length > 40) {
            return Result.failure(IllegalArgumentException("In-game name must be 2–40 characters."))
        }
        if (cleanGameUid.length < 3 || cleanGameUid.length > 32) {
            return Result.failure(IllegalArgumentException("Game UID / Player ID must be 3–32 characters."))
        }
        val path = "tournaments/$tournamentId"
        return try {
            val uid = requireUserId()
            val tRef = db.collection("tournaments").document(tournamentId)
            val rRef = tRef.collection("registrations").document(uid)
            db.runTransaction { txn ->
                val snap = txn.get(tRef)
                if (!snap.exists()) throw IllegalStateException("Tournament not found.")
                val status = snap.getString("status") ?: TournamentStatus.OPEN.name
                if (status != TournamentStatus.OPEN.name) {
                    throw IllegalStateException("Registration is closed for this match.")
                }
                val hostUid = snap.getString("hostUserId")
                    ?: throw IllegalStateException("Invalid tournament host.")
                val maxSlots = snap.getLong("maxSlots") ?: 24L
                val slotsFilled = snap.getLong("slotsFilled") ?: 0L
                val participants = (snap.get("participantUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()
                if (uid in participants) {
                    throw IllegalStateException("You are already registered.")
                }
                if (slotsFilled >= maxSlots) {
                    throw IllegalStateException("This tournament lobby is full.")
                }
                val updatedParticipants = participants + uid
                val regPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("hostUserId", hostUid)
                    put("tournamentId", tournamentId)
                    put("ign", cleanIgn)
                    put("gameUid", cleanGameUid)
                    if (cleanTeam.isNotEmpty()) put("teamName", cleanTeam.take(40))
                    put("slotNumber", slotsFilled + 1L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                txn.set(rRef, regPayload)
                txn.update(
                    tRef,
                    mapOf(
                        "participantUids" to updatedParticipants,
                        "slotsFilled" to slotsFilled + 1L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveTournament(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            val uid = requireUserId()
            val tRef = db.collection("tournaments").document(tournamentId)
            val rRef = tRef.collection("registrations").document(uid)
            db.runTransaction { txn ->
                val snap = txn.get(tRef)
                if (!snap.exists()) throw IllegalStateException("Tournament not found.")
                val participants = (snap.get("participantUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()
                if (uid !in participants) return@runTransaction
                val slotsFilled = snap.getLong("slotsFilled") ?: 1L
                val updatedParticipants = participants.filterNot { it == uid }
                txn.update(
                    tRef,
                    mapOf(
                        "participantUids" to updatedParticipants,
                        "slotsFilled" to (slotsFilled - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                txn.delete(rRef)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRoomCredentials(
        tournamentId: String,
        tournamentHostUserId: String,
        roomId: String,
        roomPassword: String,
        serverRegion: String,
        hostNotes: String,
        released: Boolean,
    ): Result<Unit> {
        val cleanRoomId = roomId.trim()
        val cleanPass = roomPassword.trim()
        val cleanRegion = serverRegion.trim().take(30).ifBlank { SERVER_REGIONS.first() }
        val cleanNotes = hostNotes.trim().take(400)
        if (cleanRoomId.length < 3 || cleanRoomId.length > 40) {
            return Result.failure(IllegalArgumentException("Room ID / Code must be 3–40 characters."))
        }
        val path = "tournaments/$tournamentId/room_vault/$VAULT_DOC_ID"
        return try {
            requireUserId()
            val tRef = db.collection("tournaments").document(tournamentId)
            val vRef = tRef.collection("room_vault").document(VAULT_DOC_ID)
            val existingSnap = vRef.get().await()
            val batch = db.batch()
            if (!existingSnap.exists()) {
                val createPayload = buildMap<String, Any> {
                    put("tournamentId", tournamentId)
                    put("hostUserId", tournamentHostUserId)
                    put("roomId", cleanRoomId)
                    put("roomPassword", cleanPass.take(40))
                    put("serverRegion", cleanRegion)
                    put("hostNotes", cleanNotes)
                    put("released", released)
                    if (released) put("releasedAt", FieldValue.serverTimestamp())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(vRef, createPayload)
            } else {
                val updatePayload = buildMap<String, Any> {
                    put("roomId", cleanRoomId)
                    put("roomPassword", cleanPass.take(40))
                    put("serverRegion", cleanRegion)
                    put("hostNotes", cleanNotes)
                    put("released", released)
                    if (released) put("releasedAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(vRef, updatePayload)
            }
            val nextRoomState = if (released) RoomState.RELEASED.name else RoomState.DRAFT.name
            batch.update(
                tRef,
                mapOf(
                    "roomState" to nextRoomState,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentStatus(
        tournamentId: String,
        newStatus: TournamentStatus,
        winnerName: String = "",
    ): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            val payload = buildMap<String, Any> {
                put("status", newStatus.name)
                if (winnerName.trim().isNotEmpty()) {
                    put("winnerName", winnerName.trim().take(60))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("tournaments").document(tournamentId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            val tRef = db.collection("tournaments").document(tournamentId)
            val vRef = tRef.collection("room_vault").document(VAULT_DOC_ID)
            try {
                vRef.delete().await()
            } catch (_: Exception) {
                // Vault doc may not exist yet
            }
            tRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterTournaments(hostName: String): Result<Int> {
        return try {
            val uid = requireUserId()
            val now = System.currentTimeMillis()
            val cleanHost = hostName.trim().take(60).ifBlank { "Arena Host" }
            val starters = listOf(
                mapOf(
                    "game" to GameType.PUBG.name,
                    "title" to "Erangel Nightfall Squads",
                    "mapName" to "Erangel",
                    "mode" to "Squad",
                    "rules" to "No emulators or third-party tools. Custom Room ID & Password unlock securely 15 minutes before drop.",
                    "maxSlots" to 24L,
                    "prizeCoins" to 5000L,
                    "startOffsetMs" to 30L * 60L * 1000L,
                ),
                mapOf(
                    "game" to GameType.FREE_FIRE.name,
                    "title" to "Bermuda Clash Cup",
                    "mapName" to "Bermuda",
                    "mode" to "Squad",
                    "rules" to "Headshot bonus points apply. Join your assigned slot number once the host releases room credentials.",
                    "maxSlots" to 16L,
                    "prizeCoins" to 3200L,
                    "startOffsetMs" to 60L * 60L * 1000L,
                ),
                mapOf(
                    "game" to GameType.LUDO.name,
                    "title" to "Royal Ludo 1v1 Knockout",
                    "mapName" to "Classic Board",
                    "mode" to "1v1 Duel",
                    "rules" to "Host posts the private Ludo Room Code securely before match time. Share final board screenshot if disputed.",
                    "maxSlots" to 8L,
                    "prizeCoins" to 1200L,
                    "startOffsetMs" to 90L * 60L * 1000L,
                ),
            )
            val batch = db.batch()
            starters.forEach { item ->
                val ref = db.collection("tournaments").document()
                val startOffset = item["startOffsetMs"] as Long
                batch.set(
                    ref,
                    mapOf(
                        "hostUserId" to uid,
                        "hostName" to cleanHost,
                        "game" to item["game"] as String,
                        "title" to item["title"] as String,
                        "mapName" to item["mapName"] as String,
                        "mode" to item["mode"] as String,
                        "rules" to item["rules"] as String,
                        "status" to TournamentStatus.OPEN.name,
                        "roomState" to RoomState.PENDING.name,
                        "visibility" to "PUBLIC",
                        "maxSlots" to item["maxSlots"] as Long,
                        "slotsFilled" to 0L,
                        "entryCoins" to 0L,
                        "prizeCoins" to item["prizeCoins"] as Long,
                        "startTimeEpochMs" to (now + startOffset),
                        "participantUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(starters.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tournaments")
            Result.failure(e)
        }
    }
}
