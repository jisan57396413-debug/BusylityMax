package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.data.CharacterHairStyle
import com.example.data.GameCatalog
import com.example.data.GameModeType
import com.example.data.WeaponSkin
import com.example.ui.theme.BooyahCrimson
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.SquadEmerald
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class DropState { IN_PLANE, PARACHUTING, LANDED }

data class MapPoi(
    val name: String,
    val x: Float,
    val y: Float,
    val isMajor: Boolean = true
)

data class ObstacleRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val isTree: Boolean = false,
    val height: Float = if (isTree) 110f else 82f,
    val isTower: Boolean = false,
    val wallColor: Color = if (isTree) Color(0xFF2B5939) else Color(0xFF566070),
    val roofColor: Color = if (isTree) Color(0xFF397049) else Color(0xFF7B483A)
)

data class GlooWallObj(
    val id: Int,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    var hp: Float = 160f,
    var ttlSec: Float = 10f
)

data class LootDrop(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: LootType,
    val weaponId: String? = null
)

enum class LootType { MEDKIT, ARMOR, GLOO_WALL, WEAPON, GOLD_CRATE }

enum class VehicleType(
    val displayName: String,
    val topSpeed: Float,
    val maxHp: Float,
    val bodyColor: Color,
    val accentColor: Color
) {
    SPORTS_CAR("SPORTS CAR", 495f, 280f, Color(0xFFD62828), Color(0xFFF4D35E)),
    MONSTER_TRUCK("MONSTER TRUCK", 390f, 460f, Color(0xFFFF7B00), Color(0xFF2B2D42)),
    TACTICAL_JEEP("4x4 JEEP", 425f, 340f, Color(0xFF4F6D45), Color(0xFFDDE5B6)),
    CYBER_BIKE("CYBER BIKE", 465f, 220f, Color(0xFF00A8E8), Color(0xFF1F2937))
}

data class VehicleObj(
    val id: Int,
    val type: VehicleType,
    var x: Float,
    var y: Float,
    var angle: Float = 0f,
    var speed: Float = 0f,
    var hp: Float = type.maxHp,
    val maxHp: Float = type.maxHp,
    var driverId: Int? = null,
    var wheelSpinDeg: Float = 0f
) {
    val destroyed: Boolean get() = hp <= 0f
}

data class Combatant(
    val id: Int,
    val name: String,
    val isPlayer: Boolean,
    val isFriendly: Boolean,
    var x: Float,
    var y: Float,
    var angle: Float = 0f,
    var hp: Float = 100f,
    var maxHp: Float = 100f,
    var armor: Float = 30f,
    var alive: Boolean = true,
    var weapon: WeaponSkin,
    var ammoInMag: Int,
    var isReloading: Boolean = false,
    var reloadTimer: Float = 0f,
    var fireCooldown: Float = 0f,
    val bodyColor: Color,
    val accentColor: Color,
    val bundleId: String = "bundle_rookie",
    val skinTone: Color = Color(0xFFE0B08B),
    val hairColor: Color = Color(0xFF1F2430),
    val hairStyle: CharacterHairStyle = CharacterHairStyle.SLICK,
    val hasGlasses: Boolean = false,
    val hasMask: Boolean = false,
    var aiTargetX: Float = 0f,
    var aiTargetY: Float = 0f,
    var aiMoveTimer: Float = 0f,
    var jumpHeight: Float = 0f,
    var jumpVel: Float = 0f,
    var isCrouched: Boolean = false,
    var walkPhase: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
    var dropState: DropState = DropState.LANDED,
    var altitude: Float = 0f,
    var hasWeapon: Boolean = true,
    var plannedEjectProgress: Float = 0.25f,
    var parachuteDriftAngle: Float = 0f,
    var parachuteGlideSpeed: Float = 185f,
    var lootDelayTimer: Float = 0f,
    var aiReactionTimer: Float = 0.8f,
    var aiBurstShotsLeft: Int = 3,
    var aiBurstPauseTimer: Float = 0f,
    var inVehicleId: Int? = null
)

data class Projectile(
    val id: Int,
    val ownerId: Int,
    val isFriendlyTeam: Boolean,
    var x: Float,
    var y: Float,
    var z: Float = 26f,
    val vx: Float,
    val vy: Float,
    val vz: Float = 0f,
    val damage: Int,
    var remainingDist: Float,
    val color: Color,
    val isHeadshot: Boolean = false
)

data class FloatingHitText(
    val id: Int,
    val x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var ttl: Float = 0.75f
)

data class MatchHudSnapshot(
    val hp: Int,
    val maxHp: Int,
    val armor: Int,
    val ammo: Int,
    val magSize: Int,
    val isReloading: Boolean,
    val medkits: Int,
    val glooWalls: Int,
    val kills: Int,
    val damage: Int,
    val aliveCount: Int,
    val totalCount: Int,
    val csYouScore: Int,
    val csEnemyScore: Int,
    val csRound: Int,
    val csCash: Int,
    val showCsShop: Boolean,
    val weaponName: String,
    val skillName: String,
    val skillCooldownSec: Int,
    val skillActive: Boolean,
    val zoneWarning: Boolean,
    val dropTimerSec: Float,
    val killFeedBanner: String?,
    val matchFinished: Boolean,
    val placement: Int,
    val roundsWon: Int,
    val isCrouched: Boolean = false,
    val isScoped: Boolean = false,
    val currentPoiName: String = "BERMUDA",
    val hitMarkerActive: Boolean = false,
    val waypointActive: Boolean = false,
    val dropState: DropState = DropState.LANDED,
    val hasWeapon: Boolean = true,
    val planeProgress: Float = 0f,
    val inVehicleName: String? = null,
    val inVehicleHp: Int = 0,
    val inVehicleMaxHp: Int = 0,
    val inVehicleSpeedKmh: Int = 0,
    val nearbyVehicleName: String? = null
)

