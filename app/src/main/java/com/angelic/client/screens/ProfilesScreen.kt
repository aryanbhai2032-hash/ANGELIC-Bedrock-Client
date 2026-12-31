package com.angelic.client.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.ClientProfile
import com.angelic.core.EngineSnapshot
import java.text.DateFormat
import java.util.Date

@Composable
fun ProfilesScreen(
    snapshot: EngineSnapshot,
    onCreate: (String, String) -> Unit,
    onRename: (String, String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onActivate: (String) -> Unit,
    onSetDefault: (String) -> Unit,
    onExport: (String) -> Unit,
    onImportJson: (String) -> Unit,
    onRestoreBackup: () -> Unit
) {
    val p = LocalAngelicPalette.current
    var showCreate by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ClientProfile?>(null) }
    var newName by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Profiles", color = p.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("Auto-saved JSON configurations", color = p.textSecondary, fontSize = 11.5.sp, maxLines = 1)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassChip("Restore", false, onRestoreBackup)
                GlassChip("Import", false, { importText = ""; showImport = true })
                GlassChip("+ New", true, { newName = ""; newDesc = ""; showCreate = true })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(snapshot.profiles, key = { it.id }) { profile ->
                val isActive = profile.id == snapshot.activeProfileId
                val updated = remember(profile.updatedAtMs) {
                    if (profile.updatedAtMs > 0L) {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(profile.updatedAtMs))
                    } else "Just now"
                }
                GlassPanel(active = isActive, cornerRadius = 18.dp, padding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(profile.name, color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    if (isActive) AngelicStatusBadge("ACTIVE", p.success)
                                    if (profile.isDefault) AngelicStatusBadge("DEFAULT", p.accentBright)
                                }
                                Text(
                                    profile.description.ifBlank { "Custom module & HUD profile" },
                                    color = p.textSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    "Updated: $updated  •  ${profile.hudLayout.size} HUD elements",
                                    color = p.textMuted,
                                    fontSize = 10.sp
                                )
                            }
                            if (!isActive) {
                                GlassChip("Use", true, { onActivate(profile.id) })
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            GlassChip("Rename", false, { newName = profile.name; renameTarget = profile })
                            GlassChip("Duplicate", false, { onDuplicate(profile.id) })
                            if (!profile.isDefault) {
                                GlassChip("Set Default", false, { onSetDefault(profile.id) })
                            }
                            GlassChip("Export JSON", false, { onExport(profile.id) })
                            if (snapshot.profiles.size > 1) {
                                GlassChip("Delete", false, { onDelete(profile.id) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = Color(0xFF131729),
            title = { Text("Create Profile", color = Color(0xFFF8FAFF)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        label = { Text("Name", color = Color(0xFF9AA3BD)) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = newDesc,
                        onValueChange = { newDesc = it },
                        label = { Text("Description (optional)", color = Color(0xFF9AA3BD)) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newName.trim()
                    if (clean.isNotEmpty()) {
                        onCreate(clean, newDesc.trim())
                        showCreate = false
                    }
                }) { Text("Create", color = p.accentBright) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel", color = p.textSecondary) }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color(0xFF131729),
            title = { Text("Rename Profile", color = Color(0xFFF8FAFF)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("New name", color = Color(0xFF9AA3BD)) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newName.trim()
                    if (clean.isNotEmpty()) {
                        onRename(target.id, clean)
                        renameTarget = null
                    }
                }) { Text("Save", color = p.accentBright) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = p.textSecondary) }
            }
        )
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            containerColor = Color(0xFF131729),
            title = { Text("Import Profile JSON", color = Color(0xFFF8FAFF)) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    minLines = 5,
                    maxLines = 8,
                    placeholder = { Text("Paste exported ANGELIC profile JSON...", color = Color(0xFF7B85A3)) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (importText.isNotBlank()) {
                        onImportJson(importText)
                        showImport = false
                    }
                }) { Text("Import", color = p.accentBright) }
            },
            dismissButton = {
                TextButton(onClick = { showImport = false }) { Text("Cancel", color = p.textSecondary) }
            }
        )
    }
}
