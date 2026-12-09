package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.health.HealthConnectAvailability
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder

@Composable
fun HealthSetupGuideDialog(
    availability: HealthConnectAvailability,
    fitbitInstalled: Boolean,
    samsungHealthInstalled: Boolean,
    onOpenHealthConnectSettings: () -> Unit,
    onOpenHealthConnectStore: () -> Unit,
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Watch,
                    contentDescription = null,
                    tint = soloColors.emerald,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "FITBIT & SAMSUNG GUIDE",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = SlateSurface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Android, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Android", style = MaterialTheme.typography.labelLarge)
                            }
                        },
                        modifier = Modifier.testTag("guide_tab_android")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PhoneIphone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Apple / iOS", style = MaterialTheme.typography.labelLarge)
                            }
                        },
                        modifier = Modifier.testTag("guide_tab_apple")
                    )
                }

                if (selectedTab == 0) {
                    AndroidConnectionGuideContent(
                        availability = availability,
                        fitbitInstalled = fitbitInstalled,
                        samsungHealthInstalled = samsungHealthInstalled,
                        onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                        onOpenHealthConnectStore = onOpenHealthConnectStore,
                        onSyncNow = onSyncNow
                    )
                } else {
                    AppleConnectionGuideContent()
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = soloColors.cyan,
                    contentColor = ObsidianBg
                )
            ) {
                Text("Got It", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            if (selectedTab == 0) {
                TextButton(onClick = onOpenHealthConnectSettings) {
                    Text("Health Settings", color = soloColors.emerald)
                }
            }
        }
    )
}

