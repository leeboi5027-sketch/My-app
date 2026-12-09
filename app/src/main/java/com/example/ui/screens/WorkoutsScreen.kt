package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Watch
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.example.data.local.WorkoutLogEntity
import com.example.data.quest.QuestGenerator
import com.example.data.quest.WorkoutPreset
import com.example.ui.components.SystemCard
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder
import com.example.viewmodel.SoloFitUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun WorkoutsScreen(
    uiState: SoloFitUiState,
    requiredHealthPermissions: Set<String>,
    onSyncHealthNow: () -> Unit,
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
    val haptic = LocalHapticFeedback.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val weekDays = remember { QuestGenerator.currentWeekDays() }
    val todayKey = remember { QuestGenerator.todayDateKey() }
    val activeDaySet = remember(uiState.weekWorkouts) {
        uiState.weekWorkouts.map { it.dateKey }.toSet()
    }
    var filterBySelectedDay by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    var initialPreset by remember { mutableStateOf<WorkoutPreset?>(null) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.isNotEmpty()) {
            onSyncHealthNow()
        }
    }

    val displayedWorkouts = remember(uiState.weekWorkouts, filterBySelectedDay, uiState.selectedDateKey) {
        if (filterBySelectedDay) {
            uiState.weekWorkouts.filter { it.dateKey == uiState.selectedDateKey }
        } else {
            uiState.weekWorkouts
        }
    }

    val sync = uiState.stepSyncState
    val todaySteps = uiState.profile.todaySteps
    val stepGoal = 8000
    val manualTodayMinutes = uiState.weekWorkouts.filter { it.dateKey == todayKey }.sumOf { it.durationMinutes }
    val todayActiveMinutes = maxOf(sync.todayActiveMinutes, manualTodayMinutes)
    val activeGoalMinutes = 45
    val todayCalories = maxOf(sync.todayCalories, manualTodayMinutes * 6)
    val caloriesGoal = 500
    val miles = sync.todayDistanceMeters / 1609.34f
    val totalWeeklyMinutes = uiState.weekWorkouts.sumOf { it.durationMinutes }
    val totalWeeklyXp = uiState.weekWorkouts.sumOf { it.xpEarned }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Fitbit + Samsung Health Unified Activity Rings Dashboard
            item {
                SystemCard(glowColor = soloColors.emerald, highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HEALTH HUB • FITBIT & SAMSUNG",
                                style = MaterialTheme.typography.labelLarge,
                                color = soloColors.emerald
                            )
                            val sourceBadge = uiState.profile.stepSourcesCsv.ifBlank {
                                if (sync.hasPermission) "Health Connect Ready" else "Tap Sync Watch to connect"
                            }
                            Text(
                                text = sourceBadge,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (sync.hasPermission && sync.hasWorkoutPermission) {
                                    onSyncHealthNow()
                                } else {
                                    healthPermissionLauncher.launch(requiredHealthPermissions)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = soloColors.emerald,
                                contentColor = ObsidianBg
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("health_sync_watch_button")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (sync.hasPermission) "Sync" else "Connect", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Three Fitbit/Samsung Style Activity Rings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ActivityRingMetric(
                            title = "Steps",
                            valueText = numberFmt.format(todaySteps),
                            goalText = "/ ${numberFmt.format(stepGoal)}",
                            progress = (todaySteps.toFloat() / stepGoal).coerceIn(0f, 1f),
                            ringColor = soloColors.emerald
                        )
                        ActivityRingMetric(
                            title = "Active",
                            valueText = "${todayActiveMinutes}m",
                            goalText = "/ ${activeGoalMinutes}m",
                            progress = (todayActiveMinutes.toFloat() / activeGoalMinutes).coerceIn(0f, 1f),
                            ringColor = soloColors.cyan
                        )
                        ActivityRingMetric(
                            title = "Calories",
                            valueText = "$todayCalories",
                            goalText = "/ $caloriesGoal kcal",
                            progress = (todayCalories.toFloat() / caloriesGoal).coerceIn(0f, 1f),
                            ringColor = soloColors.gold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4 Telemetry Tiles (Samsung Health / Fitbit grid)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HealthStatChip(
                            icon = Icons.Default.DirectionsWalk,
                            label = "7d Steps",
                            value = numberFmt.format(uiState.profile.weeklySteps),
                            color = soloColors.emerald,
                            modifier = Modifier.weight(1f)
                        )
                        HealthStatChip(
                            icon = Icons.Default.DirectionsRun,
                            label = "Distance",
                            value = String.format(Locale.US, "%.2f mi", miles),
                            color = soloColors.cyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HealthStatChip(
                            icon = Icons.Default.LocalFireDepartment,
                            label = "Burned",
                            value = "$todayCalories kcal",
                            color = soloColors.gold,
                            modifier = Modifier.weight(1f)
                        )
                        HealthStatChip(
                            icon = Icons.Default.Favorite,
                            label = "Heart Rate",
                            value = if (sync.latestHeartRateBpm > 0) "${sync.latestHeartRateBpm} bpm" else "-- bpm",
                            color = soloColors.crimson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Weekly Consistency Mon-Sun Strip
            item {
                SystemCard(glowColor = soloColors.cyan) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "WEEKLY WORKOUT STREAK",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${activeDaySet.size} / ${uiState.profile.weeklyGoalDays} active days • $totalWeeklyMinutes min • +$totalWeeklyXp XP",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateWeeklyGoal(uiState.profile.weeklyGoalDays - 1) },
                                modifier = Modifier.size(34.dp).testTag("decrease_goal_button")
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
                                modifier = Modifier.size(34.dp).testTag("increase_goal_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase weekly goal")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = {
                            (activeDaySet.size.toFloat() / uiState.profile.weeklyGoalDays.coerceAtLeast(1).toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = soloColors.emerald,
                        trackColor = ObsidianBg
                    )

                    Spacer(modifier = Modifier.height(12.dp))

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
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) soloColors.cyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (hasWorkout) soloColors.emerald else ObsidianBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (hasWorkout) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Workout logged on $label",
                                            tint = ObsidianBg,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filterBySelectedDay) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Showing: ${uiState.selectedDateKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { filterBySelectedDay = false }) {
                                Text("Show Full Week", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // 3. Quick Comeback Workout Templates
            item {
                Column {
                    Text(
                        text = "QUICK WORKOUT TEMPLATES",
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
                                    .width(205.dp)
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
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 4. Synced Watch & Logged Workouts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT SESSIONS (${displayedWorkouts.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.cyan
                    )
                    Text(
                        text = "Samsung & Fitbit runs auto-import once",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (displayedWorkouts.isEmpty()) {
                item {
                    SystemCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = "No workouts logged",
                                tint = soloColors.cyan,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "NO SESSIONS LOGGED YET",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sync your Samsung Watch / Fitbit via Health Connect or log a manual workout below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    initialPreset = null
                                    showLogDialog = true
                                }
                            ) {
                                Text("Log Session")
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
private fun ActivityRingMetric(
    title: String,
    valueText: String,
    goalText: String,
    progress: Float,
    ringColor: Color
) {
    val animProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 800),
        label = "activity_ring"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = ObsidianBg,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animProgress,
                    useCenter = false,
                    style = stroke
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ringColor
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = title, style = MaterialTheme.typography.labelLarge)
        Text(text = goalText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HealthStatChip(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg.copy(alpha = 0.72f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun WorkoutLogCard(
    workout: WorkoutLogEntity,
    onDelete: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val isSyncedFromWatch = workout.externalRecordId.isNotBlank() || workout.sourceApp != "Manual Log"
    SystemCard(glowColor = if (isSyncedFromWatch) soloColors.emerald else soloColors.cyan) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isSyncedFromWatch) Icons.Default.Watch else Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = if (isSyncedFromWatch) soloColors.emerald else soloColors.cyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${workout.dateKey} • ${workout.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSyncedFromWatch) soloColors.emerald else soloColors.cyan
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background((if (isSyncedFromWatch) soloColors.emerald else soloColors.cyan).copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = workout.sourceApp,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSyncedFromWatch) soloColors.emerald else soloColors.cyan
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = workout.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val telemetryParts = buildList {
                    if (!isSyncedFromWatch) {
                        val w = if (workout.weightLbs > 0) " @ ${workout.weightLbs} lbs" else ""
                        add("${workout.sets}x${workout.reps}$w")
                    }
                    add("${workout.durationMinutes} min")
                    if (workout.caloriesBurned > 0) add("${workout.caloriesBurned} kcal")
                    if (workout.avgHeartRate > 0) add("${workout.avgHeartRate} bpm")
                    if (workout.distanceMeters > 0) add(String.format(Locale.US, "%.2f mi", workout.distanceMeters / 1609.34f))
                }
                Text(
                    text = telemetryParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (workout.notes.isNotBlank()) {
                    Text(
                        text = workout.notes,
                        style = MaterialTheme.typography.bodySmall,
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
                Text("LOG WORKOUT", style = MaterialTheme.typography.titleLarge)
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
