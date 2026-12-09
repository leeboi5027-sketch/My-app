package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HunterProfileEntity
import com.example.data.quest.QuestGenerator
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.HunterGold
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.QuestEmerald
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder
import com.example.ui.theme.SystemCyan
import com.example.viewmodel.FloatingRewardEvent
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun resolveAuraColor(auraKey: String): Color {
    return when (auraKey.uppercase()) {
        "VIOLET" -> ShadowViolet
        "CRIMSON" -> BossCrimson
        "GOLD" -> HunterGold
        "EMERALD" -> QuestEmerald
        else -> SystemCyan
    }
}

fun resolveHairColor(hairColorKey: String): Color {
    return when (hairColorKey.uppercase()) {
        "SILVER" -> Color(0xFFD8E4F8)
        "CRIMSON" -> Color(0xFFD93848)
        "VIOLET" -> Color(0xFF7B4DFF)
        "GOLD" -> Color(0xFFF5C443)
        "EMERALD" -> Color(0xFF1BD49F)
        else -> Color(0xFF13182A)
    }
}

fun resolveSkinTone(skinToneKey: String): Color {
    return when (skinToneKey.uppercase()) {
        "PORCELAIN" -> Color(0xFFF6DFD2)
        "OLIVE" -> Color(0xFFD7A57E)
        "BRONZE" -> Color(0xFFA86F48)
        "DEEP" -> Color(0xFF6B422B)
        else -> Color(0xFFEBD0BC)
    }
}

fun evolutionStageName(level: Int): String {
    return when {
        level >= 10 -> "Stage V: Sovereign"
        level >= 8 -> "Stage IV: Ascendant"
        level >= 5 -> "Stage III: Vanguard"
        level >= 3 -> "Stage II: Awakened"
        else -> "Stage I: Initiate"
    }
}

fun nextEvolutionHint(level: Int): String {
    return when {
        level < 3 -> "Lv.3 unlocks Glowing Eyes & Rune Halo"
        level < 5 -> "Lv.5 unlocks Armored Pauldrons & Chest Core"
        level < 8 -> "Lv.8 unlocks Blazing Energy Wings"
        level < 10 -> "Lv.10 unlocks Sovereign Golden Crown"
        else -> "Max Anime Sovereign Evolution Reached!"
    }
}

