package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Undo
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.LifeGoalEntity
import com.example.data.quest.LifeGoalPreset
import com.example.data.quest.QuestGenerator
import com.example.ui.components.SystemCard
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder
import com.example.viewmodel.SoloFitUiState

@Composable
fun LifeGoalsScreen(
    uiState: SoloFitUiState,
    onCreateLifeGoal: (title: String, category: String, goalType: String, motivationNote: String, startingDays: Int) -> Unit,
    onCheckInClean: (LifeGoalEntity) -> Unit,
    onUndoCheckIn: (LifeGoalEntity) -> Unit,
    onResistUrge: (LifeGoalEntity) -> Unit,
    onResetStreak: (LifeGoalEntity) -> Unit,
    onDeleteLifeGoal: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    val haptic = LocalHapticFeedback.current
    val todayKey = remember { QuestGenerator.todayDateKey() }
    var showCreateDialog by remember { mutableStateOf(false) }
    var presetToPrefill by remember { mutableStateOf<LifeGoalPreset?>(null) }
    var goalPendingReset by remember { mutableStateOf<LifeGoalEntity?>(null) }

    val totalCleanDays = uiState.lifeGoals.sumOf { it.totalCleanDays }
    val totalCravingsBeat = uiState.lifeGoals.sumOf { it.cravingsResisted }
    val bestStreak = uiState.lifeGoals.maxOfOrNull { maxOf(it.bestStreakDays, it.streakDays) } ?: 0

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Mental Strength & Sobriety Summary
            item {
                SystemCard(glowColor = soloColors.emerald, highlighted = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = "Mental Strength & Life Goals",
                            tint = soloColors.emerald
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LIFE GOALS & MENTAL STRENGTH",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Every clean day and resisted craving builds unshakeable discipline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StrengthMiniBox(
                            label = "Best Streak",
                            value = "${bestStreak}d",
                            color = soloColors.gold,
                            modifier = Modifier.weight(1f)
                        )
                        StrengthMiniBox(
                            label = "Clean Days",
                            value = "$totalCleanDays",
                            color = soloColors.emerald,
                            modifier = Modifier.weight(1f)
                        )
                        StrengthMiniBox(
                            label = "Urges Beat",
                            value = "$totalCravingsBeat",
                            color = soloColors.cyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Quick-Start Presets (Quit Drinking, Nicotine-Free, Cold Shower, etc.)
            item {
                Column {
                    Text(
                        text = "QUICK-START LIFE GOALS",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.cyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuestGenerator.lifeGoalPresets.forEach { preset ->
                            SystemCard(
                                modifier = Modifier
                                    .width(215.dp)
                                    .clickable {
                                        presetToPrefill = preset
                                        showCreateDialog = true
                                    },
                                glowColor = soloColors.violet
                            ) {
                                Text(preset.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = soloColors.emerald)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(preset.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.motivationHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Active Life Goal Cards
            if (uiState.lifeGoals.isEmpty()) {
                item {
                    SystemCard(glowColor = soloColors.emerald) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Start a Life Goal",
                                tint = soloColors.emerald,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "BETTER YOUR LIFE STARTING TODAY",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Whether quitting drinking, breaking a tough habit, or building daily mental grit — track clean streaks, beat cravings, and remind yourself WHY you started.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    presetToPrefill = QuestGenerator.lifeGoalPresets.first()
                                    showCreateDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = soloColors.emerald,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("start_quit_drinking_button")
                            ) {
                                Text("Start \"Quit Drinking\" Goal", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                items(uiState.lifeGoals, key = { it.id }) { goal ->
                    LifeGoalCard(
                        goal = goal,
                        todayKey = todayKey,
                        onCheckIn = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCheckInClean(goal)
                        },
                        onUndoCheckIn = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUndoCheckIn(goal)
                        },
                        onResistUrge = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onResistUrge(goal)
                        },
                        onRequestReset = { goalPendingReset = goal },
                        onDelete = { onDeleteLifeGoal(goal.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                presetToPrefill = null
                showCreateDialog = true
            },
            containerColor = soloColors.emerald,
            contentColor = ObsidianBg,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_life_goal_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Life Goal")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Life Goal", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showCreateDialog) {
        CreateLifeGoalDialog(
            preset = presetToPrefill,
            onDismiss = {
                showCreateDialog = false
                presetToPrefill = null
            },
            onCreate = { title, category, goalType, note, startingDays ->
                onCreateLifeGoal(title, category, goalType, note, startingDays)
                showCreateDialog = false
                presetToPrefill = null
            }
        )
    }

    goalPendingReset?.let { g ->
        AlertDialog(
            onDismissRequest = { goalPendingReset = null },
            title = { Text("Compassionate Streak Reset", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "Setbacks happen on the road to real change. Resetting \"${g.title}\" starts your active streak cleanly back at Day 0 while keeping your Best Streak (${maxOf(g.bestStreakDays, g.streakDays)}d) and Total Clean Days (${g.totalCleanDays}d) saved.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetStreak(g)
                        goalPendingReset = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = soloColors.gold, contentColor = ObsidianBg)
                ) {
                    Text("Reset & Keep Going")
                }
            },
            dismissButton = {
                TextButton(onClick = { goalPendingReset = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StrengthMiniBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianBg.copy(alpha = 0.72f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LifeGoalCard(
    goal: LifeGoalEntity,
    todayKey: String,
    onCheckIn: () -> Unit,
    onUndoCheckIn: () -> Unit,
    onResistUrge: () -> Unit,
    onRequestReset: () -> Unit,
    onDelete: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val checkedToday = goal.lastCheckInDateKey == todayKey
    val nextMilestone = QuestGenerator.lifeGoalMilestones.firstOrNull { it.days > goal.streakDays }
        ?: QuestGenerator.lifeGoalMilestones.last()
    val unlockedMilestones = QuestGenerator.lifeGoalMilestones.filter { goal.streakDays >= it.days || goal.bestStreakDays >= it.days }
    val progress = (goal.streakDays.toFloat() / nextMilestone.days.toFloat()).coerceIn(0f, 1f)

    SystemCard(
        glowColor = if (checkedToday) soloColors.emerald else soloColors.cyan,
        highlighted = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${goal.category.uppercase()} • ${if (goal.goalType == "ABSTINENCE") "CLEAN STREAK" else "DAILY GRIT"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.emerald
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Row {
                IconButton(onClick = onRequestReset, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.RestartAlt, contentDescription = "Reset streak", tint = soloColors.gold, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete life goal", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianBg.copy(alpha = 0.72f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = soloColors.gold, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${goal.streakDays} DAYS STRONG",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = soloColors.emerald
                    )
                }
                Text(
                    text = "Best: ${goal.bestStreakDays}d • Total: ${goal.totalCleanDays}d • Urges Beat: ${goal.cravingsResisted}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (goal.motivationNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "MY WHY: \"${goal.motivationNote}\"",
                style = MaterialTheme.typography.bodyMedium,
                color = soloColors.cyan
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "Next Milestone: ${nextMilestone.badge} (${nextMilestone.days}d)",
                style = MaterialTheme.typography.labelSmall,
                color = soloColors.gold
            )
            Text(
                text = "${goal.streakDays}/${nextMilestone.days}d",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = soloColors.emerald,
            trackColor = ObsidianBg
        )

        if (unlockedMilestones.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                unlockedMilestones.forEach { m ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(soloColors.gold.copy(alpha = 0.14f))
                            .border(1.dp, soloColors.gold.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = soloColors.gold, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(m.badge, style = MaterialTheme.typography.labelSmall, color = soloColors.gold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (checkedToday) {
                OutlinedButton(
                    onClick = onUndoCheckIn,
                    modifier = Modifier.weight(1f).testTag("undo_lifegoal_${goal.id}")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = soloColors.emerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Checked Today", style = MaterialTheme.typography.labelMedium, color = soloColors.emerald)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Default.Undo, contentDescription = "Undo clean day", tint = soloColors.gold, modifier = Modifier.size(15.dp))
                }
            } else {
                Button(
                    onClick = onCheckIn,
                    modifier = Modifier.weight(1f).testTag("checkin_lifegoal_${goal.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = soloColors.emerald, contentColor = ObsidianBg)
                ) {
                    Text("Check In Clean (+60 XP)", style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedButton(
                onClick = onResistUrge,
                modifier = Modifier.weight(1f).testTag("resist_urge_${goal.id}")
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = soloColors.gold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Beat Craving (+35)", style = MaterialTheme.typography.labelMedium, color = soloColors.gold)
            }
        }
    }
}

@Composable
private fun CreateLifeGoalDialog(
    preset: LifeGoalPreset?,
    onDismiss: () -> Unit,
    onCreate: (title: String, category: String, goalType: String, motivationNote: String, startingDays: Int) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var title by remember(preset) { mutableStateOf(preset?.title ?: "") }
    var category by remember(preset) { mutableStateOf(preset?.category ?: "Sobriety") }
    var goalType by remember(preset) { mutableStateOf(preset?.goalType ?: "ABSTINENCE") }
    var note by remember(preset) { mutableStateOf(preset?.motivationHint ?: "") }
    var startingDaysText by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("START A LIFE GOAL", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(55) },
                    label = { Text("Life Goal") },
                    placeholder = { Text("e.g., Quit Drinking (Alcohol-Free)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lifegoal_title_input")
                )

                Text("CATEGORY", style = MaterialTheme.typography.labelLarge, color = soloColors.emerald)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Sobriety", "Mental Strength", "Nutrition", "Mindset").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                goalType = if (cat == "Sobriety" || cat == "Nutrition") "ABSTINENCE" else "DAILY_DISCIPLINE"
                            },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = soloColors.emerald.copy(alpha = 0.22f),
                                selectedLabelColor = soloColors.emerald
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(150) },
                    label = { Text("My Why (Reminder when tested)") },
                    placeholder = { Text("Why this matters for my health, family & mind") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("lifegoal_why_input")
                )

                OutlinedTextField(
                    value = startingDaysText,
                    onValueChange = { startingDaysText = it.filter(Char::isDigit) },
                    label = { Text("Days already completed (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        title,
                        category,
                        goalType,
                        note,
                        (startingDaysText.toIntOrNull() ?: 0).coerceIn(0, 36500)
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = soloColors.emerald, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_create_lifegoal_button")
            ) {
                Text("Commit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
