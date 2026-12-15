package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProgress
import com.example.entities.BikeUpgrades
import com.example.entities.MotorcycleCatalog
import com.example.entities.UpgradeCategory
import com.example.ui.components.ArcadeTopBar
import com.example.ui.components.BikePreviewCanvas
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
fun GarageScreen(
    progress: PlayerProgress,
    onSelectOrBuyBike: (String) -> Unit,
    onUpgradeBike: (String, UpgradeCategory) -> Unit,
    onCustomizeColor: (String, Int) -> Unit,
    onBack: () -> Unit,
) {
    var inspectedBikeId by remember(progress.selectedBikeId) { mutableStateOf(progress.selectedBikeId) }
    val bike = MotorcycleCatalog.byId(inspectedBikeId)
    val isUnlocked = bike.id in progress.unlockedBikeIds
    val isSelected = bike.id == progress.selectedBikeId
    val upgrades = progress.bikeUpgrades[bike.id] ?: BikeUpgrades()
    val customColor = progress.bikeCustomColors[bike.id] ?: bike.defaultPrimaryColor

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
                title = "GARAGE",
                coins = progress.coins,
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                // Horizontal Bike Carousel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MotorcycleCatalog.bikes.forEach { item ->
                        val itemUnlocked = item.id in progress.unlockedBikeIds
                        val active = item.id == inspectedBikeId
                        val equipped = item.id == progress.selectedBikeId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) TurboOrange.copy(alpha = 0.22f) else ElevatedCard)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) TurboOrange else CardBorder,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { inspectedBikeId = item.id }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("garage_bike_${item.id}"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!itemUnlocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                } else if (equipped) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = VictoryEmerald,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                }
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Preview & Paint Customization Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(ElevatedCard)
                        .border(1.dp, CardBorder, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bike.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = bike.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(VictoryEmerald.copy(alpha = 0.2f))
                                    .border(1.dp, VictoryEmerald, RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = "EQUIPPED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VictoryEmerald,
                                )
                            }
                        }
                    }

                    BikePreviewCanvas(
                        spec = bike,
                        primaryColor = customColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp),
                    )

                    // Paint customization swatches
                    Text(
                        text = "PAINT FINISH",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MotorcycleCatalog.customPaintColors.forEachIndexed { idx, colorInt ->
                            val selectedPaint = colorInt == customColor
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorInt))
                                    .border(
                                        width = if (selectedPaint) 3.dp else 1.dp,
                                        color = if (selectedPaint) TextPrimary else CardBorder,
                                        shape = CircleShape,
                                    )
                                    .clickable(enabled = isUnlocked) {
                                        onCustomizeColor(bike.id, colorInt)
                                    }
                                    .testTag("paint_swatch_$idx"),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Buy / Equip CTA
                    Button(
                        onClick = { onSelectOrBuyBike(bike.id) },
                        enabled = !isSelected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("bike_action_button"),
                        shape = RoundedCornerShape(14.dp),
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
                                Text("UNLOCK FOR ${bike.price} COINS", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Performance Stats Comparison
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ElevatedCard)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                ) {
                    Text(
                        text = "PERFORMANCE SPECS",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyberCyan,
                    )
                    Spacer(Modifier.height(10.dp))
                    StatBar("Max Speed", bike.baseMaxSpeed, upgrades.engine * 4, TurboOrange)
                    StatBar("Acceleration", bike.baseAcceleration, upgrades.acceleration * 4, CyberCyan)
                    StatBar("Handling & Brakes", bike.baseHandling, upgrades.brakes * 5, VictoryEmerald)
                    StatBar("Stability & Suspension", bike.baseStability, upgrades.suspension * 5, TrophyGold)
                    StatBar("Air Control", bike.baseAirControl, upgrades.airControl * 5, Color(0xFFA855F7))
                }

                Spacer(Modifier.height(14.dp))

                // 5 Upgrade Categories
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ElevatedCard)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "TUNING & UPGRADES",
                        style = MaterialTheme.typography.labelLarge,
                        color = TurboOrange,
                    )
                    UpgradeCategory.entries.forEach { cat ->
                        val lvl = upgrades.levelOf(cat)
                        val maxed = lvl >= BikeUpgrades.MAX_UPGRADE_LEVEL
                        val cost = bike.upgradeCost(cat, lvl)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${cat.displayName} (${cat.shortLabel})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (pip in 1..BikeUpgrades.MAX_UPGRADE_LEVEL) {
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(if (pip <= lvl) CyberCyan else MidnightNavy)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = { onUpgradeBike(bike.id, cat) },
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
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun StatBar(label: String, base: Int, bonus: Int, color: Color) {
    val total = (base + bonus).coerceAtMost(115)
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(
                text = if (bonus > 0) "$base (+$bonus)" else "$base",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = TextPrimary,
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (total / 115f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = MidnightNavy,
        )
    }
}
