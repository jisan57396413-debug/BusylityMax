package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.GameCharacter
import com.example.data.PlayerProfileEntity
import com.example.ui.components.RarityBadge
import com.example.ui.components.RealisticCharacterCanvas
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
fun CharactersScreen(
    profile: PlayerProfileEntity,
    unlockedIds: Set<String>,
    onBack: () -> Unit,
    onEquipCharacter: (String) -> Unit,
    onBuyCharacter: (GameCharacter, Boolean) -> Unit,
    onExchangeGold: () -> Unit
) {
    val activeChar = GameCatalog.characterById(profile.equippedCharacterId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NightNavy, TacticalSlate, NightNavy)))
    ) {
        SubScreenTopBar(
            title = "CHARACTERS (${GameCatalog.characters.size})",
            gold = profile.gold,
            diamonds = profile.diamonds,
            onBack = onBack,
            onExchangeClick = onExchangeGold
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ElevatedSlate,
            border = BorderStroke(1.5.dp, activeChar.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CharacterAvatarView(
                    character = activeChar,
                    modifier = Modifier
                        .size(72.dp, 88.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${activeChar.name} • ${activeChar.codename}",
                            style = MaterialTheme.typography.titleMedium,
                            color = activeChar.accentColor
                        )
                        RarityBadge(activeChar.rarity.label, activeChar.rarity.color)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(14.dp))
                        Text(
                            text = activeChar.skillName,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = GoldCoin
                        )
                    }
                    Text(
                        text = activeChar.skillDesc,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(162.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(GameCatalog.characters, key = { it.id }) { char ->
                val isOwned = char.id in unlockedIds
                val isEquipped = profile.equippedCharacterId == char.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isEquipped) ElevatedSlate else CardSlate,
                    border = BorderStroke(
                        width = if (isEquipped) 2.dp else 1.dp,
                        color = if (isEquipped) SquadEmerald else if (isOwned) char.rarity.color.copy(alpha = 0.6f) else BorderGlow
                    ),
                    modifier = Modifier
                        .testTag("character_card_${char.id}")
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (isOwned) onEquipCharacter(char.id)
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RarityBadge(char.rarity.label, char.rarity.color)
                            Icon(
                                imageVector = if (isOwned) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isOwned) SquadEmerald else TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        CharacterAvatarView(
                            character = char,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Text(
                            text = char.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${char.codename} • ${char.role}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = char.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = char.skillName,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCoin,
                            maxLines = 1
                        )

                        if (isOwned) {
                            Button(
                                onClick = { onEquipCharacter(char.id) },
                                enabled = !isEquipped,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isEquipped) SquadEmerald else FlameOrange,
                                    contentColor = NightNavy
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(34.dp)
                            ) {
                                Text(
                                    text = if (isEquipped) "EQUIPPED" else "SELECT",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                char.unlockGoldCost?.let { gCost ->
                                    Button(
                                        onClick = { onBuyCharacter(char, false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = NightNavy),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                        modifier = Modifier.weight(1f).height(34.dp)
                                    ) {
                                        Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("$gCost", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                char.unlockDiamondCost?.let { dCost ->
                                    Button(
                                        onClick = { onBuyCharacter(char, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DiamondCyan, contentColor = NightNavy),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                        modifier = Modifier.weight(1f).height(34.dp)
                                    ) {
                                        Icon(Icons.Filled.Diamond, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("$dCost", style = MaterialTheme.typography.labelSmall)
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
private fun CharacterAvatarView(
    character: GameCharacter,
    modifier: Modifier = Modifier
) {
    if (character.artworkRes != null) {
        Image(
            painter = painterResource(id = character.artworkRes),
            contentDescription = character.name,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        RealisticCharacterCanvas(
            character = character,
            modifier = modifier
        )
    }
}
