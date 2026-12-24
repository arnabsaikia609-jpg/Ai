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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.GameType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AvatarMonogram
import com.example.ui.components.gameAccentColor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FreeFireCoral
import com.example.ui.theme.LudoEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PubgGold
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    fallbackName: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSaveProfile: (
        displayName: String,
        pubgIgn: String,
        pubgUid: String,
        freeFireIgn: String,
        freeFireUid: String,
        ludoIgn: String,
        ludoId: String,
        favoriteGame: GameType,
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (profileState as? UiState.Success)?.data
    var displayName by remember { mutableStateOf(fallbackName) }
    var pubgIgn by remember { mutableStateOf("") }
    var pubgUid by remember { mutableStateOf("") }
    var freeFireIgn by remember { mutableStateOf("") }
    var freeFireUid by remember { mutableStateOf("") }
    var ludoIgn by remember { mutableStateOf("") }
    var ludoId by remember { mutableStateOf("") }
    var favoriteGame by remember { mutableStateOf(GameType.PUBG) }
    var hydrated by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (!hydrated && profile != null) {
            displayName = profile.displayName.ifBlank { fallbackName }
            pubgIgn = profile.pubgIgn
            pubgUid = profile.pubgUid
            freeFireIgn = profile.freeFireIgn
            freeFireUid = profile.freeFireUid
            ludoIgn = profile.ludoIgn
            ludoId = profile.ludoId
            hydrated = true
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    ) {
        Text(
            text = "Player Profile",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        // Header card
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(18.dp),
            ) {
                AvatarMonogram(
                    name = displayName.ifBlank { fallbackName },
                    accentColor = AmberGold,
                    sizeDp = 56,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { fallbackName },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = AmberGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberGold, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${profile?.arenaCoins ?: 500} Arena Coins",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberGold,
                                )
                            }
                        }
                        if (isAdmin) {
                            Surface(
                                color = ElectricCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ADMIN", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Editable handles card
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
                Text("Default Tournament Handles", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Saved privately in your profile and auto-filled whenever you join a match.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Arena Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Column {
                    Text("Favorite Game", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameType.entries.forEach { game ->
                            val accent = gameAccentColor(game)
                            FilterChip(
                                selected = favoriteGame == game,
                                onClick = { favoriteGame = game },
                                label = { Text(game.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.2f),
                                    selectedLabelColor = accent,
                                ),
                            )
                        }
                    }
                }

                HandleSectionLabel("PUBG / BGMI", Icons.Filled.SportsEsports, PubgGold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = pubgIgn,
                        onValueChange = { pubgIgn = it },
                        label = { Text("PUBG IGN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = pubgUid,
                        onValueChange = { pubgUid = it },
                        label = { Text("Character ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                HandleSectionLabel("Free Fire", Icons.Filled.Whatshot, FreeFireCoral)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = freeFireIgn,
                        onValueChange = { freeFireIgn = it },
                        label = { Text("FF IGN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = freeFireUid,
                        onValueChange = { freeFireUid = it },
                        label = { Text("FF UID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                HandleSectionLabel("Ludo", Icons.Filled.Casino, LudoEmerald)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = ludoIgn,
                        onValueChange = { ludoIgn = it },
                        label = { Text("Ludo Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = ludoId,
                        onValueChange = { ludoId = it },
                        label = { Text("Player Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        onSaveProfile(
                            displayName,
                            pubgIgn,
                            pubgUid,
                            freeFireIgn,
                            freeFireUid,
                            ludoIgn,
                            ludoId,
                            favoriteGame,
                        )
                    },
                    enabled = !isBusy && displayName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_profile_button"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isBusy) "Saving..." else "Save Game Handles")
                }
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("sign_out_button"),
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out", color = StatusError)
        }
    }
}

@Composable
private fun HandleSectionLabel(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = color)
    }
}
