package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BooyahCrimson
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EpicPurple
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MythicGold
import com.example.ui.theme.RareBlue
import com.example.ui.theme.SquadEmerald

object GameCatalog {

    val characters: List<GameCharacter> = listOf(
        GameCharacter(
            id = "char_kairo",
            name = "KAIRO",
            codename = "DJ PULSE",
            role = "Support / Rusher",
            skillName = "Drop The Beat",
            skillDesc = "Activates a 5s healing aura (+30 HP) & +15% sprint speed.",
            rarity = ItemRarity.MYTHIC,
            skinTone = Color(0xFFD99B72),
            hairColor = Color(0xFF1F1D2B),
            jacketColor = Color(0xFF1B2438),
            accentColor = FlameOrange,
            hairStyle = CharacterHairStyle.SLICK,
            hasGlasses = true,
            artworkRes = R.drawable.img_char_kairo_real_1796372336296,
            unlockGoldCost = null,
            unlockDiamondCost = null
        ),
        GameCharacter(
            id = "char_spiderman",
            name = "SPIDER-MAN",
            codename = "WEB SLINGER",
            role = "Agile Acrobat",
            skillName = "Spider-Sense",
            skillDesc = "Deploys a Web Barrier, restores +30 Armor & +25 HP, and boosts agility.",
            rarity = ItemRarity.MYTHIC,
            skinTone = Color(0xFFD61A28),
            hairColor = Color(0xFF0E121B),
            jacketColor = Color(0xFFD61A28),
            accentColor = Color(0xFF1246A8),
            hairStyle = CharacterHairStyle.SPIDER_MASK,
            hasMask = true,
            unlockGoldCost = null,
            unlockDiamondCost = null
        ),
        GameCharacter(
            id = "char_rika",
            name = "RIKA",
            codename = "SWIFT FLASH",
            role = "Flanker",
            skillName = "Dash Velocity",
            skillDesc = "Permanent +18% sprinting movement speed in BR & CS.",
            rarity = ItemRarity.RARE,
            skinTone = Color(0xFFF3C39D),
            hairColor = Color(0xFF2B201B),
            jacketColor = Color(0xFFFFC107),
            accentColor = FlameOrange,
            hairStyle = CharacterHairStyle.PONYTAIL,
            artworkRes = R.drawable.img_char_rika_real_1796372338141,
            unlockGoldCost = null,
            unlockDiamondCost = null
        ),
        GameCharacter(
            id = "char_kenji",
            name = "KENJI",
            codename = "BUSHIDO",
            role = "Frontline Fighter",
            skillName = "Armor Piercer",
            skillDesc = "Deals +22% bonus weapon damage when HP drops below 65%.",
            rarity = ItemRarity.EPIC,
            skinTone = Color(0xFFEBC09A),
            hairColor = Color(0xFF141824),
            jacketColor = Color(0xFF8E1B2E),
            accentColor = GoldCoin,
            hairStyle = CharacterHairStyle.SPIKY,
            hasMask = true,
            artworkRes = R.drawable.img_char_kenji_real_1796372339052,
            unlockGoldCost = null,
            unlockDiamondCost = null
        ),
        GameCharacter(
            id = "char_vex",
            name = "VEX",
            codename = "CHRONO",
            role = "Defender",
            skillName = "Time Barrier",
            skillDesc = "Starts with +1 extra Gloo Wall & +25 Shield Armor.",
            rarity = ItemRarity.MYTHIC,
            skinTone = Color(0xFFC68A63),
            hairColor = Color(0xFF1A1E2B),
            jacketColor = Color(0xFF163B59),
            accentColor = DiamondCyan,
            hairStyle = CharacterHairStyle.MOHAWK,
            hasGlasses = true,
            unlockGoldCost = 1400,
            unlockDiamondCost = 90
        ),
        GameCharacter(
            id = "char_nova",
            name = "NOVA",
            codename = "CYBER EYE",
            role = "Recon Marksman",
            skillName = "Hacker Tag",
            skillDesc = "Boosts Headshot critical chance to 30% on every shot.",
            rarity = ItemRarity.EPIC,
            skinTone = Color(0xFFE7B996),
            hairColor = Color(0xFF00B8D4),
            jacketColor = Color(0xFF20253A),
            accentColor = DiamondCyan,
            hairStyle = CharacterHairStyle.PONYTAIL,
            hasGlasses = true,
            unlockGoldCost = 1200,
            unlockDiamondCost = 80
        ),
        GameCharacter(
            id = "char_masterz",
            name = "MASTER Z",
            codename = "PSYCHIC K",
            role = "Tactician",
            skillName = "Master of All",
            skillDesc = "Passively regenerates +2 HP every second during combat.",
            rarity = ItemRarity.MYTHIC,
            skinTone = Color(0xFFD69870),
            hairColor = Color(0xFF1C1C26),
            jacketColor = Color(0xFFB71C1C),
            accentColor = MythicGold,
            hairStyle = CharacterHairStyle.SLICK,
            hasGlasses = true,
            unlockGoldCost = 2200,
            unlockDiamondCost = 140
        ),
        GameCharacter(
            id = "char_ryder",
            name = "RYDER",
            codename = "RIPTIDE",
            role = "Breacher",
            skillName = "Sonic Wave",
            skillDesc = "Skill shockwave restores +35 Armor instantly on press.",
            rarity = ItemRarity.EPIC,
            skinTone = Color(0xFFF0C29E),
            hairColor = Color(0xFF3E2723),
            jacketColor = Color(0xFF1E3A5F),
            accentColor = Color(0xFF64FFDA),
            hairStyle = CharacterHairStyle.SPIKY,
            hasGlasses = true,
            unlockGoldCost = 1600,
            unlockDiamondCost = 110
        ),
        GameCharacter(
            id = "char_sora",
            name = "SORA",
            codename = "REBEL DASH",
            role = "Assault Rusher",
            skillName = "Rapid Trigger",
            skillDesc = "+15% faster firing speed across all rifles and SMGs.",
            rarity = ItemRarity.EPIC,
            skinTone = Color(0xFFE2AE88),
            hairColor = Color(0xFF151722),
            jacketColor = Color(0xFF2E1E4A),
            accentColor = EpicPurple,
            hairStyle = CharacterHairStyle.SPIKY,
            unlockGoldCost = 1800,
            unlockDiamondCost = 120
        ),
        GameCharacter(
            id = "char_orion",
            name = "ORION",
            codename = "CRIMSON CORE",
            role = "Brawler",
            skillName = "Crimson Drain",
            skillDesc = "Restores +14 HP immediately after every elimination.",
            rarity = ItemRarity.MYTHIC,
            skinTone = Color(0xFFB97C56),
            hairColor = Color(0xFFD50000),
            jacketColor = Color(0xFF1C1418),
            accentColor = BooyahCrimson,
            hairStyle = CharacterHairStyle.HOODED,
            hasMask = true,
            unlockGoldCost = 2500,
            unlockDiamondCost = 160
        ),
        GameCharacter(
            id = "char_luna",
            name = "LUNA",
            codename = "SHARPSHOOTER",
            role = "Sniper",
            skillName = "Eagle Scope",
            skillDesc = "Increases bullet range by +20% with tight precision.",
            rarity = ItemRarity.RARE,
            skinTone = Color(0xFFF4C9A7),
            hairColor = Color(0xFF5D4037),
            jacketColor = Color(0xFF2E473B),
            accentColor = SquadEmerald,
            hairStyle = CharacterHairStyle.PONYTAIL,
            hasGlasses = true,
            unlockGoldCost = 900,
            unlockDiamondCost = 60
        ),
        GameCharacter(
            id = "char_dimitri",
            name = "DIMITRI",
            codename = "MEDIC BEAT",
            role = "Field Medic",
            skillName = "Healing Zone",
            skillDesc = "Medkits heal +60 HP and start match with +1 extra Medkit.",
            rarity = ItemRarity.EPIC,
            skinTone = Color(0xFFE6B592),
            hairColor = Color(0xFF263238),
            jacketColor = Color(0xFF00695C),
            accentColor = SquadEmerald,
            hairStyle = CharacterHairStyle.SLICK,
            unlockGoldCost = 1500,
            unlockDiamondCost = 100
        ),
        GameCharacter(
            id = "char_valkyrie",
            name = "VALKYRIE",
            codename = "NANO TITAN",
            role = "Heavy Tank",
            skillName = "Nano Armor",
            skillDesc = "Enters every match with +75 Tactical Armor & 120 Max HP.",
            rarity = ItemRarity.MYTHIC,
            skinTone = Color(0xFFEFBE98),
            hairColor = Color(0xFFFFD54F),
            jacketColor = Color(0xFF37474F),
            accentColor = MythicGold,
            hairStyle = CharacterHairStyle.HELMET,
            hasMask = true,
            unlockGoldCost = 2800,
            unlockDiamondCost = 180
        )
    )

