package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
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
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.theme.TurboOrangeDark
import com.example.ui.theme.VictoryEmerald

@Composable
fun MainMenuScreen(
    progress: PlayerProgress,
    onPlayClick: (Int) -> Unit,
    onLevelsClick: () -> Unit,
    onGarageClick: () -> Unit,
    onDailyClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val selectedBike = MotorcycleCatalog.byId(progress.selectedBikeId)
    val bikeColor = progress.bikeCustomColors[selectedBike.id] ?: selectedBike.defaultPrimaryColor
    val completedCount = progress.levelRecords.values.count { it.completed }
    val totalStars = progress.totalStars()
    val maxStars = LevelManager.totalLevels * 3

    val canClaimDaily = RewardManager.canClaimToday(progress)
    val todayMissions = MissionManager.activeMissionsForDay(MissionManager.currentEpochDay())
    val hasClaimableMission = todayMissions.any { def ->
        val m = progress.missions[def.id]
        m != null && !m.claimed && m.progress >= def.target
    }
    val hasDailyAlert = canClaimDaily || hasClaimableMission

    val infiniteTransition = rememberInfiniteTransition(label = "playPulse")
    val playPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightNavy, DeepCarbon)))
    ) {
        // Decorative Hero Backdrop
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner_1797352972284),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .alpha(0.24f),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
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
                modifier = Modifier.widthIn(max = 620.dp),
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
                                withStyle(SpanStyle(color = TextPrimary)) { append("MOTO") }
                                withStyle(SpanStyle(color = TurboOrange)) { append("RUSH") }
                            },
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 1.5.sp,
                            ),
                        )
                        Text(
                            text = "2D STUNT RACING",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                        )
                    }
                    CoinBadge(coins = progress.coins)
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElevatedCard)
                            .border(1.dp, CardBorder, CircleShape)
                            .testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = TextPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Selected Motorcycle Showcase Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(ElevatedCard, Color(0xFF121D36))
                            )
                        )
                        .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
                        .clickable(onClick = onGarageClick)
                        .padding(16.dp)
                        .testTag("bike_preview_card"),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "SELECTED RIDE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan,
                                )
                                Text(
                                    text = selectedBike.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(TurboOrange.copy(alpha = 0.16f))
                                    .border(1.dp, TurboOrange.copy(alpha = 0.5f), RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "CUSTOMIZE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TurboOrange,
                                )
                            }
                        }

                        BikePreviewCanvas(
                            spec = selectedBike,
                            primaryColor = bikeColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                        )

                        // Quick Level Progression Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Stage ${progress.highestUnlockedLevel} / ${LevelManager.totalLevels}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Stars",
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

                Spacer(Modifier.height(18.dp))

                // Primary Large PLAY Button
                Button(
                    onClick = { onPlayClick(progress.highestUnlockedLevel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .scale(playPulse)
                        .testTag("play_button"),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurboOrange,
                        contentColor = TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "PLAY LEVEL ${progress.highestUnlockedLevel}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = LevelManager.getLevel(progress.highestUnlockedLevel).let {
                                "${it.title} • ${it.environment.displayName}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary.copy(alpha = 0.88f),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 2x2 Arcade Menu Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MenuActionTile(
                        title = "LEVELS",
                        subtitle = "$completedCount / 30 Done",
                        icon = Icons.Rounded.Flag,
                        accent = CyberCyan,
                        onClick = onLevelsClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("levels_button"),
                    )
                    MenuActionTile(
                        title = "GARAGE",
                        subtitle = "${progress.unlockedBikeIds.size} / ${MotorcycleCatalog.bikes.size} Bikes",
                        icon = Icons.Rounded.TwoWheeler,
                        accent = TurboOrange,
                        onClick = onGarageClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("garage_button"),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MenuActionTile(
                        title = "REWARDS",
                        subtitle = if (canClaimDaily) "Daily Bonus Ready!" else "Missions & Streak",
                        icon = Icons.Rounded.CardGiftcard,
                        accent = TrophyGold,
                        showBadge = hasDailyAlert,
                        onClick = onDailyClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_rewards_button"),
                    )
                    MenuActionTile(
                        title = "STATS",
                        subtitle = "Best: ${progress.highestScore} pts",
                        icon = Icons.Rounded.EmojiEvents,
                        accent = ElectricViolet,
                        onClick = onProfileClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_button"),
                    )
                }

                Spacer(Modifier.height(18.dp))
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
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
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
                if (showBadge) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(VictoryEmerald)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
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
    }
}
