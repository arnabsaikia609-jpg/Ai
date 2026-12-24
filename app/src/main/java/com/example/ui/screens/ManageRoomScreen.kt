package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SERVER_REGIONS
import com.example.data.Tournament
import com.example.data.VaultAccessState
import com.example.ui.components.GameBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageRoomScreen(
    tournament: Tournament?,
    vaultState: VaultAccessState,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
        roomId: String,
        roomPassword: String,
        serverRegion: String,
        hostNotes: String,
        released: Boolean,
    ) -> Unit,
) {
    val existing = (vaultState as? VaultAccessState.Unlocked)?.vault
    var roomId by remember { mutableStateOf("") }
    var roomPassword by remember { mutableStateOf("") }
    var serverRegion by remember { mutableStateOf(SERVER_REGIONS.first()) }
    var hostNotes by remember { mutableStateOf("") }
    var released by remember { mutableStateOf(false) }
    var hydrated by remember { mutableStateOf(false) }

    LaunchedEffect(existing) {
        if (!hydrated && existing != null) {
            roomId = existing.roomId
            roomPassword = existing.roomPassword
            serverRegion = existing.serverRegion.ifBlank { SERVER_REGIONS.first() }
            hostNotes = existing.hostNotes
            released = existing.released
            hydrated = true
        }
    }

    val game = tournament?.gameType()
    val validInput = roomId.trim().length >= 3

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = { Text("Custom Room Console", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("manage_room_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg),
            )
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (tournament != null) {
                Surface(
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            game?.let { GameBadge(it) }
                            Text(
                                text = "${tournament.slotsFilled}/${tournament.maxSlots} registered",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(tournament.title, style = MaterialTheme.typography.titleLarge)
                        Text("${tournament.mapName} • ${tournament.mode}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            // Security architecture banner
            Surface(
                color = ElectricCyan.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Zero-Trust Vault Protection", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                        Text(
                            text = "Stored in /room_vault/credentials. Only registered players can read these fields once you switch release ON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Credentials form
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = AmberGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Room Credentials", style = MaterialTheme.typography.titleLarge)
                    }

                    OutlinedTextField(
                        value = roomId,
                        onValueChange = { roomId = it },
                        label = { Text(game?.roomIdLabel ?: "Custom Room ID") },
                        placeholder = { Text(if (game?.supportsPassword() == false) "e.g. 48291042" else "e.g. 8924107") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("room_id_input"),
                    )

                    if (game?.supportsPassword() != false) {
                        OutlinedTextField(
                            value = roomPassword,
                            onValueChange = { roomPassword = it },
                            label = { Text("Room Password") },
                            placeholder = { Text("e.g. 2026") },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("room_password_input"),
                        )
                    }

                    Column {
                        Text("Server / Region", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            SERVER_REGIONS.forEach { region ->
                                FilterChip(
                                    selected = serverRegion == region,
                                    onClick = { serverRegion = region },
                                    label = { Text(region) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberGold.copy(alpha = 0.2f),
                                        selectedLabelColor = AmberGold,
                                    ),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = hostNotes,
                        onValueChange = { hostNotes = it },
                        label = { Text("Pre-Match Host Instructions (optional)") },
                        placeholder = { Text("Join 5 min early. Stick to your assigned slot #.") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("room_notes_input"),
                    )
                }
            }

            // Release toggle card
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, if (released) StatusSuccess.copy(alpha = 0.5f) else ObsidianBorder),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (released) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (released) StatusSuccess else AmberGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (released) "Release to Players" else "Keep Hidden (Draft)",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (released) StatusSuccess else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (released) {
                                "All registered players immediately receive the room details."
                            } else {
                                "Staged safely — only you (and admins) can see these credentials."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                        )
                    }
                    Switch(
                        checked = released,
                        onCheckedChange = { released = it },
                        modifier = Modifier.testTag("room_release_switch"),
                    )
                }
            }

            // Primary action buttons
            Button(
                onClick = {
                    onSave(roomId, roomPassword, serverRegion, hostNotes, true)
                },
                enabled = !isBusy && validInput,
                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess, contentColor = ObsidianBg),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_and_release_room_button"),
            ) {
                Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isBusy) "Saving..." else "Save & Release Room Now")
            }

            OutlinedButton(
                onClick = {
                    onSave(roomId, roomPassword, serverRegion, hostNotes, false)
                },
                enabled = !isBusy && validInput,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_draft_room_button"),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Privately as Draft (Locked)")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