    val bundles: List<CharacterBundle> = listOf(
        CharacterBundle(
            id = "bundle_rookie",
            name = "Bermuda Tactical",
            tagline = "Standard special-ops kevlar vest & combat boots.",
            rarity = ItemRarity.COMMON,
            primaryColor = Color(0xFF2A354D),
            secondaryColor = FlameOrange,
            accentColor = GoldCoin,
            artworkRes = null,
            shopGoldCost = null,
            shopDiamondCost = null,
            bonusPerk = "Standard Combat Ready"
        ),
        CharacterBundle(
            id = "bundle_spider_symbiote",
            name = "Black Symbiote Spider",
            tagline = "Venom-infused pitch black suit with stark white spider emblem.",
            rarity = ItemRarity.MYTHIC,
            primaryColor = Color(0xFF0E1016),
            secondaryColor = Color(0xFFF4F8FF),
            accentColor = Color(0xFFB388FF),
            artworkRes = null,
            shopGoldCost = 1800,
            shopDiamondCost = 160,
            bonusPerk = "+15% Match Gold & +10% Speed"
        ),
        CharacterBundle(
            id = "bundle_iron_spider",
            name = "Iron Spider Gold",
            tagline = "Nano-tech crimson armor plated with metallic Stark gold.",
            rarity = ItemRarity.MYTHIC,
            primaryColor = Color(0xFFB71C1C),
            secondaryColor = MythicGold,
            accentColor = DiamondCyan,
            artworkRes = null,
            shopGoldCost = 2400,
            shopDiamondCost = 240,
            bonusPerk = "+12% Move Speed"
        ),
        CharacterBundle(
            id = "bundle_ghost_spider",
            name = "Ghost Spider Neon",
            tagline = "Pearl-white agile suit accented with neon magenta & cyan.",
            rarity = ItemRarity.MYTHIC,
            primaryColor = Color(0xFFF2F5FA),
            secondaryColor = Color(0xFFFF2E88),
            accentColor = Color(0xFF00E5FF),
            artworkRes = null,
            shopGoldCost = 2000,
            shopDiamondCost = 190,
            bonusPerk = "+14% Reload Speed"
        ),
        CharacterBundle(
            id = "bundle_spider_2099",
            name = "Spider-2099 Cyber Blue",
            tagline = "Futuristic midnight blue weave with laser-red spider crest.",
            rarity = ItemRarity.EPIC,
            primaryColor = Color(0xFF0C235A),
            secondaryColor = Color(0xFFFF1744),
            accentColor = Color(0xFF00E5FF),
            artworkRes = null,
            shopGoldCost = 1400,
            shopDiamondCost = 120,
            bonusPerk = "+10% Move Speed"
        ),
        CharacterBundle(
            id = "bundle_spider_stealth",
            name = "Spider-Noir Emerald",
            tagline = "Shadow charcoal stealth gear with glowing green webbing.",
            rarity = ItemRarity.EPIC,
            primaryColor = Color(0xFF192026),
            secondaryColor = Color(0xFF00E676),
            accentColor = Color(0xFF69F0AE),
            artworkRes = null,
            shopGoldCost = 1200,
            shopDiamondCost = 100,
            bonusPerk = "+15 Max HP"
        ),
        CharacterBundle(
            id = "bundle_scarlet_spider",
            name = "Scarlet Web-Slinger",
            tagline = "Vibrant crimson suit paired with royal cobalt street vest.",
            rarity = ItemRarity.RARE,
            primaryColor = Color(0xFFD50000),
            secondaryColor = Color(0xFF1565C0),
            accentColor = GoldCoin,
            artworkRes = null,
            shopGoldCost = 900,
            shopDiamondCost = 70,
            bonusPerk = "+10 Medkit Heal"
        ),
        CharacterBundle(
            id = "bundle_antivenom_spider",
            name = "Anti-Venom Inverse",
            tagline = "High-contrast white bio-armor with obsidian spider fangs.",
            rarity = ItemRarity.MYTHIC,
            primaryColor = Color(0xFFECEFF4),
            secondaryColor = Color(0xFF11151E),
            accentColor = Color(0xFFFF5252),
            artworkRes = null,
            shopGoldCost = 2600,
            shopDiamondCost = 260,
            bonusPerk = "+15% Match Gold"
        ),
        CharacterBundle(
            id = "bundle_inferno",
            name = "Inferno Samurai",
            tagline = "Blazing cyber-samurai armor forged in volcano fire.",
            rarity = ItemRarity.MYTHIC,
            primaryColor = Color(0xFF1A1412),
            secondaryColor = FlameOrange,
            accentColor = BlazeAmber,
            artworkRes = R.drawable.img_bundle_inferno_1796371331376,
            shopGoldCost = null,
            shopDiamondCost = 499,
            bonusPerk = "+10% Match Gold"
        ),
        CharacterBundle(
            id = "bundle_frost",
            name = "Frost Phantom",
            tagline = "Sub-zero tactical hoodie with glowing ice crystals.",
            rarity = ItemRarity.MYTHIC,
            primaryColor = Color(0xFF0E2A3A),
            secondaryColor = DiamondCyan,
            accentColor = Color(0xFFE0F7FA),
            artworkRes = R.drawable.img_bundle_frost_1796371351668,
            shopGoldCost = null,
            shopDiamondCost = 499,
            bonusPerk = "+8% Move Speed"
        ),
        CharacterBundle(
            id = "bundle_golden",
            name = "Golden Sovereign",
            tagline = "Royal street-king bomber jacket with crown aura.",
            rarity = ItemRarity.MYTHIC,
            primaryColor = Color(0xFF5D1023),
            secondaryColor = MythicGold,
            accentColor = GoldCoin,
            artworkRes = R.drawable.img_bundle_golden_1796371334202,
            shopGoldCost = 4500,
            shopDiamondCost = 399,
            bonusPerk = "+15% Match Gold"
        ),
        CharacterBundle(
            id = "bundle_neon_skater",
            name = "Neon Skater",
            tagline = "Electric street hoodie & cyber-visor from Gold Royale.",
            rarity = ItemRarity.EPIC,
            primaryColor = Color(0xFF231942),
            secondaryColor = SquadEmerald,
            accentColor = DiamondCyan,
            artworkRes = null,
            shopGoldCost = 1800,
            shopDiamondCost = null,
            bonusPerk = "+12% Reload Speed"
        ),
        CharacterBundle(
            id = "bundle_shadow_kitsune",
            name = "Shadow Kitsune",
            tagline = "Masked phantom fox operative from Midnight Peak.",
            rarity = ItemRarity.EPIC,
            primaryColor = Color(0xFF1F122B),
            secondaryColor = BooyahCrimson,
            accentColor = EpicPurple,
            artworkRes = null,
            shopGoldCost = null,
            shopDiamondCost = 250,
            bonusPerk = "+15 Max HP"
        ),
        CharacterBundle(
            id = "bundle_desert_ranger",
            name = "Desert Ranger",
            tagline = "Kalahari sand-storm scout gear & tactical goggles.",
            rarity = ItemRarity.RARE,
            primaryColor = Color(0xFF4A3B28),
            secondaryColor = Color(0xFFD99B52),
            accentColor = GoldCoin,
            artworkRes = null,
            shopGoldCost = 1200,
            shopDiamondCost = null,
            bonusPerk = "+10 Medkit Heal"
        ),
        CharacterBundle(
            id = "bundle_cyber_striker",
            name = "Cyber Striker",
            tagline = "Neon-magenta esports helmet & titanium vest.",
            rarity = ItemRarity.EPIC,
            primaryColor = Color(0xFF2B103A),
            secondaryColor = Color(0xFFFF3D9A),
            accentColor = DiamondCyan,
            artworkRes = null,
            shopGoldCost = 2200,
            shopDiamondCost = 199,
            bonusPerk = "+8% Fire Rate"
        )
    )

