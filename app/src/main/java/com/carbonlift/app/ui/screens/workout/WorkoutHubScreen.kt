package com.carbonlift.app.ui.screens.workout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.data.local.CarbonLiftDatabase
import com.carbonlift.app.data.model.RoutineFolder
import com.carbonlift.app.data.model.RoutineWithExercises
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.SheetMenuCard
import com.carbonlift.app.ui.components.SheetMenuItem
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutHubScreen(
    folders: List<RoutineFolder>,
    routines: List<RoutineWithExercises>,
    onStartEmptyWorkout: () -> Unit,
    onCreateRoutineInFolder: (Long) -> Unit,
    onOpenRoutineDetail: (Long) -> Unit,
    onEditRoutine: (Long) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onStartRoutine: (RoutineWithExercises) -> Unit,
    onCreateFolder: (String) -> Unit,
    onToggleFolderExpanded: (RoutineFolder) -> Unit,
    onDeleteFolderAndRoutines: (Long) -> Unit,
    onDeleteFolderOnly: (Long) -> Unit,
    onMoveOrReorderRoutine: (routineId: Long, targetFolderId: Long, newIndex: Int) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var showChooseFolderSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var activeFolderMenu by remember { mutableStateOf<RoutineFolder?>(null) }
    var activeRoutineMenu by remember { mutableStateOf<RoutineWithExercises?>(null) }
    var longPressedRoutine by remember { mutableStateOf<RoutineWithExercises?>(null) }
    var confirmDeleteRoutine by remember { mutableStateOf<RoutineWithExercises?>(null) }

    val hasCustomFolders = folders.any { !it.isDefault }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top bar: Workout title ONLY
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Workout",
                color = colors.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Start Empty Workout button (Screenshot 3)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.divider, RoundedCornerShape(10.dp))
                        .clickable(onClick = onStartEmptyWorkout)
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = colors.textPrimary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Start Empty Workout",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Routines Header + Create Folder button
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Routines",
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        newFolderName = ""
                        showCreateFolderDialog = true
                    }) {
                        Icon(
                            imageVector = Icons.Default.CreateNewFolder,
                            contentDescription = "New Folder",
                            tint = colors.textPrimary
                        )
                    }
                }
            }

            // New Routine Button ONLY (skip Explore)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.divider, RoundedCornerShape(10.dp))
                        .clickable {
                            if (hasCustomFolders) {
                                showChooseFolderSheet = true
                            } else {
                                onCreateRoutineInFolder(CarbonLiftDatabase.DEFAULT_FOLDER_ID)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = null, tint = colors.textPrimary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "New Routine",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Folders & Routines
            folders.forEach { folder ->
                val folderRoutines = routines
                    .filter { it.folderId == folder.id }
                    .sortedBy { it.sortOrder }

                item(key = "folder_${folder.id}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleFolderExpanded(folder) }
                            .padding(top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (folder.isExpanded) Icons.Default.ArrowDropDown else Icons.AutoMirrored.Filled.ArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${folder.name} (${folderRoutines.size})",
                            color = colors.textSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { activeFolderMenu = folder }) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = "Folder options",
                                tint = colors.textSecondary
                            )
                        }
                    }
                }

                if (folder.isExpanded) {
                    items(folderRoutines, key = { "routine_${it.id}" }) { routine ->
                        RoutineCard(
                            routine = routine,
                            onClick = { onOpenRoutineDetail(routine.id) },
                            onLongClick = { longPressedRoutine = routine },
                            onMoreClick = { activeRoutineMenu = routine },
                            onStartClick = { onStartRoutine(routine) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(18.dp)) }
        }
    }

    // Choose Folder Sheet (Page 5)
    if (showChooseFolderSheet) {
        CarbonLiftModalSheet(onDismiss = { showChooseFolderSheet = false }, title = "Choose Folder") {
            SheetMenuCard {
                folders.forEachIndexed { idx, f ->
                    SheetMenuItem(
                        icon = Icons.Outlined.Folder,
                        label = f.name,
                        onClick = {
                            showChooseFolderSheet = false
                            onCreateRoutineInFolder(f.id)
                        }
                    )
                    if (idx < folders.lastIndex) {
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        }
    }

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            containerColor = colors.sheetSurface,
            title = { Text("Create New Folder", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = { Text("Folder name", color = colors.textTertiary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.primaryBlue,
                        unfocusedBorderColor = colors.divider
                    )
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newFolderName.isNotBlank(),
                    onClick = {
                        onCreateFolder(newFolderName)
                        showCreateFolderDialog = false
                    }
                ) {
                    Text("Create", color = colors.primaryBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Folder 3-dot Menu (3 requested options: Add New Routine, Delete Folder & Exercises/Routines, Delete Folder Only)
    activeFolderMenu?.let { folder ->
        CarbonLiftModalSheet(onDismiss = { activeFolderMenu = null }, title = folder.name) {
            SheetMenuCard {
                SheetMenuItem(
                    icon = Icons.Default.Add,
                    label = "Add New Routine",
                    onClick = {
                        activeFolderMenu = null
                        onCreateRoutineInFolder(folder.id)
                    }
                )
                if (!folder.isDefault) {
                    HorizontalDivider(color = colors.divider)
                    SheetMenuItem(
                        icon = Icons.Default.FolderOpen,
                        label = "Delete Folder Only (Keep Routines)",
                        onClick = {
                            activeFolderMenu = null
                            onDeleteFolderOnly(folder.id)
                        }
                    )
                    HorizontalDivider(color = colors.divider)
                    SheetMenuItem(
                        icon = Icons.Default.DeleteOutline,
                        label = "Delete Folder and Routines",
                        isDestructive = true,
                        onClick = {
                            activeFolderMenu = null
                            onDeleteFolderAndRoutines(folder.id)
                        }
                    )
                }
            }
        }
    }

    // Routine 3-dot Menu (ONLY Edit Routine & Delete Routine)
    activeRoutineMenu?.let { routine ->
        CarbonLiftModalSheet(onDismiss = { activeRoutineMenu = null }, title = routine.name) {
            SheetMenuCard {
                SheetMenuItem(
                    icon = Icons.Default.Edit,
                    label = "Edit Routine",
                    onClick = {
                        activeRoutineMenu = null
                        onEditRoutine(routine.id)
                    }
                )
                HorizontalDivider(color = colors.divider)
                SheetMenuItem(
                    icon = Icons.Default.Close,
                    label = "Delete Routine",
                    isDestructive = true,
                    onClick = {
                        activeRoutineMenu = null
                        confirmDeleteRoutine = routine
                    }
                )
            }
        }
    }

    // Long-press Routine Sheet: Reorder position & Move to another folder
    longPressedRoutine?.let { routine ->
        val siblings = routines.filter { it.folderId == routine.folderId }.sortedBy { it.sortOrder }
        val currentIndex = siblings.indexOfFirst { it.id == routine.id }.coerceAtLeast(0)

        CarbonLiftModalSheet(onDismiss = { longPressedRoutine = null }, title = "Arrange \"${routine.name}\"") {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    "Position in Folder",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (currentIndex > 0) {
                                onMoveOrReorderRoutine(routine.id, routine.folderId, currentIndex - 1)
                            }
                        },
                        enabled = currentIndex > 0,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                    ) {
                        Icon(Icons.Default.ArrowUpward, null, tint = colors.textPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Move Up", color = colors.textPrimary)
                    }
                    Button(
                        onClick = {
                            if (currentIndex < siblings.lastIndex) {
                                onMoveOrReorderRoutine(routine.id, routine.folderId, currentIndex + 1)
                            }
                        },
                        enabled = currentIndex < siblings.lastIndex,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                    ) {
                        Icon(Icons.Default.ArrowDownward, null, tint = colors.textPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Move Down", color = colors.textPrimary)
                    }
                }

                if (folders.size > 1) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Move to Folder",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    SheetMenuCard(modifier = Modifier.padding(horizontal = 0.dp)) {
                        val otherFolders = folders.filter { it.id != routine.folderId }
                        otherFolders.forEachIndexed { idx, target ->
                            SheetMenuItem(
                                icon = Icons.Outlined.Folder,
                                label = "Move to ${target.name}",
                                onClick = {
                                    val count = routines.count { it.folderId == target.id }
                                    onMoveOrReorderRoutine(routine.id, target.id, count)
                                    longPressedRoutine = null
                                }
                            )
                            if (idx < otherFolders.lastIndex) {
                                HorizontalDivider(color = colors.divider)
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDeleteRoutine?.let { routine ->
        AlertDialog(
            onDismissRequest = { confirmDeleteRoutine = null },
            containerColor = colors.sheetSurface,
            title = { Text("Delete Routine?", color = colors.textPrimary) },
            text = { Text("Delete \"${routine.name}\"? Existing workouts will not be affected.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteRoutine(routine.id)
                    confirmDeleteRoutine = null
                }) {
                    Text("Delete", color = colors.destructiveRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteRoutine = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoutineCard(
    routine: RoutineWithExercises,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit,
    onStartClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val previewNames = routine.exercises.joinToString(", ") { it.exercise.name }
        .ifEmpty { "No exercises yet" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.divider, RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = routine.name,
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = "Routine options",
                    tint = colors.textSecondary
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = previewNames,
            color = colors.textSecondary,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onStartClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
        ) {
            Text(
                text = "Start Routine",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
