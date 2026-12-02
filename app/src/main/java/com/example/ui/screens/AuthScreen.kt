package com.example.ui.screens

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private const val AUTH_TAG = "AuthScreen"

suspend fun signOutWithCredentialClear(context: Context) {
    withContext(NonCancellable) {
        FirebaseAuth.getInstance().signOut()
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Failed to clear credential state on sign-out", e)
        }
    }
}

private fun extractApiException(throwable: Throwable?): ApiException? {
    var current = throwable
    var depth = 0
    while (current != null && depth < 10) {
        if (current is ApiException) return current
        current = current.cause
        depth++
    }
    return null
}

private fun mapAuthErrorMessage(throwable: Throwable): String {
    val apiEx = extractApiException(throwable)
    if (apiEx != null) {
        val statusName = CommonStatusCodes.getStatusCodeString(apiEx.statusCode)
        val details = apiEx.localizedMessage ?: apiEx.message ?: statusName
        val shaHint = if (apiEx.statusCode == 10) {
            " (Verifique SHA-1 da chave de assinatura e default_web_client_id no Firebase)"
        } else {
            ""
        }
        return "Falha ao conectar [Código ${apiEx.statusCode}]: $statusName — $details$shaHint"
    }

    return when (throwable) {
        is FirebaseNetworkException,
        is UnknownHostException,
        is SocketTimeoutException,
        is IOException ->
            "Falha ao conectar [Rede]: Sem conexão com a internet (${throwable.localizedMessage ?: "verifique sua rede"})."
        is FirebaseAuthInvalidCredentialsException ->
            "Falha ao conectar [${throwable.errorCode}]: ${throwable.localizedMessage ?: "Credenciais inválidas ou expiradas."}"
        is FirebaseAuthInvalidUserException ->
            "Falha ao conectar [${throwable.errorCode}]: ${throwable.localizedMessage ?: "Conta não encontrada ou desativada."}"
        is FirebaseAuthUserCollisionException ->
            "Falha ao conectar [${throwable.errorCode}]: ${throwable.localizedMessage ?: "E-mail já vinculado a outro provedor."}"
        is FirebaseAuthException ->
            "Falha ao conectar [${throwable.errorCode}]: ${throwable.localizedMessage ?: "Erro no Firebase Auth."}"
        is GetCredentialException ->
            "Falha ao conectar [${throwable.type}]: ${throwable.errorMessage ?: throwable.localizedMessage ?: "Erro no Credential Manager."}"
        else ->
            "Falha ao conectar: ${throwable.localizedMessage ?: throwable::class.java.simpleName}"
    }
}