    val weapons: List<WeaponSkin> = listOf(
        WeaponSkin(
            id = "wpn_scar_spider",
            name = "SCAR - Web Slinger",
            category = "AR",
            rarity = ItemRarity.EPIC,
            damage = 25,
            fireRateMs = 132L,
            range = 385f,
            magSize = 32,
            bulletColor = Color(0xFFFF1744),
            csPrice = 1350,
            shopGoldCost = 1100,
            shopDiamondCost = 95
        ),
        WeaponSkin(
            id = "wpn_ak47_symbiote",
            name = "AK47 - Black Symbiote",
            category = "AR",
            rarity = ItemRarity.MYTHIC,
            damage = 31,
            fireRateMs = 150L,
            range = 405f,
            magSize = 32,
            spreadRad = 0.055f,
            bulletColor = Color(0xFFE0B0FF),
            csPrice = 1650,
            shopGoldCost = 2200,
            shopDiamondCost = 190
        ),
        WeaponSkin(
            id = "wpn_mp40_ironspider",
            name = "MP40 - Iron Spider",
            category = "SMG",
            rarity = ItemRarity.MYTHIC,
            damage = 18,
            fireRateMs = 76L,
            range = 265f,
            magSize = 38,
            spreadRad = 0.075f,
            bulletColor = MythicGold,
            csPrice = 1500,
            shopGoldCost = 1800,
            shopDiamondCost = 160
        ),
        WeaponSkin(
            id = "wpn_m1887_venom",
            name = "M1887 - Venom Fang",
            category = "SHOTGUN",
            rarity = ItemRarity.MYTHIC,
            damage = 22,
            fireRateMs = 460L,
            range = 195f,
            magSize = 6,
            pelletCount = 4,
            spreadRad = 0.22f,
            bulletColor = Color(0xFF00E5FF),
            csPrice = 1700,
            shopGoldCost = 2500,
            shopDiamondCost = 230
        ),
        WeaponSkin(
            id = "wpn_awm_spider2099",
            name = "AWM - Spider 2099",
            category = "SNIPER",
            rarity = ItemRarity.MYTHIC,
            damage = 84,
            fireRateMs = 680L,
            range = 560f,
            magSize = 6,
            spreadRad = 0.008f,
            bulletColor = Color(0xFF00E5FF),
            csPrice = 2100,
            shopGoldCost = 2900,
            shopDiamondCost = 280
        ),
        WeaponSkin(
            id = "wpn_scar_titan",
            name = "SCAR - Titan",
            category = "AR",
            rarity = ItemRarity.RARE,
            damage = 22,
            fireRateMs = 145L,
            range = 360f,
            magSize = 30,
            bulletColor = GoldCoin,
            csPrice = 1200,
            shopGoldCost = null,
            shopDiamondCost = null
        ),
        WeaponSkin(
            id = "wpn_mp40_cobra",
            name = "MP40 - Cobra Neon",
            category = "SMG",
            rarity = ItemRarity.EPIC,
            damage = 16,
            fireRateMs = 82L,
            range = 250f,
            magSize = 36,
            spreadRad = 0.08f,
            bulletColor = SquadEmerald,
            csPrice = 1400,
            shopGoldCost = 1500,
            shopDiamondCost = 120
        ),
        WeaponSkin(
            id = "wpn_m1887_blaze",
            name = "M1887 - Tropical Blaze",
            category = "SHOTGUN",
            rarity = ItemRarity.MYTHIC,
            damage = 20,
            fireRateMs = 500L,
            range = 185f,
            magSize = 6,
            pelletCount = 4,
            spreadRad = 0.24f,
            bulletColor = FlameOrange,
            csPrice = 1600,
            shopGoldCost = null,
            shopDiamondCost = 260
        ),
        WeaponSkin(
            id = "wpn_ak47_dragon",
            name = "AK47 - Blue Dragon",
            category = "AR",
            rarity = ItemRarity.EPIC,
            damage = 28,
            fireRateMs = 165L,
            range = 390f,
            magSize = 30,
            spreadRad = 0.06f,
            bulletColor = DiamondCyan,
            csPrice = 1500,
            shopGoldCost = 2400,
            shopDiamondCost = 180
        ),
        WeaponSkin(
            id = "wpn_awm_sniper",
            name = "AWM - Cyber Fang",
            category = "SNIPER",
            rarity = ItemRarity.MYTHIC,
            damage = 78,
            fireRateMs = 720L,
            range = 540f,
            magSize = 5,
            spreadRad = 0.01f,
            bulletColor = EpicPurple,
            csPrice = 2000,
            shopGoldCost = null,
            shopDiamondCost = 320
        ),
        WeaponSkin(
            id = "wpn_groza_royal",
            name = "Groza - Royal Gold",
            category = "AR",
            rarity = ItemRarity.MYTHIC,
            damage = 27,
            fireRateMs = 120L,
            range = 410f,
            magSize = 35,
            spreadRad = 0.035f,
            bulletColor = MythicGold,
            csPrice = 1800,
            shopGoldCost = 3800,
            shopDiamondCost = 350
        )
    )

