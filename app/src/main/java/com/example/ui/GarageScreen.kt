package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProgress
import com.example.entities.BikeUpgrades
import com.example.entities.BodySkinStyle
import com.example.entities.CustomizationCatalog
import com.example.entities.MotorcycleCatalog
import com.example.entities.MotorcycleSpec
import com.example.entities.SpeedEffectStyle
import com.example.entities.SwatchItem
import com.example.entities.TireTrailStyle
import com.example.entities.UpgradeCategory
import com.example.ui.components.ArcadeTopBar
import com.example.ui.components.BikePreviewCanvas
import com.example.ui.components.arcadePressClickable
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
import kotlinx.coroutines.launch

@Composable
fun GarageScreen(
    progress: PlayerProgress,
    onSelectOrBuyBike: (String, () -> Unit) -> Unit,
    onUpgradeBike: (String, UpgradeCategory, () -> Unit) -> Unit,
    onSelectBodyColor: (String, String) -> Unit,
    onSelectSkin: (String, BodySkinStyle) -> Unit,
    onSelectRimColor: (String, String) -> Unit,
    onSelectOutfit: (String, String) -> Unit,
    onSelectHelmet: (String, String) -> Unit,
    onSelectTireTrail: (String, TireTrailStyle) -> Unit,
    onSelectSpeedEffect: (String, SpeedEffectStyle) -> Unit,
    onBack: () -> Unit,
) {
    val bikes = MotorcycleCatalog.bikes
    val initialIndex = remember(progress.selectedBikeId) {
        bikes.indexOfFirst { it.id == progress.selectedBikeId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { bikes.size })
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val bike = bikes[pagerState.currentPage]
    val isUnlocked = bike.id in progress.unlockedBikeIds
    val isSelected = bike.id == progress.selectedBikeId
    val upgrades = progress.bikeUpgrades[bike.id] ?: BikeUpgrades()
    val customization = progress.customizationFor(bike.id)

    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectYawDeg by remember { mutableFloatStateOf(0f) }
    var presetPitchDeg by remember { mutableFloatStateOf(-5f) }
    val pulseScale = remember { Animatable(1f) }

    fun triggerCelebrationBounce() {
        scope.launch {
            pulseScale.snapTo(0.94f)
            pulseScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightNavy, DeepCarbon)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 720.dp)) {
            ArcadeTopBar(
                title = "SUPERBIKE GARAGE",
                coins = progress.coins,
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                // Swipeable HorizontalPager for all 12 motorcycles
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(listOf(ElevatedCard, Color(0xFF0E1830)))
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (isSelected) VictoryEmerald.copy(alpha = 0.65f) else CardBorder,
                            shape = RoundedCornerShape(24.dp),
                        )
                        .padding(14.dp),
                ) {
                    Column {
                        // Top bike info + lock/equipped badge + pagination arrows
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    if (pagerState.currentPage > 0) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                },
                                enabled = pagerState.currentPage > 0,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous bike",
                                    tint = if (pagerState.currentPage > 0) TextPrimary else TextSecondary.copy(alpha = 0.3f),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${bikes.size} • ${bike.categoryBadge}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan,
                                )
                                Text(
                                    text = bike.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = bike.inspiredBy,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (pagerState.currentPage < bikes.lastIndex) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                },
                                enabled = pagerState.currentPage < bikes.lastIndex,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next bike",
                                    tint = if (pagerState.currentPage < bikes.lastIndex) TextPrimary else TextSecondary.copy(alpha = 0.3f),
                                )
                            }
                        }

                        // Pager + Interactive Angle Inspection
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val pageBike = bikes[page]
                            val pageCust = progress.customizationFor(pageBike.id)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp)
                                    .scale(if (page == pagerState.currentPage) pulseScale.value else 1f)
                                    .pointerInput(page) {
                                        detectHorizontalDragGestures { _, dragAmount ->
                                            inspectYawDeg = (inspectYawDeg + dragAmount * 0.32f).coerceIn(-34f, 34f)
                                        }
                                    },
                            ) {
                                BikePreviewCanvas(
                                    spec = pageBike,
                                    customization = pageCust,
                                    inspectYawDeg = inspectYawDeg,
                                    pitchDeg = presetPitchDeg,
                                    animateIdle = true,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                // Status pill
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            when {
                                                pageBike.id == progress.selectedBikeId -> VictoryEmerald.copy(alpha = 0.22f)
                                                pageBike.id in progress.unlockedBikeIds -> CyberCyan.copy(alpha = 0.18f)
                                                else -> MidnightNavy.copy(alpha = 0.8f)
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            when {
                                                pageBike.id == progress.selectedBikeId -> VictoryEmerald
                                                pageBike.id in progress.unlockedBikeIds -> CyberCyan
                                                else -> CardBorder
                                            },
                                            RoundedCornerShape(50),
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = when {
                                                pageBike.id == progress.selectedBikeId -> Icons.Rounded.Check
                                                pageBike.id !in progress.unlockedBikeIds -> Icons.Rounded.Lock
                                                else -> Icons.Rounded.Check
                                            },
                                            contentDescription = null,
                                            tint = when {
                                                pageBike.id == progress.selectedBikeId -> VictoryEmerald
                                                pageBike.id in progress.unlockedBikeIds -> CyberCyan
                                                else -> TextSecondary
                                            },
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = when {
                                                pageBike.id == progress.selectedBikeId -> "SELECTED"
                                                pageBike.id in progress.unlockedBikeIds -> "OWNED"
                                                else -> "${pageBike.price} COINS"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        // Angle inspection controls + dots
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                AnglePill("Side", inspectYawDeg == 0f && presetPitchDeg == -5f) {
                                    inspectYawDeg = 0f
                                    presetPitchDeg = -5f
                                }
                                AnglePill("Wheelie", presetPitchDeg == -18f) {
                                    inspectYawDeg = 14f
                                    presetPitchDeg = -18f
                                }
                                AnglePill("Angle", inspectYawDeg != 0f && presetPitchDeg == -5f) {
                                    inspectYawDeg = 28f
                                    presetPitchDeg = -5f
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                bikes.indices.forEach { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(if (idx == pagerState.currentPage) 9.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx == pagerState.currentPage) TurboOrange else CardBorder
                                            )
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = bike.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )

                        Spacer(Modifier.height(12.dp))

                        // Buy / Select CTA
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSelectOrBuyBike(bike.id) { triggerCelebrationBounce() }
                            },
                            enabled = !isSelected,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("bike_action_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isUnlocked) CyberCyan else TurboOrange,
                                contentColor = if (isUnlocked) MidnightNavy else TextPrimary,
                                disabledContainerColor = VictoryEmerald.copy(alpha = 0.25f),
                                disabledContentColor = VictoryEmerald,
                            ),
                        ) {
                            when {
                                isSelected -> Text("SELECTED FOR RACE", style = MaterialTheme.typography.labelLarge)
                                isUnlocked -> Text("SELECT MOTORCYCLE", style = MaterialTheme.typography.labelLarge)
                                else -> {
                                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("BUY FOR ${bike.price} COINS", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Tabs: Upgrades | Paint & Skins | Rider & FX
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = ElevatedCard,
                    contentColor = TextPrimary,
                    indicator = { tabPositions ->
                        SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = TurboOrange,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("UPGRADES", style = MaterialTheme.typography.labelLarge) },
                        icon = { Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("PAINT & SKINS", style = MaterialTheme.typography.labelLarge) },
                        icon = { Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("RIDER & FX", style = MaterialTheme.typography.labelLarge) },
                        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                }

                Spacer(Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> UpgradesTabContent(
                        bike = bike,
                        upgrades = upgrades,
                        isUnlocked = isUnlocked,
                        onUpgrade = { cat ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onUpgradeBike(bike.id, cat) { triggerCelebrationBounce() }
                        },
                    )
                    1 -> PaintAndSkinsTabContent(
                        bike = bike,
                        progress = progress,
                        isUnlocked = isUnlocked,
                        onSelectBodyColor = { onSelectBodyColor(bike.id, it) },
                        onSelectSkin = { onSelectSkin(bike.id, it) },
                        onSelectRimColor = { onSelectRimColor(bike.id, it) },
                    )
                    2 -> RiderAndFxTabContent(
                        bike = bike,
                        progress = progress,
                        isUnlocked = isUnlocked,
                        onSelectOutfit = { onSelectOutfit(bike.id, it) },
                        onSelectHelmet = { onSelectHelmet(bike.id, it) },
                        onSelectTireTrail = { onSelectTireTrail(bike.id, it) },
                        onSelectSpeedEffect = { onSelectSpeedEffect(bike.id, it) },
                    )
                }

                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun AnglePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) CyberCyan.copy(alpha = 0.24f) else MidnightNavy)
            .border(1.dp, if (selected) CyberCyan else CardBorder, RoundedCornerShape(50))
            .arcadePressClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) CyberCyan else TextSecondary,
        )
    }
}

