package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.PlayerProfileEntity
import com.example.data.RoyaleTab
import com.example.data.SpinOutcome
import com.example.ui.components.BundleCharacterShowcase
import com.example.ui.components.CartoonWeaponPreview
import com.example.ui.components.RarityBadge
import com.example.ui.components.RealisticCharacterCanvas
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CardSlate
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MythicGold
import com.example.ui.theme.NightNavy
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LuckRoyaleScreen(
    profile: PlayerProfileEntity,
    unlockedIds: Set<String>,
    isSpinning: Boolean,
    spinOutcome: SpinOutcome?,
    onBack: () -> Unit,
    onSpin: (RoyaleTab, Int) -> Unit,
    onEquipBundle: (String) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onEquipCharacter: (String) -> Unit,
    onDismissOutcome: () -> Unit,
    onOpenTopUp: () -> Unit,
    onShowGoldHint: () -> Unit
) {
    var activeTab by remember { mutableStateOf(RoyaleTab.DIAMOND_ROYALE) }
    val pool = remember(activeTab) { GameCatalog.poolForTab(activeTab) }
    val grandPrizes = remember(pool) {
        pool.filter { it.bundleId != null || it.weaponId != null || it.characterId != null }
    }
    var previewIndex by remember(activeTab) { mutableStateOf(0) }
    val featuredPrize = grandPrizes.getOrElse(previewIndex) { pool.first() }

    val spinRot by rememberInfiniteTransition(label = "royale_spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpinning) 380 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NightNavy, TacticalSlate, NightNavy)
                )
            )
    ) {
        SubScreenTopBar(
            title = "LUCK ROYALE",
            gold = profile.gold,
            diamonds = profile.diamonds,
            onBack = onBack,
            onGoldClick = onShowGoldHint,
            onDiamondClick = onOpenTopUp
        )

        // 2-Column Landscape Layout
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT PANE: Tabs + Spinning Showcase
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoyaleTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) tab.accent.copy(alpha = 0.22f) else CardSlate,
                            border = BorderStroke(1.5.dp, if (selected) tab.accent else BorderGlow),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("royale_tab_${tab.name}")
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { activeTab = tab }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tab.title.replace(" ROYALE", ""),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = if (selected) tab.accent else TextPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (tab.usesDiamonds) "${tab.singleCost} Dia" else "${tab.singleCost} Gold",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .rotate(spinRot)
                            .border(
                                width = 3.dp,
                                brush = Brush.sweepGradient(
                                    listOf(activeTab.accent, MythicGold, activeTab.accent.copy(alpha = 0.2f), activeTab.accent)
                                ),
                                shape = CircleShape
                            )
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        RarityBadge(featuredPrize.rarity.label, featuredPrize.rarity.color)
                        Spacer(modifier = Modifier.height(4.dp))
                        when {
                            featuredPrize.bundleId != null -> {
                                val bundle = GameCatalog.bundleById(featuredPrize.bundleId)
                                val royaleChar = if (bundle.id.contains("spider") || bundle.id.contains("symbiote") || profile.equippedCharacterId == "char_spiderman") {
                                    GameCatalog.characterById("char_spiderman")
                                } else {
                                    GameCatalog.characterById(profile.equippedCharacterId)
                                }
                                BundleCharacterShowcase(
                                    bundle = bundle,
                                    character = royaleChar,
                                    showPedestal = false,
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(140.dp)
                                )
                                Text(text = bundle.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                                Text(text = bundle.bonusPerk, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SquadEmerald)
                            }
                            featuredPrize.characterId != null -> {
                                val char = GameCatalog.characterById(featuredPrize.characterId)
                                RealisticCharacterCanvas(
                                    character = char,
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(140.dp)
                                )
                                Text(text = "${char.name} • ${char.codename}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                                Text(text = char.skillName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GoldCoin)
                            }
                            featuredPrize.weaponId != null -> {
                                val weapon = GameCatalog.weaponById(featuredPrize.weaponId)
                                Surface(
                                    color = NightNavy.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(2.dp, weapon.rarity.color),
                                    modifier = Modifier
                                        .width(214.dp)
                                        .height(112.dp)
                                ) {
                                    CartoonWeaponPreview(
                                        weapon = weapon,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = weapon.name, style = MaterialTheme.typography.titleMedium, color = weapon.rarity.color, maxLines = 1)
                                Text(
                                    text = "DMG ${weapon.damage * weapon.pelletCount} • MAG ${weapon.magSize}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = DiamondCyan
                                )
                            }
                        }
                    }
                }
            }

            // RIGHT PANE: Luck Meter + Prize Pool Grid + Spin Action Buttons
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = CardSlate,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, activeTab.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "LUCK METER (100 = GUARANTEED BUNDLE/CHAR)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextSecondary
                            )
                            Text(
                                text = "${profile.luckPoints}/100",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeTab.accent
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { profile.luckPoints / 100f },
                            color = activeTab.accent,
                            trackColor = NightNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(112.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(pool) { prize ->
                        val targetId = prize.bundleId ?: prize.weaponId ?: prize.characterId
                        val owned = targetId != null && targetId in unlockedIds
                        val grandIdx = grandPrizes.indexOf(prize)
                        val isPreviewed = grandIdx >= 0 && grandIdx == previewIndex
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPreviewed) ElevatedSlate else CardSlate,
                            border = BorderStroke(
                                width = if (isPreviewed) 2.dp else 1.dp,
                                color = if (isPreviewed) prize.rarity.color else BorderGlow
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (grandIdx >= 0) previewIndex = grandIdx
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RarityBadge(prize.rarity.label, prize.rarity.color)
                                    if (owned) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Owned",
                                            tint = SquadEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = prize.title,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpinActionButton(
                        label = if (isSpinning) "SPINNING..." else "1 SPIN",
                        cost = activeTab.singleCost,
                        usesDiamonds = activeTab.usesDiamonds,
                        containerColor = ElevatedSlate,
                        accentColor = activeTab.accent,
                        enabled = !isSpinning,
                        testTag = "spin_1x_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSpin(activeTab, 1) }
                    )
                    SpinActionButton(
                        label = if (isSpinning) "SPINNING..." else "10+1 SPINS",
                        cost = activeTab.tenCost,
                        usesDiamonds = activeTab.usesDiamonds,
                        containerColor = activeTab.accent,
                        accentColor = NightNavy,
                        enabled = !isSpinning,
                        testTag = "spin_10x_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSpin(activeTab, 10) }
                    )
                }
            }
        }
    }

    if (spinOutcome != null) {
        val topPrize = spinOutcome.prizes.sortedByDescending { it.rarity.ordinal }.first()
        AlertDialog(
            onDismissRequest = onDismissOutcome,
            containerColor = TacticalSlate,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MythicGold)
                    Text(
                        text = if (spinOutcome.prizes.size > 1) "10X ROYALE REWARDS!" else "CONGRATULATIONS!",
                        style = MaterialTheme.typography.titleLarge,
                        color = MythicGold
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    spinOutcome.prizes.take(4).forEach { prize ->
                        val isNew = (prize.bundleId ?: prize.weaponId ?: prize.characterId) in spinOutcome.newlyUnlockedIds
                        Surface(
                            color = CardSlate,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, prize.rarity.color.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prize.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                        color = prize.rarity.color
                                    )
                                    Text(
                                        text = if (isNew) "NEW UNLOCK!" else prize.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isNew) SquadEmerald else TextSecondary
                                    )
                                }
                                RarityBadge(prize.rarity.label, prize.rarity.color)
                            }
                        }
                    }
                    if (spinOutcome.duplicateGoldConverted > 0) {
                        Text(
                            text = "Duplicates -> +${spinOutcome.duplicateGoldConverted} Gold!",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCoin,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            confirmButton = {
                val equipBundleId = topPrize.bundleId?.takeIf { it in unlockedIds || it in spinOutcome.newlyUnlockedIds }
                val equipCharId = topPrize.characterId?.takeIf { it in unlockedIds || it in spinOutcome.newlyUnlockedIds }
                val equipWeaponId = topPrize.weaponId?.takeIf { it in unlockedIds || it in spinOutcome.newlyUnlockedIds }
                when {
                    equipBundleId != null -> Button(
                        onClick = { onEquipBundle(equipBundleId); onDismissOutcome() },
                        colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy)
                    ) { Text("EQUIP BUNDLE") }
                    equipCharId != null -> Button(
                        onClick = { onEquipCharacter(equipCharId); onDismissOutcome() },
                        colors = ButtonDefaults.buttonColors(containerColor = SquadEmerald, contentColor = NightNavy)
                    ) { Text("EQUIP CHARACTER") }
                    equipWeaponId != null -> Button(
                        onClick = { onEquipWeapon(equipWeaponId); onDismissOutcome() },
                        colors = ButtonDefaults.buttonColors(containerColor = DiamondCyan, contentColor = NightNavy)
                    ) { Text("EQUIP WEAPON") }
                    else -> Button(
                        onClick = onDismissOutcome,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = NightNavy)
                    ) { Text("COLLECT") }
                }
            },
            dismissButton = {
                if (topPrize.bundleId != null || topPrize.weaponId != null || topPrize.characterId != null) {
                    TextButton(onClick = onDismissOutcome) {
                        Text("OK", color = TextSecondary)
                    }
                }
            }
        )
    }
}

@Composable
private fun SpinActionButton(
    label: String,
    cost: Int,
    usesDiamonds: Boolean,
    containerColor: androidx.compose.ui.graphics.Color,
    accentColor: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = accentColor
        ),
        border = BorderStroke(1.5.dp, if (containerColor == ElevatedSlate) accentColor else GoldCoin),
        contentPadding = PaddingValues(vertical = 6.dp),
        modifier = modifier
            .height(50.dp)
            .testTag(testTag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (usesDiamonds) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
                    contentDescription = null,
                    tint = if (usesDiamonds) DiamondCyan else GoldCoin,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "$cost",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (containerColor == ElevatedSlate) TextPrimary else NightNavy
                )
            }
        }
    }
}
