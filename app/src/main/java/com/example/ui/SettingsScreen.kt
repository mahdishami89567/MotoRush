package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.PlayerProgress
import com.example.ui.components.ArcadeTopBar
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrashCrimson
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboOrange

@Composable
fun SettingsScreen(
    progress: PlayerProgress,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit,
    onReplayTutorial: () -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
) {
    val settings = progress.settings
    var showResetDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightNavy, DeepCarbon)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            ArcadeTopBar(
                title = "SETTINGS",
                coins = progress.coins,
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Audio & Haptics Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ElevatedCard)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("AUDIO & HAPTICS", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                    SettingSwitchRow(
                        label = "Background Music",
                        checked = settings.musicEnabled,
                        testTag = "music_switch",
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(musicEnabled = enabled) } },
                    )
                    SettingSwitchRow(
                        label = "Sound Effects & Engine",
                        checked = settings.sfxEnabled,
                        testTag = "sfx_switch",
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(sfxEnabled = enabled) } },
                    )
                    SettingSwitchRow(
                        label = "Vibration Feedback",
                        checked = settings.vibrationEnabled,
                        testTag = "vibration_switch",
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(vibrationEnabled = enabled) } },
                    )
                }

                // Performance & Controls Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ElevatedCard)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("GRAPHICS & CONTROLS", style = MaterialTheme.typography.labelLarge, color = TurboOrange)

                    Text("Graphics Quality", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = settings.graphicsQuality == q,
                                onClick = { onSetGraphicsQuality(q) },
                                label = { Text(q.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan,
                                    selectedLabelColor = MidnightNavy,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Air Flip Sensitivity", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${"%.2f".format(settings.controlSensitivity)}x",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = CyberCyan,
                        )
                    }
                    Slider(
                        value = settings.controlSensitivity,
                        onValueChange = { v -> onUpdateSettings { it.copy(controlSensitivity = v) } },
                        valueRange = 0.6f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = TurboOrange,
                            activeTrackColor = TurboOrange,
                            inactiveTrackColor = MidnightNavy,
                        ),
                    )
                }

                // Language Selection Architecture
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ElevatedCard)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("LANGUAGE", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                    val languages = listOf(
                        "en" to "English",
                        "es" to "Español",
                        "fr" to "Français",
                        "de" to "Deutsch",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.forEach { (code, name) ->
                            FilterChip(
                                selected = settings.languageCode == code,
                                onClick = { onUpdateSettings { it.copy(languageCode = code) } },
                                label = { Text(name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TurboOrange,
                                    selectedLabelColor = TextPrimary,
                                ),
                            )
                        }
                    }
                }

                // Data & Privacy
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ElevatedCard)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("DATA & PRIVACY", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    OutlinedButton(
                        onClick = onReplayTutorial,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("replay_tutorial_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Replay Interactive Tutorial", color = CyberCyan)
                    }
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("privacy_policy_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Privacy Policy & Offline Guarantee", color = TextPrimary)
                    }
                    Button(
                        onClick = { showResetDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_progress_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrashCrimson, contentColor = TextPrimary),
                    ) {
                        Text("Reset All Progress", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Progress?") },
            text = { Text("This will erase all unlocked levels, coins, motorcycles, upgrades, and stats. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    modifier = Modifier.testTag("confirm_reset_button"),
                ) {
                    Text("Reset", color = CrashCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("MotoRush Privacy Policy") },
            text = {
                Text(
                    "MotoRush is built offline-first. All gameplay progress, high scores, coins, unlocked bikes, and settings are stored strictly locally on your device using Android DataStore. MotoRush does not collect, track, or transmit personal data to external servers."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MidnightNavy,
                checkedTrackColor = CyberCyan,
            ),
        )
    }
}
