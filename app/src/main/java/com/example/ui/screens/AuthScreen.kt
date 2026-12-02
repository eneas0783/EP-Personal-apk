package com.example.ui.screens

import android.content.Context
import android.util.Log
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

private fun mapAuthErrorMessage(throwable: Throwable): String {
    return when (throwable) {
        is FirebaseNetworkException,
        is UnknownHostException,
        is SocketTimeoutException,
        is IOException ->
            "Sem conexão com a internet. Verifique sua rede e tente novamente."
        is FirebaseAuthInvalidCredentialsException ->
            "Credenciais inválidas ou expiradas. Tente entrar com sua conta Google novamente."
        is FirebaseAuthInvalidUserException ->
            "Esta conta não foi encontrada ou está desativada."
        is FirebaseAuthUserCollisionException ->
            "Este e-mail já está vinculado a outra forma de acesso."
        is FirebaseAuthException ->
            "Não foi possível autenticar no servidor (${throwable.errorCode}). Tente novamente."
        is GetCredentialException ->
            "Falha ao autenticar com o Google. Verifique sua conexão e conta no dispositivo."
        else ->
            "Erro de conexão ou autenticação ao entrar. Tente novamente."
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
                val msg = "Não foi possível concluir o login com o Google."
                errorMessage = msg
                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            }
        } else {
            val msg = "Tipo de credencial incompatível recebido."
            errorMessage = msg
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(Unit) {
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(context.getString(R.string.default_web_client_id))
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
            val msg = mapAuthErrorMessage(e)
            errorMessage = msg
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Long)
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
                val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(
                    context.getString(R.string.default_web_client_id)
                ).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build()
                val result = credentialManager.getCredential(context, request)
                handleGoogleCredentialResponse(result.credential)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: GetCredentialCancellationException) {
                Log.w(AUTH_TAG, "Google Sign-In cancelled by user", e)
            } catch (e: GetCredentialException) {
                Log.e(AUTH_TAG, "CredentialManager error during Google Sign-In", e)
                val msg = mapAuthErrorMessage(e)
                errorMessage = msg
                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Long)
            } catch (e: Exception) {
                Log.e(AUTH_TAG, "Unexpected error during Google Sign-In", e)
                val msg = mapAuthErrorMessage(e)
                errorMessage = msg
                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Long)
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
