package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.style.TextOverflow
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
                onGasChange = { engine.throttleHeld = it },
                onBrakeChange = { engine.brakeHeld = it },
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
internal fun GameplayHudOverlay(
    hud: GameHudState,
    onNitro: () -> Unit,
    onPause: () -> Unit,
    onGasChange: (Boolean) -> Unit,
    onBrakeChange: (Boolean) -> Unit,
    onTiltBackChange: (Boolean) -> Unit,
    onTiltFrontChange: (Boolean) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal=10.dp,vertical=6.dp)) {
        val short = maxHeight < 440.dp
        val wide = maxWidth >= 540.dp
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().widthIn(max=900.dp),
            verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MidnightNavy.copy(alpha=.82f))
                .padding(start=8.dp,end=2.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(if(hud.ride==com.example.game.Ride.STORY) "مرحلهٔ ${hud.levelNumber}" else hud.ride.title,
                        style=MaterialTheme.typography.labelLarge,color=TextPrimary,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text("${"%.1f".format(hud.elapsedTimeSec)} ثانیه",style=MaterialTheme.typography.labelSmall,color=TextSecondary,maxLines=1)
                }
                Text("${hud.speedKmh} کیلومتر/ساعت",style=MaterialTheme.typography.labelMedium,color=CyberCyan,maxLines=1)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MonetizationOn,"سکه",tint=TrophyGold,modifier=Modifier.size(16.dp))
                    Text(hud.coinsCollected.toString(),style=MaterialTheme.typography.labelMedium,color=TrophyGold)
                }
                IconButton(onClick=onPause,modifier=Modifier.size(48.dp).testTag("pause_button")) {
                    Icon(Icons.Rounded.Pause,"مکث",tint=TextPrimary)
                }
            }
            LinearProgressIndicator(progress={hud.progressFraction}, modifier=Modifier.fillMaxWidth()
                .height(4.dp).clip(RoundedCornerShape(8.dp)),color=TurboOrange,trackColor=MidnightNavy.copy(alpha=.65f))
            if(hud.status.isNotBlank())Text(hud.status,color=TrophyGold,style=MaterialTheme.typography.labelMedium,
                maxLines=1,overflow=TextOverflow.Ellipsis)
            if(hud.isTutorial && (hud.tutorialStep!=TutorialStep.COMPLETED||hud.elapsedTimeSec<12f)){
                Text(hud.tutorialStep.detail,modifier=Modifier.align(Alignment.CenterHorizontally)
                    .widthIn(max=440.dp).clip(RoundedCornerShape(12.dp)).background(MidnightNavy.copy(alpha=.88f)).padding(7.dp),
                    color=TextPrimary,style=MaterialTheme.typography.labelMedium,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
        ) {
            val h=((if(short) 52f else 58f)*hud.controlSize.coerceIn(.85f,1.2f)).coerceAtLeast(48f)
            Row(Modifier.align(Alignment.BottomCenter).widthIn(max=if(wide) 900.dp else 520.dp).fillMaxWidth(),
                horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically) {
                HoldDriveButton("ترمز",hud.activeBrake,CrashCrimson,"brake_button",Modifier.weight(1.1f).height(h.dp),onBrakeChange)
                HoldDriveButton(if(hud.isAirborne) "عقب" else "تک‌چرخ",hud.activeTiltBack,CyberCyan,"tilt_back_button",Modifier.weight(1f).height(h.dp),onTiltBackChange)
                HoldDriveButton("جلو",hud.activeTiltFront,TrophyGold,"tilt_front_button",Modifier.weight(1f).height(h.dp),onTiltFrontChange)
                androidx.compose.material3.FilledTonalButton(onClick=onNitro,enabled=hud.nitro>=50,
                    modifier=Modifier.weight(1f).height(h.dp).testTag("nitro"),
                    contentPadding=androidx.compose.foundation.layout.PaddingValues(0.dp),shape=RoundedCornerShape(12.dp)) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Text("نیترو",style=MaterialTheme.typography.labelSmall,maxLines=1)
                        Text("${hud.nitro}٪",style=MaterialTheme.typography.labelSmall,maxLines=1)
                    }
                }
                HoldDriveButton("گاز",hud.activeThrottle,TurboOrange,"gas_button",Modifier.weight(1.2f).height(h.dp),onGasChange)
            }
        }
    }
}

@Composable
private fun HoldDriveButton(label:String,active:Boolean,accent:Color,tag:String,modifier:Modifier,onHeldChange:(Boolean)->Unit) {
    val callback by rememberUpdatedState(onHeldChange)
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(if(active)accent else MidnightNavy.copy(alpha=.82f))
        .border(1.dp,accent,RoundedCornerShape(12.dp)).testTag(tag).pointerInput(Unit) {
            try {
                awaitPointerEventScope {
                    while(true){
                        val event=awaitPointerEvent()
                        callback(event.changes.any{it.pressed} && event.type!=PointerEventType.Exit)
                        event.changes.forEach{it.consume()}
                    }
                }
            } finally {callback(false)}
        },contentAlignment=Alignment.Center) {
        Text(label,style=MaterialTheme.typography.labelMedium,color=if(active)MidnightNavy else TextPrimary,maxLines=1)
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
            .background(MidnightNavy.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ElevatedCard)
                .border(1.5.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(12.dp),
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
            .background(MidnightNavy.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(ElevatedCard)
                .border(2.dp, CrashCrimson, RoundedCornerShape(26.dp))
                .padding(12.dp),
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
            .background(MidnightNavy.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(ElevatedCard)
                .border(2.dp, TrophyGold, RoundedCornerShape(26.dp))
                .padding(12.dp),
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
