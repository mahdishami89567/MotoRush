package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.GameEngine
import com.example.game.GameHudState
import com.example.game.GameView
import com.example.game.PlayPhase
import com.example.game.TutorialStep
import com.example.levels.LevelManager
import com.example.ui.components.StarRow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrashCrimson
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
fun GameScreen(
    engine: GameEngine,
    onRetry: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onShareScore: (levelNumber: Int, score: Int, stars: Int, timeSec: Float) -> Unit,
    onExitToMenu: () -> Unit,
) {
    val hud by engine.hudState.collectAsState()

    BackHandler {
        when (hud.phase) {
            PlayPhase.PLAYING -> engine.pause()
            PlayPhase.PAUSED -> engine.resume()
            PlayPhase.CRASHED, PlayPhase.VICTORY -> onExitToMenu()
        }
    }

    DisposableEffect(engine) {
        onDispose {
            engine.pause()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Native Android Canvas Custom View
        AndroidView(
            factory = { ctx ->
                GameView(ctx).apply {
                    this.engine = engine
                    startLoop()
                }
            },
            update = { view ->
                view.engine = engine
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Minimal, clear, non-obstructive Gameplay HUD
        if (hud.phase == PlayPhase.PLAYING) {
            GameplayHudOverlay(
                hud = hud,
                onNitro = engine::boost,
                onPause = { engine.pause() },
                onTiltBackChange = { held -> engine.tiltBackHeld = held },
                onTiltFrontChange = { held -> engine.tiltFrontHeld = held },
            )
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = hud.phase == PlayPhase.PAUSED,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)),
            exit = fadeOut(tween(140)),
        ) {
            PauseOverlay(
                hud = hud,
                onResume = { engine.resume() },
                onRestart = onRetry,
                onExit = onExitToMenu,
            )
        }

        // Game Over Overlay
        AnimatedVisibility(
            visible = hud.phase == PlayPhase.CRASHED && hud.crashReason.isNotEmpty(),
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.90f, animationSpec = tween(280)),
            exit = fadeOut(tween(150)),
        ) {
            GameOverOverlay(
                onRecover = engine::recover,
                hud = hud,
                onRetry = onRetry,
                onHome = onExitToMenu,
            )
        }

        // Victory Overlay
        AnimatedVisibility(
            visible = hud.phase == PlayPhase.VICTORY,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.88f, animationSpec = tween(320)),
            exit = fadeOut(tween(150)),
        ) {
            VictoryOverlay(
                hud = hud,
                onNextLevel = { onNextLevel(hud.levelNumber + 1) },
                onRetry = onRetry,
                onShare = { onShareScore(hud.levelNumber, hud.score, hud.earnedStars, hud.elapsedTimeSec) },
                onHome = onExitToMenu,
            )
        }
    }
}

