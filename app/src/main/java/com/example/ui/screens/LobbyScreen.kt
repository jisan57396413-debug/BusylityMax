package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.GameModeType
import com.example.data.MatchHistoryEntity
import com.example.data.MissionProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.engine3d.Lobby3DStage
import com.example.ui.components.CartoonWeaponPreview
import com.example.ui.components.CurrencyBar
import com.example.ui.components.RarityBadge
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BooyahCrimson
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CardSlate
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EpicPurple
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MythicGold
import com.example.ui.theme.NightNavy
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LobbyScreen(
    profile: PlayerProfileEntity,
    unlockedIds: Set<String>,
    matchHistory: List<MatchHistoryEntity>,
    missions: List<MissionProgressEntity>,
    onStartMatch: (GameModeType) -> Unit,
    onSelectMode: (GameModeType) -> Unit,
    onCycleSquad: () -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenLuckRoyale: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenWeapons: () -> Unit,
    onEquipCharacter: (String) -> Unit,
    onClaimDaily: () -> Unit,
    onOpenTopUp: () -> Unit,
    onClaimMission: (String) -> Unit,
    onUpdateNickname: (String) -> Unit,
    onToggleSound: () -> Unit,
    onSignOut: () -> Unit
) {
    val selectedMode = remember(profile.selectedMode) {
        GameModeType.entries.firstOrNull { it.name == profile.selectedMode } ?: GameModeType.BR_RANKED
    }
    val equippedCharacter = remember(profile.equippedCharacterId) {
        GameCatalog.characterById(profile.equippedCharacterId)
    }
    val equippedBundle = remember(profile.equippedBundleId) {
        GameCatalog.bundleById(profile.equippedBundleId)
    }
    val equippedWeapon = remember(profile.equippedWeaponId) {
        GameCatalog.weaponById(profile.equippedWeaponId)
    }
    val rankTier = remember(profile.brRankPoints) {
        GameCatalog.rankForPoints(profile.brRankPoints)
    }

    var showModeSheet by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showMissionsDialog by remember { mutableStateOf(false) }
    var showGoldInfoDialog by remember { mutableStateOf(false) }
    var showBrMatchmakingQueue by remember { mutableStateOf(false) }
    var queueSeconds by remember { mutableIntStateOf(0) }
    var emoteBounce by remember { mutableStateOf(false) }
    var emoteTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(emoteBounce) {
        if (emoteBounce) {
            delay(1250L)
            emoteBounce = false
        }
    }

    LaunchedEffect(showBrMatchmakingQueue) {
        if (showBrMatchmakingQueue) {
            queueSeconds = 0
            while (showBrMatchmakingQueue) {
                delay(1000L)
                queueSeconds++
            }
        }
    }

    val readyMissionsCount = missions.count { !it.claimed && it.progress >= it.target }
    val todayEpoch = System.currentTimeMillis() / 86_400_000L
    val dailyAvailable = profile.lastDailyClaimDay < todayEpoch

    val startPulseState = rememberInfiniteTransition(label = "start_btn").animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // FULL-SCREEN INTERACTIVE 3D LOBBY STAGE (Drag horizontally to rotate 360°)
        Lobby3DStage(
            character = equippedCharacter,
            bundle = equippedBundle,
            weapon = equippedWeapon,
            emoteTrigger = emoteTrigger,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle Top & Bottom Gradient Vignettes for Crisp HUD Readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(NightNavy.copy(alpha = 0.72f), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, NightNavy.copy(alpha = 0.78f))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. LANDSCAPE TOP BAR (Left: Profile • Center: BUSYLITY MAX X Spider-Man • Right: Currencies & Audio)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TacticalSlate.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, rankTier.color.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .testTag("profile_button")
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showProfileDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(FlameOrange, rankTier.color))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Lv${profile.level}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = NightNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                text = profile.nickname,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "${rankTier.name} • ${profile.brRankPoints} RP",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = rankTier.color
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NightNavy.copy(alpha = 0.78f),
                        border = BorderStroke(1.2.dp, BooyahCrimson.copy(alpha = 0.75f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "BUSYLITY MAX ",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BlazeAmber,
                                    maxLines = 1
                                )
                                Text(
                                    text = "X ",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BooyahCrimson,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Spider-Man",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "BERMUDA • ${equippedCharacter.name} (${equippedCharacter.skillName})",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = DiamondCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyBar(
                        gold = profile.gold,
                        diamonds = profile.diamonds,
                        onGoldClick = { showGoldInfoDialog = true },
                        onDiamondClick = onOpenTopUp
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (dailyAvailable) FlameOrange else TacticalSlate.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, if (dailyAvailable) GoldCoin else BorderGlow),
                        modifier = Modifier
                            .testTag("daily_reward_button")
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onClaimDaily)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = "Daily Reward",
                                tint = if (dailyAvailable) NightNavy else GoldCoin,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (dailyAvailable) "CLAIM!" else "DAILY",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (dailyAvailable) NightNavy else TextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(TacticalSlate.copy(alpha = 0.85f))
                    ) {
                        Icon(
                            imageVector = if (profile.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = "Sound toggle",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 2. MIDDLE LANDSCAPE AREA: Left 2x3 Navigation Grid + Open Center 3D Character + Right Weapon/Emote Rail
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Left 2-Column Navigation Grid (fits cleanly in Landscape!)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LobbySideTile(
                            title = "LUCK\nROYALE",
                            icon = Icons.Filled.Casino,
                            accent = MythicGold,
                            highlight = true,
                            testTag = "nav_luck_royale",
                            onClick = onOpenLuckRoyale
                        )
                        LobbySideTile(
                            title = "CHARAC-\nTERS",
                            icon = Icons.Filled.Person,
                            accent = SquadEmerald,
                            testTag = "nav_characters",
                            onClick = onOpenCharacters
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LobbySideTile(
                            title = "STORE",
                            icon = Icons.Filled.ShoppingBag,
                            accent = DiamondCyan,
                            testTag = "nav_store",
                            onClick = onOpenStore
                        )
                        LobbySideTile(
                            title = "VAULT",
                            icon = Icons.Filled.Checkroom,
                            accent = EpicPurple,
                            testTag = "nav_vault",
                            onClick = onOpenVault
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LobbySideTile(
                            title = "WEAPON",
                            icon = Icons.Filled.SportsEsports,
                            accent = FlameOrange,
                            testTag = "nav_weapon",
                            onClick = onOpenWeapons
                        )
                        LobbySideTile(
                            title = "QUESTS",
                            icon = Icons.Filled.TaskAlt,
                            accent = GoldCoin,
                            badgeCount = readyMissionsCount,
                            testTag = "nav_missions",
                            onClick = { showMissionsDialog = true }
                        )
                    }
                }

                // Bottom-Center Character Tag + 360° Rotate Hint
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    AnimatedVisibility(
                        visible = emoteBounce,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Text(
                            text = "★ READY FOR BOOYAH! ★",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldCoin
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TacticalSlate.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, equippedCharacter.accentColor.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenCharacters)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = "360 Rotate", tint = DiamondCyan, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${equippedCharacter.name} • ${equippedBundle.name}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(13.dp))
                        }
                    }
                }

                // Right Floating Cards: Equipped Gun + 3D Emote + CS Rank
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TacticalSlate.copy(alpha = 0.90f),
                        border = BorderStroke(1.5.dp, equippedWeapon.rarity.color.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .width(152.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenWeapons)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CartoonWeaponPreview(
                                weapon = equippedWeapon,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            )
                            Text(
                                text = equippedWeapon.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = equippedWeapon.rarity.color,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TacticalSlate.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MilitaryTech,
                                    contentDescription = "CS Rank",
                                    tint = DiamondCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "CS ★${profile.csRankStars}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = ElevatedSlate.copy(alpha = 0.92f),
                            border = BorderStroke(1.5.dp, GoldCoin.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable {
                                    emoteBounce = true
                                    emoteTrigger++
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "3D Lobby Emote",
                                    tint = GoldCoin,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. LANDSCAPE BOTTOM BAR: Quick Character Switcher + Squad + Mode Selector + START
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick Character Switcher Strip on Bottom-Left
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(GameCatalog.characters, key = { it.id }) { char ->
                        val owned = char.id in unlockedIds
                        val selected = char.id == profile.equippedCharacterId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) char.accentColor.copy(alpha = 0.25f) else TacticalSlate.copy(alpha = 0.86f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) char.accentColor else if (owned) BorderGlow else BorderGlow.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (owned) onEquipCharacter(char.id) else onOpenCharacters()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (owned) char.accentColor else TextSecondary)
                                )
                                Text(
                                    text = char.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) char.accentColor else if (owned) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }

                // Squad Selector
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TacticalSlate.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BorderGlow),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCycleSquad)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = "Squad size",
                            tint = DiamondCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (selectedMode == GameModeType.CS_RANKED) "4v4" else profile.selectedSquadSize,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextPrimary
                        )
                    }
                }

                // Mode Selector
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardSlate.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, BlazeAmber.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .width(196.dp)
                        .height(48.dp)
                        .testTag("mode_selector_button")
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showModeSheet = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedMode.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                color = GoldCoin,
                                maxLines = 1
                            )
                            Text(
                                text = if (selectedMode == GameModeType.BR_RANKED) {
                                    if (profile.level < 20) "Lv${profile.level} NPC Lobby (Lv20 Live)"
                                    else "Lv${profile.level} Live Queue / NPC"
                                } else {
                                    "${selectedMode.mapName} • 3D"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = "Choose Game Mode",
                            tint = GoldCoin
                        )
                    }
                }

                // Giant Glowing START Button
                Button(
                    onClick = {
                        if (selectedMode == GameModeType.BR_RANKED && profile.level >= 20) {
                            showBrMatchmakingQueue = true
                        } else {
                            onStartMatch(selectedMode)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FlameOrange,
                        contentColor = NightNavy
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .graphicsLayer {
                            val s = startPulseState.value
                            scaleX = s
                            scaleY = s
                        }
                        .testTag("start_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "START",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showModeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            containerColor = TacticalSlate,
            contentWindowInsets = { WindowInsets(0) }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = "SELECT 3D GAME MODE",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldCoin
                    )
                }
                items(GameModeType.entries) { mode ->
                    val isSelected = mode == selectedMode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) ElevatedSlate else CardSlate,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) FlameOrange else BorderGlow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mode_option_${mode.name}")
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectMode(mode)
                                showModeSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) BlazeAmber else TextPrimary
                                    )
                                    RarityBadge(mode.badge, if (mode == GameModeType.CS_RANKED) DiamondCyan else FlameOrange)
                                }
                                Text(
                                    text = "${mode.subtitle} • Map: ${mode.mapName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = mode.rewardHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldCoin
                                )
                                if (isSelected) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SquadEmerald
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }

    if (showProfileDialog) {
        var nameDraft by remember(profile.nickname) { mutableStateOf(profile.nickname) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = TacticalSlate,
            title = {
                Text("SURVIVOR PROFILE", style = MaterialTheme.typography.titleLarge, color = GoldCoin)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isGoogle = profile.authProvider == "GOOGLE"
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isGoogle) SquadEmerald.copy(alpha = 0.7f) else BorderGlow
                        )
                    ) {
                        Text(
                            text = if (isGoogle && profile.accountEmail.isNotBlank()) {
                                "GOOGLE SYNCED • ${profile.accountEmail}"
                            } else {
                                "GUEST MODE • Saved locally on device"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isGoogle) SquadEmerald else TextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Nickname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatChip("BOOYAHS", "${profile.totalBooyahs}", GoldCoin)
                        StatChip("KILLS", "${profile.totalKills}", BooyahCrimson)
                        StatChip("MATCHES", "${profile.totalMatches}", DiamondCyan)
                    }
                    if (matchHistory.isEmpty()) {
                        Text(
                            text = "No matches yet. Tap START to drop into 3D Bermuda!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(105.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(matchHistory.take(5)) { entry ->
                                Surface(color = CardSlate, shape = RoundedCornerShape(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (entry.placement == 1) "${entry.mode} • BOOYAH!" else "${entry.mode} • #${entry.placement}/${entry.totalTeams}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (entry.placement == 1) GoldCoin else TextPrimary
                                        )
                                        Text(
                                            text = "Kills: ${entry.kills} • +${entry.goldEarned}G",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldCoin
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateNickname(nameDraft)
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy)
                ) {
                    Text("SAVE")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            showProfileDialog = false
                            onSignOut()
                        },
                        modifier = Modifier.testTag("profile_logout_button")
                    ) {
                        Text("LOG OUT", color = BooyahCrimson)
                    }
                    TextButton(onClick = { showProfileDialog = false }) {
                        Text("CLOSE", color = TextSecondary)
                    }
                }
            }
        )
    }

    if (showMissionsDialog) {
        AlertDialog(
            onDismissRequest = { showMissionsDialog = false },
            containerColor = TacticalSlate,
            title = {
                Text("DAILY QUESTS & REWARDS", style = MaterialTheme.typography.titleLarge, color = SquadEmerald)
            },
            text = {
                LazyColumn(
                    modifier = Modifier.height(190.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GameCatalog.missions) { def ->
                        val state = missions.firstOrNull { it.missionId == def.id }
                        val progress = state?.progress ?: 0
                        val claimed = state?.claimed ?: false
                        val ready = !claimed && progress >= def.target
                        Surface(
                            color = CardSlate,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (ready) SquadEmerald else BorderGlow)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = def.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$progress/${def.target}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DiamondCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { (progress.toFloat() / def.target.toFloat()).coerceIn(0f, 1f) },
                                    color = SquadEmerald,
                                    trackColor = NightNavy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (def.rewardDiamonds > 0) "+${def.rewardGold}G  +${def.rewardDiamonds}D" else "+${def.rewardGold} GOLD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldCoin
                                    )
                                    Button(
                                        onClick = { onClaimMission(def.id) },
                                        enabled = ready,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SquadEmerald,
                                            contentColor = NightNavy
                                        ),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(
                                            text = if (claimed) "CLAIMED" else if (ready) "CLAIM" else "LOCKED",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMissionsDialog = false }) {
                    Text("CLOSE", color = FlameOrange)
                }
            }
        )
    }

    if (showGoldInfoDialog) {
        AlertDialog(
            onDismissRequest = { showGoldInfoDialog = false },
            containerColor = TacticalSlate,
            title = {
                Text("GOLD COINS", style = MaterialTheme.typography.titleLarge, color = GoldCoin)
            },
            text = {
                Text(
                    text = "Earn Gold by playing 3D BR Ranked, CS Ranked, Lone Wolf, Training, Missions & Daily Check-In! Spend Gold in Gold Royale, Store & Character recruitment. For Diamonds, tap the Diamond (+) Top-Up button.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showGoldInfoDialog = false
                    onOpenTopUp()
                }) {
                    Text("TOP UP DIAMONDS", color = DiamondCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoldInfoDialog = false }) {
                    Text("CLOSE", color = GoldCoin)
                }
            }
        )
    }

    if (showBrMatchmakingQueue) {
        val mm = queueSeconds / 60
        val ss = queueSeconds % 60
        AlertDialog(
            onDismissRequest = { showBrMatchmakingQueue = false },
            containerColor = TacticalSlate,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = DiamondCyan,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "BR RANKED QUEUE • Lv${profile.level}",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldCoin
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Searching for real players (1/25 online in queue) • ${String.format("%02d:%02d", mm, ss)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DiamondCyan
                    )
                    Text(
                        text = "Since Level 20+ unlocks real-player matchmaking, the lobby waits until real players connect. Cross-device online play requires a cloud server (currently offline), so you can keep waiting or drop into Bermuda now with 24 NPC bots.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBrMatchmakingQueue = false
                        onStartMatch(GameModeType.BR_RANKED)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy)
                ) {
                    Text("FILL WITH NPC & START", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBrMatchmakingQueue = false }) {
                    Text("CANCEL", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LobbySideTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    highlight: Boolean = false,
    badgeCount: Int = 0,
    testTag: String,
    onClick: () -> Unit
) {
    Box {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (highlight) accent.copy(alpha = 0.24f) else TacticalSlate.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, accent.copy(alpha = if (highlight) 0.9f else 0.45f)),
            modifier = Modifier
                .size(width = 66.dp, height = 50.dp)
                .testTag(testTag)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title.replace("\n", " "),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(BooyahCrimson),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$badgeCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