@Composable
private fun AndroidConnectionGuideContent(
    availability: HealthConnectAvailability,
    fitbitInstalled: Boolean,
    samsungHealthInstalled: Boolean,
    onOpenHealthConnectSettings: () -> Unit,
    onOpenHealthConnectStore: () -> Unit,
    onSyncNow: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Detection status banner
        GuideSectionCard(
            title = "DEVICE CHECK",
            accent = soloColors.cyan
        ) {
            StatusCheckRow(
                label = "Health Connect",
                ok = availability == HealthConnectAvailability.AVAILABLE,
                detail = when (availability) {
                    HealthConnectAvailability.AVAILABLE -> "Ready on this Android device"
                    HealthConnectAvailability.UPDATE_REQUIRED -> "Update needed from Google Play"
                    HealthConnectAvailability.UNAVAILABLE -> "Install from Google Play (Android 8–13)"
                }
            )
            StatusCheckRow(
                label = "Fitbit App",
                ok = fitbitInstalled,
                detail = if (fitbitInstalled) "Installed" else "Not detected (install from Play Store if you use Fitbit)"
            )
            StatusCheckRow(
                label = "Samsung Health",
                ok = samsungHealthInstalled,
                detail = if (samsungHealthInstalled) "Installed" else "Not detected (install from Play Store / Galaxy Store)"
            )
        }

        // Fitbit Android Steps
        GuideSectionCard(
            title = "1. CONNECT FITBIT (ANDROID)",
            accent = soloColors.emerald
        ) {
            GuideStepItem(1, "Open the Fitbit app on your Android phone and tap your Profile icon (top-left).")
            GuideStepItem(2, "Go to Fitbit Settings -> Health Connect (or Manage data / Connected apps).")
            GuideStepItem(3, "Tap Set up / Sync with Health Connect and turn ON \"Allow all\" (especially Steps write access).")
            GuideStepItem(4, "Return to SoloFit, tap Connect / Sync Steps, and allow SoloFit to Read Steps.")
        }

        // Samsung Health Android Steps
        GuideSectionCard(
            title = "2. CONNECT SAMSUNG HEALTH (ANDROID)",
            accent = soloColors.violet
        ) {
            GuideStepItem(1, "Open Samsung Health and tap the 3-dot menu (⋮) -> Settings.")
            GuideStepItem(2, "Scroll down and tap Health Connect.")
            GuideStepItem(3, "Select App permissions -> Samsung Health and toggle ON \"Allow all\" (Write Steps).")
            GuideStepItem(4, "Return to SoloFit and tap Sync Steps so your Galaxy Watch / phone steps convert to XP & Coins!")
        }

        // Troubleshooting
        GuideSectionCard(
            title = "TROUBLESHOOTING 0 STEPS",
            accent = soloColors.gold
        ) {
            Text(
                text = "• Open Fitbit or Samsung Health first so your watch finishes syncing today's steps.\n" +
                    "• In Health Connect Settings -> App permissions: verify Fitbit / Samsung Health has WRITE Steps ON, and SoloFit has READ Steps ON.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Quick Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (availability == HealthConnectAvailability.AVAILABLE) {
                Button(
                    onClick = onOpenHealthConnectSettings,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = soloColors.emerald,
                        contentColor = ObsidianBg
                    )
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Health Settings", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onSyncNow,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sync Now", style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Button(
                    onClick = onOpenHealthConnectStore,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = soloColors.emerald,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text("Install / Update Health Connect", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AppleConnectionGuideContent() {
    val soloColors = LocalSoloFitColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Important platform note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(soloColors.cyan.copy(alpha = 0.12f))
                .border(1.dp, soloColors.cyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = soloColors.cyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "SoloFit runs on Android using Health Connect. Apple Health (HealthKit) stays locked inside iPhone, so here is how iPhone / Apple Watch & Fitbit / Samsung users connect:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        GuideSectionCard(
            title = "FITBIT ON IPHONE -> SOLOFIT",
            accent = soloColors.emerald
        ) {
            GuideStepItem(1, "Keep wearing your Fitbit paired to your iPhone (or switch it to Android). Your Fitbit app uploads steps to your Fitbit cloud account.")
            GuideStepItem(2, "On iPhone, you can also link Fitbit <-> Apple Health if you want steps visible there, or just use Fitbit's account directly.")
            GuideStepItem(3, "Sign into the same Fitbit account inside the Fitbit app on your Android phone, turn ON Health Connect sync, and SoloFit reads your steps automatically.")
        }

        GuideSectionCard(
            title = "SAMSUNG HEALTH ON IPHONE -> SOLOFIT",
            accent = soloColors.violet
        ) {
            GuideStepItem(1, "Open Samsung Health on iPhone -> tap Settings -> make sure Samsung Cloud Sync is ON (signed into your Samsung Account).")
            GuideStepItem(2, "If using Apple Health on iPhone, connect Samsung Health to Apple Health in iOS Settings -> Health -> Data Access.")
            GuideStepItem(3, "Sign into that Samsung Account in Samsung Health on your Android phone and enable Health Connect -> SoloFit pulls your synced steps.")
        }

        GuideSectionCard(
            title = "APPLE WATCH / IPHONE WIFE OR FRIEND DUEL",
            accent = soloColors.gold
        ) {
            GuideStepItem(1, "Note: Apple Watch cannot pair directly to Android or write straight to Android Health Connect.")
            GuideStepItem(2, "To compete with a wife or friend on iPhone / Apple Watch, open SoloFit's Rivals tab and tap + Add Rival -> Quick Add.")
            GuideStepItem(3, "Enter their daily workouts, steps-earned XP, and streak to battle side-by-side in the animated 1v1 Anime Boss Duel!")
        }
    }
}

@Composable
private fun GuideSectionCard(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateSurface)
            .border(1.dp, SystemBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
        content()
    }
}

@Composable
private fun StatusCheckRow(
    label: String,
    ok: Boolean,
    detail: String
) {
    val soloColors = LocalSoloFitColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (ok) soloColors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GuideStepItem(number: Int, text: String) {
    val soloColors = LocalSoloFitColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(soloColors.cyan.copy(alpha = 0.18f))
                .border(1.dp, soloColors.cyan, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$number",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = soloColors.cyan
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
