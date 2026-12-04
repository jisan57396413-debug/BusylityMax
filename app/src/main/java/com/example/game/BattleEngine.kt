package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.data.GameCatalog
import com.example.data.GameModeType
import com.example.data.WeaponSkin
import com.example.ui.theme.BooyahCrimson
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.SquadEmerald
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class ObstacleRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val isTree: Boolean = false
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
    val skinTone: Color = Color(0xFFE0B08B),
    var aiTargetX: Float = 0f,
    var aiTargetY: Float = 0f,
    var aiMoveTimer: Float = 0f
)

data class Projectile(
    val id: Int,
    val ownerId: Int,
    val isFriendlyTeam: Boolean,
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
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
    val roundsWon: Int
)

class BattleEngine(
    val mode: GameModeType,
    val playerName: String,
    val bundleId: String,
    val equippedWeaponId: String,
    val characterId: String = "char_kairo"
) {
    val worldWidth: Float = when (mode) {
        GameModeType.BR_RANKED -> 2400f
        GameModeType.CS_RANKED -> 1300f
        GameModeType.LONE_WOLF -> 1050f
        GameModeType.TRAINING -> 1250f
    }
    val worldHeight: Float = when (mode) {
        GameModeType.BR_RANKED -> 2400f
        GameModeType.CS_RANKED -> 900f
        GameModeType.LONE_WOLF -> 800f
        GameModeType.TRAINING -> 850f
    }

    private var nextId = 100
    val obstacles = mutableListOf<ObstacleRect>()
    val glooWalls = mutableListOf<GlooWallObj>()
    val lootDrops = mutableListOf<LootDrop>()
    val combatants = mutableListOf<Combatant>()
    val projectiles = mutableListOf<Projectile>()
    val hitTexts = mutableListOf<FloatingHitText>()

    var zoneCenterX = worldWidth / 2f
    var zoneCenterY = worldHeight / 2f
    var zoneRadius = if (mode == GameModeType.BR_RANKED) 1480f else 1500f
    private val minZoneRadius = 210f

    private val character = GameCatalog.characterById(characterId)
    private val bundle = GameCatalog.bundleById(bundleId)
    private val starterWeapon = GameCatalog.weaponById(equippedWeaponId)

    var medkits = (if (mode == GameModeType.CS_RANKED) 2 else 3) + if (character.id == "char_dimitri") 1 else 0
    var glooCount = (if (mode == GameModeType.CS_RANKED) 2 else 3) + if (character.id == "char_vex") 1 else 0
    var kills = 0
    var totalDamage = 0
    var csYouScore = 0
    var csEnemyScore = 0
    var csRound = 1
    var csCash = 950
    var showCsShop = mode == GameModeType.CS_RANKED
    var dropTimerSec = if (mode == GameModeType.BR_RANKED) 1.5f else 0f
    var killFeedBanner: String? = null
    private var killFeedTimer = 0f

    var skillCooldown = 0f
    var skillActiveTimer = 0f
    private var passiveRegenTick = 0f

    var matchFinished = false
    var finalPlacement = 1

    private val maxPlayerHp = when {
        character.id == "char_valkyrie" -> 120f
        bundle.id == "bundle_shadow_kitsune" -> 115f
        else -> 100f
    }
    private val startArmor = when (character.id) {
        "char_valkyrie" -> 75f
        "char_vex" -> 60f
        else -> 35f
    }
    private val moveSpeedBonus =
        (if (bundle.id == "bundle_frost") 1.08f else 1.0f) *
            (if (character.id == "char_rika") 1.18f else 1.0f)
    private val fireRateBonus =
        (if (bundle.id == "bundle_cyber_striker") 0.92f else 1.0f) *
            (if (character.id == "char_sora") 0.85f else 1.0f)
    private val reloadBonus = if (bundle.id == "bundle_neon_skater") 0.85f else 1.0f
    private val medkitHeal = when {
        character.id == "char_dimitri" -> 60f
        bundle.id == "bundle_desert_ranger" -> 52f
        else -> 42f
    }
    private val rangeMult = if (character.id == "char_luna") 1.20f else 1.0f
    private val headshotChance = if (character.id == "char_nova") 0.30f else 0.18f

    init {
        buildMapObstacles()
        setupRoundOrMatch(resetScores = true)
    }

    val player: Combatant
        get() = combatants.first { it.isPlayer }

    private fun buildMapObstacles() {
        obstacles.clear()
        when (mode) {
            GameModeType.BR_RANKED -> {
                val fixed = listOf(
                    ObstacleRect(420f, 420f, 140f, 95f),
                    ObstacleRect(980f, 380f, 150f, 100f),
                    ObstacleRect(1660f, 480f, 140f, 95f),
                    ObstacleRect(620f, 1020f, 150f, 105f),
                    ObstacleRect(1140f, 1140f, 140f, 130f),
                    ObstacleRect(1680f, 1060f, 150f, 100f),
                    ObstacleRect(480f, 1740f, 145f, 105f),
                    ObstacleRect(1140f, 1820f, 155f, 100f),
                    ObstacleRect(1780f, 1740f, 140f, 110f)
                )
                obstacles.addAll(fixed)
                repeat(20) {
                    val tx = Random.nextFloat() * (worldWidth - 260f) + 130f
                    val ty = Random.nextFloat() * (worldHeight - 260f) + 130f
                    if (obstacles.none { hypot(it.x - tx, it.y - ty) < 160f }) {
                        obstacles.add(ObstacleRect(tx, ty, 62f, 62f, isTree = true))
                    }
                }
            }
            GameModeType.CS_RANKED, GameModeType.LONE_WOLF -> {
                val cx = worldWidth / 2f
                val cy = worldHeight / 2f
                obstacles.addAll(
                    listOf(
                        ObstacleRect(cx - 55f, cy - 60f, 110f, 120f),
                        ObstacleRect(cx - 260f, cy - 170f, 90f, 80f),
                        ObstacleRect(cx + 170f, cy - 170f, 90f, 80f),
                        ObstacleRect(cx - 260f, cy + 90f, 90f, 80f),
                        ObstacleRect(cx + 170f, cy + 90f, 90f, 80f)
                    )
                )
            }
            GameModeType.TRAINING -> {
                obstacles.addAll(
                    listOf(
                        ObstacleRect(340f, 260f, 80f, 120f),
                        ObstacleRect(340f, 520f, 80f, 120f),
                        ObstacleRect(760f, 360f, 70f, 130f)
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

        if (resetScores) {
            kills = 0
            totalDamage = 0
            csYouScore = 0
            csEnemyScore = 0
            csRound = 1
        }

        when (mode) {
            GameModeType.BR_RANKED -> {
                val pPos = findSafeSpawn(worldWidth / 2f, worldHeight / 2f)
                combatants.add(
                    Combatant(
                        id = 1,
                        name = playerName,
                        isPlayer = true,
                        isFriendly = true,
                        x = pPos.x,
                        y = pPos.y,
                        hp = maxPlayerHp,
                        maxHp = maxPlayerHp,
                        armor = startArmor,
                        weapon = starterWeapon,
                        ammoInMag = starterWeapon.magSize,
                        bodyColor = bundle.secondaryColor,
                        accentColor = character.accentColor,
                        skinTone = character.skinTone
                    )
                )
                // 24 distinct realistic AI opponents (25 total!)
                val botNames = listOf(
                    "Viper_FF", "KobraX", "NinjaBooyah", "AlokFan", "ChronoBot",
                    "KellyDash", "Hayato99", "MocoSpy", "WukongPro", "SkylerZ",
                    "Tatsuya", "OrionMax", "JotaAce", "Sonia77", "Dimitri",
                    "RydenX", "WolfKing", "Shadow99", "BlazeOp", "ApexScout",
                    "Kitsune", "TitanPro", "DeltaOps", "Stormer"
                )
                botNames.forEachIndexed { idx, bName ->
                    val angle = (idx.toFloat() / botNames.size) * (2f * PI.toFloat())
                    val dist = 420f + Random.nextFloat() * 640f
                    val rawX = (worldWidth / 2f + cos(angle) * dist).coerceIn(110f, worldWidth - 110f)
                    val rawY = (worldHeight / 2f + sin(angle) * dist).coerceIn(110f, worldHeight - 110f)
                    val pos = findSafeSpawn(rawX, rawY)
                    val wpn = GameCatalog.weapons.random()
                    val botChar = GameCatalog.characters[idx % GameCatalog.characters.size]
                    combatants.add(
                        Combatant(
                            id = 10 + idx,
                            name = bName,
                            isPlayer = false,
                            isFriendly = false,
                            x = pos.x,
                            y = pos.y,
                            hp = 85f,
                            maxHp = 85f,
                            armor = 22f,
                            weapon = wpn,
                            ammoInMag = wpn.magSize,
                            bodyColor = botChar.jacketColor,
                            accentColor = botChar.accentColor,
                            skinTone = botChar.skinTone
                        )
                    )
                }
                repeat(28) {
                    val lx = Random.nextFloat() * (worldWidth - 200f) + 100f
                    val ly = Random.nextFloat() * (worldHeight - 200f) + 100f
                    val pos = findSafeSpawn(lx, ly)
                    val lType = listOf(LootType.MEDKIT, LootType.ARMOR, LootType.GLOO_WALL, LootType.WEAPON, LootType.GOLD_CRATE).random()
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
                        hp = maxPlayerHp,
                        maxHp = maxPlayerHp,
                        armor = startArmor,
                        weapon = starterWeapon,
                        ammoInMag = starterWeapon.magSize,
                        bodyColor = bundle.secondaryColor,
                        accentColor = character.accentColor,
                        skinTone = character.skinTone
                    )
                )
                listOf("Ally_Rika", "Ally_Kairo", "Ally_Kenji").forEachIndexed { idx, name ->
                    val allyChar = GameCatalog.characters[idx]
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
                            skinTone = allyChar.skinTone
                        )
                    )
                }
                listOf("Red_Viper", "Red_Cobra", "Red_Ghost", "Red_Titan").forEachIndexed { idx, name ->
                    val wpn = GameCatalog.weapons.random()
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
                            accentColor = FlameOrange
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
                        hp = maxPlayerHp,
                        maxHp = maxPlayerHp,
                        armor = startArmor + 15f,
                        weapon = starterWeapon,
                        ammoInMag = starterWeapon.magSize,
                        bodyColor = bundle.secondaryColor,
                        accentColor = character.accentColor,
                        skinTone = character.skinTone
                    )
                )
                val bossWeapon = GameCatalog.weapons.random()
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
                        accentColor = GoldCoin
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
                        hp = maxPlayerHp,
                        maxHp = maxPlayerHp,
                        armor = 100f,
                        weapon = starterWeapon,
                        ammoInMag = starterWeapon.magSize,
                        bodyColor = bundle.secondaryColor,
                        accentColor = character.accentColor,
                        skinTone = character.skinTone
                    )
                )
                repeat(5) { idx ->
                    spawnTrainingDummy(idx)
                }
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

    fun activateCharacterSkill() {
        val p = player
        if (!p.alive || skillCooldown > 0f) return
        skillCooldown = 14f
        skillActiveTimer = 5f
        when (character.id) {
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
        if (!p.alive || p.isReloading || p.ammoInMag >= p.weapon.magSize) return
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
        manualAimY: Float
    ) {
        if (matchFinished) return
        val dt = dtSec.coerceIn(0.005f, 0.05f)

        if (killFeedTimer > 0f) {
            killFeedTimer -= dt
            if (killFeedTimer <= 0f) killFeedBanner = null
        }

        if (dropTimerSec > 0f) {
            dropTimerSec = (dropTimerSec - dt).coerceAtLeast(0f)
            return
        }

        if (showCsShop) return

        if (skillCooldown > 0f) skillCooldown = (skillCooldown - dt).coerceAtLeast(0f)
        if (skillActiveTimer > 0f) skillActiveTimer = (skillActiveTimer - dt).coerceAtLeast(0f)

        // Master Z passive HP regeneration
        if (character.id == "char_masterz" && player.alive && player.hp < player.maxHp) {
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

        if (mode == GameModeType.BR_RANKED && zoneRadius > minZoneRadius) {
            zoneRadius = (zoneRadius - 14f * dt).coerceAtLeast(minZoneRadius)
        }

        val p = player
        if (p.alive) {
            val mag = hypot(moveDirX, moveDirY)
            if (mag > 0.08f) {
                val nx = moveDirX / mag
                val ny = moveDirY / mag
                val skillSpeed = if (skillActiveTimer > 0f) 1.22f else 1.0f
                val speed = 225f * moveSpeedBonus * skillSpeed * mag.coerceAtMost(1f)
                moveCombatant(p, nx * speed * dt, ny * speed * dt)
                if (hypot(manualAimX, manualAimY) < 0.1f && !isFiring) {
                    p.angle = atan2(ny, nx)
                }
            }

            val lootIter = lootDrops.iterator()
            while (lootIter.hasNext()) {
                val drop = lootIter.next()
                if (hypot(drop.x - p.x, drop.y - p.y) < 38f) {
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
                                if (newW.damage * newW.pelletCount >= p.weapon.damage * p.weapon.pelletCount) {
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

            if (hypot(manualAimX, manualAimY) > 0.2f) {
                p.angle = atan2(manualAimY, manualAimX)
            } else if (isFiring) {
                val nearest = combatants
                    .filter { it.alive && !it.isFriendly }
                    .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
                if (nearest != null && hypot(nearest.x - p.x, nearest.y - p.y) < p.weapon.range * rangeMult * 1.15f) {
                    p.angle = atan2(nearest.y - p.y, nearest.x - p.x)
                }
            }

            tickTimersAndFire(p, dt, shouldFire = isFiring, isPlayer = true)
        }

        combatants.filter { !it.isPlayer && it.alive }.forEach { bot ->
            updateBotAi(bot, dt)
        }

        if (mode == GameModeType.BR_RANKED) {
            combatants.filter { it.alive }.forEach { c ->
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

    private fun tickTimersAndFire(c: Combatant, dt: Float, shouldFire: Boolean, isPlayer: Boolean) {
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
            val rateSec = (c.weapon.fireRateMs / 1000f) * if (isPlayer) fireRateBonus else 1.35f
            c.fireCooldown = rateSec

            repeat(c.weapon.pelletCount) {
                val jitter = (Random.nextFloat() - 0.5f) * c.weapon.spreadRad * 2f
                val shotAngle = c.angle + jitter
                val speed = 840f
                val isHeadshot = isPlayer && Random.nextFloat() < headshotChance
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
                        vx = cos(shotAngle) * speed,
                        vy = sin(shotAngle) * speed,
                        damage = if (isPlayer) dmg else (c.weapon.damage * 0.58f).toInt().coerceAtLeast(6),
                        remainingDist = c.weapon.range * if (isPlayer) rangeMult else 1.0f,
                        color = if (isHeadshot) GoldCoin else c.weapon.bulletColor,
                        isHeadshot = isHeadshot
                    )
                )
            }
        }
    }

    private fun updateBotAi(bot: Combatant, dt: Float) {
        if (mode == GameModeType.TRAINING) {
            bot.aiMoveTimer += dt
            val dy = sin(bot.aiMoveTimer * 2.2f) * 95f * dt
            moveCombatant(bot, 0f, dy)
            return
        }

        val enemies = combatants.filter { it.alive && it.isFriendly != bot.isFriendly }
        val target = enemies.minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }

        bot.aiMoveTimer -= dt
        val distToZone = hypot(bot.x - zoneCenterX, bot.y - zoneCenterY)

        if (mode == GameModeType.BR_RANKED && distToZone > zoneRadius * 0.88f) {
            val zAngle = atan2(zoneCenterY - bot.y, zoneCenterX - bot.x)
            moveCombatant(bot, cos(zAngle) * 145f * dt, sin(zAngle) * 145f * dt)
            bot.angle = zAngle
        } else if (target != null) {
            val dist = hypot(target.x - bot.x, target.y - bot.y)
            val aimAngle = atan2(target.y - bot.y, target.x - bot.x)
            bot.angle = aimAngle

            val desiredDist = bot.weapon.range * 0.65f
            if (dist > desiredDist) {
                moveCombatant(bot, cos(aimAngle) * 125f * dt, sin(aimAngle) * 125f * dt)
            } else if (bot.aiMoveTimer <= 0f) {
                val strafeAngle = aimAngle + (if (Random.nextBoolean()) 1.57f else -1.57f)
                bot.aiTargetX = cos(strafeAngle)
                bot.aiTargetY = sin(strafeAngle)
                bot.aiMoveTimer = 0.8f + Random.nextFloat() * 0.9f
            } else {
                moveCombatant(bot, bot.aiTargetX * 95f * dt, bot.aiTargetY * 95f * dt)
            }

            val canShoot = dist < bot.weapon.range * 1.05f && !hasObstacleBetween(bot.x, bot.y, target.x, target.y)
            tickTimersAndFire(bot, dt, shouldFire = canShoot, isPlayer = false)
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

            val victim = combatants.firstOrNull { c ->
                c.alive && c.isFriendly != b.isFriendlyTeam && hypot(c.x - b.x, c.y - b.y) < 23f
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
                    type = listOf(LootType.MEDKIT, LootType.ARMOR, LootType.GLOO_WALL).random()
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

    fun hudSnapshot(): MatchHudSnapshot {
        val p = player
        val distToZone = hypot(p.x - zoneCenterX, p.y - zoneCenterY)
        return MatchHudSnapshot(
            hp = p.hp.toInt().coerceAtLeast(0),
            maxHp = p.maxHp.toInt(),
            armor = p.armor.toInt().coerceAtLeast(0),
            ammo = p.ammoInMag,
            magSize = p.weapon.magSize,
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
            weaponName = p.weapon.name,
            skillName = character.skillName,
            skillCooldownSec = kotlin.math.ceil(skillCooldown.toDouble()).toInt(),
            skillActive = skillActiveTimer > 0f,
            zoneWarning = mode == GameModeType.BR_RANKED && distToZone > zoneRadius,
            dropTimerSec = dropTimerSec,
            killFeedBanner = killFeedBanner,
            matchFinished = matchFinished,
            placement = finalPlacement,
            roundsWon = csYouScore
        )
    }
}
