package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ActiveExercise
import com.example.model.ActiveSet
import com.example.model.ExerciseType
import com.example.model.RpeScale
import com.example.model.SetType
import com.example.model.WorkoutSummary
import com.example.ui.components.EPTopAppBar
import com.example.ui.components.ExercisePickerDialog
import com.example.ui.components.RestTimerBanner
import com.example.ui.components.RpePickerModal
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmupOrange
import com.example.util.KeyboardUtils
import com.example.util.TimeFormatter
import com.example.viewmodel.WorkoutViewModel
import kotlinx.coroutines.flow.StateFlow

@Composable
fun LiveWorkoutScreen(
    viewModel: WorkoutViewModel,
    onWorkoutFinished: (WorkoutSummary) -> Unit,
    onWorkoutCancelled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()

    // Solicita permissão para notificações pop-up no Android 13+ (API 33+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { _ -> }

        LaunchedEffect(Unit) {
            val check = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (check != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(context) {
        viewModel.setApplicationContext(context)
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    var showFinishConfirmDialog by remember { mutableStateOf(false) }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showEditRestDialog by remember { mutableStateOf(false) }
    var exerciseForRestEdit by remember { mutableStateOf<ActiveExercise?>(null) }

    val workout = activeWorkout
    if (workout == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nenhum treino em andamento", color = TextSecondary)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onWorkoutCancelled,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg)
                ) {
                    Text("Voltar")
                }
            }
        }
        return
    }

    val exercisesCount by remember(workout.exercises) {
        derivedStateOf { workout.exercises.size }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBg,
        topBar = {
            EPTopAppBar(
                subtitle = workout.routineName,
                showBackButton = true,
                onBackClick = {
                    KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                    showCancelConfirmDialog = true
                },
                actions = {
                    // Estado do relógio isolado: nunca recompõe o LazyColumn a cada segundo
                    WorkoutElapsedBadge(elapsedSecondsFlow = viewModel.workoutElapsedTimeSeconds)

                    Button(
                        onClick = {
                            KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                            showFinishConfirmDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = DarkBg
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("btn_finish_live_workout")
                    ) {
                        Text(
                            text = "CONCLUIR",
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "live_workout_header", contentType = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "EXERCÍCIOS DA SESSÃO ($exercisesCount)",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        TextButton(
                            onClick = {
                                exerciseForRestEdit = null
                                showEditRestDialog = true
                            },
                            modifier = Modifier.testTag("btn_edit_workout_rest")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Descanso: ${workout.defaultRestBetweenSetsSeconds}s / ${workout.defaultRestBetweenExercisesSeconds}s",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (workout.exercises.isEmpty()) {
                    item(key = "empty_workout_placeholder", contentType = "empty_placeholder") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Nenhum exercício adicionado a esta sessão.", color = TextMuted, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { showAddExerciseDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg)
                                ) {
                                    Text("+ Adicionar Primeiro Exercício", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = workout.exercises,
                        key = { it.localId },
                        contentType = { "active_exercise_card" }
                    ) { activeExercise ->
                        val localId = activeExercise.localId
                        val onStartStopwatch = remember(localId, viewModel) {
                            { setId: String -> viewModel.startSetStopwatch(localId, setId) }
                        }
                        val onPauseStopwatch = remember(localId, viewModel) {
                            { setId: String -> viewModel.pauseSetStopwatch(localId, setId) }
                        }
                        val onUpdateTime = remember(localId, viewModel) {
                            { setId: String, time: Int -> viewModel.updateSetTime(localId, setId, time) }
                        }
                        val onAddSet = remember(localId, viewModel, keyboardController, focusManager) {
                            {
                                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                                viewModel.addSetToExercise(localId, SetType.NORMAL)
                            }
                        }
                        val onAddWarmupSet = remember(localId, viewModel, keyboardController, focusManager) {
                            {
                                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                                viewModel.addSetToExercise(localId, SetType.WARMUP)
                            }
                        }
                        val onToggleWarmupType = remember(localId, viewModel) {
                            { setId: String -> viewModel.toggleWarmupSetType(localId, setId) }
                        }
                        val onRemoveSet = remember(localId, viewModel, keyboardController, focusManager) {
                            { setId: String ->
                                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                                viewModel.removeSetFromExercise(localId, setId)
                            }
                        }
                        val onUpdateSet = remember(localId, viewModel) {
                            { setId: String, weight: Float, reps: Int, type: SetType ->
                                viewModel.updateSet(localId, setId, weight, reps, type)
                            }
                        }
                        val onUpdateSetRpe = remember(localId, viewModel) {
                            { setId: String, rpe: Float? -> viewModel.updateSetRpe(localId, setId, rpe) }
                        }
                        val onToggleSetCompleted = remember(localId, viewModel, context, keyboardController, focusManager) {
                            { setId: String ->
                                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                                viewModel.toggleSetCompleted(localId, setId, context)
                            }
                        }
                        val onUpdateNotes = remember(localId, viewModel) {
                            { notes: String -> viewModel.updateExerciseNotes(localId, notes) }
                        }
                        val onEditRest = remember(activeExercise) {
                            {
                                exerciseForRestEdit = activeExercise
                                showEditRestDialog = true
                            }
                        }
                        val onRemoveExercise = remember(localId, viewModel, keyboardController, focusManager) {
                            {
                                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                                viewModel.removeExerciseFromWorkout(localId)
                            }
                        }

                        ActiveExerciseCard(
                            exercise = activeExercise,
                            runningStopwatchSetIdFlow = viewModel.runningStopwatchSetId,
                            onStartStopwatch = onStartStopwatch,
                            onPauseStopwatch = onPauseStopwatch,
                            onUpdateTime = onUpdateTime,
                            onAddSet = onAddSet,
                            onAddWarmupSet = onAddWarmupSet,
                            onToggleWarmupType = onToggleWarmupType,
                            onRemoveSet = onRemoveSet,
                            onUpdateSet = onUpdateSet,
                            onUpdateSetRpe = onUpdateSetRpe,
                            onToggleSetCompleted = onToggleSetCompleted,
                            onUpdateNotes = onUpdateNotes,
                            onEditRest = onEditRest,
                            onRemoveExercise = onRemoveExercise
                        )
                    }
                }

                item(key = "btn_add_exercise", contentType = "action_button") {
                    OutlinedButton(
                        onClick = { showAddExerciseDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_add_exercise_to_live_workout"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = Brush.horizontalGradient(listOf(GoldPrimary, GoldLight))
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp), tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("+ Adicionar Exercício à Sessão", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                item(key = "btn_cancel_workout", contentType = "cancel_button") {
                    TextButton(
                        onClick = { showCancelConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Descartar / Cancelar Treino",
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                    }
                }

                // Espaço para o banner flutuante do timer de descanso não cobrir o último item
                item(key = "live_bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(110.dp))
                }
            }

            // Banner de Descanso totalmente isolado em overlay: não força relayout do LazyColumn ao animar nem recompõe a lista a cada segundo
            IsolatedRestTimerBar(
                viewModel = viewModel,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    // Finish Workout Confirmation Dialog
    if (showFinishConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showFinishConfirmDialog = false },
            title = { Text("Concluir Treino", color = GoldPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Deseja finalizar a sessão agora e gerar o resumo de performance?", color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = {
                        showFinishConfirmDialog = false
                        viewModel.finishWorkout { summary ->
                            onWorkoutFinished(summary)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                    modifier = Modifier.testTag("btn_confirm_finish_workout")
                ) {
                    Text("Sim, Concluir!", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishConfirmDialog = false }) {
                    Text("Continuar Treinando", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }

    // Cancel Workout Confirmation Dialog
    if (showCancelConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmDialog = false },
            title = { Text("Descartar Treino", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
            text = { Text("Deseja realmente sair? Os dados desta sessão não serão salvos no histórico.", color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirmDialog = false
                        viewModel.cancelWorkout()
                        onWorkoutCancelled()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmDialog = false }) {
                    Text("Voltar", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }

    // Add Exercise to Live Workout Dialog with Instant Search & Quick Creation
    if (showAddExerciseDialog) {
        ExercisePickerDialog(
            title = "Adicionar Exercício ao Treino",
            availableExercises = allExercises,
            onDismiss = { showAddExerciseDialog = false },
            onSelect = { ex ->
                viewModel.addExerciseToWorkout(ex)
                showAddExerciseDialog = false
            },
            onCreateExercise = { name, group, equip, notes, type, synergists, defaultWarmupSets, onCreated ->
                viewModel.addCustomExercise(name, group, equip, notes, type, synergists, defaultWarmupSets) { created ->
                    onCreated(created)
                }
            }
        )
    }

    // Edit Rest Times Dialog
    if (showEditRestDialog) {
        val targetEx = exerciseForRestEdit
        var restSetsText by remember(targetEx?.localId) {
            mutableStateOf((targetEx?.restBetweenSetsSeconds ?: workout.defaultRestBetweenSetsSeconds).toString())
        }
        var restExercisesText by remember(targetEx?.localId) {
            mutableStateOf((targetEx?.restBetweenExercisesSeconds ?: workout.defaultRestBetweenExercisesSeconds).toString())
        }

        AlertDialog(
            onDismissRequest = {
                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                showEditRestDialog = false
            },
            title = {
                Text(
                    text = if (targetEx != null) "Descanso: ${targetEx.name}" else "Descansos Padrão do Treino",
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = restSetsText,
                        onValueChange = { restSetsText = it },
                        label = { Text("Tempo entre Séries (segundos)") },
                        placeholder = { Text("ex: 60", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = restExercisesText,
                        onValueChange = { restExercisesText = it },
                        label = { Text("Tempo entre Exercícios (segundos)") },
                        placeholder = { Text("ex: 120", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                        val setsVal = restSetsText.toIntOrNull() ?: targetEx?.restBetweenSetsSeconds ?: workout.defaultRestBetweenSetsSeconds
                        val exercisesVal = restExercisesText.toIntOrNull() ?: targetEx?.restBetweenExercisesSeconds ?: workout.defaultRestBetweenExercisesSeconds
                        viewModel.updateRestTimes(targetEx?.localId, setsVal, exercisesVal)
                        showEditRestDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg)
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                    showEditRestDialog = false
                }) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }

    // Pop-up de conclusão do descanso também isolado para não recompor a lista
    IsolatedTimerCompletionDialog(viewModel = viewModel)
}

@Composable
private fun WorkoutElapsedBadge(elapsedSecondsFlow: StateFlow<Long>) {
    val elapsedTimeSeconds by elapsedSecondsFlow.collectAsStateWithLifecycle()
    val timeFormatted by remember(elapsedTimeSeconds) {
        derivedStateOf { TimeFormatter.formatWorkoutDuration(elapsedTimeSeconds) }
    }

    Surface(
        color = DarkSurfaceVariant,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.padding(end = 6.dp)
    ) {
        Text(
            text = timeFormatted,
            color = GoldLight,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun IsolatedRestTimerBar(
    viewModel: WorkoutViewModel,
    modifier: Modifier = Modifier
) {
    val restTimerVisible by viewModel.restTimerVisible.collectAsStateWithLifecycle()
    val restTimerRemaining by viewModel.restTimerRemaining.collectAsStateWithLifecycle()
    val restTimerTotal by viewModel.restTimerTotal.collectAsStateWithLifecycle()
    val restTimerIsRunning by viewModel.restTimerIsRunning.collectAsStateWithLifecycle()
    val restTimerLabel by viewModel.restTimerLabel.collectAsStateWithLifecycle()

    val onAddSeconds = remember(viewModel) { { sec: Int -> viewModel.addTimerSeconds(sec) } }
    val onTogglePause = remember(viewModel) { { viewModel.togglePauseTimer() } }
    val onSkip = remember(viewModel) { { viewModel.skipTimer() } }

    RestTimerBanner(
        visible = restTimerVisible,
        remainingSeconds = restTimerRemaining,
        totalSeconds = restTimerTotal,
        isRunning = restTimerIsRunning,
        timerLabel = restTimerLabel,
        onAddSeconds = onAddSeconds,
        onTogglePause = onTogglePause,
        onSkip = onSkip,
        modifier = modifier
    )
}

@Composable
private fun IsolatedTimerCompletionDialog(viewModel: WorkoutViewModel) {
    val restTimerCompletedAlert by viewModel.restTimerCompletedAlert.collectAsStateWithLifecycle()
    if (restTimerCompletedAlert != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissCompletionAlert() },
            icon = {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(GoldPrimary.copy(alpha = 0.15f))
                        .border(1.5.dp, GoldPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Descanso finalizado!",
                    color = GoldLight,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissCompletionAlert() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = DarkBg
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_dismiss_timer_alert")
                ) {
                    Text(
                        text = "OK",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }
}

@Composable
private fun ActiveExerciseCard(
    exercise: ActiveExercise,
    runningStopwatchSetIdFlow: StateFlow<String?>,
    onStartStopwatch: (setId: String) -> Unit,
    onPauseStopwatch: (setId: String) -> Unit,
    onUpdateTime: (setId: String, timeSeconds: Int) -> Unit,
    onAddSet: () -> Unit,
    onAddWarmupSet: () -> Unit,
    onToggleWarmupType: (setId: String) -> Unit,
    onRemoveSet: (String) -> Unit,
    onUpdateSet: (setId: String, weight: Float, reps: Int, type: SetType) -> Unit,
    onUpdateSetRpe: (setId: String, rpe: Float?) -> Unit,
    onToggleSetCompleted: (String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onEditRest: () -> Unit,
    onRemoveExercise: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val synergistsText by remember(exercise.synergists) {
        derivedStateOf {
            if (exercise.synergists.isEmpty()) "" else {
                "Sinergistas (+0,5): ${exercise.synergists.joinToString(", ") { it.displayName }}"
            }
        }
    }

    val indexedSets by remember(exercise.sets) {
        derivedStateOf {
            var workingCounter = 0
            exercise.sets.map { set ->
                val workingNum = if (set.type == SetType.WARMUP) null else {
                    workingCounter += 1
                    workingNumOrCount(workingCounter)
                }
                set to workingNum
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .testTag("live_exercise_card_${exercise.exerciseId}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Exercise Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        color = GoldLight,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = exercise.muscleGroup.displayName.uppercase(),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!exercise.previousRpeSummary.isNullOrBlank()) {
                            Text("•", color = TextMuted, fontSize = 11.sp)
                            Text(
                                text = exercise.previousRpeSummary,
                                color = GoldAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("previous_rpe_badge_${exercise.exerciseId}")
                            )
                        }
                    }
                    if (synergistsText.isNotEmpty()) {
                        Text(
                            text = synergistsText,
                            color = GoldLight.copy(alpha = 0.8f),
                            fontSize = 10.5.sp,
                            maxLines = 1
                        )
                    }
                }

                // Action icons: Direct Delete & Options Menu
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRemoveExercise,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("btn_remove_exercise_${exercise.exerciseId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remover Exercício",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Opções", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(DarkSurfaceElevated)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Configurar Descanso", color = TextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onEditRest()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Remover Exercício", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onRemoveExercise()
                                }
                            )
                        }
                    }
                }
            }

            // Quick Execution Notes Field
            OutlinedTextField(
                value = exercise.notes,
                onValueChange = onUpdateNotes,
                placeholder = { Text("Observações (ex: banco 3, foco na descida...)", color = TextMuted, fontSize = 12.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag("input_exercise_notes_${exercise.exerciseId}"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary.copy(alpha = 0.5f),
                    unfocusedBorderColor = DarkSurfaceVariant,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = DarkSurfaceVariant,
                    unfocusedContainerColor = DarkSurfaceVariant
                ),
                shape = RoundedCornerShape(8.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Dynamic Table Headers
            when (exercise.exerciseType) {
                ExerciseType.BODYWEIGHT -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SÉRIE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ANTERIOR", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("REPETIÇÕES", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(76.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RPE", color = GoldLight, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("✓", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("", modifier = Modifier.width(26.dp))
                    }
                }
                ExerciseType.TIME_BASED -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SÉRIE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ANTERIOR", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("TEMPO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(68.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AÇÃO", color = GoldLight, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(52.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("✓", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("", modifier = Modifier.width(26.dp))
                    }
                }
                ExerciseType.WEIGHT_REPS -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SÉRIE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ANTERIOR", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CARGA", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(58.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("REPS", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RPE", color = GoldLight, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("✓", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("", modifier = Modifier.width(26.dp))
                    }
                }
            }

            // Sets rows com chaves únicas estáveis (key(set.id))
            indexedSets.forEach { (set, workingNum) ->
                key(set.id) {
                    SetRowItem(
                        exerciseName = exercise.name,
                        exerciseType = exercise.exerciseType,
                        set = set,
                        workingSetNumber = workingNum,
                        runningStopwatchSetIdFlow = runningStopwatchSetIdFlow,
                        onStartStopwatch = { onStartStopwatch(set.id) },
                        onPauseStopwatch = { onPauseStopwatch(set.id) },
                        onUpdateTime = { time -> onUpdateTime(set.id, time) },
                        onUpdate = { weight, reps, type ->
                            onUpdateSet(set.id, weight, reps, type)
                        },
                        onToggleWarmupType = { onToggleWarmupType(set.id) },
                        onUpdateRpe = { rpe ->
                            onUpdateSetRpe(set.id, rpe)
                        },
                        onToggleCompleted = {
                            KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                            onToggleSetCompleted(set.id)
                        },
                        onDelete = {
                            KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                            onRemoveSet(set.id)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Add Set Buttons (+ Aquecimento e + Série)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                        onAddWarmupSet()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("btn_add_warmup_set_${exercise.exerciseId}"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmupOrange),
                    border = androidx.compose.foundation.BorderStroke(1.dp, WarmupOrange.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = WarmupOrange)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Aquecimento", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                        onAddSet()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("btn_add_set_${exercise.exerciseId}"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = Brush.horizontalGradient(listOf(DarkSurfaceVariant, GoldPrimary.copy(alpha = 0.5f)))
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("+ Série", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

private fun workingNumOrCount(value: Int): Int = value

@Composable
private fun TableNumericInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Number,
    fontSize: TextUnit = 12.sp,
    textColor: Color = TextPrimary,
    fontStyle: FontStyle = FontStyle.Normal,
    onFocusChanged: (Boolean) -> Unit = {},
    testTag: String = ""
) {
    var isFocused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .testTag(testTag)
            .height(44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(DarkSurface)
            .border(
                width = 1.dp,
                color = if (isFocused) GoldPrimary else DarkSurfaceVariant,
                shape = RoundedCornerShape(6.dp)
            )
            .onFocusChanged {
                isFocused = it.isFocused
                onFocusChanged(it.isFocused)
            },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(
            color = textColor,
            fontSize = fontSize,
            fontWeight = if (fontStyle == FontStyle.Italic) FontWeight.Medium else FontWeight.Bold,
            fontStyle = fontStyle,
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(GoldPrimary),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = TextMuted,
                        fontSize = fontSize,
                        fontStyle = fontStyle,
                        textAlign = TextAlign.Center
                    )
                }
                innerTextField()
            }
        }
    )
}

@Composable
private fun SetRowItem(
    exerciseName: String,
    exerciseType: ExerciseType,
    set: ActiveSet,
    workingSetNumber: Int?,
    runningStopwatchSetIdFlow: StateFlow<String?>,
    onStartStopwatch: () -> Unit,
    onPauseStopwatch: () -> Unit,
    onUpdateTime: (Int) -> Unit,
    onUpdate: (weight: Float, reps: Int, type: SetType) -> Unit,
    onToggleWarmupType: () -> Unit,
    onUpdateRpe: (rpe: Float?) -> Unit,
    onToggleCompleted: () -> Unit,
    onDelete: () -> Unit
) {
    fun formatWeight(w: Float): String {
        return if (w <= 0f) "" else if (w % 1f == 0f) w.toInt().toString() else w.toString()
    }

    var isWeightFocused by remember(set.id) { mutableStateOf(false) }
    var isRepsFocused by remember(set.id) { mutableStateOf(false) }
    var isTimeFocused by remember(set.id) { mutableStateOf(false) }

    var weightText by remember(set.id) { mutableStateOf(formatWeight(set.weightKg)) }
    var repsText by remember(set.id) { mutableStateOf(if (set.reps <= 0) "" else set.reps.toString()) }
    var timeText by remember(set.id) {
        mutableStateOf(if (set.timeSeconds <= 0) "" else TimeFormatter.formatMmSs(set.timeSeconds))
    }

    LaunchedEffect(set.weightKg, isWeightFocused) {
        if (!isWeightFocused) {
            val formatted = formatWeight(set.weightKg)
            if (weightText != formatted) weightText = formatted
        }
    }

    LaunchedEffect(set.reps, isRepsFocused) {
        if (!isRepsFocused) {
            val formatted = if (set.reps <= 0) "" else set.reps.toString()
            if (repsText != formatted) repsText = formatted
        }
    }

    LaunchedEffect(set.timeSeconds, isTimeFocused) {
        if (!isTimeFocused) {
            val formatted = if (set.timeSeconds <= 0) "" else TimeFormatter.formatMmSs(set.timeSeconds)
            if (timeText != formatted) timeText = formatted
        }
    }

    var showRpePicker by remember { mutableStateOf(false) }

    if (showRpePicker) {
        RpePickerModal(
            exerciseName = exerciseName,
            setNumber = set.setNumber,
            currentWeightKg = set.weightKg,
            currentReps = set.reps,
            selectedRpe = set.rpe,
            onSelectRpe = onUpdateRpe,
            onDismiss = { showRpePicker = false }
        )
    }

    val isWarmup = set.type == SetType.WARMUP
    val rowBg = when {
        set.isCompleted -> SuccessGreen.copy(alpha = 0.12f)
        isWarmup -> WarmupOrange.copy(alpha = 0.08f)
        else -> DarkSurfaceVariant.copy(alpha = 0.4f)
    }
    val checkBorderColor = when {
        set.isCompleted -> SuccessGreen
        isWarmup -> WarmupOrange.copy(alpha = 0.6f)
        else -> GoldPrimary.copy(alpha = 0.5f)
    }
    val rowTextColor = if (isWarmup) TextSecondary else TextPrimary
    val rowFontStyle = if (isWarmup) FontStyle.Italic else FontStyle.Normal

    val prevText = remember(
        isWarmup,
        exerciseType,
        set.previousTimeSeconds,
        set.previousReps,
        set.previousWeightKg
    ) {
        if (isWarmup) {
            "Aquec."
        } else {
            when (exerciseType) {
                ExerciseType.TIME_BASED -> {
                    if (set.previousTimeSeconds != null && set.previousTimeSeconds > 0) {
                        TimeFormatter.formatMmSs(set.previousTimeSeconds)
                    } else "-"
                }
                ExerciseType.BODYWEIGHT -> {
                    if (set.previousReps != null && set.previousReps > 0) {
                        "${set.previousReps} reps"
                    } else "-"
                }
                ExerciseType.WEIGHT_REPS -> {
                    if (set.previousWeightKg != null && set.previousReps != null && (set.previousWeightKg > 0f || set.previousReps > 0)) {
                        val weightStr = if (set.previousWeightKg % 1f == 0f) "${set.previousWeightKg.toInt()}kg" else "${set.previousWeightKg}kg"
                        "$weightStr x ${set.previousReps}"
                    } else "-"
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(rowBg)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isWarmup) WarmupOrange.copy(alpha = 0.18f) else Color.Transparent)
                .clickable { onToggleWarmupType() }
                .testTag("btn_toggle_set_type_${set.setNumber}"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isWarmup) "AQ" else "${workingSetNumber ?: set.setNumber}",
                color = if (isWarmup) WarmupOrange else TextPrimary,
                fontSize = if (isWarmup) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = rowFontStyle
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Text(
            text = prevText,
            color = if (isWarmup) WarmupOrange.copy(alpha = 0.75f) else TextMuted,
            fontSize = 9.sp,
            fontStyle = rowFontStyle,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Spacer(modifier = Modifier.width(4.dp))

        when (exerciseType) {
            ExerciseType.BODYWEIGHT -> {
                TableNumericInputField(
                    value = repsText,
                    onValueChange = {
                        repsText = it
                        val r = it.toIntOrNull() ?: 0
                        onUpdate(0f, r, set.type)
                    },
                    onFocusChanged = { isRepsFocused = it },
                    placeholder = "0",
                    keyboardType = KeyboardType.Number,
                    fontSize = 12.sp,
                    textColor = rowTextColor,
                    fontStyle = rowFontStyle,
                    modifier = Modifier.width(76.dp),
                    testTag = "input_reps_${set.setNumber}"
                )

                Spacer(modifier = Modifier.width(6.dp))

                RpeMiniButton(set = set, onOpenRpe = { showRpePicker = true })
            }
            ExerciseType.TIME_BASED -> {
                TableNumericInputField(
                    value = timeText,
                    onValueChange = {
                        timeText = it
                        val t = TimeFormatter.parseMmSsToSeconds(it)
                        onUpdateTime(t)
                    },
                    onFocusChanged = { isTimeFocused = it },
                    placeholder = "00:00",
                    keyboardType = KeyboardType.Text,
                    fontSize = 11.sp,
                    textColor = rowTextColor,
                    fontStyle = rowFontStyle,
                    modifier = Modifier.width(68.dp),
                    testTag = "input_time_${set.setNumber}"
                )

                Spacer(modifier = Modifier.width(4.dp))

                IsolatedStopwatchButton(
                    setId = set.id,
                    setNumber = set.setNumber,
                    runningStopwatchSetIdFlow = runningStopwatchSetIdFlow,
                    onStartStopwatch = onStartStopwatch,
                    onPauseStopwatch = onPauseStopwatch
                )
            }
            ExerciseType.WEIGHT_REPS -> {
                TableNumericInputField(
                    value = weightText,
                    onValueChange = {
                        weightText = it
                        val w = it.replace(",", ".").toFloatOrNull() ?: 0f
                        onUpdate(w, set.reps, set.type)
                    },
                    onFocusChanged = { isWeightFocused = it },
                    placeholder = "0",
                    keyboardType = KeyboardType.Decimal,
                    fontSize = 11.sp,
                    textColor = rowTextColor,
                    fontStyle = rowFontStyle,
                    modifier = Modifier.width(58.dp),
                    testTag = "input_weight_${set.setNumber}"
                )

                Spacer(modifier = Modifier.width(4.dp))

                TableNumericInputField(
                    value = repsText,
                    onValueChange = {
                        repsText = it
                        val r = it.toIntOrNull() ?: 0
                        onUpdate(set.weightKg, r, set.type)
                    },
                    onFocusChanged = { isRepsFocused = it },
                    placeholder = "0",
                    keyboardType = KeyboardType.Number,
                    fontSize = 11.sp,
                    textColor = rowTextColor,
                    fontStyle = rowFontStyle,
                    modifier = Modifier.width(46.dp),
                    testTag = "input_reps_${set.setNumber}"
                )

                Spacer(modifier = Modifier.width(4.dp))

                RpeMiniButton(set = set, onOpenRpe = { showRpePicker = true })
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (set.isCompleted) SuccessGreen else DarkSurfaceVariant)
                .border(1.dp, checkBorderColor, RoundedCornerShape(6.dp))
                .clickable { onToggleCompleted() }
                .testTag("checkbox_complete_set_${set.setNumber}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = if (set.isCompleted) "Concluído" else "Marcar como Concluído",
                tint = if (set.isCompleted) DarkBg else TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(26.dp)
                .testTag("btn_delete_set_${set.setNumber}")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remover Série",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun IsolatedStopwatchButton(
    setId: String,
    setNumber: Int,
    runningStopwatchSetIdFlow: StateFlow<String?>,
    onStartStopwatch: () -> Unit,
    onPauseStopwatch: () -> Unit
) {
    val runningStopwatchSetId by runningStopwatchSetIdFlow.collectAsStateWithLifecycle()
    val isStopwatchRunning by remember(setId, runningStopwatchSetId) {
        derivedStateOf { runningStopwatchSetId == setId }
    }

    Box(
        modifier = Modifier
            .width(52.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isStopwatchRunning) GoldPrimary else DarkSurface)
            .border(
                1.dp,
                if (isStopwatchRunning) GoldLight else GoldPrimary.copy(alpha = 0.5f),
                RoundedCornerShape(8.dp)
            )
            .clickable {
                if (isStopwatchRunning) onPauseStopwatch() else onStartStopwatch()
            }
            .testTag("btn_stopwatch_$setNumber"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isStopwatchRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isStopwatchRunning) "Pausar" else "Iniciar",
            tint = if (isStopwatchRunning) DarkBg else GoldPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RpeMiniButton(set: ActiveSet, onOpenRpe: () -> Unit) {
    val hasRpe = set.rpe != null
    val rpeColor = RpeScale.getColorForRpe(set.rpe)
    val rpeBadgeBg = if (hasRpe) rpeColor.copy(alpha = 0.18f) else DarkSurface
    val rpeBorderColor = if (hasRpe) rpeColor.copy(alpha = 0.85f) else DarkSurfaceVariant

    Box(
        modifier = Modifier
            .width(42.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(rpeBadgeBg)
            .border(1.dp, rpeBorderColor, RoundedCornerShape(6.dp))
            .clickable { onOpenRpe() }
            .testTag("btn_set_rpe_${set.setNumber}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (hasRpe) {
                Text(
                    text = RpeScale.formatRpe(set.rpe),
                    color = rpeColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "RPE",
                    color = rpeColor.copy(alpha = 0.8f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "RPE",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "+",
                    color = GoldPrimary.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