class BattleEngine(
    val mode: GameModeType,
    val playerName: String,
    val bundleId: String,
    val equippedWeaponId: String,
    val characterId: String = "char_kairo"
) {
    val worldWidth: Float = when (mode) {
        GameModeType.BR_RANKED -> 4200f
        GameModeType.CS_RANKED -> 1650f
        GameModeType.LONE_WOLF -> 1280f
        GameModeType.TRAINING -> 1600f
    }
    val worldHeight: Float = when (mode) {
        GameModeType.BR_RANKED -> 4200f
        GameModeType.CS_RANKED -> 1050f
        GameModeType.LONE_WOLF -> 920f
        GameModeType.TRAINING -> 1050f
    }

    private var nextId = 100
    val mapPois = mutableListOf<MapPoi>()
    val obstacles = mutableListOf<ObstacleRect>()
    val glooWalls = mutableListOf<GlooWallObj>()
    val lootDrops = mutableListOf<LootDrop>()
    val vehicles = mutableListOf<VehicleObj>()
    val combatants = mutableListOf<Combatant>()
    val projectiles = mutableListOf<Projectile>()
    val hitTexts = mutableListOf<FloatingHitText>()

    // BR Drop Plane Path across expanded Bermuda island
    val planeStartX = 280f
    val planeStartY = 340f
    val planeEndX = 3920f
    val planeEndY = 3860f
    var planeProgress = 0f
    var planeX = planeStartX
    var planeY = planeStartY
    val planeAngle = atan2(planeEndY - planeStartY, planeEndX - planeStartX)
    val planeAltitude = 460f

    var zoneCenterX = worldWidth / 2f
    var zoneCenterY = worldHeight / 2f
    var zoneRadius = if (mode == GameModeType.BR_RANKED) 2620f else 2000f
    var nextZoneCenterX = worldWidth * 0.52f
    var nextZoneCenterY = worldHeight * 0.48f
    var nextZoneRadius = if (mode == GameModeType.BR_RANKED) 1180f else 2000f
    private val minZoneRadius = 260f

    private val character = GameCatalog.characterById(characterId)
    private val bundle = GameCatalog.bundleById(bundleId)
    private val starterWeapon = GameCatalog.weaponById(equippedWeaponId)

    var medkits = (if (mode == GameModeType.CS_RANKED) 2 else 2) + if (character.id == "char_dimitri") 1 else 0
    var glooCount = (if (mode == GameModeType.CS_RANKED) 2 else 2) + if (character.id == "char_vex") 1 else 0
    var kills = 0
    var totalDamage = 0
    var csYouScore = 0
    var csEnemyScore = 0
    var csRound = 1
    var csCash = 950
    var showCsShop = mode == GameModeType.CS_RANKED
    var dropTimerSec = 0f
    var killFeedBanner: String? = null
    private var killFeedTimer = 0f

    var isScoped = false
    var hitMarkerTimer = 0f
    var mapWaypointX: Float? = null
    var mapWaypointY: Float? = null

    var skillCooldown = 0f
    var skillActiveTimer = 0f
    private var passiveRegenTick = 0f

    var matchFinished = false
    var finalPlacement = 1

    private val maxPlayerHp = when {
        character.id == "char_valkyrie" -> 120f
        bundle.id == "bundle_shadow_kitsune" || bundle.id == "bundle_spider_stealth" -> 115f
        else -> 100f
    }
    private val startArmor = when (character.id) {
        "char_valkyrie" -> 75f
        "char_vex" -> 60f
        else -> 25f
    }
    private val moveSpeedBonus =
        (when (bundle.id) {
            "bundle_iron_spider" -> 1.12f
            "bundle_spider_symbiote", "bundle_spider_2099" -> 1.10f
            "bundle_frost" -> 1.08f
            else -> 1.0f
        }) *
            (if (character.id == "char_rika") 1.18f else if (character.id == "char_spiderman") 1.15f else 1.0f)
    private val fireRateBonus =
        (if (bundle.id == "bundle_cyber_striker") 0.92f else 1.0f) *
            (if (character.id == "char_sora") 0.85f else 1.0f)
    private val reloadBonus = when (bundle.id) {
        "bundle_ghost_spider" -> 0.86f
        "bundle_neon_skater" -> 0.85f
        else -> 1.0f
    }
    private val medkitHeal = when {
        character.id == "char_dimitri" -> 60f
        bundle.id == "bundle_desert_ranger" || bundle.id == "bundle_scarlet_spider" -> 52f
        else -> 42f
    }
    private val rangeMult = if (character.id == "char_luna") 1.20f else 1.0f
    private val headshotChance = if (character.id == "char_nova") 0.30f else 0.18f

    init {
        buildMapPois()
        buildMapObstacles()
        setupRoundOrMatch(resetScores = true)
    }

    val player: Combatant
        get() = combatants.first { it.isPlayer }

    private fun buildMapPois() {
        mapPois.clear()
        when (mode) {
            GameModeType.BR_RANKED -> {
                mapPois.addAll(
                    listOf(
                        MapPoi("OBSERVATORY", 620f, 640f, isMajor = true),
                        MapPoi("BULLSEYE", 1220f, 880f, isMajor = false),
                        MapPoi("SHIPYARD", 1980f, 560f, isMajor = true),
                        MapPoi("MILL", 3360f, 700f, isMajor = true),
                        MapPoi("GRAVEYARD", 960f, 1520f, isMajor = false),
                        MapPoi("CLOCK TOWER", 1460f, 2080f, isMajor = true),
                        MapPoi("PEAK", 2200f, 2060f, isMajor = true),
                        MapPoi("CAPE TOWN", 3440f, 1980f, isMajor = true),
                        MapPoi("POCHINOK", 760f, 3240f, isMajor = true),
                        MapPoi("BIMA SAKTI", 2140f, 2960f, isMajor = true),
                        MapPoi("KOTA TUA", 1420f, 3560f, isMajor = false),
                        MapPoi("MARS ELECTRIC", 2680f, 3660f, isMajor = false),
                        MapPoi("FACTORY", 3420f, 3320f, isMajor = true)
                    )
                )
            }
            GameModeType.CS_RANKED -> {
                mapPois.addAll(
                    listOf(
                        MapPoi("ALPHA SPAWN", 210f, worldHeight / 2f),
                        MapPoi("CLOCK TOWER", worldWidth / 2f, worldHeight / 2f),
                        MapPoi("OMEGA SPAWN", worldWidth - 210f, worldHeight / 2f)
                    )
                )
            }
            GameModeType.LONE_WOLF -> {
                mapPois.add(MapPoi("IRON CAGE", worldWidth / 2f, worldHeight / 2f))
            }
            GameModeType.TRAINING -> {
                mapPois.add(MapPoi("TRAINING GROUND", worldWidth / 2f, worldHeight / 2f))
            }
        }
    }

    private fun buildMapObstacles() {
        obstacles.clear()
        when (mode) {
            GameModeType.BR_RANKED -> {
                val fixed = listOf(
                    // OBSERVATORY Compound
                    ObstacleRect(490f, 520f, 195f, 130f, height = 148f, isTower = true, wallColor = Color(0xFF5D6B7D), roofColor = Color(0xFF33475E)),
                    ObstacleRect(725f, 560f, 125f, 105f, height = 88f, wallColor = Color(0xFF7D6C56), roofColor = Color(0xFF9C6644)),
                    ObstacleRect(520f, 710f, 140f, 95f, height = 76f, wallColor = Color(0xFF6B5C4D), roofColor = Color(0xFF8C4634)),
                    // BULLSEYE Compound
                    ObstacleRect(1130f, 800f, 145f, 110f, height = 92f, wallColor = Color(0xFF6E655B), roofColor = Color(0xFF8E4D36)),
                    ObstacleRect(1310f, 840f, 100f, 95f, height = 68f, wallColor = Color(0xFF5A6574), roofColor = Color(0xFF3A495E)),
                    // SHIPYARD Compound
                    ObstacleRect(1840f, 440f, 220f, 125f, height = 112f, wallColor = Color(0xFF4F6478), roofColor = Color(0xFF2B4C7E)),
                    ObstacleRect(2100f, 470f, 130f, 95f, height = 78f, wallColor = Color(0xFF9E5A36), roofColor = Color(0xFF6E3820)),
                    ObstacleRect(1880f, 620f, 170f, 100f, height = 82f, wallColor = Color(0xFF4B6B7C), roofColor = Color(0xFF2B4252)),
                    // MILL Compound
                    ObstacleRect(3210f, 580f, 210f, 135f, height = 122f, wallColor = Color(0xFF6B5B4B), roofColor = Color(0xFF8C4A32)),
                    ObstacleRect(3460f, 620f, 130f, 105f, height = 86f, wallColor = Color(0xFF73624D), roofColor = Color(0xFF9E6B42)),
                    ObstacleRect(3260f, 760f, 150f, 110f, height = 94f, wallColor = Color(0xFF5B6675), roofColor = Color(0xFF7A442E)),
                    // GRAVEYARD Compound
                    ObstacleRect(860f, 1420f, 160f, 120f, height = 104f, wallColor = Color(0xFF5E5863), roofColor = Color(0xFF443B4A)),
                    ObstacleRect(1060f, 1480f, 115f, 95f, height = 74f, wallColor = Color(0xFF776C5D), roofColor = Color(0xFF8C4638)),
                    // CLOCK TOWER Compound
                    ObstacleRect(1375f, 1980f, 150f, 150f, height = 245f, isTower = true, wallColor = Color(0xFF6F665E), roofColor = Color(0xFF964234)),
                    ObstacleRect(1570f, 2000f, 140f, 110f, height = 96f, wallColor = Color(0xFF7A6D5C), roofColor = Color(0xFF8F4938)),
                    ObstacleRect(1220f, 2140f, 130f, 105f, height = 88f, wallColor = Color(0xFF646C7A), roofColor = Color(0xFF3D4B61)),
                    // PEAK Grand Mansion & Compound
                    ObstacleRect(2100f, 1960f, 200f, 155f, height = 162f, wallColor = Color(0xFF646C7A), roofColor = Color(0xFF8E3B2E)),
                    ObstacleRect(2340f, 1980f, 125f, 110f, height = 102f, wallColor = Color(0xFF786855), roofColor = Color(0xFF9A5A3A)),
                    ObstacleRect(2020f, 2170f, 145f, 110f, height = 94f, wallColor = Color(0xFF586575), roofColor = Color(0xFF39495E)),
                    ObstacleRect(2230f, 2210f, 130f, 100f, height = 86f, wallColor = Color(0xFF7D6B56), roofColor = Color(0xFFA25236)),
                    // CAPE TOWN Compound
                    ObstacleRect(3310f, 1870f, 175f, 125f, height = 106f, wallColor = Color(0xFF7E6B58), roofColor = Color(0xFFA84C35)),
                    ObstacleRect(3520f, 1910f, 135f, 110f, height = 88f, wallColor = Color(0xFF626E7D), roofColor = Color(0xFF364B63)),
                    ObstacleRect(3360f, 2050f, 150f, 105f, height = 82f, wallColor = Color(0xFF746654), roofColor = Color(0xFF914E34)),
                    // POCHINOK Village
                    ObstacleRect(640f, 3140f, 165f, 120f, height = 98f, wallColor = Color(0xFF7A6D5C), roofColor = Color(0xFF914334)),
                    ObstacleRect(840f, 3190f, 125f, 100f, height = 78f, wallColor = Color(0xFF6E6254), roofColor = Color(0xFF7D5338)),
                    ObstacleRect(690f, 3310f, 145f, 105f, height = 84f, wallColor = Color(0xFF5E6876), roofColor = Color(0xFF425268)),
                    // BIMA SAKTI Strip & Central Tower
                    ObstacleRect(2050f, 2860f, 160f, 135f, height = 215f, isTower = true, wallColor = Color(0xFF566070), roofColor = Color(0xFF3E4A5C)),
                    ObstacleRect(2250f, 2890f, 150f, 115f, height = 102f, wallColor = Color(0xFF6F655A), roofColor = Color(0xFF8C4634)),
                    ObstacleRect(1890f, 2940f, 130f, 105f, height = 90f, wallColor = Color(0xFF7A6B58), roofColor = Color(0xFF98523A)),
                    // KOTA TUA Town
                    ObstacleRect(1320f, 3460f, 165f, 120f, height = 96f, wallColor = Color(0xFF766757), roofColor = Color(0xFF964B34)),
                    ObstacleRect(1520f, 3510f, 125f, 105f, height = 84f, wallColor = Color(0xFF5B6878), roofColor = Color(0xFF384A5E)),
                    // MARS ELECTRIC Hangars
                    ObstacleRect(2560f, 3550f, 210f, 130f, height = 114f, wallColor = Color(0xFF4E5B6B), roofColor = Color(0xFF2B4666)),
                    ObstacleRect(2800f, 3600f, 135f, 105f, height = 84f, wallColor = Color(0xFF6B5F52), roofColor = Color(0xFF8A4E33)),
                    // FACTORY Industrial Complex
                    ObstacleRect(3260f, 3200f, 235f, 150f, height = 138f, wallColor = Color(0xFF4E5968), roofColor = Color(0xFF7A442E)),
                    ObstacleRect(3535f, 3250f, 150f, 120f, height = 102f, wallColor = Color(0xFF606875), roofColor = Color(0xFF8B3F2E)),
                    ObstacleRect(3320f, 3400f, 165f, 115f, height = 96f, wallColor = Color(0xFF565E6B), roofColor = Color(0xFF3C4959))
                )
                obstacles.addAll(fixed)
                repeat(48) {
                    val tx = Random.nextFloat() * (worldWidth - 320f) + 160f
                    val ty = Random.nextFloat() * (worldHeight - 320f) + 160f
                    if (obstacles.none { hypot(it.x - tx, it.y - ty) < 170f }) {
                        obstacles.add(ObstacleRect(tx, ty, 60f, 60f, isTree = true, height = 128f))
                    }
                }
            }
            GameModeType.CS_RANKED, GameModeType.LONE_WOLF -> {
                val cx = worldWidth / 2f
                val cy = worldHeight / 2f
                obstacles.addAll(
                    listOf(
                        ObstacleRect(cx - 65f, cy - 70f, 130f, 140f, height = 160f, isTower = true, wallColor = Color(0xFF606878), roofColor = Color(0xFF8C4134)),
                        ObstacleRect(cx - 320f, cy - 210f, 120f, 95f, height = 88f, wallColor = Color(0xFF6E6153), roofColor = Color(0xFF8F5838)),
                        ObstacleRect(cx + 200f, cy - 210f, 120f, 95f, height = 88f, wallColor = Color(0xFF6E6153), roofColor = Color(0xFF8F5838)),
                        ObstacleRect(cx - 320f, cy + 115f, 120f, 95f, height = 88f, wallColor = Color(0xFF566375), roofColor = Color(0xFF3C4B61)),
                        ObstacleRect(cx + 200f, cy + 115f, 120f, 95f, height = 88f, wallColor = Color(0xFF566375), roofColor = Color(0xFF3C4B61)),
                        ObstacleRect(cx - 490f, cy - 45f, 90f, 90f, height = 70f, wallColor = Color(0xFF726453), roofColor = Color(0xFF945136)),
                        ObstacleRect(cx + 400f, cy - 45f, 90f, 90f, height = 70f, wallColor = Color(0xFF726453), roofColor = Color(0xFF945136))
                    )
                )
            }
            GameModeType.TRAINING -> {
                obstacles.addAll(
                    listOf(
                        ObstacleRect(360f, 220f, 110f, 140f, height = 96f, wallColor = Color(0xFF6C5F4E), roofColor = Color(0xFF9E6B42)),
                        ObstacleRect(360f, 540f, 110f, 140f, height = 96f, wallColor = Color(0xFF6C5F4E), roofColor = Color(0xFF9E6B42)),
                        ObstacleRect(840f, 180f, 130f, 120f, height = 148f, isTower = true, wallColor = Color(0xFF535E6E), roofColor = Color(0xFF39475C)),
                        ObstacleRect(1140f, 380f, 140f, 130f, height = 94f, wallColor = Color(0xFF5D6A7B), roofColor = Color(0xFF8B4333))
                    )
                )
            }
        }
    }

    private fun setupRoundOrMatch(resetScores: Boolean) {
        combatants.clear()
        projectiles.clear()
        glooWalls.clear()
        hitTexts.clear()
        lootDrops.clear()
        vehicles.clear()

        if (resetScores) {
            kills = 0
            totalDamage = 0
            csYouScore = 0
            csEnemyScore = 0
            csRound = 1
        }

        when (mode) {
            GameModeType.BR_RANKED -> {
                planeProgress = 0.05f
                planeX = planeStartX + (planeEndX - planeStartX) * planeProgress
                planeY = planeStartY + (planeEndY - planeStartY) * planeProgress

                // ALL 25 combatants start INSIDE THE PLANE with NO GUNS until they land and loot!
                combatants.add(
                    Combatant(
                        id = 1,
                        name = playerName,
                        isPlayer = true,
                        isFriendly = true,
                        x = planeX,
                        y = planeY,
                        angle = planeAngle,
                        hp = maxPlayerHp,
                        maxHp = maxPlayerHp,
                        armor = startArmor,
                        weapon = starterWeapon,
                        ammoInMag = 0,
                        bodyColor = bundle.primaryColor,
                        accentColor = character.accentColor,
                        bundleId = bundle.id,
                        skinTone = character.skinTone,
                        hairColor = character.hairColor,
                        hairStyle = character.hairStyle,
                        hasGlasses = character.hasGlasses,
                        hasMask = character.hasMask,
                        dropState = DropState.IN_PLANE,
                        altitude = planeAltitude,
                        hasWeapon = false
                    )
                )
                val botNames = listOf(
                    "Viper_NPC", "KobraX", "NinjaBot", "AlokNPC", "ChronoBot",
                    "KellyDash", "Hayato99", "MocoSpy", "WukongPro", "SkylerZ",
                    "Tatsuya", "OrionMax", "JotaAce", "Sonia77", "Dimitri",
                    "RydenX", "WolfKing", "Shadow99", "BlazeOp", "ApexScout",
                    "Kitsune", "TitanPro", "DeltaOps", "Stormer"
                )
                val npcPool = GameCatalog.characters.filter { it.hairStyle != CharacterHairStyle.SPIDER_MASK }
                botNames.forEachIndexed { idx, bName ->
                    val botChar = npcPool[idx % npcPool.size]
                    val ejectT = 0.07f + (idx.toFloat() / botNames.size) * 0.84f + Random.nextFloat() * 0.04f
                    val driftAngle = (idx * 1.17f + Random.nextFloat() * 0.9f) % (2f * PI.toFloat())
                    val glideSpeed = 145f + Random.nextFloat() * 145f
                    combatants.add(
                        Combatant(
                            id = 10 + idx,
                            name = bName,
                            isPlayer = false,
                            isFriendly = false,
                            x = planeX,
                            y = planeY,
                            angle = driftAngle,
                            hp = 85f,
                            maxHp = 85f,
                            armor = 15f,
                            weapon = GameCatalog.weapons.first(),
                            ammoInMag = 0,
                            bodyColor = botChar.jacketColor,
                            accentColor = botChar.accentColor,
                            skinTone = botChar.skinTone,
                            hairColor = botChar.hairColor,
                            hairStyle = botChar.hairStyle,
                            hasGlasses = botChar.hasGlasses,
                            hasMask = botChar.hasMask,
                            dropState = DropState.IN_PLANE,
                            altitude = planeAltitude,
                            hasWeapon = false,
                            plannedEjectProgress = ejectT.coerceIn(0.06f, 0.92f),
                            parachuteDriftAngle = driftAngle,
                            parachuteGlideSpeed = glideSpeed,
                            lootDelayTimer = 3.2f + Random.nextFloat() * 4.5f,
                            aiReactionTimer = 0.7f + Random.nextFloat() * 0.6f,
                            aiBurstShotsLeft = 2 + Random.nextInt(2),
                            aiBurstPauseTimer = 0.6f + Random.nextFloat() * 0.8f
                        )
                    )
                }

                // Scatter Weapon & Supply Loot Crates around every Bermuda POI + open map
                mapPois.forEach { poi ->
                    repeat(5) { i ->
                        val ang = i * (PI.toFloat() / 2.5f) + Random.nextFloat() * 0.5f
                        val rad = 95f + Random.nextFloat() * 125f
                        val pos = findSafeSpawn(poi.x + cos(ang) * rad, poi.y + sin(ang) * rad)
                        lootDrops.add(
                            LootDrop(
                                id = nextId++,
                                x = pos.x,
                                y = pos.y,
                                type = if (i < 3) LootType.WEAPON else listOf(LootType.ARMOR, LootType.MEDKIT, LootType.GLOO_WALL).random(),
                                weaponId = if (i < 3) GameCatalog.weapons.random().id else null
                            )
                        )
                    }
                }
                repeat(40) {
                    val lx = Random.nextFloat() * (worldWidth - 300f) + 150f
                    val ly = Random.nextFloat() * (worldHeight - 300f) + 150f
                    val pos = findSafeSpawn(lx, ly)
                    val lType = if (it % 2 == 0) LootType.WEAPON else listOf(LootType.MEDKIT, LootType.ARMOR, LootType.GLOO_WALL, LootType.GOLD_CRATE).random()
                    lootDrops.add(
                        LootDrop(
                            id = nextId++,
                            x = pos.x,
                            y = pos.y,
                            type = lType,
                            weaponId = if (lType == LootType.WEAPON) GameCatalog.weapons.random().id else null
                        )
                    )
                }

                // Spawn drivable Vehicles along Bermuda highways and major POIs
                val vehicleSpawns = listOf(
                    Triple(VehicleType.SPORTS_CAR, 1980f, 1980f),
                    Triple(VehicleType.MONSTER_TRUCK, 1520f, 2240f),
                    Triple(VehicleType.TACTICAL_JEEP, 2060f, 2780f),
                    Triple(VehicleType.CYBER_BIKE, 840f, 760f),
                    Triple(VehicleType.SPORTS_CAR, 2050f, 740f),
                    Triple(VehicleType.TACTICAL_JEEP, 3150f, 820f),
                    Triple(VehicleType.MONSTER_TRUCK, 3260f, 2040f),
                    Triple(VehicleType.CYBER_BIKE, 940f, 3120f),
                    Triple(VehicleType.SPORTS_CAR, 3160f, 3420f),
                    Triple(VehicleType.TACTICAL_JEEP, 2450f, 3500f)
                )
                vehicleSpawns.forEachIndexed { idx, (vType, vx, vy) ->
                    val safe = findSafeSpawn(vx, vy)
                    vehicles.add(
                        VehicleObj(
                            id = nextId++,
                            type = vType,
                            x = safe.x,
                            y = safe.y,
                            angle = (idx * 0.75f) % (2f * PI.toFloat())
                        )
                    )
                }
            }
            GameModeType.CS_RANKED -> {
                combatants.add(
                    Combatant(
                        id = 1,
                        name = playerName,
                        isPlayer = true,
                        isFriendly = true,
                        x = 140f,
                        y = worldHeight / 2f,
                        angle = 0f,
                        hp = maxPlayerHp,
                        maxHp = maxPlayerHp,
                        armor = startArmor,
                        weapon = starterWeapon,
                        ammoInMag = starterWeapon.magSize,
                        bodyColor = bundle.primaryColor,
                        accentColor = character.accentColor,
                        bundleId = bundle.id,
                        skinTone = character.skinTone,
                        hairColor = character.hairColor,
                        hairStyle = character.hairStyle,
                        hasGlasses = character.hasGlasses,
                        hasMask = character.hasMask
                    )
                )
                val csAllyPool = GameCatalog.characters.filter { it.hairStyle != CharacterHairStyle.SPIDER_MASK }
                listOf("Ally_Rika", "Ally_Kairo", "Ally_Kenji").forEachIndexed { idx, name ->
                    val allyChar = csAllyPool[idx % csAllyPool.size]
                    combatants.add(
                        Combatant(
                            id = 2 + idx,
                            name = name,
                            isPlayer = false,
                            isFriendly = true,
                            x = 150f,
                            y = 190f + idx * 240f,
                            hp = 92f,
                            maxHp = 92f,
                            armor = 30f,
                            weapon = GameCatalog.weapons.random(),
                            ammoInMag = 30,
                            bodyColor = SquadEmerald,
                            accentColor = DiamondCyan,
                            skinTone = allyChar.skinTone,
                            hairColor = allyChar.hairColor,
                            hairStyle = allyChar.hairStyle,
                            hasGlasses = allyChar.hasGlasses,
                            hasMask = allyChar.hasMask
                        )
                    )
                }
                listOf("Red_Viper", "Red_Cobra", "Red_Ghost", "Red_Titan").forEachIndexed { idx, name ->
                    val wpn = GameCatalog.weapons.random()
                    val enemyChar = csAllyPool[(idx + 4) % csAllyPool.size]
                    combatants.add(
                        Combatant(
                            id = 20 + idx,
                            name = name,
                            isPlayer = false,
                            isFriendly = false,
                            x = worldWidth - 150f,
                            y = 160f + idx * 190f,
                            angle = PI.toFloat(),
                            hp = 92f,
                            maxHp = 92f,
                            armor = 25f,
                            weapon = wpn,
                            ammoInMag = wpn.magSize,
                            bodyColor = BooyahCrimson,
                            accentColor = FlameOrange,
                            skinTone = enemyChar.skinTone,
                            hairColor = enemyChar.hairColor,
                            hairStyle = enemyChar.hairStyle
                        )
                    )
                }
            }
            GameModeType.LONE_WOLF -> {
                combatants.add(
                    Combatant(
                        id = 1,
                        name = playerName,
                        isPlayer = true,
                        isFriendly = true,
                        x = 150f,
                        y = worldHeight / 2f,
                        angle = 0f,
                        hp = maxPlayerHp,
                        maxHp = maxPlayerHp,
                        armor = startArmor + 15f,
                        weapon = starterWeapon,
                        ammoInMag = starterWeapon.magSize,
                        bodyColor = bundle.primaryColor,
                        accentColor = character.accentColor,
                        bundleId = bundle.id,
                        skinTone = character.skinTone,
                        hairColor = character.hairColor,
                        hairStyle = character.hairStyle,
                        hasGlasses = character.hasGlasses,
                        hasMask = character.hasMask
                    )
                )
                val bossWeapon = GameCatalog.weapons.random()
                val bossChar = GameCatalog.characters[2]
                combatants.add(
                    Combatant(
                        id = 30,
                        name = "DUEL_CHAMP",
                        isPlayer = false,
                        isFriendly = false,
                        x = worldWidth - 150f,
                        y = worldHeight / 2f,
                        angle = PI.toFloat(),
                        hp = 135f,
                        maxHp = 135f,
                        armor = 45f,
                        weapon = bossWeapon,
                        ammoInMag = bossWeapon.magSize,
                        bodyColor = BooyahCrimson,
                        accentColor = GoldCoin,
                        skinTone = bossChar.skinTone,
                        hairColor = bossChar.hairColor,
                        hairStyle = bossChar.hairStyle
                    )
                )
            }
            GameModeType.TRAINING -> {
                combatants.add(
                    Combatant(
                        id = 1,
                        name = playerName,
                        isPlayer = true,
                        isFriendly = true,
                        x = 180f,
                        y = worldHeight / 2f,
                        angle = 0f,
                        hp = maxPlayerHp,
                        maxHp = maxPlayerHp,
                        armor = 100f,
                        weapon = starterWeapon,
                        ammoInMag = starterWeapon.magSize,
                        bodyColor = bundle.primaryColor,
                        accentColor = character.accentColor,
                        bundleId = bundle.id,
                        skinTone = character.skinTone,
                        hairColor = character.hairColor,
                        hairStyle = character.hairStyle,
                        hasGlasses = character.hasGlasses,
                        hasMask = character.hasMask
                    )
                )
                repeat(5) { idx ->
                    spawnTrainingDummy(idx)
                }
                vehicles.add(
                    VehicleObj(
                        id = nextId++,
                        type = VehicleType.SPORTS_CAR,
                        x = 240f,
                        y = 760f,
                        angle = 0f
                    )
                )
                vehicles.add(
                    VehicleObj(
                        id = nextId++,
                        type = VehicleType.MONSTER_TRUCK,
                        x = 460f,
                        y = 820f,
                        angle = 0f
                    )
                )
            }
        }
    }

    private fun spawnTrainingDummy(slot: Int) {
        val wpn = GameCatalog.weapons.first()
        combatants.add(
            Combatant(
                id = 50 + nextId++,
                name = "TARGET_${slot + 1}",
                isPlayer = false,
                isFriendly = false,
                x = 640f + (slot % 2) * 260f,
                y = 140f + slot * 145f,
                hp = 70f,
                maxHp = 70f,
                armor = 0f,
                weapon = wpn,
                ammoInMag = 999,
                bodyColor = FlameOrange,
                accentColor = GoldCoin
            )
        )
    }

    private fun findSafeSpawn(x: Float, y: Float): Offset {
        var cx = x.coerceIn(70f, worldWidth - 70f)
        var cy = y.coerceIn(70f, worldHeight - 70f)
        obstacles.forEach { ob ->
            if (cx in (ob.x - 36f)..(ob.x + ob.w + 36f) && cy in (ob.y - 36f)..(ob.y + ob.h + 36f)) {
                cx = (ob.x - 45f).coerceIn(70f, worldWidth - 70f)
            }
        }
        return Offset(cx, cy)
    }

    fun ejectFromPlane() {
        val p = player
        if (p.dropState != DropState.IN_PLANE) return
        p.dropState = DropState.PARACHUTING
        p.altitude = planeAltitude
        killFeedBanner = "PARACHUTE DEPLOYED! STEER TOWARD A COMPOUND!"
        killFeedTimer = 2.6f
    }

    fun triggerJump() {
        val p = player
        if (p.dropState == DropState.IN_PLANE) {
            ejectFromPlane()
            return
        }
        if (!p.alive || p.dropState != DropState.LANDED || p.jumpHeight > 0.5f) return
        p.isCrouched = false
        p.jumpVel = 92f
    }

    fun toggleCrouch() {
        val p = player
        if (!p.alive || p.dropState != DropState.LANDED) return
        p.isCrouched = !p.isCrouched
    }

    fun toggleScope() {
        isScoped = !isScoped
    }

    fun setWaypoint(x: Float, y: Float) {
        mapWaypointX = x.coerceIn(40f, worldWidth - 40f)
        mapWaypointY = y.coerceIn(40f, worldHeight - 40f)
    }

    fun clearWaypoint() {
        mapWaypointX = null
        mapWaypointY = null
    }

    fun nearestEnterableVehicle(): VehicleObj? {
        val p = player
        if (!p.alive || p.dropState != DropState.LANDED || p.inVehicleId != null) return null
        return vehicles
            .filter { !it.destroyed && it.driverId == null }
            .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            ?.takeIf { hypot(it.x - p.x, it.y - p.y) <= 82f }
    }

    fun toggleVehicleDrive() {
        val p = player
        if (!p.alive || p.dropState != DropState.LANDED) return
        val currentVid = p.inVehicleId
        if (currentVid != null) {
            val v = vehicles.firstOrNull { it.id == currentVid }
            if (v != null) {
                v.driverId = null
                v.speed *= 0.25f
                val exitPos = findSafeSpawn(
                    v.x + cos(v.angle - 1.57f) * 52f,
                    v.y + sin(v.angle - 1.57f) * 52f
                )
                p.x = exitPos.x
                p.y = exitPos.y
                addHitText(p.x, p.y - 30f, "EXITED", TextPrimaryColor)
            }
            p.inVehicleId = null
        } else {
            val v = nearestEnterableVehicle() ?: return
            p.inVehicleId = v.id
            p.isCrouched = false
            isScoped = false
            v.driverId = p.id
            p.x = v.x
            p.y = v.y
            p.angle = v.angle
            addHitText(v.x, v.y - 34f, "DRIVING ${v.type.displayName}!", DiamondCyan)
        }
    }

    fun boostVehicle() {
        val p = player
        val vid = p.inVehicleId ?: return
        val v = vehicles.firstOrNull { it.id == vid && !it.destroyed } ?: return
        v.speed = (v.type.topSpeed * 1.24f)
        addHitText(v.x, v.y - 36f, "TURBO!", FlameOrange)
    }

    private val TextPrimaryColor = Color(0xFFF3F6FA)

    fun activateCharacterSkill() {
        val p = player
        if (!p.alive || skillCooldown > 0f) return
        skillCooldown = 14f
        skillActiveTimer = 5f
        when (character.id) {
            "char_spiderman" -> {
                glooCount++
                deployGlooWall()
                p.armor = (p.armor + 30f).coerceAtMost(100f)
                p.hp = (p.hp + 25f).coerceAtMost(p.maxHp)
                addHitText(p.x, p.y - 34f, "WEB SHIELD!", BooyahCrimson)
            }
            "char_ryder" -> {
                p.armor = (p.armor + 35f).coerceAtMost(100f)
                addHitText(p.x, p.y - 34f, "+35 ARMOR!", DiamondCyan)
            }
            "char_vex" -> {
                deployGlooWall()
                glooCount++
                p.armor = (p.armor + 25f).coerceAtMost(100f)
                addHitText(p.x, p.y - 34f, "TIME BARRIER!", DiamondCyan)
            }
            else -> {
                p.hp = (p.hp + 30f).coerceAtMost(p.maxHp)
                addHitText(p.x, p.y - 34f, "${character.skillName.uppercase()}!", GoldCoin)
            }
        }
    }

    fun csBuyWeapon(weapon: WeaponSkin): Boolean {
        if (!showCsShop || csCash < weapon.csPrice) return false
        csCash -= weapon.csPrice
        player.weapon = weapon
        player.ammoInMag = weapon.magSize
        player.isReloading = false
        player.hasWeapon = true
        return true
    }

    fun csBuyArmorAndGloo(): Boolean {
        if (!showCsShop || csCash < 400) return false
        csCash -= 400
        player.armor = 80f
        glooCount += 2
        medkits += 1
        return true
    }

    fun closeCsShop() {
        showCsShop = false
    }

    fun triggerReload() {
        val p = player
        if (!p.alive || !p.hasWeapon || p.isReloading || p.ammoInMag >= p.weapon.magSize) return
        p.isReloading = true
        p.reloadTimer = 1.25f * reloadBonus
    }

    fun useMedkit() {
        val p = player
        if (!p.alive || medkits <= 0 || p.hp >= p.maxHp) return
        medkits--
        p.hp = (p.hp + medkitHeal).coerceAtMost(p.maxHp)
        addHitText(p.x, p.y - 32f, "+${medkitHeal.toInt()} HP", SquadEmerald)
    }

    fun deployGlooWall() {
        val p = player
        if (!p.alive || glooCount <= 0) return
        glooCount--
        val gx = (p.x + cos(p.angle) * 62f).coerceIn(40f, worldWidth - 40f)
        val gy = (p.y + sin(p.angle) * 62f).coerceIn(40f, worldHeight - 40f)
        glooWalls.add(GlooWallObj(id = nextId++, x = gx, y = gy, angleRad = p.angle))
    }

    fun step(
        dtSec: Float,
        moveDirX: Float,
        moveDirY: Float,
        isFiring: Boolean,
        manualAimX: Float,
        manualAimY: Float,
        camYawRad: Float? = null
    ) {
        if (matchFinished) return
        val dt = dtSec.coerceIn(0.005f, 0.05f)

        if (killFeedTimer > 0f) {
            killFeedTimer -= dt
            if (killFeedTimer <= 0f) killFeedBanner = null
        }

        if (hitMarkerTimer > 0f) {
            hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)
        }

        if (showCsShop) return

        // Update BR Drop Plane & NPC Ejects
        if (mode == GameModeType.BR_RANKED && planeProgress < 1f) {
            planeProgress = (planeProgress + dt / 18f).coerceAtMost(1f)
            planeX = planeStartX + (planeEndX - planeStartX) * planeProgress
            planeY = planeStartY + (planeEndY - planeStartY) * planeProgress

            combatants.forEach { c ->
                if (c.dropState == DropState.IN_PLANE) {
                    c.x = planeX
                    c.y = planeY
                    c.altitude = planeAltitude
                    if (!c.isPlayer && planeProgress >= c.plannedEjectProgress) {
                        c.dropState = DropState.PARACHUTING
                    } else if (c.isPlayer && planeProgress >= 0.96f) {
                        ejectFromPlane()
                    }
                }
            }
        }

        if (skillCooldown > 0f) skillCooldown = (skillCooldown - dt).coerceAtLeast(0f)
        if (skillActiveTimer > 0f) skillActiveTimer = (skillActiveTimer - dt).coerceAtLeast(0f)

        if (character.id == "char_masterz" && player.alive && player.dropState == DropState.LANDED && player.hp < player.maxHp) {
            passiveRegenTick += dt
            if (passiveRegenTick >= 1f) {
                passiveRegenTick = 0f
                player.hp = (player.hp + 2f).coerceAtMost(player.maxHp)
            }
        }

        val glooIter = glooWalls.iterator()
        while (glooIter.hasNext()) {
            val g = glooIter.next()
            g.ttlSec -= dt
            if (g.ttlSec <= 0f || g.hp <= 0f) glooIter.remove()
        }

        val textIter = hitTexts.iterator()
        while (textIter.hasNext()) {
            val t = textIter.next()
            t.y -= 28f * dt
            t.ttl -= dt
            if (t.ttl <= 0f) textIter.remove()
        }

        combatants.forEach { c ->
            if (c.muzzleFlashTimer > 0f) {
                c.muzzleFlashTimer = (c.muzzleFlashTimer - dt).coerceAtLeast(0f)
            }
            if (c.jumpHeight > 0f || c.jumpVel != 0f) {
                c.jumpHeight += c.jumpVel * dt
                c.jumpVel -= 260f * dt
                if (c.jumpHeight <= 0f) {
                    c.jumpHeight = 0f
                    c.jumpVel = 0f
                }
            }
        }

        if (mode == GameModeType.BR_RANKED && zoneRadius > minZoneRadius && player.dropState == DropState.LANDED) {
            zoneRadius = (zoneRadius - 12f * dt).coerceAtLeast(minZoneRadius)
            zoneCenterX += (nextZoneCenterX - zoneCenterX) * 0.015f * dt
            zoneCenterY += (nextZoneCenterY - zoneCenterY) * 0.015f * dt
        }

        val p = player
        if (p.alive) {
            if (camYawRad != null && p.dropState != DropState.IN_PLANE) {
                p.angle = camYawRad
            }

            if (p.dropState == DropState.PARACHUTING) {
                val mag = hypot(moveDirX, moveDirY)
                val diveBoost = if (mag > 0.25f && moveDirY < -0.25f) 1.38f else 1.0f
                p.altitude = (p.altitude - 105f * diveBoost * dt).coerceAtLeast(0f)
                if (mag > 0.08f && camYawRad != null) {
                    val forward = -moveDirY / mag
                    val right = moveDirX / mag
                    val cosY = cos(camYawRad)
                    val sinY = sin(camYawRad)
                    val gx = forward * cosY - right * sinY
                    val gy = forward * sinY + right * cosY
                    p.x = (p.x + gx * 255f * dt).coerceIn(50f, worldWidth - 50f)
                    p.y = (p.y + gy * 255f * dt).coerceIn(50f, worldHeight - 50f)
                }
                if (p.altitude <= 0f) {
                    p.altitude = 0f
                    p.dropState = DropState.LANDED
                    val safe = findSafeSpawn(p.x, p.y)
                    p.x = safe.x
                    p.y = safe.y
                    killFeedBanner = if (!p.hasWeapon) "LANDED! GRAB A WEAPON CRATE!" else "LANDED!"
                    killFeedTimer = 2.6f
                }
            } else if (p.dropState == DropState.LANDED) {
                val activeVehicle = p.inVehicleId?.let { vid -> vehicles.firstOrNull { it.id == vid && !it.destroyed } }
                if (activeVehicle != null) {
                    val mag = hypot(moveDirX, moveDirY)
                    if (mag > 0.08f && camYawRad != null) {
                        val forward = -moveDirY / mag
                        val right = moveDirX / mag
                        val cosY = cos(camYawRad)
                        val sinY = sin(camYawRad)
                        val desiredDirX = forward * cosY - right * sinY
                        val desiredDirY = forward * sinY + right * cosY
                        val targetAngle = atan2(desiredDirY, desiredDirX)
                        val diff = normalizeAngle(targetAngle - activeVehicle.angle)
                        activeVehicle.angle = normalizeAngle(activeVehicle.angle + diff.coerceIn(-3.0f * dt, 3.0f * dt))
                        val targetSpd = activeVehicle.type.topSpeed * mag.coerceAtMost(1f)
                        activeVehicle.speed += (targetSpd - activeVehicle.speed) * (dt * 4.5f).coerceAtMost(1f)
                    } else {
                        activeVehicle.speed *= (1f - 3.2f * dt).coerceAtLeast(0f)
                    }

                    val stepDist = activeVehicle.speed * dt
                    val nx = (activeVehicle.x + cos(activeVehicle.angle) * stepDist).coerceIn(48f, worldWidth - 48f)
                    val ny = (activeVehicle.y + sin(activeVehicle.angle) * stepDist).coerceIn(48f, worldHeight - 48f)
                    if (!collidesWithObstacle(nx, activeVehicle.y, 28f)) {
                        activeVehicle.x = nx
                    } else {
                        activeVehicle.speed *= 0.45f
                    }
                    if (!collidesWithObstacle(activeVehicle.x, ny, 28f)) {
                        activeVehicle.y = ny
                    } else {
                        activeVehicle.speed *= 0.45f
                    }
                    activeVehicle.wheelSpinDeg += stepDist * 4.5f
                    p.x = activeVehicle.x
                    p.y = activeVehicle.y
                    p.angle = activeVehicle.angle

                    // Vehicle ramming collision against enemies
                    if (abs(activeVehicle.speed) > 155f) {
                        combatants.filter { it.alive && !it.isFriendly && it.dropState == DropState.LANDED && it.inVehicleId == null }.forEach { enemy ->
                            if (hypot(enemy.x - activeVehicle.x, enemy.y - activeVehicle.y) < 42f) {
                                val ramDmg = if (activeVehicle.type == VehicleType.MONSTER_TRUCK) 95f else 62f
                                enemy.hp -= ramDmg
                                totalDamage += ramDmg.toInt()
                                hitMarkerTimer = 0.16f
                                addHitText(enemy.x, enemy.y - 28f, "RAM -${ramDmg.toInt()}!", FlameOrange)
                                val pushAngle = atan2(enemy.y - activeVehicle.y, enemy.x - activeVehicle.x)
                                moveCombatant(enemy, cos(pushAngle) * 52f, sin(pushAngle) * 52f)
                                if (enemy.hp <= 0f) {
                                    eliminateCombatant(enemy, p)
                                }
                            }
                        }
                    }
                } else {
                    if (p.inVehicleId != null) p.inVehicleId = null
                    val mag = hypot(moveDirX, moveDirY)
                    if (mag > 0.08f) {
                        val nx: Float
                        val ny: Float
                        if (camYawRad != null) {
                            val forward = -moveDirY / mag
                            val right = moveDirX / mag
                            val cosY = cos(camYawRad)
                            val sinY = sin(camYawRad)
                            nx = forward * cosY - right * sinY
                            ny = forward * sinY + right * cosY
                        } else {
                            nx = moveDirX / mag
                            ny = moveDirY / mag
                            if (hypot(manualAimX, manualAimY) < 0.1f && !isFiring) {
                                p.angle = atan2(ny, nx)
                            }
                        }
                        val skillSpeed = if (skillActiveTimer > 0f) 1.22f else 1.0f
                        val crouchMult = if (p.isCrouched) 0.58f else 1.0f
                        val scopeMult = if (isScoped) 0.72f else 1.0f
                        val speed = 225f * moveSpeedBonus * skillSpeed * crouchMult * scopeMult * mag.coerceAtMost(1f)
                        moveCombatant(p, nx * speed * dt, ny * speed * dt)
                        p.walkPhase += dt * 11f * mag.coerceAtMost(1f)
                    }

                    val wx = mapWaypointX
                    val wy = mapWaypointY
                    if (wx != null && wy != null && hypot(wx - p.x, wy - p.y) < 50f) {
                        clearWaypoint()
                        addHitText(p.x, p.y - 32f, "WAYPOINT REACHED", GoldCoin)
                    }

                    // Player Looting
                    val lootIter = lootDrops.iterator()
                    while (lootIter.hasNext()) {
                        val drop = lootIter.next()
                        if (hypot(drop.x - p.x, drop.y - p.y) < 44f) {
                            when (drop.type) {
                                LootType.MEDKIT -> {
                                    medkits++
                                    addHitText(p.x, p.y - 30f, "+1 MEDKIT", SquadEmerald)
                                }
                                LootType.ARMOR -> {
                                    p.armor = (p.armor + 40f).coerceAtMost(100f)
                                    addHitText(p.x, p.y - 30f, "+ARMOR", DiamondCyan)
                                }
                                LootType.GLOO_WALL -> {
                                    glooCount++
                                    addHitText(p.x, p.y - 30f, "+1 GLOO", DiamondCyan)
                                }
                                LootType.GOLD_CRATE -> {
                                    addHitText(p.x, p.y - 30f, "+LOOT", GoldCoin)
                                }
                                LootType.WEAPON -> {
                                    drop.weaponId?.let { wId ->
                                        val newW = GameCatalog.weaponById(wId)
                                        if (!p.hasWeapon || newW.damage * newW.pelletCount >= p.weapon.damage * p.weapon.pelletCount) {
                                            p.hasWeapon = true
                                            p.weapon = newW
                                            p.ammoInMag = newW.magSize
                                            p.isReloading = false
                                            addHitText(p.x, p.y - 30f, newW.name, GoldCoin)
                                        }
                                    }
                                }
                            }
                            lootIter.remove()
                        }
                    }

                    if (camYawRad == null) {
                        if (hypot(manualAimX, manualAimY) > 0.2f) {
                            p.angle = atan2(manualAimY, manualAimX)
                        } else if (isFiring) {
                            val nearest = combatants
                                .filter { it.alive && !it.isFriendly && it.dropState == DropState.LANDED }
                                .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
                            if (nearest != null && hypot(nearest.x - p.x, nearest.y - p.y) < p.weapon.range * rangeMult * 1.15f) {
                                p.angle = atan2(nearest.y - p.y, nearest.x - p.x)
                            }
                        }
                    } else if (isFiring && p.hasWeapon) {
                        val maxCone = if (isScoped) 0.26f else 0.42f
                        val aimAssistTarget = combatants
                            .filter { it.alive && !it.isFriendly && it.dropState == DropState.LANDED }
                            .filter { enemy ->
                                val d = hypot(enemy.x - p.x, enemy.y - p.y)
                                if (d > p.weapon.range * rangeMult * 1.15f) return@filter false
                                val toEnemy = atan2(enemy.y - p.y, enemy.x - p.x)
                                abs(normalizeAngle(toEnemy - p.angle)) < maxCone
                            }
                            .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
                        if (aimAssistTarget != null) {
                            p.angle = atan2(aimAssistTarget.y - p.y, aimAssistTarget.x - p.x)
                        }
                    }

                    tickTimersAndFire(p, dt, shouldFire = isFiring && p.hasWeapon, isPlayer = true)
                }
            }
        }

        combatants.filter { !it.isPlayer && it.alive }.forEach { bot ->
            updateBotAi(bot, dt)
        }

        if (mode == GameModeType.BR_RANKED) {
            combatants.filter { it.alive && it.dropState == DropState.LANDED }.forEach { c ->
                val dist = hypot(c.x - zoneCenterX, c.y - zoneCenterY)
                if (dist > zoneRadius) {
                    c.hp -= (if (c.isPlayer) 5.5f else 8.5f) * dt
                    if (c.hp <= 0f) {
                        eliminateCombatant(c, killer = null)
                    }
                }
            }
        }

        updateProjectiles(dt)
        checkMatchOrRoundState()
    }

    private fun normalizeAngle(a: Float): Float {
        var r = a
        while (r > PI.toFloat()) r -= (2f * PI.toFloat())
        while (r < -PI.toFloat()) r += (2f * PI.toFloat())
        return r
    }

    private fun tickTimersAndFire(c: Combatant, dt: Float, shouldFire: Boolean, isPlayer: Boolean) {
        if (!c.hasWeapon) return
        if (c.fireCooldown > 0f) c.fireCooldown -= dt
        if (c.isReloading) {
            c.reloadTimer -= dt
            if (c.reloadTimer <= 0f) {
                c.isReloading = false
                c.ammoInMag = c.weapon.magSize
            }
            return
        }

        if (shouldFire && c.fireCooldown <= 0f) {
            if (c.ammoInMag <= 0) {
                c.isReloading = true
                c.reloadTimer = if (isPlayer) 1.25f * reloadBonus else 1.7f
                return
            }

            if (mode != GameModeType.TRAINING || !isPlayer) {
                c.ammoInMag--
            }
            val rateSec = (c.weapon.fireRateMs / 1000f) * if (isPlayer) fireRateBonus else 2.85f
            c.fireCooldown = rateSec
            c.muzzleFlashTimer = 0.08f

            val spreadFactor = if (isPlayer && isScoped) 0.45f else if (isPlayer) 1.0f else 2.4f
            val npcAimError = if (isPlayer) 0f else (Random.nextFloat() - 0.5f) * 0.28f
            repeat(c.weapon.pelletCount) {
                val jitter = (Random.nextFloat() - 0.5f) * c.weapon.spreadRad * 2f * spreadFactor
                val shotAngle = c.angle + npcAimError + jitter
                val speed = 880f
                val hsRate = if (isPlayer && isScoped) headshotChance + 0.10f else headshotChance
                val isHeadshot = isPlayer && Random.nextFloat() < hsRate
                val kenjiBoost = if (isPlayer && character.id == "char_kenji" && c.hp < c.maxHp * 0.65f) 1.22f else 1.0f
                val baseDmg = c.weapon.damage * kenjiBoost
                val dmg = if (isHeadshot) (baseDmg * 1.65f).toInt() else baseDmg.toInt()
                projectiles.add(
                    Projectile(
                        id = nextId++,
                        ownerId = c.id,
                        isFriendlyTeam = c.isFriendly,
                        x = c.x + cos(shotAngle) * 24f,
                        y = c.y + sin(shotAngle) * 24f,
                        z = if (c.isCrouched) 18f else 28f,
                        vx = cos(shotAngle) * speed,
                        vy = sin(shotAngle) * speed,
                        damage = if (isPlayer) dmg else (c.weapon.damage * 0.42f).toInt().coerceAtLeast(5),
                        remainingDist = c.weapon.range * if (isPlayer) rangeMult else 0.90f,
                        color = if (isHeadshot) GoldCoin else c.weapon.bulletColor,
                        isHeadshot = isHeadshot
                    )
                )
            }
        }
    }

    private fun updateBotAi(bot: Combatant, dt: Float) {
        if (bot.dropState == DropState.IN_PLANE) return

        if (bot.dropState == DropState.PARACHUTING) {
            bot.altitude = (bot.altitude - 98f * dt).coerceAtLeast(0f)
            bot.x = (bot.x + cos(bot.parachuteDriftAngle) * bot.parachuteGlideSpeed * dt).coerceIn(80f, worldWidth - 80f)
            bot.y = (bot.y + sin(bot.parachuteDriftAngle) * bot.parachuteGlideSpeed * dt).coerceIn(80f, worldHeight - 80f)
            bot.angle = bot.parachuteDriftAngle
            if (bot.altitude <= 0f) {
                bot.altitude = 0f
                bot.dropState = DropState.LANDED
                val safe = findSafeSpawn(bot.x, bot.y)
                bot.x = safe.x
                bot.y = safe.y
            }
            return
        }

        if (mode == GameModeType.TRAINING) {
            bot.aiMoveTimer += dt
            val dy = sin(bot.aiMoveTimer * 2.2f) * 95f * dt
            moveCombatant(bot, 0f, dy)
            bot.walkPhase += dt * 6f
            return
        }

        // Realistic Free Fire NPC grace period after landing before acquiring weapons
        if (!bot.hasWeapon) {
            if (bot.lootDelayTimer > 0f) {
                bot.lootDelayTimer -= dt
                bot.aiMoveTimer -= dt
                if (bot.aiMoveTimer <= 0f) {
                    val patrolAngle = Random.nextFloat() * (2f * PI.toFloat())
                    bot.aiTargetX = cos(patrolAngle)
                    bot.aiTargetY = sin(patrolAngle)
                    bot.angle = patrolAngle
                    bot.aiMoveTimer = 1.1f + Random.nextFloat() * 1.2f
                }
                moveCombatant(bot, bot.aiTargetX * 115f * dt, bot.aiTargetY * 115f * dt)
                bot.walkPhase += dt * 6.5f
                return
            }

            val weaponCrate = lootDrops
                .filter { it.type == LootType.WEAPON }
                .minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
            if (weaponCrate != null) {
                val aim = atan2(weaponCrate.y - bot.y, weaponCrate.x - bot.x)
                bot.angle = aim
                moveCombatant(bot, cos(aim) * 140f * dt, sin(aim) * 140f * dt)
                bot.walkPhase += dt * 7.5f
                if (hypot(weaponCrate.x - bot.x, weaponCrate.y - bot.y) < 42f) {
                    val wpn = GameCatalog.weaponById(weaponCrate.weaponId ?: GameCatalog.weapons.first().id)
                    bot.hasWeapon = true
                    bot.weapon = wpn
                    bot.ammoInMag = wpn.magSize
                    bot.aiReactionTimer = 0.85f + Random.nextFloat() * 0.65f
                    lootDrops.remove(weaponCrate)
                }
            }
            return
        }

        val enemies = combatants.filter { it.alive && it.isFriendly != bot.isFriendly && it.dropState == DropState.LANDED }
        val target = enemies.minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }

        bot.aiMoveTimer -= dt
        val distToZone = hypot(bot.x - zoneCenterX, bot.y - zoneCenterY)

        if (mode == GameModeType.BR_RANKED && distToZone > zoneRadius * 0.88f) {
            val zAngle = atan2(zoneCenterY - bot.y, zoneCenterX - bot.x)
            moveCombatant(bot, cos(zAngle) * 145f * dt, sin(zAngle) * 145f * dt)
            bot.angle = zAngle
            bot.walkPhase += dt * 8f
        } else if (target != null) {
            val dist = hypot(target.x - bot.x, target.y - bot.y)
            val aimAngle = atan2(target.y - bot.y, target.x - bot.x)
            bot.angle = aimAngle

            val desiredDist = bot.weapon.range * 0.68f
            if (dist > desiredDist) {
                moveCombatant(bot, cos(aimAngle) * 118f * dt, sin(aimAngle) * 118f * dt)
                bot.walkPhase += dt * 6.5f
            } else if (bot.aiMoveTimer <= 0f) {
                val strafeAngle = aimAngle + (if (Random.nextBoolean()) 1.57f else -1.57f)
                bot.aiTargetX = cos(strafeAngle)
                bot.aiTargetY = sin(strafeAngle)
                bot.aiMoveTimer = 0.9f + Random.nextFloat() * 1.1f
            } else {
                moveCombatant(bot, bot.aiTargetX * 92f * dt, bot.aiTargetY * 92f * dt)
                bot.walkPhase += dt * 5.8f
            }

            // Realistic NPC reaction delay + burst fire pauses instead of continuous rapid fire
            val hasLos = dist < bot.weapon.range * 0.95f && !hasObstacleBetween(bot.x, bot.y, target.x, target.y)
            var shouldFireNow = false
            if (hasLos) {
                if (bot.aiReactionTimer > 0f) {
                    bot.aiReactionTimer -= dt
                } else if (bot.aiBurstPauseTimer > 0f) {
                    bot.aiBurstPauseTimer -= dt
                    if (bot.aiBurstPauseTimer <= 0f) {
                        bot.aiBurstShotsLeft = 2 + Random.nextInt(2)
                    }
                } else if (bot.fireCooldown <= 0f && !bot.isReloading) {
                    shouldFireNow = true
                    bot.aiBurstShotsLeft--
                    if (bot.aiBurstShotsLeft <= 0) {
                        bot.aiBurstPauseTimer = 1.25f + Random.nextFloat() * 1.15f
                    }
                }
            } else {
                bot.aiReactionTimer = 0.75f + Random.nextFloat() * 0.55f
            }

            tickTimersAndFire(bot, dt, shouldFire = shouldFireNow, isPlayer = false)
        }
    }

    private fun moveCombatant(c: Combatant, dx: Float, dy: Float) {
        val nextX = (c.x + dx).coerceIn(28f, worldWidth - 28f)
        if (!collidesWithObstacle(nextX, c.y, 20f)) c.x = nextX
        val nextY = (c.y + dy).coerceIn(28f, worldHeight - 28f)
        if (!collidesWithObstacle(c.x, nextY, 20f)) c.y = nextY
    }

    private fun collidesWithObstacle(x: Float, y: Float, r: Float): Boolean {
        return obstacles.any { ob ->
            x + r > ob.x && x - r < ob.x + ob.w && y + r > ob.y && y - r < ob.y + ob.h
        }
    }

    private fun hasObstacleBetween(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        val steps = 6
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val px = x1 + (x2 - x1) * t
            val py = y1 + (y2 - y1) * t
            if (collidesWithObstacle(px, py, 2f)) return true
        }
        return false
    }

    private fun updateProjectiles(dt: Float) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            val stepX = b.vx * dt
            val stepY = b.vy * dt
            b.x += stepX
            b.y += stepY
            b.remainingDist -= hypot(stepX, stepY)

            if (b.remainingDist <= 0f || b.x < 0f || b.x > worldWidth || b.y < 0f || b.y > worldHeight) {
                iter.remove()
                continue
            }

            if (collidesWithObstacle(b.x, b.y, 3f)) {
                iter.remove()
                continue
            }

            val hitGloo = glooWalls.firstOrNull { hypot(it.x - b.x, it.y - b.y) < 34f }
            if (hitGloo != null) {
                hitGloo.hp -= b.damage
                addHitText(b.x, b.y, "BLOCK", DiamondCyan)
                iter.remove()
                continue
            }

            val hitVehicle = vehicles.firstOrNull { v ->
                !v.destroyed && v.driverId != b.ownerId && hypot(v.x - b.x, v.y - b.y) < 34f
            }
            if (hitVehicle != null) {
                hitVehicle.hp = (hitVehicle.hp - b.damage).coerceAtLeast(0f)
                if (hitVehicle.destroyed && hitVehicle.driverId == player.id) {
                    player.inVehicleId = null
                    hitVehicle.driverId = null
                    addHitText(hitVehicle.x, hitVehicle.y - 32f, "VEHICLE WRECKED!", BooyahCrimson)
                }
                iter.remove()
                continue
            }

            val victim = combatants.firstOrNull { c ->
                c.alive && c.dropState == DropState.LANDED && c.isFriendly != b.isFriendlyTeam && hypot(c.x - b.x, c.y - b.y) < 25f
            }
            if (victim != null) {
                var remainingDmg = b.damage.toFloat()
                if (victim.armor > 0f) {
                    val absorbed = (remainingDmg * 0.45f).coerceAtMost(victim.armor)
                    victim.armor -= absorbed
                    remainingDmg -= absorbed
                }
                victim.hp -= remainingDmg
                val killer = combatants.firstOrNull { it.id == b.ownerId }
                if (killer?.isPlayer == true) {
                    totalDamage += b.damage
                    hitMarkerTimer = 0.16f
                    addHitText(
                        victim.x,
                        victim.y - 24f,
                        if (b.isHeadshot) "HS -${b.damage}!" else "-${b.damage}",
                        if (b.isHeadshot) GoldCoin else Color.White
                    )
                }

                if (victim.hp <= 0f) {
                    eliminateCombatant(victim, killer)
                }
                iter.remove()
            }
        }
    }

    private fun eliminateCombatant(victim: Combatant, killer: Combatant?) {
        if (!victim.alive) return
        victim.alive = false
        victim.hp = 0f

        if (killer?.isPlayer == true) {
            kills++
            csCash += 350
            if (character.id == "char_orion") {
                player.hp = (player.hp + 14f).coerceAtMost(player.maxHp)
            }
            killFeedBanner = if (mode == GameModeType.TRAINING) {
                "TARGET DOWN! +22 GOLD"
            } else {
                "ELIMINATED ${victim.name}!"
            }
            killFeedTimer = 2.4f
        }

        if (mode == GameModeType.BR_RANKED) {
            lootDrops.add(
                LootDrop(
                    id = nextId++,
                    x = victim.x,
                    y = victim.y,
                    type = if (victim.hasWeapon) LootType.WEAPON else listOf(LootType.MEDKIT, LootType.ARMOR, LootType.GLOO_WALL).random(),
                    weaponId = if (victim.hasWeapon) victim.weapon.id else null
                )
            )
        } else if (mode == GameModeType.TRAINING && !victim.isPlayer) {
            spawnTrainingDummy(Random.nextInt(5))
        }
    }

    private fun checkMatchOrRoundState() {
        val p = player
        when (mode) {
            GameModeType.BR_RANKED -> {
                val aliveAll = combatants.count { it.alive }
                if (!p.alive) {
                    finalPlacement = (aliveAll + 1).coerceAtLeast(2)
                    matchFinished = true
                } else if (aliveAll <= 1) {
                    finalPlacement = 1
                    matchFinished = true
                }
            }
            GameModeType.CS_RANKED -> {
                val friendAlive = combatants.count { it.alive && it.isFriendly }
                val enemyAlive = combatants.count { it.alive && !it.isFriendly }
                if (friendAlive == 0 || enemyAlive == 0) {
                    if (enemyAlive == 0) {
                        csYouScore++
                        csCash += 1450
                    } else {
                        csEnemyScore++
                        csCash += 1100
                    }

                    if (csYouScore >= 2 || csEnemyScore >= 2) {
                        finalPlacement = if (csYouScore >= 2) 1 else 2
                        matchFinished = true
                    } else {
                        csRound++
                        val prevWeapon = p.weapon
                        setupRoundOrMatch(resetScores = false)
                        player.weapon = prevWeapon
                        player.ammoInMag = prevWeapon.magSize
                        showCsShop = true
                    }
                }
            }
            GameModeType.LONE_WOLF -> {
                val enemyAlive = combatants.count { it.alive && !it.isFriendly }
                if (!p.alive) {
                    finalPlacement = 2
                    matchFinished = true
                } else if (enemyAlive == 0) {
                    finalPlacement = 1
                    matchFinished = true
                }
            }
            GameModeType.TRAINING -> Unit
        }
    }

    private fun addHitText(x: Float, y: Float, text: String, color: Color) {
        hitTexts.add(FloatingHitText(id = nextId++, x = x, y = y, text = text, color = color))
    }

    fun nearestPoiName(x: Float, y: Float): String {
        return mapPois.minByOrNull { hypot(it.x - x, it.y - y) }?.name ?: "BERMUDA"
    }

    fun hudSnapshot(): MatchHudSnapshot {
        val p = player
        val distToZone = hypot(p.x - zoneCenterX, p.y - zoneCenterY)
        val activeV = p.inVehicleId?.let { vid -> vehicles.firstOrNull { it.id == vid && !it.destroyed } }
        val nearV = nearestEnterableVehicle()
        return MatchHudSnapshot(
            hp = p.hp.toInt().coerceAtLeast(0),
            maxHp = p.maxHp.toInt(),
            armor = p.armor.toInt().coerceAtLeast(0),
            ammo = if (p.hasWeapon) p.ammoInMag else 0,
            magSize = if (p.hasWeapon) p.weapon.magSize else 0,
            isReloading = p.isReloading,
            medkits = medkits,
            glooWalls = glooCount,
            kills = kills,
            damage = totalDamage,
            aliveCount = combatants.count { it.alive },
            totalCount = combatants.size,
            csYouScore = csYouScore,
            csEnemyScore = csEnemyScore,
            csRound = csRound,
            csCash = csCash,
            showCsShop = showCsShop,
            weaponName = if (p.hasWeapon) p.weapon.name else "UNARMED (FIND GUN)",
            skillName = character.skillName,
            skillCooldownSec = kotlin.math.ceil(skillCooldown.toDouble()).toInt(),
            skillActive = skillActiveTimer > 0f,
            zoneWarning = mode == GameModeType.BR_RANKED && p.dropState == DropState.LANDED && distToZone > zoneRadius,
            dropTimerSec = dropTimerSec,
            killFeedBanner = killFeedBanner,
            matchFinished = matchFinished,
            placement = finalPlacement,
            roundsWon = csYouScore,
            isCrouched = p.isCrouched,
            isScoped = isScoped,
            currentPoiName = nearestPoiName(p.x, p.y),
            hitMarkerActive = hitMarkerTimer > 0f,
            waypointActive = mapWaypointX != null,
            dropState = p.dropState,
            hasWeapon = p.hasWeapon,
            planeProgress = planeProgress,
            inVehicleName = activeV?.type?.displayName,
            inVehicleHp = activeV?.hp?.toInt()?.coerceAtLeast(0) ?: 0,
            inVehicleMaxHp = activeV?.maxHp?.toInt() ?: 0,
            inVehicleSpeedKmh = activeV?.let { (abs(it.speed) * 0.24f).toInt() } ?: 0,
            nearbyVehicleName = nearV?.type?.displayName
        )
    }
}