    val diamondRoyalePool: List<RoyalePrize> = listOf(
        RoyalePrize("dr_symbiote", "Black Symbiote Spider", "Mythic Spider Suit", ItemRarity.MYTHIC, 12, bundleId = "bundle_spider_symbiote"),
        RoyalePrize("dr_iron_spider", "Iron Spider Gold", "Mythic Nano Suit", ItemRarity.MYTHIC, 10, bundleId = "bundle_iron_spider"),
        RoyalePrize("dr_ghost_spider", "Ghost Spider Neon", "Mythic Pearl Suit", ItemRarity.MYTHIC, 10, bundleId = "bundle_ghost_spider"),
        RoyalePrize("dr_antivenom", "Anti-Venom Inverse", "Mythic Bio Suit", ItemRarity.MYTHIC, 8, bundleId = "bundle_antivenom_spider"),
        RoyalePrize("dr_inferno", "Inferno Samurai Bundle", "Mythic Outfit Set", ItemRarity.MYTHIC, 8, bundleId = "bundle_inferno"),
        RoyalePrize("dr_frost", "Frost Phantom Bundle", "Mythic Outfit Set", ItemRarity.MYTHIC, 8, bundleId = "bundle_frost"),
        RoyalePrize("dr_golden", "Golden Sovereign Bundle", "Mythic Crown Set", ItemRarity.MYTHIC, 6, bundleId = "bundle_golden"),
        RoyalePrize("dr_orion", "ORION - Crimson Core", "Mythic Character", ItemRarity.MYTHIC, 8, characterId = "char_orion"),
        RoyalePrize("dr_kitsune", "Shadow Kitsune Bundle", "Epic Outfit Set", ItemRarity.EPIC, 12, bundleId = "bundle_shadow_kitsune"),
        RoyalePrize("dr_gold_jackpot", "1,200 Gold Cache", "Bonus Match Currency", ItemRarity.RARE, 18, bonusGold = 1200)
    )