@Composable
fun AuthScreen(
    onSignedIn: (FirebaseUser) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var isLoading by remember { mutableStateOf(false) }
    var isAutoChecking by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    suspend fun showAuthFailure(msg: String) {
        errorMessage = msg
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Long)
    }

    fun resolveWebClientIdOrNull(): String? {
        val webClientId = context.getString(R.string.default_web_client_id).trim()
        return webClientId.takeIf { it.isNotBlank() }
    }

    fun checkPlayServicesAvailable(): String? {
        val availability = GoogleApiAvailability.getInstance()
        val statusCode = availability.isGooglePlayServicesAvailable(context)
        if (statusCode != ConnectionResult.SUCCESS) {
            val statusMsg = availability.getErrorString(statusCode)
            return "Google Play Services indisponível [Código $statusCode]: $statusMsg"
        }
        return null
    }

    suspend fun handleGoogleCredentialResponse(credential: androidx.credentials.Credential) {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
            val user = authResult.user
            if (user != null) {
                onSignedIn(user)
            } else {
                showAuthFailure("Falha ao conectar: FirebaseAuth retornou usuário nulo.")
            }
        } else {
            showAuthFailure("Falha ao conectar: tipo de credencial incompatível (${credential.type}).")
        }
    }

    LaunchedEffect(Unit) {
        try {
            val playError = checkPlayServicesAvailable()
            if (playError != null) {
                Log.w(AUTH_TAG, playError)
                return@LaunchedEffect
            }
            val webClientId = resolveWebClientIdOrNull()
            if (webClientId == null) {
                Log.e(AUTH_TAG, "default_web_client_id está vazio em R.string.default_web_client_id")
                return@LaunchedEffect
            }
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(context, request)
            handleGoogleCredentialResponse(result.credential)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: NoCredentialException) {
            // Nenhum login automático salvo ainda; permanece na tela de boas-vindas
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Auto sign-in cancelled by user", e)
        } catch (e: FirebaseNetworkException) {
            Log.w(AUTH_TAG, "Network error during auto sign-in", e)
            showAuthFailure(mapAuthErrorMessage(e))
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Auto sign-in skipped", e)
        } finally {
            isAutoChecking = false
        }
    }

    fun onGoogleSignInClicked() {
        if (isLoading) return
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                val playError = checkPlayServicesAvailable()
                if (playError != null) {
                    Log.e(AUTH_TAG, playError)
                    showAuthFailure(playError)
                    return@launch
                }

                val webClientId = resolveWebClientIdOrNull()
                if (webClientId == null) {
                    val msg = "Falha de configuração: R.string.default_web_client_id está vazio."
                    Log.e(AUTH_TAG, msg)
                    showAuthFailure(msg)
                    return@launch
                }

                val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build()
                val result = credentialManager.getCredential(context, request)
                handleGoogleCredentialResponse(result.credential)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: GetCredentialCancellationException) {
                Log.w(AUTH_TAG, "Google Sign-In cancelled/rejected (${e.type}): ${e.errorMessage}", e)
                val apiEx = extractApiException(e)
                val msg = if (apiEx != null) {
                    mapAuthErrorMessage(apiEx)
                } else {
                    "Falha/Cancelamento [${e.type}]: ${e.errorMessage ?: "Seleção cancelada ou assinatura SHA-1 não autorizada no Firebase."}"
                }
                showAuthFailure(msg)
            } catch (e: GetCredentialException) {
                Log.e(AUTH_TAG, "CredentialManager error during Google Sign-In (${e.type})", e)
                showAuthFailure(mapAuthErrorMessage(e))
            } catch (e: Exception) {
                Log.e(AUTH_TAG, "Unexpected error during Google Sign-In", e)
                showAuthFailure(mapAuthErrorMessage(e))
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(DarkSurface)
                        .border(2.dp, GoldPrimary, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ep_logo),
                        contentDescription = "Logo EP Training",
                        modifier = Modifier
                            .size(74.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "EP TRAINING",
                    color = GoldPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Treinos de alta performance, prescrição remota e evolução em nuvem.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AuthHighlightRow(
                            icon = Icons.Default.FitnessCenter,
                            title = "Séries de Aquecimento & Trabalho",
                            subtitle = "Controle preciso de volume, tonelagem e 1RM sem distorções."
                        )
                        AuthHighlightRow(
                            icon = Icons.Default.Group,
                            title = "Prescrição Remota do Personal",
                            subtitle = "Receba automaticamente suas fichas na aba Treino sem configurações extras."
                        )
                        AuthHighlightRow(
                            icon = Icons.Default.CloudSync,
                            title = "Histórico Sincronizado na Nuvem",
                            subtitle = "Cargas, repetições, RPE e horários salvos automaticamente ao finalizar."
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                if (isAutoChecking || isLoading) {
                    CircularProgressIndicator(
                        color = GoldPrimary,
                        modifier = Modifier
                            .size(36.dp)
                            .padding(bottom = 8.dp)
                    )
                    Text(
                        text = if (isAutoChecking) "Verificando sessão..." else "Conectando com Google...",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Button(
                    onClick = ::onGoogleSignInClicked,
                    enabled = !isLoading && !isAutoChecking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_google_sign_in"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = DarkBg,
                        disabledContainerColor = DarkSurfaceVariant,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Login,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "ENTRAR COM GOOGLE",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(DarkSurfaceVariant)
                .border(1.dp, GoldAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GoldPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GoldLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.5.sp
            )
        }
    }
}
