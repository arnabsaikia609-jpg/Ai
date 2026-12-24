package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameType
import com.example.data.Registration
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VaultAccessState
import com.example.ui.components.BundledArtwork
import com.example.ui.components.CopyableCredentialRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GameBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMatchTime
import com.example.ui.components.gameAccentColor
import com.example.ui.components.gameBannerRes
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FreeFireCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailScreen(
    tournamentState: UiState<Tournament?>,
    myRegistration: Registration?,
    hostRegistrations: List<Registration>,
    vaultState: VaultAccessState,
    userProfile: UserProfile?,
    currentUserId: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onOpenManageRoom: () -> Unit,
    onJoin: (ign: String, gameUid: String, teamName: String, onDone: () -> Unit) -> Unit,
    onLeave: () -> Unit,
    onUpdateStatus: (TournamentStatus, String) -> Unit,
    onDelete: () -> Unit,
    onCopyMessage: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var showJoinSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var passwordMasked by remember { mutableStateOf(true) }

    val tournament = (tournamentState as? UiState.Success)?.data
    val isHostOrAdmin = tournament != null && (tournament.isHost(currentUserId) || isAdmin)

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tournament?.gameType()?.label ?: "Tournament",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isHostOrAdmin && tournament != null) {
                        IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.testTag("delete_tournament_button")) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete tournament", tint = StatusError)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg),
            )
        },
    ) { padding ->
        when (tournamentState) {
            UiState.Loading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(padding)) {
                    CircularProgressIndicator(color = AmberGold)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.padding(padding).padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Filled.Shield,
                        title = "Unable to load match",
                        description = tournamentState.message,
                    )
                }
            }

            is UiState.Success -> {
                if (tournament == null) {
                    Box(modifier = Modifier.padding(padding).padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Filled.Shield,
                            title = "Tournament not found",
                            description = "This lobby may have been removed by its host.",
                        )
                    }
                } else {
                    val game = tournament.gameType()
                    val accent = gameAccentColor(game)
                    val isRegistered = tournament.isParticipant(currentUserId) || myRegistration != null

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = padding.calculateTopPadding() + 8.dp,
                            bottom = padding.calculateBottomPadding() + 36.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // Hero match header
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                color = ObsidianSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    Box(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                                        BundledArtwork(
                                            resId = gameBannerRes(game),
                                            contentDescription = tournament.title,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        0.0f to ObsidianBg.copy(alpha = 0.25f),
                                                        1.0f to ObsidianSurface,
                                                    )
                                                )
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        ) {
                                            GameBadge(game)
                                            StatusPill(tournament.statusEnum())
                                        }
                                    }
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = tournament.title,
                                            style = MaterialTheme.typography.headlineLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Hosted by ${tournament.hostName} • ${tournament.mapName} • ${tournament.mode}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            MetaBox(
                                                label = "Prize Pool",
                                                value = "${tournament.prizeCoins} Coins",
                                                icon = Icons.Filled.EmojiEvents,
                                                color = AmberGold,
                                                modifier = Modifier.weight(1f),
                                            )
                                            MetaBox(
                                                label = "Start Time",
                                                value = formatMatchTime(tournament.startTimeEpochMs),
                                                icon = Icons.Filled.Schedule,
                                                color = ElectricCyan,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        SlotProgressBar(
                                            filled = tournament.slotsFilled,
                                            max = tournament.maxSlots,
                                            accentColor = accent,
                                        )
                                        if (tournament.winnerName.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Surface(
                                                color = AmberGold.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(12.dp),
                                                ) {
                                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberGold)
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "Winner: ${tournament.winnerName}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = AmberGold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Primary Player Registration CTA
                        if (!isRegistered && tournament.statusEnum() == TournamentStatus.OPEN) {
                            item {
                                Button(
                                    onClick = { showJoinSheet = true },
                                    enabled = !isBusy && tournament.slotsFilled < tournament.maxSlots,
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("join_tournament_button"),
                                ) {
                                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (tournament.slotsFilled >= tournament.maxSlots) "Lobby Full" else "Register for Match",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        } else if (myRegistration != null) {
                            item {
                                Surface(
                                    color = ElectricCyan.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(14.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ElectricCyan)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Confirmed • Slot #${myRegistration.slotNumber}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = ElectricCyan,
                                                )
                                                Text(
                                                    text = "${myRegistration.ign} • UID: ${myRegistration.gameUid}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary,
                                                )
                                            }
                                        }
                                        if (tournament.statusEnum() == TournamentStatus.OPEN) {
                                            TextButton(
                                                onClick = onLeave,
                                                enabled = !isBusy,
                                            ) {
                                                Text("Leave", color = StatusError)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ZERO-TRUST CUSTOM ROOM CREDENTIAL VAULT
                        item {
                            CustomRoomVaultCard(
                                game = game,
                                vaultState = vaultState,
                                isHostOrAdmin = isHostOrAdmin,
                                passwordMasked = passwordMasked,
                                onToggleMask = { passwordMasked = !passwordMasked },
                                onCopy = { label, value ->
                                    clipboard.setText(AnnotatedString(value))
                                    onCopyMessage("$label copied to clipboard")
                                },
                                onManageRoom = onOpenManageRoom,
                            )
                        }

                        // Admin / Host Match Controls
                        if (isHostOrAdmin) {
                            item {
                                Surface(
                                    color = ObsidianSurface,
                                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.35f)),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = AmberGold)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Host & Admin Controls", style = MaterialTheme.typography.titleLarge)
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = onOpenManageRoom,
                                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("detail_manage_room_button"),
                                        ) {
                                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Configure & Release Custom Room")
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            if (tournament.statusEnum() == TournamentStatus.OPEN) {
                                                OutlinedButton(
                                                    onClick = { onUpdateStatus(TournamentStatus.LOCKED, "") },
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                ) { Text("Lock Lobby") }
                                            }
                                            if (tournament.statusEnum() != TournamentStatus.LIVE && tournament.statusEnum() != TournamentStatus.COMPLETED) {
                                                OutlinedButton(
                                                    onClick = { onUpdateStatus(TournamentStatus.LIVE, "") },
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                ) { Text("Go Live") }
                                            }
                                            if (tournament.statusEnum() != TournamentStatus.COMPLETED) {
                                                OutlinedButton(
                                                    onClick = { showCompleteDialog = true },
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                ) { Text("Finish") }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Match Rules
                        if (tournament.rules.isNotBlank()) {
                            item {
                                Surface(
                                    color = ObsidianSurface,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Match Rules & Format", style = MaterialTheme.typography.titleLarge)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = tournament.rules,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        // Host-only Participant Roster
                        if (isHostOrAdmin) {
                            item {
                                SectionHeader(
                                    title = "Registered Roster",
                                    subtitle = "${hostRegistrations.size} player(s) checked in",
                                )
                            }
                            if (hostRegistrations.isEmpty()) {
                                item {
                                    Text(
                                        text = "No players registered yet. Share this lobby so players can claim slots.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextTertiary,
                                    )
                                }
                            } else {
                                items(hostRegistrations, key = { it.userId }) { reg ->
                                    Surface(
                                        color = ObsidianSurface,
                                        border = BorderStroke(1.dp, ObsidianBorder),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(12.dp),
                                        ) {
                                            Surface(
                                                color = accent.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Text(
                                                    text = "#${reg.slotNumber}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = reg.ign,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = buildString {
                                                        append("UID: ${reg.gameUid}")
                                                        if (reg.teamName.isNotBlank()) append(" • Team: ${reg.teamName}")
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showJoinSheet) {
                        val defaultIgn = when (game) {
                            GameType.PUBG -> userProfile?.pubgIgn.orEmpty()
                            GameType.FREE_FIRE -> userProfile?.freeFireIgn.orEmpty()
                            GameType.LUDO -> userProfile?.ludoIgn.orEmpty()
                        }.ifBlank { userProfile?.displayName.orEmpty() }
                        val defaultUid = when (game) {
                            GameType.PUBG -> userProfile?.pubgUid.orEmpty()
                            GameType.FREE_FIRE -> userProfile?.freeFireUid.orEmpty()
                            GameType.LUDO -> userProfile?.ludoId.orEmpty()
                        }
                        JoinTournamentSheet(
                            game = game,
                            initialIgn = defaultIgn,
                            initialGameUid = defaultUid,
                            isBusy = isBusy,
                            onDismiss = { showJoinSheet = false },
                            onSubmit = { ign, gameUid, team ->
                                onJoin(ign, gameUid, team) { showJoinSheet = false }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Tournament?") },
            text = { Text("This removes the lobby and its private room vault credentials.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) {
                    Text("Delete", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showCompleteDialog) {
        var winnerInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCompleteDialog = false },
            title = { Text("Complete Match") },
            text = {
                Column {
                    Text("Optionally record the winning player or squad name.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = winnerInput,
                        onValueChange = { winnerInput = it },
                        label = { Text("Winner IGN / Squad") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCompleteDialog = false
                    onUpdateStatus(TournamentStatus.COMPLETED, winnerInput)
                }) {
                    Text("Mark Completed", color = AmberGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CustomRoomVaultCard(
    game: GameType,
    vaultState: VaultAccessState,
    isHostOrAdmin: Boolean,
    passwordMasked: Boolean,
    onToggleMask: () -> Unit,
    onCopy: (String, String) -> Unit,
    onManageRoom: () -> Unit,
) {
    val unlocked = vaultState is VaultAccessState.Unlocked
    val borderColor = when (vaultState) {
        is VaultAccessState.Unlocked -> if (vaultState.vault.released) StatusSuccess.copy(alpha = 0.6f) else AmberGold.copy(alpha = 0.5f)
        else -> ObsidianBorder
    }

    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, borderColor),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (unlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = when {
                            vaultState is VaultAccessState.Unlocked && vaultState.vault.released -> StatusSuccess
                            vaultState is VaultAccessState.Unlocked -> AmberGold
                            else -> TextSecondary
                        },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Secure Room Vault",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                if (vaultState is VaultAccessState.Unlocked) {
                    Surface(
                        color = if (vaultState.vault.released) StatusSuccess.copy(alpha = 0.16f) else AmberGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (vaultState.vault.released) "RELEASED" else "PRIVATE DRAFT",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (vaultState.vault.released) StatusSuccess else AmberGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (vaultState) {
                VaultAccessState.Loading -> {
                    CircularProgressIndicator(color = AmberGold, modifier = Modifier.size(24.dp))
                }

                VaultAccessState.NotConfigured -> {
                    Text(
                        text = if (isHostOrAdmin) {
                            "No custom room credentials saved yet. Tap below to stage or release ${game.roomIdLabel}."
                        } else {
                            "Host has not staged the room yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    if (isHostOrAdmin) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onManageRoom,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Set Room Credentials")
                        }
                    }
                }

                VaultAccessState.LockedNotRegistered -> {
                    VaultLockedBanner(
                        title = "Register to unlock room access",
                        subtitle = "Firestore security rules block unregistered users from reading custom room credentials.",
                        tint = TextSecondary,
                    )
                }

                VaultAccessState.LockedAwaitingHost -> {
                    VaultLockedBanner(
                        title = "You're checked in — awaiting host release",
                        subtitle = "Credentials stay locked in the vault until the host releases them right before match start.",
                        tint = ElectricCyan,
                    )
                }

                is VaultAccessState.Error -> {
                    Text(
                        text = vaultState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = FreeFireCoral,
                    )
                }

                is VaultAccessState.Unlocked -> {
                    val v = vaultState.vault
                    Text(
                        text = if (v.released) {
                            "Visible to registered players and admins only. Do not share outside this lobby."
                        } else {
                            "Hidden draft — registered players CANNOT read this until you release it."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (v.released) StatusSuccess else AmberGold,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CopyableCredentialRow(
                        label = game.roomIdLabel,
                        value = v.roomId,
                        onCopy = { onCopy(game.roomIdLabel, v.roomId) },
                    )
                    if (game.supportsPassword() && v.roomPassword.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CopyableCredentialRow(
                            label = "Password",
                            value = v.roomPassword,
                            masked = passwordMasked,
                            onToggleMask = onToggleMask,
                            onCopy = { onCopy("Room Password", v.roomPassword) },
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Public, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Server: ${v.serverRegion}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (v.hostNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = ObsidianSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = v.hostNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultLockedBanner(title: String, subtitle: String, tint: androidx.compose.ui.graphics.Color) {
    Surface(
        color = ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(Icons.Filled.Shield, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun MetaBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JoinTournamentSheet(
    game: GameType,
    initialIgn: String,
    initialGameUid: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ign: String, gameUid: String, teamName: String) -> Unit,
) {
    var ign by remember { mutableStateOf(initialIgn) }
    var gameUid by remember { mutableStateOf(initialGameUid) }
    var teamName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                text = "Register for ${game.label}",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Your game handle confirms your slot and grants vault access once the host releases room credentials.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            OutlinedTextField(
                value = ign,
                onValueChange = { ign = it },
                label = { Text("${game.shortLabel} In-Game Name (IGN)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("join_ign_input"),
            )
            OutlinedTextField(
                value = gameUid,
                onValueChange = { gameUid = it },
                label = { Text("${game.shortLabel} UID / Player ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("join_uid_input"),
            )
            if (game != GameType.LUDO) {
                OutlinedTextField(
                    value = teamName,
                    onValueChange = { teamName = it },
                    label = { Text("Squad / Team Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Button(
                onClick = { onSubmit(ign, gameUid, teamName) },
                enabled = !isBusy && ign.trim().length >= 2 && gameUid.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_join_button"),
            ) {
                Text(if (isBusy) "Registering..." else "Confirm Slot Registration")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