@Composable
private fun GameplayHudOverlay(
    hud: GameHudState,
    onNitro: () -> Unit,
    onPause: () -> Unit,
    onTiltBackChange: (Boolean) -> Unit,
    onTiltFrontChange: (Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // Top HUD Strip
        Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Level & Biome pill
                Column(
                    modifier = Modifier.weight(1f,fill=false)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MidnightNavy.copy(alpha = 0.72f))
                        .border(1.dp, CardBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if(hud.ride==com.example.game.Ride.STORY) "مرحلهٔ ${hud.levelNumber}" else hud.ride.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = hud.environmentName,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan,
                    )
                }

                // Timer + Coins + Combo + Pause
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hud.comboMultiplier > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(TurboOrange)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "x${hud.comboMultiplier}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = TextPrimary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightNavy.copy(alpha = 0.72f))
                            .border(1.dp, TrophyGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "سکه",
                            tint = TrophyGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (hud.ride==com.example.game.Ride.FREE || hud.ride==com.example.game.Ride.ENDLESS) hud.coinsCollected.toString() else "${hud.coinsCollected}/${hud.totalCoinsInLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = TrophyGold,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightNavy.copy(alpha = 0.72f))
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "${"%.1f".format(hud.elapsedTimeSec)} ثانیه",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = TextPrimary,
                        )
                    }

                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MidnightNavy.copy(alpha = 0.8f))
                            .border(1.dp, CardBorder, CircleShape)
                            .testTag("pause_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "مکث",
                            tint = TextPrimary,
                        )
                    }
                }
            }

            if (hud.status.isNotBlank()) Text(hud.status, color=TrophyGold,style=MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))

            // Track Progress Indicator
            LinearProgressIndicator(
                progress = { hud.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = TurboOrange,
                trackColor = MidnightNavy.copy(alpha = 0.55f),
            )

            if (hud.isTutorial && (hud.tutorialStep != TutorialStep.COMPLETED || hud.elapsedTimeSec < 12f)) {
                Spacer(Modifier.height(10.dp))
                val accent = when (hud.tutorialStep) {
                    TutorialStep.ACCELERATE -> TurboOrange
                    TutorialStep.BRAKE -> CrashCrimson
                    TutorialStep.AIR_FLIPS -> CyberCyan
                    TutorialStep.COMPLETED -> VictoryEmerald
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MidnightNavy.copy(alpha = 0.86f))
                        .border(1.5.dp, accent, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = hud.tutorialStep.headline,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )
                    Text(
                        text = hud.tutorialStep.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                }
            }
        }

        // Bottom Controls Bar: Air Flip Hold Buttons (Left) + Non-consuming Gas/Brake Touch Indicators
        // Touch regions are physical coordinates, independent of the menu language.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // Left: Air Rotation Hold Buttons + Brake indicator
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldTiltButton(
                            label = if (hud.isAirborne) "عقب" else "تک‌چرخ",
                            icon = Icons.AutoMirrored.Rounded.RotateLeft,
                            active = hud.activeTiltBack,
                            accent = CyberCyan,
                            testTag = "tilt_back_button",
                            onHeldChange = onTiltBackChange,
                            controlSize=hud.controlSize,
                        )
                        HoldTiltButton(
                            label = "جلو",
                            icon = Icons.AutoMirrored.Rounded.RotateRight,
                            active = hud.activeTiltFront,
                            accent = TrophyGold,
                            testTag = "tilt_front_button",
                            onHeldChange = onTiltFrontChange,
                            controlSize=hud.controlSize,
                        )
                    }
                    // Visual Brake Zone indicator (passes touch through to GameView left half)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (hud.activeBrake) CrashCrimson.copy(alpha = 0.65f)
                                else MidnightNavy.copy(alpha = 0.45f)
                            )
                            .border(1.dp, CrashCrimson.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text("ترمز", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }

                // Right: Speedometer + Visual Gas Zone indicator (passes touch through to GameView right half)
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick=onNitro,enabled=hud.nitro>=50,modifier=Modifier.testTag("nitro")) {
                        Text("نیترو ${hud.nitro}٪",style=MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = "${hud.speedKmh} کیلومتر بر ساعت",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = TextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MidnightNavy.copy(alpha = 0.6f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (hud.activeThrottle) TurboOrange.copy(alpha = 0.78f)
                                else MidnightNavy.copy(alpha = 0.48f)
                            )
                            .border(1.5.dp, TurboOrange.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 22.dp, vertical = 12.dp),
                    ) {
                        Text("گاز", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldTiltButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    accent: Color,
    testTag: String,
    onHeldChange: (Boolean) -> Unit,
    controlSize:Float=1f,
) {
    Column(
        modifier = Modifier
            .size(width = (72*controlSize).dp, height = (64*controlSize).dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) accent.copy(alpha = 0.85f) else MidnightNavy.copy(alpha = 0.72f))
            .border(1.5.dp, accent, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyPressed = event.changes.any { it.pressed }
                        onHeldChange(anyPressed && event.type != PointerEventType.Exit)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) MidnightNavy else accent,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MidnightNavy else TextPrimary,
        )
    }
}

