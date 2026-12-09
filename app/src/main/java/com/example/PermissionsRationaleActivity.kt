package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.SystemCard
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SoloFitTheme

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SoloFitTheme {
                val soloColors = LocalSoloFitColors.current
                Scaffold(containerColor = ObsidianBg) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(innerPadding)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        SystemCard(glowColor = soloColors.cyan, highlighted = true) {
                            Text(
                                text = "[SYSTEM DATA PRIVACY]",
                                style = MaterialTheme.typography.labelLarge,
                                color = soloColors.cyan
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Step Sync via Health Connect",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "SoloFit requests read-only access to your daily step count via Android Health Connect so steps recorded by Fitbit, Samsung Health, or your phone automatically count toward your Morning Daily Quests, Hunter XP, and weekly duels.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "• Read-only: SoloFit never modifies or deletes your Fitbit or Samsung Health data.\n• Private: Step counts stay on your device for your Hunter stats and quests.\n• Optional: You can revoke permission anytime in Health Connect settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = { finish() },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = soloColors.cyan,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Text("CLOSE", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