@Composable
fun AnimatedSystemBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "system_backdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mana_drift"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gate_pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = ObsidianBg)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SystemCyan.copy(alpha = 0.08f * pulse), Color.Transparent),
                center = Offset(size.width * 0.2f, size.height * 0.15f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.2f, size.height * 0.15f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ShadowViolet.copy(alpha = 0.09f * pulse), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.72f),
                radius = size.width * 0.7f
            ),
            radius = size.width * 0.7f,
            center = Offset(size.width * 0.85f, size.height * 0.72f)
        )

        val particleCount = 20
        for (i in 0 until particleCount) {
            val seedX = ((i * 137) % 100) / 100f
            val baseY = ((i * 73) % 100) / 100f
            val y = ((baseY - drift + 1f) % 1f) * size.height
            val x = seedX * size.width + sin((drift * 2f * PI + i).toDouble()).toFloat() * 14f
            val color = if (i % 3 == 0) ShadowViolet else SystemCyan
            val r = (2.5f + (i % 4) * 1.4f)
            drawCircle(
                color = color.copy(alpha = 0.24f * pulse),
                radius = r,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun FloatingAnimeRewardOverlay(
    event: FloatingRewardEvent?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(event?.id) {
        if (event != null) {
            delay(2000L)
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = event != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            val accent = resolveAuraColor(event?.accentColorKey ?: "CYAN")
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(ObsidianBg.copy(alpha = 0.94f))
                    .border(1.5.dp, accent, RoundedCornerShape(999.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = event?.text.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
        }
    }
}

@Composable
fun AnimeHunterAvatar(
    level: Int,
    characterClass: String,
    auraKey: String,
    hairStyle: String,
    weaponKey: String,
    modifier: Modifier = Modifier,
    hairColorKey: String = "MIDNIGHT",
    skinToneKey: String = "FAIR",
    isPowerBurst: Boolean = false,
    faceLeft: Boolean = false
) {
    val auraColor = resolveAuraColor(auraKey)
    val hairColor = resolveHairColor(hairColorKey)
    val skinColor = resolveSkinTone(skinToneKey)
    val transition = rememberInfiniteTransition(label = "hunter_avatar")
    val breath by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )
    val burstScale by animateFloatAsState(
        targetValue = if (isPowerBurst) 1.13f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 350f),
        label = "burst"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f + 4f
        val scale = (minOf(w, h) / 140f) * burstScale
        val bobY = breath * 3.2f * scale
        val dir = if (faceLeft) -1f else 1f

        // 1. Evolution Tier Aura & Wings (grows visibly with your Level!)
        // Stage I (Lv 1+): Base Aura Pool + subtle rising flames
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraColor.copy(alpha = if (isPowerBurst) 0.56f else 0.30f), Color.Transparent),
                center = Offset(cx, cy + 6f * scale),
                radius = 62f * scale
            ),
            radius = 62f * scale,
            center = Offset(cx, cy + 6f * scale)
        )

        // Stage II (Lv 3+): Rotating System Halo / Rune Ring + Floating Mana Orbs
        if (level >= 3 || isPowerBurst) {
            rotate(degrees = orbitAngle, pivot = Offset(cx, cy + 6f * scale)) {
                drawCircle(
                    color = auraColor.copy(alpha = 0.50f),
                    radius = 49f * scale,
                    center = Offset(cx, cy + 6f * scale),
                    style = Stroke(width = 2f * scale)
                )
                for (k in 0 until 4) {
                    val ang = (k * 90.0) * PI / 180.0
                    val rx = cx + cos(ang).toFloat() * 49f * scale
                    val ry = cy + 6f * scale + sin(ang).toFloat() * 49f * scale
                    drawCircle(color = auraColor, radius = 3.2f * scale, center = Offset(rx, ry))
                }
            }
        }

        // Stage IV (Lv 8+): Blazing Anime Energy Wings
        if (level >= 8) {
            val wingSpan = (45f + (level.coerceAtMost(20) - 8) * 1.4f) * scale
            for (side in listOf(-1f, 1f)) {
                val wingPath = Path().apply {
                    moveTo(cx + side * 11f * scale, cy + 2f * scale + bobY)
                    lineTo(cx + side * wingSpan, cy - 28f * scale + bobY)
                    lineTo(cx + side * (wingSpan * 0.85f), cy + 5f * scale + bobY)
                    lineTo(cx + side * (wingSpan * 0.65f), cy + 22f * scale + bobY)
                    close()
                }
                drawPath(
                    path = wingPath,
                    brush = Brush.linearGradient(
                        colors = listOf(auraColor.copy(alpha = 0.72f), ShadowViolet.copy(alpha = 0.18f))
                    )
                )
                if (level >= 10) {
                    drawPath(wingPath, color = HunterGold.copy(alpha = 0.55f), style = Stroke(width = 1.4f * scale))
                }
            }
        }

        // 2. Class Outfit & Silhouette
        val armorDark = when (characterClass) {
            "RONIN" -> Color(0xFF13222B)
            "PHANTOM" -> Color(0xFF1A132B)
            "BERSERKER" -> Color(0xFF231820)
            else -> Color(0xFF141B2D)
        }
        val armorHighlight = auraColor.copy(alpha = 0.85f)

        val shoulderWidth = when (characterClass) {
            "BERSERKER" -> 27f * scale
            "VALKYRIE" -> 18f * scale
            "PHANTOM" -> 21f * scale
            else -> 22f * scale
        }

        // Flowing Cloak / Coat / Scarf
        when (characterClass) {
            "MONARCH", "VALKYRIE", "PHANTOM" -> {
                val cloakPath = Path().apply {
                    moveTo(cx - shoulderWidth * 0.95f, cy - 5f * scale + bobY)
                    lineTo(cx + shoulderWidth * 0.95f, cy - 5f * scale + bobY)
                    lineTo(cx + shoulderWidth * 1.38f, cy + 45f * scale + bobY)
                    lineTo(cx - shoulderWidth * 1.38f, cy + 45f * scale + bobY)
                    close()
                }
                drawPath(cloakPath, color = Color(0xFF0C101C))
                drawPath(cloakPath, color = auraColor.copy(alpha = 0.45f), style = Stroke(width = 1.5f * scale))
            }
            "RONIN" -> {
                // Trailing Neon Ronin Scarf
                val scarf = Path().apply {
                    moveTo(cx - dir * 6f * scale, cy - 8f * scale + bobY)
                    lineTo(cx - dir * (34f + breath * 4f) * scale, cy - 2f * scale + bobY)
                    lineTo(cx - dir * (28f + breath * 3f) * scale, cy + 12f * scale + bobY)
                    lineTo(cx - dir * 4f * scale, cy - 1f * scale + bobY)
                    close()
                }
                drawPath(scarf, color = auraColor.copy(alpha = 0.85f))
            }
        }

        // Torso & Neck
        drawRect(
            color = skinColor.copy(alpha = 0.9f),
            topLeft = Offset(cx - 4.5f * scale, cy - 12f * scale + bobY),
            size = Size(9f * scale, 8f * scale)
        )
        drawRoundRect(
            color = armorDark,
            topLeft = Offset(cx - shoulderWidth * 0.78f, cy - 6f * scale + bobY),
            size = Size(shoulderWidth * 1.56f, 38f * scale),
            cornerRadius = CornerRadius(8f * scale, 8f * scale)
        )

        // Upturned Monarch / Phantom High Collar
        if (characterClass == "MONARCH" || characterClass == "PHANTOM" || characterClass == "RONIN") {
            val collarPath = Path().apply {
                moveTo(cx - 12f * scale, cy - 5f * scale + bobY)
                lineTo(cx - 16f * scale, cy - 14f * scale + bobY)
                lineTo(cx - 7f * scale, cy - 9f * scale + bobY)
                lineTo(cx + 7f * scale, cy - 9f * scale + bobY)
                lineTo(cx + 16f * scale, cy - 14f * scale + bobY)
                lineTo(cx + 12f * scale, cy - 5f * scale + bobY)
                close()
            }
            drawPath(collarPath, color = armorDark)
            drawPath(collarPath, color = armorHighlight, style = Stroke(1.3f * scale))
        }

        // Chest Trim & Stage III (Lv 5+) Chest Core
        drawLine(
            color = armorHighlight,
            start = Offset(cx, cy - 2f * scale + bobY),
            end = Offset(cx, cy + 25f * scale + bobY),
            strokeWidth = 2.4f * scale,
            cap = StrokeCap.Round
        )
        if (level >= 5) {
            drawCircle(
                color = auraColor,
                radius = 4.6f * scale,
                center = Offset(cx, cy + 8f * scale + bobY)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.8f),
                radius = 2f * scale,
                center = Offset(cx, cy + 8f * scale + bobY)
            )
        }

        // Armored Shoulder Pauldrons (Berserker or Stage III Lv 5+)
        if (characterClass == "BERSERKER" || level >= 5) {
            drawCircle(color = armorDark, radius = 9.2f * scale, center = Offset(cx - shoulderWidth * 0.85f, cy - 2f * scale + bobY))
            drawCircle(color = armorHighlight, radius = 9.2f * scale, center = Offset(cx - shoulderWidth * 0.85f, cy - 2f * scale + bobY), style = Stroke(1.8f * scale))
            drawCircle(color = armorDark, radius = 9.2f * scale, center = Offset(cx + shoulderWidth * 0.85f, cy - 2f * scale + bobY))
            drawCircle(color = armorHighlight, radius = 9.2f * scale, center = Offset(cx + shoulderWidth * 0.85f, cy - 2f * scale + bobY), style = Stroke(1.8f * scale))
        }

        // 3. Tapered Anime Head & Face
        val headY = cy - 23f * scale + bobY
        val facePath = Path().apply {
            moveTo(cx - 13.5f * scale, headY - 6f * scale)
            lineTo(cx + 13.5f * scale, headY - 6f * scale)
            lineTo(cx + 11.5f * scale, headY + 6f * scale)
            lineTo(cx, headY + 14.5f * scale) // pointed anime chin
            lineTo(cx - 11.5f * scale, headY + 6f * scale)
            close()
        }
        drawCircle(color = skinColor, radius = 13.5f * scale, center = Offset(cx, headY - 3f * scale))
        drawPath(facePath, color = skinColor)

        // Phantom Hood Backdrop
        if (characterClass == "PHANTOM") {
            drawArc(
                color = Color(0xFF0C101C),
                startAngle = 155f,
                sweepAngle = 230f,
                useCenter = false,
                topLeft = Offset(cx - 19f * scale, headY - 21f * scale),
                size = Size(38f * scale, 36f * scale),
                style = Stroke(width = 6f * scale, cap = StrokeCap.Round)
            )
        }

        // 4. Expressive Anime Hair Style & Color
        when (hairStyle.uppercase()) {
            "TWINTAILS" -> {
                for (side in listOf(-1f, 1f)) {
                    val tail = Path().apply {
                        moveTo(cx + side * 12f * scale, headY - 5f * scale)
                        lineTo(cx + side * 25f * scale, headY + 20f * scale)
                        lineTo(cx + side * 13f * scale, headY + 15f * scale)
                        close()
                    }
                    drawPath(tail, color = hairColor)
                    drawPath(tail, color = auraColor.copy(alpha = 0.45f), style = Stroke(1.2f * scale))
                }
                drawArc(
                    color = hairColor,
                    startAngle = 175f,
                    sweepAngle = 190f,
                    useCenter = true,
                    topLeft = Offset(cx - 15.5f * scale, headY - 17f * scale),
                    size = Size(31f * scale, 26f * scale)
                )
            }
            "PONYTAIL" -> {
                val tail = Path().apply {
                    moveTo(cx - dir * 10f * scale, headY - 9f * scale)
                    lineTo(cx - dir * 26f * scale, headY + 14f * scale)
                    lineTo(cx - dir * 13f * scale, headY + 8f * scale)
                    close()
                }
                drawPath(tail, color = hairColor)
                drawArc(
                    color = hairColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - 15f * scale, headY - 17f * scale),
                    size = Size(30f * scale, 24f * scale)
                )
            }
            "BOB" -> {
                val bobPath = Path().apply {
                    moveTo(cx - 16f * scale, headY - 6f * scale)
                    lineTo(cx - 15f * scale, headY + 13f * scale)
                    lineTo(cx - 9f * scale, headY + 7f * scale)
                    lineTo(cx - 6f * scale, headY - 7f * scale)
                    lineTo(cx + 6f * scale, headY - 7f * scale)
                    lineTo(cx + 9f * scale, headY + 7f * scale)
                    lineTo(cx + 15f * scale, headY + 13f * scale)
                    lineTo(cx + 16f * scale, headY - 6f * scale)
                    close()
                }
                drawPath(bobPath, color = hairColor)
                drawArc(
                    color = hairColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - 16f * scale, headY - 18f * scale),
                    size = Size(32f * scale, 26f * scale)
                )
            }
            else -> {
                val spikePath = Path().apply {
                    moveTo(cx - 15.5f * scale, headY - 3f * scale)
                    lineTo(cx - 19f * scale, headY - 17f * scale)
                    lineTo(cx - 8f * scale, headY - 13f * scale)
                    lineTo(cx, headY - 25f * scale)
                    lineTo(cx + 8f * scale, headY - 14f * scale)
                    lineTo(cx + 19f * scale, headY - 18f * scale)
                    lineTo(cx + 15.5f * scale, headY - 3f * scale)
                    lineTo(cx + 7f * scale, headY - 6f * scale)
                    lineTo(cx, headY - 2f * scale)
                    lineTo(cx - 7f * scale, headY - 6f * scale)
                    close()
                }
                drawPath(spikePath, color = hairColor)
            }
        }

        // 5. Anime Eyes or Cyber Visor (Eyes awaken & glow at Lv.3+)
        if (hairStyle.uppercase() == "VISOR") {
            drawRoundRect(
                color = auraColor,
                topLeft = Offset(cx - 11.5f * scale, headY - 3f * scale),
                size = Size(23f * scale, 6f * scale),
                cornerRadius = CornerRadius(3f * scale, 3f * scale)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.7f),
                start = Offset(cx - 8f * scale, headY - 1.5f * scale),
                end = Offset(cx - 2f * scale, headY - 1.5f * scale),
                strokeWidth = 1.4f * scale
            )
        } else {
            val eyeColor = if (level >= 3 || isPowerBurst) auraColor else Color(0xFF1E293B)
            for (side in listOf(-1f, 1f)) {
                val ex = cx + side * 5.2f * scale
                val ey = headY + 1.2f * scale
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(ex - 2.6f * scale, ey - 2.1f * scale),
                    size = Size(5.2f * scale, 4.2f * scale)
                )
                drawCircle(
                    color = Color.White,
                    radius = 0.9f * scale,
                    center = Offset(ex - 0.8f * scale, ey - 0.7f * scale)
                )
            }
        }

        // Stage V (Lv 10+): Golden Sovereign Crown above head
        if (level >= 10) {
            val crownY = headY - 26f * scale
            val crown = Path().apply {
                moveTo(cx - 11f * scale, crownY + 4f * scale)
                lineTo(cx - 7f * scale, crownY - 6f * scale)
                lineTo(cx, crownY + 1f * scale)
                lineTo(cx + 7f * scale, crownY - 6f * scale)
                lineTo(cx + 11f * scale, crownY + 4f * scale)
                close()
            }
            drawPath(crown, color = HunterGold)
            drawPath(crown, color = Color.White.copy(alpha = 0.6f), style = Stroke(1f * scale))
        }

        // 6. Equipped Weapon Render
        drawHunterWeapon(
            weaponKey = weaponKey,
            cx = cx,
            cy = cy + bobY,
            scale = scale,
            dir = dir,
            auraColor = auraColor
        )
    }
}

