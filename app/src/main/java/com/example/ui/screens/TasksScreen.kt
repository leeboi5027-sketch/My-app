package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DailyQuestEntity
import com.example.data.quest.QuestGenerator
import com.example.data.quest.SubTaskItem
import com.example.ui.components.SystemCard
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder
import com.example.viewmodel.SoloFitUiState

@Composable
fun TasksScreen(
    uiState: SoloFitUiState,
    onIncrementQuest: (DailyQuestEntity, Int) -> Unit,
    onUndoQuest: (DailyQuestEntity) -> Unit,
    onToggleSubTask: (DailyQuestEntity, Int) -> Unit,
    onAddSubTask: (DailyQuestEntity, String) -> Unit,
    onCreateCustomQuest: (
        title: String,
        description: String,
        category: String,
        targetValue: Int,
        unit: String,
        statType: String,
        isRecurringDaily: Boolean,
        subTasks: List<String>
    ) -> Unit,
    onUpdateCustomQuest: (
        quest: DailyQuestEntity,
        title: String,
        description: String,
        targetValue: Int,
        unit: String,
        isRecurringDaily: Boolean,
        subTasks: List<SubTaskItem>
    ) -> Unit,
    onDeleteCustomQuest: (DailyQuestEntity) -> Unit,
    onRerollQuests: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    val haptic = LocalHapticFeedback.current
    val quests = uiState.todayQuests
    val systemQuests = remember(quests) { quests.filter { !it.isCustom } }
    val customQuests = remember(quests) { quests.filter { it.isCustom } }
    val completedCount = quests.count { it.isCompleted }
    val systemCleared = systemQuests.isNotEmpty() && systemQuests.all { it.isCompleted }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingQuest by remember { mutableStateOf<DailyQuestEntity?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SystemCard(
                    glowColor = if (systemCleared) soloColors.emerald else soloColors.cyan,
                    highlighted = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.system_notification_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = soloColors.cyan
                            )
                            Text(
                                text = "DAILY GOALS & TASKS",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$completedCount/${quests.size} cleared today • Expand any task for checklist steps or tap Undo anytime",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onRerollQuests,
                            modifier = Modifier.testTag("reroll_quests_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh System Daily Tasks",
                                tint = soloColors.cyan
                            )
                        }
                    }

                    AnimatedVisibility(visible = systemCleared) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(soloColors.emerald.copy(alpha = 0.16f))
                                .border(1.dp, soloColors.emerald.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "System daily quests cleared",
                                tint = soloColors.emerald
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "DAILY SYSTEM CLEAR BONUS CLAIMED!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = soloColors.emerald
                                )
                                Text(
                                    text = "+100 Bonus XP • +50 Coins • +1 PER • Streak Extended",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Custom Daily Goals Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MY CUSTOM DAILY GOALS (${customQuests.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.violet
                    )
                    TextButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("add_custom_task_header_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = soloColors.cyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Goal", color = soloColors.cyan)
                    }
                }
            }

            if (customQuests.isEmpty()) {
                item {
                    SystemCard(glowColor = soloColors.violet) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Build your own daily routine",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Create custom tasks with recurring daily reset & step-by-step dropdown checklists (e.g., Morning Mobility, Protein Shake, No Alcohol Today).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = soloColors.violet,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("create_first_custom_task_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Custom Daily Goal", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                items(customQuests, key = { "custom_${it.id}" }) { quest ->
                    TaskQuestCard(
                        quest = quest,
                        onStepProgress = { delta ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onIncrementQuest(quest, delta)
                        },
                        onCompleteNow = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onIncrementQuest(quest, (quest.targetValue - quest.currentValue).coerceAtLeast(1))
                        },
                        onUndo = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onUndoQuest(quest)
                        },
                        onToggleSubTask = { idx -> onToggleSubTask(quest, idx) },
                        onAddSubTask = { title -> onAddSubTask(quest, title) },
                        onEdit = { editingQuest = quest },
                        onDelete = { onDeleteCustomQuest(quest) }
                    )
                }
            }

            // System Daily Quests Section
            item {
                Text(
                    text = "SYSTEM DAILY ASSIGNMENTS (${systemQuests.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = soloColors.cyan
                )
            }

            items(systemQuests, key = { "sys_${it.id}" }) { quest ->
                TaskQuestCard(
                    quest = quest,
                    onStepProgress = { delta ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onIncrementQuest(quest, delta)
                    },
                    onCompleteNow = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onIncrementQuest(quest, (quest.targetValue - quest.currentValue).coerceAtLeast(1))
                    },
                    onUndo = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUndoQuest(quest)
                    },
                    onToggleSubTask = { idx -> onToggleSubTask(quest, idx) },
                    onAddSubTask = { title -> onAddSubTask(quest, title) },
                    onEdit = null,
                    onDelete = null
                )
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = soloColors.cyan,
            contentColor = ObsidianBg,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_custom_task_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Custom Goal")
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Goal", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showCreateDialog) {
        CreateOrEditTaskDialog(
            existing = null,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, desc, cat, target, unit, stat, recurring, subs ->
                onCreateCustomQuest(title, desc, cat, target, unit, stat, recurring, subs)
                showCreateDialog = false
            },
            onUpdate = { _, _, _, _, _, _ -> }
        )
    }

    editingQuest?.let { targetQuest ->
        CreateOrEditTaskDialog(
            existing = targetQuest,
            onDismiss = { editingQuest = null },
            onCreate = { _, _, _, _, _, _, _, _ -> },
            onUpdate = { title, desc, target, unit, recurring, subs ->
                onUpdateCustomQuest(targetQuest, title, desc, target, unit, recurring, subs)
                editingQuest = null
            }
        )
    }
}

