package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EpicPurple
import com.example.ui.theme.MythicGold
import com.example.ui.theme.RareBlue
import com.example.ui.theme.TextSecondary

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val nickname: String = "MAX_HERO",
    val level: Int = 1,
    val xp: Int = 0,
    val gold: Int = 3500,
    val diamonds: Int = 0,
    val brRankPoints: Int = 1000,
    val csRankStars: Int = 2,
    val totalKills: Int = 0,
    val totalBooyahs: Int = 0,
    val totalMatches: Int = 0,
    val equippedCharacterId: String = "char_spiderman",
    val equippedBundleId: String = "bundle_rookie",
    val equippedWeaponId: String = "wpn_scar_titan",
    val selectedMode: String = GameModeType.BR_RANKED.name,
    val selectedSquadSize: String = "SOLO",
    val luckPoints: Int = 0,
    val lastDailyClaimDay: Long = 0L,
    val soundEnabled: Boolean = true,
    val topUpDiamondsTotal: Int = 0,
    val weeklyMemberActive: Boolean = false,
    val monthlyMemberActive: Boolean = false,
    val isSignedIn: Boolean = false,
    val authProvider: String = "GUEST",
    val accountEmail: String = ""
)

@Entity(tableName = "unlocked_items")
data class UnlockedItemEntity(
    @PrimaryKey val itemId: String,
    val category: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val mode: String,
    val placement: Int,
    val totalTeams: Int,
    val kills: Int,
    val damage: Int,
    val goldEarned: Int,
    val diamondsEarned: Int,
    val rankDelta: Int,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionId: String,
    val progress: Int,
    val target: Int,
    val claimed: Boolean = false
)

enum class ItemRarity(val label: String, val color: Color) {
    COMMON("COMMON", TextSecondary),
    RARE("RARE", RareBlue),
    EPIC("EPIC", EpicPurple),
    MYTHIC("MYTHIC", MythicGold)
}

enum class GameModeType(
    val title: String,
    val subtitle: String,
    val badge: String,
    val mapName: String,
    val rewardHint: String
) {
    BR_RANKED(
        title = "BR RANKED",
        subtitle = "25 Players • Shrinking Safe Zone",
        badge = "CLASSIC ROYALE",
        mapName = "Bermuda Realistic",
        rewardHint = "180–700+ Gold"
    ),
    CS_RANKED(
        title = "CS RANKED",
        subtitle = "4v4 Squad • Best of 3 Rounds",
        badge = "CLASH SQUAD",
        mapName = "Factory Arena",
        rewardHint = "150–550+ Gold"
    ),
    LONE_WOLF(
        title = "LONE WOLF",
        subtitle = "1v1 Fast Tactical Duel",
        badge = "1v1 DUEL",
        mapName = "Iron Cage",
        rewardHint = "100–260 Gold"
    ),
    TRAINING(
        title = "TRAINING",
        subtitle = "Target Practice & Aim Warmup",
        badge = "PRACTICE",
        mapName = "Island Range",
        rewardHint = "Up to 350 Gold"
    )
}

enum class RoyaleTab(
    val title: String,
    val subtitle: String,
    val usesDiamonds: Boolean,
    val singleCost: Int,
    val tenCost: Int,
    val accent: Color
) {
    DIAMOND_ROYALE(
        title = "DIAMOND ROYALE",
        subtitle = "Mythic Bundles & Exclusive Skins",
        usesDiamonds = true,
        singleCost = 40,
        tenCost = 360,
        accent = DiamondCyan
    ),
    GOLD_ROYALE(
        title = "GOLD ROYALE",
        subtitle = "Spin with Match Gold!",
        usesDiamonds = false,
        singleCost = 300,
        tenCost = 2700,
        accent = MythicGold
    ),
    WEAPON_ROYALE(
        title = "WEAPON ROYALE",
        subtitle = "High-Damage Gun Skins",
        usesDiamonds = true,
        singleCost = 35,
        tenCost = 315,
        accent = EpicPurple
    )
}

enum class CharacterHairStyle { SPIKY, SLICK, PONYTAIL, HOODED, HELMET, MOHAWK, SPIDER_MASK }

data class GameCharacter(
    val id: String,
    val name: String,
    val codename: String,
    val role: String,
    val skillName: String,
    val skillDesc: String,
    val rarity: ItemRarity,
    val skinTone: Color,
    val hairColor: Color,
    val jacketColor: Color,
    val accentColor: Color,
    val hairStyle: CharacterHairStyle,
    val hasGlasses: Boolean = false,
    val hasMask: Boolean = false,
    @DrawableRes val artworkRes: Int? = null,
    val unlockGoldCost: Int? = null,
    val unlockDiamondCost: Int? = null
)

data class CharacterBundle(
    val id: String,
    val name: String,
    val tagline: String,
    val rarity: ItemRarity,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    @DrawableRes val artworkRes: Int? = null,
    val shopGoldCost: Int? = null,
    val shopDiamondCost: Int? = null,
    val bonusPerk: String
)

data class WeaponSkin(
    val id: String,
    val name: String,
    val category: String,
    val rarity: ItemRarity,
    val damage: Int,
    val fireRateMs: Long,
    val range: Float,
    val magSize: Int,
    val pelletCount: Int = 1,
    val spreadRad: Float = 0.05f,
    val bulletColor: Color,
    val csPrice: Int,
    val shopGoldCost: Int? = null,
    val shopDiamondCost: Int? = null
)

data class RoyalePrize(
    val id: String,
    val title: String,
    val subtitle: String,
    val rarity: ItemRarity,
    val weight: Int,
    val bundleId: String? = null,
    val weaponId: String? = null,
    val characterId: String? = null,
    val bonusGold: Int = 0,
    val bonusDiamonds: Int = 0
)

data class MissionDef(
    val id: String,
    val title: String,
    val target: Int,
    val rewardGold: Int,
    val rewardDiamonds: Int
)

data class RankTier(
    val name: String,
    val color: Color,
    val minPoints: Int
)

data class TopUpPackage(
    val id: String,
    val baseDiamonds: Int,
    val bonusDiamonds: Int,
    val priceLabel: String,
    val title: String,
    val subtitle: String,
    val tag: String? = null,
    val isMembership: Boolean = false
) {
    val totalDiamonds: Int get() = baseDiamonds + bonusDiamonds
}

data class TopUpEventReward(
    val id: String,
    val requiredDiamonds: Int,
    val title: String,
    val subtitle: String,
    val bundleId: String? = null,
    val weaponId: String? = null,
    val bonusGold: Int = 0
)
