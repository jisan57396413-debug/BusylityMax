package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BooyahCrimson
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CardSlate
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NightNavy
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

suspend fun signOutFromGoogleAndFirebase(context: Context) {
    withContext(NonCancellable) {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w("Auth", "Failed to clear credential state", e)
        }
        Firebase.auth.signOut()
    }
}

private suspend fun attemptAutoSignIn(
    activity: Activity,
    onSuccess: (String, String?) -> Unit
) {
    try {
        val credentialManager = CredentialManager.create(activity)
        val serverClientId = activity.getString(R.string.default_web_client_id)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        val result = credentialManager.getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user
            if (user != null) {
                onSuccess(user.email ?: "", user.displayName)
            }
        }
    } catch (_: NoCredentialException) {
        // Expected when no previously authorized Google account exists on device
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Silent Google sign-in cancelled", e)
    } catch (e: GetCredentialException) {
        Log.w("Auth", "Silent Google sign-in skipped: ${e.message}")
    } catch (e: Exception) {
        Log.w("Auth", "Silent Google sign-in failed", e)
    }
}

private suspend fun signInWithGoogleInteractive(
    activity: Activity,
    onLoadingChanged: (Boolean) -> Unit,
    onSuccess: (String, String?) -> Unit,
    onMessage: (String) -> Unit
) {
    onLoadingChanged(true)
    try {
        val credentialManager = CredentialManager.create(activity)
        val serverClientId = activity.getString(R.string.default_web_client_id)
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()
        val result = credentialManager.getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user
            if (user != null) {
                onSuccess(user.email ?: "", user.displayName)
            } else {
                onLoadingChanged(false)
                onMessage("Google Sign-In did not return an account.")
            }
        } else {
            onLoadingChanged(false)
            onMessage("Unsupported Google credential returned.")
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google sign-in cancelled by user", e)
        onLoadingChanged(false)
        onMessage("Google sign-in cancelled.")
    } catch (e: GetCredentialException) {
        Log.e("Auth", "Google sign-in failed", e)
        onLoadingChanged(false)
        onMessage("Google Sign-In failed: ${e.errorMessage ?: e.localizedMessage ?: "Try again"}")
    } catch (e: Exception) {
        Log.e("Auth", "Google sign-in failed", e)
        onLoadingChanged(false)
        onMessage("Google Sign-In error: ${e.localizedMessage ?: "Try again"}")
    }
}

