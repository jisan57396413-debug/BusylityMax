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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.GameModeType
import com.example.data.MatchHistoryEntity
import com.example.data.MissionProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.ui.components.BundleCharacterShowcase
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
    onExchangeGold: () -> Unit,
    onClaimMission: (String) -> Unit,
    onUpdateNickname: (String) -> Unit,
    onToggleSound: () -> Unit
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
    var showExchangeDialog by remember { mutableStateOf(false) }
    var emoteBounce by remember { mutableStateOf(false) }

    LaunchedEffect(emoteBounce) {
        if (emoteBounce) {
            delay(500L)
            emoteBounce = false
        }
    }

    val readyMissionsCount = missions.count { !it.claimed && it.progress >= it.target }
    val todayEpoch = System.currentTimeMillis() / 86_400_000L
    val dailyAvailable = profile.lastDailyClaimDay < todayEpoch

    val startPulse by rememberInfiniteTransition(label = "start_btn").animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-Screen Realistic Military Helipad Lobby Backdrop
        Image(
            painter = painterResource(id = R.drawable.img_realistic_lobby_1796372337227),
            contentDescription = "Busylity Max Tactical Lobby",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to NightNavy.copy(alpha = 0.72f),
                        0.30f to NightNavy.copy(alpha = 0.14f),
                        0.72f to NightNavy.copy(alpha = 0.25f),
                        1f to NightNavy.copy(alpha = 0.90f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            // 1. TOP HUD BAR
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TacticalSlate.copy(alpha = 0.90f),
                    border = BorderStroke(1.5.dp, rankTier.color.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .testTag("profile_button")
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showProfileDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(FlameOrange, rankTier.color))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Lv${profile.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NightNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                text = profile.nickname,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "${rankTier.name} • ${profile.brRankPoints} RP",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = rankTier.color
                            )
                        }
                    }
                }

                CurrencyBar(
                    gold = profile.gold,
                    diamonds = profile.diamonds,
                    onGoldClick = { showExchangeDialog = true },
                    onDiamondClick = { showExchangeDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Game Header + Daily/Sound Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "BUSYLITY MAX",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BlazeAmber
                    )
                    Text(
                        text = "BERMUDA TACTICAL • ${equippedCharacter.name} (${equippedCharacter.skillName})",
                        style = MaterialTheme.typography.labelSmall,
                        color = DiamondCyan
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = "Daily Reward",
                                tint = if (dailyAvailable) NightNavy else GoldCoin,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (dailyAvailable) "CLAIM!" else "DAILY",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dailyAvailable) NightNavy else TextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(TacticalSlate.copy(alpha = 0.85f))
                    ) {
                        Icon(
                            imageVector = if (profile.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = "Sound toggle",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. CENTER FULL-SCREEN CHARACTER SHOWCASE
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 70.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BundleCharacterShowcase(
                        bundle = equippedBundle,
                        character = equippedCharacter,
                        emoteBounce = emoteBounce,
                        modifier = Modifier
                            .width(225.dp)
                            .height(305.dp)
                            .clickable { emoteBounce = true }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TacticalSlate.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, equippedCharacter.accentColor.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenCharacters)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(15.dp))
                            Text(
                                text = "${equippedCharacter.name} • ${equippedBundle.name}",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = emoteBounce,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Text(
                            text = "★ READY FOR BOOYAH! ★",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldCoin,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                // Left Vertical Sidebar Menu (with CHARACTERS added!)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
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

                // Right Floating Cards: Equipped Gun + Emote + CS Rank
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TacticalSlate.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, equippedWeapon.rarity.color.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .width(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenWeapons)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CartoonWeaponPreview(
                                weapon = equippedWeapon,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                            )
                            Text(
                                text = equippedWeapon.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = ElevatedSlate.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { emoteBounce = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Lobby Emote",
                                tint = GoldCoin,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TacticalSlate.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MilitaryTech,
                                contentDescription = "CS Rank",
                                tint = DiamondCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "CS ★${profile.csRankStars}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Quick Character Switcher Strip right above START
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                items(GameCatalog.characters, key = { it.id }) { char ->
                    val owned = char.id in unlockedIds
                    val selected = char.id == profile.equippedCharacterId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) char.accentColor.copy(alpha = 0.25f) else TacticalSlate.copy(alpha = 0.85f),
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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

            // 3. BOTTOM MODE SELECTOR + START BUTTON
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TacticalSlate.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BorderGlow),
                    modifier = Modifier
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onCycleSquad)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = "Squad size",
                            tint = DiamondCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (selectedMode == GameModeType.CS_RANKED) "4v4" else profile.selectedSquadSize,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardSlate.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, BlazeAmber.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("mode_selector_button")
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showModeSheet = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedMode.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                                color = GoldCoin,
                                maxLines = 1
                            )
                            Text(
                                text = "${selectedMode.mapName} • ${selectedMode.rewardHint}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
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

                Button(
                    onClick = { onStartMatch(selectedMode) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FlameOrange,
                        contentColor = NightNavy
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    modifier = Modifier
                        .height(58.dp)
                        .scale(startPulse)
                        .testTag("start_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "START",
                        style = MaterialTheme.typography.titleLarge,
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "SELECT GAME MODE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldCoin
                )
                GameModeType.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) ElevatedSlate else CardSlate,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) FlameOrange else BorderGlow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mode_option_${mode.name}")
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectMode(mode)
                                showModeSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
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
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (isSelected) BlazeAmber else TextPrimary
                                    )
                                    RarityBadge(mode.badge, if (mode == GameModeType.CS_RANKED) DiamondCyan else FlameOrange)
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${mode.subtitle} • Map: ${mode.mapName}",
                                    style = MaterialTheme.typography.bodyMedium,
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
                Spacer(modifier = Modifier.height(14.dp))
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Text(
                        text = "RECENT MATCHES",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    if (matchHistory.isEmpty()) {
                        Text(
                            text = "No matches yet. Tap START to play BR or CS and earn Gold!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(150.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(matchHistory.take(6)) { entry ->
                                Surface(
                                    color = CardSlate,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = if (entry.placement == 1) "${entry.mode} • BOOYAH!" else "${entry.mode} • #${entry.placement}/${entry.totalTeams}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.placement == 1) GoldCoin else TextPrimary
                                            )
                                            Text(
                                                text = "Kills: ${entry.kills} • DMG: ${entry.damage}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            text = "+${entry.goldEarned}G",
                                            style = MaterialTheme.typography.labelLarge,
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
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("CLOSE", color = TextSecondary)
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameCatalog.missions.forEach { def ->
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
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (progress.toFloat() / def.target.toFloat()).coerceIn(0f, 1f) },
                                    color = SquadEmerald,
                                    trackColor = NightNavy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "+${def.rewardGold} Gold  +${def.rewardDiamonds} Diamonds",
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
                                        modifier = Modifier.height(30.dp)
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

    if (showExchangeDialog) {
        AlertDialog(
            onDismissRequest = { showExchangeDialog = false },
            containerColor = TacticalSlate,
            title = {
                Text("CURRENCY VAULT", style = MaterialTheme.typography.titleLarge, color = DiamondCyan)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Play BR Ranked, CS Ranked, Lone Wolf, or Training matches to earn Gold! Convert spare Gold into Diamonds for Diamond Royale & Weapon Royale.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Surface(
                        color = CardSlate,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("1,000 Gold -> 55 Diamonds", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Instant Armory Exchange", style = MaterialTheme.typography.bodyMedium, color = DiamondCyan)
                            }
                            Button(
                                onClick = onExchangeGold,
                                colors = ButtonDefaults.buttonColors(containerColor = DiamondCyan, contentColor = NightNavy)
                            ) {
                                Text("SWAP", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExchangeDialog = false }) {
                    Text("DONE", color = GoldCoin)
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
            shape = RoundedCornerShape(14.dp),
            color = if (highlight) accent.copy(alpha = 0.22f) else TacticalSlate.copy(alpha = 0.88f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = if (highlight) 0.9f else 0.55f)),
            modifier = Modifier
                .width(62.dp)
                .testTag(testTag)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 9.5.sp),
                    color = TextPrimary,
                    maxLines = 2
                )
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(BooyahCrimson),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$badgeCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Surface(
        color = CardSlate,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextSecondary)
        }
    }
}
