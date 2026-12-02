package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.runtime.LaunchedEffect
import com.example.data.remote.PrescribedRoutine
import com.example.data.remote.UiState
import com.example.ui.components.DatabaseBackupDialog
import com.example.ui.components.ExercisePickerDialog
import com.example.ui.components.VolumeProgressionDashboardCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import com.example.util.KeyboardUtils
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.ExerciseEntity
import com.example.data.entity.RoutineEntity
import com.example.data.entity.RoutineExerciseEntity
import com.example.model.MuscleGroup
import com.example.ui.components.EPTopAppBar
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmupOrange
import com.example.viewmodel.WorkoutViewModel

@Composable
fun RoutinesScreen(
    viewModel: WorkoutViewModel,
    onStartWorkout: (Long?) -> Unit,
    onResumeActiveWorkout: () -> Unit,
    onStartPrescribedWorkout: (PrescribedRoutine) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val routines by viewModel.allRoutines.collectAsState()
    val allExercises by viewModel.allExercises.collectAsState()
    val isWorkoutActive by viewModel.isWorkoutActive.collectAsState()
    val activeWorkout by viewModel.activeWorkout.collectAsState()
    val weeklyProgression by viewModel.weeklyVolumeProgression.collectAsState()
    val prescribedState by viewModel.prescribedRoutinesForStudent.collectAsState()
    val prescribedRoutines = (prescribedState as? UiState.Success)?.data.orEmpty()

    var showCreateRoutineDialog by remember { mutableStateOf(false) }
    var routineToEdit by remember { mutableStateOf<RoutineEntity?>(null) }
    var routineToDelete by remember { mutableStateOf<RoutineEntity?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.currentUserId) {
        viewModel.refreshStudentPrescribedRoutines()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBg,
        topBar = {
            EPTopAppBar(
                subtitle = "Fichas de Treino",
                actions = {
                    IconButton(
                        onClick = { showBackupDialog = true },
                        modifier = Modifier.testTag("btn_open_backup_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backup,
                            contentDescription = "Backup e Restauração",
                            tint = GoldPrimary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    routineToEdit = null
                    showCreateRoutineDialog = true
                },
                containerColor = GoldPrimary,
                contentColor = DarkBg,
                shape = CircleShape,
                modifier = Modifier.testTag("fab_create_routine")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Criar Nova Ficha",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active Workout Banner (if in progress)
            if (isWorkoutActive && activeWorkout != null) {
                item(key = "active_workout_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, GoldPrimary, RoundedCornerShape(14.dp))
                            .clickable { onResumeActiveWorkout() }
                            .testTag("active_workout_resume_banner"),
                        color = DarkSurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TREINO EM ANDAMENTO",
                                    color = GoldLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = activeWorkout?.routineName ?: "Treino",
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${activeWorkout?.exercises?.size ?: 0} exercícios na sessão",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                            Button(
                                onClick = onResumeActiveWorkout,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldPrimary,
                                    contentColor = DarkBg
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("btn_resume_active_workout")
                            ) {
                                Text("Retomar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Quick Start Workout Avulso Button
            item(key = "btn_empty_workout") {
                OutlinedButton(
                    onClick = { onStartWorkout(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_start_empty_workout"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = GoldLight
                    ),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = Brush.horizontalGradient(listOf(GoldPrimary, GoldLight))
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = GoldPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Iniciar Treino Livre / Avulso",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Weekly Volume Progression Feature Card with Trend Arrows
            item(key = "weekly_volume_card") {
                VolumeProgressionDashboardCard(
                    progressions = weeklyProgression,
                    onUpdateTarget = { group, target ->
                        viewModel.setCustomMuscleTarget(group, target)
                    }
                )
            }

            // Prescribed Routines from Administrator / Personal Trainer
            when (val pState = prescribedState) {
                is UiState.Loading -> {
                    item(key = "prescribed_loading") {
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    color = GoldPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Sincronizando fichas enviadas pelo Personal...",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "prescribed_error") {
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = pState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.refreshStudentPrescribedRoutines() }) {
                                    Text("Atualizar", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    if (prescribedRoutines.isNotEmpty()) {
                        item(key = "prescribed_header") {
                            Text(
                                text = "TREINOS PRESCRITOS PELO PERSONAL (${prescribedRoutines.size})",
                                color = GoldPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        }
                        items(prescribedRoutines, key = { "prescribed_${it.id}" }) { prescribed ->
                            PrescribedStudentRoutineCard(
                                prescribed = prescribed,
                                onStart = { onStartPrescribedWorkout(prescribed) }
                            )
                        }
                    }
                }
            }

            item(key = "routines_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SUAS FICHAS (${routines.size})",
                        color = GoldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            if (routines.isEmpty()) {
                item(key = "routines_empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhuma ficha criada ainda.\nToque no botão + para criar sua primeira ficha!",
                            color = TextMuted,
                            fontSize = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                items(routines, key = { it.id }) { routine ->
                    RoutineCard(
                        routine = routine,
                        onStart = { onStartWorkout(routine.id) },
                        onEdit = {
                            routineToEdit = routine
                            showCreateRoutineDialog = true
                        },
                        onDelete = { routineToDelete = routine }
                    )
                }
            }

            // Bottom spacer for FAB
            item(key = "routines_bottom_spacer") {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    // Delete confirmation dialog
    if (routineToDelete != null) {
        AlertDialog(
            onDismissRequest = { routineToDelete = null },
            title = { Text("Excluir Ficha", color = TextPrimary) },
            text = { Text("Deseja realmente excluir a ficha '${routineToDelete?.name}'?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        routineToDelete?.let { viewModel.deleteRoutine(it) }
                        routineToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { routineToDelete = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }

    // Create / Edit Routine Dialog
    if (showCreateRoutineDialog) {
        CreateOrEditRoutineDialog(
            routine = routineToEdit,
            availableExercises = allExercises,
            viewModel = viewModel,
            onDismiss = { showCreateRoutineDialog = false },
            onSave = { name, desc, restSets, restExercises, selectedExercises ->
                viewModel.createOrEditRoutine(
                    routineId = routineToEdit?.id,
                    name = name,
                    description = desc,
                    restSets = restSets,
                    restExercises = restExercises,
                    exercises = selectedExercises,
                    onDone = { showCreateRoutineDialog = false }
                )
            }
        )
    }

    // Database Backup & Restore Dialog
    if (showBackupDialog) {
        DatabaseBackupDialog(
            viewModel = viewModel,
            onDismiss = { showBackupDialog = false }
        )
    }
}

@Composable
private fun PrescribedStudentRoutineCard(
    prescribed: PrescribedRoutine,
    onStart: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.4.dp, GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .testTag("prescribed_routine_card_${prescribed.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Group,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PRESCRITO POR ${prescribed.trainerName.uppercase()}",
                    color = GoldPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = prescribed.name,
                color = GoldLight,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            if (prescribed.description.isNotBlank()) {
                Text(
                    text = prescribed.description,
                    color = TextSecondary,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            prescribed.exercises.take(4).forEach { ex ->
                val warmupTag = if (ex.warmupSets > 0) " (${ex.warmupSets} AQ)" else ""
                Text(
                    text = "• ${ex.exerciseName} — ${ex.targetSets}×${ex.targetReps}$warmupTag",
                    color = TextSecondary,
                    fontSize = 11.5.sp
                )
            }
            if (prescribed.exercises.size > 4) {
                Text(
                    text = "+ ${prescribed.exercises.size - 4} exercício(s)",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("btn_start_prescribed_${prescribed.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = DarkBg
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "INICIAR TREINO PRESCRITO",
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun RoutineCard(
    routine: RoutineEntity,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .testTag("routine_card_${routine.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = routine.name,
                    color = GoldLight,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar Ficha",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Excluir Ficha",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (routine.description.isNotBlank()) {
                Text(
                    text = routine.description,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Rest times tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = DarkSurfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Séries: ${routine.restTimeSeconds}s",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    color = DarkSurfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Exercícios: ${routine.restBetweenExercisesSeconds}s",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Start Workout Button
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("btn_start_routine_${routine.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = DarkBg
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "INICIAR TREINO",
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun CreateOrEditRoutineDialog(
    routine: RoutineEntity?,
    availableExercises: List<ExerciseEntity>,
    viewModel: WorkoutViewModel,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        desc: String,
        restSets: Int,
        restExercises: Int,
        exercises: List<RoutineExerciseEntity>
    ) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var name by remember { mutableStateOf(routine?.name ?: "") }
    var description by remember { mutableStateOf(routine?.description ?: "") }
    var restBetweenSetsText by remember { mutableStateOf(if (routine == null) "" else routine.restTimeSeconds.toString()) }
    var restBetweenExercisesText by remember { mutableStateOf(if (routine == null) "" else routine.restBetweenExercisesSeconds.toString()) }

    val selectedExercises = remember {
        mutableStateListOf<RoutineExerciseEntity>()
    }

    LaunchedEffect(routine?.id) {
        if (routine != null && routine.id > 0) {
            val loaded = viewModel.getRoutineExercisesSync(routine.id)
            selectedExercises.clear()
            selectedExercises.addAll(loaded)
        }
    }

    var showExercisePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
            onDismiss()
        },
        title = {
            Text(
                text = if (routine == null) "Nova Ficha de Treino" else "Editar Ficha",
                color = GoldPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "routine_name") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome da Ficha (ex: Treino A - Peito)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_routine_name"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true
                    )
                }

                item(key = "routine_desc") {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Foco / Descrição") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_routine_desc"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true
                    )
                }

                // Default Rest Times Header
                item(key = "routine_rest_header") {
                    Text(
                        text = "TEMPOS DE DESCANSO PADRÃO DA FICHA",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                item(key = "routine_rest_fields") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = restBetweenSetsText,
                            onValueChange = { restBetweenSetsText = it },
                            label = { Text("Entre Séries (s)") },
                            placeholder = { Text("ex: 60", color = TextMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_rest_sets"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                focusedLabelColor = GoldPrimary,
                                unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = restBetweenExercisesText,
                            onValueChange = { restBetweenExercisesText = it },
                            label = { Text("Entre Exercícios (s)") },
                            placeholder = { Text("ex: 120", color = TextMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_rest_exercises"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                focusedLabelColor = GoldPrimary,
                                unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            singleLine = true
                        )
                    }
                }

                // Exercises list inside this routine
                item(key = "routine_ex_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "EXERCÍCIOS DA FICHA (${selectedExercises.size})",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        TextButton(
                            onClick = { showExercisePicker = true },
                            modifier = Modifier.testTag("btn_add_exercise_to_routine")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ Adicionar", color = GoldPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(selectedExercises.size, key = { idx -> "${selectedExercises[idx].exerciseId}_$idx" }) { index ->
                    val item = selectedExercises[index]
                    Surface(
                        color = DarkSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.exerciseName,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = item.muscleGroup.uppercase(),
                                        color = GoldLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (item.synergistMuscleGroups.isNotBlank()) {
                                        val syns = item.synergistMuscleGroups.split(",")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                            .map { MuscleGroup.fromString(it).displayName }
                                            .joinToString(", ")
                                        if (syns.isNotBlank()) {
                                            Text(
                                                text = "Sinergistas: $syns",
                                                color = GoldLight.copy(alpha = 0.8f),
                                                fontSize = 9.5.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { selectedExercises.removeAt(index) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Remover Exercício",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // 1. Warmup Sets, Target Sets & Target Reps Steppers
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Warmup sets customizer
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Aquec.", color = WarmupOrange, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(DarkBg)
                                            .padding(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (item.warmupSets > 0) {
                                                    selectedExercises[index] = item.copy(warmupSets = item.warmupSets - 1)
                                                }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Diminuir aquecimento", tint = WarmupOrange, modifier = Modifier.size(12.dp))
                                        }
                                        Text(
                                            text = "${item.warmupSets}",
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        IconButton(
                                            onClick = {
                                                if (item.warmupSets < 5) {
                                                    selectedExercises[index] = item.copy(warmupSets = item.warmupSets + 1)
                                                }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Aumentar aquecimento", tint = WarmupOrange, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }

                                // Sets customizer
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Séries", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(DarkBg)
                                            .padding(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (item.targetSets > 1) {
                                                    selectedExercises[index] = item.copy(targetSets = item.targetSets - 1)
                                                }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Diminuir séries", tint = GoldLight, modifier = Modifier.size(12.dp))
                                        }
                                        Text(
                                            text = "${item.targetSets}",
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        IconButton(
                                            onClick = {
                                                selectedExercises[index] = item.copy(targetSets = item.targetSets + 1)
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Aumentar séries", tint = GoldLight, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }

                                // Reps customizer
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Reps Alvo", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(DarkBg)
                                            .padding(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (item.targetReps > 1) {
                                                    selectedExercises[index] = item.copy(targetReps = item.targetReps - 1)
                                                }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Diminuir reps", tint = GoldLight, modifier = Modifier.size(12.dp))
                                        }
                                        Text(
                                            text = "${item.targetReps}",
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        IconButton(
                                            onClick = {
                                                selectedExercises[index] = item.copy(targetReps = item.targetReps + 1)
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Aumentar reps", tint = GoldLight, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // 2. Individual Rest Times per exercise: Entre Séries e Após Exercício
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = item.restBetweenSetsSeconds.toString(),
                                    onValueChange = {
                                        val s = it.toIntOrNull() ?: 60
                                        selectedExercises[index] = item.copy(restBetweenSetsSeconds = s)
                                    },
                                    label = { Text("Descanso Séries (s)", fontSize = 10.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldPrimary,
                                        unfocusedBorderColor = DarkBg,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedContainerColor = DarkBg,
                                        unfocusedContainerColor = DarkBg
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                )

                                OutlinedTextField(
                                    value = item.restAfterExerciseSeconds.toString(),
                                    onValueChange = {
                                        val s = it.toIntOrNull() ?: 120
                                        selectedExercises[index] = item.copy(restAfterExerciseSeconds = s)
                                    },
                                    label = { Text("Descanso Final (s)", fontSize = 10.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldPrimary,
                                        unfocusedBorderColor = DarkBg,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedContainerColor = DarkBg,
                                        unfocusedContainerColor = DarkBg
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                    if (name.isNotBlank()) {
                        val restSetsVal = restBetweenSetsText.toIntOrNull() ?: routine?.restTimeSeconds ?: 60
                        val restExVal = restBetweenExercisesText.toIntOrNull() ?: routine?.restBetweenExercisesSeconds ?: 120
                        onSave(
                            name.trim(),
                            description.trim(),
                            restSetsVal,
                            restExVal,
                            selectedExercises.toList()
                        )
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                modifier = Modifier.testTag("btn_save_routine")
            ) {
                Text("Salvar Ficha", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                onDismiss()
            }) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )

    // Exercise Selection Dialog with Instant Search Bar & Quick Creation
    if (showExercisePicker) {
        ExercisePickerDialog(
            title = "Adicionar à Ficha",
            availableExercises = availableExercises,
            onDismiss = { showExercisePicker = false },
            onSelect = { ex ->
                selectedExercises.add(
                    RoutineExerciseEntity(
                        routineId = routine?.id ?: 0L,
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        muscleGroup = ex.muscleGroup,
                        exerciseType = ex.exerciseType,
                        orderIndex = selectedExercises.size,
                        targetSets = 4,
                        targetReps = 10,
                        targetWeightKg = 0f,
                        restBetweenSetsSeconds = restBetweenSetsText.toIntOrNull() ?: routine?.restTimeSeconds ?: 60,
                        restAfterExerciseSeconds = restBetweenExercisesText.toIntOrNull() ?: routine?.restBetweenExercisesSeconds ?: 120,
                        synergistMuscleGroups = ex.synergistMuscleGroups,
                        warmupSets = ex.defaultWarmupSets
                    )
                )
                showExercisePicker = false
            },
            onCreateExercise = { name, group, equip, notes, type, synergists, defaultWarmupSets, onCreated ->
                viewModel.addCustomExercise(name, group, equip, notes, type, synergists, defaultWarmupSets) { created ->
                    onCreated(created)
                }
            }
        )
    }
}
