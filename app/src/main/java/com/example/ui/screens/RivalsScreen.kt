package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HunterProfileEntity
import com.example.data.local.RivalEntity
import com.example.data.quest.QuestGenerator
import com.example.ui.components.AnimeHunterAvatar
import com.example.ui.components.RankBadge
import com.example.ui.components.SystemCard
import com.example.ui.components.resolveAuraColor
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.viewmodel.SoloFitUiState

private data class LeaderboardRow(
    val id: Long,
    val name: String,
    val tag: String,
    val level: Int,
    val rank: String,
    val weeklyXp: Int,
    val streakDays: Int,
    val weeklyWorkouts: Int,
    val characterClass: String,
    val auraKey: String,
    val hairStyle: String,
    val hairColorKey: String,
    val skinToneKey: String,
    val weaponKey: String,
    val isSelf: Boolean,
    val rivalEntity: RivalEntity? = null
)

@Composable
fun RivalsScreen(
    uiState: SoloFitUiState,
    mySyncCode: String,
    onCopyCodeFeedback: () -> Unit,
    onAddRivalFromCode: (code: String, tag: String, pin: Boolean) -> Unit,
    onAddManualRival: (
        name: String,
        tag: String,
        level: Int,
        weeklyXp: Int,
        weeklyWorkouts: Int,
        streakDays: Int,
        challengeGoalXp: Int,
        pin: Boolean,
        characterClass: String,
        auraKey: String
    ) -> Unit,
    onUpdateRivalStats: (
        rival: RivalEntity,
        weeklyXp: Int,
        weeklyWorkouts: Int,
        streakDays: Int,
        challengeGoalXp: Int
    ) -> Unit,
    onPinRival: (Long) -> Unit,
    onDeleteRival: (Long) -> Unit,
    onRefreshLiveRivals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var showAddRivalDialog by remember { mutableStateOf(false) }
    var editingRival by remember { mutableStateOf<RivalEntity?>(null) }

    val profile = uiState.profile
    val myRank = QuestGenerator.rankForLevel(profile.level)
    val pinnedRival = uiState.rivals.firstOrNull { it.isPinned } ?: uiState.rivals.firstOrNull()

    val leaderboard = remember(profile, uiState.weekWorkouts, uiState.rivals) {
        val selfRow = LeaderboardRow(
            id = -1L,
            name = "${profile.hunterName} (You)",
            tag = profile.equippedTitle,
            level = profile.level,
            rank = myRank,
            weeklyXp = profile.weeklyXp,
            streakDays = profile.streakDays,
            weeklyWorkouts = uiState.weekWorkouts.size,
            characterClass = profile.characterClass,
            auraKey = profile.auraKey,
            hairStyle = profile.hairStyle,
            hairColorKey = profile.hairColorKey,
            skinToneKey = profile.skinToneKey,
            weaponKey = profile.weaponKey,
            isSelf = true
        )
        val rivalRows = uiState.rivals.map { rival ->
            LeaderboardRow(
                id = rival.id,
                name = rival.name,
                tag = rival.relationshipTag,
                level = rival.level,
                rank = rival.rank,
                weeklyXp = rival.weeklyXp,
                streakDays = rival.streakDays,
                weeklyWorkouts = rival.weeklyWorkouts,
                characterClass = rival.characterClass,
                auraKey = rival.auraKey,
                hairStyle = rival.hairStyle,
                hairColorKey = rival.hairColorKey,
                skinToneKey = rival.skinToneKey,
                weaponKey = rival.weaponKey,
                isSelf = false,
                rivalEntity = rival
            )
        }
        (listOf(selfRow) + rivalRows).sortedByDescending { it.weeklyXp }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Your Hunter Sync Code Card (Share with Wife / Friends)
            item {
                SystemCard(glowColor = soloColors.cyan, highlighted = true) {
                    Text(
                        text = stringResource(R.string.rivals_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Add your wife or gym friends to compete in anime 1v1 duels. Sharing your Hunter Code also shares your custom evolving character!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (mySyncCode.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(mySyncCode))
                                    onCopyCodeFeedback()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("copy_hunter_code_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = soloColors.cyan,
                                contentColor = ObsidianBg
                            )
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy My Code", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = {
                                if (mySyncCode.isNotBlank()) {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Challenge my Lv.${profile.level} ${profile.characterClass} on SoloFit! Paste my Hunter Sync Code in Rivals:\n$mySyncCode"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Hunter Code"))
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("share_hunter_code_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send Invite", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 2. Pinned 1v1 Anime Boss Duel Arena (Both Custom Characters Face Off!)
            if (pinnedRival != null) {
                item {
                    HeadToHeadDuelCard(
                        profile = profile,
                        myWorkouts = uiState.weekWorkouts.size,
                        rival = pinnedRival
                    )
                }
            }

            // 3. Weekly Leaderboard
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Leaderboard,
                            contentDescription = "Leaderboard",
                            tint = soloColors.gold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "WEEKLY XP LEADERBOARD",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    if (uiState.rivals.any { it.rivalUid.isNotBlank() }) {
                        OutlinedButton(
                            onClick = onRefreshLiveRivals,
                            modifier = Modifier.testTag("refresh_live_rivals_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = soloColors.cyan)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync Live", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (uiState.rivals.isEmpty()) {
                item {
                    SystemCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.GroupAdd,
                                contentDescription = "Add Wife or Friend",
                                tint = soloColors.violet,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "NO RIVALS ADDED YET",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap + Add Rival to paste your wife's or friend's Hunter Sync Code and unlock an animated 1v1 Anime Boss Duel!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { showAddRivalDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = soloColors.violet,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Add Wife / Friend", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            itemsIndexed(leaderboard, key = { idx, row -> "${row.isSelf}_${row.id}_$idx" }) { index, row ->
                LeaderboardRowCard(
                    position = index + 1,
                    row = row,
                    onPin = { row.rivalEntity?.let { onPinRival(it.id) } },
                    onEdit = { row.rivalEntity?.let { editingRival = it } },
                    onDelete = { row.rivalEntity?.let { onDeleteRival(it.id) } }
                )
            }
        }

        FloatingActionButton(
            onClick = { showAddRivalDialog = true },
            containerColor = soloColors.violet,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_rival_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.GroupAdd, contentDescription = "Add Rival")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Rival", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showAddRivalDialog) {
        AddRivalDialog(
            onDismiss = { showAddRivalDialog = false },
            onImportCode = { code, tag, pin ->
                onAddRivalFromCode(code, tag, pin)
                showAddRivalDialog = false
            },
            onAddManual = { name, tag, level, weeklyXp, workouts, streak, goalXp, pin, charClass, auraKey ->
                onAddManualRival(name, tag, level, weeklyXp, workouts, streak, goalXp, pin, charClass, auraKey)
                showAddRivalDialog = false
            }
        )
    }

    editingRival?.let { rival ->
        EditRivalStatsDialog(
            rival = rival,
            onDismiss = { editingRival = null },
            onSave = { weeklyXp, workouts, streak, goalXp ->
                onUpdateRivalStats(rival, weeklyXp, workouts, streak, goalXp)
                editingRival = null
            }
        )
    }
}

@Composable
private fun HeadToHeadDuelCard(
    profile: HunterProfileEntity,
    myWorkouts: Int,
    rival: RivalEntity
) {
    val soloColors = LocalSoloFitColors.current
    val goal = rival.challengeGoalXp.coerceAtLeast(300)
    val diff = profile.weeklyXp - rival.weeklyXp
    val statusText = when {
        diff > 0 -> "YOU LEAD BY +$diff XP!"
        diff < 0 -> "${rival.name.uppercase()} LEADS BY +${-diff} XP!"
        else -> "TIED HEAD-TO-HEAD!"
    }

    SystemCard(glowColor = soloColors.gold, highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "1V1 ANIME BOSS DUEL",
                style = MaterialTheme.typography.labelLarge,
                color = soloColors.gold
            )
            Text(
                text = "GOAL: $goal XP",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleLarge,
            color = if (diff >= 0) soloColors.cyan else soloColors.crimson
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Animated VS Stage!
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBg.copy(alpha = 0.7f))
                .padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimeHunterAvatar(
                    level = profile.level,
                    characterClass = profile.characterClass,
                    auraKey = profile.auraKey,
                    hairStyle = profile.hairStyle,
                    hairColorKey = profile.hairColorKey,
                    skinToneKey = profile.skinToneKey,
                    weaponKey = profile.weaponKey,
                    isPowerBurst = diff > 0,
                    modifier = Modifier.size(96.dp)
                )
                Text(profile.hunterName, style = MaterialTheme.typography.labelLarge, color = resolveAuraColor(profile.auraKey))
            }

            Text(
                text = "VS",
                style = MaterialTheme.typography.headlineMedium,
                color = soloColors.gold
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimeHunterAvatar(
                    level = rival.level,
                    characterClass = rival.characterClass,
                    auraKey = rival.auraKey,
                    hairStyle = rival.hairStyle,
                    hairColorKey = rival.hairColorKey,
                    skinToneKey = rival.skinToneKey,
                    weaponKey = rival.weaponKey,
                    isPowerBurst = diff < 0,
                    faceLeft = true,
                    modifier = Modifier.size(96.dp)
                )
                Text(rival.name, style = MaterialTheme.typography.labelLarge, color = resolveAuraColor(rival.auraKey))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Self Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${profile.hunterName} (Lv.${profile.level})",
                style = MaterialTheme.typography.titleMedium,
                color = soloColors.cyan
            )
            Text(
                text = "${profile.weeklyXp} XP • $myWorkouts lifts • ${profile.streakDays}d",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (profile.weeklyXp.toFloat() / goal.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = soloColors.cyan,
            trackColor = ObsidianBg
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Rival Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${rival.name} (${rival.relationshipTag} • Lv.${rival.level})",
                style = MaterialTheme.typography.titleMedium,
                color = soloColors.violet
            )
            Text(
                text = "${rival.weeklyXp} XP • ${rival.weeklyWorkouts} lifts • ${rival.streakDays}d",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (rival.weeklyXp.toFloat() / goal.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = soloColors.violet,
            trackColor = ObsidianBg
        )
    }
}

@Composable
private fun LeaderboardRowCard(
    position: Int,
    row: LeaderboardRow,
    onPin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val posColor = when (position) {
        1 -> soloColors.gold
        2 -> soloColors.cyan
        3 -> soloColors.violet
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SystemCard(
        glowColor = if (row.isSelf) soloColors.cyan else posColor,
        highlighted = row.isSelf || (row.rivalEntity?.isPinned == true)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(posColor.copy(alpha = 0.16f))
                    .border(1.dp, posColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$position",
                    style = MaterialTheme.typography.labelLarge,
                    color = posColor
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            AnimeHunterAvatar(
                level = row.level,
                characterClass = row.characterClass,
                auraKey = row.auraKey,
                hairStyle = row.hairStyle,
                hairColorKey = row.hairColorKey,
                skinToneKey = row.skinToneKey,
                weaponKey = row.weaponKey,
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = row.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    RankBadge(rank = row.rank)
                    if (row.rivalEntity?.rivalUid?.isNotBlank() == true) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = soloColors.emerald
                        )
                    }
                }
                Text(
                    text = "${row.tag} • Lv.${row.level} • ${row.weeklyWorkouts} lifts • ${row.streakDays}d",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${row.weeklyXp}",
                    style = MaterialTheme.typography.titleLarge,
                    color = soloColors.cyan
                )
                Text(
                    text = "WK XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!row.isSelf && row.rivalEntity != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onPin) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pin as main 1v1 duel",
                        tint = if (row.rivalEntity.isPinned) soloColors.gold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Update rival stats",
                        tint = soloColors.cyan
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove rival",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AddRivalDialog(
    onDismiss: () -> Unit,
    onImportCode: (String, String, Boolean) -> Unit,
    onAddManual: (String, String, Int, Int, Int, Int, Int, Boolean, String, String) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var tabIndex by remember { mutableIntStateOf(0) }

    // Tab 0: Sync Code
    var syncCode by remember { mutableStateOf("") }
    var codeTag by remember { mutableStateOf("Wife / Partner") }

    // Tab 1: Manual
    var name by remember { mutableStateOf("") }
    var manualTag by remember { mutableStateOf("Wife") }
    var levelText by remember { mutableStateOf("1") }
    var weeklyXpText by remember { mutableStateOf("250") }
    var workoutsText by remember { mutableStateOf("2") }
    var streakText by remember { mutableStateOf("1") }
    var goalXpText by remember { mutableStateOf("1000") }
    var charClass by remember { mutableStateOf("VALKYRIE") }
    var auraKey by remember { mutableStateOf("VIOLET") }

    var pinAsDuel by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ADD WIFE OR FRIEND", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = tabIndex, containerColor = SlateSurface) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text("Sync Code") }
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text("Quick Add") }
                    )
                }

                if (tabIndex == 0) {
                    OutlinedTextField(
                        value = syncCode,
                        onValueChange = { syncCode = it },
                        label = { Text("Paste Hunter Sync Code") },
                        placeholder = { Text("SOLOFIT1:...") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("rival_code_input")
                    )
                    OutlinedTextField(
                        value = codeTag,
                        onValueChange = { codeTag = it },
                        label = { Text("Relationship / Tag") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        placeholder = { Text("e.g., Wife, Sarah, Alex") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rival_name_input")
                    )
                    OutlinedTextField(
                        value = manualTag,
                        onValueChange = { manualTag = it },
                        label = { Text("Tag (e.g., Wife, Gym Partner)") },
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
                            label = { Text("Lifts") },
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
                    Text("Pin as main 1v1 Boss Duel", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (tabIndex == 0) {
                        onImportCode(syncCode, codeTag, pinAsDuel)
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
                enabled = if (tabIndex == 0) syncCode.isNotBlank() else name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = soloColors.violet,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_add_rival_button")
            ) {
                Text(if (tabIndex == 0) "Sync Rival" else "Add Rival")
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
private fun EditRivalStatsDialog(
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
