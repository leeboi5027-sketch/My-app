package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WorkoutLogEntity
import com.example.data.quest.QuestGenerator
import com.example.data.quest.WorkoutPreset
import com.example.ui.components.SystemCard
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder
import com.example.viewmodel.SoloFitUiState

@Composable
fun WorkoutsScreen(
    uiState: SoloFitUiState,
    onSelectDate: (String) -> Unit,
    onUpdateWeeklyGoal: (Int) -> Unit,
    onLogWorkout: (
        exerciseName: String,
        category: String,
        sets: Int,
        reps: Int,
        weightLbs: Int,
        durationMinutes: Int,
        notes: String,
        dateKey: String
    ) -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    val weekDays = remember { QuestGenerator.currentWeekDays() }
    val todayKey = remember { QuestGenerator.todayDateKey() }
    val activeDaySet = remember(uiState.weekWorkouts) {
        uiState.weekWorkouts.map { it.dateKey }.toSet()
    }
    var filterBySelectedDay by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    var initialPreset by remember { mutableStateOf<WorkoutPreset?>(null) }

    val displayedWorkouts = remember(uiState.weekWorkouts, filterBySelectedDay, uiState.selectedDateKey) {
        if (filterBySelectedDay) {
            uiState.weekWorkouts.filter { it.dateKey == uiState.selectedDateKey }
        } else {
            uiState.weekWorkouts
        }
    }

    val totalWeeklyMinutes = uiState.weekWorkouts.sumOf { it.durationMinutes }
    val totalWeeklyXp = uiState.weekWorkouts.sumOf { it.xpEarned }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Weekly Dungeon Tracker Header
            item {
                SystemCard(glowColor = soloColors.cyan, highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.weekly_tracker_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${activeDaySet.size} / ${uiState.profile.weeklyGoalDays} gym days • $totalWeeklyMinutes min • +$totalWeeklyXp XP",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateWeeklyGoal(uiState.profile.weeklyGoalDays - 1) },
                                modifier = Modifier.size(36.dp).testTag("decrease_goal_button")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease weekly goal")
                            }
                            Text(
                                text = "${uiState.profile.weeklyGoalDays}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = soloColors.cyan
                            )
                            IconButton(
                                onClick = { onUpdateWeeklyGoal(uiState.profile.weeklyGoalDays + 1) },
                                modifier = Modifier.size(36.dp).testTag("increase_goal_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase weekly goal")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = {
                            (activeDaySet.size.toFloat() / uiState.profile.weeklyGoalDays.coerceAtLeast(1).toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = soloColors.emerald,
                        trackColor = ObsidianBg
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 7-day Mon-Sun strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weekDays.forEach { (label, dateKey) ->
                            val hasWorkout = dateKey in activeDaySet
                            val isSelected = dateKey == uiState.selectedDateKey
                            val isToday = dateKey == todayKey
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> soloColors.cyan.copy(alpha = 0.2f)
                                            hasWorkout -> soloColors.emerald.copy(alpha = 0.12f)
                                            else -> SlateSurface
                                        }
                                    )
                                    .border(
                                        width = if (isSelected || isToday) 1.5.dp else 1.dp,
                                        color = when {
                                            isSelected -> soloColors.cyan
                                            isToday -> soloColors.violet
                                            hasWorkout -> soloColors.emerald.copy(alpha = 0.7f)
                                            else -> SystemBorder
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        onSelectDate(dateKey)
                                        filterBySelectedDay = true
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) soloColors.cyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (hasWorkout) soloColors.emerald else ObsidianBg
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (hasWorkout) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Workout logged on $label",
                                            tint = ObsidianBg,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (filterBySelectedDay) "Showing: ${uiState.selectedDateKey}" else "Showing: All This Week",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (filterBySelectedDay) {
                            TextButton(onClick = { filterBySelectedDay = false }) {
                                Text("Show Full Week", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // 2. Quick Comeback Gym Templates
            item {
                Column {
                    Text(
                        text = "GYM COMEBACK STARTER GATES",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.violet
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuestGenerator.comebackWorkoutPresets.forEach { preset ->
                            SystemCard(
                                modifier = Modifier
                                    .width(210.dp)
                                    .clickable {
                                        initialPreset = preset
                                        showLogDialog = true
                                    },
                                glowColor = soloColors.violet
                            ) {
                                Text(
                                    text = preset.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = soloColors.cyan
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${preset.sets}x${preset.reps} • ${preset.durationMinutes} min • +${preset.statType}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Weekly Workout Logs or Empty State
            if (displayedWorkouts.isEmpty()) {
                item {
                    SystemCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = "No workouts logged",
                                tint = soloColors.cyan,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "NO WORKOUTS LOGGED YET",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap a Gym Comeback Starter above or hit + Log Workout to claim XP, Coins, and Stat boosts!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = {
                                    initialPreset = null
                                    showLogDialog = true
                                }
                            ) {
                                Text("Log First Session")
                            }
                        }
                    }
                }
            } else {
                items(displayedWorkouts, key = { it.id }) { workout ->
                    WorkoutLogCard(
                        workout = workout,
                        onDelete = { onDeleteWorkout(workout.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                initialPreset = null
                showLogDialog = true
            },
            containerColor = soloColors.cyan,
            contentColor = ObsidianBg,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("log_workout_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = "Log workout")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log Workout", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showLogDialog) {
        LogWorkoutDialog(
            initialPreset = initialPreset,
            selectedDateKey = uiState.selectedDateKey,
            onDismiss = { showLogDialog = false },
            onConfirm = { name, category, sets, reps, weight, duration, notes ->
                onLogWorkout(name, category, sets, reps, weight, duration, notes, uiState.selectedDateKey)
                showLogDialog = false
            }
        )
    }
}

@Composable
private fun WorkoutLogCard(
    workout: WorkoutLogEntity,
    onDelete: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    SystemCard(glowColor = soloColors.cyan) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = soloColors.cyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${workout.dateKey} • ${workout.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = soloColors.cyan
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = workout.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val weightText = if (workout.weightLbs > 0) " @ ${workout.weightLbs} lbs" else ""
                Text(
                    text = "${workout.sets} sets × ${workout.reps} reps$weightText • ${workout.durationMinutes} min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (workout.notes.isNotBlank()) {
                    Text(
                        text = workout.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "+${workout.xpEarned} XP • +${workout.coinsEarned} Coins • +${workout.statGain} ${workout.statType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.gold
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_workout_${workout.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete workout",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LogWorkoutDialog(
    initialPreset: WorkoutPreset?,
    selectedDateKey: String,
    onDismiss: () -> Unit,
    onConfirm: (
        exerciseName: String,
        category: String,
        sets: Int,
        reps: Int,
        weightLbs: Int,
        durationMinutes: Int,
        notes: String
    ) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var exerciseName by remember(initialPreset) { mutableStateOf(initialPreset?.name ?: "") }
    var category by remember(initialPreset) { mutableStateOf(initialPreset?.category ?: QuestGenerator.workoutCategories.first().first) }
    var setsText by remember(initialPreset) { mutableStateOf((initialPreset?.sets ?: 3).toString()) }
    var repsText by remember(initialPreset) { mutableStateOf((initialPreset?.reps ?: 10).toString()) }
    var weightText by remember(initialPreset) { mutableStateOf((initialPreset?.weightLbs ?: 0).toString()) }
    var durationText by remember(initialPreset) { mutableStateOf((initialPreset?.durationMinutes ?: 25).toString()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("LOG WORKOUT GATE", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Date: $selectedDateKey",
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.cyan
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = exerciseName,
                    onValueChange = { exerciseName = it },
                    label = { Text("Exercise / Workout Name") },
                    placeholder = { Text("e.g., Bench Press, 20-min Treadmill") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("workout_name_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestGenerator.workoutCategories.forEach { (cat, stat) ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text("$cat ($stat)", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = soloColors.cyan.copy(alpha = 0.22f),
                                selectedLabelColor = soloColors.cyan
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter(Char::isDigit) },
                        label = { Text("Sets") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it.filter(Char::isDigit) },
                        label = { Text("Reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter(Char::isDigit) },
                        label = { Text("Weight (lbs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        exerciseName,
                        category,
                        setsText.toIntOrNull() ?: 3,
                        repsText.toIntOrNull() ?: 10,
                        weightText.toIntOrNull() ?: 0,
                        durationText.toIntOrNull() ?: 20,
                        notes
                    )
                },
                enabled = exerciseName.isNotBlank(),
                modifier = Modifier.testTag("confirm_log_workout_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = soloColors.cyan,
                    contentColor = ObsidianBg
                )
            ) {
                Text("Claim XP", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