    val goldRoyalePool: List<RoyalePrize> = listOf(
        RoyalePrize("gr_spider_2099", "Spider-2099 Cyber Blue", "Epic Spider Suit", ItemRarity.EPIC, 14, bundleId = "bundle_spider_2099"),
        RoyalePrize("gr_spider_noir", "Spider-Noir Emerald", "Epic Stealth Suit", ItemRarity.EPIC, 14, bundleId = "bundle_spider_stealth"),
        RoyalePrize("gr_scarlet", "Scarlet Web-Slinger", "Rare Spider Suit", ItemRarity.RARE, 18, bundleId = "bundle_scarlet_spider"),
        RoyalePrize("gr_skater", "Neon Skater Bundle", "Epic Streetwear Set", ItemRarity.EPIC, 12, bundleId = "bundle_neon_skater"),
        RoyalePrize("gr_ranger", "Desert Ranger Bundle", "Rare Scout Set", ItemRarity.RARE, 12, bundleId = "bundle_desert_ranger"),
        RoyalePrize("gr_luna", "LUNA - Sharpshooter", "Rare Character", ItemRarity.RARE, 10, characterId = "char_luna"),
        RoyalePrize("gr_gold_jackpot", "750 Gold Coins", "Royale Gold Jackpot", ItemRarity.RARE, 10, bonusGold = 750),
        RoyalePrize("gr_gold_refund", "450 Gold Coins", "Lucky Gold Bonus", ItemRarity.COMMON, 10, bonusGold = 450)
    )

