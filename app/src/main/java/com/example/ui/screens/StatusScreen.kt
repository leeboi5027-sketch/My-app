package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HunterProfileEntity
import com.example.data.quest.QuestGenerator
import com.example.ui.components.AnimeHunterAvatar
import com.example.ui.components.CharacterCustomizerDialog
import com.example.ui.components.CurrencyAndStreakChips
import com.example.ui.components.RankBadge
import com.example.ui.components.SystemCard
import com.example.ui.components.XpProgressBar
import com.example.ui.components.evolutionStageName
import com.example.ui.components.nextEvolutionHint
import com.example.ui.components.resolveAuraColor
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder
import com.example.viewmodel.SoloFitUiState

@Composable
fun StatusScreen(
    uiState: SoloFitUiState,
    openStudioOnEntry: Boolean = false,
    onConsumedOpenStudio: () -> Unit = {},
    onAllocateStat: (String) -> Unit,
    onUpdateHunterName: (String) -> Unit,
    onSaveCharacterStyle: (String, String, String, String, String, String, String) -> Unit,
    onSelectStarterHero: (String, String) -> Unit,
    onUnlockOrEquipWeapon: (String, Int, Int) -> Unit,
    onUnlockOrEquipTitle: (String, Int, Int) -> Unit,
    onGoToTasks: () -> Unit,
    onGoToWorkouts: () -> Unit,
    onGoToGoals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val profile = uiState.profile
    val quests = uiState.todayQuests
    val completedCount = quests.count { it.isCompleted }
    val topGoalStreak = uiState.lifeGoals.maxOfOrNull { it.streakDays } ?: 0

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showCustomizerDialog by remember(openStudioOnEntry) { mutableStateOf(openStudioOnEntry) }
    var showTitleVault by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Starter Anime Hero Selection Banner (shown until user picks/customizes a hero)
        if (!profile.hasChosenHero) {
            item {
                StarterHeroPickerCard(
                    currentClass = profile.characterClass,
                    onPickHero = onSelectStarterHero,
                    onOpenFullStudio = { showCustomizerDialog = true }
                )
            }
        }

        // 1. Living Realistic Anime Full-Body Hunter Stage Card
        item {
            HunterHeroStatusCard(
                profile = profile,
                onEditNameClick = { showEditNameDialog = true },
                onCustomizeClick = { showCustomizerDialog = true },
                onShowOffClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val rank = QuestGenerator.rankForLevel(profile.level)
                    val shareText = "I'm Lv.${profile.level} (Rank $rank ${profile.characterClass}) \"${profile.equippedTitle}\" on SoloFit! " +
                        "${profile.todaySteps} steps today • ${profile.streakDays}d streak • STR ${profile.strength} / AGI ${profile.agility}!"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Show Off Hunter Card"))
                }
            )
        }

        // 2. Clean Daily Snapshot Row -> Jumps directly to Tasks, Health, or Life Goals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SnapshotTile(
                    icon = Icons.Default.Checklist,
                    label = "Tasks",
                    value = "$completedCount/${quests.size}",
                    accent = soloColors.cyan,
                    onClick = onGoToTasks,
                    modifier = Modifier.weight(1f).testTag("snapshot_tasks_tile")
                )
                SnapshotTile(
                    icon = Icons.Default.DirectionsWalk,
                    label = "Steps",
                    value = "${profile.todaySteps}",
                    accent = soloColors.emerald,
                    onClick = onGoToWorkouts,
                    modifier = Modifier.weight(1f).testTag("snapshot_health_tile")
                )
                SnapshotTile(
                    icon = Icons.Default.Psychology,
                    label = "Mind Streak",
                    value = "${topGoalStreak}d",
                    accent = soloColors.violet,
                    onClick = onGoToGoals,
                    modifier = Modifier.weight(1f).testTag("snapshot_goals_tile")
                )
            }
        }

        // 3. Gym Comeback Quick CTA
        item {
            SystemCard(glowColor = soloColors.violet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HEALTH & TRAINING",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "View Fitbit & Samsung Health rings, sync watch runs, or log a lift.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onGoToWorkouts,
                        modifier = Modifier.testTag("status_log_workout_cta"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = soloColors.violet,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Health", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 4. Hunter RPG Stats Window
        item {
            HunterStatsPanel(
                profile = profile,
                onAllocateStat = { stat ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAllocateStat(stat)
                }
            )
        }

        // 5. Free Coin Rewards / Hunter Titles Vault
        item {
            SystemCard(glowColor = soloColors.gold) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showTitleVault = !showTitleVault }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Hunter Title Vault",
                            tint = soloColors.gold
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "HUNTER TITLE VAULT (FREE)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Spend earned Coins only — never real money",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = if (showTitleVault) "HIDE" else "OPEN",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.gold
                    )
                }

                AnimatedVisibility(visible = showTitleVault) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val unlockedSet = profile.unlockedTitlesCsv
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .toSet()

                        QuestGenerator.freeTitles.forEach { titleItem ->
                            val isUnlocked = titleItem.title in unlockedSet
                            val isEquipped = profile.equippedTitle == titleItem.title
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SlateSurface)
                                    .border(
                                        1.dp,
                                        if (isEquipped) soloColors.gold else SystemBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = titleItem.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isEquipped) soloColors.gold else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${titleItem.subtitle} • Lv.${titleItem.minLevel}+",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                when {
                                    isEquipped -> {
                                        Text(
                                            text = "EQUIPPED",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = soloColors.gold
                                        )
                                    }
                                    isUnlocked -> {
                                        OutlinedButton(
                                            onClick = {
                                                onUnlockOrEquipTitle(titleItem.title, titleItem.coinCost, titleItem.minLevel)
                                            }
                                        ) {
                                            Text("Equip", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    else -> {
                                        FilledTonalButton(
                                            onClick = {
                                                onUnlockOrEquipTitle(titleItem.title, titleItem.coinCost, titleItem.minLevel)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (profile.level >= titleItem.minLevel) Icons.Default.MonetizationOn else Icons.Default.Lock,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = soloColors.gold
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("${titleItem.coinCost}", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        var draftName by remember(profile.hunterName) { mutableStateOf(profile.hunterName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Rename Hunter", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Hunter Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("hunter_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateHunterName(draftName)
                        showEditNameDialog = false
                    },
                    modifier = Modifier.testTag("save_hunter_name_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCustomizerDialog) {
        CharacterCustomizerDialog(
            profile = profile,
            onDismiss = {
                showCustomizerDialog = false
                onConsumedOpenStudio()
            },
            onUpdateName = onUpdateHunterName,
            onSaveStyle = onSaveCharacterStyle,
            onUnlockOrEquipWeapon = onUnlockOrEquipWeapon
        )
    }
}

@Composable
private fun SnapshotTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SlateSurface)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HunterHeroStatusCard(
    profile: HunterProfileEntity,
    onEditNameClick: () -> Unit,
    onCustomizeClick: () -> Unit,
    onShowOffClick: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val haptic = LocalHapticFeedback.current
    val rank = QuestGenerator.rankForLevel(profile.level)
    val requiredXp = QuestGenerator.xpRequiredForLevel(profile.level)
    val auraColor = resolveAuraColor(profile.auraKey)
    var powerBurst by remember { mutableStateOf(false) }

    val evolutionTier = evolutionStageName(profile.level)
    val nextMilestone = nextEvolutionHint(profile.level)
    val currentClassInfo = QuestGenerator.characterClasses.firstOrNull { it.key == profile.characterClass }

    SystemCard(glowColor = auraColor, highlighted = true) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    powerBurst = !powerBurst
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
        ) {
            val isNarrow = maxWidth < 340.dp
            val heroWidth = if (isNarrow) 128.dp else 152.dp
            val heroHeight = if (isNarrow) 196.dp else 224.dp

            Image(
                painter = painterResource(id = R.drawable.img_hunter_banner),
                contentDescription = "Dungeon Arena Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.50f),
                                ObsidianBg.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = heroHeight)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ObsidianBg.copy(alpha = 0.84f))
                                .border(1.dp, soloColors.emerald.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.free_forever_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = soloColors.emerald
                            )
                        }
                        RankBadge(rank = rank)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onEditNameClick)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.hunterName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onEditNameClick,
                            modifier = Modifier.size(36.dp).testTag("edit_hunter_name_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Rename Hunter",
                                tint = auraColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = "LV.${profile.level} • ${currentClassInfo?.name ?: profile.characterClass}",
                        style = MaterialTheme.typography.labelLarge,
                        color = auraColor
                    )
                    Text(
                        text = "\"${profile.equippedTitle}\"\n$evolutionTier",
                        style = MaterialTheme.typography.labelSmall,
                        color = soloColors.gold
                    )
                    Text(
                        text = nextMilestone,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimeHunterAvatar(
                    level = profile.level,
                    characterClass = profile.characterClass,
                    bodyType = profile.bodyType,
                    headgearKey = profile.headgearKey,
                    auraKey = profile.auraKey,
                    hairStyle = profile.hairStyle,
                    hairColorKey = profile.hairColorKey,
                    skinToneKey = profile.skinToneKey,
                    weaponKey = profile.weaponKey,
                    isPowerBurst = powerBurst,
                    modifier = Modifier
                        .width(heroWidth)
                        .height(heroHeight)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCustomizeClick,
                modifier = Modifier.weight(1f).testTag("customize_hunter_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = auraColor,
                    contentColor = ObsidianBg
                )
            ) {
                Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Hero Studio & Gear", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onEditNameClick,
                modifier = Modifier.testTag("rename_hunter_button")
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Name", style = MaterialTheme.typography.labelLarge)
            }
            IconButton(
                onClick = onShowOffClick,
                modifier = Modifier.testTag("show_off_hunter_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share Hunter Card", tint = auraColor)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        XpProgressBar(currentXp = profile.currentXp, requiredXp = requiredXp)
        Spacer(modifier = Modifier.height(12.dp))
        CurrencyAndStreakChips(
            coins = profile.coins,
            streakDays = profile.streakDays,
            weeklyXp = profile.weeklyXp
        )
    }
}

@Composable
private fun HunterStatsPanel(
    profile: HunterProfileEntity,
    onAllocateStat: (String) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val stats = listOf(
        Triple("STR", "Strength (Push/Pull)", profile.strength),
        Triple("AGI", "Agility (Cardio/Steps)", profile.agility),
        Triple("END", "Endurance (Legs/Core)", profile.endurance),
        Triple("VIT", "Vitality (Recovery)", profile.vitality),
        Triple("PER", "Focus (Consistency)", profile.perception)
    )

    SystemCard(glowColor = soloColors.violet) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Hunter Stats",
                    tint = soloColors.cyan
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "HUNTER ATTRIBUTES",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            if (profile.availableStatPoints > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(soloColors.cyan.copy(alpha = 0.2f))
                        .border(1.dp, soloColors.cyan, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${profile.availableStatPoints} PTS FREE",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.cyan
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        stats.forEach { (code, label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.labelLarge,
                    color = soloColors.cyan,
                    modifier = Modifier.width(42.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { (value / 50f).coerceIn(0.1f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = soloColors.violet,
                        trackColor = ObsidianBg
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (profile.availableStatPoints > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = { onAllocateStat(code) },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(soloColors.cyan.copy(alpha = 0.16f))
                            .testTag("allocate_stat_$code")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase $code",
                            tint = soloColors.cyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterHeroPickerCard(
    currentClass: String,
    onPickHero: (String, String) -> Unit,
    onOpenFullStudio: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var starterBodyType by remember { mutableStateOf("BOY") }

    SystemCard(glowColor = soloColors.violet, highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "[AWAKENING SELECTION]",
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.violet
                )
                Text(
                    text = "CHOOSE YOUR HUNTER CLASS",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Choose Male or Female and pick any Hunter to begin—you can switch classes once a month in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenFullStudio) {
                Text("Studio", color = soloColors.cyan)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuestGenerator.characterBodyTypes.forEach { bt ->
                val selected = starterBodyType == bt.key
                OutlinedButton(
                    onClick = { starterBodyType = bt.key },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) soloColors.cyan.copy(alpha = 0.16f) else Color.Transparent,
                        contentColor = if (selected) soloColors.cyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(bt.name, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuestGenerator.characterClasses.forEach { hero ->
                val isSelected = currentClass == hero.key
                val accent = resolveAuraColor(hero.defaultAura)
                Column(
                    modifier = Modifier
                        .width(196.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SlateSurface)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) accent else SystemBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onPickHero(hero.key, starterBodyType) }
                        .padding(12.dp)
                        .testTag("starter_hero_${hero.key}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnimeHunterAvatar(
                        level = 3,
                        characterClass = hero.key,
                        bodyType = starterBodyType,
                        auraKey = hero.defaultAura,
                        hairStyle = hero.defaultHairStyle,
                        hairColorKey = hero.defaultHairColor,
                        skinToneKey = "FAIR",
                        weaponKey = if (hero.key == "VALKYRIE" || hero.key == "PHANTOM") "DAGGERS" else "FISTS",
                        modifier = Modifier.width(88.dp).height(118.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = hero.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                    Text(
                        text = hero.bestFor,
                        style = MaterialTheme.typography.labelSmall,
                        color = soloColors.gold
                    )
                    Text(
                        text = hero.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4
                    )
                }
            }
        }
    }
}
