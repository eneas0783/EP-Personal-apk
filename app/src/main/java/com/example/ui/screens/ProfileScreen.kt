package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.entity.ExerciseEntity
import com.example.data.entity.ProfileEntity
import com.example.data.entity.WeightHistoryEntity
import com.example.data.entity.WorkoutSessionEntity
import com.example.data.entity.WorkoutSetEntity
import com.example.data.remote.AppRole
import com.example.data.remote.UiState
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
import com.example.util.ImageUtils
import com.example.viewmodel.WorkoutViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: WorkoutViewModel,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsState()
    val weightHistory by viewModel.weightHistory.collectAsState()
    val allSessions by viewModel.allSessions.collectAsState()
    val allCompletedSets by viewModel.allCompletedSets.collectAsState()
    val allExercises by viewModel.allExercises.collectAsState()
    val weeklySetsByMuscle by viewModel.weeklySetsPerMuscleGroup.collectAsState()
    val monthlySetsByMuscle by viewModel.monthlySetsPerMuscleGroup.collectAsState()
    val weeklyGoals by viewModel.weeklyGoals.collectAsState()
    val selectedAnalyticsExercise by viewModel.selectedAnalyticsExercise.collectAsState()
    val exerciseHistorySets by viewModel.historicalSetsForSelected.collectAsState()

    val context = LocalContext.current

    val effectiveRole by viewModel.effectiveRole.collectAsState()
    val cloudActionMessage by viewModel.cloudActionMessage.collectAsState()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showWeeklyGoalsDialog by remember { mutableStateOf(false) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(cloudActionMessage) {
        cloudActionMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearCloudActionMessage()
        }
    }

    // Filtrar apenas exercícios do tipo WEIGHT_REPS executados mais de 1 vez (excluindo WARMUP)
    val exercisesPerformedMultipleTimes = remember(allCompletedSets, allExercises) {
        val countMap = allCompletedSets
            .filter {
                it.isCompleted &&
                    !it.setType.equals("WARMUP", ignoreCase = true) &&
                    (it.exerciseType == "WEIGHT_REPS" || it.exerciseType.isBlank())
            }
            .groupBy { it.exerciseId }
            .mapValues { (_, sets) -> sets.map { it.sessionId }.toSet().size }

        allExercises.filter { ex ->
            val typeIsWeight = ex.exerciseType == "WEIGHT_REPS" || ex.exerciseType.isBlank()
            typeIsWeight && (countMap[ex.id] ?: 0) >= 2
        }
    }

    LaunchedEffect(exercisesPerformedMultipleTimes, selectedAnalyticsExercise) {
        if (exercisesPerformedMultipleTimes.isNotEmpty()) {
            if (selectedAnalyticsExercise == null || selectedAnalyticsExercise!!.id !in exercisesPerformedMultipleTimes.map { it.id }) {
                viewModel.selectExerciseForAnalytics(exercisesPerformedMultipleTimes.first())
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBg,
        topBar = {
            EPTopAppBar(
                subtitle = "Perfil & Performance"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Cabeçalho do Perfil (Foto, Nome, Peso Atual e Botão Editar)
            item(key = "profile_header") {
                ProfileHeaderCard(
                    profile = userProfile,
                    onEditClick = { showEditProfileDialog = true }
                )
            }

            // 1b. Minha Conta Google & Nível de Acesso
            item(key = "profile_cloud_account") {
                AccountAndAccessModeCard(
                    email = viewModel.currentUserEmail,
                    effectiveRole = effectiveRole,
                    onSignOut = onSignOut
                )
            }

            // 2. Gráfico de Evolução de Peso (Data vs Peso em kg)
            item(key = "weight_evolution") {
                WeightEvolutionCard(weightHistory = weightHistory)
            }

            // 3. Calendário Mensal de Treinos (marca visualmente dias concluídos)
            item(key = "monthly_calendar") {
                MonthlyTrainingCalendarCard(sessions = allSessions)
            }

            // 4. Volume de Séries por Grupamento Muscular (exclui WARMUP)
            item(key = "muscle_volume") {
                MuscleVolumeCard(
                    weeklySets = weeklySetsByMuscle,
                    monthlySets = monthlySetsByMuscle,
                    weeklyGoals = weeklyGoals,
                    onOpenWeeklyGoals = { showWeeklyGoalsDialog = true }
                )
            }

            // 5. Destaques de Performance (Top 3 1RM e Top 3 Volume por Sessão - exclui WARMUP)
            item(key = "performance_highlights") {
                ProfilePerformanceHighlightsCard(
                    allSets = allCompletedSets,
                    allExercises = allExercises
                )
            }

            // 6. Evolução de Carga Máxima (Dropdown com exercícios executados >1 vez, últimos 5 treinos)
            item(key = "max_load_evolution") {
                MaxLoadEvolutionDropdownCard(
                    exercises = exercisesPerformedMultipleTimes,
                    selectedExercise = selectedAnalyticsExercise,
                    dropdownExpanded = dropdownExpanded,
                    onDropdownChange = { dropdownExpanded = it },
                    onSelectExercise = {
                        viewModel.selectExerciseForAnalytics(it)
                        dropdownExpanded = false
                    },
                    historySets = exerciseHistorySets
                )
            }

            item(key = "profile_bottom_spacer") {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    if (showEditProfileDialog && userProfile != null) {
        EditProfileModal(
            currentProfile = userProfile!!,
            onDismiss = { showEditProfileDialog = false },
            onOpenWeeklyGoals = { showWeeklyGoalsDialog = true },
            onSave = { name, photoPath, weight ->
                viewModel.updateProfile(name, photoPath, weight) {
                    showEditProfileDialog = false
                }
            }
        )
    }

    if (showWeeklyGoalsDialog) {
        WeeklyGoalsModal(
            currentGoals = weeklyGoals,
            onDismiss = { showWeeklyGoalsDialog = false },
            onSave = { updatedGoals ->
                viewModel.updateWeeklyGoals(updatedGoals)
                showWeeklyGoalsDialog = false
            }
        )
    }
}

@Composable
private fun AccountAndAccessModeCard(
    email: String,
    effectiveRole: String,
    onSignOut: () -> Unit
) {
    val isAdmin = effectiveRole == AppRole.ADMIN

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, GoldPrimary.copy(alpha = if (isAdmin) 0.7f else 0.35f), RoundedCornerShape(16.dp))
            .testTag("card_account_access_mode"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isAdmin) Icons.Default.Star else Icons.Default.Group,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CONTA & PERMISSÃO DE ACESSO",
                        color = GoldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            if (email.isNotBlank()) {
                Text(
                    text = email,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            Surface(
                color = if (isAdmin) GoldPrimary.copy(alpha = 0.14f) else DarkSurfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (isAdmin) GoldPrimary.copy(alpha = 0.65f) else DarkSurfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (isAdmin) {
                            "ADMINISTRADOR ÚNICO • PERSONAL TRAINER"
                        } else {
                            "ALUNO • USUÁRIO PADRÃO"
                        },
                        color = if (isAdmin) GoldPrimary else GoldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isAdmin) {
                            "Conta exclusiva com acesso ao painel global de alunos, prescrição remota de fichas e histórico de execuções."
                        } else {
                            "Suas fichas prescritas carregam na aba Treino e suas execuções são sincronizadas automaticamente."
                        },
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            HorizontalDivider(color = DarkSurfaceVariant)

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().testTag("btn_sign_out"),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sair da Conta Google", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

/**
 * Cabeçalho do Perfil com Avatar 1:1, Nome, Peso Atual e Botão Editar Perfil
 */
@Composable
private fun ProfileHeaderCard(
    profile: ProfileEntity?,
    onEditClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.2.dp, GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .testTag("card_profile_header"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Foto de Perfil
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(DarkSurfaceVariant)
                    .border(2.dp, GoldPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val photoPath = profile?.photoUri
                if (photoPath != null && File(photoPath).exists()) {
                    AsyncImage(
                        model = File(photoPath),
                        contentDescription = "Foto de Perfil",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile?.name?.ifBlank { "Atleta EP" } ?: "Atleta EP",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Scale,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Peso Atual: ",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "${profile?.currentWeightKg ?: 0f} kg",
                        color = GoldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            OutlinedButton(
                onClick = onEditClick,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                border = ButtonDefaults.outlinedButtonBorder.copy(
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(GoldAmber, GoldPrimary)
                    )
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("btn_edit_profile")
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Editar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Gráfico de Evolução de Peso (Data vs Peso em kg)
 */
@Composable
private fun WeightEvolutionCard(
    weightHistory: List<WeightHistoryEntity>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .testTag("card_weight_evolution"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ShowChart,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "EVOLUÇÃO DE PESO",
                    color = GoldLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (weightHistory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(DarkSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nenhum histórico de peso registrado ainda.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            } else {
                val weights = weightHistory.map { it.weightKg }
                val dateFormatter = remember { SimpleDateFormat("dd/MM", Locale("pt", "BR")) }
                val initialWeight = weightHistory.first().weightKg
                val latestWeight = weightHistory.last().weightKg
                val diff = latestWeight - initialWeight

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Peso Inicial", color = TextSecondary, fontSize = 10.sp)
                        Text("$initialWeight kg", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Variação", color = TextSecondary, fontSize = 10.sp)
                        val sign = if (diff >= 0f) "+" else ""
                        Text(
                            text = "$sign${String.format(Locale.US, "%.1f", diff)} kg",
                            color = if (diff <= 0f) GoldLight else GoldAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Atual", color = TextSecondary, fontSize = 10.sp)
                        Text("$latestWeight kg", color = GoldLight, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (weights.size >= 2) {
                    WeightLineChart(
                        weights = weights,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(dateFormatter.format(Date(weightHistory.first().dateMillis)), color = TextMuted, fontSize = 9.sp)
                        Text(dateFormatter.format(Date(weightHistory.last().dateMillis)), color = TextMuted, fontSize = 9.sp)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .background(DarkSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "1 registro: $latestWeight kg.\nEdite seu peso no perfil para traçar a linha de evolução!",
                            color = TextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gráfico simples de linha para o peso
 */
@Composable
private fun WeightLineChart(
    weights: List<Float>,
    modifier: Modifier = Modifier
) {
    val minWeight = (weights.minOrNull() ?: 50f) - 2f
    val maxWeight = (weights.maxOrNull() ?: 100f) + 2f
    val range = (maxWeight - minWeight).coerceAtLeast(1f)

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val padding = 16.dp.toPx()

        val graphWidth = width - (padding * 2)
        val graphHeight = height - (padding * 2)

        // Linhas de grid horizontal
        for (i in 0..3) {
            val y = padding + (graphHeight / 3f) * i
            drawLine(
                color = DarkSurfaceVariant,
                start = Offset(padding, y),
                end = Offset(width - padding, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val stepX = if (weights.size > 1) graphWidth / (weights.size - 1) else graphWidth
        val points = weights.mapIndexed { index, weight ->
            val x = padding + index * stepX
            val normalizedY = (weight - minWeight) / range
            val y = padding + graphHeight * (1f - normalizedY)
            Offset(x, y)
        }

        // Caminho da linha
        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }

        drawPath(
            path = linePath,
            color = GoldPrimary,
            style = Stroke(width = 3.dp.toPx())
        )

        // Pontos nos vértices
        points.forEach { point ->
            drawCircle(
                color = DarkBg,
                radius = 5.dp.toPx(),
                center = point
            )
            drawCircle(
                color = GoldLight,
                radius = 3.dp.toPx(),
                center = point
            )
        }
    }
}

/**
 * Calendário Mensal de Treinos (marca visualmente dias concluídos)
 */
@Composable
private fun MonthlyTrainingCalendarCard(
    sessions: List<WorkoutSessionEntity>
) {
    var calendarMonthOffset by remember { mutableIntStateOf(0) }

    val displayedCalendar = remember(calendarMonthOffset) {
        Calendar.getInstance().apply {
            add(Calendar.MONTH, calendarMonthOffset)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    val year = displayedCalendar.get(Calendar.YEAR)
    val month = displayedCalendar.get(Calendar.MONTH)
    val maxDaysInMonth = displayedCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = displayedCalendar.get(Calendar.DAY_OF_WEEK)

    val monthHeaderFormat = remember { SimpleDateFormat("MMMM yyyy", Locale("pt", "BR")) }
    val monthName = remember(displayedCalendar) {
        monthHeaderFormat.format(displayedCalendar.time).uppercase()
    }

    val workoutDaysInMonth = remember(sessions, year, month) {
        val cal = Calendar.getInstance()
        val days = mutableSetOf<Int>()
        sessions.forEach { session ->
            cal.timeInMillis = session.startTimeMillis
            if (cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month) {
                days.add(cal.get(Calendar.DAY_OF_MONTH))
            }
        }
        days
    }

    val currentDay = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH) }
    val isCurrentMonth = calendarMonthOffset == 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .testTag("card_profile_monthly_calendar"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CALENDÁRIO MENSAL",
                        color = GoldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { calendarMonthOffset -= 1 },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Anterior", tint = GoldPrimary)
                    }
                    Text(
                        text = monthName,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { calendarMonthOffset += 1 },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Próximo", tint = GoldPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${workoutDaysInMonth.size} dias treinados neste mês",
                color = TextSecondary,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Cabeçalho dos dias da semana
            val daysOfWeek = listOf("D", "S", "T", "Q", "Q", "S", "S")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                daysOfWeek.forEach { day ->
                    Text(
                        text = day,
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Grade de dias do calendário
            val emptySlots = firstDayOfWeek - 1
            val totalSlots = emptySlots + maxDaysInMonth
            val weeksCount = (totalSlots + 6) / 7

            for (week in 0 until weeksCount) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (dayCol in 0..6) {
                        val slotIndex = week * 7 + dayCol
                        val dayNumber = slotIndex - emptySlots + 1

                        if (dayNumber in 1..maxDaysInMonth) {
                            val hasWorkout = workoutDaysInMonth.contains(dayNumber)
                            val isToday = isCurrentMonth && dayNumber == currentDay

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            hasWorkout -> GoldPrimary
                                            isToday -> DarkSurfaceVariant
                                            else -> Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (isToday && !hasWorkout) 1.5.dp else 0.dp,
                                        color = if (isToday && !hasWorkout) GoldPrimary else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dayNumber",
                                    color = when {
                                        hasWorkout -> DarkBg
                                        isToday -> GoldLight
                                        else -> TextPrimary
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = if (hasWorkout || isToday) FontWeight.Black else FontWeight.Normal
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Volume de Séries por Grupamento Muscular com Alternância entre Semana e Mês (Item 5 e 17)
 * Contagem fracionada de 0.5 para sinergistas (Item 16)
 * Indicador visual e meta semanal configurável (Item 17)
 */
@Composable
private fun MuscleVolumeCard(
    weeklySets: Map<String, Float>,
    monthlySets: Map<String, Float>,
    weeklyGoals: Map<String, Int>,
    onOpenWeeklyGoals: () -> Unit
) {
    var isWeekly by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .testTag("card_muscle_volume"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Cabeçalho com Setas de Navegação (< e >) para Alternar Semana e Mês (Item 5)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isWeekly) "VOLUME DA SEMANA" else "VOLUME DO MÊS",
                        color = GoldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { isWeekly = !isWeekly },
                        modifier = Modifier.size(28.dp).testTag("btn_prev_volume_mode")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Alternar Modo",
                            tint = GoldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = if (isWeekly) "Semana" else "Mês",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    IconButton(
                        onClick = { isWeekly = !isWeekly },
                        modifier = Modifier.size(28.dp).testTag("btn_next_volume_mode")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Alternar Modo",
                            tint = GoldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (isWeekly) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Realizadas / Meta semanal",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    TextButton(
                        onClick = onOpenWeeklyGoals,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ajustar Metas", color = GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val maxMonthlySets = (monthlySets.values.maxOrNull() ?: 1f).coerceAtLeast(1f)

            fun formatSeriesDisplay(count: Float): String {
                return if (count % 1f == 0f) "${count.toInt()}" else String.format(Locale.US, "%.1f", count)
            }

            MuscleGroup.entries.forEach { group ->
                val setsCount = if (isWeekly) {
                    weeklySets[group.displayName] ?: 0f
                } else {
                    monthlySets[group.displayName] ?: 0f
                }

                val goal = weeklyGoals[group.displayName] ?: 16
                val progress = if (isWeekly) {
                    (setsCount / goal.toFloat()).coerceIn(0f, 1f)
                } else {
                    (setsCount / maxMonthlySets).coerceIn(0f, 1f)
                }

                val countDisplay = if (isWeekly) {
                    "${formatSeriesDisplay(setsCount)} / $goal séries"
                } else {
                    "${formatSeriesDisplay(setsCount)} séries"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.displayName,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(105.dp)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(DarkSurfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (isWeekly && setsCount >= goal.toFloat()) GoldLight else GoldPrimary
                                )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = countDisplay,
                        color = if (setsCount > 0f) GoldLight else TextMuted,
                        fontSize = 10.sp,
                        fontWeight = if (setsCount > 0f) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.width(85.dp),
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

/**
 * Destaques de Performance: Top 3 1RM e Top 3 Volume por Sessão
 * Regra do Item 6: Apenas Cargas x Reps (desconsidera Peso do Corpo e Tempo Máximo)
 */
@Composable
private fun ProfilePerformanceHighlightsCard(
    allSets: List<WorkoutSetEntity>,
    allExercises: List<ExerciseEntity>
) {
    val exerciseNameMap = remember(allExercises) {
        allExercises.associate { it.id to it.name }
    }

    val activeExerciseIds = remember(allExercises) {
        allExercises.map { it.id }.toSet()
    }

    // Filtra exclusivamente exercícios do tipo WEIGHT_REPS de exercícios ATIVOS (exclui WARMUP)
    val eligibleSets = remember(allSets, activeExerciseIds) {
        allSets.filter { set ->
            set.isCompleted &&
                !set.setType.equals("WARMUP", ignoreCase = true) &&
                set.exerciseId in activeExerciseIds &&
                (set.exerciseType == "WEIGHT_REPS" || set.exerciseType.isBlank()) &&
                set.weightKg > 0f &&
                set.reps > 0
        }
    }

    // Top 3 1RM
    data class OneRmItem(val exerciseName: String, val oneRm: Float, val weight: Float, val reps: Int)
    val top3OneRm = remember(eligibleSets, exerciseNameMap) {
        val exerciseBest = mutableMapOf<Long, OneRmItem>()
        eligibleSets.forEach { set ->
            val oneRm = if (set.reps > 1) set.weightKg * (1f + set.reps / 30f) else set.weightKg
            val currentBest = exerciseBest[set.exerciseId]
            if (currentBest == null || oneRm > currentBest.oneRm) {
                val exName = exerciseNameMap[set.exerciseId] ?: "Exercício"
                exerciseBest[set.exerciseId] = OneRmItem(exName, oneRm, set.weightKg, set.reps)
            }
        }
        exerciseBest.values.sortedByDescending { it.oneRm }.take(3)
    }

    // Top 3 Volume de carga acumulado em uma única sessão
    data class SessionVolumeItem(val exerciseName: String, val volumeKg: Double, val setsCount: Int)
    val top3VolumeSession = remember(eligibleSets, exerciseNameMap) {
        eligibleSets
            .groupBy { Pair(it.sessionId, it.exerciseId) }
            .map { (pair, sets) ->
                val volume = sets.sumOf { (it.weightKg * it.reps).toDouble() }
                val exName = exerciseNameMap[pair.second] ?: "Exercício"
                SessionVolumeItem(exName, volume, sets.size)
            }
            .sortedByDescending { it.volumeKg }
            .take(3)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.2.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .testTag("card_profile_performance_highlights"),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "DESTAQUES DE PERFORMANCE",
                    color = GoldPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // TOP 3 1RM
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                color = DarkBg
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TOP 3 MAIOR 1RM ESTIMADO (CARGAS)",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (top3OneRm.isEmpty()) {
                        Text("Sem registros de cargas suficientes.", color = TextMuted, fontSize = 11.sp)
                    } else {
                        top3OneRm.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "#${index + 1} ",
                                        color = GoldPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = item.exerciseName,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "${item.oneRm.toInt()}kg",
                                    color = GoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // TOP 3 VOLUME POR SESSÃO
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                color = DarkBg
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TOP 3 MAIOR VOLUME EM 1 SESSÃO",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (top3VolumeSession.isEmpty()) {
                        Text("Sem sessões registradas com volume acumulado.", color = TextMuted, fontSize = 11.sp)
                    } else {
                        top3VolumeSession.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "#${index + 1} ",
                                        color = GoldPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = item.exerciseName,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "${item.volumeKg.toInt()} kg",
                                    color = GoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Evolução de Carga Máxima (Dropdown com exercícios executados >1 vez, mostrando últimos 5 treinos)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaxLoadEvolutionDropdownCard(
    exercises: List<ExerciseEntity>,
    selectedExercise: ExerciseEntity?,
    dropdownExpanded: Boolean,
    onDropdownChange: (Boolean) -> Unit,
    onSelectExercise: (ExerciseEntity) -> Unit,
    historySets: List<WorkoutSetEntity>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .testTag("card_max_load_evolution_profile"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ShowChart,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "EVOLUÇÃO DE CARGA MÁXIMA (ÚLTIMOS 5 TREINOS)",
                    color = GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (exercises.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .background(DarkSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Execute pelo menos 2 treinos com o mesmo exercício de carga para habilitar a evolução comparativa.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = onDropdownChange
                ) {
                    OutlinedTextField(
                        value = selectedExercise?.name ?: "Selecione um exercício",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("dropdown_exercise_profile"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = DarkSurfaceVariant,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = DarkSurfaceVariant,
                            unfocusedContainerColor = DarkSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { onDropdownChange(false) },
                        modifier = Modifier.background(DarkSurfaceElevated)
                    ) {
                        exercises.forEach { ex ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(ex.name, color = TextPrimary)
                                        Text(ex.muscleGroup.uppercase(), color = GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                },
                                onClick = { onSelectExercise(ex) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Agrupa por sessão e pega a carga máxima nos últimos 5 treinos (exclui WARMUP)
                val last5DataPoints = remember(historySets) {
                    historySets
                        .filter { !it.setType.equals("WARMUP", ignoreCase = true) }
                        .groupBy { it.sessionId }
                        .mapNotNull { (_, sets) ->
                            val max = sets.maxByOrNull { it.weightKg }
                            if (max != null && max.weightKg > 0f) max.weightKg else null
                        }
                        .takeLast(5)
                }

                if (last5DataPoints.size >= 2) {
                    WeightLineChart(
                        weights = last5DataPoints,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Últimos ${last5DataPoints.size} treinos", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            "Atual: ${last5DataPoints.last().toInt()} kg • Máx: ${last5DataPoints.maxOrNull()?.toInt() ?: 0} kg",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .background(DarkSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Histórico insuficiente para traçar gráfico nos últimos 5 treinos deste exercício.",
                            color = TextMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Modal de Edição de Perfil (Permite alterar Foto, Nome e Peso com registro no histórico)
 * Inclui atalho para cadastro e edição de Metas Semanais (Item 17)
 */
@Composable
private fun EditProfileModal(
    currentProfile: ProfileEntity,
    onDismiss: () -> Unit,
    onOpenWeeklyGoals: () -> Unit,
    onSave: (name: String, photoPath: String?, weightKg: Float) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var name by remember { mutableStateOf(currentProfile.name) }
    var weightText by remember { mutableStateOf(currentProfile.currentWeightKg.toString()) }
    var photoPath by remember { mutableStateOf(currentProfile.photoUri) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingImage = true
            coroutineScope.launch {
                val processed = ImageUtils.processAndSaveProfileImage(context, uri)
                photoPath = processed
                isProcessingImage = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Editar Perfil", color = GoldPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Foto Avatar
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(DarkSurfaceVariant)
                        .border(1.5.dp, GoldPrimary, CircleShape)
                        .clickable { photoPickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (photoPath != null && File(photoPath!!).exists()) {
                        AsyncImage(
                            model = File(photoPath!!),
                            contentDescription = "Avatar",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                    }
                }

                TextButton(onClick = { photoPickerLauncher.launch("image/*") }) {
                    Text("Alterar Foto (1:1)", color = GoldLight, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do Atleta", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_edit_profile_name"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = DarkSurfaceVariant,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Peso Atual (kg)", color = TextSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_edit_profile_weight"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = DarkSurfaceVariant,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Item 17: Atalho para Metas Semanais de Séries na tela Editar Perfil
                OutlinedButton(
                    onClick = onOpenWeeklyGoals,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_edit_weekly_goals_shortcut"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Metas Semanais por Músculo", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(errorMessage!!, color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val weightParsed = weightText.replace(",", ".").toFloatOrNull()
                    if (name.isBlank()) {
                        errorMessage = "Digite um nome válido."
                        return@Button
                    }
                    if (weightParsed == null || weightParsed <= 20f || weightParsed >= 350f) {
                        errorMessage = "Digite um peso válido em kg."
                        return@Button
                    }
                    onSave(name.trim(), photoPath, weightParsed)
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                modifier = Modifier.testTag("btn_save_edit_profile")
            ) {
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )
}

/**
 * Modal para Cadastrar e Editar Metas Semanais de Séries por Grupo Muscular (Item 17)
 */
@Composable
fun WeeklyGoalsModal(
    currentGoals: Map<String, Int>,
    onSave: (Map<String, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val editedGoals = remember {
        mutableStateMapOf<String, Int>().apply {
            MuscleGroup.entries.forEach { group ->
                put(group.displayName, currentGoals[group.displayName] ?: 16)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Metas Semanais de Séries", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "weekly_goals_header") {
                    Text(
                        text = "Defina a meta semanal de séries desejadas para cada grupo muscular:",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                items(MuscleGroup.entries.toTypedArray(), key = { it.name }) { group ->
                    val goal = editedGoals[group.displayName] ?: 16
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkSurface)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = group.displayName,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val current = editedGoals[group.displayName] ?: 16
                                    if (current > 1) {
                                        editedGoals[group.displayName] = current - 1
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Diminuir", tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            }

                            Text(
                                text = "$goal",
                                color = GoldLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(32.dp),
                                textAlign = TextAlign.Center
                            )

                            IconButton(
                                onClick = {
                                    val current = editedGoals[group.displayName] ?: 16
                                    if (current < 100) {
                                        editedGoals[group.displayName] = current + 1
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Aumentar", tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(editedGoals.toMap()) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                modifier = Modifier.testTag("btn_save_weekly_goals")
            ) {
                Text("Salvar Metas", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )
}
