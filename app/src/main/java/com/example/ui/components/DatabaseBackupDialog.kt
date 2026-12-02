package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.util.DatabaseBackupManager
import com.example.util.ParsedBackupInfo
import com.example.viewmodel.WorkoutViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DatabaseBackupDialog(
    viewModel: WorkoutViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val routines by viewModel.allRoutines.collectAsState()
    val exercises by viewModel.allExercises.collectAsState()
    val sessions by viewModel.allSessions.collectAsState()

    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var parsedBackupForRestore by remember { mutableStateOf<ParsedBackupInfo?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }

    // Launcher for Saving Backup File to Device Storage
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null && pendingBackupJson != null) {
            val success = DatabaseBackupManager.writeBackupToUri(context, uri, pendingBackupJson!!)
            if (success) {
                Toast.makeText(context, "Backup exportado com sucesso para o armazenamento!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "Erro ao salvar arquivo de backup.", Toast.LENGTH_SHORT).show()
            }
            pendingBackupJson = null
        }
    }

    // Launcher for Selecting Backup File to Import from Device Storage
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val jsonString = DatabaseBackupManager.readBackupFromUri(context, uri)
            if (jsonString != null) {
                val parsed = viewModel.parseBackup(jsonString)
                if (parsed != null) {
                    parsedBackupForRestore = parsed
                    showRestoreConfirmDialog = true
                } else {
                    Toast.makeText(context, "Arquivo de backup inválido ou corrompido.", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(context, "Não foi possível ler o arquivo selecionado.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(DarkSurfaceVariant)
                        .border(1.dp, GoldPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "BACKUP & SEGURANÇA",
                        color = GoldPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Banco de Dados SQLite Offline",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Database Status Card
                item {
                    Surface(
                        color = DarkSurfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "DADOS ARMAZENADOS NO APARELHO",
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Fichas de Treino:", color = TextSecondary, fontSize = 13.sp)
                                Text("${routines.size}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Treinos no Histórico:", color = TextSecondary, fontSize = 13.sp)
                                Text("${sessions.size}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Exercícios na Biblioteca:", color = TextSecondary, fontSize = 13.sp)
                                Text("${exercises.size}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Action 1: Export Backup
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "EXPORTAR BACKUP MANUAL",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        // Save directly to device storage via SAF
                        Button(
                            onClick = {
                                isExporting = true
                                viewModel.exportBackup { json ->
                                    isExporting = false
                                    pendingBackupJson = json
                                    val dateStr = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                    val filename = "EP_Training_Backup_$dateStr.json"
                                    createDocumentLauncher.launch(filename)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("btn_export_backup_file"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = DarkBg
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DarkBg)
                            } else {
                                Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Salvar Backup no Armazenamento", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        // Share backup file (WhatsApp/Drive/Email)
                        OutlinedButton(
                            onClick = {
                                viewModel.exportBackup { json ->
                                    DatabaseBackupManager.shareBackupFile(context, json)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .testTag("btn_share_backup_file"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                brush = Brush.horizontalGradient(listOf(GoldPrimary, GoldLight))
                            )
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartilhar Arquivo de Backup", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Action 2: Import / Restore Backup
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "IMPORTAR / RESTAURAR BACKUP",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        Button(
                            onClick = {
                                openDocumentLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("btn_import_backup_file"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkSurfaceVariant,
                                contentColor = GoldPrimary
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                brush = Brush.horizontalGradient(listOf(GoldPrimary, GoldLight))
                            )
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Selecionar Arquivo para Restaurar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                // Security & Privacy Notice
                item {
                    Surface(
                        color = DarkBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, DarkSurfaceVariant, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "100% Offline: Seus treinos, cargas e recordes ficam exclusivamente no seu celular. Exporte backups manuais para guardar cópias seguras.",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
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

    // Restore Confirmation Dialog
    if (showRestoreConfirmDialog && parsedBackupForRestore != null) {
        val backupInfo = parsedBackupForRestore!!

        AlertDialog(
            onDismissRequest = {
                showRestoreConfirmDialog = false
                parsedBackupForRestore = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Backup, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Confirmar Restauração", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Arquivo de backup validado com sucesso!",
                        color = SuccessGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        color = DarkSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Data do backup: ${backupInfo.dateFormatted}", color = GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("• ${backupInfo.routinesCount} Fichas de treino", color = TextPrimary, fontSize = 12.sp)
                            Text("• ${backupInfo.sessionsCount} Sessões de treino no histórico", color = TextPrimary, fontSize = 12.sp)
                            Text("• ${backupInfo.setsCount} Séries e cargas registradas", color = TextPrimary, fontSize = 12.sp)
                            Text("• ${backupInfo.exercisesCount} Exercícios na biblioteca", color = TextPrimary, fontSize = 12.sp)
                        }
                    }

                    Text(
                        text = "Como deseja aplicar a restauração?",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Option 1: Merge
                    OutlinedButton(
                        onClick = {
                            isRestoring = true
                            viewModel.restoreBackup(backupInfo, replaceExisting = false) { success ->
                                isRestoring = false
                                showRestoreConfirmDialog = false
                                parsedBackupForRestore = null
                                if (success) {
                                    Toast.makeText(context, "Dados mesclados com sucesso!", Toast.LENGTH_LONG).show()
                                    onDismiss()
                                } else {
                                    Toast.makeText(context, "Erro ao restaurar backup.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("btn_restore_merge")
                    ) {
                        Text("Mesclar", fontWeight = FontWeight.Bold)
                    }

                    // Option 2: Replace Everything
                    Button(
                        onClick = {
                            isRestoring = true
                            viewModel.restoreBackup(backupInfo, replaceExisting = true) { success ->
                                isRestoring = false
                                showRestoreConfirmDialog = false
                                parsedBackupForRestore = null
                                if (success) {
                                    Toast.makeText(context, "Banco de dados restaurado com sucesso!", Toast.LENGTH_LONG).show()
                                    onDismiss()
                                } else {
                                    Toast.makeText(context, "Erro ao restaurar backup.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("btn_restore_replace")
                    ) {
                        Text("Substituir Tudo", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRestoreConfirmDialog = false
                        parsedBackupForRestore = null
                    }
                ) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }
}
