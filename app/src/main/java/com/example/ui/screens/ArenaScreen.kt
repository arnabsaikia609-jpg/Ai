package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameType
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.ui.components.BundledArtwork
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GameBadge
import com.example.ui.components.RoomStateBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMatchTime
import com.example.ui.components.gameAccentColor
import com.example.ui.components.gameBannerRes
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun ArenaScreen(
    tournamentsState: UiState<List<Tournament>>,
    currentUserId: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    selectedGame: GameType?,
    selectedStatus: TournamentStatus?,
    onSelectGame: (GameType?) -> Unit,
    onSelectStatus: (TournamentStatus?) -> Unit,
    onOpenTournament: (String) -> Unit,
    onCreateTournament: () -> Unit,
    onSeedStarters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allTournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(allTournaments, selectedGame, selectedStatus) {
        allTournaments.filter { t ->
            (selectedGame == null || t.gameType() == selectedGame) &&
                (selectedStatus == null || t.statusEnum() == selectedStatus)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            ArenaHeroBanner(
                totalCount = allTournaments.size,
                liveCount = allTournaments.count { it.statusEnum() == TournamentStatus.LIVE || it.roomState == "RELEASED" },
                isAdmin = isAdmin,
                onHostClick = onCreateTournament,
            )
        }

        item {
            SectionHeader(
                title = "Game Arenas",
                subtitle = "PUBG, Free Fire & Ludo tournaments",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                GameType.entries.forEach { game ->
                    val count = allTournaments.count { it.gameType() == game }
                    GameHubTile(
                        game = game,
                        count = count,
                        selected = selectedGame == game,
                        onClick = { onSelectGame(if (selectedGame == game) null else game) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { onSelectStatus(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberGold.copy(alpha = 0.2f),
                            selectedLabelColor = AmberGold,
                        ),
                    )
                }
                items(TournamentStatus.entries) { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { onSelectStatus(if (selectedStatus == status) null else status) },
                        label = { Text(status.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricCyan,
                        ),
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = selectedGame?.label ?: "Featured Lobbies",
                subtitle = if (filtered.isEmpty()) "No matching matches" else "${filtered.size} active tournament(s)",
                trailing = if (selectedGame != null || selectedStatus != null) {
                    {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelectGame(null)
                                    onSelectStatus(null)
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                } else null,
            )
        }

        when (tournamentsState) {
            UiState.Loading -> {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                    ) {
                        CircularProgressIndicator(color = AmberGold)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Shield,
                        title = "Unable to load lobbies",
                        description = tournamentsState.message,
                    )
                }
            }

            is UiState.Success -> {
                if (allTournaments.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.SportsEsports,
                            title = "Arena is ready for kickoff",
                            description = "Host your first PUBG, Free Fire, or Ludo tournament, or create three starter lobbies right now to try secure custom room management.",
                            action = {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Button(
                                        onClick = onSeedStarters,
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AmberGold,
                                            contentColor = ObsidianBg,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("seed_starters_button"),
                                    ) {
                                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Create Starter Lobbies (3 Games)")
                                    }
                                    OutlinedButton(
                                        onClick = onCreateTournament,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("empty_host_button"),
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Host Custom Tournament")
                                    }
                                }
                            },
                        )
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.SportsEsports,
                            title = "No matches for this filter",
                            description = "Try clearing the game or status filter, or host a new match.",
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { tournament ->
                        TournamentCard(
                            tournament = tournament,
                            currentUserId = currentUserId,
                            isAdmin = isAdmin,
                            onClick = { onOpenTournament(tournament.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaHeroBanner(
    totalCount: Int,
    liveCount: Int,
    isAdmin: Boolean,
    onHostClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, ObsidianBorder),
        color = ObsidianSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp),
        ) {
            BundledArtwork(
                resId = R.drawable.img_hero_arena,
                contentDescription = "TriArena featured banner",
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to ObsidianBg.copy(alpha = 0.94f),
                            0.62f to ObsidianBg.copy(alpha = 0.72f),
                            1.0f to ObsidianBg.copy(alpha = 0.25f),
                        )
                    )
            )
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ROOM VAULT ACTIVE", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        }
                    }
                    if (isAdmin) {
                        Surface(
                            color = AmberGold.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "ADMIN",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "TRIARENA CHAMPIONSHIPS",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$totalCount tournaments • $liveCount live / room ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = AmberGold,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onHostClick)
                            .testTag("hero_host_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Host Match", style = MaterialTheme.typography.labelLarge, color = ObsidianBg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameHubTile(
    game: GameType,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = gameAccentColor(game)
    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else ObsidianBorder),
        color = ObsidianSurface,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("game_tile_${game.name.lowercase()}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.05f),
        ) {
            BundledArtwork(
                resId = gameBannerRes(game),
                contentDescription = "${game.label} arena",
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to ObsidianBg.copy(alpha = 0.55f),
                            1.0f to ObsidianBg.copy(alpha = 0.94f),
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
            ) {
                Text(
                    text = game.shortLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (selected) accent else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
                Text(
                    text = "$count match${if (count == 1) "" else "es"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun TournamentCard(
    tournament: Tournament,
    currentUserId: String,
    isAdmin: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = tournament.gameType()
    val accent = gameAccentColor(game)
    val isJoined = tournament.isParticipant(currentUserId)
    val isHost = tournament.isHost(currentUserId)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, if (isJoined || isHost) accent.copy(alpha = 0.5f) else ObsidianBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("tournament_card_${tournament.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
            ) {
                BundledArtwork(
                    resId = gameBannerRes(game),
                    contentDescription = "${tournament.title} banner",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to ObsidianBg.copy(alpha = 0.3f),
                                1.0f to ObsidianSurface,
                            )
                        )
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                ) {
                    GameBadge(game = game)
                    StatusPill(status = tournament.statusEnum())
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    if (isHost || isAdmin) {
                        TagChip(text = if (isHost) "HOST" else "ADMIN", color = AmberGold)
                    }
                    if (isJoined) {
                        TagChip(text = "JOINED", color = ElectricCyan)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = tournament.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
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
                SlotProgressBar(
                    filled = tournament.slotsFilled,
                    max = tournament.maxSlots,
                    accentColor = accent,
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${tournament.prizeCoins} Coins",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = AmberGold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = ObsidianSurfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = if (tournament.entryCoins == 0L) "FREE" else "${tournament.entryCoins} entry",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (tournament.entryCoins == 0L) ElectricCyan else TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    RoomStateBadge(roomState = tournament.roomStateEnum())
                }
            }
        }
    }
}

@Composable
private fun TagChip(text: String, color: Color) {
    Surface(
        color = ObsidianSurfaceHigh.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}
