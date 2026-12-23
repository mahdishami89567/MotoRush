package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProgress
import com.example.entities.MotorcycleCatalog
import com.example.levels.LevelManager
import com.example.systems.MissionManager
import com.example.systems.RewardManager
import com.example.ui.components.BikePreviewCanvas
import com.example.ui.components.CoinBadge
import com.example.ui.components.arcadePressClickable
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
fun MainMenuScreen(
    progress: PlayerProgress,
    onPlayClick: (Int) -> Unit,
    onLevelsClick: () -> Unit,
    onGarageClick: () -> Unit,
    onDailyRewardsClick: () -> Unit,
    onMissionsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val selectedBike = MotorcycleCatalog.byId(progress.selectedBikeId)
    val customization = progress.customizationFor(selectedBike.id)
    val completedCount = progress.levelRecords.values.count { it.completed }
    val totalStars = progress.totalStars()
    val maxStars = LevelManager.totalLevels * 3

    val canClaimDaily = RewardManager.canClaimToday(progress)
    val todayMissions = MissionManager.activeMissionsForDay(MissionManager.currentEpochDay())
    val claimableMissionsCount = todayMissions.count { def ->
        val m = progress.missions[def.id]
        m != null && !m.claimed && m.progress >= def.target
    }

    val infiniteTransition = rememberInfiniteTransition(label = "playPulse")
    val playPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightNavy, DeepCarbon)))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner_1797352972284),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .alpha(0.24f),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, MidnightNavy.copy(alpha = 0.85f), DeepCarbon)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header: Brand Logo + Coins + Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = TextPrimary)) { append("موتو") }
                                withStyle(SpanStyle(color = TurboOrange)) { append("راش") }
                            },
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 0.sp,
                            ),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CyberCyan.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "سطح ${progress.playerLevel()} ${progress.playerRankTitle().uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan,
                                )
                            }
                        }
                    }
                    CoinBadge(coins = progress.coins)
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSettingsClick()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElevatedCard)
                            .border(1.dp, CardBorder, CircleShape)
                            .testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "تنظیمات",
                            tint = TextPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Large Animated Idle Motorcycle Showcase
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(ElevatedCard, Color(0xFF101B34))
                            )
                        )
                        .border(1.2.dp, CyberCyan.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                        .arcadePressClickable(onClick = onGarageClick)
                        .padding(16.dp)
                        .testTag("bike_preview_card"),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedBike.categoryBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan,
                                )
                                Text(
                                    text = selectedBike.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = selectedBike.inspiredBy,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(TurboOrange.copy(alpha = 0.18f))
                                    .border(1.dp, TurboOrange.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "گاراژ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TurboOrange,
                                )
                            }
                        }

                        BikePreviewCanvas(
                            spec = selectedBike,
                            customization = customization,
                            animateIdle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(198.dp),
                        )

                        // Player Progression Indicator
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "مرحلهٔ ${progress.highestUnlockedLevel} از ${LevelManager.totalLevels}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "ستاره",
                                    tint = TrophyGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "$totalStars / $maxStars",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = TrophyGold,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (completedCount.toFloat() / LevelManager.totalLevels).coerceIn(0.03f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = CyberCyan,
                            trackColor = MidnightNavy,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Large Attractive PLAY Button
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPlayClick(progress.highestUnlockedLevel)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                        .scale(playPulse)
                        .testTag("play_button"),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurboOrange,
                        contentColor = TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "شروع مرحلهٔ ${progress.highestUnlockedLevel}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = LevelManager.getLevel(progress.highestUnlockedLevel).let {
                                "${it.title} • ${it.environment.displayName}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary.copy(alpha = 0.9f),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Primary Row: Levels + Garage
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MenuActionTile(
                        title = "مراحل",
                        subtitle = "$completedCount از ۳۰",
                        icon = Icons.Rounded.Flag,
                        accent = CyberCyan,
                        onClick = onLevelsClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("levels_button"),
                    )
                    MenuActionTile(
                        title = "گاراژ",
                        subtitle = "${progress.unlockedBikeIds.size} از ${MotorcycleCatalog.bikes.size} موتور",
                        icon = Icons.Rounded.TwoWheeler,
                        accent = TurboOrange,
                        onClick = onGarageClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("garage_button"),
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Secondary Row: Daily Rewards + Missions + Profile
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MenuCompactTile(
                        title = "روزانه",
                        subtitle = if (canClaimDaily) "آماده!" else "روز ${progress.dailyStreak}",
                        icon = Icons.Rounded.CardGiftcard,
                        accent = TrophyGold,
                        showBadge = canClaimDaily,
                        onClick = onDailyRewardsClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_rewards_button"),
                    )
                    MenuCompactTile(
                        title = "مأموریت‌ها",
                        subtitle = if (claimableMissionsCount > 0) "$claimableMissionsCount آماده" else "هدف‌های امروز",
                        icon = Icons.Rounded.AssignmentTurnedIn,
                        accent = VictoryEmerald,
                        showBadge = claimableMissionsCount > 0,
                        onClick = onMissionsClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("missions_button"),
                    )
                    MenuCompactTile(
                        title = "نمایه",
                        subtitle = "سطح ${progress.playerLevel()}",
                        icon = Icons.Rounded.Person,
                        accent = ElectricViolet,
                        showBadge = progress.unlockedAchievements.size > progress.claimedAchievements.size,
                        onClick = onProfileClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_button"),
                    )
                }

                val context = androidx.compose.ui.platform.LocalContext.current
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.OutlinedButton(
                    onClick = { openMyket(context, rate = true) },
                    modifier = Modifier.fillMaxWidth().testTag("myket_rate"),
                ) { Text("امتیاز و نظر در مایکت", color = CyberCyan) }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MenuActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    showBadge: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ElevatedCard)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .arcadePressClickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(VictoryEmerald)
                )
            }
        }
    }
}

@Composable
private fun MenuCompactTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    showBadge: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ElevatedCard)
            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
            .arcadePressClickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(VictoryEmerald)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            maxLines = 1,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
        )
    }
}