@Composable
private fun UpgradesTabContent(
    bike: MotorcycleSpec,
    upgrades: BikeUpgrades,
    isUnlocked: Boolean,
    onUpgrade: (UpgradeCategory) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ElevatedCard)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!isUnlocked) {
            Text(
                text = "Unlock this motorcycle to tune & upgrade its performance.",
                style = MaterialTheme.typography.bodyMedium,
                color = TrophyGold,
            )
        }
        UpgradeCategory.entries.forEach { cat ->
            val lvl = upgrades.levelOf(cat)
            val maxed = lvl >= BikeUpgrades.MAX_UPGRADE_LEVEL
            val curVal = bike.ratingWithUpgrades(cat, upgrades)
            val gain = bike.ratingGainPerUpgrade(cat)
            val nextVal = (curVal + gain).coerceAtMost(120)
            val cost = bike.upgradeCost(cat, lvl)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MidnightNavy)
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${cat.displayName} • ${cat.shortLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        // Before -> After performance difference
                        Text(
                            text = if (maxed) {
                                "Stat: $curVal (MAXED)"
                            } else {
                                "Before: $curVal  →  After: $nextVal (+$gain)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (maxed) VictoryEmerald else CyberCyan,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onUpgrade(cat) },
                        enabled = isUnlocked && !maxed,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TrophyGold,
                            contentColor = MidnightNavy,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("upgrade_${cat.name.lowercase()}"),
                    ) {
                        if (maxed) {
                            Text("MAX", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "$cost",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (curVal / 120f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = TurboOrange,
                    trackColor = ElevatedCard,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (pip in 1..BikeUpgrades.MAX_UPGRADE_LEVEL) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (pip <= lvl) CyberCyan else ElevatedCard)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaintAndSkinsTabContent(
    bike: MotorcycleSpec,
    progress: PlayerProgress,
    isUnlocked: Boolean,
    onSelectBodyColor: (String) -> Unit,
    onSelectSkin: (BodySkinStyle) -> Unit,
    onSelectRimColor: (String) -> Unit,
) {
    val cust = progress.customizationFor(bike.id)
    val currentBodyColor = cust.bodyColor ?: bike.defaultPrimaryColor

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ElevatedCard)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SwatchSelectorSection(
            title = "BODY PAINT COLOR",
            items = CustomizationCatalog.bodyColors,
            unlockedIds = progress.unlockedCustomItems,
            isSelected = { it.colorInt == currentBodyColor },
            enabled = isUnlocked,
            onClick = { onSelectBodyColor(it.id) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("BODY DESIGN & SKIN", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BodySkinStyle.entries.forEach { skin ->
                    val owned = skin.price == 0 || "skin_${skin.id}" in progress.unlockedCustomItems
                    val selected = cust.skinId == skin.id
                    FilterChip(
                        selected = selected,
                        onClick = { if (isUnlocked) onSelectSkin(skin) },
                        label = {
                            Text(if (owned) skin.displayName else "${skin.displayName} (${skin.price})")
                        },
                        leadingIcon = if (!owned) {
                            { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TurboOrange,
                            selectedLabelColor = TextPrimary,
                        ),
                    )
                }
            }
        }

        SwatchSelectorSection(
            title = "WHEEL RIM FINISH",
            items = CustomizationCatalog.rimColors,
            unlockedIds = progress.unlockedCustomItems,
            isSelected = { it.id == cust.rimColorId },
            enabled = isUnlocked,
            onClick = { onSelectRimColor(it.id) },
        )
    }
}

@Composable
private fun RiderAndFxTabContent(
    bike: MotorcycleSpec,
    progress: PlayerProgress,
    isUnlocked: Boolean,
    onSelectOutfit: (String) -> Unit,
    onSelectHelmet: (String) -> Unit,
    onSelectTireTrail: (TireTrailStyle) -> Unit,
    onSelectSpeedEffect: (SpeedEffectStyle) -> Unit,
) {
    val cust = progress.customizationFor(bike.id)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ElevatedCard)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SwatchSelectorSection(
            title = "RIDER SUIT & OUTFIT",
            items = CustomizationCatalog.riderOutfits,
            unlockedIds = progress.unlockedCustomItems,
            isSelected = { it.id == cust.outfitId },
            enabled = isUnlocked,
            onClick = { onSelectOutfit(it.id) },
        )

        SwatchSelectorSection(
            title = "RACING HELMET",
            items = CustomizationCatalog.helmets,
            unlockedIds = progress.unlockedCustomItems,
            isSelected = { it.id == cust.helmetId },
            enabled = isUnlocked,
            onClick = { onSelectHelmet(it.id) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TIRE TRAIL EFFECT", style = MaterialTheme.typography.labelLarge, color = TrophyGold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TireTrailStyle.entries.forEach { trail ->
                    val owned = trail.price == 0 || "trail_${trail.id}" in progress.unlockedCustomItems
                    val selected = cust.tireTrailId == trail.id
                    FilterChip(
                        selected = selected,
                        onClick = { if (isUnlocked) onSelectTireTrail(trail) },
                        label = {
                            Text(if (owned) trail.displayName else "${trail.displayName} (${trail.price})")
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(trail.colorHex))
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(trail.colorHex),
                            selectedLabelColor = MidnightNavy,
                        ),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TURBO & SPEED EFFECT", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpeedEffectStyle.entries.forEach { fx ->
                    val owned = fx.price == 0 || "speed_${fx.id}" in progress.unlockedCustomItems
                    val selected = cust.speedEffectId == fx.id
                    FilterChip(
                        selected = selected,
                        onClick = { if (isUnlocked) onSelectSpeedEffect(fx) },
                        label = {
                            Text(if (owned) fx.displayName else "${fx.displayName} (${fx.price})")
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(fx.colorHex))
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(fx.colorHex),
                            selectedLabelColor = MidnightNavy,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SwatchSelectorSection(
    title: String,
    items: List<SwatchItem>,
    unlockedIds: Set<String>,
    isSelected: (SwatchItem) -> Boolean,
    enabled: Boolean,
    onClick: (SwatchItem) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = CyberCyan)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items.forEach { item ->
                val owned = item.price == 0 || item.id in unlockedIds
                val selected = isSelected(item)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) TurboOrange.copy(alpha = 0.2f) else MidnightNavy)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) TurboOrange else CardBorder,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .arcadePressClickable(enabled = enabled) { onClick(item) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(item.colorInt))
                            .border(2.dp, Color(item.secondaryColorInt), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!owned) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = if (owned) (if (selected) "Active" else "Owned") else "${item.price}c",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (owned) VictoryEmerald else TrophyGold,
                    )
                }
            }
        }
    }
}
