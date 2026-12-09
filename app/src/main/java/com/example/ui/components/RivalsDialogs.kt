package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.RivalEntity
import com.example.data.quest.CompetitionMetric
import com.example.data.quest.CompetitionTimeframe
import com.example.data.quest.LeaderEmoteOption
import com.example.data.quest.QuestGenerator
import com.example.data.remote.CloudHunterGroup
import com.example.data.remote.CloudSocialMessage
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder

@Composable
fun AddFriendDialog(
    onDismiss: () -> Unit,
    onImportCode: (String, String, Boolean) -> Unit,
    onAddManual: (String, String, Int, Int, Int, Int, Int, Boolean, String, String) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var tabIndex by remember { mutableIntStateOf(0) }

    var friendCode by remember { mutableStateOf("") }
    var codeTag by remember { mutableStateOf("Friend") }

    var name by remember { mutableStateOf("") }
    var manualTag by remember { mutableStateOf("Friend") }
    var levelText by remember { mutableStateOf("1") }
    var weeklyXpText by remember { mutableStateOf("250") }
    var workoutsText by remember { mutableStateOf("2") }
    var streakText by remember { mutableStateOf("1") }
    var goalXpText by remember { mutableStateOf("1000") }
    var charClass by remember { mutableStateOf("VALKYRIE") }
    val auraKey = remember(charClass) {
        QuestGenerator.characterClasses.firstOrNull { it.key == charClass }?.defaultAura ?: "VIOLET"
    }

    var pinAsDuel by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ADD FRIEND", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TabRow(selectedTabIndex = tabIndex, containerColor = SlateSurface) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text("Friend Code") }
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text("Quick Add") }
                    )
                }

                if (tabIndex == 0) {
                    OutlinedTextField(
                        value = friendCode,
                        onValueChange = { friendCode = it },
                        label = { Text("Enter Friend Code") },
                        placeholder = { Text("SF-7K2M9PQ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rival_code_input")
                    )
                    Text(
                        text = "Paste your friend's short SF- code (found in Settings). Adding them automatically sends an invite to their SoloFit account too!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = codeTag,
                        onValueChange = { codeTag = it },
                        label = { Text("Tag (e.g., Friend, Gym Partner)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Friend's Name") },
                        placeholder = { Text("e.g., Alex, Jordan, Sam") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rival_name_input")
                    )
                    OutlinedTextField(
                        value = manualTag,
                        onValueChange = { manualTag = it },
                        label = { Text("Tag (e.g., Friend, Gym Partner)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuestGenerator.characterClasses.forEach { opt ->
                            FilterChip(
                                selected = charClass == opt.key,
                                onClick = { charClass = opt.key },
                                label = { Text(opt.name, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = soloColors.violet.copy(alpha = 0.25f),
                                    selectedLabelColor = soloColors.cyan
                                )
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = levelText,
                            onValueChange = { levelText = it.filter(Char::isDigit) },
                            label = { Text("Level") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weeklyXpText,
                            onValueChange = { weeklyXpText = it.filter(Char::isDigit) },
                            label = { Text("Wk XP") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = workoutsText,
                            onValueChange = { workoutsText = it.filter(Char::isDigit) },
                            label = { Text("Workouts") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = streakText,
                            onValueChange = { streakText = it.filter(Char::isDigit) },
                            label = { Text("Streak") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goalXpText,
                            onValueChange = { goalXpText = it.filter(Char::isDigit) },
                            label = { Text("Duel XP") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = pinAsDuel,
                        onCheckedChange = { pinAsDuel = it }
                    )
                    Text("Pin as main 1v1 Duel", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (tabIndex == 0) {
                        onImportCode(friendCode, codeTag, pinAsDuel)
                    } else {
                        onAddManual(
                            name,
                            manualTag,
                            levelText.toIntOrNull() ?: 1,
                            weeklyXpText.toIntOrNull() ?: 0,
                            workoutsText.toIntOrNull() ?: 0,
                            streakText.toIntOrNull() ?: 0,
                            goalXpText.toIntOrNull() ?: 1000,
                            pinAsDuel,
                            charClass,
                            auraKey
                        )
                    }
                },
                enabled = if (tabIndex == 0) friendCode.isNotBlank() else name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = soloColors.violet,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_add_rival_button")
            ) {
                Text("Add Friend")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditRivalStatsDialog(
    rival: RivalEntity,
    onDismiss: () -> Unit,
    onSave: (weeklyXp: Int, weeklyWorkouts: Int, streakDays: Int, challengeGoalXp: Int) -> Unit
) {
    var weeklyXpText by remember(rival) { mutableStateOf(rival.weeklyXp.toString()) }
    var workoutsText by remember(rival) { mutableStateOf(rival.weeklyWorkouts.toString()) }
    var streakText by remember(rival) { mutableStateOf(rival.streakDays.toString()) }
    var goalXpText by remember(rival) { mutableStateOf(rival.challengeGoalXp.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update ${rival.name}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weeklyXpText,
                    onValueChange = { weeklyXpText = it.filter(Char::isDigit) },
                    label = { Text("Weekly XP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = workoutsText,
                    onValueChange = { workoutsText = it.filter(Char::isDigit) },
                    label = { Text("Workouts This Week") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = streakText,
                    onValueChange = { streakText = it.filter(Char::isDigit) },
                    label = { Text("Streak (days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goalXpText,
                    onValueChange = { goalXpText = it.filter(Char::isDigit) },
                    label = { Text("Weekly Duel Goal XP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        weeklyXpText.toIntOrNull() ?: rival.weeklyXp,
                        workoutsText.toIntOrNull() ?: rival.weeklyWorkouts,
                        streakText.toIntOrNull() ?: rival.streakDays,
                        goalXpText.toIntOrNull() ?: rival.challengeGoalXp
                    )
                }
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CreateGroupDialog(
    friends: List<RivalEntity>,
    onDismiss: () -> Unit,
    onCreateGroup: (name: String, description: String, invitedFriendUids: List<String>) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val linkedFriends = remember(friends) { friends.filter { it.rivalUid.isNotBlank() } }
    val selectedUids = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("CREATE GROUP", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Group Name") },
                    placeholder = { Text("e.g., Morning Step Squad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(160) },
                    label = { Text("Group Goal / Description (Optional)") },
                    placeholder = { Text("Weekly step & gym challenges") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "INVITE LINKED FRIENDS",
                    style = MaterialTheme.typography.labelLarge,
                    color = soloColors.cyan
                )
                if (linkedFriends.isEmpty()) {
                    Text(
                        text = "No cloud-linked friends yet — create your group now and share the short invite code (GRP-...) so anyone can join!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    linkedFriends.forEach { friend ->
                        val checked = friend.rivalUid in selectedUids
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SlateSurface)
                                .border(1.dp, if (checked) soloColors.cyan else SystemBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (checked) selectedUids.remove(friend.rivalUid)
                                    else selectedUids.add(friend.rivalUid)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (friend.rivalUid !in selectedUids) selectedUids.add(friend.rivalUid)
                                    } else {
                                        selectedUids.remove(friend.rivalUid)
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(friend.name, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "Lv.${friend.level} Rank ${friend.rank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreateGroup(name, description, selectedUids.toList()) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = soloColors.cyan, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_create_group_button")
            ) {
                Text("Create Group", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun JoinByCodeDialog(
    title: String,
    label: String,
    placeholder: String,
    helper: String,
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(label) },
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_code_input")
                )
                Text(
                    text = helper,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(code) },
                enabled = code.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = soloColors.emerald, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_join_code_button")
            ) {
                Text("Join", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CreateCompetitionDialog(
    friends: List<RivalEntity>,
    groups: List<CloudHunterGroup>,
    preselectedGroup: CloudHunterGroup? = null,
    onDismiss: () -> Unit,
    onCreateCompetition: (
        title: String,
        metric: CompetitionMetric,
        timeframe: CompetitionTimeframe,
        targetValue: Long,
        groupId: String,
        groupName: String,
        invitedMemberUids: List<String>
    ) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var selectedMetric by remember { mutableStateOf(CompetitionMetric.MOST_STEPS) }
    var selectedTimeframe by remember { mutableStateOf(CompetitionTimeframe.WEEKLY) }
    var title by remember { mutableStateOf("Weekly Most Steps") }
    var customTitleEdited by remember { mutableStateOf(false) }
    var targetText by remember { mutableStateOf("70000") }
    var selectedGroup by remember(preselectedGroup) { mutableStateOf(preselectedGroup) }

    val linkedFriends = remember(friends) { friends.filter { it.rivalUid.isNotBlank() } }
    val selectedFriendUids = remember { mutableStateListOf<String>() }

    fun updateAutoTitle(metric: CompetitionMetric, timeframe: CompetitionTimeframe) {
        if (!customTitleEdited) {
            title = "${timeframe.label} ${metric.label}"
        }
        targetText = when (metric) {
            CompetitionMetric.MOST_STEPS -> when (timeframe) {
                CompetitionTimeframe.DAILY -> "10000"
                CompetitionTimeframe.WEEKLY -> "70000"
                CompetitionTimeframe.MONTHLY -> "250000"
            }
            CompetitionMetric.MOST_XP -> when (timeframe) {
                CompetitionTimeframe.DAILY -> "300"
                CompetitionTimeframe.WEEKLY -> "1500"
                CompetitionTimeframe.MONTHLY -> "6000"
            }
            CompetitionMetric.MOST_WORKOUTS -> when (timeframe) {
                CompetitionTimeframe.DAILY -> "1"
                CompetitionTimeframe.WEEKLY -> "4"
                CompetitionTimeframe.MONTHLY -> "16"
            }
            CompetitionMetric.LONGEST_STREAK -> "7"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("NEW COMPETITION", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(60)
                        customTitleEdited = true
                    },
                    label = { Text("Competition Name") },
                    placeholder = { Text("e.g., Weekly Most Steps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("competition_title_input")
                )

                Text("COMPETITION TYPE", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompetitionMetric.entries.forEach { metric ->
                        FilterChip(
                            selected = selectedMetric == metric,
                            onClick = {
                                selectedMetric = metric
                                updateAutoTitle(metric, selectedTimeframe)
                            },
                            label = { Text(metric.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = soloColors.cyan.copy(alpha = 0.22f),
                                selectedLabelColor = soloColors.cyan
                            )
                        )
                    }
                }
                Text(
                    text = selectedMetric.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("TIMEFRAME", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompetitionTimeframe.entries.forEach { tf ->
                        FilterChip(
                            selected = selectedTimeframe == tf,
                            onClick = {
                                selectedTimeframe = tf
                                updateAutoTitle(selectedMetric, tf)
                            },
                            label = { Text(tf.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = soloColors.gold.copy(alpha = 0.22f),
                                selectedLabelColor = soloColors.gold
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter(Char::isDigit) },
                    label = { Text("Target Goal (${selectedMetric.unitLabel}, optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (groups.isNotEmpty()) {
                    Text("RUN FOR A GROUP (OPTIONAL)", style = MaterialTheme.typography.labelLarge, color = soloColors.violet)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedGroup == null,
                            onClick = { selectedGroup = null },
                            label = { Text("Individual Friends", style = MaterialTheme.typography.labelSmall) }
                        )
                        groups.forEach { grp ->
                            FilterChip(
                                selected = selectedGroup?.id == grp.id,
                                onClick = { selectedGroup = grp },
                                label = { Text("${grp.name} (${grp.memberUids.size})", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = soloColors.violet.copy(alpha = 0.24f),
                                    selectedLabelColor = soloColors.cyan
                                )
                            )
                        }
                    }
                }

                if (selectedGroup == null && linkedFriends.isNotEmpty()) {
                    Text("INVITE FRIENDS", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                    linkedFriends.forEach { friend ->
                        val checked = friend.rivalUid in selectedFriendUids
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SlateSurface)
                                .border(1.dp, if (checked) soloColors.cyan else SystemBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (checked) selectedFriendUids.remove(friend.rivalUid)
                                    else selectedFriendUids.add(friend.rivalUid)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (friend.rivalUid !in selectedFriendUids) selectedFriendUids.add(friend.rivalUid)
                                    } else {
                                        selectedFriendUids.remove(friend.rivalUid)
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${friend.name} (Lv.${friend.level})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val invitedUids = selectedGroup?.memberUids ?: selectedFriendUids.toList()
                    onCreateCompetition(
                        title,
                        selectedMetric,
                        selectedTimeframe,
                        targetText.toLongOrNull() ?: 0L,
                        selectedGroup?.id.orEmpty(),
                        selectedGroup?.name.orEmpty(),
                        invitedUids
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = soloColors.gold, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_create_competition_button")
            ) {
                Text("Start Challenge", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SocialChatDialog(
    title: String,
    subtitle: String,
    currentUserId: String,
    messages: List<CloudSocialMessage>,
    isLeading: Boolean,
    showEmotes: Boolean,
    onSendMessage: (text: String, type: String) -> Unit,
    onSendEmote: (LeaderEmoteOption) -> Unit,
    onDismiss: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var draftText by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(20.dp),
            color = ObsidianBg,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, soloColors.cyan.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = soloColors.cyan)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close chat")
                    }
                }

                // Leader Emote Flex Row (Unlocked when leading!)
                if (showEmotes) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SlateSurface.copy(alpha = 0.6f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = if (isLeading) soloColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isLeading) "YOU HOLD THE LEAD — SEND AN EMOTE TO NOTIFY THEM!"
                                else "Take the lead in XP to unlock Leader Emote alerts!",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLeading) soloColors.gold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuestGenerator.leaderEmotes.forEach { emote ->
                                Button(
                                    onClick = { onSendEmote(emote) },
                                    enabled = isLeading,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = soloColors.gold,
                                        contentColor = ObsidianBg,
                                        disabledContainerColor = ObsidianBg,
                                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("chat_emote_${emote.key}")
                                ) {
                                    Text("${emote.emoji} ${emote.label}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Messages Feed
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No messages yet. Drop some motivation or friendly trash talk below!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            val isSelf = msg.senderUid == currentUserId
                            val bubbleColor = when {
                                msg.messageType == "EMOTE" -> soloColors.gold.copy(alpha = 0.16f)
                                msg.messageType == "TRASH_TALK" -> soloColors.crimson.copy(alpha = 0.16f)
                                msg.messageType == "MOTIVATE" -> soloColors.emerald.copy(alpha = 0.16f)
                                isSelf -> soloColors.cyan.copy(alpha = 0.16f)
                                else -> SlateSurface
                            }
                            val borderColor = when {
                                msg.messageType == "EMOTE" -> soloColors.gold
                                msg.messageType == "TRASH_TALK" -> soloColors.crimson
                                msg.messageType == "MOTIVATE" -> soloColors.emerald
                                isSelf -> soloColors.cyan
                                else -> SystemBorder
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 280.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bubbleColor)
                                        .border(1.dp, borderColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isSelf) "You" else msg.senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = borderColor
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Motivation & Trash Talk Chips
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuestGenerator.motivationChips.forEach { hype ->
                            FilterChip(
                                selected = false,
                                onClick = { onSendMessage(hype, "MOTIVATE") },
                                label = { Text(hype, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = soloColors.emerald.copy(alpha = 0.14f),
                                    labelColor = soloColors.emerald
                                )
                            )
                        }
                        QuestGenerator.trashTalkChips.forEach { roast ->
                            FilterChip(
                                selected = false,
                                onClick = { onSendMessage(roast, "TRASH_TALK") },
                                label = { Text(roast, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = soloColors.crimson.copy(alpha = 0.14f),
                                    labelColor = soloColors.crimson
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it.take(240) },
                            placeholder = { Text("Motivate or talk trash...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("social_chat_input")
                        )
                        Button(
                            onClick = {
                                if (draftText.isNotBlank()) {
                                    onSendMessage(draftText.trim(), "CHAT")
                                    draftText = ""
                                }
                            },
                            enabled = draftText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = soloColors.cyan, contentColor = ObsidianBg),
                            modifier = Modifier.testTag("social_chat_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