@Composable
private fun TaskQuestCard(
    quest: DailyQuestEntity,
    onStepProgress: (Int) -> Unit,
    onCompleteNow: () -> Unit,
    onUndo: () -> Unit,
    onToggleSubTask: (Int) -> Unit,
    onAddSubTask: (String) -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val soloColors = LocalSoloFitColors.current
    var expanded by remember { mutableStateOf(false) }
    var newSubTaskText by remember { mutableStateOf("") }
    val subTasks = remember(quest.subTasksJson) { QuestGenerator.parseSubTasks(quest.subTasksJson) }
    val progress = if (quest.targetValue > 0) {
        (quest.currentValue.toFloat() / quest.targetValue.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val stepDelta = when {
        quest.targetValue >= 1000 -> 1000
        quest.targetValue >= 40 -> 10
        quest.targetValue >= 10 -> 5
        else -> 1
    }

    SystemCard(
        glowColor = if (quest.isCompleted) soloColors.emerald else if (quest.isCustom) soloColors.violet else soloColors.cyan,
        highlighted = !quest.isCompleted
    ) {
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
                    Text(
                        text = quest.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (quest.isCompleted) soloColors.emerald else soloColors.violet
                    )
                    if (quest.isRecurringDaily) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Repeat, contentDescription = "Repeats Daily", tint = soloColors.cyan, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("DAILY", style = MaterialTheme.typography.labelSmall, color = soloColors.cyan)
                        }
                    }
                    Text(
                        text = "+${quest.xpReward} XP • +${quest.coinReward} Coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = soloColors.gold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = quest.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (quest.description.isNotBlank()) {
                    Text(
                        text = quest.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onEdit != null) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit goal", tint = soloColors.cyan, modifier = Modifier.size(18.dp))
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                if (quest.isCompleted) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Task completed",
                        tint = soloColors.emerald,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${quest.currentValue} / ${quest.targetValue} ${quest.unit}",
                style = MaterialTheme.typography.labelLarge,
                color = if (quest.isCompleted) soloColors.emerald else soloColors.cyan
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (quest.currentValue > 0 || quest.isCompleted) {
                    OutlinedButton(
                        onClick = onUndo,
                        modifier = Modifier.height(38.dp).testTag("quest_undo_${quest.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo completion", modifier = Modifier.size(15.dp), tint = soloColors.gold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Undo", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                    }
                }
                if (!quest.isCompleted) {
                    if (quest.targetValue > 1) {
                        OutlinedButton(
                            onClick = { onStepProgress(stepDelta) },
                            modifier = Modifier.height(38.dp).testTag("quest_step_${quest.id}"),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Text("+$stepDelta ${quest.unit}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Button(
                        onClick = onCompleteNow,
                        modifier = Modifier.height(38.dp).testTag("quest_complete_${quest.id}"),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = soloColors.cyan,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Text("Complete", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = if (quest.isCompleted) soloColors.emerald else soloColors.cyan,
            trackColor = ObsidianBg
        )

        Spacer(modifier = Modifier.height(8.dp))
        val doneSubCount = subTasks.count { it.done }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianBg.copy(alpha = 0.6f))
                .clickable { expanded = !expanded }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("quest_dropdown_toggle_${quest.id}"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (subTasks.isEmpty()) "Add Dropdown Checklist Steps"
                else "Checklist ($doneSubCount/${subTasks.size} steps)",
                style = MaterialTheme.typography.labelMedium,
                color = soloColors.cyan
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Hide checklist" else "Expand checklist",
                tint = soloColors.cyan,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                subTasks.forEachIndexed { index, sub ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SlateSurface)
                            .clickable { onToggleSubTask(index) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = sub.done,
                            onCheckedChange = { onToggleSubTask(index) }
                        )
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (sub.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newSubTaskText,
                        onValueChange = { newSubTaskText = it.take(60) },
                        placeholder = { Text("Add step...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newSubTaskText.isNotBlank()) {
                                onAddSubTask(newSubTaskText.trim())
                                newSubTaskText = ""
                            }
                        },
                        enabled = newSubTaskText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = soloColors.cyan, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add checklist step", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateOrEditTaskDialog(
    existing: DailyQuestEntity?,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        description: String,
        category: String,
        targetValue: Int,
        unit: String,
        statType: String,
        isRecurringDaily: Boolean,
        subTasks: List<String>
    ) -> Unit,
    onUpdate: (
        title: String,
        description: String,
        targetValue: Int,
        unit: String,
        isRecurringDaily: Boolean,
        subTasks: List<SubTaskItem>
    ) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Custom") }
    var targetText by remember(existing) { mutableStateOf((existing?.targetValue ?: 1).toString()) }
    var unit by remember(existing) { mutableStateOf(existing?.unit ?: "goal") }
    var statType by remember(existing) { mutableStateOf(existing?.statType ?: "PER") }
    var recurringDaily by remember(existing) { mutableStateOf(existing?.isRecurringDaily ?: true) }
    var subStepInput by remember { mutableStateOf("") }
    val subList = remember(existing) {
        mutableStateListOf<SubTaskItem>().apply {
            if (existing != null) addAll(QuestGenerator.parseSubTasks(existing.subTasksJson))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "CREATE DAILY GOAL" else "EDIT DAILY GOAL",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(50) },
                    label = { Text("Goal Name") },
                    placeholder = { Text("e.g., Drink 1 Gallon Water, Walk 20 Min") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(120) },
                    label = { Text("Description (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter(Char::isDigit) },
                        label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it.take(15) },
                        label = { Text("Unit") },
                        placeholder = { Text("reps / min / oz") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (existing == null) {
                    Text("CATEGORY & STAT", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Strength" to "STR", "Cardio" to "AGI", "Recovery" to "VIT", "Discipline" to "PER", "Custom" to "PER").forEach { (cat, st) ->
                            FilterChip(
                                selected = category == cat,
                                onClick = {
                                    category = cat
                                    statType = st
                                },
                                label = { Text("$cat (+$st)", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = soloColors.cyan.copy(alpha = 0.22f),
                                    selectedLabelColor = soloColors.cyan
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Repeat Every Morning", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Automatically refreshes with 0 progress each day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = recurringDaily, onCheckedChange = { recurringDaily = it })
                }

                Text("DROPDOWN SUB-TASKS (OPTIONAL)", style = MaterialTheme.typography.labelLarge, color = soloColors.violet)
                subList.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SlateSurface)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { subList.removeAt(idx) }) {
                            Text("Remove", color = soloColors.crimson, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = subStepInput,
                        onValueChange = { subStepInput = it.take(60) },
                        placeholder = { Text("e.g., Fill bottle before work") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (subStepInput.isNotBlank()) {
                                subList.add(SubTaskItem(subStepInput.trim(), false))
                                subStepInput = ""
                            }
                        },
                        enabled = subStepInput.isNotBlank()
                    ) {
                        Text("+Step", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = (targetText.toIntOrNull() ?: 1).coerceIn(1, 50_000)
                    val cleanUnit = unit.trim().ifBlank { "goal" }
                    if (existing == null) {
                        onCreate(title, description, category, target, cleanUnit, statType, recurringDaily, subList.map { it.title })
                    } else {
                        onUpdate(title, description, target, cleanUnit, recurringDaily, subList.toList())
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = soloColors.cyan, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_save_custom_task_button")
            ) {
                Text(if (existing == null) "Save Goal" else "Update Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
