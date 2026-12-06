package com.carbonlift.app.ui.screens.exercise

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.ui.components.EquipmentIconBadge
import com.carbonlift.app.ui.components.ExerciseAvatar
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.MuscleAvatarBadge
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

enum class ExerciseBrowserMode {
    PICK_MULTI,
    REPLACE_SINGLE,
    DIRECTORY
}

private val LongListSaver: Saver<List<Long>, LongArray> = Saver(
    save = { it.toLongArray() },
    restore = { it.toList() }
)

internal fun toggleSelectedExerciseId(selectedIds: List<Long>, exerciseId: Long): List<Long> =
    if (exerciseId in selectedIds) selectedIds.filterNot { it == exerciseId }
    else selectedIds + exerciseId

internal fun resolveSelectedExercises(
    allExercises: List<Exercise>,
    selectedIds: List<Long>
): List<Exercise> {
    if (selectedIds.isEmpty()) return emptyList()
    val byId = allExercises.associateBy { it.id }
    return selectedIds.mapNotNull { byId[it] }
}

private val SEARCH_SYNONYMS = mapOf(
    "db" to "dumbbell",
    "bb" to "barbell",
    "ez" to "ez bar",
    "ohp" to "overhead press",
    "rdl" to "romanian deadlift",
    "sldl" to "stiff legged deadlift",
    "bi" to "biceps",
    "bis" to "biceps",
    "tri" to "triceps",
    "tris" to "triceps",
    "abs" to "abdominals",
    "quad" to "quadriceps",
    "quads" to "quadriceps",
    "ham" to "hamstrings",
    "hams" to "hamstrings",
    "delt" to "shoulders",
    "delts" to "shoulders",
    "pec" to "chest",
    "pecs" to "chest",
    "cable" to "cable machine",
    "pulldown" to "lat pulldown",
    "calf" to "calves",
    "trap" to "traps"
)