private fun DrawScope.drawHunterWeapon(
    weaponKey: String,
    cx: Float,
    cy: Float,
    scale: Float,
    dir: Float,
    auraColor: Color
) {
    val handX = cx + dir * 24f * scale
    val handY = cy + 12f * scale

    when (weaponKey.uppercase()) {
        "DAGGERS" -> {
            for (s in listOf(-1f, 1f)) {
                val hx = cx + s * 24f * scale
                val blade = Path().apply {
                    moveTo(hx, handY)
                    lineTo(hx + s * 10f * scale, handY - 26f * scale)
                    lineTo(hx + s * 4f * scale, handY + 4f * scale)
                    close()
                }
                drawPath(blade, color = Color(0xFFE2E8F0))
                drawPath(blade, color = auraColor, style = Stroke(1.6f * scale))
            }
        }
        "GREATSWORD" -> {
            val blade = Path().apply {
                moveTo(handX - dir * 3f * scale, handY + 12f * scale)
                lineTo(handX + dir * 16f * scale, handY - 42f * scale)
                lineTo(handX + dir * 24f * scale, handY - 36f * scale)
                lineTo(handX + dir * 5f * scale, handY + 12f * scale)
                close()
            }
            drawPath(blade, color = Color(0xFF94A3B8))
            drawPath(blade, color = auraColor, style = Stroke(2f * scale))
        }
        "HALBERD" -> {
            drawLine(
                color = Color(0xFFCBD5E1),
                start = Offset(handX - dir * 6f * scale, handY + 28f * scale),
                end = Offset(handX + dir * 14f * scale, handY - 46f * scale),
                strokeWidth = 3f * scale,
                cap = StrokeCap.Round
            )
            val tip = Path().apply {
                moveTo(handX + dir * 14f * scale, handY - 46f * scale)
                lineTo(handX + dir * 26f * scale, handY - 34f * scale)
                lineTo(handX + dir * 10f * scale, handY - 26f * scale)
                close()
            }
            drawPath(tip, color = auraColor)
        }
        "SCYTHE" -> {
            drawLine(
                color = Color(0xFF1E293B),
                start = Offset(handX - dir * 6f * scale, handY + 30f * scale),
                end = Offset(handX + dir * 12f * scale, handY - 44f * scale),
                strokeWidth = 3.5f * scale,
                cap = StrokeCap.Round
            )
            val crescent = Path().apply {
                moveTo(handX + dir * 12f * scale, handY - 44f * scale)
                lineTo(handX - dir * 18f * scale, handY - 40f * scale)
                lineTo(handX - dir * 26f * scale, handY - 24f * scale)
                lineTo(handX + dir * 8f * scale, handY - 34f * scale)
                close()
            }
            drawPath(crescent, color = auraColor)
            drawPath(crescent, color = Color.White.copy(alpha = 0.7f), style = Stroke(1.3f * scale))
        }
        else -> {
            drawCircle(color = auraColor.copy(alpha = 0.55f), radius = 7f * scale, center = Offset(cx - 22f * scale, handY))
            drawCircle(color = auraColor.copy(alpha = 0.55f), radius = 7f * scale, center = Offset(cx + 22f * scale, handY))
        }
    }
}

