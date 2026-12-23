package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProgress
import com.example.levels.LevelDefinition
import com.example.levels.LevelDefinitions
import com.example.levels.LevelEnvironment
import com.example.ui.components.ArcadeTopBar
import com.example.ui.components.StarRow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurboOrange
import com.example.ui.theme.VictoryEmerald

@Composable
fun LevelSelectionScreen(
    progress: PlayerProgress,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var selectedEnv by remember { mutableStateOf<LevelEnvironment?>(null) }
    val filteredLevels = remember(selectedEnv) {
        if (selectedEnv == null) LevelDefinitions.allLevels
        else LevelDefinitions.allLevels.filter { it.environment == selectedEnv }
    }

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
                title = "انتخاب مسیر (۱۳۰)",
                coins = progress.coins,
                onBack = onBack,
            )

            // Biome filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedEnv == null,
                    onClick = { selectedEnv = null },
                    label = { Text("همهٔ مسیرها") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TurboOrange,
                        selectedLabelColor = TextPrimary,
                    ),
                )
                LevelEnvironment.entries.forEach { env ->
                    FilterChip(
                        selected = selectedEnv == env,
                        onClick = { selectedEnv = env },
                        label = { Text(env.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(env.accentGlowColor),
                            selectedLabelColor = MidnightNavy,
                        ),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredLevels, key = { it.levelNumber }) { lvl ->
                    val unlocked = lvl.levelNumber <= progress.highestUnlockedLevel
                    val record = progress.levelRecords[lvl.levelNumber]
                    LevelCard(
                        level = lvl,
                        unlocked = unlocked,
                        completed = record?.completed == true,
                        stars = record?.stars ?: 0,
                        bestTimeSec = record?.bestTimeSec ?: 0f,
                        bestScore = record?.bestScore ?: 0,
                        onClick = { if (unlocked) onSelectLevel(lvl.levelNumber) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelCard(
    level: LevelDefinition,
    unlocked: Boolean,
    completed: Boolean,
    stars: Int,
    bestTimeSec: Float,
    bestScore: Int,
    onClick: () -> Unit,
) {
    val envColor = Color(level.environment.accentGlowColor)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (unlocked) 1f else 0.56f)
            .clip(RoundedCornerShape(18.dp))
            .background(ElevatedCard)
            .border(
                width = if (unlocked) 1.dp else 1.dp,
                color = if (completed) envColor.copy(alpha = 0.55f) else CardBorder,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(enabled = unlocked, onClick = onClick)
            .padding(14.dp)
            .testTag("level_card_${level.levelNumber}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Level Number Badge
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (unlocked) envColor.copy(alpha = 0.18f) else MidnightNavy
                )
                .border(1.dp, if (unlocked) envColor else CardBorder, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (unlocked) {
                Text(
                    text = level.levelNumber.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "قفل",
                    tint = TextMuted,
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = level.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                if (completed) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "تمام شد",
                        tint = VictoryEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (level.isSpecialChallenge) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Whatshot,
                        contentDescription = "چالش مرحله",
                        tint = TurboOrange,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = "${level.environment.displayName} • ${level.subtitle}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StarRow(earnedStars = stars, starSize = 16)
                if (bestTimeSec > 0f) {
                    Text(
                        text = "${"%.2f".format(bestTimeSec)} ثانیه",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = CyberCyan,
                    )
                }
                if (bestScore > 0) {
                    Text(
                        text = "$bestScore امتیاز",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = TrophyGold,
                    )
                }
            }
        }

        if (unlocked) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(TurboOrange),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "شروع مرحلهٔ ${level.levelNumber}",
                    tint = TextPrimary,
                )
            }
        }
    }
}