private fun normalizeSearchText(s: String): String =
    s.lowercase()
        .replace('(', ' ')
        .replace(')', ' ')
        .replace('-', ' ')
        .replace('/', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()

private fun scoreExerciseMatch(ex: Exercise, rawQuery: String): Int {
    val normQuery = normalizeSearchText(rawQuery)
    if (normQuery.isEmpty()) return 1

    val rawTokens = normQuery.split(" ").filter { it.isNotBlank() }
    val expandedTokens = rawTokens.flatMap { tok ->
        val syn = SEARCH_SYNONYMS[tok]
        if (syn != null) listOf(syn) else listOf(tok)
    }

    val normName = normalizeSearchText(ex.name)
    val normPrimary = normalizeSearchText(ex.primaryMuscle.displayName)
    val normSecondary = ex.secondaryMuscles.joinToString(" ") { normalizeSearchText(it.displayName) }
    val normEq = normalizeSearchText(ex.equipment.displayName)
    val haystack = "$normName $normPrimary $normSecondary $normEq"

    // Every query token (or its synonym) must appear in haystack
    for (i in rawTokens.indices) {
        val rawTok = rawTokens[i]
        val syn = SEARCH_SYNONYMS[rawTok]
        val matchesRaw = haystack.contains(rawTok)
        val matchesSyn = syn != null && haystack.contains(syn)
        if (!matchesRaw && !matchesSyn) return 0
    }

    var score = 10
    if (normName == normQuery) score += 1000
    if (normName.startsWith(normQuery)) score += 500
    val nameWords = normName.split(" ")
    if (nameWords.any { it.startsWith(normQuery) }) score += 250
    if (normName.contains(normQuery)) score += 160

    // All tokens inside exercise name directly
    val allInName = expandedTokens.all { tok -> normName.contains(tok) } ||
        rawTokens.all { tok -> normName.contains(tok) }
    if (allInName) score += 140

    // Prefix boost per token
    rawTokens.forEach { tok ->
        val t = SEARCH_SYNONYMS[tok] ?: tok
        if (nameWords.any { it.startsWith(t) }) score += 45
        if (normPrimary.contains(t)) score += 20
        if (normEq.contains(t)) score += 15
    }

    if (ex.lastUsedAt > 0L) score += 25
    if (ex.isCustom) score += 10
    // Slightly prefer concise canonical names on ties
    score -= (ex.name.length / 6)
    return score.coerceAtLeast(1)
}

@Composable
fun ExerciseBrowserScreen(
    mode: ExerciseBrowserMode,
    allExercises: List<Exercise>,
    recentExercises: List<Exercise>,
    customExercises: List<Exercise>,
    onBack: () -> Unit,
    onCreateExercise: () -> Unit,
    onOpenExerciseSummary: (Long) -> Unit,
    onAddSelected: (List<Exercise>) -> Unit = {},
    onReplaceSelected: (Exercise) -> Unit = {}
) {
    val colors = LocalCarbonLiftColors.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedEquipmentName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMuscleName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedOrderState: MutableState<List<Long>> = rememberSaveable(stateSaver = LongListSaver) {
        mutableStateOf(emptyList())
    }
    val selectedOrder = selectedOrderState.value
    val selectedIdSet = remember(selectedOrder) { selectedOrder.toSet() }
    val listState = rememberLazyListState()

    val selectedEquipment = remember(selectedEquipmentName) {
        selectedEquipmentName?.let { name -> Equipment.entries.find { it.name == name } }
    }
    val selectedMuscle = remember(selectedMuscleName) {
        selectedMuscleName?.let { name -> MuscleGroup.entries.find { it.name == name } }
    }

    var showEquipmentSheet by remember { mutableStateOf(false) }
    var showMuscleSheet by remember { mutableStateOf(false) }

    fun matchesEquipmentAndMuscle(ex: Exercise): Boolean {
        val matchesEq = selectedEquipment == null || ex.equipment == selectedEquipment
        val matchesMuscle = selectedMuscle == null ||
            ex.primaryMuscle == selectedMuscle ||
            selectedMuscle in ex.secondaryMuscles
        return matchesEq && matchesMuscle
    }

    val isSearchingOrFiltering = searchQuery.isNotBlank() || selectedEquipment != null || selectedMuscle != null

    val rankedResults = remember(allExercises, searchQuery, selectedEquipment, selectedMuscle) {
        if (!isSearchingOrFiltering) emptyList()
        else {
            allExercises
                .filter(::matchesEquipmentAndMuscle)
                .mapNotNull { ex ->
                    val score = scoreExerciseMatch(ex, searchQuery)
                    if (score > 0) ex to score else null
                }
                .sortedWith(compareByDescending<Pair<Exercise, Int>> { it.second }.thenBy { it.first.name })
                .map { it.first }
        }
    }

    val filteredRecent = remember(recentExercises) { recentExercises.take(12) }

    val onRowClickForExercise: (Exercise) -> Unit = { ex ->
        when (mode) {
            ExerciseBrowserMode.PICK_MULTI -> {
                selectedOrderState.value = toggleSelectedExerciseId(selectedOrderState.value, ex.id)
            }
            ExerciseBrowserMode.REPLACE_SINGLE -> onReplaceSelected(ex)
            ExerciseBrowserMode.DIRECTORY -> onOpenExerciseSummary(ex.id)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar (Pages 10, 24)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mode == ExerciseBrowserMode.DIRECTORY) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                    Text(
                        text = "Exercises",
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    TextButton(onClick = onBack) {
                        Text("Cancel", color = colors.primaryBlue, fontSize = 15.sp)
                    }
                    Text(
                        text = if (mode == ExerciseBrowserMode.REPLACE_SINGLE) "Replace Exercise" else "Add Exercise",
                        color = colors.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
                TextButton(onClick = onCreateExercise) {
                    Text("Create", color = colors.primaryBlue, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }

            // Search bar (Page 10)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(colors.primaryBlue),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text("Search exercise (e.g. bench, db curl, cable)", color = colors.textSecondary, fontSize = 14.sp)
                        }
                        inner()
                    },
                    modifier = Modifier.weight(1f)
                )
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }

            // Equipment & Muscle Filter Row (Page 10)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterButtonChip(
                    label = selectedEquipment?.displayName ?: "All Equipment",
                    active = selectedEquipment != null,
                    onClick = { showEquipmentSheet = true },
                    modifier = Modifier.weight(1f)
                )
                FilterButtonChip(
                    label = selectedMuscle?.displayName ?: "All Muscles",
                    active = selectedMuscle != null,
                    onClick = { showMuscleSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (selectedOrder.isNotEmpty()) 88.dp else 24.dp)
            ) {
                if (isSearchingOrFiltering) {
                    item { SectionHeader("Results (${rankedResults.size})") }
                    if (rankedResults.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No matching exercises found", color = colors.textSecondary, fontSize = 14.sp)
                            }
                        }
                    } else {
                        items(rankedResults, key = { "search_${it.id}" }) { ex ->
                            ExerciseRow(
                                exercise = ex,
                                mode = mode,
                                isSelected = ex.id in selectedIdSet,
                                onRowClick = { onRowClickForExercise(ex) },
                                onInfoClick = { onOpenExerciseSummary(ex.id) }
                            )
                        }
                    }
                } else {
                    if (filteredRecent.isNotEmpty()) {
                        item { SectionHeader("Recent Exercises") }
                        items(filteredRecent, key = { "recent_${it.id}" }) { ex ->
                            ExerciseRow(
                                exercise = ex,
                                mode = mode,
                                isSelected = ex.id in selectedIdSet,
                                onRowClick = { onRowClickForExercise(ex) },
                                onInfoClick = { onOpenExerciseSummary(ex.id) }
                            )
                        }
                    }

                    if (customExercises.isNotEmpty()) {
                        item { SectionHeader("Custom Exercises (${customExercises.size})") }
                        items(customExercises, key = { "custom_${it.id}" }) { ex ->
                            ExerciseRow(
                                exercise = ex,
                                mode = mode,
                                isSelected = ex.id in selectedIdSet,
                                onRowClick = { onRowClickForExercise(ex) },
                                onInfoClick = { onOpenExerciseSummary(ex.id) }
                            )
                        }
                    }

                    item { SectionHeader("All Exercises (${allExercises.size})") }
                    items(allExercises, key = { "all_${it.id}" }) { ex ->
                        ExerciseRow(
                            exercise = ex,
                            mode = mode,
                            isSelected = ex.id in selectedIdSet,
                            onRowClick = { onRowClickForExercise(ex) },
                            onInfoClick = { onOpenExerciseSummary(ex.id) }
                        )
                    }
                }
            }
        }

        // Bottom Add N exercises button (Page 13)
        if (mode == ExerciseBrowserMode.PICK_MULTI && selectedOrder.isNotEmpty()) {
            val count = selectedOrder.size
            Button(
                onClick = {
                    val chosen = resolveSelectedExercises(allExercises, selectedOrderState.value)
                    onAddSelected(chosen)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
            ) {
                Text(
                    text = "Add $count ${if (count == 1) "exercise" else "exercises"}",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // Equipment Filter Sheet (Page 11 with distinct custom icons)
    if (showEquipmentSheet) {
        var tempEq by remember(selectedEquipment) { mutableStateOf(selectedEquipment) }
        val previewCount = allExercises.count { ex ->
            (tempEq == null || ex.equipment == tempEq) &&
                (selectedMuscle == null || ex.primaryMuscle == selectedMuscle || selectedMuscle in ex.secondaryMuscles) &&
                (searchQuery.isBlank() || scoreExerciseMatch(ex, searchQuery) > 0)
        }

        CarbonLiftModalSheet(onDismiss = { showEquipmentSheet = false }, title = "Equipment") {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(Equipment.entries.toList()) { eq ->
                    val isSel = tempEq == eq
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) colors.primaryBlueMuted else colors.surfaceElevated)
                            .clickable { tempEq = if (isSel) null else eq }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EquipmentIconBadge(equipment = eq, size = 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = eq.displayName,
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        selectedEquipmentName = null
                        showEquipmentSheet = false
                    },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                ) {
                    Text("Clear Filters", color = colors.textPrimary)
                }
                Button(
                    onClick = {
                        selectedEquipmentName = tempEq?.name
                        showEquipmentSheet = false
                    },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                ) {
                    Text("Show $previewCount results", color = Color.White)
                }
            }
        }
    }

    // Muscle Filter Sheet (Page 12)
    if (showMuscleSheet) {
        var tempMuscle by remember(selectedMuscle) { mutableStateOf(selectedMuscle) }
        val previewCount = allExercises.count { ex ->
            (selectedEquipment == null || ex.equipment == selectedEquipment) &&
                (tempMuscle == null || ex.primaryMuscle == tempMuscle || tempMuscle in ex.secondaryMuscles) &&
                (searchQuery.isBlank() || scoreExerciseMatch(ex, searchQuery) > 0)
        }

        CarbonLiftModalSheet(onDismiss = { showMuscleSheet = false }, title = "Muscle Group") {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(MuscleGroup.entries.toList()) { m ->
                    val isSel = tempMuscle == m
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) colors.primaryBlueMuted else colors.surfaceElevated)
                            .clickable { tempMuscle = if (isSel) null else m }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MuscleAvatarBadge(muscle = m, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = m.displayName,
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        selectedMuscleName = null
                        showMuscleSheet = false
                    },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                ) {
                    Text("Clear Filters", color = colors.textPrimary)
                }
                Button(
                    onClick = {
                        selectedMuscleName = tempMuscle?.name
                        showMuscleSheet = false
                    },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                ) {
                    Text("Show $previewCount results", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun FilterButtonChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) colors.primaryBlueMuted else colors.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) colors.primaryBlue else colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    val colors = LocalCarbonLiftColors.current
    Text(
        text = title,
        color = colors.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun ExerciseRow(
    exercise: Exercise,
    mode: ExerciseBrowserMode,
    isSelected: Boolean,
    onRowClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) colors.primaryBlueMuted else colors.background)
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExerciseAvatar(exercise = exercise, size = 46.dp, isSelected = isSelected)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.name,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = exercise.primaryMuscle.displayName,
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
                if (exercise.isCustom) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text("Custom", color = colors.textSecondary, fontSize = 10.sp)
                    }
                }
            }
        }
        if (mode == ExerciseBrowserMode.DIRECTORY) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open",
                tint = colors.textSecondary
            )
        } else {
            IconButton(onClick = onInfoClick) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Exercise Info",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
    HorizontalDivider(color = colors.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 74.dp))
}