@Composable
fun CharacterCustomizerDialog(
    profile: HunterProfileEntity,
    onDismiss: () -> Unit,
    onSaveStyle: (
        characterClass: String,
        auraKey: String,
        hairStyle: String,
        hairColorKey: String,
        skinToneKey: String
    ) -> Unit,
    onUnlockOrEquipWeapon: (weaponKey: String, coinCost: Int, minLevel: Int) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var draftClass by remember(profile.characterClass) { mutableStateOf(profile.characterClass) }
    var draftAura by remember(profile.auraKey) { mutableStateOf(profile.auraKey) }
    var draftHair by remember(profile.hairStyle) { mutableStateOf(profile.hairStyle) }
    var draftHairColor by remember(profile.hairColorKey) { mutableStateOf(profile.hairColorKey) }
    var draftSkinTone by remember(profile.skinToneKey) { mutableStateOf(profile.skinToneKey) }
    var previewLevel by remember(profile.level) { mutableIntStateOf(profile.level) }
    var burstPreview by remember { mutableStateOf(false) }

    val unlockedWeapons = remember(profile.unlockedGearCsv) {
        profile.unlockedGearCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ANIME HERO STUDIO", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = soloColors.gold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${profile.coins}", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Animated Stage Preview with Evolution Level Selector
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SlateSurface)
                        .border(1.dp, resolveAuraColor(draftAura).copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .clickable { burstPreview = !burstPreview },
                    contentAlignment = Alignment.Center
                ) {
                    AnimeHunterAvatar(
                        level = previewLevel,
                        characterClass = draftClass,
                        auraKey = draftAura,
                        hairStyle = draftHair,
                        hairColorKey = draftHairColor,
                        skinToneKey = draftSkinTone,
                        weaponKey = profile.weaponKey,
                        isPowerBurst = burstPreview,
                        modifier = Modifier.size(148.dp)
                    )
                    Text(
                        text = "PREVIEW LV.$previewLevel • ${evolutionStageName(previewLevel).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = resolveAuraColor(draftAura),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    )
                }

                Text("PREVIEW EVOLUTION GROWTH", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        profile.level to "Now (Lv.${profile.level})",
                        3 to "Lv.3 Eyes+Halo",
                        5 to "Lv.5 Armor",
                        8 to "Lv.8 Wings",
                        10 to "Lv.10 Crown"
                    ).distinctBy { it.first }.forEach { (lv, label) ->
                        FilterChip(
                            selected = previewLevel == lv,
                            onClick = { previewLevel = lv },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = soloColors.gold.copy(alpha = 0.22f),
                                selectedLabelColor = soloColors.gold
                            )
                        )
                    }
                }

                Text("1. CHOOSE ANIME HERO CLASS", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuestGenerator.characterClasses.forEach { opt ->
                        FilterChip(
                            selected = draftClass == opt.key,
                            onClick = { draftClass = opt.key },
                            label = { Text(opt.name, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = soloColors.cyan.copy(alpha = 0.2f),
                                selectedLabelColor = soloColors.cyan
                            )
                        )
                    }
                }

                Text("2. MANA AURA COLOR", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuestGenerator.characterAuras.forEach { aura ->
                        val c = resolveAuraColor(aura.key)
                        val selected = draftAura == aura.key
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(c.copy(alpha = 0.3f))
                                .border(if (selected) 2.5.dp else 1.dp, c, CircleShape)
                                .clickable { draftAura = aura.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = aura.name, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Text("3. HAIR STYLE & COLOR", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuestGenerator.characterHairStyles.forEach { hair ->
                        FilterChip(
                            selected = draftHair == hair.key,
                            onClick = { draftHair = hair.key },
                            label = { Text(hair.name, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = soloColors.violet.copy(alpha = 0.22f),
                                selectedLabelColor = soloColors.cyan
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuestGenerator.characterHairColors.forEach { hc ->
                        val c = resolveHairColor(hc.key)
                        val selected = draftHairColor == hc.key
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) soloColors.cyan else SystemBorder,
                                    shape = CircleShape
                                )
                                .clickable { draftHairColor = hc.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = hc.name, tint = soloColors.cyan, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Text("4. SKIN TONE", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuestGenerator.characterSkinTones.forEach { st ->
                        val c = resolveSkinTone(st.key)
                        val selected = draftSkinTone == st.key
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) soloColors.cyan else SystemBorder,
                                    shape = CircleShape
                                )
                                .clickable { draftSkinTone = st.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = st.name, tint = ObsidianBg, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Text("5. WEAPON FORGE (FREE COINS)", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                QuestGenerator.weaponGearOptions.forEach { gear ->
                    val unlocked = gear.key in unlockedWeapons
                    val equipped = profile.weaponKey == gear.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SlateSurface)
                            .border(1.dp, if (equipped) soloColors.gold else SystemBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(gear.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${gear.description} • Lv.${gear.minLevel}+",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        when {
                            equipped -> Text("EQUIPPED", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                            unlocked -> OutlinedButton(onClick = { onUnlockOrEquipWeapon(gear.key, gear.coinCost, gear.minLevel) }) {
                                Text("Equip", style = MaterialTheme.typography.labelSmall)
                            }
                            else -> Button(
                                onClick = { onUnlockOrEquipWeapon(gear.key, gear.coinCost, gear.minLevel) },
                                colors = ButtonDefaults.buttonColors(containerColor = soloColors.gold, contentColor = ObsidianBg)
                            ) {
                                Icon(
                                    imageVector = if (profile.level >= gear.minLevel) Icons.Default.MonetizationOn else Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${gear.coinCost}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Evolution Roadmap
                Text("EVOLUTION ROADMAP (GROWS AS YOU LEVEL)", style = MaterialTheme.typography.labelLarge, color = soloColors.violet)
                QuestGenerator.evolutionMilestones.forEach { milestone ->
                    val unlocked = profile.level >= milestone.minLevel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SlateSurface)
                            .border(
                                1.dp,
                                if (unlocked) soloColors.emerald.copy(alpha = 0.7f) else SystemBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Default.Check else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (unlocked) soloColors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${milestone.title} (Lv.${milestone.minLevel}+)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (unlocked) soloColors.emerald else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = milestone.visualUnlock,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveStyle(draftClass, draftAura, draftHair, draftHairColor, draftSkinTone)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = soloColors.cyan, contentColor = ObsidianBg),
                modifier = Modifier.testTag("save_character_style_button")
            ) {
                Text("Save Hero", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
