package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Widgets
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
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.example.R
import com.example.data.health.HealthConnectAvailability
import com.example.data.local.DailyQuestEntity
import com.example.data.local.HunterProfileEntity
import com.example.data.quest.QuestGenerator
import com.example.ui.components.AnimeHunterAvatar
import com.example.ui.components.CharacterCustomizerDialog
import com.example.ui.components.CurrencyAndStreakChips
import com.example.ui.components.HealthSetupGuideDialog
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
import com.example.widget.HunterCharacterWidgetProvider

import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Logout
import com.example.data.remote.CloudSyncUiState
import com.example.data.remote.HunterCloudProfile

@Composable
fun StatusScreen(
    uiState: SoloFitUiState,
    cloudSyncState: CloudSyncUiState<HunterCloudProfile?>,
    userEmail: String,
    requiredHealthPermissions: Set<String>,
    onSyncSteps: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onOpenHealthConnectStore: () -> Unit,
    onIncrementQuest: (DailyQuestEntity, Int) -> Unit,
    onRerollQuests: () -> Unit,
    onAllocateStat: (String) -> Unit,
    onUpdateHunterName: (String) -> Unit,
    onSaveCharacterStyle: (String, String, String, String, String) -> Unit,
    onSelectStarterHero: (String) -> Unit,
    onUnlockOrEquipWeapon: (String, Int, Int) -> Unit,
    onUnlockOrEquipTitle: (String, Int, Int) -> Unit,
    onGoToWorkouts: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val profile = uiState.profile
    val quests = uiState.todayQuests
    val completedCount = quests.count { it.isCompleted }
    val allQuestsCleared = quests.isNotEmpty() && completedCount == quests.size

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showCustomizerDialog by remember { mutableStateOf(false) }
    var showTitleVault by remember { mutableStateOf(false) }
    var showStepGuideDialog by remember { mutableStateOf(false) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.containsAll(requiredHealthPermissions)) {
            onSyncSteps()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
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

        // 1. Living Anime Hunter Stage Card (Customizable & Evolves with Level!)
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

        // 2. Fitbit & Samsung Health Live Step Tracker (Health Connect)
        item {
            StepTrackerHealthCard(
                uiState = uiState,
                onConnectClick = {
                    when (uiState.stepSyncState.availability) {
                        HealthConnectAvailability.AVAILABLE -> {
                            healthPermissionLauncher.launch(requiredHealthPermissions)
                        }
                        HealthConnectAvailability.UPDATE_REQUIRED,
                        HealthConnectAvailability.UNAVAILABLE -> {
                            onOpenHealthConnectStore()
                        }
                    }
                },
                onSyncNow = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSyncSteps()
                },
                onOpenSettings = onOpenHealthConnectSettings,
                onOpenGuide = { showStepGuideDialog = true }
            )
        }

        // 3. Daily Morning Quests Header + Bonus Banner
        item {
            SystemCard(
                glowColor = if (allQuestsCleared) soloColors.emerald else soloColors.cyan,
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
                            text = stringResource(R.string.daily_quests_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "3 random tasks assigned every morning • $completedCount/${quests.size} cleared",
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
                            contentDescription = "Generate fresh morning quests",
                            tint = soloColors.cyan
                        )
                    }
                }

                AnimatedVisibility(visible = allQuestsCleared) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(soloColors.emerald.copy(alpha = 0.16f))
                            .border(1.dp, soloColors.emerald.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "All quests cleared",
                            tint = soloColors.emerald
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "DAILY CLEAR BONUS CLAIMED!",
                                style = MaterialTheme.typography.labelLarge,
                                color = soloColors.emerald
                            )
                            Text(
                                text = "+100 Bonus XP • +50 Coins • +1 PER • Streak Extended",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 4. The 3 Daily Morning Quests
        items(quests, key = { it.id }) { quest ->
            DailyQuestCard(
                quest = quest,
                onStepProgress = { delta ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onIncrementQuest(quest, delta)
                },
                onCompleteNow = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onIncrementQuest(quest, quest.targetValue - quest.currentValue)
                }
            )
        }

        // 5. Gym Comeback Quick CTA
        item {
            SystemCard(glowColor = soloColors.violet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "READY TO HIT THE GYM?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Log a lift, run, or comeback circuit to evolve your Hunter.",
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
                        Text("Log", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 6. Hunter RPG Stats Window
        item {
            HunterStatsPanel(
                profile = profile,
                onAllocateStat = { stat ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAllocateStat(stat)
                }
            )
        }

        // 7. Free Coin Rewards / Hunter Titles Vault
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

        // 8. Cloud Save Account Card
        item {
            val isError = cloudSyncState is CloudSyncUiState.Error
            val statusColor = if (isError) soloColors.crimson else soloColors.cyan
            SystemCard(glowColor = statusColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (isError) Icons.Default.CloudOff else Icons.Default.CloudDone,
                            contentDescription = "Cloud Sync Status",
                            tint = statusColor
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when (cloudSyncState) {
                                    is CloudSyncUiState.Loading -> "CLOUD SYNC CONNECTING..."
                                    is CloudSyncUiState.Success -> "FIREBASE CLOUD SYNC ACTIVE"
                                    is CloudSyncUiState.Error -> "CLOUD SYNC OFFLINE"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = statusColor
                            )
                            Text(
                                text = userEmail.ifBlank { "Signed in with Google" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out", style = MaterialTheme.typography.labelLarge)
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
            onDismiss = { showCustomizerDialog = false },
            onSaveStyle = onSaveCharacterStyle,
            onUnlockOrEquipWeapon = onUnlockOrEquipWeapon
        )
    }

    if (showStepGuideDialog) {
        HealthSetupGuideDialog(
            availability = uiState.stepSyncState.availability,
            fitbitInstalled = uiState.stepSyncState.fitbitInstalled,
            samsungHealthInstalled = uiState.stepSyncState.samsungHealthInstalled,
            onOpenHealthConnectSettings = onOpenHealthConnectSettings,
            onOpenHealthConnectStore = onOpenHealthConnectStore,
            onSyncNow = {
                onSyncSteps()
                showStepGuideDialog = false
            },
            onDismiss = { showStepGuideDialog = false }
        )
    }
}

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

    SystemCard(glowColor = auraColor, highlighted = true) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    powerBurst = !powerBurst
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hunter_banner),
                contentDescription = "Dungeon Arena Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.25f),
                                ObsidianBg.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            // Free Forever Badge top-left
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ObsidianBg.copy(alpha = 0.84f))
                    .border(1.dp, soloColors.emerald.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.free_forever_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.emerald
                )
            }

            // Rank Badge top-right
            RankBadge(
                rank = rank,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            )

            // Live Evolving Animated Anime Character in Center-Right
            AnimeHunterAvatar(
                level = profile.level,
                characterClass = profile.characterClass,
                auraKey = profile.auraKey,
                hairStyle = profile.hairStyle,
                hairColorKey = profile.hairColorKey,
                skinToneKey = profile.skinToneKey,
                weaponKey = profile.weaponKey,
                isPowerBurst = powerBurst,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp, top = 16.dp)
                    .size(148.dp)
            )

            // Hunter Name + Level + Evolution Info bottom-left
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.58f)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.hunterName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onEditNameClick,
                        modifier = Modifier.size(30.dp).testTag("edit_hunter_name_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Hunter Name",
                            tint = auraColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "LV.${profile.level} • \"${profile.equippedTitle}\"",
                    style = MaterialTheme.typography.labelLarge,
                    color = auraColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = evolutionTier,
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.gold
                )
                Text(
                    text = nextMilestone,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                Text("Customize & Gear", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onShowOffClick,
                modifier = Modifier.testTag("show_off_hunter_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Flex", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        val context = LocalContext.current
        OutlinedButton(
            onClick = {
                HunterCharacterWidgetProvider.requestUpdate(context)
                val widgetManager = AppWidgetManager.getInstance(context)
                val provider = ComponentName(context, HunterCharacterWidgetProvider::class.java)
                if (widgetManager.isRequestPinAppWidgetSupported) {
                    widgetManager.requestPinAppWidget(provider, null, null)
                } else {
                    Toast.makeText(
                        context,
                        "Long-press your Home Screen -> Widgets -> SoloFit to add your Character Widget!",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("pin_character_widget_button")
        ) {
            Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(16.dp), tint = auraColor)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Character Widget to Home Screen", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(14.dp))
        XpProgressBar(currentXp = profile.currentXp, requiredXp = requiredXp)
        Spacer(modifier = Modifier.height(14.dp))
        CurrencyAndStreakChips(
            coins = profile.coins,
            streakDays = profile.streakDays,
            weeklyXp = profile.weeklyXp
        )
    }
}

@Composable
private fun StepTrackerHealthCard(
    uiState: SoloFitUiState,
    onConnectClick: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val syncState = uiState.stepSyncState
    val todaySteps = uiState.profile.todaySteps
    val weeklySteps = uiState.profile.weeklySteps
    val stepGoal = 8000
    val sourcesText = uiState.profile.stepSourcesCsv.ifBlank {
        when {
            syncState.fitbitInstalled && syncState.samsungHealthInstalled -> "Fitbit & Samsung Health detected"
            syncState.fitbitInstalled -> "Fitbit detected"
            syncState.samsungHealthInstalled -> "Samsung Health detected"
            else -> "Syncs Fitbit & Samsung Health via Health Connect"
        }
    }

    SystemCard(glowColor = soloColors.emerald, highlighted = syncState.hasPermission) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(soloColors.emerald.copy(alpha = 0.16f))
                        .border(1.dp, soloColors.emerald, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsWalk,
                        contentDescription = "Steps Tracker",
                        tint = soloColors.emerald
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "FITBIT & SAMSUNG HEALTH STEPS",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.emerald
                    )
                    Text(
                        text = sourcesText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (syncState.hasPermission) {
                IconButton(
                    onClick = onSyncNow,
                    modifier = Modifier.testTag("sync_steps_button")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = "Sync steps", tint = soloColors.cyan)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (syncState.hasPermission) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "$todaySteps",
                        style = MaterialTheme.typography.displayLarge,
                        color = soloColors.cyan
                    )
                    Text(
                        text = "STEPS TODAY (GOAL $stepGoal) • +15 XP / 1k steps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$weeklySteps",
                        style = MaterialTheme.typography.titleMedium,
                        color = soloColors.emerald
                    )
                    Text(
                        text = "7-DAY TOTAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (todaySteps.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = soloColors.emerald,
                trackColor = ObsidianBg
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Watch, contentDescription = null, tint = soloColors.cyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Enable Health Connect sync in Fitbit / Samsung Health",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "Health Connect Settings", tint = soloColors.cyan, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onOpenGuide,
                modifier = Modifier.fillMaxWidth().testTag("open_step_guide_button")
            ) {
                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = soloColors.cyan)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Android & Apple Setup Guide (Fitbit / Samsung)", style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Text(
                text = when (syncState.availability) {
                    HealthConnectAvailability.AVAILABLE ->
                        "Connect Health Connect so steps from Fitbit and Samsung Health automatically level up your Hunter and clear daily step quests!"
                    HealthConnectAvailability.UPDATE_REQUIRED ->
                        "Update Health Connect from Google Play to sync your Fitbit and Samsung Health steps."
                    HealthConnectAvailability.UNAVAILABLE ->
                        "Health Connect is required to import steps from Fitbit and Samsung Health on this device."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onConnectClick,
                    modifier = Modifier.weight(1f).testTag("connect_health_connect_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = soloColors.emerald,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text(
                        text = if (syncState.availability == HealthConnectAvailability.AVAILABLE) {
                            "Connect Fitbit / Samsung Health"
                        } else {
                            "Install / Update Health Connect"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Health Connect Settings", tint = soloColors.cyan)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenGuide,
                modifier = Modifier.fillMaxWidth().testTag("open_step_guide_button")
            ) {
                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = soloColors.cyan)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Android & Apple Setup Guide (Fitbit / Samsung)", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun DailyQuestCard(
    quest: DailyQuestEntity,
    onStepProgress: (Int) -> Unit,
    onCompleteNow: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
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
        glowColor = if (quest.isCompleted) soloColors.emerald else soloColors.cyan,
        highlighted = !quest.isCompleted
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = quest.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (quest.isCompleted) soloColors.emerald else soloColors.violet
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "+${quest.xpReward} XP • +${quest.coinReward} Coins • +${quest.statReward} ${quest.statType}",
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
                Text(
                    text = quest.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (quest.isCompleted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Quest completed",
                    tint = soloColors.emerald,
                    modifier = Modifier.size(28.dp)
                )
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
            if (!quest.isCompleted) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (quest.targetValue > 1) {
                        OutlinedButton(
                            onClick = { onStepProgress(stepDelta) },
                            modifier = Modifier.height(40.dp).testTag("quest_step_${quest.slotIndex}"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("+$stepDelta", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Button(
                        onClick = onCompleteNow,
                        modifier = Modifier.height(40.dp).testTag("quest_complete_${quest.slotIndex}"),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = soloColors.cyan,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Text(
                    text = "CLEARED",
                    style = MaterialTheme.typography.labelLarge,
                    color = soloColors.emerald
                )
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
    onPickHero: (String) -> Unit,
    onOpenFullStudio: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current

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
                    text = "CHOOSE YOUR ANIME HERO",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Tap any Hunter to start—your hero grows wings, armor & a crown as you level up!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenFullStudio) {
                Text("Studio", color = soloColors.cyan)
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
                        .width(126.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SlateSurface)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) accent else SystemBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onPickHero(hero.key) }
                        .padding(10.dp)
                        .testTag("starter_hero_${hero.key}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimeHunterAvatar(
                        level = 3,
                        characterClass = hero.key,
                        auraKey = hero.defaultAura,
                        hairStyle = hero.defaultHairStyle,
                        hairColorKey = hero.defaultHairColor,
                        skinToneKey = "FAIR",
                        weaponKey = if (hero.key == "VALKYRIE" || hero.key == "PHANTOM") "DAGGERS" else "FISTS",
                        modifier = Modifier.size(84.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hero.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                    Text(
                        text = hero.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }
    }
}
