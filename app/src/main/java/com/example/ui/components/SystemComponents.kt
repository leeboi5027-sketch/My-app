package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.repository.LevelUpResult
import com.example.ui.theme.CardSurface
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder

@Composable
fun SystemCard(
    modifier: Modifier = Modifier,
    glowColor: Color = LocalSoloFitColors.current.cyan,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = if (highlighted) {
            listOf(glowColor.copy(alpha = 0.85f), LocalSoloFitColors.current.violet.copy(alpha = 0.7f))
        } else {
            listOf(SystemBorder, SystemBorder.copy(alpha = 0.5f))
        }
    )
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(width = if (highlighted) 1.5.dp else 1.dp, brush = borderBrush, shape = MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun RankBadge(rank: String, modifier: Modifier = Modifier) {
    val soloColors = LocalSoloFitColors.current
    val badgeColor = when (rank.uppercase()) {
        "NATIONAL", "S" -> soloColors.gold
        "A" -> soloColors.crimson
        "B" -> soloColors.violet
        "C" -> soloColors.cyan
        "D" -> soloColors.emerald
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(badgeColor.copy(alpha = 0.16f))
            .border(1.dp, badgeColor.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "RANK ${rank.uppercase()}",
            style = MaterialTheme.typography.labelLarge,
            color = badgeColor
        )
    }
}

@Composable
fun XpProgressBar(
    currentXp: Int,
    requiredXp: Int,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    val targetFraction = if (requiredXp > 0) (currentXp.toFloat() / requiredXp.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = 220f),
        label = "xp_bar"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EXPERIENCE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$currentXp / $requiredXp XP",
                style = MaterialTheme.typography.labelLarge,
                color = soloColors.cyan
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(ObsidianBg)
                .border(1.dp, SystemBorder, RoundedCornerShape(999.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(soloColors.cyan, soloColors.violet)
                        )
                    )
            )
        }
    }
}

@Composable
fun CurrencyAndStreakChips(
    coins: Int,
    streakDays: Int,
    weeklyXp: Int
) {
    val soloColors = LocalSoloFitColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatPill(
            icon = Icons.Default.MonetizationOn,
            value = "$coins",
            label = "COINS",
            tint = soloColors.gold,
            modifier = Modifier.weight(1f)
        )
        StatPill(
            icon = Icons.Default.LocalFireDepartment,
            value = "${streakDays}d",
            label = "STREAK",
            tint = soloColors.crimson,
            modifier = Modifier.weight(1f)
        )
        StatPill(
            icon = Icons.Default.Bolt,
            value = "$weeklyXp",
            label = "WK XP",
            tint = soloColors.cyan,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SlateSurface)
            .border(1.dp, SystemBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LevelUpSystemDialog(
    levelUp: LevelUpResult,
    onDismiss: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(
                2.dp,
                Brush.linearGradient(listOf(soloColors.cyan, soloColors.violet))
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(soloColors.cyan.copy(alpha = 0.15f))
                        .border(1.5.dp, soloColors.cyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Level Up",
                        tint = soloColors.cyan,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "[SYSTEM NOTIFICATION]",
                    style = MaterialTheme.typography.labelLarge,
                    color = soloColors.cyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "LEVEL UP!",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "You reached Level ${levelUp.newLevel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                RankBadge(rank = levelUp.newRank)
                Spacer(modifier = Modifier.height(16.dp))
                SystemCard(glowColor = soloColors.violet, highlighted = true) {
                    Text(
                        text = "REWARDS ACQUIRED",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.violet
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• +${levelUp.statPointsGained} Free Stat Points to Allocate",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• +${levelUp.bonusCoins} Hunter Coins",
                        style = MaterialTheme.typography.bodyMedium,
                        color = soloColors.gold
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("level_up_accept_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = soloColors.cyan,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text("ACCEPT POWER", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
