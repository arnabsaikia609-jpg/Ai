package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RoomState
import com.example.data.Tournament
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GameBadge
import com.example.ui.components.RoomStateBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMatchTime
import com.example.ui.components.gameAccentColor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun MyRoomsScreen(
    joinedState: UiState<List<Tournament>>,
    hostedState: UiState<List<Tournament>>,
    onOpenTournament: (String) -> Unit,
    onManageRoom: (String) -> Unit,
    onBrowseArena: () -> Unit,
    onHostTournament: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "My Rooms & Vault",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Secure room IDs unlock only for registered squads.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianBg,
            contentColor = AmberGold,
        ) {
            val joinedCount = (joinedState as? UiState.Success)?.data?.size ?: 0
            val hostedCount = (hostedState as? UiState.Success)?.data?.size ?: 0
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Joined ($joinedCount)") },
                modifier = Modifier.testTag("tab_joined_rooms"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Hosted ($hostedCount)") },
                modifier = Modifier.testTag("tab_hosted_rooms"),
            )
        }

        val activeState = if (selectedTab == 0) joinedState else hostedState

        when (activeState) {
            UiState.Loading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(color = AmberGold)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Filled.Lock,
                        title = "Couldn't load rooms",
                        description = activeState.message,
                    )
                }
            }

            is UiState.Success -> {
                if (activeState.data.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        if (selectedTab == 0) {
                            EmptyStateCard(
                                icon = Icons.Filled.Key,
                                title = "No joined matches yet",
                                description = "Register for any PUBG, Free Fire, or Ludo match in the Arena to receive custom room details securely before match start.",
                                action = {
                                    Button(
                                        onClick = onBrowseArena,
                                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("Browse Arena")
                                    }
                                },
                            )
                        } else {
                            EmptyStateCard(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = "Host your first room",
                                description = "Create a tournament lobby and use the Admin Room Console to stage and release custom room IDs, passwords, or Ludo room codes.",
                                action = {
                                    Button(
                                        onClick = onHostTournament,
                                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("Host Tournament")
                                    }
                                },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(activeState.data, key = { it.id }) { tournament ->
                            MyRoomCard(
                                tournament = tournament,
                                isHostView = selectedTab == 1,
                                onOpenDetail = { onOpenTournament(tournament.id) },
                                onManageRoom = { onManageRoom(tournament.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyRoomCard(
    tournament: Tournament,
    isHostView: Boolean,
    onOpenDetail: () -> Unit,
    onManageRoom: () -> Unit,
) {
    val game = tournament.gameType()
    val accent = gameAccentColor(game)
    val released = tournament.roomStateEnum() == RoomState.RELEASED

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, if (released) StatusSuccess.copy(alpha = 0.55f) else ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenDetail),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                GameBadge(game = game)
                StatusPill(status = tournament.statusEnum())
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tournament.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${tournament.mapName} • ${tournament.mode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = formatMatchTime(tournament.startTimeEpochMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = ObsidianSurfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (released) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (released) StatusSuccess else accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (tournament.roomStateEnum()) {
                                RoomState.RELEASED -> "${game.roomIdLabel} ready to view"
                                RoomState.DRAFT -> if (isHostView) "Draft staged (hidden)" else "Host preparing room"
                                RoomState.PENDING -> if (isHostView) "Add room details now" else "Locked until host releases"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (released) StatusSuccess else TextSecondary,
                        )
                    }
                    RoomStateBadge(roomState = tournament.roomStateEnum())
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isHostView) {
                    Button(
                        onClick = onManageRoom,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("manage_room_btn_${tournament.id}"),
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Manage Room")
                    }
                    OutlinedButton(
                        onClick = onOpenDetail,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Lobby")
                    }
                } else {
                    Button(
                        onClick = onOpenDetail,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (released) ElectricCyan else ObsidianSurfaceVariant,
                            contentColor = if (released) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(
                            imageVector = if (released) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (released) "View Room Credentials" else "Open Match Lobby")
                    }
                }
            }
        }
    }
}