    val weaponRoyalePool: List<RoyalePrize> = listOf(
        RoyalePrize("wr_ak_symbiote", "AK47 - Black Symbiote", "Mythic Symbiote Rifle", ItemRarity.MYTHIC, 14, weaponId = "wpn_ak47_symbiote"),
        RoyalePrize("wr_mp40_iron", "MP40 - Iron Spider", "Mythic Nano SMG", ItemRarity.MYTHIC, 14, weaponId = "wpn_mp40_ironspider"),
        RoyalePrize("wr_m1887_venom", "M1887 - Venom Fang", "Mythic Bio Shotgun", ItemRarity.MYTHIC, 12, weaponId = "wpn_m1887_venom"),
        RoyalePrize("wr_awm_2099", "AWM - Spider 2099", "Mythic Cyber Sniper", ItemRarity.MYTHIC, 12, weaponId = "wpn_awm_spider2099"),
        RoyalePrize("wr_scar_spider", "SCAR - Web Slinger", "Epic Web Assault Rifle", ItemRarity.EPIC, 16, weaponId = "wpn_scar_spider"),
        RoyalePrize("wr_m1887", "M1887 - Tropical Blaze", "Mythic Double-Barrel", ItemRarity.MYTHIC, 8, weaponId = "wpn_m1887_blaze"),
        RoyalePrize("wr_awm", "AWM - Cyber Fang", "Mythic Sniper Rifle", ItemRarity.MYTHIC, 8, weaponId = "wpn_awm_sniper"),
        RoyalePrize("wr_gold", "800 Gold Crate", "Armory Upgrade Gold", ItemRarity.RARE, 16, bonusGold = 800)
    )

