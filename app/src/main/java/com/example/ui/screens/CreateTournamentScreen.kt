package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.GameType
import com.example.data.SERVER_REGIONS
import com.example.ui.components.gameAccentColor
import com.example.ui.components.gameIcon
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateTournamentScreen(
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreate: (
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
    ) -> Unit,
) {
    var selectedGame by remember { mutableStateOf(GameType.PUBG) }
    var title by remember { mutableStateOf("") }
    var mapName by remember { mutableStateOf(GameType.PUBG.maps().first()) }
    var mode by remember { mutableStateOf(GameType.PUBG.modes().first()) }
    var maxSlotsText by remember { mutableStateOf("24") }
    var prizeText by remember { mutableStateOf("2500") }
    var entryText by remember { mutableStateOf("0") }
    var startOffsetMinutes by remember { mutableIntStateOf(60) }
    var rules by remember { mutableStateOf("No emulators or cheats. Room credentials unlock securely before match start.") }

    var stageRoomId by remember { mutableStateOf("") }
    var stageRoomPassword by remember { mutableStateOf("") }
    var stageServerRegion by remember { mutableStateOf(SERVER_REGIONS.first()) }
    var stageNotes by remember { mutableStateOf("") }

    val startOptions = listOf(15 to "15m", 30 to "30m", 60 to "1h", 180 to "3h", 1440 to "Tomorrow")

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = { Text("Host Tournament", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            // Game selector
            Text("Choose Game", style = MaterialTheme.typography.titleLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                GameType.entries.forEach { game ->
                    val active = selectedGame == game
                    val accent = gameAccentColor(game)
                    Surface(
                        color = if (active) accent.copy(alpha = 0.16f) else ObsidianSurface,
                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) accent else ObsidianBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedGame = game
                                mapName = game.maps().first()
                                mode = game.modes().first()
                                maxSlotsText = if (game == GameType.LUDO) "8" else "24"
                            }
                            .testTag("select_game_${game.name.lowercase()}"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
                        ) {
                            Icon(gameIcon(game), contentDescription = null, tint = if (active) accent else TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = game.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Details card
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
                    Text("Match Details", style = MaterialTheme.typography.titleLarge)

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Tournament Title") },
                        placeholder = {
                            Text(
                                when (selectedGame) {
                                    GameType.PUBG -> "e.g. Friday Erangel Squads"
                                    GameType.FREE_FIRE -> "e.g. Bermuda Clash Cup"
                                    GameType.LUDO -> "e.g. Weekend Ludo Duel"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_title_input"),
                    )

                    Column {
                        Text("Map / Format", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedGame.maps().forEach { option ->
                                FilterChip(
                                    selected = mapName == option,
                                    onClick = { mapName = option },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberGold.copy(alpha = 0.2f),
                                        selectedLabelColor = AmberGold,
                                    ),
                                )
                            }
                        }
                    }

                    Column {
                        Text("Mode", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedGame.modes().forEach { option ->
                                FilterChip(
                                    selected = mode == option,
                                    onClick = { mode = option },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                        selectedLabelColor = ElectricCyan,
                                    ),
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = maxSlotsText,
                            onValueChange = { maxSlotsText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Max Slots") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = prizeText,
                            onValueChange = { prizeText = it.filter(Char::isDigit).take(7) },
                            label = { Text("Prize Coins") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = entryText,
                            onValueChange = { entryText = it.filter(Char::isDigit).take(5) },
                            label = { Text("Entry") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f),
                        )
                    }

                    Column {
                        Text("Starts In", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            startOptions.forEach { (mins, label) ->
                                FilterChip(
                                    selected = startOffsetMinutes == mins,
                                    onClick = { startOffsetMinutes = mins },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberGold.copy(alpha = 0.2f),
                                        selectedLabelColor = AmberGold,
                                    ),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = rules,
                        onValueChange = { rules = it },
                        label = { Text("Rules & Scoring Notes") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Optional pre-staged private custom room vault
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pre-Stage Room Vault (Optional)", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Saved as a hidden draft. Registered players won't see it until you release it in the Room Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = stageRoomId,
                        onValueChange = { stageRoomId = it },
                        label = { Text(selectedGame.roomIdLabel) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (selectedGame.supportsPassword()) {
                        OutlinedTextField(
                            value = stageRoomPassword,
                            onValueChange = { stageRoomPassword = it },
                            label = { Text("Room Password") },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedTextField(
                        value = stageNotes,
                        onValueChange = { stageNotes = it },
                        label = { Text("Private Host Instructions") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Button(
                onClick = {
                    val slots = (maxSlotsText.toLongOrNull() ?: 24L).coerceIn(2L, 100L)
                    val prize = (prizeText.toLongOrNull() ?: 0L).coerceIn(0L, 1000000L)
                    val entry = (entryText.toLongOrNull() ?: 0L).coerceIn(0L, 10000L)
                    val startEpoch = System.currentTimeMillis() + (startOffsetMinutes * 60L * 1000L)
                    onCreate(
                        selectedGame,
                        title,
                        mapName,
                        mode,
                        rules,
                        slots,
                        entry,
                        prize,
                        startEpoch,
                        stageRoomId,
                        stageRoomPassword,
                        stageServerRegion,
                        stageNotes,
                    )
                },
                enabled = !isBusy && title.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_tournament_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isBusy) "Publishing..." else "Publish Tournament")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
