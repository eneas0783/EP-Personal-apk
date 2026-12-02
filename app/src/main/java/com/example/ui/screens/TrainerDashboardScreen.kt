package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.CloudWorkoutLog
import com.example.data.remote.PrescribedRoutine
import com.example.data.remote.UiState
import com.example.data.remote.UserCloudProfile
import com.example.ui.components.AssignRoutineToStudentDialog
import com.example.ui.components.CloudWorkoutLogCard
import com.example.ui.components.EPTopAppBar
import com.example.ui.components.PrescribedRoutineEditorDialog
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
import com.example.viewmodel.WorkoutViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrainerDashboardScreen(
    viewModel: WorkoutViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (!viewModel.isAdmin) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = DarkBg,
            topBar = { EPTopAppBar(subtitle = "Acesso Restrito") }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Área exclusiva do Administrador (Personal Trainer).",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val studentsState by viewModel.allRegisteredStudents.collectAsState()
    val prescribedState by viewModel.prescribedRoutinesForAdmin.collectAsState()
    val cloudLogsState by viewModel.cloudLogsForAdmin.collectAsState()
    val allExercises by viewModel.allExercises.collectAsState()
    val localProfile by viewModel.userProfile.collectAsState()
    val actionMessage by viewModel.cloudActionMessage.collectAsState()
    val busy by viewModel.cloudOperationBusy.collectAsState()

    var rootTab by remember { mutableIntStateOf(0) }
    var studentSearchQuery by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf<UserCloudProfile?>(null) }
    var routineToEdit by remember { mutableStateOf<PrescribedRoutine?>(null) }
    var routineToAssign by remember { mutableStateOf<PrescribedRoutine?>(null) }
    var routineToDelete by remember { mutableStateOf<PrescribedRoutine?>(null) }
    var showPrescribeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearCloudActionMessage()
        }
    }

    if (selectedStudent != null) {
        BackHandler {
            selectedStudent = null
        }
    }

    val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
    val prescribedAll = (prescribedState as? UiState.Success)?.data.orEmpty()
    val logsAll = (cloudLogsState as? UiState.Success)?.data.orEmpty()

    val filteredStudents = remember(allStudents, studentSearchQuery) {
        val q = studentSearchQuery.trim()
        if (q.isBlank()) allStudents else {
            allStudents.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.email.contains(q, ignoreCase = true)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBg,
        topBar = {
            EPTopAppBar(
                subtitle = selectedStudent?.let { "Aluno: ${it.displayName.ifBlank { it.email }}" }
                    ?: "Painel do Administrador",
                showBackButton = selectedStudent != null,
                onBackClick = { selectedStudent = null },
                actions = {
                    if (allStudents.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                routineToEdit = null
                                showPrescribeDialog = true
                            },
                            modifier = Modifier.testTag("btn_admin_quick_prescribe")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Prescrever Ficha",
                                tint = GoldPrimary
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val student = selectedStudent
        if (student == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val rootTabs = listOf(
                    "Alunos (${allStudents.size})",
                    "Execuções (${logsAll.size})"
                )
                TabRow(
                    selectedTabIndex = rootTab,
                    containerColor = DarkSurface,
                    contentColor = GoldPrimary,
                    indicator = { tabPositions ->
                        SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[rootTab]),
                            color = GoldPrimary
                        )
                    }
                ) {
                    rootTabs.forEachIndexed { index, title ->
                        Tab(
                            selected = rootTab == index,
                            onClick = { rootTab = index },
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = if (rootTab == index) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.5.sp,
                                    color = if (rootTab == index) GoldPrimary else TextSecondary
                                )
                            }
                        )
                    }
                }

                if (rootTab == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "admin_overview_card") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.2.dp, GoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "ADMINISTRADOR ÚNICO • PERSONAL TRAINER",
                                            color = GoldPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.8.sp
                                        )
                                    }
                                    Text(
                                        text = "${allStudents.size} alunos • ${prescribedAll.size} fichas ativas • ${logsAll.size} execuções",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Button(
                                        onClick = {
                                            routineToEdit = null
                                            showPrescribeDialog = true
                                        },
                                        enabled = allStudents.isNotEmpty() && !busy,
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("btn_admin_prescribe_global")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("CRIAR & ATRIBUIR FICHA", fontWeight = FontWeight.Black, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        item(key = "admin_search_students") {
                            OutlinedTextField(
                                value = studentSearchQuery,
                                onValueChange = { studentSearchQuery = it },
                                placeholder = { Text("Buscar aluno por nome ou e-mail...", color = TextMuted, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldPrimary) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_admin_search_student"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = DarkSurfaceVariant,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedContainerColor = DarkSurface,
                                    unfocusedContainerColor = DarkSurface
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        when (val st = studentsState) {
                            is UiState.Loading -> {
                                item(key = "students_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = GoldPrimary)
                                    }
                                }
                            }
                            is UiState.Error -> {
                                item(key = "students_error") {
                                    Text(st.message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                                }
                            }
                            is UiState.Success -> {
                                if (filteredStudents.isEmpty()) {
                                    item(key = "students_empty") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 36.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (allStudents.isEmpty()) {
                                                    "Nenhum aluno cadastrado ainda.\nAssim que um aluno acessar o app com Google Sign-In, ele aparecerá aqui automaticamente."
                                                } else {
                                                    "Nenhum aluno encontrado para \"$studentSearchQuery\"."
                                                },
                                                color = TextMuted,
                                                fontSize = 13.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    items(filteredStudents, key = { it.uid }) { stu ->
                                        val prescribedCount = remember(prescribedAll, stu.uid) {
                                            prescribedAll.count { it.studentId == stu.uid }
                                        }
                                        val studentLogs = remember(logsAll, stu.uid) {
                                            logsAll.filter { it.studentId == stu.uid }
                                        }
                                        GlobalStudentCard(
                                            student = stu,
                                            prescribedCount = prescribedCount,
                                            logs = studentLogs,
                                            onClick = { selectedStudent = stu }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (val logSt = cloudLogsState) {
                            is UiState.Loading -> {
                                item(key = "global_logs_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = GoldPrimary)
                                    }
                                }
                            }
                            is UiState.Error -> {
                                item(key = "global_logs_error") {
                                    Text(logSt.message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                                }
                            }
                            is UiState.Success -> {
                                if (logsAll.isEmpty()) {
                                    item(key = "global_logs_empty") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 40.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Nenhum treino concluído pelos alunos ainda.",
                                                color = TextMuted,
                                                fontSize = 13.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    items(logsAll, key = { it.id }) { log ->
                                        CloudWorkoutLogCard(log = log, showStudentHeader = true)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val studentPrescribed = remember(prescribedAll, student.uid) {
                prescribedAll.filter { it.studentId == student.uid }
            }
            val studentLogs = remember(logsAll, student.uid) {
                logsAll.filter { it.studentId == student.uid }
            }

            StudentDetailContent(
                modifier = Modifier.padding(innerPadding),
                student = student,
                prescribedRoutines = studentPrescribed,
                cloudLogs = studentLogs,
                busy = busy,
                onPrescribeNew = {
                    routineToEdit = null
                    showPrescribeDialog = true
                },
                onEditPrescribed = { routine ->
                    routineToEdit = routine
                    showPrescribeDialog = true
                },
                onAssignCopy = { routine ->
                    routineToAssign = routine
                },
                onDeletePrescribed = { routine ->
                    routineToDelete = routine
                }
            )
        }
    }

    if (showPrescribeDialog) {
        val trainerName = localProfile?.name?.ifBlank { viewModel.currentUserDisplayName }
            ?: viewModel.currentUserDisplayName.ifBlank { "Personal Trainer" }
        PrescribedRoutineEditorDialog(
            initialRoutine = routineToEdit,
            trainerId = viewModel.currentUserId,
            trainerName = trainerName,
            initialStudent = selectedStudent,
            allStudents = allStudents,
            availableExercises = allExercises,
            onCreateExercise = { exName, exGroup, exEquip, exNotes, exType, exSynergists, warmupCount, onCreated ->
                viewModel.addCustomExercise(
                    name = exName,
                    muscleGroup = exGroup,
                    equipment = exEquip,
                    notes = exNotes,
                    exerciseType = exType,
                    synergists = exSynergists,
                    defaultWarmupSets = warmupCount,
                    onCreated = onCreated
                )
            },
            onDismiss = { showPrescribeDialog = false },
            onSave = { routine ->
                viewModel.savePrescribedRoutine(routine) {
                    showPrescribeDialog = false
                }
            }
        )
    }

    routineToAssign?.let { routine ->
        AssignRoutineToStudentDialog(
            routine = routine,
            students = allStudents,
            busy = busy,
            onDismiss = { routineToAssign = null },
            onAssignToStudent = { target ->
                viewModel.assignPrescribedRoutineToStudent(routine, target) {
                    routineToAssign = null
                }
            }
        )
    }

    routineToDelete?.let { routine ->
        AlertDialog(
            onDismissRequest = { routineToDelete = null },
            title = { Text("Excluir Ficha Prescrita", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Deseja excluir a ficha '${routine.name}' de ${routine.studentName}?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePrescribedRoutine(routine.id)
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
}

@Composable
private fun GlobalStudentCard(
    student: UserCloudProfile,
    prescribedCount: Int,
    logs: List<CloudWorkoutLog>,
    onClick: () -> Unit
) {
    val lastWorkoutLabel = remember(logs) {
        val last = logs.maxByOrNull { it.endTimeMillis }
        if (last == null) null else {
            val fmt = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
            fmt.format(Date(if (last.endTimeMillis > 0L) last.endTimeMillis else last.startTimeMillis))
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("admin_student_card_${student.uid}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(DarkSurfaceVariant)
                    .border(1.2.dp, GoldPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = student.displayName.ifBlank { student.email }.take(1).uppercase(),
                    color = GoldPrimary,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.displayName.ifBlank { student.email.substringBefore("@").ifBlank { "Aluno" } },
                    color = GoldLight,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                if (student.email.isNotBlank()) {
                    Text(
                        text = student.email,
                        color = TextSecondary,
                        fontSize = 11.5.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$prescribedCount fichas • ${logs.size} treinos" +
                        (lastWorkoutLabel?.let { " • Último: $it" } ?: ""),
                    color = GoldAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun StudentDetailContent(
    modifier: Modifier = Modifier,
    student: UserCloudProfile,
    prescribedRoutines: List<PrescribedRoutine>,
    cloudLogs: List<CloudWorkoutLog>,
    busy: Boolean,
    onPrescribeNew: () -> Unit,
    onEditPrescribed: (PrescribedRoutine) -> Unit,
    onAssignCopy: (PrescribedRoutine) -> Unit,
    onDeletePrescribed: (PrescribedRoutine) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Fichas Prescritas (${prescribedRoutines.size})", "Histórico (${cloudLogs.size})")

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = DarkSurface,
            contentColor = GoldPrimary,
            indicator = { tabPositions ->
                SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = GoldPrimary
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            color = if (selectedTab == index) GoldPrimary else TextSecondary
                        )
                    }
                )
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "btn_prescribe_new") {
                    Button(
                        onClick = onPrescribeNew,
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_prescribe_new_routine")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PRESCREVER NOVA FICHA", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }

                if (prescribedRoutines.isEmpty()) {
                    item(key = "prescribed_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nenhuma ficha prescrita para ${student.displayName.ifBlank { "este aluno" }} ainda.",
                                color = TextMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(prescribedRoutines, key = { it.id }) { routine ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoldPrimary.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            shape = RoundedCornerShape(12.dp)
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
                                        Text(routine.name, color = GoldLight, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        if (routine.description.isNotBlank()) {
                                            Text(routine.description, color = TextSecondary, fontSize = 12.sp)
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { onAssignCopy(routine) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Atribuir a outro aluno", tint = GoldAmber, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(onClick = { onEditPrescribed(routine) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeletePrescribed(routine) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${routine.exercises.size} exercícios • Descanso ${routine.restTimeSeconds}s / ${routine.restBetweenExercisesSeconds}s",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (cloudLogs.isEmpty()) {
                    item(key = "cloud_logs_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "O aluno ainda não concluiu nenhum treino sincronizado na nuvem.",
                                color = TextMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(cloudLogs, key = { it.id }) { log ->
                        CloudWorkoutLogCard(log = log)
                    }
                }
            }
        }
    }
}
