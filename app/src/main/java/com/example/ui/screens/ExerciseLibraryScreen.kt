package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.ExerciseEntity
import com.example.model.ExerciseType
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
import com.example.util.KeyboardUtils
import com.example.viewmodel.WorkoutViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    viewModel: WorkoutViewModel,
    modifier: Modifier = Modifier
) {
    val exercises by viewModel.allExercises.collectAsState()
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var exerciseToEdit by remember { mutableStateOf<ExerciseEntity?>(null) }
    var exerciseToDelete by remember { mutableStateOf<ExerciseEntity?>(null) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val filteredExercises = remember(exercises, selectedGroup, searchQuery) {
        exercises.filter { ex ->
            val matchesGroup = selectedGroup == null || ex.muscleGroup.equals(selectedGroup, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() || ex.name.contains(searchQuery, ignoreCase = true)
            matchesGroup && matchesSearch
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBg,
        topBar = {
            EPTopAppBar(
                subtitle = "Biblioteca de Exercícios"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                    showAddExerciseDialog = true
                },
                containerColor = GoldPrimary,
                contentColor = DarkBg,
                modifier = Modifier.testTag("fab_add_custom_exercise")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Novo Exercício")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar exercício...", color = TextMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = GoldPrimary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Limpar",
                                tint = TextSecondary
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("input_search_exercise"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = DarkSurfaceVariant,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface
                ),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Muscle Group Filter Chips (Items 16: Glúteo, Antebraço, Panturrilha, Trapézio incluídos)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "filter_all") {
                    FilterChip(
                        selected = selectedGroup == null,
                        onClick = { selectedGroup = null },
                        label = { Text("Todos", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = DarkBg,
                            containerColor = DarkSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = if (selectedGroup == null) GoldPrimary else DarkSurfaceVariant,
                            enabled = true,
                            selected = selectedGroup == null
                        )
                    )
                }

                items(MuscleGroup.entries.toTypedArray(), key = { it.name }) { group ->
                    val isSelected = selectedGroup.equals(group.name, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedGroup = if (isSelected) null else group.name
                        },
                        label = { Text(group.displayName, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = DarkBg,
                            containerColor = DarkSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = if (isSelected) GoldPrimary else DarkSurfaceVariant,
                            enabled = true,
                            selected = isSelected
                        )
                    )
                }
            }

            // Exercise List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "count_header") {
                    Text(
                        text = "${filteredExercises.size} EXERCÍCIOS ENCONTRADOS",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                if (filteredExercises.isEmpty()) {
                    item(key = "empty_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (exercises.isEmpty()) {
                                    "Sua biblioteca de exercícios está vazia.\nToque no botão + para cadastrar seu primeiro exercício!"
                                } else {
                                    "Nenhum exercício encontrado para este filtro."
                                },
                                color = TextMuted,
                                fontSize = 14.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(filteredExercises, key = { it.id }) { exercise ->
                        ExerciseLibraryCard(
                            exercise = exercise,
                            onEdit = {
                                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                                exerciseToEdit = exercise
                            },
                            onDelete = {
                                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                                exerciseToDelete = exercise
                            }
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    // Modal de Cadastro de Novo Exercício (Items 14, 16 + Aquecimento v1.04)
    if (showAddExerciseDialog) {
        AddCustomExerciseDialog(
            onDismiss = {
                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                showAddExerciseDialog = false
            },
            onSave = { name, group, equip, notes, type, synergists, defaultWarmupSets ->
                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                viewModel.addCustomExercise(name, group, equip, notes, type, synergists, defaultWarmupSets) {
                    showAddExerciseDialog = false
                }
            }
        )
    }

    // Modal de Edição de Exercício Existente (Item 15)
    if (exerciseToEdit != null) {
        EditExerciseDialog(
            exercise = exerciseToEdit!!,
            onDismiss = {
                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                exerciseToEdit = null
            },
            onSave = { updated ->
                KeyboardUtils.hideKeyboardAndClearFocus(keyboardController, focusManager)
                viewModel.updateExercise(updated) {
                    exerciseToEdit = null
                }
            }
        )
    }

    // Modal de Confirmação de Exclusão (Item 15)
    if (exerciseToDelete != null) {
        val toDelete = exerciseToDelete!!
        AlertDialog(
            onDismissRequest = { exerciseToDelete = null },
            title = {
                Text("Excluir Exercício", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Tem certeza que deseja excluir o exercício \"${toDelete.name}\"? Esta ação removerá o exercício do banco de dados local.",
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteExercise(toDelete) {
                            exerciseToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = DarkBg
                    ),
                    modifier = Modifier.testTag("btn_confirm_delete_exercise")
                ) {
                    Text("Excluir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToDelete = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }
}

@Composable
private fun ExerciseLibraryCard(
    exercise: ExerciseEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val exType = ExerciseType.fromString(exercise.exerciseType)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .testTag("exercise_card_${exercise.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DarkSurfaceVariant)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (exType) {
                        ExerciseType.TIME_BASED -> Icons.Default.Timer
                        else -> Icons.Default.FitnessCenter
                    },
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = exercise.name,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = MuscleGroup.fromString(exercise.muscleGroup).displayName.uppercase(),
                        color = GoldLight,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("•", color = TextMuted, fontSize = 10.sp)
                    // Tipo de Exercício Badge
                    Surface(
                        color = when (exType) {
                            ExerciseType.WEIGHT_REPS -> GoldPrimary.copy(alpha = 0.15f)
                            ExerciseType.BODYWEIGHT -> DarkSurfaceVariant
                            ExerciseType.TIME_BASED -> GoldAmber.copy(alpha = 0.2f)
                        },
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = exType.shortLabel,
                            color = when (exType) {
                                ExerciseType.WEIGHT_REPS -> GoldPrimary
                                ExerciseType.BODYWEIGHT -> TextSecondary
                                ExerciseType.TIME_BASED -> GoldAmber
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }

                    if (exercise.defaultWarmupSets > 0) {
                        Surface(
                            color = WarmupOrange.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "${exercise.defaultWarmupSets} AQ",
                                color = WarmupOrange,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (exercise.equipment.isNotBlank()) {
                        Text("•", color = TextMuted, fontSize = 10.sp)
                        Text(
                            text = exercise.equipment,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }

                if (exercise.synergistMuscleGroups.isNotBlank()) {
                    val synDisplay = remember(exercise.synergistMuscleGroups) {
                        exercise.synergistMuscleGroups.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .map { MuscleGroup.fromString(it).displayName }
                            .joinToString(", ")
                    }
                    if (synDisplay.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Sinergistas: $synDisplay",
                            color = GoldLight.copy(alpha = 0.85f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            // Botões de Editar e Excluir (Item 15)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("btn_edit_exercise_${exercise.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar Exercício",
                        tint = GoldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("btn_delete_exercise_${exercise.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Excluir Exercício",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Seção de Músculos Sinergistas (Secundários) para Criação e Edição de Exercício
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SynergistMuscleSelectorSection(
    targetMuscleGroup: MuscleGroup,
    selectedSynergists: MutableList<MuscleGroup>,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurface)
            .border(1.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "MÚSCULOS SINERGISTAS (SECUNDÁRIOS)",
                    color = GoldLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Soma +0,5 série no volume por série realizada",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }

            OutlinedButton(
                onClick = onAddClick,
                modifier = Modifier.height(30.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+ Adicionar Sinergista", color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (selectedSynergists.isEmpty()) {
            Text(
                text = "Nenhum músculo sinergista associado.",
                color = TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        } else {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedSynergists.forEach { syn ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldPrimary.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(syn.displayName, color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remover sinergista ${syn.displayName}",
                                tint = GoldLight,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { selectedSynergists.remove(syn) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal/Dropdown de seleção múltipla de Músculos Sinergistas
 */
@Composable
private fun SynergistPickerDialog(
    targetMuscleGroup: MuscleGroup,
    selectedSynergists: MutableList<MuscleGroup>,
    onDismiss: () -> Unit
) {
    val availableSynergists = remember(targetMuscleGroup) {
        MuscleGroup.entries.filter { it != targetMuscleGroup }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Adicionar Músculo Sinergista", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(availableSynergists, key = { it.name }) { group ->
                    val isSelected = selectedSynergists.contains(group)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                if (isSelected) {
                                    selectedSynergists.remove(group)
                                } else {
                                    selectedSynergists.add(group)
                                }
                            },
                        color = if (isSelected) GoldPrimary.copy(alpha = 0.2f) else DarkSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = group.displayName,
                                color = if (isSelected) GoldLight else TextPrimary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Close, contentDescription = "Remover", tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Default.Add, contentDescription = "Adicionar", tint = TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg)
            ) {
                Text("Concluir", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = DarkSurfaceElevated
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCustomExerciseDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, group: String, equip: String, notes: String, type: String, synergists: String, defaultWarmupSets: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(MuscleGroup.PEITO) }
    var selectedType by remember { mutableStateOf(ExerciseType.WEIGHT_REPS) }
    val selectedSynergists = remember { mutableStateListOf<MuscleGroup>() }
    var showSynergistPicker by remember { mutableStateOf(false) }
    var defaultWarmupSets by remember { mutableIntStateOf(0) }
    var equipment by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var groupDropdownExpanded by remember { mutableStateOf(false) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Novo Exercício", color = GoldPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 37) name = it },
                    label = { Text("Nome do Exercício (máx 37 caracteres)") },
                    supportingText = {
                        Text(
                            text = "${name.length}/37",
                            color = if (name.length >= 37) GoldAmber else TextMuted,
                            fontSize = 10.sp
                        )
                    },
                    placeholder = { Text("ex: Supino Inclinado com Halteres") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_new_exercise_name"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                // Muscle Group Dropdown (Grupo Muscular Alvo Principal)
                ExposedDropdownMenuBox(
                    expanded = groupDropdownExpanded,
                    onExpandedChange = { groupDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedGroup.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Grupo Muscular Alvo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = groupDropdownExpanded,
                        onDismissRequest = { groupDropdownExpanded = false },
                        modifier = Modifier.background(DarkSurfaceElevated)
                    ) {
                        MuscleGroup.entries.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.displayName, color = TextPrimary) },
                                onClick = {
                                    selectedGroup = group
                                    selectedSynergists.remove(group)
                                    groupDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Seção Músculos Sinergistas (Secundários) abaixo do grupo alvo
                SynergistMuscleSelectorSection(
                    targetMuscleGroup = selectedGroup,
                    selectedSynergists = selectedSynergists,
                    onAddClick = { showSynergistPicker = true }
                )

                // Exercise Type Dropdown (3 opções: Carga x Reps, Bodyweight, Tempo - Item 14)
                ExposedDropdownMenuBox(
                    expanded = typeDropdownExpanded,
                    onExpandedChange = { typeDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedType.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tipo de Exercício") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = typeDropdownExpanded,
                        onDismissRequest = { typeDropdownExpanded = false },
                        modifier = Modifier.background(DarkSurfaceElevated)
                    ) {
                        ExerciseType.entries.forEach { t ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(t.label, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text(t.description, color = TextSecondary, fontSize = 11.sp)
                                    }
                                },
                                onClick = {
                                    selectedType = t
                                    typeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                WarmupSetsConfigRow(
                    warmupSets = defaultWarmupSets,
                    onDec = { if (defaultWarmupSets > 0) defaultWarmupSets -= 1 },
                    onInc = { if (defaultWarmupSets < 5) defaultWarmupSets += 1 }
                )

                OutlinedTextField(
                    value = equipment,
                    onValueChange = { equipment = it },
                    label = { Text("Equipamento (ex: Barra, Halteres, Máquina)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val synergistsJoined = selectedSynergists.joinToString(",") { it.name }
                        onSave(name.trim(), selectedGroup.name, equipment.trim(), notes.trim(), selectedType.name, synergistsJoined, defaultWarmupSets)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                modifier = Modifier.testTag("btn_save_custom_exercise")
            ) {
                Text("Cadastrar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )

    if (showSynergistPicker) {
        SynergistPickerDialog(
            targetMuscleGroup = selectedGroup,
            selectedSynergists = selectedSynergists,
            onDismiss = { showSynergistPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditExerciseDialog(
    exercise: ExerciseEntity,
    onDismiss: () -> Unit,
    onSave: (ExerciseEntity) -> Unit
) {
    var name by remember { mutableStateOf(exercise.name) }
    var selectedGroup by remember { mutableStateOf(MuscleGroup.fromString(exercise.muscleGroup)) }
    var selectedType by remember { mutableStateOf(ExerciseType.fromString(exercise.exerciseType)) }
    val initialSynergists = remember(exercise.synergistMuscleGroups) {
        if (exercise.synergistMuscleGroups.isNotBlank()) {
            exercise.synergistMuscleGroups.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { MuscleGroup.fromString(it) }
        } else emptyList()
    }
    val selectedSynergists = remember { mutableStateListOf<MuscleGroup>().apply { addAll(initialSynergists) } }
    var showSynergistPicker by remember { mutableStateOf(false) }
    var defaultWarmupSets by remember { mutableIntStateOf(exercise.defaultWarmupSets.coerceIn(0, 5)) }

    var equipment by remember { mutableStateOf(exercise.equipment) }
    var notes by remember { mutableStateOf(exercise.notes) }

    var groupDropdownExpanded by remember { mutableStateOf(false) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Editar Exercício", color = GoldPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 37) name = it },
                    label = { Text("Nome do Exercício (máx 37 caracteres)") },
                    supportingText = {
                        Text(
                            text = "${name.length}/37",
                            color = if (name.length >= 37) GoldAmber else TextMuted,
                            fontSize = 10.sp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_edit_exercise_name"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                // Muscle Group Dropdown (Grupo Muscular Alvo Principal)
                ExposedDropdownMenuBox(
                    expanded = groupDropdownExpanded,
                    onExpandedChange = { groupDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedGroup.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Grupo Muscular Alvo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = groupDropdownExpanded,
                        onDismissRequest = { groupDropdownExpanded = false },
                        modifier = Modifier.background(DarkSurfaceElevated)
                    ) {
                        MuscleGroup.entries.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.displayName, color = TextPrimary) },
                                onClick = {
                                    selectedGroup = group
                                    selectedSynergists.remove(group)
                                    groupDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Seção Músculos Sinergistas (Secundários) abaixo do grupo alvo
                SynergistMuscleSelectorSection(
                    targetMuscleGroup = selectedGroup,
                    selectedSynergists = selectedSynergists,
                    onAddClick = { showSynergistPicker = true }
                )

                // Exercise Type Dropdown (Item 14)
                ExposedDropdownMenuBox(
                    expanded = typeDropdownExpanded,
                    onExpandedChange = { typeDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedType.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tipo de Exercício") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = typeDropdownExpanded,
                        onDismissRequest = { typeDropdownExpanded = false },
                        modifier = Modifier.background(DarkSurfaceElevated)
                    ) {
                        ExerciseType.entries.forEach { t ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(t.label, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text(t.description, color = TextSecondary, fontSize = 11.sp)
                                    }
                                },
                                onClick = {
                                    selectedType = t
                                    typeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                WarmupSetsConfigRow(
                    warmupSets = defaultWarmupSets,
                    onDec = { if (defaultWarmupSets > 0) defaultWarmupSets -= 1 },
                    onInc = { if (defaultWarmupSets < 5) defaultWarmupSets += 1 }
                )

                OutlinedTextField(
                    value = equipment,
                    onValueChange = { equipment = it },
                    label = { Text("Equipamento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val synergistsJoined = selectedSynergists.joinToString(",") { it.name }
                        val updated = exercise.copy(
                            name = name.trim(),
                            muscleGroup = selectedGroup.name,
                            exerciseType = selectedType.name,
                            equipment = equipment.trim(),
                            notes = notes.trim(),
                            synergistMuscleGroups = synergistsJoined,
                            defaultWarmupSets = defaultWarmupSets
                        )
                        onSave(updated)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                modifier = Modifier.testTag("btn_save_edit_exercise")
            ) {
                Text("Salvar Alterações", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )

    if (showSynergistPicker) {
        SynergistPickerDialog(
            targetMuscleGroup = selectedGroup,
            selectedSynergists = selectedSynergists,
            onDismiss = { showSynergistPicker = false }
        )
    }
}

@Composable
private fun WarmupSetsConfigRow(
    warmupSets: Int,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurface)
            .border(1.dp, WarmupOrange.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "SÉRIES DE AQUECIMENTO",
                color = WarmupOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Adicionadas antes das séries válidas",
                color = TextMuted,
                fontSize = 10.sp
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDec, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "Diminuir Aquecimento", tint = WarmupOrange, modifier = Modifier.size(16.dp))
            }
            Text(
                text = "$warmupSets",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            IconButton(onClick = onInc, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Aumentar Aquecimento", tint = WarmupOrange, modifier = Modifier.size(16.dp))
            }
        }
    }
}
