package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CharacterBundle
import com.example.data.GameCatalog
import com.example.data.PlayerProfileEntity
import com.example.data.WeaponSkin
import com.example.ui.components.BundleCharacterShowcase
import com.example.ui.components.CartoonWeaponPreview
import com.example.ui.components.RarityBadge
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CardSlate
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NightNavy
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VaultScreen(
    profile: PlayerProfileEntity,
    unlockedIds: Set<String>,
    onBack: () -> Unit,
    onEquipBundle: (String) -> Unit,
    onOpenLuckRoyale: () -> Unit,
    onOpenTopUp: () -> Unit,
    onShowGoldHint: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NightNavy, TacticalSlate, NightNavy)))
    ) {
        SubScreenTopBar(
            title = "VAULT • BUNDLES",
            gold = profile.gold,
            diamonds = profile.diamonds,
            onBack = onBack,
            onGoldClick = onShowGoldHint,
            onDiamondClick = onOpenTopUp
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(GameCatalog.bundles, key = { it.id }) { bundle ->
                val isOwned = bundle.id in unlockedIds
                val isEquipped = profile.equippedBundleId == bundle.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isEquipped) ElevatedSlate else CardSlate,
                    border = BorderStroke(
                        width = if (isEquipped) 2.dp else 1.dp,
                        color = if (isEquipped) SquadEmerald else if (isOwned) bundle.rarity.color.copy(alpha = 0.6f) else BorderGlow
                    ),
                    modifier = Modifier.testTag("vault_bundle_${bundle.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RarityBadge(bundle.rarity.label, bundle.rarity.color)
                            Icon(
                                imageVector = if (isOwned) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                contentDescription = if (isOwned) "Unlocked" else "Locked",
                                tint = if (isOwned) SquadEmerald else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        val previewChar = if (bundle.id.contains("spider") || bundle.id.contains("symbiote") || profile.equippedCharacterId == "char_spiderman") {
                            GameCatalog.characterById("char_spiderman")
                        } else {
                            GameCatalog.characterById(profile.equippedCharacterId)
                        }
                        BundleCharacterShowcase(
                            bundle = bundle,
                            character = previewChar,
                            showPedestal = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                        )

                        Text(
                            text = bundle.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = bundle.bonusPerk,
                            style = MaterialTheme.typography.labelSmall,
                            color = DiamondCyan,
                            maxLines = 1
                        )

                        Button(
                            onClick = { if (isOwned) onEquipBundle(bundle.id) else onOpenLuckRoyale() },
                            enabled = !isEquipped,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEquipped) SquadEmerald else if (isOwned) FlameOrange else ElevatedSlate,
                                contentColor = if (isOwned || isEquipped) NightNavy else GoldCoin
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                        ) {
                            Text(
                                text = when {
                                    isEquipped -> "EQUIPPED"
                                    isOwned -> "EQUIP"
                                    else -> "LUCK ROYALE"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoreScreen(
    profile: PlayerProfileEntity,
    unlockedIds: Set<String>,
    onBack: () -> Unit,
    onBuyBundle: (CharacterBundle, Boolean) -> Unit,
    onBuyWeapon: (WeaponSkin, Boolean) -> Unit,
    onEquipBundle: (String) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onOpenTopUp: () -> Unit,
    onShowGoldHint: () -> Unit
) {
    var showWeapons by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NightNavy, TacticalSlate, NightNavy)))
    ) {
        SubScreenTopBar(
            title = "STORE",
            gold = profile.gold,
            diamonds = profile.diamonds,
            onBack = onBack,
            onGoldClick = onShowGoldHint,
            onDiamondClick = onOpenTopUp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StoreTabChip("BUNDLES", !showWeapons, Modifier.weight(1f)) { showWeapons = false }
            StoreTabChip("WEAPON SKINS", showWeapons, Modifier.weight(1f)) { showWeapons = true }
        }

        if (!showWeapons) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(165.dp),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(GameCatalog.bundles.filter { it.shopGoldCost != null || it.shopDiamondCost != null }, key = { it.id }) { bundle ->
                    val isOwned = bundle.id in unlockedIds
                    val isEquipped = profile.equippedBundleId == bundle.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardSlate,
                        border = BorderStroke(1.dp, bundle.rarity.color.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RarityBadge(bundle.rarity.label, bundle.rarity.color)
                            val storePreviewChar = if (bundle.id.contains("spider") || bundle.id.contains("symbiote") || profile.equippedCharacterId == "char_spiderman") {
                                GameCatalog.characterById("char_spiderman")
                            } else {
                                GameCatalog.characterById(profile.equippedCharacterId)
                            }
                            BundleCharacterShowcase(
                                bundle = bundle,
                                character = storePreviewChar,
                                showPedestal = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            )
                            Text(
                                text = bundle.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = bundle.bonusPerk,
                                style = MaterialTheme.typography.labelSmall,
                                color = SquadEmerald
                            )
                            if (isOwned) {
                                Button(
                                    onClick = { onEquipBundle(bundle.id) },
                                    enabled = !isEquipped,
                                    colors = ButtonDefaults.buttonColors(containerColor = SquadEmerald, contentColor = NightNavy),
                                    modifier = Modifier.fillMaxWidth().height(36.dp)
                                ) {
                                    Text(if (isEquipped) "EQUIPPED" else "EQUIP", style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    bundle.shopGoldCost?.let { gCost ->
                                        PriceBuyButton(
                                            cost = gCost,
                                            isDiamond = false,
                                            modifier = Modifier.weight(1f)
                                        ) { onBuyBundle(bundle, false) }
                                    }
                                    bundle.shopDiamondCost?.let { dCost ->
                                        PriceBuyButton(
                                            cost = dCost,
                                            isDiamond = true,
                                            modifier = Modifier.weight(1f)
                                        ) { onBuyBundle(bundle, true) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(165.dp),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(GameCatalog.weapons.filter { it.shopGoldCost != null || it.shopDiamondCost != null }, key = { it.id }) { weapon ->
                    val isOwned = weapon.id in unlockedIds
                    val isEquipped = profile.equippedWeaponId == weapon.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardSlate,
                        border = BorderStroke(1.dp, weapon.rarity.color.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RarityBadge("${weapon.category} • ${weapon.rarity.label}", weapon.rarity.color)
                            CartoonWeaponPreview(
                                weapon = weapon,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NightNavy.copy(alpha = 0.55f))
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                            Text(
                                text = weapon.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "DMG ${weapon.damage * weapon.pelletCount} • MAG ${weapon.magSize}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DiamondCyan
                            )
                            if (isOwned) {
                                Button(
                                    onClick = { onEquipWeapon(weapon.id) },
                                    enabled = !isEquipped,
                                    colors = ButtonDefaults.buttonColors(containerColor = SquadEmerald, contentColor = NightNavy),
                                    modifier = Modifier.fillMaxWidth().height(36.dp)
                                ) {
                                    Text(if (isEquipped) "EQUIPPED" else "EQUIP", style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    weapon.shopGoldCost?.let { gCost ->
                                        PriceBuyButton(gCost, false, Modifier.weight(1f)) { onBuyWeapon(weapon, false) }
                                    }
                                    weapon.shopDiamondCost?.let { dCost ->
                                        PriceBuyButton(dCost, true, Modifier.weight(1f)) { onBuyWeapon(weapon, true) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeaponArmoryScreen(
    profile: PlayerProfileEntity,
    unlockedIds: Set<String>,
    onBack: () -> Unit,
    onEquipWeapon: (String) -> Unit,
    onOpenStore: () -> Unit,
    onOpenTopUp: () -> Unit,
    onShowGoldHint: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NightNavy, TacticalSlate, NightNavy)))
    ) {
        SubScreenTopBar(
            title = "WEAPON ARMORY",
            gold = profile.gold,
            diamonds = profile.diamonds,
            onBack = onBack,
            onGoldClick = onShowGoldHint,
            onDiamondClick = onOpenTopUp
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(170.dp),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(GameCatalog.weapons, key = { it.id }) { weapon ->
                val isOwned = weapon.id in unlockedIds
                val isEquipped = profile.equippedWeaponId == weapon.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isEquipped) ElevatedSlate else CardSlate,
                    border = BorderStroke(
                        width = if (isEquipped) 2.dp else 1.dp,
                        color = if (isEquipped) FlameOrange else weapon.rarity.color.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RarityBadge(weapon.category, weapon.rarity.color)
                            Icon(
                                imageVector = if (isOwned) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isOwned) SquadEmerald else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        CartoonWeaponPreview(
                            weapon = weapon,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NightNavy.copy(alpha = 0.55f))
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                        Text(
                            text = weapon.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = TextPrimary,
                            maxLines = 1
                        )
                        StatMeter("DMG", (weapon.damage * weapon.pelletCount) / 85f, FlameOrange)
                        StatMeter("RANGE", weapon.range / 540f, DiamondCyan)

                        Button(
                            onClick = { if (isOwned) onEquipWeapon(weapon.id) else onOpenStore() },
                            enabled = !isEquipped,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEquipped) SquadEmerald else if (isOwned) FlameOrange else ElevatedSlate,
                                contentColor = if (isOwned || isEquipped) NightNavy else GoldCoin
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                        ) {
                            Text(
                                text = when {
                                    isEquipped -> "EQUIPPED"
                                    isOwned -> "EQUIP"
                                    else -> "UNLOCK IN STORE"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreTabChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) FlameOrange else CardSlate,
        border = BorderStroke(1.dp, if (selected) GoldCoin else BorderGlow),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) NightNavy else TextPrimary,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
        )
    }
}

@Composable
private fun PriceBuyButton(
    cost: Int,
    isDiamond: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isDiamond) DiamondCyan else GoldCoin,
            contentColor = NightNavy
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
        modifier = modifier.height(36.dp)
    ) {
        Icon(
            imageVector = if (isDiamond) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
            contentDescription = null,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text("$cost", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun StatMeter(label: String, fraction: Float, color: androidx.compose.ui.graphics.Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextSecondary,
            modifier = Modifier.width(42.dp)
        )
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0.1f, 1f) },
            color = color,
            trackColor = NightNavy,
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}
