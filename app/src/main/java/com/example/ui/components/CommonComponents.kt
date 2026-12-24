package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameType
import com.example.data.RoomState
import com.example.data.TournamentStatus
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.FreeFireContainer
import com.example.ui.theme.FreeFireCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LudoContainer
import com.example.ui.theme.LudoEmerald
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.PubgContainer
import com.example.ui.theme.PubgGold
import com.example.ui.theme.StatusLiveRed
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun gameAccentColor(game: GameType): Color = when (game) {
    GameType.PUBG -> PubgGold
    GameType.FREE_FIRE -> FreeFireCoral
    GameType.LUDO -> LudoEmerald
}

fun gameContainerColor(game: GameType): Color = when (game) {
    GameType.PUBG -> PubgContainer
    GameType.FREE_FIRE -> FreeFireContainer
    GameType.LUDO -> LudoContainer
}

fun gameIcon(game: GameType): ImageVector = when (game) {
    GameType.PUBG -> Icons.Filled.SportsEsports
    GameType.FREE_FIRE -> Icons.Filled.Whatshot
    GameType.LUDO -> Icons.Filled.Casino
}

@DrawableRes
fun gameBannerRes(game: GameType): Int = when (game) {
    GameType.PUBG -> R.drawable.img_game_pubg
    GameType.FREE_FIRE -> R.drawable.img_game_freefire
    GameType.LUDO -> R.drawable.img_game_ludo
}

fun formatMatchTime(epochMs: Long): String {
    if (epochMs <= 0L) return "TBD"
    val diff = epochMs - System.currentTimeMillis()
    val fmt = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
    return when {
        diff in 1L..(60L * 60L * 1000L) -> "Starts in ${(diff / 60000L).coerceAtLeast(1L)}m"
        diff in -2L * 60L * 60L * 1000L..0L -> fmt.format(Date(epochMs))
        else -> fmt.format(Date(epochMs))
    }
}

@Composable
fun BundledArtwork(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun GameBadge(game: GameType, modifier: Modifier = Modifier) {
    val accent = gameAccentColor(game)
    val bg = gameContainerColor(game)
    Surface(
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = gameIcon(game),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = game.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun StatusPill(status: TournamentStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        TournamentStatus.OPEN -> ElectricCyanContainer to ElectricCyan
        TournamentStatus.LOCKED -> ObsidianSurfaceHigh to AmberGold
        TournamentStatus.LIVE -> StatusLiveRed.copy(alpha = 0.2f) to StatusLiveRed
        TournamentStatus.COMPLETED -> ObsidianSurfaceHigh to TextSecondary
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            if (status == TournamentStatus.LIVE) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(StatusLiveRed)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = status.label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RoomStateBadge(roomState: RoomState, modifier: Modifier = Modifier) {
    val (icon, color, text) = when (roomState) {
        RoomState.RELEASED -> Triple(Icons.Filled.LockOpen, StatusSuccess, "Room Live")
        RoomState.DRAFT -> Triple(Icons.Filled.Lock, AmberGold, "Staged")
        RoomState.PENDING -> Triple(Icons.Filled.Lock, TextTertiary, "Locked")
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
fun SlotProgressBar(
    filled: Long,
    max: Long,
    accentColor: Color = AmberGold,
    modifier: Modifier = Modifier,
) {
    val ratio = if (max > 0L) (filled.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "$filled / $max slots",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Text(
                text = if (filled >= max) "FULL" else "${max - filled} left",
                style = MaterialTheme.typography.labelMedium,
                color = if (filled >= max) FreeFireCoral else accentColor,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = if (filled >= max) FreeFireCoral else accentColor,
            trackColor = ObsidianSurfaceHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
fun CopyableCredentialRow(
    label: String,
    value: String,
    masked: Boolean = false,
    onToggleMask: (() -> Unit)? = null,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, ObsidianBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (masked) "•".repeat(value.length.coerceIn(6, 12)) else value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onToggleMask != null) {
                IconButton(onClick = onToggleMask) {
                    Icon(
                        imageVector = if (masked) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (masked) "Show $label" else "Hide $label",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun AvatarMonogram(
    name: String,
    accentColor: Color = AmberGold,
    sizeDp: Int = 42,
    modifier: Modifier = Modifier,
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.18f)),
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleLarge,
            color = accentColor,
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    action: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ObsidianBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AmberGold.copy(alpha = 0.14f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AmberGold,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(18.dp))
                action()
            }
        }
    }
}