@Composable
fun SplashLogoScreen(
    onSplashFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.84f) }
    val loadProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        loadProgress.animateTo(1f, animationSpec = tween(1350, easing = FastOutSlowInEasing))
        delay(220L)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040508))
            .testTag("splash_screen")
    ) {
        // Subtle radial crimson-amber studio backlight behind emblem
        Box(
            modifier = Modifier
                .size(340.dp)
                .align(Alignment.Center)
                .background(
                    Brush.radialGradient(
                        listOf(
                            BooyahCrimson.copy(alpha = 0.24f),
                            FlameOrange.copy(alpha = 0.09f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(logoAlpha.value)
                .scale(logoScale.value)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Custom Esports Phoenix-Shield Gaming Studio Emblem
            Image(
                painter = painterResource(id = R.drawable.img_busylity_logo_1796476943593),
                contentDescription = "Busylity Gaming Studio Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(138.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(BooyahCrimson, GoldCoin)),
                        shape = RoundedCornerShape(24.dp)
                    )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Garena-style bold studio title bar underneath the emblem
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 8.dp, height = 22.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(BooyahCrimson)
                )
                Text(
                    text = "BUSYLITY",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        letterSpacing = 6.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Game Name underneath studio logo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "BUSYLITY MAX ",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        letterSpacing = 2.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = BlazeAmber
                )
                Text(
                    text = "X ",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    fontWeight = FontWeight.Black,
                    color = BooyahCrimson
                )
                Text(
                    text = "Spider-Man",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        letterSpacing = 1.5.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        // Bottom loading progress bar (Free Fire launch feel)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "LOADING TACTICAL ARENA... ${(loadProgress.value * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                color = TextSecondary
            )
            LinearProgressIndicator(
                progress = { loadProgress.value },
                color = FlameOrange,
                trackColor = TacticalSlate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun LoginScreen(
    profile: PlayerProfileEntity,
    isGoogleSigningIn: Boolean,
    onGoogleLoadingChanged: (Boolean) -> Unit,
    onGoogleSignedIn: (String, String?) -> Unit,
    onAuthMessage: (String) -> Unit,
    onGuestSignIn: (String) -> Unit,
    onEnterLobby: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    var guestNameDraft by remember(profile.nickname) { mutableStateOf(profile.nickname) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null && !profile.isSignedIn && activity != null) {
            attemptAutoSignIn(activity) { email, displayName ->
                onGoogleSignedIn(email, displayName)
            }
        }
    }

    val pulseAlpha by rememberInfiniteTransition(label = "tap_begin").animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("login_screen")
    ) {
        // Fullscreen Spider-Man X Busylity Max atmospheric backdrop
        Image(
            painter = painterResource(id = R.drawable.bg_lobby_spiderman),
            contentDescription = "Busylity Max login artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Dark tactical vignette scrim for high legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            NightNavy.copy(alpha = 0.62f),
                            NightNavy.copy(alpha = 0.38f),
                            NightNavy.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Top Bar: Studio Logo + Game Name on Left, Session Status on Right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NightNavy.copy(alpha = 0.78f),
                border = BorderStroke(1.2.dp, BooyahCrimson.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_busylity_logo_1796476943593),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "BUSYLITY MAX ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BlazeAmber
                            )
                            Text(
                                text = "X ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = BooyahCrimson
                            )
                            Text(
                                text = "Spider-Man",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "BERMUDA EDITION • v1.0",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = DiamondCyan
                        )
                    }
                }
            }

            if (profile.isSignedIn) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TacticalSlate.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, BorderGlow),
                    modifier = Modifier
                        .testTag("login_signout_chip")
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSignOut)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Log out",
                            tint = FlameOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "LOG OUT",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom-Centered Free Fire Style Account Login / Tap To Begin Panel
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = NightNavy.copy(alpha = 0.90f),
            border = BorderStroke(1.5.dp, FlameOrange.copy(alpha = 0.72f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!profile.isSignedIn) {
                    Text(
                        text = "SIGN IN TO ENTER ARENA",
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.4.sp),
                        color = BlazeAmber,
                        fontWeight = FontWeight.ExtraBold
                    )

                    // Primary Google (Gmail) Sign-In via Jetpack Credential Manager + Firebase Auth
                    Button(
                        onClick = {
                            if (activity == null) {
                                onAuthMessage("Unable to launch Google Sign-In.")
                                return@Button
                            }
                            if (!isGoogleSigningIn) {
                                coroutineScope.launch {
                                    signInWithGoogleInteractive(
                                        activity = activity,
                                        onLoadingChanged = onGoogleLoadingChanged,
                                        onSuccess = onGoogleSignedIn,
                                        onMessage = onAuthMessage
                                    )
                                }
                            }
                        },
                        enabled = !isGoogleSigningIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF1F1F1F),
                            disabledContainerColor = Color.White.copy(alpha = 0.7f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("google_signin_button")
                    ) {
                        if (isGoogleSigningIn) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = Color(0xFF1A73E8),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "SYNCING GOOGLE ACCOUNT...",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A73E8)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "G",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "SIGN IN WITH GOOGLE",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = BorderGlow.copy(alpha = 0.5f))
                        Text(
                            text = "OR GUEST MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = BorderGlow.copy(alpha = 0.5f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = guestNameDraft,
                            onValueChange = { if (it.length <= 16) guestNameDraft = it },
                            label = { Text("Survivor Nickname") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FlameOrange,
                                unfocusedBorderColor = BorderGlow,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = FlameOrange,
                                unfocusedLabelColor = TextSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("guest_nickname_input")
                        )

                        Button(
                            onClick = { onGuestSignIn(guestNameDraft) },
                            enabled = !isGoogleSigningIn,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FlameOrange,
                                contentColor = NightNavy
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("guest_signin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Guest Sign In",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "GUEST SIGN IN",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Text(
                        text = "Sign in with Google to save & restore your account anytime. Guest saves on this device only.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                } else {
                    val isGoogleAccount = profile.authProvider == "GOOGLE"
                    val accountLabel = if (isGoogleAccount && profile.accountEmail.isNotBlank()) {
                        "GOOGLE • ${profile.accountEmail}"
                    } else {
                        "${profile.authProvider} • ${profile.nickname}"
                    }
                    Surface(
                        color = CardSlate.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SquadEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isGoogleAccount) Icons.Filled.CloudDone else Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = SquadEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = accountLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Lv ${profile.level} • ${profile.brRankPoints} RP",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldCoin
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(1.dp, BorderGlow),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("switch_account_button")
                        ) {
                            Text("SWITCH ACCOUNT", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }

                        Button(
                            onClick = onEnterLobby,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FlameOrange.copy(alpha = pulseAlpha),
                                contentColor = NightNavy
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tap_to_begin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Tap to Begin",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "TAP TO BEGIN",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}