@Composable
private fun PauseOverlay(
    hud: GameHudState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .padding(24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ElevatedCard)
                .border(1.5.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("توقف", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                text = if(hud.ride==com.example.game.Ride.STORY) "مرحلهٔ ${hud.levelNumber}" else hud.ride.title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("resume_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VictoryEmerald, contentColor = MidnightNavy),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("ادامه", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_restart_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TurboOrange)
                Spacer(Modifier.width(8.dp))
                Text("شروع مجدد", color = TextPrimary)
            }
            OutlinedButton(
                onClick = onExit,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_home_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = TextSecondary)
                Spacer(Modifier.width(8.dp))
                Text("منوی اصلی", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    onRecover: () -> Unit,
    hud: GameHudState,
    onRetry: () -> Unit,
    onHome: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy.copy(alpha = 0.80f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .padding(24.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(ElevatedCard)
                .border(2.dp, CrashCrimson, RoundedCornerShape(26.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("تصادف!", style = MaterialTheme.typography.displayMedium, color = CrashCrimson)
            Text(hud.crashReason, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightNavy)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("امتیاز", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text(
                        text = hud.score.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = CyberCyan,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("سکه", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text(
                        text = "+${hud.coinsCollected * 5}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = TrophyGold,
                    )
                }
            }

            if (hud.checkpoint) {
                Button(onClick=onRecover,modifier=Modifier.fillMaxWidth()) { Text("ادامه از آخرین ایستگاه") }
            }
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("retry_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TurboOrange, contentColor = TextPrimary),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (hud.ride==com.example.game.Ride.DUEL) "خروج از رقابت" else "تلاش دوباره", style = MaterialTheme.typography.titleLarge)
            }

            OutlinedButton(
                onClick = onHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("home_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = TextSecondary)
                Spacer(Modifier.width(8.dp))
                Text("خانه", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun VictoryOverlay(
    hud: GameHudState,
    onNextLevel: () -> Unit,
    onRetry: () -> Unit,
    onShare: () -> Unit,
    onHome: () -> Unit,
) {
    val hasNext = hud.ride == com.example.game.Ride.STORY && hud.levelNumber < LevelManager.totalLevels
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy.copy(alpha = 0.80f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(22.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(ElevatedCard)
                .border(2.dp, TrophyGold, RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(hud.status.ifBlank { "پایان!" }, style = MaterialTheme.typography.displayMedium, color = VictoryEmerald)
            Text(if (hud.ride==com.example.game.Ride.STORY) "مرحلهٔ ${hud.levelNumber} • ${hud.levelTitle}" else hud.ride.title, style = MaterialTheme.typography.titleMedium, color = TextSecondary)

            StarRow(earnedStars = hud.earnedStars, starSize = 42)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightNavy)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VictoryStatLine("زمان پایان", "${"%.2f".format(hud.elapsedTimeSec)} ثانیه", CyberCyan)
                VictoryStatLine("امتیاز نهایی", "${hud.score} امتیاز", TextPrimary)
                VictoryStatLine("سکه‌های مسیر", "${hud.coinsCollected}/${hud.totalCoinsInLevel}", TrophyGold)
                VictoryStatLine("حرکات موفق", "${hud.stuntCount}", TurboOrange)
                VictoryStatLine("کل سکه‌ها", "+${hud.totalEarnedCoins}", TrophyGold)
            }

            if (hasNext) {
                Button(
                    onClick = onNextLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("next_level_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VictoryEmerald, contentColor = MidnightNavy),
                ) {
                    Icon(Icons.Rounded.FastForward, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("مرحلهٔ بعد", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.weight(1f).height(50.dp).testTag("victory_retry_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TurboOrange)
                    Spacer(Modifier.width(6.dp))
                    Text("تلاش دوباره", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f).height(50.dp).testTag("victory_share_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = CyberCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("اشتراک", color = TextPrimary)
                }
            }

            OutlinedButton(
                onClick = onHome,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("victory_home_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = TextSecondary)
                Spacer(Modifier.width(6.dp))
                Text("منوی اصلی", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun VictoryStatLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = valueColor,
        )
    }
}
