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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameType
import com.example.data.PlayerStats
import com.example.data.UiState
import com.example.ui.components.AvatarMonogram
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GameBadge
import com.example.ui.components.gameAccentColor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MedalBronze
import com.example.ui.theme.MedalSilver
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<PlayerStats>>,
    currentUserId: String,
    modifier: Modifier = Modifier,
) {
    var gameFilter by remember { mutableStateOf<GameType?>(null) }

    val statsList = (leaderboardState as? UiState.Success)?.data.orEmpty()
    val ranked = remember(statsList, gameFilter) {
        statsList.sortedByDescending { stats ->
            when (gameFilter) {
                GameType.PUBG -> stats.pubgPoints
                GameType.FREE_FIRE -> stats.freeFirePoints
                GameType.LUDO -> stats.ludoPoints
                null -> stats.points
            }
        }
    }

    fun pointsFor(stats: PlayerStats): Long = when (gameFilter) {
        GameType.PUBG -> stats.pubgPoints
        GameType.FREE_FIRE -> stats.freeFirePoints
        GameType.LUDO -> stats.ludoPoints
        null -> stats.points
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Column {
                Text(
                    text = "Leaderboard",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Top competitors across PUBG, Free Fire & Ludo",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = gameFilter == null,
                        onClick = { gameFilter = null },
                        label = { Text("Overall") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberGold.copy(alpha = 0.2f),
                            selectedLabelColor = AmberGold,
                        ),
                    )
                }
                items(GameType.entries) { game ->
                    val accent = gameAccentColor(game)
                    FilterChip(
                        selected = gameFilter == game,
                        onClick = { gameFilter = if (gameFilter == game) null else game },
                        label = { Text(game.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            selectedLabelColor = accent,
                        ),
                    )
                }
            }
        }

        when (leaderboardState) {
            UiState.Loading -> {
                item {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(160.dp)) {
                        CircularProgressIndicator(color = AmberGold)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Leaderboard,
                        title = "Standings unavailable",
                        description = leaderboardState.message,
                    )
                }
            }

            is UiState.Success -> {
                if (ranked.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.EmojiEvents,
                            title = "No rankings recorded yet",
                            description = "Sign in and compete in PUBG, Free Fire, or Ludo tournaments to climb the board.",
                        )
                    }
                } else {
                    if (ranked.size >= 3) {
                        item {
                            PodiumRow(
                                first = ranked[0],
                                second = ranked[1],
                                third = ranked[2],
                                pointsFor = ::pointsFor,
                            )
                        }
                    }

                    itemsIndexed(ranked, key = { _, item -> item.userId }) { index, stats ->
                        val isMe = stats.userId == currentUserId
                        val rankColor = when (index) {
                            0 -> AmberGold
                            1 -> MedalSilver
                            2 -> MedalBronze
                            else -> TextSecondary
                        }
                        Surface(
                            color = if (isMe) ElectricCyan.copy(alpha = 0.1f) else ObsidianSurface,
                            border = BorderStroke(1.dp, if (isMe) ElectricCyan.copy(alpha = 0.45f) else ObsidianBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp),
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = rankColor,
                                    modifier = Modifier.width(38.dp),
                                )
                                AvatarMonogram(
                                    name = stats.displayName,
                                    accentColor = if (isMe) ElectricCyan else gameAccentColor(GameType.fromRaw(stats.favoriteGame)),
                                    sizeDp = 40,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "${stats.displayName} (You)" else stats.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        GameBadge(GameType.fromRaw(stats.favoriteGame))
                                        Text(
                                            text = "${stats.wins} wins • ${stats.matchesPlayed} played",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextTertiary,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${pointsFor(stats)}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = rankColor,
                                    )
                                    Text(
                                        text = "PTS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextTertiary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumRow(
    first: PlayerStats,
    second: PlayerStats,
    third: PlayerStats,
    pointsFor: (PlayerStats) -> Long,
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        PodiumColumn(rank = 2, stats = second, points = pointsFor(second), color = MedalSilver, heightDp = 112, modifier = Modifier.weight(1f))
        PodiumColumn(rank = 1, stats = first, points = pointsFor(first), color = AmberGold, heightDp = 136, modifier = Modifier.weight(1.1f))
        PodiumColumn(rank = 3, stats = third, points = pointsFor(third), color = MedalBronze, heightDp = 96, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PodiumColumn(
    rank: Int,
    stats: PlayerStats,
    points: Long,
    color: Color,
    heightDp: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        AvatarMonogram(name = stats.displayName, accentColor = color, sizeDp = if (rank == 1) 48 else 40)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stats.displayName,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(color.copy(alpha = 0.18f)),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                Text(text = "#$rank", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = color)
                Surface(color = ObsidianSurfaceVariant, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "$points pts",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}
