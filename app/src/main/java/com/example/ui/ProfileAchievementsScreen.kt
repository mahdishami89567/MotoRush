package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProgress
import com.example.levels.LevelManager
import com.example.systems.AchievementManager
import com.example.ui.components.ArcadeTopBar
import com.example.ui.components.StarRow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurboOrange
import com.example.ui.theme.VictoryEmerald

@Composable
fun ProfileAchievementsScreen(
    progress: PlayerProgress,
    onClaimAchievement: (String) -> Unit,
    onShareProfile: () -> Unit,
    onBack: () -> Unit,
) {
    val completedLevels = progress.levelRecords.values.count { it.completed }
    val bestRecords = progress.levelRecords.values
        .filter { it.completed }
        .sortedByDescending { it.bestScore }
        .take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightNavy, DeepCarbon)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 700.dp)) {
            ArcadeTopBar(
                title = "PROFILE & ACHIEVEMENTS",
                coins = progress.coins,
                onBack = onBack,
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Rider Stats Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(ElevatedCard)
                            .border(1.dp, ElectricViolet.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("RIDER TELEMETRY", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                            Button(
                                onClick = onShareProfile,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TurboOrange, contentColor = TextPrimary),
                                modifier = Modifier.testTag("share_profile_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("CHALLENGE", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("High Score", "${progress.highestScore}", TrophyGold, Modifier.weight(1f))
                            StatTile("Total Stars", "${progress.totalStars()}/90", CyberCyan, Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("Distance", "${progress.totalDistanceMeters.toInt()}m", VictoryEmerald, Modifier.weight(1f))
                            StatTile("Levels Done", "$completedLevels / 30", TurboOrange, Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("Stunts", "${progress.totalStunts} (${progress.totalBackflips}B/${progress.totalFrontflips}F)", ElectricViolet, Modifier.weight(1f))
                            StatTile("Crashes", "${progress.totalCrashes}", Color(0xFFEF4444), Modifier.weight(1f))
                        }
                    }
                }

                // Personal Best Records
                if (bestRecords.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(ElevatedCard)
                                .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("PERSONAL BEST TRACKS", style = MaterialTheme.typography.titleLarge, color = TrophyGold)
                            bestRecords.forEach { rec ->
                                val lvl = LevelManager.getLevel(rec.levelNumber)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "L${rec.levelNumber} • ${lvl.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StarRow(earnedStars = rec.stars, starSize = 14)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "${"%.2f".format(rec.bestTimeSec)}s",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = CyberCyan,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "ACHIEVEMENTS",
                        style = MaterialTheme.typography.titleLarge,
                        color = TurboOrange,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                items(AchievementManager.definitions, key = { it.id }) { def ->
                    val current = def.progressSelector(progress).coerceAtMost(def.targetValue)
                    val unlocked = def.id in progress.unlockedAchievements || current >= def.targetValue
                    val claimed = def.id in progress.claimedAchievements
                    val ready = unlocked && !claimed

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ElevatedCard)
                            .border(1.dp, if (ready) TrophyGold else CardBorder, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (unlocked) TrophyGold.copy(alpha = 0.2f) else MidnightNavy),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (unlocked) TrophyGold else TextSecondary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(def.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(def.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (current.toFloat() / def.targetValue).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (unlocked) VictoryEmerald else CyberCyan,
                                trackColor = MidnightNavy,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { onClaimAchievement(def.id) },
                            enabled = ready,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TrophyGold,
                                contentColor = MidnightNavy,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_achievement_${def.id}"),
                        ) {
                            Text(
                                text = when {
                                    claimed -> "CLAIMED"
                                    ready -> "+${def.rewardCoins}"
                                    else -> "$current/${def.targetValue}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightNavy)
            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = accent,
        )
    }
}
