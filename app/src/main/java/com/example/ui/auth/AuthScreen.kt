package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.SonoraCoral
import com.example.ui.theme.SonoraMint
import com.example.ui.theme.SonoraOutline
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary
import com.example.ui.theme.SonoraViolet
import com.example.ui.theme.SonoraVoid
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.sin

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }
}

enum class SocialProvider(
    val label: String,
    val providerId: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
) {
    X_TWITTER("X", "twitter.com", Icons.Rounded.Tag, SonoraTextPrimary, "social_signin_x"),
    GITHUB("GitHub", "github.com", Icons.Rounded.Code, SonoraMint, "social_signin_github"),
    APPLE("Apple", "apple.com", Icons.Rounded.PhoneIphone, SonoraTextPrimary, "social_signin_apple"),
    MICROSOFT("Microsoft", "microsoft.com", Icons.Rounded.Window, SonoraViolet, "social_signin_microsoft"),
}

fun onSocialProviderClicked(
    context: Context,
    provider: SocialProvider,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to open ${provider.label} Sign-In without an Activity context.")
        return
    }

    val auth = Firebase.auth
    val pending = auth.pendingAuthResult
    if (pending != null) {
        pending
            .addOnSuccessListener { onAuthSuccess() }
            .addOnFailureListener { e ->
                handleSocialAuthFailure(provider, e, onAuthError, onAuthCancelled)
            }
        return
    }

    val oauthProvider = OAuthProvider.newBuilder(provider.providerId).apply {
        if (provider == SocialProvider.APPLE) {
            scopes = listOf("email", "name")
        }
    }.build()

    auth.startActivityForSignInWithProvider(activity, oauthProvider)
        .addOnSuccessListener { onAuthSuccess() }
        .addOnFailureListener { e ->
            handleSocialAuthFailure(provider, e, onAuthError, onAuthCancelled)
        }
}

private fun handleSocialAuthFailure(
    provider: SocialProvider,
    error: Exception,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
) {
    val msg = error.message.orEmpty().lowercase()
    val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
    if ("cancel" in msg || "web_context_canceled" in msg || code == "ERROR_WEB_CONTEXT_CANCELED") {
        Log.w("Auth", "${provider.label} Sign-In cancelled: ${error.message}")
        onAuthCancelled()
        return
    }
    Log.e("Auth", "${provider.label} Sign-In failed (code=$code)", error)
    if (
        code == "ERROR_OPERATION_NOT_ALLOWED" ||
        "operation_not_allowed" in msg ||
        "operation-not-allowed" in msg ||
        "not enabled" in msg ||
        "configuration_not_found" in msg
    ) {
        onAuthError(
            "${provider.label} sign-in isn't turned on yet for this project. " +
                "Enable ${provider.label} in Firebase Console → Authentication → Sign-in method."
        )
    } else {
        onAuthError(error.localizedMessage ?: "${provider.label} sign-in failed. Please try again.")
    }
}

