package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.AppRole
import com.example.model.WorkoutSummary
import com.example.ui.screens.ExerciseLibraryScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LiveWorkoutScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.PostWorkoutSummaryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RoutinesScreen
import com.example.ui.screens.TrainerDashboardScreen
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.WorkoutViewModel

/**
 * 4 Abas Oficiais da Versão 1.02 + Painel Admin Exclusivo:
 * 1. PERFIL ("Perfil")
 * 2. TREINO ("Treino")
 * 3. EXERCÍCIOS ("Exercícios")
 * 4. HISTÓRICO ("Histórico")
 */
enum class Screen(val title: String, val icon: ImageVector) {
    PROFILE("Perfil", Icons.Default.Person),
    ROUTINES("Treino", Icons.Default.FitnessCenter),
    EXERCISES("Exercícios", Icons.Default.FormatListBulleted),
    HISTORY("Histórico", Icons.Default.History),
    TRAINER_DASHBOARD("Admin", Icons.Default.Group),
    LIVE_WORKOUT("Treino ao Vivo", Icons.Default.FitnessCenter),
    POST_WORKOUT_SUMMARY("Resumo", Icons.Default.FitnessCenter)
}

@Composable
fun EPTrainingApp(
    viewModel: WorkoutViewModel,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsState()
    val effectiveRole by viewModel.effectiveRole.collectAsState()
    var currentScreen by rememberSaveable { mutableStateOf(Screen.ROUTINES) }
    var activeSummary by remember { mutableStateOf<WorkoutSummary?>(null) }
    val isWorkoutActive by viewModel.isWorkoutActive.collectAsState()
    val pendingWorkout by viewModel.pendingWorkoutRecovery.collectAsState()
    val cloudActionMessage by viewModel.cloudActionMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(cloudActionMessage) {
        val message = cloudActionMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearCloudActionMessage()
        }
    }

    // Retenção e integridade de estado na rotação (Item 12):
    // Se houver treino ativo em andamento, garante permanência na tela de treino ao vivo
    LaunchedEffect(isWorkoutActive) {
        if (isWorkoutActive && currentScreen != Screen.POST_WORKOUT_SUMMARY && currentScreen != Screen.LIVE_WORKOUT) {
            currentScreen = Screen.LIVE_WORKOUT
        }
    }

    LaunchedEffect(effectiveRole) {
        if (effectiveRole != AppRole.ADMIN && currentScreen == Screen.TRAINER_DASHBOARD) {
            currentScreen = Screen.ROUTINES
        }
    }

    // ITEM 2: ONBOARDING E CRIAÇÃO DE PERFIL NO PRIMEIRO ACESSO
    // Se não houver perfil cadastrado no banco Room SQLite, exibe a tela de Onboarding
    if (userProfile == null) {
        OnboardingProfileScreen(
            viewModel = viewModel,
            onProfileCreated = {
                currentScreen = Screen.ROUTINES
            }
        )
        return
    }

    // Modal de recuperação de treino ativo em andamento (Item 9 e 13)
    if (pendingWorkout != null && !isWorkoutActive) {
        val routineName = pendingWorkout?.routineName ?: "Treino"
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { /* Modal fixo até decisão */ },
            title = {
                Text(
                    text = "Existe um treino em andamento.",
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Existe um treino em andamento (\"$routineName\"). Deseja continuar?",
                    color = TextPrimary
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        viewModel.resumePendingWorkout()
                        currentScreen = Screen.LIVE_WORKOUT
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = DarkBg
                    ),
                    modifier = Modifier.testTag("btn_resume_pending_workout")
                ) {
                    Text("Continuar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        viewModel.discardPendingWorkout()
                    },
                    modifier = Modifier.testTag("btn_discard_pending_workout")
                ) {
                    Text("Descartar", color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
            },
            containerColor = com.example.ui.theme.DarkSurfaceElevated
        )
    }

    // Controle de BackHandler do Android
    when (currentScreen) {
        Screen.LIVE_WORKOUT -> {
            BackHandler {
                currentScreen = Screen.ROUTINES
            }
        }
        Screen.POST_WORKOUT_SUMMARY -> {
            BackHandler {
                currentScreen = Screen.ROUTINES
            }
        }
        Screen.PROFILE, Screen.EXERCISES, Screen.HISTORY, Screen.TRAINER_DASHBOARD -> {
            BackHandler {
                currentScreen = Screen.ROUTINES
            }
        }
        Screen.ROUTINES -> {
            // Comportamento padrão do sistema
        }
    }

    val showBottomBar = currentScreen != Screen.LIVE_WORKOUT && currentScreen != Screen.POST_WORKOUT_SUMMARY

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                // Item 3: Linha divisória com efeito degradê dourado (#D4AF37) idêntico à Top Bar,
                // sem espaço ou deslocamento em branco abaixo dela, e ícones ajustados para 20.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DarkBg,
                                        GoldPrimary,
                                        GoldLight,
                                        GoldPrimary,
                                        DarkBg
                                    )
                                )
                            )
                    )

                    NavigationBar(
                        containerColor = DarkBg,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("main_bottom_nav_bar")
                    ) {
                        // 4 Abas Oficiais na ordem exata:
                        // 1. ABA "PERFIL"
                        // 2. ABA "TREINO"
                        // 3. ABA "EXERCÍCIOS"
                        // 4. ABA "HISTÓRICO"
                        val mainTabs = remember(effectiveRole) {
                            if (effectiveRole == AppRole.ADMIN) {
                                listOf(
                                    Screen.PROFILE,
                                    Screen.ROUTINES,
                                    Screen.EXERCISES,
                                    Screen.HISTORY,
                                    Screen.TRAINER_DASHBOARD
                                )
                            } else {
                                listOf(
                                    Screen.PROFILE,
                                    Screen.ROUTINES,
                                    Screen.EXERCISES,
                                    Screen.HISTORY
                                )
                            }
                        }

                        mainTabs.forEach { tab ->
                            val selected = currentScreen == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentScreen = tab },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.title,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.title,
                                        fontSize = if (mainTabs.size > 4) 10.sp else 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DarkBg,
                                    selectedTextColor = GoldPrimary,
                                    indicatorColor = GoldPrimary,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                Screen.PROFILE -> {
                    ProfileScreen(
                        viewModel = viewModel,
                        onSignOut = onSignOut
                    )
                }

                Screen.ROUTINES -> {
                    RoutinesScreen(
                        viewModel = viewModel,
                        onStartWorkout = { routineId ->
                            if (routineId != null) {
                                viewModel.startWorkoutFromRoutine(routineId)
                            } else {
                                viewModel.startEmptyWorkout("Treino Avulso")
                            }
                            currentScreen = Screen.LIVE_WORKOUT
                        },
                        onStartPrescribedWorkout = { prescribed ->
                            viewModel.startWorkoutFromPrescribedRoutine(prescribed)
                            currentScreen = Screen.LIVE_WORKOUT
                        },
                        onResumeActiveWorkout = {
                            currentScreen = Screen.LIVE_WORKOUT
                        }
                    )
                }

                Screen.LIVE_WORKOUT -> {
                    LiveWorkoutScreen(
                        viewModel = viewModel,
                        onWorkoutFinished = { summary ->
                            activeSummary = summary
                            currentScreen = Screen.POST_WORKOUT_SUMMARY
                        },
                        onWorkoutCancelled = {
                            currentScreen = Screen.ROUTINES
                        }
                    )
                }

                Screen.POST_WORKOUT_SUMMARY -> {
                    PostWorkoutSummaryScreen(
                        viewModel = viewModel,
                        summary = activeSummary,
                        onGoHome = {
                            currentScreen = Screen.ROUTINES
                        }
                    )
                }

                Screen.EXERCISES -> {
                    ExerciseLibraryScreen(
                        viewModel = viewModel
                    )
                }

                Screen.HISTORY -> {
                    HistoryScreen(
                        viewModel = viewModel
                    )
                }

                Screen.TRAINER_DASHBOARD -> {
                    TrainerDashboardScreen(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}
