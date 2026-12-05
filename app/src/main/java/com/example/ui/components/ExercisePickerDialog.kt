package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.ExerciseEntity
import com.example.model.ExerciseType
import com.example.model.MuscleGroup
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExercisePickerDialog(
    title: String = "Selecionar Exercício",
    availableExercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onSelect: (ExerciseEntity) -> Unit,
    onCreateExercise: ((name: String, group: String, equip: String, notes: String, type: String, synergists: String, defaultWarmupSets: Int, onCreated: (ExerciseEntity) -> Unit) -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscleGroup by remember { mutableStateOf<String?>(null) }
    var showQuickCreateModal by remember { mutableStateOf(false) }

    val filteredExercises = remember(searchQuery, selectedMuscleGroup, availableExercises) {
        availableExercises.filter { ex ->
            val matchesGroup = selectedMuscleGroup == null || ex.muscleGroup.equals(selectedMuscleGroup, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() || ex.name.contains(searchQuery.trim(), ignoreCase = true)
            matchesGroup && matchesQuery
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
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
                        text = title,
                        color = GoldPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Item 4: Atalho "+ Criar Novo Exercício" diretamente no modal de seleção
                if (onCreateExercise != null) {
                    Button(
                        onClick = { showQuickCreateModal = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = DarkBg
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("btn_quick_create_exercise_picker")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+ Criar Novo Exercício",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 1. Instant Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por nome do exercício...", color = TextSecondary, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = GoldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Limpar busca",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_search_exercise_picker"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = DarkSurfaceVariant,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = DarkSurfaceVariant,
                        unfocusedContainerColor = DarkSurfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 2. Muscle Group Quick Filter Chips (com novas subdivisões anatômicas - Itens 13, 14, 15)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "filter_all") {
                        FilterChip(
                            selected = selectedMuscleGroup == null,
                            onClick = { selectedMuscleGroup = null },
                            label = { Text("Todos", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = DarkBg,
                                containerColor = DarkSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                borderColor = if (selectedMuscleGroup == null) GoldPrimary else DarkSurfaceVariant,
                                enabled = true,
                                selected = selectedMuscleGroup == null
                            )
                        )
                    }

                    items(MuscleGroup.entries.toTypedArray(), key = { it.name }) { group ->
                        val isSelected = selectedMuscleGroup.equals(group.name, ignoreCase = true) ||
                                selectedMuscleGroup.equals(group.displayName, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedMuscleGroup = if (isSelected) null else group.name
                            },
                            label = { Text(group.displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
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

                Spacer(modifier = Modifier.height(6.dp))

                // Count badge
                Text(
                    text = "${filteredExercises.size} exercícios encontrados",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                // 3. Filtered Exercises List
                if (filteredExercises.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (availableExercises.isEmpty()) {
                                "Nenhum exercício cadastrado ainda.\nUse o botão '+ Criar Novo Exercício' acima."
                            } else {
                                "Nenhum exercício encontrado para \"$searchQuery\""
                            },
                            color = TextMuted,
                            fontSize = 13.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredExercises, key = { it.id }) { exercise ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(0.8.dp, GoldPrimary.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .clickable { onSelect(exercise) }
                                    .testTag("exercise_picker_item_${exercise.id}"),
                                color = DarkSurfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exercise.name,
                                            color = TextPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = MuscleGroup.fromString(exercise.muscleGroup).displayName.uppercase(),
                                                color = GoldLight,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (exercise.synergistMuscleGroups.isNotBlank()) {
                                                Text("•", color = TextMuted, fontSize = 10.sp)
                                                Text(
                                                    text = "Sinergistas: ${exercise.synergistMuscleGroups.split(",").joinToString { MuscleGroup.fromString(it).displayName }}",
                                                    color = GoldAmber,
                                                    fontSize = 9.5.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(GoldPrimary.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Selecionar",
                                            tint = GoldPrimary,
                                            modifier = Modifier.size(18.dp)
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

    // Modal Rápido de Criação de Exercício On-The-Fly (Itens 4, 8 e 16 + Aquecimento v1.04)
    if (showQuickCreateModal && onCreateExercise != null) {
        QuickCreateExerciseModal(
            onDismiss = { showQuickCreateModal = false },
            onSave = { name, group, equip, notes, type, synergists, warmupSets ->
                onCreateExercise(name, group, equip, notes, type, synergists, warmupSets) { created ->
                    showQuickCreateModal = false
                    onSelect(created)
                }
            }
        )
    }
}

/**
 * Modal Rápido para Criar Exercício On-the-Fly
 * Validação de 37 caracteres (Item 8)
 * Associação de Músculos Sinergistas (Item 16)
 * Subdivisões Anatômicas (Itens 13, 14, 15)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCreateExerciseModal(
    onDismiss: () -> Unit,
    onSave: (name: String, group: String, equip: String, notes: String, type: String, synergists: String, defaultWarmupSets: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(MuscleGroup.PEITO) }
    var selectedType by remember { mutableStateOf(ExerciseType.WEIGHT_REPS) }
    val selectedSynergists = remember { mutableStateListOf<MuscleGroup>() }
    var showSynergistPicker by remember { mutableStateOf(false) }
    var defaultWarmupSets by remember { mutableIntStateOf(0) }

    var groupDropdownExpanded by remember { mutableStateOf(false) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Cadastrar Novo Exercício",
                color = GoldPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "quick_name") {
                    // Item 8: Trava de validação estrita de no máximo 37 caracteres
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            if (it.length <= 37) {
                                name = it
                            }
                        },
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
                            .testTag("input_quick_exercise_name"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                // Grupo Muscular Alvo
                item(key = "quick_muscle_group") {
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
                            ),
                            shape = RoundedCornerShape(8.dp)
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
                }

                // Item 16: Músculos Sinergistas com botão de "+"
                item(key = "quick_synergists") {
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
                                onClick = { showSynergistPicker = true },
                                modifier = Modifier.height(30.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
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
                                                contentDescription = "Remover sinergista",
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

                // Tipo de Exercício
                item(key = "quick_exercise_type") {
                    ExposedDropdownMenuBox(
                        expanded = typeDropdownExpanded,
                        onExpandedChange = { typeDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedType.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tipo de Série") },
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
                            ),
                            shape = RoundedCornerShape(8.dp)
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
                }
                // Séries de Aquecimento Padrão
                item(key = "quick_warmup_sets") {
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
                                text = "Inseridas antes das séries válidas",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (defaultWarmupSets > 0) defaultWarmupSets -= 1 },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Diminuir aquecimento", tint = WarmupOrange, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = "$defaultWarmupSets",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(24.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            IconButton(
                                onClick = { if (defaultWarmupSets < 5) defaultWarmupSets += 1 },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Aumentar aquecimento", tint = WarmupOrange, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val synergistsJoined = selectedSynergists.joinToString(",") { it.name }
                        onSave(
                            name.trim().take(37),
                            selectedGroup.name,
                            "Livre / Máquina",
                            "",
                            selectedType.name,
                            synergistsJoined,
                            defaultWarmupSets
                        )
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                modifier = Modifier.testTag("btn_confirm_quick_create_exercise")
            ) {
                Text("Salvar e Inserir", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )

    // Seletor de Músculos Sinergistas
    if (showSynergistPicker) {
        val availableSynergists = remember(selectedGroup) {
            MuscleGroup.entries.filter { it != selectedGroup }
        }
        AlertDialog(
            onDismissRequest = { showSynergistPicker = false },
            title = {
                Text("Adicionar Músculo Sinergista", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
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
                                    Icon(Icons.Default.Close, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSynergistPicker = false },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg)
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }
}
