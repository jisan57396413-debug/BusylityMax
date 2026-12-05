package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

data class SpinOutcome(
    val prizes: List<RoyalePrize>,
    val newlyUnlockedIds: Set<String>,
    val duplicateGoldConverted: Int,
    val totalGoldBonus: Int,
    val totalDiamondBonus: Int
)

class GameRepository(
    private val dao: GameDao,
    private val cloudSync: CloudSyncRepository? = null
) {

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }

    val unlockedIdsFlow: Flow<Set<String>> = dao.observeUnlockedItems().map { list ->
        list.map { it.itemId }.toSet()
    }

    val matchHistoryFlow: Flow<List<MatchHistoryEntity>> = dao.observeMatchHistory()

    val missionsFlow: Flow<List<MissionProgressEntity>> = dao.observeMissions()

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        insertStarterUnlockedItems()
        val existingMissions = dao.getMissionsOnce().associateBy { it.missionId }
        GameCatalog.missions.forEach { def ->
            if (!existingMissions.containsKey(def.id)) {
                dao.upsertMission(MissionProgressEntity(def.id, progress = 0, target = def.target, claimed = false))
            }
        }
    }

    private suspend fun insertStarterUnlockedItems() {
        dao.insertUnlockedItem(UnlockedItemEntity("char_kairo", "CHARACTER"))
        dao.insertUnlockedItem(UnlockedItemEntity("char_spiderman", "CHARACTER"))
        dao.insertUnlockedItem(UnlockedItemEntity("char_rika", "CHARACTER"))
        dao.insertUnlockedItem(UnlockedItemEntity("char_kenji", "CHARACTER"))
        dao.insertUnlockedItem(UnlockedItemEntity("bundle_rookie", "BUNDLE"))
        dao.insertUnlockedItem(UnlockedItemEntity("bundle_spider_symbiote", "BUNDLE"))
        dao.insertUnlockedItem(UnlockedItemEntity("wpn_scar_titan", "WEAPON"))
        dao.insertUnlockedItem(UnlockedItemEntity("wpn_scar_spider", "WEAPON"))
    }

    private fun categoryForItemId(itemId: String): String {
        return when {
            itemId.startsWith("char_") -> "CHARACTER"
            itemId.startsWith("bundle_") -> "BUNDLE"
            itemId.startsWith("wpn_") -> "WEAPON"
            itemId.startsWith("topup_evt_") -> "TOPUP_MILESTONE"
            else -> "BUNDLE"
        }
    }

    private suspend fun syncCloudProfileIfSignedIn() {
        val sync = cloudSync ?: return
        if (!sync.isGoogleSignedIn()) return
        val current = dao.getProfileOnce() ?: return
        if (current.authProvider != "GOOGLE") return
        val unlockedIds = dao.getUnlockedItemsOnce().map { it.itemId }.toSet()
        sync.syncProfileState(current, unlockedIds)
    }

    suspend fun setSelectedMode(mode: GameModeType) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(selectedMode = mode.name))
        syncCloudProfileIfSignedIn()
    }

    suspend fun setSquadSize(size: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(selectedSquadSize = size))
        syncCloudProfileIfSignedIn()
    }

    suspend fun equipCharacter(characterId: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(equippedCharacterId = characterId))
        syncCloudProfileIfSignedIn()
    }

    suspend fun equipBundle(bundleId: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(equippedBundleId = bundleId))
        syncCloudProfileIfSignedIn()
    }

    suspend fun equipWeapon(weaponId: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(equippedWeaponId = weaponId))
        syncCloudProfileIfSignedIn()
    }

    suspend fun updateNickname(name: String) {
        val clean = name.trim().take(16).ifEmpty { "MAX_HERO" }
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(nickname = clean))
        syncCloudProfileIfSignedIn()
    }

    suspend fun toggleSound() {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(soundEnabled = !current.soundEnabled))
        syncCloudProfileIfSignedIn()
    }

    suspend fun signInAsGuest(nicknameInput: String? = null) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val wasGoogleAccount = current.authProvider == "GOOGLE"
        val resolvedName = nicknameInput?.trim()?.take(16)?.ifEmpty { null }
            ?: if (wasGoogleAccount) "MAX_HERO" else current.nickname

        if (wasGoogleAccount) {
            dao.clearUnlockedItems()
            dao.clearMatchHistory()
            dao.clearMissions()
            dao.upsertProfile(
                PlayerProfileEntity(
                    id = 1,
                    nickname = resolvedName,
                    isSignedIn = true,
                    authProvider = "GUEST",
                    accountEmail = ""
                )
            )
            insertStarterUnlockedItems()
            GameCatalog.missions.forEach { def ->
                dao.upsertMission(MissionProgressEntity(def.id, progress = 0, target = def.target, claimed = false))
            }
        } else {
            dao.upsertProfile(
                current.copy(
                    nickname = resolvedName,
                    isSignedIn = true,
                    authProvider = "GUEST",
                    accountEmail = ""
                )
            )
        }
    }

    suspend fun syncOrRestoreGoogleAccount(email: String, displayName: String?): Result<String> {
        val sync = cloudSync
            ?: return Result.failure(IllegalStateException("Cloud sync is unavailable"))
        if (!sync.isGoogleSignedIn()) {
            return Result.failure(IllegalStateException("Google authentication required"))
        }

        val fallbackNick = displayName?.trim()?.take(16)?.ifEmpty { null }
            ?: email.substringBefore('@').take(16).ifEmpty { "MAX_HERO" }

        val fetchResult = sync.fetchAccountForCurrentUser(
            emailFallback = email,
            nicknameFallback = fallbackNick
        )

        return fetchResult.fold(
            onSuccess = { restored ->
                if (restored != null) {
                    dao.clearUnlockedItems()
                    dao.clearMatchHistory()
                    dao.clearMissions()

                    val restoredEmail = restored.profile.accountEmail.ifBlank { email }
                    dao.upsertProfile(
                        restored.profile.copy(
                            id = 1,
                            isSignedIn = true,
                            authProvider = "GOOGLE",
                            accountEmail = restoredEmail
                        )
                    )
                    insertStarterUnlockedItems()
                    restored.unlockedItemIds.forEach { itemId ->
                        dao.insertUnlockedItem(UnlockedItemEntity(itemId, categoryForItemId(itemId)))
                    }
                    restored.matches.forEach { match ->
                        dao.insertMatchHistory(match)
                    }
                    val restoredMissionMap = restored.missions.associateBy { it.missionId }
                    GameCatalog.missions.forEach { def ->
                        val mission = restoredMissionMap[def.id]
                            ?: MissionProgressEntity(def.id, progress = 0, target = def.target, claimed = false)
                        dao.upsertMission(mission)
                    }
                    Result.success("Welcome back, ${restored.profile.nickname}! Account synced from $restoredEmail.")
                } else {
                    val starterProfile = PlayerProfileEntity(
                        id = 1,
                        nickname = fallbackNick,
                        isSignedIn = true,
                        authProvider = "GOOGLE",
                        accountEmail = email
                    )
                    dao.clearUnlockedItems()
                    dao.clearMatchHistory()
                    dao.clearMissions()
                    dao.upsertProfile(starterProfile)
                    insertStarterUnlockedItems()
                    val defaultMissions = GameCatalog.missions.map { def ->
                        MissionProgressEntity(def.id, progress = 0, target = def.target, claimed = false)
                    }
                    defaultMissions.forEach { dao.upsertMission(it) }

                    val unlockedIds = dao.getUnlockedItemsOnce().map { it.itemId }.toSet()
                    sync.createInitialAccount(starterProfile, unlockedIds, defaultMissions)
                        .fold(
                            onSuccess = { Result.success("Google account connected: $email") },
                            onFailure = { err -> Result.failure(err) }
                        )
                }
            },
            onFailure = { err -> Result.failure(err) }
        )
    }

    suspend fun signOut() {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(isSignedIn = false))
    }

    suspend fun claimDailyReward(): Pair<Boolean, String> {
        val today = System.currentTimeMillis() / 86_400_000L
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.lastDailyClaimDay >= today) {
            return false to "Daily bonus already claimed today!"
        }
        dao.upsertProfile(
            current.copy(
                gold = current.gold + 800,
                lastDailyClaimDay = today
            )
        )
        syncCloudProfileIfSignedIn()
        return true to "+800 Gold daily check-in reward claimed!"
    }

    suspend fun performTopUp(pkg: TopUpPackage, paymentMethod: String): Pair<Boolean, String> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val addedDiamonds = pkg.totalDiamonds
        dao.upsertProfile(
            current.copy(
                diamonds = current.diamonds + addedDiamonds,
                topUpDiamondsTotal = current.topUpDiamondsTotal + addedDiamonds,
                weeklyMemberActive = current.weeklyMemberActive || pkg.id == "mem_weekly",
                monthlyMemberActive = current.monthlyMemberActive || pkg.id == "mem_monthly"
            )
        )
        syncCloudProfileIfSignedIn()
        return true to "Top-Up Successful! +$addedDiamonds Diamonds added via $paymentMethod."
    }

    suspend fun claimTopUpMilestone(reward: TopUpEventReward): Pair<Boolean, String> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.topUpDiamondsTotal < reward.requiredDiamonds) {
            return false to "Top up ${reward.requiredDiamonds - current.topUpDiamondsTotal} more Diamonds to unlock!"
        }
        val markerId = "topup_evt_${reward.id}"
        val unlocked = dao.getUnlockedItemsOnce().map { it.itemId }.toSet()
        if (markerId in unlocked) {
            return false to "Top-Up Event reward already claimed!"
        }
        dao.insertUnlockedItem(UnlockedItemEntity(markerId, "TOPUP_MILESTONE"))
        reward.bundleId?.let { dao.insertUnlockedItem(UnlockedItemEntity(it, "BUNDLE")) }
        reward.weaponId?.let { dao.insertUnlockedItem(UnlockedItemEntity(it, "WEAPON")) }
        if (reward.bonusGold > 0) {
            dao.upsertProfile(current.copy(gold = current.gold + reward.bonusGold))
        }
        syncCloudProfileIfSignedIn()
        return true to "Claimed Top-Up Reward: ${reward.title}!"
    }

    suspend fun buyCharacter(character: GameCharacter, withDiamonds: Boolean): Pair<Boolean, String> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = dao.getUnlockedItemsOnce().map { it.itemId }.toSet()
        if (character.id in unlocked) return false to "${character.name} is already unlocked!"

        val cost = if (withDiamonds) character.unlockDiamondCost else character.unlockGoldCost
        if (cost == null) return false to "Unavailable for this currency!"

        if (withDiamonds) {
            if (current.diamonds < cost) return false to "Not enough Diamonds!"
            dao.upsertProfile(current.copy(diamonds = current.diamonds - cost, equippedCharacterId = character.id))
        } else {
            if (current.gold < cost) return false to "Not enough Gold!"
            dao.upsertProfile(current.copy(gold = current.gold - cost, equippedCharacterId = character.id))
        }
        dao.insertUnlockedItem(UnlockedItemEntity(character.id, "CHARACTER"))
        syncCloudProfileIfSignedIn()
        return true to "Recruited & Equipped ${character.name}!"
    }

    suspend fun buyBundle(bundle: CharacterBundle, withDiamonds: Boolean): Pair<Boolean, String> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = dao.getUnlockedItemsOnce().map { it.itemId }.toSet()
        if (bundle.id in unlocked) return false to "Already owned in Vault!"

        val cost = if (withDiamonds) bundle.shopDiamondCost else bundle.shopGoldCost
        if (cost == null) return false to "Unavailable for this currency!"

        if (withDiamonds) {
            if (current.diamonds < cost) return false to "Not enough Diamonds!"
            dao.upsertProfile(current.copy(diamonds = current.diamonds - cost, equippedBundleId = bundle.id))
        } else {
            if (current.gold < cost) return false to "Not enough Gold!"
            dao.upsertProfile(current.copy(gold = current.gold - cost, equippedBundleId = bundle.id))
        }
        dao.insertUnlockedItem(UnlockedItemEntity(bundle.id, "BUNDLE"))
        syncCloudProfileIfSignedIn()
        return true to "Unlocked & Equipped ${bundle.name}!"
    }

    suspend fun buyWeapon(weapon: WeaponSkin, withDiamonds: Boolean): Pair<Boolean, String> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = dao.getUnlockedItemsOnce().map { it.itemId }.toSet()
        if (weapon.id in unlocked) return false to "Already owned in Armory!"

        val cost = if (withDiamonds) weapon.shopDiamondCost else weapon.shopGoldCost
        if (cost == null) return false to "Unavailable for this currency!"

        if (withDiamonds) {
            if (current.diamonds < cost) return false to "Not enough Diamonds!"
            dao.upsertProfile(current.copy(diamonds = current.diamonds - cost, equippedWeaponId = weapon.id))
        } else {
            if (current.gold < cost) return false to "Not enough Gold!"
            dao.upsertProfile(current.copy(gold = current.gold - cost, equippedWeaponId = weapon.id))
        }
        dao.insertUnlockedItem(UnlockedItemEntity(weapon.id, "WEAPON"))
        syncCloudProfileIfSignedIn()
        return true to "Unlocked & Equipped ${weapon.name}!"
    }

    suspend fun spinRoyale(tab: RoyaleTab, count: Int): Result<SpinOutcome> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val cost = if (count == 10) tab.tenCost else tab.singleCost

        if (tab.usesDiamonds && current.diamonds < cost) {
            return Result.failure(IllegalStateException("Need $cost Diamonds! Tap the Diamond (+) Top-Up button to recharge."))
        }
        if (!tab.usesDiamonds && current.gold < cost) {
            return Result.failure(IllegalStateException("Need $cost Gold! Play BR or CS matches to earn Gold."))
        }

        val pool = GameCatalog.poolForTab(tab)
        val totalWeight = pool.sumOf { it.weight }
        val owned = dao.getUnlockedItemsOnce().map { it.itemId }.toMutableSet()

        var luck = current.luckPoints
        val wonPrizes = mutableListOf<RoyalePrize>()
        val newlyUnlocked = mutableSetOf<String>()
        var dupGold = 0
        var bonusGold = 0
        var bonusDiamonds = 0

        repeat(count) {
            luck += 12
            val prize = if (luck >= 100) {
                luck = 0
                val mythicOrEpic = pool.filter { it.rarity == ItemRarity.MYTHIC || it.rarity == ItemRarity.EPIC }
                val unownedGrand = mythicOrEpic.filter {
                    val itemId = it.bundleId ?: it.weaponId ?: it.characterId
                    itemId != null && itemId !in owned
                }
                (unownedGrand.ifEmpty { mythicOrEpic }).random()
            } else {
                var roll = Random.nextInt(totalWeight)
                var chosen = pool.first()
                for (item in pool) {
                    roll -= item.weight
                    if (roll < 0) {
                        chosen = item
                        break
                    }
                }
                chosen
            }

            wonPrizes.add(prize)
            bonusGold += prize.bonusGold
            bonusDiamonds += prize.bonusDiamonds

            val targetId = prize.bundleId ?: prize.weaponId ?: prize.characterId
            if (targetId != null) {
                if (targetId in owned) {
                    dupGold += when (prize.rarity) {
                        ItemRarity.MYTHIC -> 500
                        ItemRarity.EPIC -> 280
                        else -> 150
                    }
                } else {
                    owned.add(targetId)
                    newlyUnlocked.add(targetId)
                    val category = when {
                        prize.bundleId != null -> "BUNDLE"
                        prize.characterId != null -> "CHARACTER"
                        else -> "WEAPON"
                    }
                    dao.insertUnlockedItem(UnlockedItemEntity(targetId, category))
                }
            }
        }

        val newGold = (current.gold - if (!tab.usesDiamonds) cost else 0) + bonusGold + dupGold
        val newDiamonds = (current.diamonds - if (tab.usesDiamonds) cost else 0) + bonusDiamonds

        dao.upsertProfile(
            current.copy(
                gold = newGold.coerceAtLeast(0),
                diamonds = newDiamonds.coerceAtLeast(0),
                luckPoints = luck.coerceIn(0, 99)
            )
        )

        incrementMission("m_spin_royale", count)
        syncCloudProfileIfSignedIn()

        return Result.success(
            SpinOutcome(
                prizes = wonPrizes,
                newlyUnlockedIds = newlyUnlocked,
                duplicateGoldConverted = dupGold,
                totalGoldBonus = bonusGold,
                totalDiamondBonus = bonusDiamonds
            )
        )
    }

    suspend fun recordMatchResult(
        mode: GameModeType,
        placement: Int,
        totalTeams: Int,
        kills: Int,
        damage: Int,
        roundsWon: Int = 0
    ): MatchHistoryEntity {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val bundle = GameCatalog.bundleById(current.equippedBundleId)
        val goldMultiplier = when (bundle.id) {
            "bundle_golden", "bundle_spider_symbiote", "bundle_antivenom_spider" -> 1.15f
            "bundle_inferno" -> 1.10f
            else -> 1.0f
        }

        val isBooyah = placement == 1
        val rawGold = when (mode) {
            GameModeType.BR_RANKED -> {
                val placeBonus = when {
                    placement == 1 -> 280
                    placement <= 3 -> 180
                    placement <= 8 -> 100
                    else -> 50
                }
                180 + (kills * 42) + placeBonus
            }
            GameModeType.CS_RANKED -> {
                140 + (kills * 38) + (roundsWon * 70) + if (isBooyah) 220 else 0
            }
            GameModeType.LONE_WOLF -> {
                100 + (kills * 45) + if (isBooyah) 140 else 0
            }
            GameModeType.TRAINING -> {
                (kills * 22).coerceIn(50, 350)
            }
        }

        val goldEarned = (rawGold * goldMultiplier).toInt()
        val diamondsEarned = 0

        val rankDelta = when (mode) {
            GameModeType.BR_RANKED -> if (isBooyah) 60 + kills * 5 else if (placement <= 8) 24 + kills * 3 else -8 + kills * 2
            GameModeType.CS_RANKED -> if (isBooyah) 1 else -1
            GameModeType.LONE_WOLF -> if (isBooyah) 15 else 5
            GameModeType.TRAINING -> 0
        }

        val xpGain = 90 + kills * 28 + if (isBooyah) 140 else 0
        var newXp = current.xp + xpGain
        var newLevel = current.level
        while (newXp >= newLevel * 300) {
            newXp -= newLevel * 300
            newLevel++
        }

        val newBrPoints = if (mode == GameModeType.BR_RANKED || mode == GameModeType.LONE_WOLF) {
            (current.brRankPoints + rankDelta).coerceAtLeast(800)
        } else current.brRankPoints

        val newCsStars = if (mode == GameModeType.CS_RANKED) {
            (current.csRankStars + rankDelta).coerceAtLeast(0)
        } else current.csRankStars

        dao.upsertProfile(
            current.copy(
                gold = current.gold + goldEarned,
                diamonds = current.diamonds + diamondsEarned,
                xp = newXp,
                level = newLevel,
                brRankPoints = newBrPoints,
                csRankStars = newCsStars,
                totalKills = current.totalKills + kills,
                totalBooyahs = current.totalBooyahs + if (isBooyah && mode != GameModeType.TRAINING) 1 else 0,
                totalMatches = current.totalMatches + 1
            )
        )

        if (mode != GameModeType.TRAINING) {
            incrementMission("m_play_any", 1)
            if (kills > 0) incrementMission("m_kills_5", kills)
            if (isBooyah) incrementMission("m_booyah", 1)
        }

        val entry = MatchHistoryEntity(
            mode = mode.name,
            placement = placement,
            totalTeams = totalTeams,
            kills = kills,
            damage = damage,
            goldEarned = goldEarned,
            diamondsEarned = diamondsEarned,
            rankDelta = rankDelta
        )
        dao.insertMatchHistory(entry)
        val sync = cloudSync
        val updatedProfile = dao.getProfileOnce()
        if (sync != null && sync.isGoogleSignedIn() && updatedProfile?.authProvider == "GOOGLE") {
            sync.syncMatchRecord(entry)
            syncCloudProfileIfSignedIn()
        }
        return entry
    }

    private suspend fun incrementMission(missionId: String, amount: Int) {
        val current = dao.getMissionsOnce().firstOrNull { it.missionId == missionId } ?: return
        if (!current.claimed) {
            val updated = current.copy(progress = (current.progress + amount).coerceAtMost(current.target))
            dao.upsertMission(updated)
            val sync = cloudSync
            val profile = dao.getProfileOnce()
            if (sync != null && sync.isGoogleSignedIn() && profile?.authProvider == "GOOGLE") {
                sync.syncMission(updated)
            }
        }
    }

    suspend fun claimMission(missionId: String): Pair<Boolean, String> {
        val def = GameCatalog.missions.firstOrNull { it.id == missionId } ?: return false to "Mission not found"
        val current = dao.getMissionsOnce().firstOrNull { it.missionId == missionId } ?: return false to "Mission not ready"
        if (current.claimed) return false to "Already claimed!"
        if (current.progress < def.target) return false to "Complete the mission first!"

        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                gold = profile.gold + def.rewardGold,
                diamonds = profile.diamonds + def.rewardDiamonds
            )
        )
        val claimedMission = current.copy(claimed = true)
        dao.upsertMission(claimedMission)
        val sync = cloudSync
        if (sync != null && sync.isGoogleSignedIn() && profile.authProvider == "GOOGLE") {
            sync.syncMission(claimedMission)
            syncCloudProfileIfSignedIn()
        }
        val msg = if (def.rewardDiamonds > 0) {
            "+${def.rewardGold} Gold & +${def.rewardDiamonds} Diamonds!"
        } else {
            "+${def.rewardGold} Gold claimed!"
        }
        return true to msg
    }
}
