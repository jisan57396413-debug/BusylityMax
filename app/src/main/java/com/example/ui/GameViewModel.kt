package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CharacterBundle
import com.example.data.CloudSyncRepository
import com.example.data.GameCatalog
import com.example.data.GameDatabase
import com.example.data.GameModeType
import com.example.data.GameRepository
import com.example.data.MatchHistoryEntity
import com.example.data.MissionProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.data.RoyaleTab
import com.example.data.SpinOutcome
import com.example.data.TopUpEventReward
import com.example.data.TopUpPackage
import com.example.data.WeaponSkin
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val cloudSync: CloudSyncRepository by lazy {
        CloudSyncRepository(application)
    }

    private val repository: GameRepository by lazy {
        val db = GameDatabase.getInstance(application)
        GameRepository(db.gameDao(), cloudSync)
    }

    val profile: StateFlow<PlayerProfileEntity> = repository.profileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerProfileEntity()
    )

    val unlockedIds: StateFlow<Set<String>> = repository.unlockedIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = setOf("bundle_rookie", "wpn_scar_titan")
    )

    val matchHistory: StateFlow<List<MatchHistoryEntity>> = repository.matchHistoryFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val missions: StateFlow<List<MissionProgressEntity>> = repository.missionsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()

    private val _isProcessingTopUp = MutableStateFlow(false)
    val isProcessingTopUp: StateFlow<Boolean> = _isProcessingTopUp.asStateFlow()

    private val _isGoogleSigningIn = MutableStateFlow(false)
    val isGoogleSigningIn: StateFlow<Boolean> = _isGoogleSigningIn.asStateFlow()

    private val _spinOutcome = MutableStateFlow<SpinOutcome?>(null)
    val spinOutcome: StateFlow<SpinOutcome?> = _spinOutcome.asStateFlow()

    private val _lastMatchSummary = MutableStateFlow<MatchHistoryEntity?>(null)
    val lastMatchSummary: StateFlow<MatchHistoryEntity?> = _lastMatchSummary.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val firebaseUser = Firebase.auth.currentUser
            if (firebaseUser != null) {
                repository.syncOrRestoreGoogleAccount(
                    email = firebaseUser.email ?: "",
                    displayName = firebaseUser.displayName
                )
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectMode(mode: GameModeType) {
        viewModelScope.launch { repository.setSelectedMode(mode) }
    }

    fun cycleSquadSize() {
        viewModelScope.launch {
            val next = when (profile.value.selectedSquadSize) {
                "SOLO" -> "DUO"
                "DUO" -> "SQUAD"
                else -> "SOLO"
            }
            repository.setSquadSize(next)
        }
    }

    fun equipCharacter(characterId: String) {
        viewModelScope.launch {
            repository.equipCharacter(characterId)
            val char = GameCatalog.characterById(characterId)
            _toastMessage.value = "Selected ${char.name} (${char.codename})!"
        }
    }

    fun buyCharacter(character: com.example.data.GameCharacter, withDiamonds: Boolean) {
        viewModelScope.launch {
            val (_, msg) = repository.buyCharacter(character, withDiamonds)
            _toastMessage.value = msg
        }
    }

    fun equipBundle(bundleId: String) {
        viewModelScope.launch {
            repository.equipBundle(bundleId)
            val name = GameCatalog.bundleById(bundleId).name
            _toastMessage.value = "Equipped $name!"
        }
    }

    fun equipWeapon(weaponId: String) {
        viewModelScope.launch {
            repository.equipWeapon(weaponId)
            val name = GameCatalog.weaponById(weaponId).name
            _toastMessage.value = "Equipped $name!"
        }
    }

    fun updateNickname(name: String) {
        viewModelScope.launch {
            repository.updateNickname(name)
            _toastMessage.value = "Nickname updated!"
        }
    }

    fun toggleSound() {
        viewModelScope.launch { repository.toggleSound() }
    }

    fun setGoogleSigningIn(loading: Boolean) {
        _isGoogleSigningIn.value = loading
    }

    fun onGoogleCredentialSuccess(
        email: String,
        displayName: String?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isGoogleSigningIn.value = true
            val result = repository.syncOrRestoreGoogleAccount(email, displayName)
            _isGoogleSigningIn.value = false
            result.onSuccess { msg ->
                _toastMessage.value = msg
                onComplete()
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to sync Google account."
            }
        }
    }

    fun signInAsGuest(nicknameInput: String? = null, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.signInAsGuest(nicknameInput)
            onComplete()
        }
    }

    fun signOut(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.signOut()
            _toastMessage.value = "Signed out of account."
            onComplete()
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val (_, msg) = repository.claimDailyReward()
            _toastMessage.value = msg
        }
    }

    fun performTopUp(pkg: TopUpPackage, paymentMethod: String, onDone: () -> Unit) {
        if (_isProcessingTopUp.value) return
        viewModelScope.launch {
            _isProcessingTopUp.value = true
            delay(650L)
            val (_, msg) = repository.performTopUp(pkg, paymentMethod)
            _isProcessingTopUp.value = false
            _toastMessage.value = msg
            onDone()
        }
    }

    fun claimTopUpMilestone(reward: TopUpEventReward) {
        viewModelScope.launch {
            val (_, msg) = repository.claimTopUpMilestone(reward)
            _toastMessage.value = msg
        }
    }

    fun buyBundle(bundle: CharacterBundle, withDiamonds: Boolean) {
        viewModelScope.launch {
            val (_, msg) = repository.buyBundle(bundle, withDiamonds)
            _toastMessage.value = msg
        }
    }

    fun buyWeapon(weapon: WeaponSkin, withDiamonds: Boolean) {
        viewModelScope.launch {
            val (_, msg) = repository.buyWeapon(weapon, withDiamonds)
            _toastMessage.value = msg
        }
    }

    fun claimMission(missionId: String) {
        viewModelScope.launch {
            val (_, msg) = repository.claimMission(missionId)
            _toastMessage.value = msg
        }
    }

    fun spinRoyale(tab: RoyaleTab, count: Int) {
        if (_isSpinning.value) return
        viewModelScope.launch {
            _isSpinning.value = true
            delay(850L)
            val result = repository.spinRoyale(tab, count)
            _isSpinning.value = false
            result.onSuccess { outcome ->
                _spinOutcome.value = outcome
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Spin failed"
            }
        }
    }

    fun dismissSpinOutcome() {
        _spinOutcome.value = null
    }

    fun recordMatchResult(
        mode: GameModeType,
        placement: Int,
        totalTeams: Int,
        kills: Int,
        damage: Int,
        roundsWon: Int = 0
    ) {
        viewModelScope.launch {
            val summary = repository.recordMatchResult(
                mode = mode,
                placement = placement,
                totalTeams = totalTeams,
                kills = kills,
                damage = damage,
                roundsWon = roundsWon
            )
            _lastMatchSummary.value = summary
        }
    }

    fun dismissMatchSummary() {
        _lastMatchSummary.value = null
    }
}