    val missions: List<MissionDef> = listOf(
        MissionDef("m_play_any", "Play 1 Match (BR or CS)", target = 1, rewardGold = 500, rewardDiamonds = 0),
        MissionDef("m_kills_5", "Eliminate 5 Enemies", target = 5, rewardGold = 750, rewardDiamonds = 0),
        MissionDef("m_booyah", "Get 1 BOOYAH! Victory", target = 1, rewardGold = 1200, rewardDiamonds = 0),
        MissionDef("m_spin_royale", "Spin Luck Royale 2 Times", target = 2, rewardGold = 450, rewardDiamonds = 0)
    )

    val topUpPackages: List<TopUpPackage> = listOf(
        TopUpPackage(
            id = "topup_100",
            baseDiamonds = 100,
            bonusDiamonds = 10,
            priceLabel = "৳110 • $0.99",
            title = "100 Diamonds",
            subtitle = "+10 Bonus Diamonds",
            tag = "1ST TOP-UP"
        ),
        TopUpPackage(
            id = "topup_310",
            baseDiamonds = 310,
            bonusDiamonds = 31,
            priceLabel = "৳330 • $2.99",
            title = "310 Diamonds",
            subtitle = "+31 Bonus Diamonds",
            tag = "POPULAR"
        ),
        TopUpPackage(
            id = "topup_520",
            baseDiamonds = 520,
            bonusDiamonds = 52,
            priceLabel = "৳550 • $4.99",
            title = "520 Diamonds",
            subtitle = "+52 Bonus Diamonds"
        ),
        TopUpPackage(
            id = "topup_1060",
            baseDiamonds = 1060,
            bonusDiamonds = 106,
            priceLabel = "৳1,100 • $9.99",
            title = "1,060 Diamonds",
            subtitle = "+106 Bonus Diamonds",
            tag = "HOT"
        ),
        TopUpPackage(
            id = "topup_2180",
            baseDiamonds = 2180,
            bonusDiamonds = 218,
            priceLabel = "৳2,200 • $19.99",
            title = "2,180 Diamonds",
            subtitle = "+218 Bonus Diamonds"
        ),
        TopUpPackage(
            id = "topup_5600",
            baseDiamonds = 5600,
            bonusDiamonds = 560,
            priceLabel = "৳5,500 • $49.99",
            title = "5,600 Diamonds",
            subtitle = "+560 Bonus Diamonds",
            tag = "BEST VALUE"
        )
    )

