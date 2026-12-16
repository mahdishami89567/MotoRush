package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProgress
import com.example.systems.MissionManager
import com.example.systems.RewardManager
import com.example.ui.components.ArcadeTopBar
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurboOrange
import com.example.ui.theme.VictoryEmerald

@Composable
fun DailyRewardsMissionsScreen(
    progress: PlayerProgress,
    initialSection: Int = 0,
    onClaimDailyReward: () -> Unit,
    onClaimMission: (String) -> Unit,
    onBack: () -> Unit,
) {
    val today = MissionManager.currentEpochDay()
    val canClaimToday = RewardManager.canClaimToday(progress, today)
    val activeDayIdx = RewardManager.nextClaimDayIndex(progress, today)
    val activeMissions = MissionManager.activeMissionsForDay(today)
    var selectedSection by rememberSaveable(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 1)) }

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
                title = if (selectedSection == 0) "DAILY REWARDS" else "DAILY MISSIONS",
                coins = progress.coins,
                onBack = onBack,
            )

            TabRow(
                selectedTabIndex = selectedSection,
                containerColor = ElevatedCard,
                contentColor = TextPrimary,
                indicator = { tabPositions ->
                    SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedSection]),
                        color = if (selectedSection == 0) TrophyGold else CyberCyan,
                    )
                },
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                Tab(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    text = { Text("DAILY REWARDS", style = MaterialTheme.typography.labelLarge) },
                    icon = { Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                Tab(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    text = { Text("MISSIONS", style = MaterialTheme.typography.labelLarge) },
                    icon = { Icon(Icons.Rounded.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (selectedSection == 0) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(ElevatedCard)
                                .border(1.dp, TrophyGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                .padding(16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = TrophyGold,
                                    modifier = Modifier.size(26.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("7-DAY STREAK BONUS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(
                                        text = "Current Streak: ${progress.dailyStreak} day(s)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (i in 0..3) {
                                    val tier = RewardManager.tiers[i]
                                    DailyTierChip(
                                        day = tier.day,
                                        coins = tier.coins,
                                        isCurrent = i == activeDayIdx,
                                        isClaimed = (!canClaimToday && i <= activeDayIdx) || (canClaimToday && i < activeDayIdx),
                                        isMilestone = tier.isMilestone,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (i in 4..6) {
                                    val tier = RewardManager.tiers[i]
                                    DailyTierChip(
                                        day = tier.day,
                                        coins = tier.coins,
                                        isCurrent = i == activeDayIdx,
                                        isClaimed = (!canClaimToday && i <= activeDayIdx) || (canClaimToday && i < activeDayIdx),
                                        isMilestone = tier.isMilestone,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = onClaimDailyReward,
                                enabled = canClaimToday,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("claim_daily_reward_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TrophyGold,
                                    contentColor = MidnightNavy,
                                ),
                            ) {
                                Text(
                                    text = if (canClaimToday) "CLAIM ${RewardManager.tiers[activeDayIdx].coins} COINS" else "CLAIMED TODAY — COME BACK TOMORROW",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    items(activeMissions, key = { it.id }) { def ->
                        val state = progress.missions[def.id]
                        val currentVal = (state?.progress ?: 0).coerceAtMost(def.target)
                        val claimed = state?.claimed == true
                        val ready = currentVal >= def.target && !claimed

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(ElevatedCard)
                                .border(1.dp, if (ready) VictoryEmerald else CardBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(def.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "$currentVal / ${def.target}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = CyberCyan,
                                    )
                                    Text(
                                        text = "+${def.rewardCoins} Coins",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TrophyGold,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (currentVal.toFloat() / def.target).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (claimed || ready) VictoryEmerald else TurboOrange,
                                    trackColor = MidnightNavy,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Button(
                                onClick = { onClaimMission(def.id) },
                                enabled = ready,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VictoryEmerald,
                                    contentColor = MidnightNavy,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("claim_mission_${def.id}"),
                            ) {
                                Text(
                                    text = when {
                                        claimed -> "DONE"
                                        ready -> "CLAIM"
                                        else -> "ACTIVE"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTierChip(
    day: Int,
    coins: Int,
    isCurrent: Boolean,
    isClaimed: Boolean,
    isMilestone: Boolean,
    modifier: Modifier = Modifier,
) {
    val borderColor = when {
        isCurrent -> TrophyGold
        isClaimed -> VictoryEmerald
        isMilestone -> TurboOrange
        else -> CardBorder
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) TrophyGold.copy(alpha = 0.14f) else MidnightNavy)
            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (isMilestone) "DAY 7★" else "DAY $day",
            style = MaterialTheme.typography.labelSmall,
            color = if (isMilestone) TurboOrange else TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
        if (isClaimed) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Claimed", tint = VictoryEmerald, modifier = Modifier.size(18.dp))
        } else {
            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "+$coins",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = TextPrimary,
        )
    }
}
