package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import com.example.BuildConfig
import com.example.data.health.HealthConnectAvailability
import com.example.data.quest.QuestGenerator
import com.example.data.remote.CloudSyncUiState
import com.example.data.remote.HunterCloudProfile
import com.example.ui.components.ChangeClassDialog
import com.example.ui.components.HealthSetupGuideDialog
import com.example.ui.components.SystemCard
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.viewmodel.SoloFitUiState
import com.example.widget.HunterCharacterWidgetProvider

@Composable
fun SettingsScreen(
    uiState: SoloFitUiState,
    cloudSyncState: CloudSyncUiState<HunterCloudProfile?>,
    userEmail: String,
    mySyncCode: String,
    requiredHealthPermissions: Set<String>,
    onBack: () -> Unit,
    onUpdateHunterName: (String) -> Unit,
    onOpenHeroStudio: () -> Unit,
    onChangeClass: (String) -> Unit,
    onSyncHealthNow: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onOpenHealthConnectStore: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSaveUpdateUrl: (String) -> Unit,
    onCopyCodeFeedback: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val soloColors = LocalSoloFitColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val profile = uiState.profile
    val syncState = uiState.stepSyncState

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showChangeClassDialog by remember { mutableStateOf(false) }
    var showStepGuideDialog by remember { mutableStateOf(false) }
    var showEditUpdateUrlDialog by remember { mutableStateOf(false) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.isNotEmpty()) {
            onSyncHealthNow()
        }
    }

    var hasPostNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostNotifPermission = granted
        if (granted) onToggleNotifications(true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = soloColors.cyan)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text("SETTINGS & CONNECTIONS", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Profile, Friend Code, Fitbit / Samsung Health, Alerts & Updates",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1. My Friend Code (Moved cleanly out of Rivals tab!)
        item {
            SystemCard(glowColor = soloColors.cyan, highlighted = true) {
                Text("MY FRIEND CODE", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBg)
                        .border(1.dp, soloColors.cyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = mySyncCode.ifBlank { "GENERATING..." },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp
                        ),
                        color = Color.White,
                        modifier = Modifier.testTag("settings_friend_code")
                    )
                    Row {
                        IconButton(
                            onClick = {
                                if (mySyncCode.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(mySyncCode))
                                    onCopyCodeFeedback()
                                }
                            },
                            modifier = Modifier.testTag("settings_copy_code_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Friend Code", tint = soloColors.cyan)
                        }
                        IconButton(
                            onClick = {
                                if (mySyncCode.isNotBlank()) {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Add me on SoloFit! My Lv.${profile.level} Friend Code is: $mySyncCode"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Friend Code"))
                                }
                            },
                            modifier = Modifier.testTag("settings_share_code_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share Friend Code", tint = soloColors.cyan)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Give this short code to friends so they can add you from Rivals -> Add Friend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Profile & Hero Management
        item {
            val canSwitchClass = QuestGenerator.canChangeClass(profile.lastClassChangeAtMs)
            val switchStatus = QuestGenerator.classChangeRemainingText(profile.lastClassChangeAtMs)
            SystemCard(glowColor = soloColors.violet) {
                Text("PROFILE & HERO", style = MaterialTheme.typography.labelLarge, color = soloColors.violet)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showEditNameDialog = true },
                        modifier = Modifier.weight(1f).testTag("settings_rename_hunter_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rename", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onOpenHeroStudio,
                        modifier = Modifier.weight(1f).testTag("settings_open_studio_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = soloColors.violet, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hero Studio", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showChangeClassDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("change_class_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (canSwitchClass) soloColors.cyan else soloColors.gold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canSwitchClass) "Change Class (1/month available)" else "Change Class • $switchStatus",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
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
                                "Long-press Home Screen -> Widgets -> SoloFit to add Character Widget!",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("pin_character_widget_button")
                ) {
                    Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(16.dp), tint = soloColors.cyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pin Home Screen Hero Widget", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 3. Fitbit, Samsung Health & Galaxy Watch Auto-Sync
        item {
            SystemCard(glowColor = soloColors.emerald, highlighted = syncState.hasPermission) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Watch, contentDescription = null, tint = soloColors.emerald)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("FITBIT & SAMSUNG HEALTH SYNC", style = MaterialTheme.typography.labelLarge, color = soloColors.emerald)
                        Text(
                            text = "One-tap sync via Health Connect — Samsung Watch runs & Fitbit steps import automatically without logging twice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            when (syncState.availability) {
                                HealthConnectAvailability.AVAILABLE -> {
                                    if (syncState.hasPermission && syncState.hasWorkoutPermission) {
                                        onSyncHealthNow()
                                    } else {
                                        healthPermissionLauncher.launch(requiredHealthPermissions)
                                    }
                                }
                                else -> onOpenHealthConnectStore()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("settings_connect_health_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = soloColors.emerald, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                syncState.availability != HealthConnectAvailability.AVAILABLE -> "Install Health Connect"
                                syncState.hasPermission -> "Sync Watch & Health Now"
                                else -> "Connect Fitbit / Samsung"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    IconButton(onClick = onOpenHealthConnectSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Open Health Connect Settings", tint = soloColors.cyan)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Sync Watch Runs on Open", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Imports new Samsung Health / Fitbit workouts & steps automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = uiState.autoHealthSync, onCheckedChange = onToggleAutoSync)
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showStepGuideDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("open_step_guide_button")
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = soloColors.cyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fitbit / Samsung Watch Setup Guide", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 4. System & Social Emote Notifications
        item {
            SystemCard(glowColor = soloColors.gold) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = soloColors.gold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("SOCIAL & SYNC NOTIFICATIONS", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                            Text(
                                text = "Notify when a rival emotes the lead or watch runs auto-sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = uiState.notificationsEnabled, onCheckedChange = onToggleNotifications)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotifPermission) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Notification Permission", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 5. Easy App Updates (Zero-permission Release Link Check — Play Creator Program Compliant)
        item {
            SystemCard(glowColor = soloColors.cyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = soloColors.cyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("APP UPDATES", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                        Text(
                            text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Check your shared release page directly in the browser to grab the latest APK without searching for links.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uiState.customUpdateUrl))
                                context.startActivity(intent)
                            }.onFailure {
                                Toast.makeText(context, "Invalid update URL — edit the release link below.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("check_app_updates_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = soloColors.cyan, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check for Updates", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { showEditUpdateUrlDialog = true },
                        modifier = Modifier.testTag("edit_update_url_button")
                    ) {
                        Text("Set URL", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // 6. Firebase Cloud Sync & Google Account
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
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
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
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showChangeClassDialog) {
        ChangeClassDialog(
            profile = profile,
            onDismiss = { showChangeClassDialog = false },
            onConfirmClassChange = { newClassKey ->
                onChangeClass(newClassKey)
                showChangeClassDialog = false
            }
        )
    }

    if (showStepGuideDialog) {
        HealthSetupGuideDialog(
            availability = syncState.availability,
            fitbitInstalled = syncState.fitbitInstalled,
            samsungHealthInstalled = syncState.samsungHealthInstalled,
            onOpenHealthConnectSettings = onOpenHealthConnectSettings,
            onOpenHealthConnectStore = onOpenHealthConnectStore,
            onSyncNow = {
                onSyncHealthNow()
                showStepGuideDialog = false
            },
            onDismiss = { showStepGuideDialog = false }
        )
    }

    if (showEditUpdateUrlDialog) {
        var draftUrl by remember(uiState.customUpdateUrl) { mutableStateOf(uiState.customUpdateUrl) }
        AlertDialog(
            onDismissRequest = { showEditUpdateUrlDialog = false },
            title = { Text("Release / APK Update URL", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter your GitHub Releases or Google Drive APK link so anyone using the app can tap \"Check for Updates\" to download newer versions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        label = { Text("HTTPS Update URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_update_url_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveUpdateUrl(draftUrl)
                        showEditUpdateUrlDialog = false
                    },
                    modifier = Modifier.testTag("save_custom_update_url_btn")
                ) {
                    Text("Save Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditUpdateUrlDialog = false }) { Text("Cancel") }
            }
        )
    }
}
