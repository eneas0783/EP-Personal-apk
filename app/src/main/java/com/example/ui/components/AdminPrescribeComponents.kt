package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.ExerciseEntity
import com.example.data.remote.CloudWorkoutLog
import com.example.data.remote.PrescribedExercise
import com.example.data.remote.PrescribedRoutine
import com.example.data.remote.UserCloudProfile
import com.example.model.MuscleGroup
import com.example.model.RpeScale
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
import com.example.util.TimeFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudWorkoutLogCard(
    log: CloudWorkoutLog,
    showStudentHeader: Boolean = false
) {
    var expanded by remember(log.id) { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale("pt", "BR")) }
    val formattedDate = remember(log.endTimeMillis, log.startTimeMillis) {
        val ts = if (log.endTimeMillis > 0L) log.endTimeMillis else log.startTimeMillis
        dateFormat.format(Date(ts))
    }
    val durationText = TimeFormatter.formatWorkoutDuration(log.durationSeconds)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (showStudentHeader && log.studentName.isNotBlank()) {
                        Text(
                            text = log.studentName.uppercase(),
                            color = GoldPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                    }
                    Text(formattedDate, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(log.routineName, color = GoldLight, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Recolher" else "Expandir",
                    tint = GoldPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = DarkSurfaceVariant, shape = RoundedCornerShape(6.dp)) {
                    Text(durationText, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Surface(color = DarkSurfaceVariant, shape = RoundedCornerShape(6.dp)) {
                    Text("${log.totalVolumeKg.toInt()} kg", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Surface(color = DarkSurfaceVariant, shape = RoundedCornerShape(6.dp)) {
                    Text("${log.totalCompletedSets} séries", color = TextSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                if (log.averageRpe != null) {
                    Surface(color = DarkSurfaceVariant, shape = RoundedCornerShape(6.dp)) {
                        Text("RPE ${RpeScale.formatRpe(log.averageRpe)}", color = GoldAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = DarkSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    log.exercises.forEach { ex ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text(ex.exerciseName, color = GoldPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            if (ex.notes.isNotBlank()) {
                                Text("Obs: ${ex.notes}", color = TextMuted, fontSize = 11.sp)
                            }
                            ex.sets.forEach { s ->
                                val isWarmup = s.setType.equals("WARMUP", ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (isWarmup) "AQ • Série ${s.setNumber}" else "Série ${s.setNumber}",
                                            color = if (isWarmup) WarmupOrange else TextSecondary,
                                            fontSize = 11.5.sp,
                                            fontStyle = if (isWarmup) FontStyle.Italic else FontStyle.Normal
                                        )
                                        if (s.rpe != null) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "RPE ${RpeScale.formatRpe(s.rpe)}",
                                                color = RpeScale.getColorForRpe(s.rpe),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    val metricText = when (ex.exerciseType) {
                                        "TIME_BASED" -> "${s.timeSeconds} seg"
                                        "BODYWEIGHT" -> "${s.reps} reps"
                                        else -> "${s.weightKg.toInt()} kg × ${s.reps} reps"
                                    }
                                    Text(
                                        text = metricText,
                                        color = if (isWarmup) TextSecondary else TextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isWarmup) FontWeight.Normal else FontWeight.Bold,
                                        fontStyle = if (isWarmup) FontStyle.Italic else FontStyle.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AssignRoutineToStudentDialog(
    routine: PrescribedRoutine,
    students: List<UserCloudProfile>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onAssignToStudent: (UserCloudProfile) -> Unit
) {
    val eligibleStudents = remember(students, routine.studentId) {
        students.filter { it.uid != routine.studentId }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Atribuir '${routine.name}'",
                color = GoldPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            if (eligibleStudents.isEmpty()) {
                Text(
                    text = "Não há outros alunos cadastrados para atribuir esta ficha.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "assign_subtitle") {
                        Text(
                            text = "Selecione o aluno que receberá uma cópia desta ficha:",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    items(eligibleStudents, key = { it.uid }) { student ->
                        Surface(
                            color = DarkSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !busy) { onAssignToStudent(student) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.displayName.ifBlank { "Aluno" },
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    if (student.email.isNotBlank()) {
                                        Text(
                                            text = student.email,
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrescribedRoutineEditorDialog(
    initialRoutine: PrescribedRoutine?,
    trainerId: String,
    trainerName: String,
    initialStudent: UserCloudProfile?,
    allStudents: List<UserCloudProfile>,
    availableExercises: List<ExerciseEntity>,
    onCreateExercise: (
        name: String,
        muscleGroup: String,
        equipment: String,
        notes: String,
        exerciseType: String,
        synergists: String,
        defaultWarmupSets: Int,
        onCreated: (ExerciseEntity) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit,
    onSave: (PrescribedRoutine) -> Unit
) {
    var selectedStudent by remember(initialRoutine?.studentId, initialStudent?.uid, allStudents) {
        mutableStateOf(
            initialStudent
                ?: initialRoutine?.let { r -> allStudents.firstOrNull { it.uid == r.studentId } }
                ?: allStudents.firstOrNull()
        )
    }
    var studentDropdownExpanded by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf(initialRoutine?.name ?: "") }
    var description by remember { mutableStateOf(initialRoutine?.description ?: "") }
    var restSetsText by remember { mutableStateOf((initialRoutine?.restTimeSeconds ?: 60).toString()) }
    var restExercisesText by remember { mutableStateOf((initialRoutine?.restBetweenExercisesSeconds ?: 120).toString()) }
    val exercises = remember {
        mutableStateListOf<PrescribedExercise>().apply {
            if (initialRoutine != null) addAll(initialRoutine.exercises.sortedBy { it.orderIndex })
        }
    }
    var showExercisePicker by remember { mutableStateOf(false) }

    val effectiveStudentId = selectedStudent?.uid ?: initialRoutine?.studentId.orEmpty()
    val effectiveStudentName = selectedStudent?.displayName?.ifBlank {
        selectedStudent?.email?.substringBefore("@").orEmpty()
    } ?: initialRoutine?.studentName.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialRoutine == null) "Prescrever Ficha" else "Editar Ficha Prescrita",
                color = GoldPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialRoutine == null && allStudents.isNotEmpty()) {
                    item(key = "prescribe_student_selector") {
                        ExposedDropdownMenuBox(
                            expanded = studentDropdownExpanded,
                            onExpandedChange = { studentDropdownExpanded = !studentDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedStudent?.let {
                                    "${it.displayName.ifBlank { "Aluno" }} (${it.email})"
                                } ?: "Selecione um aluno",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Aluno Destino") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentDropdownExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = DarkSurfaceVariant,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = studentDropdownExpanded,
                                onDismissRequest = { studentDropdownExpanded = false },
                                modifier = Modifier.background(DarkSurfaceElevated)
                            ) {
                                allStudents.forEach { stu ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(stu.displayName.ifBlank { "Aluno" }, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                if (stu.email.isNotBlank()) {
                                                    Text(stu.email, color = TextSecondary, fontSize = 11.sp)
                                                }
                                            }
                                        },
                                        onClick = {
                                            selectedStudent = stu
                                            studentDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else if (effectiveStudentName.isNotBlank()) {
                    item(key = "prescribe_student_label") {
                        Text(
                            text = "Aluno: $effectiveStudentName",
                            color = GoldLight,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item(key = "prescribe_name") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text("Nome da Ficha") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_prescribe_routine_name"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
                item(key = "prescribe_desc") {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 250) description = it },
                        label = { Text("Foco / Instruções para o aluno") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
                item(key = "prescribe_rests") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = restSetsText,
                            onValueChange = { restSetsText = it },
                            label = { Text("Descanso Séries (s)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        OutlinedTextField(
                            value = restExercisesText,
                            onValueChange = { restExercisesText = it },
                            label = { Text("Entre Exercícios (s)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                    }
                }
                item(key = "prescribe_ex_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "EXERCÍCIOS (${exercises.size})",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { showExercisePicker = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Adicionar", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                items(exercises.size, key = { idx -> "${exercises[idx].exerciseName}_$idx" }) { index ->
                    val item = exercises[index]
                    Surface(
                        color = DarkSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.exerciseName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(MuscleGroup.fromString(item.muscleGroup).displayName.uppercase(), color = GoldLight, fontSize = 10.sp)
                                }
                                IconButton(onClick = { exercises.removeAt(index) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remover", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdminMiniStepper(
                                    label = "Aquec.",
                                    value = item.warmupSets,
                                    accentColor = WarmupOrange,
                                    onDec = { if (item.warmupSets > 0) exercises[index] = item.copy(warmupSets = item.warmupSets - 1) },
                                    onInc = { if (item.warmupSets < 5) exercises[index] = item.copy(warmupSets = item.warmupSets + 1) },
                                    modifier = Modifier.weight(1f)
                                )
                                AdminMiniStepper(
                                    label = "Séries",
                                    value = item.targetSets,
                                    accentColor = GoldLight,
                                    onDec = { if (item.targetSets > 1) exercises[index] = item.copy(targetSets = item.targetSets - 1) },
                                    onInc = { if (item.targetSets < 12) exercises[index] = item.copy(targetSets = item.targetSets + 1) },
                                    modifier = Modifier.weight(1f)
                                )
                                AdminMiniStepper(
                                    label = "Reps",
                                    value = item.targetReps,
                                    accentColor = GoldLight,
                                    onDec = { if (item.targetReps > 1) exercises[index] = item.copy(targetReps = item.targetReps - 1) },
                                    onInc = { if (item.targetReps < 50) exercises[index] = item.copy(targetReps = item.targetReps + 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = if (item.targetWeightKg > 0f) item.targetWeightKg.toInt().toString() else "",
                                    onValueChange = {
                                        val w = it.toFloatOrNull() ?: 0f
                                        exercises[index] = item.copy(targetWeightKg = w)
                                    },
                                    label = { Text("Carga Alvo (kg)", fontSize = 10.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldPrimary,
                                        unfocusedBorderColor = DarkBg,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedContainerColor = DarkBg,
                                        unfocusedContainerColor = DarkBg
                                    )
                                )
                                OutlinedTextField(
                                    value = item.targetRpe?.let { RpeScale.formatRpe(it) } ?: "",
                                    onValueChange = {
                                        val rpe = it.toFloatOrNull()?.coerceIn(1f, 10f)
                                        exercises[index] = item.copy(targetRpe = rpe)
                                    },
                                    label = { Text("RPE Alvo", fontSize = 10.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldPrimary,
                                        unfocusedBorderColor = DarkBg,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedContainerColor = DarkBg,
                                        unfocusedContainerColor = DarkBg
                                    )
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
                    val restS = restSetsText.toIntOrNull() ?: 60
                    val restE = restExercisesText.toIntOrNull() ?: 120
                    onSave(
                        PrescribedRoutine(
                            id = initialRoutine?.id.orEmpty(),
                            trainerId = trainerId,
                            trainerName = trainerName,
                            studentId = effectiveStudentId,
                            studentName = effectiveStudentName,
                            name = name.trim(),
                            description = description.trim(),
                            restTimeSeconds = restS,
                            restBetweenExercisesSeconds = restE,
                            exercises = exercises.mapIndexed { idx, ex -> ex.copy(orderIndex = idx) },
                            active = true
                        )
                    )
                },
                enabled = name.isNotBlank() && exercises.isNotEmpty() && effectiveStudentId.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                modifier = Modifier.testTag("btn_save_prescribed_routine")
            ) {
                Text("Enviar para Aluno", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )

    if (showExercisePicker) {
        ExercisePickerDialog(
            title = "Selecionar Exercício",
            availableExercises = availableExercises,
            onDismiss = { showExercisePicker = false },
            onCreateExercise = onCreateExercise,
            onSelect = { ex ->
                exercises.add(
                    PrescribedExercise(
                        exerciseName = ex.name,
                        muscleGroup = ex.muscleGroup,
                        exerciseType = ex.exerciseType,
                        orderIndex = exercises.size,
                        warmupSets = ex.defaultWarmupSets,
                        targetSets = 4,
                        targetReps = 10,
                        targetWeightKg = 0f,
                        restBetweenSetsSeconds = restSetsText.toIntOrNull() ?: 60,
                        restAfterExerciseSeconds = restExercisesText.toIntOrNull() ?: 120,
                        synergistMuscleGroups = ex.synergistMuscleGroups
                    )
                )
                showExercisePicker = false
            }
        )
    }
}

@Composable
private fun AdminMiniStepper(
    label: String,
    value: Int,
    accentColor: Color,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(label, color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(DarkBg)
                .padding(2.dp)
        ) {
            IconButton(onClick = onDec, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "Diminuir", tint = accentColor, modifier = Modifier.size(12.dp))
            }
            Text(
                text = "$value",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = onInc, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Aumentar", tint = accentColor, modifier = Modifier.size(12.dp))
            }
        }
    }
}
