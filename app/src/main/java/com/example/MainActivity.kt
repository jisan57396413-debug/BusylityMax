package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.GameModeType
import com.example.ui.GameViewModel
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.LuckRoyaleScreen
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.SplashLogoScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.TopUpScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.WeaponArmoryScreen
import com.example.ui.screens.signOutFromGoogleAndFirebase
import com.example.ui.theme.BusylityMaxTheme
import kotlinx.coroutines.launch

private const val ROUTE_SPLASH = "splash"
private const val ROUTE_LOGIN = "login"
private const val ROUTE_LOBBY = "lobby"
private const val ROUTE_CHARACTERS = "characters"
private const val ROUTE_LUCK_ROYALE = "luck_royale"
private const val ROUTE_VAULT = "vault"
private const val ROUTE_STORE = "store"
private const val ROUTE_WEAPONS = "weapons"
private const val ROUTE_TOPUP = "topup"
private const val ROUTE_MATCH = "match/{mode}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBars()
        setContent {
            BusylityMaxTheme {
                BusylityMaxApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
fun BusylityMaxApp(
    viewModel: GameViewModel = viewModel()
) {
    val navController = rememberNavController()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val unlockedIds by viewModel.unlockedIds.collectAsStateWithLifecycle()
    val matchHistory by viewModel.matchHistory.collectAsStateWithLifecycle()
    val missions by viewModel.missions.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isSpinning by viewModel.isSpinning.collectAsStateWithLifecycle()
    val isProcessingTopUp by viewModel.isProcessingTopUp.collectAsStateWithLifecycle()
    val isGoogleSigningIn by viewModel.isGoogleSigningIn.collectAsStateWithLifecycle()
    val spinOutcome by viewModel.spinOutcome.collectAsStateWithLifecycle()
    val matchSummary by viewModel.lastMatchSummary.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_SPLASH
        ) {
            composable(ROUTE_SPLASH) {
                SplashLogoScreen(
                    onSplashFinished = {
                        navController.navigate(ROUTE_LOGIN) {
                            popUpTo(ROUTE_SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(ROUTE_LOGIN) {
                LoginScreen(
                    profile = profile,
                    isGoogleSigningIn = isGoogleSigningIn,
                    onGoogleLoadingChanged = { viewModel.setGoogleSigningIn(it) },
                    onGoogleSignedIn = { email, displayName ->
                        viewModel.onGoogleCredentialSuccess(email, displayName) {
                            navController.navigate(ROUTE_LOBBY) {
                                popUpTo(ROUTE_LOGIN) { inclusive = true }
                            }
                        }
                    },
                    onAuthMessage = { msg -> viewModel.showToast(msg) },
                    onGuestSignIn = { nameInput ->
                        viewModel.signInAsGuest(nameInput) {
                            navController.navigate(ROUTE_LOBBY) {
                                popUpTo(ROUTE_LOGIN) { inclusive = true }
                            }
                        }
                    },
                    onEnterLobby = {
                        navController.navigate(ROUTE_LOBBY) {
                            popUpTo(ROUTE_LOGIN) { inclusive = true }
                        }
                    },
                    onSignOut = {
                        coroutineScope.launch {
                            signOutFromGoogleAndFirebase(context)
                            viewModel.signOut()
                        }
                    }
                )
            }

            composable(ROUTE_LOBBY) {
                LobbyScreen(
                    profile = profile,
                    unlockedIds = unlockedIds,
                    matchHistory = matchHistory,
                    missions = missions,
                    onStartMatch = { mode ->
                        viewModel.dismissMatchSummary()
                        navController.navigate("match/${mode.name}")
                    },
                    onSelectMode = { viewModel.selectMode(it) },
                    onCycleSquad = { viewModel.cycleSquadSize() },
                    onOpenCharacters = { navController.navigate(ROUTE_CHARACTERS) },
                    onOpenLuckRoyale = { navController.navigate(ROUTE_LUCK_ROYALE) },
                    onOpenVault = { navController.navigate(ROUTE_VAULT) },
                    onOpenStore = { navController.navigate(ROUTE_STORE) },
                    onOpenWeapons = { navController.navigate(ROUTE_WEAPONS) },
                    onEquipCharacter = { viewModel.equipCharacter(it) },
                    onClaimDaily = { viewModel.claimDailyReward() },
                    onOpenTopUp = { navController.navigate(ROUTE_TOPUP) },
                    onClaimMission = { viewModel.claimMission(it) },
                    onUpdateNickname = { viewModel.updateNickname(it) },
                    onToggleSound = { viewModel.toggleSound() },
                    onSignOut = {
                        coroutineScope.launch {
                            signOutFromGoogleAndFirebase(context)
                            viewModel.signOut {
                                navController.navigate(ROUTE_LOGIN) {
                                    popUpTo(ROUTE_LOBBY) { inclusive = true }
                                }
                            }
                        }
                    }
                )
            }

            composable(ROUTE_CHARACTERS) {
                CharactersScreen(
                    profile = profile,
                    unlockedIds = unlockedIds,
                    onBack = { navController.popBackStack() },
                    onEquipCharacter = { viewModel.equipCharacter(it) },
                    onBuyCharacter = { char, withDiamonds -> viewModel.buyCharacter(char, withDiamonds) },
                    onOpenTopUp = { navController.navigate(ROUTE_TOPUP) },
                    onShowGoldHint = { viewModel.showToast("Play BR, CS, Lone Wolf or Missions to earn Gold!") }
                )
            }

            composable(ROUTE_LUCK_ROYALE) {
                LuckRoyaleScreen(
                    profile = profile,
                    unlockedIds = unlockedIds,
                    isSpinning = isSpinning,
                    spinOutcome = spinOutcome,
                    onBack = { navController.popBackStack() },
                    onSpin = { tab, count -> viewModel.spinRoyale(tab, count) },
                    onEquipBundle = { viewModel.equipBundle(it) },
                    onEquipWeapon = { viewModel.equipWeapon(it) },
                    onEquipCharacter = { viewModel.equipCharacter(it) },
                    onDismissOutcome = { viewModel.dismissSpinOutcome() },
                    onOpenTopUp = { navController.navigate(ROUTE_TOPUP) },
                    onShowGoldHint = { viewModel.showToast("Play BR, CS, Lone Wolf or Missions to earn Gold!") }
                )
            }

            composable(ROUTE_VAULT) {
                VaultScreen(
                    profile = profile,
                    unlockedIds = unlockedIds,
                    onBack = { navController.popBackStack() },
                    onEquipBundle = { viewModel.equipBundle(it) },
                    onOpenLuckRoyale = {
                        navController.navigate(ROUTE_LUCK_ROYALE) {
                            popUpTo(ROUTE_LOBBY)
                        }
                    },
                    onOpenTopUp = { navController.navigate(ROUTE_TOPUP) },
                    onShowGoldHint = { viewModel.showToast("Play BR, CS, Lone Wolf or Missions to earn Gold!") }
                )
            }

            composable(ROUTE_STORE) {
                StoreScreen(
                    profile = profile,
                    unlockedIds = unlockedIds,
                    onBack = { navController.popBackStack() },
                    onBuyBundle = { bundle, withDiamonds -> viewModel.buyBundle(bundle, withDiamonds) },
                    onBuyWeapon = { weapon, withDiamonds -> viewModel.buyWeapon(weapon, withDiamonds) },
                    onEquipBundle = { viewModel.equipBundle(it) },
                    onEquipWeapon = { viewModel.equipWeapon(it) },
                    onOpenTopUp = { navController.navigate(ROUTE_TOPUP) },
                    onShowGoldHint = { viewModel.showToast("Play BR, CS, Lone Wolf or Missions to earn Gold!") }
                )
            }

            composable(ROUTE_WEAPONS) {
                WeaponArmoryScreen(
                    profile = profile,
                    unlockedIds = unlockedIds,
                    onBack = { navController.popBackStack() },
                    onEquipWeapon = { viewModel.equipWeapon(it) },
                    onOpenStore = {
                        navController.navigate(ROUTE_STORE) {
                            popUpTo(ROUTE_LOBBY)
                        }
                    },
                    onOpenTopUp = { navController.navigate(ROUTE_TOPUP) },
                    onShowGoldHint = { viewModel.showToast("Play BR, CS, Lone Wolf or Missions to earn Gold!") }
                )
            }

            composable(ROUTE_TOPUP) {
                TopUpScreen(
                    profile = profile,
                    unlockedIds = unlockedIds,
                    isProcessingTopUp = isProcessingTopUp,
                    onBack = { navController.popBackStack() },
                    onConfirmTopUp = { pkg, method, onDone ->
                        viewModel.performTopUp(pkg, method, onDone)
                    },
                    onClaimTopUpMilestone = { reward ->
                        viewModel.claimTopUpMilestone(reward)
                    },
                    onShowGoldHint = { viewModel.showToast("Play BR, CS, Lone Wolf or Missions to earn Gold!") }
                )
            }

            composable(
                route = ROUTE_MATCH,
                arguments = listOf(navArgument("mode") { type = NavType.StringType })
            ) { backStackEntry ->
                val modeName = backStackEntry.arguments?.getString("mode") ?: GameModeType.BR_RANKED.name
                val mode = GameModeType.entries.firstOrNull { it.name == modeName } ?: GameModeType.BR_RANKED
                MatchScreen(
                    mode = mode,
                    profile = profile,
                    matchSummary = matchSummary,
                    onMatchCompleted = { placement, totalTeams, kills, damage, roundsWon ->
                        viewModel.recordMatchResult(
                            mode = mode,
                            placement = placement,
                            totalTeams = totalTeams,
                            kills = kills,
                            damage = damage,
                            roundsWon = roundsWon
                        )
                    },
                    onExitToLobby = {
                        viewModel.dismissMatchSummary()
                        navController.popBackStack()
                    }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 78.dp)
        )
    }
}