fun signOutFromSonora(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: () -> Unit = {},
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            onBeforeSignOut()
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var activeProviderLabel by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val pending = Firebase.auth.pendingAuthResult
        if (pending != null) {
            isLoading = true
            pending
                .addOnSuccessListener {
                    isLoading = false
                    onAuthSuccess()
                }
                .addOnFailureListener { e ->
                    isLoading = false
                    errorMessage = e.localizedMessage ?: "Social sign-in could not complete."
                }
        } else {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_pulse)
    } else null

    val infiniteTransition = rememberInfiniteTransition(label = "auth_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraVoid)
    ) {
        // Atmospheric full-bleed hero artwork
        AsyncImage(
            model = R.drawable.img_hero_pulse,
            contentDescription = "Sonora glowing soundwave backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .align(Alignment.TopCenter)
        )

        // Seamless obsidian fade overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x5508080D),
                            0.32f to Color(0xCC08080D),
                            0.55f to SonoraVoid,
                            1.0f to SonoraVoid,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            // Top free badge
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x6611111A),
                border = androidx.compose.foundation.BorderStroke(1.dp, SonoraMint.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(SonoraMint)
                    )
                    Text(
                        text = "ZERO ADS  •  FREE FOREVER",
                        style = MaterialTheme.typography.labelSmall,
                        color = SonoraMint,
                        letterSpacing = 1.2.sp
                    )
                }
            }

            // Centerpiece brand identity & animated audio wave
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                ) {
                    val bars = 32
                    val spacing = size.width / (bars + 1)
                    val centerY = size.height / 2f
                    val gradient = Brush.horizontalGradient(listOf(SonoraCoral, SonoraViolet, SonoraMint))
                    for (i in 0 until bars) {
                        val x = spacing * (i + 1)
                        val envelope = sin((i.toFloat() / (bars - 1)) * Math.PI).toFloat()
                        val amp = (0.28f + 0.72f * kotlin.math.abs(sin(phase + i * 0.42f))) * envelope
                        val halfHeight = (amp * size.height * 0.44f).coerceAtLeast(3.dp.toPx())
                        drawLine(
                            brush = gradient,
                            start = Offset(x, centerY - halfHeight),
                            end = Offset(x, centerY + halfHeight),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "SONORA",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 52.sp,
                        letterSpacing = 6.sp,
                        brush = Brush.horizontalGradient(listOf(SonoraTextPrimary, SonoraCoral, SonoraViolet))
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "No limits. Just music.",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SonoraTextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Stream unlimited ad-free sound, upload your own tracks free, sync glowing lyrics, and compose fresh songs in AI Studio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SonoraTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AuthFeaturePill(Icons.Rounded.AllInclusive, "Unlimited Listening", SonoraCoral)
                    AuthFeaturePill(Icons.Rounded.CloudUpload, "Free Uploads", SonoraMint)
                    AuthFeaturePill(Icons.Rounded.Lyrics, "Synced Lyrics", SonoraViolet)
                    AuthFeaturePill(Icons.Rounded.AutoAwesome, "AI Music Studio", SonoraCoral)
                }
            }

            // Bottom Sign-in CTA
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                errorMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SonoraCoral.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SonoraCoral.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = SonoraTextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = {
                        errorMessage = null
                        activeProviderLabel = "Google"
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                activeProviderLabel = null
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                activeProviderLabel = null
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                                activeProviderLabel = null
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SonoraTextPrimary,
                        contentColor = SonoraVoid,
                        disabledContainerColor = SonoraSurfaceElevated,
                        disabledContentColor = SonoraTextSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading && activeProviderLabel == "Google") {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = SonoraCoral,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Connecting with Google...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = SonoraCoral
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Continue with Google",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Divider for social media accounts (no Gmail required)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = SonoraOutline)
                    Text(
                        text = "OR USE A SOCIAL ACCOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = SonoraTextSecondary,
                        letterSpacing = 0.8.sp
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = SonoraOutline)
                }

                // 2x2 Social Media OAuth Grid (real Firebase Auth OAuthProvider)
                SocialProvider.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { provider ->
                            val isThisLoading = isLoading && activeProviderLabel == provider.label
                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    activeProviderLabel = provider.label
                                    isLoading = true
                                    onSocialProviderClicked(
                                        context = context,
                                        provider = provider,
                                        onAuthSuccess = {
                                            isLoading = false
                                            activeProviderLabel = null
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            activeProviderLabel = null
                                            errorMessage = msg
                                        },
                                        onAuthCancelled = {
                                            isLoading = false
                                            activeProviderLabel = null
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, SonoraOutline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = SonoraSurfaceElevated,
                                    contentColor = SonoraTextPrimary,
                                    disabledContainerColor = SonoraSurfaceElevated.copy(alpha = 0.55f),
                                    disabledContentColor = SonoraTextSecondary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag(provider.testTag)
                            ) {
                                if (isThisLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = provider.accent,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = provider.icon,
                                        contentDescription = null,
                                        tint = provider.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = provider.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onContinueAsGuest,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SonoraMint.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SonoraMint.copy(alpha = 0.08f),
                        contentColor = SonoraMint,
                        disabledContainerColor = SonoraSurfaceElevated.copy(alpha = 0.55f),
                        disabledContentColor = SonoraTextSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guest_sign_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = SonoraMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Continue as Guest",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Listen free immediately as a guest — sign in anytime to sync across devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SonoraTextSecondary.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthFeaturePill(
    icon: ImageVector,
    label: String,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(SonoraSurfaceElevated)
            .border(1.dp, SonoraOutline, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SonoraTextPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}
