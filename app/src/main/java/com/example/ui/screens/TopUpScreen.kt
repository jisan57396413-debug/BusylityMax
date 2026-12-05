package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.PlayerProfileEntity
import com.example.data.TopUpEventReward
import com.example.data.TopUpPackage
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.formatNumber
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BooyahCrimson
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

private enum class TopUpTab(val label: String) {
    DIAMONDS("TOP UP"),
    MEMBERSHIP("MEMBERSHIP"),
    EVENT("TOP-UP EVENT")
}

private val paymentMethods = listOf("Google Play", "bKash", "Nagad", "Card")

@Composable
fun TopUpScreen(
    profile: PlayerProfileEntity,
    unlockedIds: Set<String>,
    isProcessingTopUp: Boolean,
    onBack: () -> Unit,
    onConfirmTopUp: (TopUpPackage, String, () -> Unit) -> Unit,
    onClaimTopUpMilestone: (TopUpEventReward) -> Unit,
    onShowGoldHint: () -> Unit
) {
    var activeTab by remember { mutableStateOf(TopUpTab.DIAMONDS) }
    var pendingPackage by remember { mutableStateOf<TopUpPackage?>(null) }
    var selectedPayment by remember { mutableStateOf(paymentMethods.first()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NightNavy, TacticalSlate, NightNavy)))
    ) {
        SubScreenTopBar(
            title = "DIAMOND TOP-UP CENTER",
            gold = profile.gold,
            diamonds = profile.diamonds,
            onBack = onBack,
            onGoldClick = onShowGoldHint,
            onDiamondClick = {}
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT RAIL: Tabs + Player UID Card + Top-Up Event Progress
            Column(
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TopUpTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) DiamondCyan else CardSlate,
                        border = BorderStroke(
                            1.2.dp,
                            if (selected) Color.White.copy(alpha = 0.7f) else BorderGlow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topup_tab_${tab.name.lowercase()}")
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeTab = tab }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = when (tab) {
                                    TopUpTab.DIAMONDS -> Icons.Filled.Diamond
                                    TopUpTab.MEMBERSHIP -> Icons.Filled.Star
                                    TopUpTab.EVENT -> Icons.Filled.CardGiftcard
                                },
                                contentDescription = tab.label,
                                tint = if (selected) NightNavy else DiamondCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) NightNavy else TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Player UID Verification Card (just like Free Fire Top-Up Center)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedSlate,
                    border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = SquadEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "PLAYER ACCOUNT",
                                style = MaterialTheme.typography.labelSmall,
                                color = SquadEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = profile.nickname,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "UID: 80421955 • SERVER: BD",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Event Top-Up: ${formatNumber(profile.topUpDiamondsTotal)} / 1,000 D",
                            style = MaterialTheme.typography.labelSmall,
                            color = DiamondCyan,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            progress = { (profile.topUpDiamondsTotal / 1000f).coerceIn(0f, 1f) },
                            color = DiamondCyan,
                            trackColor = NightNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // RIGHT PANE: Package Grid / Membership / Top-Up Bonus Event
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedSlate.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, BorderGlow),
                modifier = Modifier
                    .weight(0.70f)
                    .fillMaxHeight()
            ) {
                when (activeTab) {
                    TopUpTab.DIAMONDS -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(168.dp),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(GameCatalog.topUpPackages, key = { it.id }) { pkg ->
                                TopUpPackageCard(
                                    pkg = pkg,
                                    isActiveMember = false,
                                    onSelect = { pendingPackage = pkg }
                                )
                            }
                        }
                    }

                    TopUpTab.MEMBERSHIP -> {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(GameCatalog.memberships, key = { it.id }) { mem ->
                                val isActive = (mem.id == "mem_weekly" && profile.weeklyMemberActive) ||
                                    (mem.id == "mem_monthly" && profile.monthlyMemberActive)
                                TopUpPackageCard(
                                    pkg = mem,
                                    isActiveMember = isActive,
                                    onSelect = { pendingPackage = mem }
                                )
                            }
                        }
                    }

                    TopUpTab.EVENT -> {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = BooyahCrimson.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, BooyahCrimson.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "SPIDER-MAN TOP-UP BONUS EVENT",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MythicGold,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Top up Diamonds to unlock Spider-Man bundles & gun skins free as milestone bonuses!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                            items(GameCatalog.topUpEventRewards, key = { it.id }) { reward ->
                                val markerId = "topup_evt_${reward.id}"
                                val claimed = markerId in unlockedIds
                                val unlockedByProgress = profile.topUpDiamondsTotal >= reward.requiredDiamonds
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CardSlate,
                                    border = BorderStroke(
                                        1.2.dp,
                                        when {
                                            claimed -> SquadEmerald
                                            unlockedByProgress -> MythicGold
                                            else -> BorderGlow
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = reward.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = reward.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DiamondCyan
                                            )
                                        }
                                        Button(
                                            onClick = { onClaimTopUpMilestone(reward) },
                                            enabled = unlockedByProgress && !claimed,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (claimed) ElevatedSlate else MythicGold,
                                                contentColor = if (claimed) SquadEmerald else NightNavy
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    claimed -> "CLAIMED"
                                                    unlockedByProgress -> "CLAIM"
                                                    else -> "TOP UP ${reward.requiredDiamonds}D"
                                                },
                                                style = MaterialTheme.typography.labelLarge
                                            )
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

    val chosenPkg = pendingPackage
    if (chosenPkg != null) {
        AlertDialog(
            onDismissRequest = { if (!isProcessingTopUp) pendingPackage = null },
            containerColor = TacticalSlate,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = DiamondCyan)
                    Text("TOP-UP CHECKOUT", style = MaterialTheme.typography.titleLarge, color = DiamondCyan)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = chosenPkg.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Total: +${formatNumber(chosenPkg.totalDiamonds)} Diamonds • UID 80421955",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DiamondCyan
                                )
                            }
                            Text(
                                text = chosenPkg.priceLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldCoin,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Text(
                        text = "SELECT PAYMENT METHOD",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        paymentMethods.forEach { method ->
                            val isSelected = selectedPayment == method
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) DiamondCyan else CardSlate,
                                border = BorderStroke(1.dp, if (isSelected) Color.White else BorderGlow),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isProcessingTopUp) { selectedPayment = method }
                            ) {
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isSelected) NightNavy else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "In-app demo top-up checkout (no real money charged).",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmTopUp(chosenPkg, selectedPayment) {
                            pendingPackage = null
                        }
                    },
                    enabled = !isProcessingTopUp,
                    colors = ButtonDefaults.buttonColors(containerColor = SquadEmerald, contentColor = NightNavy),
                    modifier = Modifier.testTag("confirm_topup_button")
                ) {
                    if (isProcessingTopUp) {
                        CircularProgressIndicator(
                            color = NightNavy,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PROCESSING...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text("PAY & TOP UP", style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingPackage = null },
                    enabled = !isProcessingTopUp
                ) {
                    Text("CANCEL", color = FlameOrange)
                }
            }
        )
    }
}

@Composable
private fun TopUpPackageCard(
    pkg: TopUpPackage,
    isActiveMember: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSlate,
        border = BorderStroke(
            width = if (pkg.tag != null) 1.5.dp else 1.dp,
            color = if (pkg.isMembership) MythicGold.copy(alpha = 0.75f) else DiamondCyan.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("topup_pkg_${pkg.id}")
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(DiamondCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (pkg.isMembership) Icons.Filled.Star else Icons.Filled.Diamond,
                            contentDescription = null,
                            tint = if (pkg.isMembership) MythicGold else DiamondCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = pkg.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isActiveMember) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Active",
                        tint = SquadEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (pkg.tag != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = FlameOrange.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, FlameOrange)
                    ) {
                        Text(
                            text = pkg.tag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = FlameOrange,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = pkg.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DiamondCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = FlameOrange,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = pkg.priceLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = NightNavy,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp)
                )
            }
        }
    }
}
