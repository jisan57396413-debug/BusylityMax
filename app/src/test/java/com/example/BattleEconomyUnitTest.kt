package com.example

import com.example.data.GameCatalog
import com.example.data.GameModeType
import com.example.data.PlayerProfileEntity
import com.example.data.RoyaleTab
import com.example.game.BattleEngine
import com.example.game.DropState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleEconomyUnitTest {

    @Test
    fun battleRoyaleSpawnsTwentyFiveCombatantsAndActivatesSkill() {
        val engine = BattleEngine(
            mode = GameModeType.BR_RANKED,
            playerName = "Tester",
            bundleId = "bundle_inferno",
            equippedWeaponId = "wpn_scar_titan",
            characterId = "char_valkyrie"
        )
        assertEquals(25, engine.combatants.size)
        assertEquals(120f, engine.player.maxHp)
        assertEquals(75f, engine.player.armor)
        assertEquals(DropState.IN_PLANE, engine.player.dropState)
        assertFalse(engine.player.hasWeapon)
        assertTrue(engine.combatants.all { it.dropState == DropState.IN_PLANE && !it.hasWeapon })

        engine.ejectFromPlane()
        assertEquals(DropState.PARACHUTING, engine.player.dropState)

        val initialGloo = engine.glooCount
        engine.deployGlooWall()
        assertEquals(initialGloo - 1, engine.glooCount)
        assertEquals(1, engine.glooWalls.size)

        engine.activateCharacterSkill()
        assertTrue(engine.skillCooldown > 0f)
    }

    @Test
    fun clashSquadStartsWithShopAndEightCombatants() {
        val engine = BattleEngine(
            mode = GameModeType.CS_RANKED,
            playerName = "Tester",
            bundleId = "bundle_frost",
            equippedWeaponId = "wpn_mp40_cobra",
            characterId = "char_kairo"
        )
        assertEquals(8, engine.combatants.size)
        assertTrue(engine.showCsShop)
        assertTrue(engine.csBuyArmorAndGloo())
        engine.closeCsShop()
        assertFalse(engine.showCsShop)
    }

    @Test
    fun catalogHasCharactersAndLuckRoyalePools() {
        assertEquals(13, GameCatalog.characters.size)
        assertTrue(GameCatalog.characters.any { it.id == "char_spiderman" })
        assertTrue(GameCatalog.bundles.any { it.id == "bundle_spider_symbiote" })
        assertTrue(GameCatalog.bundles.any { it.id == "bundle_iron_spider" })
        assertTrue(GameCatalog.bundles.any { it.id == "bundle_ghost_spider" })
        assertTrue(GameCatalog.weapons.any { it.id == "wpn_scar_spider" })
        assertTrue(GameCatalog.weapons.any { it.id == "wpn_ak47_symbiote" })
        val diamondBundles = GameCatalog.poolForTab(RoyaleTab.DIAMOND_ROYALE).mapNotNull { it.bundleId }
        val goldBundles = GameCatalog.poolForTab(RoyaleTab.GOLD_ROYALE).mapNotNull { it.bundleId }
        val weaponSkins = GameCatalog.poolForTab(RoyaleTab.WEAPON_ROYALE).mapNotNull { it.weaponId }
        assertTrue(diamondBundles.contains("bundle_spider_symbiote"))
        assertTrue(diamondBundles.contains("bundle_inferno"))
        assertTrue(diamondBundles.contains("bundle_frost"))
        assertTrue(goldBundles.contains("bundle_neon_skater"))
        assertTrue(goldBundles.contains("bundle_spider_2099"))
        assertTrue(weaponSkins.contains("wpn_m1887_blaze"))
        assertTrue(weaponSkins.contains("wpn_ak47_symbiote"))
    }

    @Test
    fun freeFireDiamondAndTopUpEconomyIsStrict() {
        val freshProfile = PlayerProfileEntity()
        assertEquals(0, freshProfile.diamonds)
        assertTrue(GameCatalog.missions.all { it.rewardDiamonds == 0 })
        assertTrue(GameCatalog.goldRoyalePool.all { it.bonusDiamonds == 0 })
        assertTrue(GameCatalog.topUpPackages.size >= 6)
        assertTrue(GameCatalog.memberships.size >= 2)
        assertTrue(GameCatalog.topUpEventRewards.isNotEmpty())
    }

    @Test
    fun enlargedMapBuildingsVehiclesAndNpcBalanceTest() {
        val brEngine = BattleEngine(
            mode = GameModeType.BR_RANKED,
            playerName = "Tester",
            bundleId = "bundle_spider_symbiote",
            equippedWeaponId = "wpn_scar_spider",
            characterId = "char_spiderman"
        )
        assertTrue(brEngine.worldWidth >= 4200f && brEngine.worldHeight >= 4200f)
        assertTrue(brEngine.mapPois.size >= 12)
        assertTrue(brEngine.obstacles.count { !it.isTree } >= 30)
        assertTrue(brEngine.vehicles.size >= 8)
        assertTrue(brEngine.combatants.filter { !it.isPlayer }.all { it.lootDelayTimer > 0f })

        val trainingEngine = BattleEngine(
            mode = GameModeType.TRAINING,
            playerName = "Driver",
            bundleId = "bundle_inferno",
            equippedWeaponId = "wpn_scar_titan",
            characterId = "char_kairo"
        )
        assertTrue(trainingEngine.vehicles.isNotEmpty())
        val car = trainingEngine.vehicles.first()
        trainingEngine.player.x = car.x + 20f
        trainingEngine.player.y = car.y
        trainingEngine.toggleVehicleDrive()
        assertEquals(car.id, trainingEngine.player.inVehicleId)
        trainingEngine.boostVehicle()
        trainingEngine.step(0.05f, 0f, -1f, false, 0f, 0f, 0f)
        assertTrue(car.speed > 0f)
        trainingEngine.toggleVehicleDrive()
        assertEquals(null, trainingEngine.player.inVehicleId)
    }
}