    val memberships: List<TopUpPackage> = listOf(
        TopUpPackage(
            id = "mem_weekly",
            baseDiamonds = 450,
            bonusDiamonds = 50,
            priceLabel = "৳190 • $1.99",
            title = "Weekly Membership",
            subtitle = "450 + 50 Bonus Diamonds • VIP Badge",
            tag = "7 DAYS",
            isMembership = true
        ),
        TopUpPackage(
            id = "mem_monthly",
            baseDiamonds = 2600,
            bonusDiamonds = 300,
            priceLabel = "৳890 • $7.99",
            title = "Monthly Membership",
            subtitle = "2,600 + 300 Bonus Diamonds • VIP Crown",
            tag = "30 DAYS",
            isMembership = true
        )
    )

    val topUpEventRewards: List<TopUpEventReward> = listOf(
        TopUpEventReward(
            id = "te_100",
            requiredDiamonds = 100,
            title = "1,000 Gold Bonus + SCAR Web Slinger",
            subtitle = "Top Up 100 Diamonds",
            weaponId = "wpn_scar_spider",
            bonusGold = 1000
        ),
        TopUpEventReward(
            id = "te_300",
            requiredDiamonds = 300,
            title = "Scarlet Web-Slinger Bundle",
            subtitle = "Top Up 300 Diamonds",
            bundleId = "bundle_scarlet_spider"
        ),
        TopUpEventReward(
            id = "te_500",
            requiredDiamonds = 500,
            title = "Iron Spider Gold Bundle",
            subtitle = "Top Up 500 Diamonds",
            bundleId = "bundle_iron_spider"
        ),
        TopUpEventReward(
            id = "te_1000",
            requiredDiamonds = 1000,
            title = "M1887 - Venom Fang",
            subtitle = "Top Up 1,000 Diamonds",
            weaponId = "wpn_m1887_venom"
        )
    )

    val rankTiers: List<RankTier> = listOf(
        RankTier("BRONZE", Color(0xFFCD7F32), 0),
        RankTier("SILVER", Color(0xFFB0BEC5), 1100),
        RankTier("GOLD", GoldCoin, 1300),
        RankTier("PLATINUM", RareBlue, 1600),
        RankTier("DIAMOND", DiamondCyan, 2000),
        RankTier("HEROIC", BooyahCrimson, 2600),
        RankTier("GRANDMASTER", MythicGold, 3400)
    )

    fun characterById(id: String): GameCharacter =
        characters.firstOrNull { it.id == id } ?: characters.first()

    fun bundleById(id: String): CharacterBundle =
        bundles.firstOrNull { it.id == id } ?: bundles.first()

    fun weaponById(id: String): WeaponSkin =
        weapons.firstOrNull { it.id == id } ?: weapons.first()

    fun rankForPoints(points: Int): RankTier =
        rankTiers.lastOrNull { points >= it.minPoints } ?: rankTiers.first()

    fun poolForTab(tab: RoyaleTab): List<RoyalePrize> = when (tab) {
        RoyaleTab.DIAMOND_ROYALE -> diamondRoyalePool
        RoyaleTab.GOLD_ROYALE -> goldRoyalePool
        RoyaleTab.WEAPON_ROYALE -> weaponRoyalePool
    }
}
