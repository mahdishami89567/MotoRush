package com.example.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.TextPrimary

object MotoRoutes {
    const val SPLASH = "splash"
    const val MAIN_MENU = "main_menu"
    const val LEVELS = "levels"
    const val GARAGE = "garage"
    const val DAILY = "daily/{section}"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val GAME = "game"
    const val WORLD = "world3d"

    fun daily(section: Int): String = "daily/$section"
}

@Composable
fun MotoRushApp(
    viewModel: MotoRushViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val progress by viewModel.progress.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onAppBackground()
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForeground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = MotoRoutes.SPLASH,
            enterTransition = {
                fadeIn(tween(220)) + slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(240),
                    initialOffset = { it / 6 },
                )
            },
            exitTransition = {
                fadeOut(tween(180))
            },
            popEnterTransition = {
                fadeIn(tween(200))
            },
            popExitTransition = {
                fadeOut(tween(180)) + slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(220),
                    targetOffset = { it / 6 },
                )
            },
        ) {
            composable(MotoRoutes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        viewModel.musicManager.start()
                        navController.navigate(MotoRoutes.MAIN_MENU) {
                            popUpTo(MotoRoutes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(MotoRoutes.MAIN_MENU) {
                MainMenuScreen(
                    progress = progress,
                    club = viewModel.club,
                    onWorld = { navController.navigate(MotoRoutes.WORLD) },
                    onRide = { mode,level ->
                        viewModel.startLevel(level,mode=mode)
                        navController.navigate(MotoRoutes.GAME)
                    },
                    onBonus = viewModel::bonus,
                    onRider = viewModel::updateRider,
                    onPlayClick = { levelNum ->
                        viewModel.soundManager.playClick()
                        viewModel.startLevel(levelNum)
                        navController.navigate(MotoRoutes.GAME)
                    },
                    onLevelsClick = {
                        viewModel.soundManager.playClick()
                        navController.navigate(MotoRoutes.LEVELS)
                    },
                    onGarageClick = {
                        viewModel.soundManager.playClick()
                        navController.navigate(MotoRoutes.GARAGE)
                    },
                    onDailyRewardsClick = {
                        viewModel.soundManager.playClick()
                        navController.navigate(MotoRoutes.daily(0))
                    },
                    onMissionsClick = {
                        viewModel.soundManager.playClick()
                        navController.navigate(MotoRoutes.daily(1))
                    },
                    onProfileClick = {
                        viewModel.soundManager.playClick()
                        navController.navigate(MotoRoutes.PROFILE)
                    },
                    onSettingsClick = {
                        viewModel.soundManager.playClick()
                        navController.navigate(MotoRoutes.SETTINGS)
                    },
                )
            }

            composable(MotoRoutes.LEVELS) {
                LevelSelectionScreen(
                    progress = progress,
                    onSelectLevel = { levelNum ->
                        viewModel.soundManager.playClick()
                        viewModel.startLevel(levelNum)
                        navController.navigate(MotoRoutes.GAME)
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(MotoRoutes.GARAGE) {
                GarageScreen(
                    progress = progress,
                    onSelectOrBuyBike = { bikeId, onSuccess -> viewModel.selectOrBuyBike(bikeId, onSuccess) },
                    onTrial = { bikeId -> viewModel.startPractice(bikeId); navController.navigate(MotoRoutes.GAME) },
                    onUpgradeBike = { bikeId, cat, onSuccess -> viewModel.upgradeBike(bikeId, cat, onSuccess) },
                    onSelectBodyColor = { bikeId, id -> viewModel.selectOrUnlockBodyColor(bikeId, id) },
                    onSelectSkin = { bikeId, skin -> viewModel.selectOrUnlockSkin(bikeId, skin) },
                    onSelectRimColor = { bikeId, id -> viewModel.selectOrUnlockRimColor(bikeId, id) },
                    onSelectOutfit = { bikeId, id -> viewModel.selectOrUnlockOutfit(bikeId, id) },
                    onSelectHelmet = { bikeId, id -> viewModel.selectOrUnlockHelmet(bikeId, id) },
                    onSelectTireTrail = { bikeId, trail -> viewModel.selectOrUnlockTireTrail(bikeId, trail) },
                    onSelectSpeedEffect = { bikeId, fx -> viewModel.selectOrUnlockSpeedEffect(bikeId, fx) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = MotoRoutes.DAILY,
                arguments = listOf(navArgument("section") { type = NavType.IntType; defaultValue = 0 }),
            ) { backStackEntry ->
                val section = backStackEntry.arguments?.getInt("section") ?: 0
                DailyRewardsMissionsScreen(
                    progress = progress,
                    initialSection = section,
                    onClaimDailyReward = { viewModel.claimDailyReward() },
                    onClaimMission = { id -> viewModel.claimMissionReward(id) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(MotoRoutes.PROFILE) {
                ProfileAchievementsScreen(
                    progress = progress,
                    onClaimAchievement = { id -> viewModel.claimAchievementReward(id) },
                    onShareProfile = { viewModel.shareProfileChallenge(context) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(MotoRoutes.SETTINGS) {
                SettingsScreen(
                    progress = progress,
                    onUpdateSettings = { t -> viewModel.updateSettings(t) },
                    onSetGraphicsQuality = { q -> viewModel.setGraphicsQuality(q) },
                    onReplayTutorial = {
                        viewModel.soundManager.playClick()
                        viewModel.startLevel(1, forceTutorial = true)
                        navController.navigate(MotoRoutes.GAME)
                    },
                    onResetProgress = { viewModel.resetProgress() },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(MotoRoutes.WORLD) {
                RoadWorldScreen(progress,viewModel.soundManager,onBack={navController.popBackStack()})
            }

            composable(MotoRoutes.GAME) {
                GameScreen(
                    engine = viewModel.gameEngine,
                    onRetry = {
                        if (viewModel.gameEngine.ride == com.example.game.Ride.DUEL) {
                            viewModel.club.stopMatch()
                            navController.popBackStack(MotoRoutes.MAIN_MENU, inclusive=false)
                        } else viewModel.restartCurrentLevel()
                    },
                    onNextLevel = { nextNum -> viewModel.startLevel(nextNum) },
                    onShareScore = { lvl, score, stars, timeSec ->
                        viewModel.shareScore(context, lvl, score, stars, timeSec)
                    },
                    onExitToMenu = {
                        viewModel.club.stopMatch()
                        viewModel.soundManager.pauseEngineLoop()
                        navController.popBackStack(MotoRoutes.MAIN_MENU, inclusive = false)
                    },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 16.dp, end = 16.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = ElevatedCard,
                contentColor = TextPrimary,
                actionColor = CyberCyan,
            )
        }
    }
}

internal fun openShop(context: android.content.Context) {
    fun launch(url: String, storeOnly: Boolean): Boolean {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
        if (storeOnly) intent.setPackage(com.example.BuildConfig.SHOP_ID)
        return try {
            context.startActivity(intent)
            true
        } catch (_: android.content.ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
    if (!launch(com.example.BuildConfig.SHOP_URI + context.packageName, true) &&
        !launch(com.example.BuildConfig.SHOP_WEB + context.packageName, false)
    ) {
        android.widget.Toast.makeText(context, "فروشگاه یا مرورگر در دسترس نیست", android.widget.Toast.LENGTH_SHORT).show()
    }
}
