package com.example.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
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
        "SILVER" -> Color(0xFFDCE7FA)
        "CRIMSON" -> Color(0xFFE03A4D)
        "VIOLET" -> Color(0xFF9368FF)
        "GOLD" -> Color(0xFFF6C846)
        "EMERALD" -> Color(0xFF1FE0A5)
        else -> Color(0xFF19223B)
    }
}

fun resolveSkinTone(skinToneKey: String): Color {
    return when (skinToneKey.uppercase()) {
        "PORCELAIN" -> Color(0xFFFDE6DA)
        "OLIVE" -> Color(0xFFD9A378)
        "BRONZE" -> Color(0xFFB07248)
        "DEEP" -> Color(0xFF6E4229)
        else -> Color(0xFFF0CEB4)
    }
}

@DrawableRes
fun resolveHeroDrawableRes(characterClass: String, bodyType: String = "BOY"): Int {
    if (bodyType.equals("GIRL", ignoreCase = true)) {
        return R.drawable.img_fullbody_girl
    }
    if (bodyType.equals("BOY", ignoreCase = true)) {
        return R.drawable.img_fullbody_boy
    }
    return when (characterClass.uppercase()) {
        "VALKYRIE" -> R.drawable.img_fullbody_girl
        else -> R.drawable.img_fullbody_boy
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
        level < 5 -> "Lv.5 unlocks Armored Chest Core"
        level < 8 -> "Lv.8 unlocks Blazing Energy Wings"
        level < 10 -> "Lv.10 unlocks Sovereign Golden Crown"
        else -> "Max Sovereign Evolution Reached!"
    }
}

private fun shadeColor(color: Color, factor: Float): Color {
    return Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = color.alpha
    )
}

private fun tintColor(color: Color, amount: Float): Color {
    return Color(
        red = (color.red + (1f - color.red) * amount).coerceIn(0f, 1f),
        green = (color.green + (1f - color.green) * amount).coerceIn(0f, 1f),
        blue = (color.blue + (1f - color.blue) * amount).coerceIn(0f, 1f),
        alpha = color.alpha
    )
}

private fun buildCharacterColorMatrix(skinToneKey: String, hairColorKey: String): ColorMatrix {
    val (rGain, gGain, bGain, bright) = when (skinToneKey.uppercase()) {
        "PORCELAIN" -> floatArrayOf(1.04f, 1.03f, 1.08f, 12f)
        "OLIVE" -> floatArrayOf(1.06f, 0.96f, 0.84f, -4f)
        "BRONZE" -> floatArrayOf(0.96f, 0.82f, 0.68f, -14f)
        "DEEP" -> floatArrayOf(0.84f, 0.68f, 0.56f, -24f)
        else -> floatArrayOf(1.0f, 1.0f, 1.0f, 0f)
    }
    val tint = when (hairColorKey.uppercase()) {
        "SILVER" -> floatArrayOf(1.03f, 1.04f, 1.08f)
        "CRIMSON" -> floatArrayOf(1.07f, 0.97f, 0.97f)
        "VIOLET" -> floatArrayOf(1.03f, 0.96f, 1.08f)
        "GOLD" -> floatArrayOf(1.06f, 1.03f, 0.93f)
        "EMERALD" -> floatArrayOf(0.94f, 1.05f, 1.03f)
        else -> floatArrayOf(1f, 1f, 1f)
    }
    return ColorMatrix(
        floatArrayOf(
            rGain * tint[0], 0f, 0f, 0f, bright,
            0f, gGain * tint[1], 0f, 0f, bright * 0.85f,
            0f, 0f, bGain * tint[2], 0f, bright * 0.7f,
            0f, 0f, 0f, 1f, 0f
        )
    )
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

        val particleCount = 18
        for (i in 0 until particleCount) {
            val seedX = ((i * 137) % 100) / 100f
            val baseY = ((i * 73) % 100) / 100f
            val y = ((baseY - drift + 1f) % 1f) * size.height
            val x = seedX * size.width + sin((drift * 2f * PI + i).toDouble()).toFloat() * 14f
            val color = if (i % 3 == 0) ShadowViolet else SystemCyan
            val r = (2.2f + (i % 4) * 1.2f)
            drawCircle(
                color = color.copy(alpha = 0.22f * pulse),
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
            delay(2200L)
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

/**
 * Full-body realistic anime / manhwa fitness hero renderer.
 * Uses crisp 3:4 full-body realistic artwork for Male & Female hunters, smoothly animated
 * with breathing/floating motion, plus layered glowing equipment (weapons gripped directly
 * in the hands, tactical headgear, hair extensions, class armor accents, and Lv.3-Lv.10 evolutions).
 */
@Composable
fun AnimeHunterAvatar(
    level: Int,
    characterClass: String,
    auraKey: String,
    hairStyle: String,
    weaponKey: String,
    modifier: Modifier = Modifier,
    bodyType: String = "BOY",
    headgearKey: String = "NONE",
    hairColorKey: String = "MIDNIGHT",
    skinToneKey: String = "FAIR",
    isPowerBurst: Boolean = false,
    faceLeft: Boolean = false
) {
    val auraColor = resolveAuraColor(auraKey)
    val hairColor = resolveHairColor(hairColorKey)
    val isGirl = bodyType.equals("GIRL", ignoreCase = true)

    val effectiveHeadgear = if (headgearKey == "NONE" && hairStyle.equals("VISOR", ignoreCase = true)) {
        "VISOR"
    } else {
        headgearKey.uppercase()
    }
    val effectiveHairStyle = if (hairStyle.equals("VISOR", ignoreCase = true)) "SPIKED" else hairStyle.uppercase()

    val transition = rememberInfiniteTransition(label = "realistic_hero_anim")
    val breathPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath_cycle"
    )
    val windPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wind_cycle"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_orbit"
    )
    val burstScale by animateFloatAsState(
        targetValue = if (isPowerBurst) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 320f),
        label = "power_burst"
    )

    val breath = sin(breathPhase.toDouble()).toFloat()
    val windSway = sin(windPhase.toDouble()).toFloat()
    val colorFilter = remember(skinToneKey, hairColorKey) {
        ColorFilter.colorMatrix(buildCharacterColorMatrix(skinToneKey, hairColorKey))
    }

    val drawableRes = resolveHeroDrawableRes(characterClass, bodyType)

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val dir = if (faceLeft) -1f else 1f

        // Compute exact 3:4 figure bounds inside box so overlays match hands, eyes, and head accurately
        val targetAspect = 0.75f
        val containerAspect = boxW / boxH
        val charW = if (containerAspect > targetAspect) boxH * targetAspect else boxW
        val charH = if (containerAspect > targetAspect) boxH else boxW / targetAspect
        val showFineGear = minOf(boxW, boxH) >= 64f

        // Calibrated normalized anchor coordinates on 3:4 img_fullbody_boy / img_fullbody_girl
        val headXRatio = if (isGirl) 0.495f else 0.50f
        val headTopYRatio = if (isGirl) 0.06f else 0.04f
        val bandYRatio = if (isGirl) 0.115f else 0.095f
        val eyeYRatio = if (isGirl) 0.140f else 0.123f
        val leftEyeXRatio = if (isGirl) 0.475f else 0.483f
        val rightEyeXRatio = if (isGirl) 0.518f else 0.528f
        val maskTopYRatio = if (isGirl) 0.155f else 0.138f
        val coreYRatio = if (isGirl) 0.285f else 0.28f
        val leftHandPos = Offset(if (isGirl) 0.32f else 0.305f, if (isGirl) 0.50f else 0.515f)
        val rightHandPos = Offset(if (isGirl) 0.69f else 0.695f, if (isGirl) 0.495f else 0.515f)

        // Back Layer: Aura Glow + Pedestal Rune Circle + Sparks + Lv.3 Halo + Lv.8 Wings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val figTop = (h - charH) / 2f
            val groundY = figTop + charH * 0.945f
            val bobPx = breath * (charH * 0.014f)
            val scale = (charH / 220f) * burstScale

            // Radial Mana Aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = if (isPowerBurst) 0.48f else 0.28f),
                        auraColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy - 8f * scale),
                    radius = charW * 0.72f
                ),
                radius = charW * 0.72f,
                center = Offset(cx, cy - 8f * scale)
            )

            // Pedestal Rune Ellipse at Feet
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(auraColor.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(cx, groundY),
                    radius = charW * 0.44f
                ),
                topLeft = Offset(cx - charW * 0.44f, groundY - charH * 0.04f),
                size = Size(charW * 0.88f, charH * 0.08f)
            )
            drawOval(
                color = auraColor.copy(alpha = 0.78f),
                topLeft = Offset(cx - charW * 0.38f, groundY - charH * 0.03f),
                size = Size(charW * 0.76f, charH * 0.06f),
                style = Stroke(width = 1.6f * scale)
            )

            // Lv.3+ Rotating Arcane Rune Halo (framed brightly around upper torso/head)
            if (level >= 3 || isPowerBurst) {
                val haloCy = figTop + charH * 0.24f + bobPx
                val haloR = charW * 0.40f
                rotate(degrees = orbitAngle, pivot = Offset(cx, haloCy)) {
                    drawCircle(
                        color = auraColor.copy(alpha = 0.62f),
                        radius = haloR,
                        center = Offset(cx, haloCy),
                        style = Stroke(width = 1.8f * scale)
                    )
                    for (k in 0 until 6) {
                        val ang = (k * 60.0) * PI / 180.0
                        val rx = cx + cos(ang).toFloat() * haloR
                        val ry = haloCy + sin(ang).toFloat() * haloR
                        drawCircle(color = auraColor, radius = 2.6f * scale, center = Offset(rx, ry))
                    }
                }
            }

            // Rising Mana Embers
            val sparkCount = if (isPowerBurst) 10 else 6
            for (i in 0 until sparkCount) {
                val p = ((breathPhase / (2f * PI.toFloat()) + i * 0.17f) % 1f)
                val sx = cx + sin((i * 2.1 + windPhase).toDouble()).toFloat() * (charW * 0.42f)
                val sy = groundY - p * (charH * 0.88f)
                drawCircle(
                    color = auraColor.copy(alpha = (1f - p) * 0.7f),
                    radius = (1.5f + (i % 2) * 0.8f) * scale,
                    center = Offset(sx, sy)
                )
            }
        }

        // Realistic Full-Body Character Artwork Layer (Smooth breathing, float & facing)
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "Realistic Anime Fitness Hero",
            contentScale = ContentScale.Fit,
            colorFilter = colorFilter,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .graphicsLayer {
                    val breathStretch = 1f + breath * 0.012f
                    scaleX = dir * burstScale
                    scaleY = breathStretch * burstScale
                    translationY = breath * (charH * 0.013f)
                    transformOrigin = TransformOrigin(0.5f, 0.92f)
                }
        )

        // Front Layer: Edge Vignette + Class Rim + Hair Extensions + Headgear + Evolutions + Weapons
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val breathStretch = 1f + breath * 0.012f
                    scaleY = breathStretch * burstScale
                    scaleX = burstScale
                    translationY = breath * (charH * 0.013f)
                    transformOrigin = TransformOrigin(0.5f, 0.92f)
                }
        ) {
            val w = size.width
            val h = size.height
            val figLeft = (w - charW) / 2f
            val figTop = (h - charH) / 2f
            val scale = charH / 220f

            fun figOffset(rx: Float, ry: Float): Offset {
                val actualRx = if (faceLeft) 1f - rx else rx
                return Offset(figLeft + actualRx * charW, figTop + ry * charH)
            }

            // Soft vignette fading outer rectangular JPG borders seamlessly into dark arena background
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to ObsidianBg.copy(alpha = 0.65f),
                    0.08f to Color.Transparent,
                    0.90f to Color.Transparent,
                    1.0f to ObsidianBg.copy(alpha = 0.82f)
                )
            )

            // Lv.8+ Luminous Feathered Energy Wings extending gracefully around shoulders
            if (level >= 8) {
                val flap = breath * 4.5f * scale
                val wingRootY = figTop + charH * 0.25f
                val wingSpan = charW * (0.48f + ((level.coerceAtMost(20) - 8) * 0.01f))
                val cx = figLeft + charW * 0.5f
                for (side in listOf(-1f, 1f)) {
                    for (fIdx in 0 until 3) {
                        val spreadY = (-24f + fIdx * 13f) * scale + flap * (1f - fIdx * 0.14f)
                        val spanFactor = 1f - fIdx * 0.14f
                        val wingPath = Path().apply {
                            moveTo(cx + side * charW * 0.12f, wingRootY)
                            quadraticTo(
                                cx + side * wingSpan * 0.72f * spanFactor,
                                wingRootY + spreadY - 14f * scale,
                                cx + side * wingSpan * spanFactor,
                                wingRootY + spreadY
                            )
                            quadraticTo(
                                cx + side * wingSpan * 0.65f * spanFactor,
                                wingRootY + spreadY + 11f * scale,
                                cx + side * charW * 0.11f,
                                wingRootY + 10f * scale
                            )
                            close()
                        }
                        drawPath(
                            path = wingPath,
                            brush = Brush.linearGradient(
                                listOf(
                                    auraColor.copy(alpha = 0.08f),
                                    auraColor.copy(alpha = 0.58f - fIdx * 0.1f),
                                    ShadowViolet.copy(alpha = 0.25f)
                                )
                            ),
                            blendMode = BlendMode.Screen
                        )
                        if (level >= 10) {
                            drawPath(
                                path = wingPath,
                                color = HunterGold.copy(alpha = 0.55f),
                                style = Stroke(width = 1.1f * scale)
                            )
                        }
                    }
                }
            }

            // Hair Color Aura Sheen + Distinct Realistic Hair Extensions (Twin Tails / Ponytail / Flowing / Bob)
            val headCenter = figOffset(headXRatio, eyeYRatio - 0.025f)
            if (showFineGear) {
                drawRealisticHairAdditions(
                    hairStyle = effectiveHairStyle,
                    hairColor = hairColor,
                    headCenter = headCenter,
                    charW = charW,
                    charH = charH,
                    dir = dir,
                    windSway = windSway,
                    scale = scale
                )
            }

            // Class Tactical Chest Glow / Shoulder Aura Rim
            val leftShoulder = figOffset(if (isGirl) 0.415f else 0.38f, 0.225f)
            val rightShoulder = figOffset(if (isGirl) 0.58f else 0.62f, 0.225f)
            drawClassEquipmentAccents(
                characterClass = characterClass,
                leftShoulder = leftShoulder,
                rightShoulder = rightShoulder,
                auraColor = auraColor,
                scale = scale
            )

            // Lv.3+ Glowing Iris Eye Flare
            if (level >= 3 || isPowerBurst) {
                val eyeL = figOffset(leftEyeXRatio, eyeYRatio)
                val eyeR = figOffset(rightEyeXRatio, eyeYRatio)
                for (ep in listOf(eyeL, eyeR)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, auraColor.copy(alpha = 0.85f), Color.Transparent),
                            center = ep,
                            radius = 5.5f * scale
                        ),
                        radius = 5.5f * scale,
                        center = ep,
                        blendMode = BlendMode.Screen
                    )
                }
            }

            // Lv.5+ Glowing Chest Armor Reactor Core
            if (level >= 5) {
                val coreCenter = figOffset(headXRatio, coreYRatio)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, auraColor, Color.Transparent),
                        center = coreCenter,
                        radius = 12f * scale
                    ),
                    radius = 12f * scale,
                    center = coreCenter,
                    blendMode = BlendMode.Screen
                )
                drawCircle(color = Color.White, radius = 2.8f * scale, center = coreCenter)
            }

            // Headgear Overlays (Cyber Visor / Battle Band / Shadow Mask)
            if (showFineGear && effectiveHeadgear != "NONE") {
                drawRealisticHeadgear(
                    headgearKey = effectiveHeadgear,
                    headX = figOffset(headXRatio, 0f).x,
                    bandY = figTop + charH * bandYRatio,
                    eyeY = figTop + charH * eyeYRatio,
                    maskTopY = figTop + charH * maskTopYRatio,
                    headWidth = charW * 0.145f,
                    auraColor = auraColor,
                    windSway = windSway,
                    dir = dir,
                    scale = scale
                )
            }

            // Lv.10+ Floating Sovereign Golden Crown
            if (level >= 10) {
                val crownX = figOffset(headXRatio, 0f).x
                val crownY = figTop + charH * (headTopYRatio - 0.025f) + breath * 1.4f * scale
                val cw = charW * 0.105f
                val ch = 9f * scale
                val crown = Path().apply {
                    moveTo(crownX - cw, crownY + ch * 0.5f)
                    lineTo(crownX - cw * 0.8f, crownY - ch * 0.55f)
                    lineTo(crownX - cw * 0.35f, crownY + ch * 0.05f)
                    lineTo(crownX, crownY - ch * 0.9f)
                    lineTo(crownX + cw * 0.35f, crownY + ch * 0.05f)
                    lineTo(crownX + cw * 0.8f, crownY - ch * 0.55f)
                    lineTo(crownX + cw, crownY + ch * 0.5f)
                    close()
                }
                drawPath(
                    path = crown,
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFF5B8), HunterGold, Color(0xFFD97706)))
                )
                drawPath(crown, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1f * scale))
            }

            // Prominent Beveled Weapons Gripped Directly in Hands!
            if (showFineGear) {
                val leftHand = figOffset(leftHandPos.x, leftHandPos.y)
                val rightHand = figOffset(rightHandPos.x, rightHandPos.y)
                val mainHand = if (faceLeft) leftHand else rightHand
                val offHand = if (faceLeft) rightHand else leftHand
                drawRealisticHandWeapon(
                    weaponKey = weaponKey,
                    mainHand = mainHand,
                    offHand = offHand,
                    scale = scale,
                    dir = dir,
                    auraColor = auraColor
                )
            }
        }
    }
}

private fun DrawScope.drawRealisticHairAdditions(
    hairStyle: String,
    hairColor: Color,
    headCenter: Offset,
    charW: Float,
    charH: Float,
    dir: Float,
    windSway: Float,
    scale: Float
) {
    // Hair highlight aura tint over hair crown if dyed (non-midnight)
    if (hairColor != Color(0xFF19223B)) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(hairColor.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(headCenter.x, headCenter.y - charH * 0.03f),
                radius = charW * 0.14f
            ),
            radius = charW * 0.14f,
            center = Offset(headCenter.x, headCenter.y - charH * 0.03f),
            blendMode = BlendMode.Screen
        )
    }

    val darkHair = shadeColor(hairColor, 0.72f)
    val hiHair = tintColor(hairColor, 0.28f)
    val cx = headCenter.x
    val hy = headCenter.y

    when (hairStyle.uppercase()) {
        "TWINTAILS" -> {
            for (side in listOf(-1f, 1f)) {
                val sx = cx + side * charW * 0.085f
                val sy = hy - charH * 0.02f
                val tail = Path().apply {
                    moveTo(sx, sy)
                    quadraticTo(
                        sx + side * (charW * 0.12f + windSway * 3f * scale),
                        sy + charH * 0.09f,
                        sx + side * (charW * 0.09f + windSway * 5f * scale),
                        sy + charH * 0.22f
                    )
                    quadraticTo(
                        sx + side * charW * 0.04f,
                        sy + charH * 0.12f,
                        sx - side * 1.5f * scale,
                        sy + charH * 0.03f
                    )
                    close()
                }
                drawPath(tail, brush = Brush.verticalGradient(listOf(hiHair, hairColor, darkHair)))
                drawPath(tail, color = Color(0xFF0A0E1A), style = Stroke(width = 1f * scale))
            }
        }
        "PONYTAIL" -> {
            val px = cx - dir * charW * 0.06f
            val py = hy - charH * 0.035f
            val pony = Path().apply {
                moveTo(px, py)
                quadraticTo(
                    px - dir * (charW * 0.16f + windSway * 3f * scale),
                    py + charH * 0.04f,
                    px - dir * (charW * 0.14f + windSway * 5f * scale),
                    py + charH * 0.21f
                )
                quadraticTo(
                    px - dir * charW * 0.06f,
                    py + charH * 0.12f,
                    px + dir * 2f * scale,
                    py + charH * 0.035f
                )
                close()
            }
            drawPath(pony, brush = Brush.verticalGradient(listOf(hiHair, hairColor, darkHair)))
            drawPath(pony, color = Color(0xFF0A0E1A), style = Stroke(width = 1f * scale))
        }
        "FLOWING" -> {
            for (side in listOf(-1f, 1f)) {
                val sx = cx + side * charW * 0.07f
                val lock = Path().apply {
                    moveTo(sx, hy - charH * 0.02f)
                    quadraticTo(
                        sx + side * (charW * 0.07f + windSway * 2.5f * scale),
                        hy + charH * 0.09f,
                        sx + side * (charW * 0.045f + windSway * 3.5f * scale),
                        hy + charH * 0.21f
                    )
                    lineTo(sx - side * charW * 0.01f, hy + charH * 0.08f)
                    close()
                }
                drawPath(lock, brush = Brush.verticalGradient(listOf(hairColor, darkHair)))
            }
        }
        "BOB" -> {
            for (side in listOf(-1f, 1f)) {
                val sx = cx + side * charW * 0.068f
                val bobLock = Path().apply {
                    moveTo(sx, hy - charH * 0.025f)
                    lineTo(sx + side * charW * 0.032f, hy + charH * 0.07f)
                    lineTo(sx - side * charW * 0.008f, hy + charH * 0.062f)
                    close()
                }
                drawPath(bobLock, color = hairColor)
            }
        }
    }
}

private fun DrawScope.drawClassEquipmentAccents(
    characterClass: String,
    leftShoulder: Offset,
    rightShoulder: Offset,
    auraColor: Color,
    scale: Float
) {
    val accent = when (characterClass.uppercase()) {
        "BERSERKER" -> BossCrimson
        "STRIKER" -> HunterGold
        "RONIN" -> QuestEmerald
        "VALKYRIE" -> ShadowViolet
        "PHANTOM" -> auraColor
        else -> auraColor
    }
    for (pt in listOf(leftShoulder, rightShoulder)) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
                center = pt,
                radius = 12f * scale
            ),
            radius = 12f * scale,
            center = pt,
            blendMode = BlendMode.Screen
        )
    }
}

private fun DrawScope.drawRealisticHeadgear(
    headgearKey: String,
    headX: Float,
    bandY: Float,
    eyeY: Float,
    maskTopY: Float,
    headWidth: Float,
    auraColor: Color,
    windSway: Float,
    dir: Float,
    scale: Float
) {
    when (headgearKey.uppercase()) {
        "VISOR" -> {
            val visorH = 6.5f * scale
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(auraColor.copy(alpha = 0.45f), auraColor.copy(alpha = 0.88f), auraColor.copy(alpha = 0.45f))
                ),
                topLeft = Offset(headX - headWidth * 0.58f, eyeY - visorH / 2f),
                size = Size(headWidth * 1.16f, visorH),
                cornerRadius = CornerRadius(visorH / 2f, visorH / 2f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.88f),
                topLeft = Offset(headX - headWidth * 0.58f, eyeY - visorH / 2f),
                size = Size(headWidth * 1.16f, visorH),
                cornerRadius = CornerRadius(visorH / 2f, visorH / 2f),
                style = Stroke(width = 1.0f * scale)
            )
        }
        "HEADBAND" -> {
            drawRoundRect(
                color = Color(0xFF182235),
                topLeft = Offset(headX - headWidth * 0.58f, bandY - 2.3f * scale),
                size = Size(headWidth * 1.16f, 4.6f * scale),
                cornerRadius = CornerRadius(2f * scale, 2f * scale)
            )
            drawRoundRect(
                color = auraColor,
                topLeft = Offset(headX - 5f * scale, bandY - 1.8f * scale),
                size = Size(10f * scale, 3.6f * scale),
                cornerRadius = CornerRadius(1.5f * scale, 1.5f * scale)
            )
            val bx = headX - dir * headWidth * 0.55f
            val tail = Path().apply {
                moveTo(bx, bandY)
                lineTo(bx - dir * (18f + windSway * 3.5f) * scale, bandY + (4f + windSway * 2f) * scale)
                lineTo(bx - dir * (15f + windSway * 3.5f) * scale, bandY + (8f + windSway * 2f) * scale)
                close()
            }
            drawPath(tail, color = auraColor)
        }
        "MASK" -> {
            val mask = Path().apply {
                moveTo(headX - headWidth * 0.52f, maskTopY)
                lineTo(headX + headWidth * 0.52f, maskTopY)
                lineTo(headX + headWidth * 0.36f, maskTopY + 7.5f * scale)
                lineTo(headX, maskTopY + 12f * scale)
                lineTo(headX - headWidth * 0.36f, maskTopY + 7.5f * scale)
                close()
            }
            drawPath(mask, color = Color(0xFF111827))
            drawPath(mask, color = auraColor.copy(alpha = 0.82f), style = Stroke(width = 1.2f * scale))
        }
    }
}

private fun DrawScope.drawRealisticHandWeapon(
    weaponKey: String,
    mainHand: Offset,
    offHand: Offset,
    scale: Float,
    dir: Float,
    auraColor: Color
) {
    when (weaponKey.uppercase()) {
        "DAGGERS" -> {
            // Dual metallic & neon-edged Kasaka Daggers held in BOTH hands!
            for ((hand, s) in listOf(mainHand to dir, offHand to -dir)) {
                val tipX = hand.x + s * 14f * scale
                val tipY = hand.y - 36f * scale
                val blade = Path().apply {
                    moveTo(hand.x - s * 1.5f * scale, hand.y + 3f * scale)
                    lineTo(tipX, tipY)
                    quadraticTo(hand.x + s * 11f * scale, hand.y - 16f * scale, hand.x + s * 4.5f * scale, hand.y + 2f * scale)
                    close()
                }
                drawPath(blade, brush = Brush.linearGradient(listOf(Color.White, Color(0xFF94A3B8))))
                drawPath(blade, color = auraColor, style = Stroke(width = 1.8f * scale, join = StrokeJoin.Round))
                drawLine(
                    color = HunterGold,
                    start = Offset(hand.x - s * 4f * scale, hand.y + 2f * scale),
                    end = Offset(hand.x + s * 6f * scale, hand.y - 1f * scale),
                    strokeWidth = 2.6f * scale,
                    cap = StrokeCap.Round
                )
            }
        }
        "GREATSWORD" -> {
            // Massive metallic Titan Greatsword rising from mainHand past the hero's shoulder!
            val tipX = mainHand.x + dir * 24f * scale
            val tipY = mainHand.y - 86f * scale
            val blade = Path().apply {
                moveTo(mainHand.x - dir * 2.5f * scale, mainHand.y - 5f * scale)
                lineTo(tipX - dir * 5.5f * scale, tipY + 8f * scale)
                lineTo(tipX + dir * 3.5f * scale, tipY - 5f * scale)
                lineTo(tipX + dir * 9.5f * scale, tipY + 12f * scale)
                lineTo(mainHand.x + dir * 8.5f * scale, mainHand.y - 2f * scale)
                close()
            }
            drawPath(blade, brush = Brush.linearGradient(listOf(Color(0xFFF1F5F9), Color(0xFF475569))))
            drawLine(
                color = auraColor.copy(alpha = 0.9f),
                start = Offset(mainHand.x + dir * 2.5f * scale, mainHand.y - 8f * scale),
                end = Offset(tipX + dir * 2f * scale, tipY + 6f * scale),
                strokeWidth = 2.4f * scale,
                cap = StrokeCap.Round
            )
            drawPath(blade, color = auraColor, style = Stroke(width = 1.8f * scale))
            drawLine(
                color = HunterGold,
                start = Offset(mainHand.x - dir * 9f * scale, mainHand.y - 2f * scale),
                end = Offset(mainHand.x + dir * 13f * scale, mainHand.y - 6f * scale),
                strokeWidth = 3.6f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF0F172A),
                start = mainHand,
                end = Offset(mainHand.x - dir * 5f * scale, mainHand.y + 13f * scale),
                strokeWidth = 3.5f * scale,
                cap = StrokeCap.Round
            )
        }
        "HALBERD" -> {
            // Tall Plasma Halberd polearm
            val shaftTop = Offset(mainHand.x + dir * 12f * scale, mainHand.y - 88f * scale)
            val shaftBottom = Offset(mainHand.x - dir * 7f * scale, mainHand.y + 44f * scale)
            drawLine(
                color = Color(0xFFCBD5E1),
                start = shaftBottom,
                end = shaftTop,
                strokeWidth = 3.4f * scale,
                cap = StrokeCap.Round
            )
            val axeBlade = Path().apply {
                moveTo(shaftTop.x, shaftTop.y - 12f * scale)
                lineTo(shaftTop.x + dir * 5f * scale, shaftTop.y + 4f * scale)
                lineTo(shaftTop.x + dir * 24f * scale, shaftTop.y + 11f * scale)
                quadraticTo(shaftTop.x + dir * 19f * scale, shaftTop.y + 28f * scale, shaftTop.x + dir * 4f * scale, shaftTop.y + 23f * scale)
                lineTo(shaftTop.x, shaftTop.y + 30f * scale)
                close()
            }
            drawPath(axeBlade, brush = Brush.linearGradient(listOf(Color.White, auraColor)))
            drawPath(axeBlade, color = Color(0xFF0F172A), style = Stroke(width = 1.3f * scale))
        }
        "SCYTHE" -> {
            // Monarch Crescent Reaper Scythe
            val topEnd = Offset(mainHand.x + dir * 14f * scale, mainHand.y - 84f * scale)
            val botEnd = Offset(mainHand.x - dir * 8f * scale, mainHand.y + 44f * scale)
            drawLine(
                color = Color(0xFF1E293B),
                start = botEnd,
                end = topEnd,
                strokeWidth = 3.6f * scale,
                cap = StrokeCap.Round
            )
            val crescent = Path().apply {
                moveTo(topEnd.x + dir * 4f * scale, topEnd.y - 3f * scale)
                quadraticTo(topEnd.x - dir * 28f * scale, topEnd.y - 12f * scale, topEnd.x - dir * 40f * scale, topEnd.y + 20f * scale)
                quadraticTo(topEnd.x - dir * 22f * scale, topEnd.y + 3f * scale, topEnd.x - dir * 2f * scale, topEnd.y + 11f * scale)
                close()
            }
            drawPath(crescent, brush = Brush.linearGradient(listOf(auraColor, ShadowViolet)))
            drawPath(crescent, color = Color.White.copy(alpha = 0.88f), style = Stroke(width = 1.5f * scale))
        }
        else -> {
            // FISTS: Luminous Mana Knuckle Aura & Armored Gauntlets over both hands
            for (hand in listOf(mainHand, offHand)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.92f), auraColor.copy(alpha = 0.8f), Color.Transparent),
                        center = hand,
                        radius = 12f * scale
                    ),
                    radius = 12f * scale,
                    center = hand,
                    blendMode = BlendMode.Screen
                )
                drawRoundRect(
                    color = auraColor.copy(alpha = 0.85f),
                    topLeft = Offset(hand.x - 5f * scale, hand.y - 5f * scale),
                    size = Size(10f * scale, 10f * scale),
                    cornerRadius = CornerRadius(3.5f * scale, 3.5f * scale),
                    style = Stroke(width = 1.6f * scale)
                )
            }
        }
    }
}

@Composable
fun CharacterCustomizerDialog(
    profile: HunterProfileEntity,
    onDismiss: () -> Unit,
    onUpdateName: (String) -> Unit,
    onSaveStyle: (
        characterClass: String,
        bodyType: String,
        headgearKey: String,
        auraKey: String,
        hairStyle: String,
        hairColorKey: String,
        skinToneKey: String
    ) -> Unit,
    onUnlockOrEquipWeapon: (weaponKey: String, coinCost: Int, minLevel: Int) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    var draftClass by remember(profile.characterClass) { mutableStateOf(profile.characterClass) }
    var draftBodyType by remember(profile.bodyType) { mutableStateOf(profile.bodyType) }
    var draftHeadgear by remember(profile.headgearKey) { mutableStateOf(profile.headgearKey) }
    var draftAura by remember(profile.auraKey) { mutableStateOf(profile.auraKey) }
    var draftHair by remember(profile.hairStyle) {
        mutableStateOf(if (profile.hairStyle.equals("VISOR", ignoreCase = true)) "SPIKED" else profile.hairStyle)
    }
    var draftHairColor by remember(profile.hairColorKey) { mutableStateOf(profile.hairColorKey) }
    var draftSkinTone by remember(profile.skinToneKey) { mutableStateOf(profile.skinToneKey) }
    var previewLevel by remember(profile.level) { mutableIntStateOf(profile.level) }
    var burstPreview by remember { mutableStateOf(false) }
    var studioTab by remember { mutableIntStateOf(0) }
    var showInlineRename by remember { mutableStateOf(false) }
    var draftName by remember(profile.hunterName) { mutableStateOf(profile.hunterName) }

    val unlockedWeapons = remember(profile.unlockedGearCsv) {
        profile.unlockedGearCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(20.dp),
            color = ObsidianBg,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, resolveAuraColor(draftAura).copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("HERO STUDIO", style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.hunterName,
                                style = MaterialTheme.typography.labelMedium,
                                color = resolveAuraColor(draftAura),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { showInlineRename = !showInlineRename },
                                modifier = Modifier.size(32.dp).testTag("studio_edit_name_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename Hunter", tint = soloColors.cyan, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(SlateSurface)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = soloColors.gold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${profile.coins}", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close Hero Studio")
                        }
                    }
                }

                AnimatedVisibility(visible = showInlineRename) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it.take(24) },
                            label = { Text("Hunter Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (draftName.isNotBlank()) {
                                    onUpdateName(draftName)
                                    showInlineRename = false
                                }
                            }
                        ) {
                            Text("Rename")
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(225.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(SlateSurface, ObsidianBg)))
                        .border(1.dp, resolveAuraColor(draftAura).copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .clickable { burstPreview = !burstPreview }
                ) {
                    AnimeHunterAvatar(
                        level = previewLevel,
                        characterClass = draftClass,
                        bodyType = draftBodyType,
                        headgearKey = draftHeadgear,
                        auraKey = draftAura,
                        hairStyle = draftHair,
                        hairColorKey = draftHairColor,
                        skinToneKey = draftSkinTone,
                        weaponKey = profile.weaponKey,
                        isPowerBurst = burstPreview,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(172.dp)
                            .height(216.dp)
                    )
                    Text(
                        text = "TAP HERO TO FLEX • LV.$previewLevel",
                        style = MaterialTheme.typography.labelSmall,
                        color = resolveAuraColor(draftAura),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        listOf(
                            profile.level to "Now",
                            3 to "Lv.3",
                            5 to "Lv.5",
                            8 to "Lv.8",
                            10 to "Lv.10"
                        ).distinctBy { it.first }.forEach { (lv, label) ->
                            FilterChip(
                                selected = previewLevel == lv,
                                onClick = { previewLevel = lv },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.padding(horizontal = 3.dp).height(28.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = soloColors.gold.copy(alpha = 0.25f),
                                    selectedLabelColor = soloColors.gold
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TabRow(selectedTabIndex = studioTab, containerColor = SlateSurface) {
                    Tab(selected = studioTab == 0, onClick = { studioTab = 0 }, text = { Text("Body", maxLines = 1) })
                    Tab(selected = studioTab == 1, onClick = { studioTab = 1 }, text = { Text("Look", maxLines = 1) })
                    Tab(selected = studioTab == 2, onClick = { studioTab = 2 }, text = { Text("Gear", maxLines = 1) })
                    Tab(selected = studioTab == 3, onClick = { studioTab = 3 }, text = { Text("Growth", maxLines = 1) })
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (studioTab) {
                        0 -> {
                            Text("BODY STYLE (BOY / GIRL)", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuestGenerator.characterBodyTypes.forEach { bt ->
                                    val selected = draftBodyType.equals(bt.key, ignoreCase = true)
                                    val accent = if (bt.key == "GIRL") soloColors.violet else soloColors.cyan
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SlateSurface)
                                            .border(if (selected) 2.dp else 1.dp, if (selected) accent else SystemBorder, RoundedCornerShape(12.dp))
                                            .clickable { draftBodyType = bt.key }
                                            .padding(10.dp)
                                            .testTag("body_type_${bt.key}"),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Face, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(bt.name, style = MaterialTheme.typography.titleMedium, color = if (selected) accent else MaterialTheme.colorScheme.onSurface)
                                        }
                                        Text(bt.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            Text("SKIN TONE", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                QuestGenerator.characterSkinTones.forEach { st ->
                                    val c = resolveSkinTone(st.key)
                                    val selected = draftSkinTone == st.key
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(if (selected) 2.5.dp else 1.dp, if (selected) soloColors.cyan else SystemBorder, CircleShape)
                                            .clickable { draftSkinTone = st.key },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Default.Check, contentDescription = st.name, tint = ObsidianBg, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            val canSwitchClass = QuestGenerator.canChangeClass(profile.lastClassChangeAtMs)
                            val classCooldownText = QuestGenerator.classChangeRemainingText(profile.lastClassChangeAtMs)
                            val selectedClassOption = QuestGenerator.characterClasses.firstOrNull { it.key == draftClass }
                                ?: QuestGenerator.characterClasses.first()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("HUNTER CLASS", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                                Text(
                                    text = classCooldownText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canSwitchClass) soloColors.emerald else soloColors.gold
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuestGenerator.characterClasses.forEach { opt ->
                                    val isCurrent = opt.key == profile.characterClass
                                    val enabled = canSwitchClass || isCurrent
                                    FilterChip(
                                        selected = draftClass == opt.key,
                                        onClick = { if (enabled) draftClass = opt.key },
                                        enabled = enabled,
                                        label = { Text(opt.name, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = if (!enabled) {
                                            { Icon(Icons.Default.Lock, contentDescription = "Locked", modifier = Modifier.size(14.dp)) }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = soloColors.cyan.copy(alpha = 0.2f),
                                            selectedLabelColor = soloColors.cyan
                                        )
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SlateSurface)
                                    .border(1.dp, resolveAuraColor(selectedClassOption.defaultAura).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(selectedClassOption.name, style = MaterialTheme.typography.labelLarge, color = resolveAuraColor(selectedClassOption.defaultAura))
                                    Text(selectedClassOption.bestFor, style = MaterialTheme.typography.labelSmall, color = soloColors.gold)
                                }
                                Text(selectedClassOption.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        1 -> {
                            Text("HAIR STYLE", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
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

                            Text("HAIR COLOR", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                QuestGenerator.characterHairColors.forEach { hc ->
                                    val c = resolveHairColor(hc.key)
                                    val selected = draftHairColor == hc.key
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(if (selected) 2.5.dp else 1.dp, if (selected) soloColors.cyan else SystemBorder, CircleShape)
                                            .clickable { draftHairColor = hc.key },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Default.Check, contentDescription = hc.name, tint = soloColors.cyan, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            Text("HEADGEAR & EYE GEAR", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuestGenerator.characterHeadgearOptions.forEach { hg ->
                                    FilterChip(
                                        selected = draftHeadgear.equals(hg.key, ignoreCase = true),
                                        onClick = { draftHeadgear = hg.key },
                                        label = { Text(hg.name, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = soloColors.cyan.copy(alpha = 0.2f),
                                            selectedLabelColor = soloColors.cyan
                                        )
                                    )
                                }
                            }

                            Text("MANA AURA & EYE GLOW", style = MaterialTheme.typography.labelLarge, color = soloColors.cyan)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                QuestGenerator.characterAuras.forEach { aura ->
                                    val c = resolveAuraColor(aura.key)
                                    val selected = draftAura == aura.key
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(c.copy(alpha = 0.35f))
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
                        }

                        2 -> {
                            Text("EQUIP & FORGE GEAR (EARNED COINS)", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                            Text(
                                text = "Tapping Equip places the full weapon directly into your hero's hands above!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            QuestGenerator.weaponGearOptions.forEach { gear ->
                                val unlocked = gear.key in unlockedWeapons
                                val equipped = profile.weaponKey == gear.key
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SlateSurface)
                                        .border(1.dp, if (equipped) soloColors.gold else SystemBorder, RoundedCornerShape(12.dp))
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
                                    Spacer(modifier = Modifier.width(8.dp))
                                    when {
                                        equipped -> Text("EQUIPPED", style = MaterialTheme.typography.labelLarge, color = soloColors.gold)
                                        unlocked -> OutlinedButton(
                                            onClick = { onUnlockOrEquipWeapon(gear.key, gear.coinCost, gear.minLevel) },
                                            modifier = Modifier.testTag("equip_weapon_${gear.key}")
                                        ) {
                                            Text("Equip", style = MaterialTheme.typography.labelSmall)
                                        }
                                        else -> Button(
                                            onClick = { onUnlockOrEquipWeapon(gear.key, gear.coinCost, gear.minLevel) },
                                            colors = ButtonDefaults.buttonColors(containerColor = soloColors.gold, contentColor = ObsidianBg),
                                            modifier = Modifier.testTag("forge_weapon_${gear.key}")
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
                        }

                        else -> {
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
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSaveStyle(draftClass, draftBodyType, draftHeadgear, draftAura, draftHair, draftHairColor, draftSkinTone)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = soloColors.cyan, contentColor = ObsidianBg),
                        modifier = Modifier.testTag("save_character_style_button")
                    ) {
                        Text("Save Hero", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun ChangeClassDialog(
    profile: HunterProfileEntity,
    onDismiss: () -> Unit,
    onConfirmClassChange: (String) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val canSwitchClass = QuestGenerator.canChangeClass(profile.lastClassChangeAtMs)
    val cooldownLabel = QuestGenerator.classChangeRemainingText(profile.lastClassChangeAtMs)
    var selectedClassKey by remember(profile.characterClass) { mutableStateOf(profile.characterClass) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = soloColors.cyan
                )
                Text("CHANGE HUNTER CLASS", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Picked the wrong class? You can switch your Hunter class once every 30 days. Your level, stats, coins, weapons, and streaks stay intact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (canSwitchClass) soloColors.emerald.copy(alpha = 0.14f)
                            else soloColors.gold.copy(alpha = 0.14f)
                        )
                        .border(
                            1.dp,
                            if (canSwitchClass) soloColors.emerald.copy(alpha = 0.6f)
                            else soloColors.gold.copy(alpha = 0.6f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (canSwitchClass) Icons.Default.AutoAwesome else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (canSwitchClass) soloColors.emerald else soloColors.gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = cooldownLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canSwitchClass) soloColors.emerald else soloColors.gold
                    )
                }

                QuestGenerator.characterClasses.forEach { opt ->
                    val isCurrent = opt.key == profile.characterClass
                    val isSelected = opt.key == selectedClassKey
                    val accent = resolveAuraColor(opt.defaultAura)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SlateSurface)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accent else SystemBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedClassKey = opt.key }
                            .padding(10.dp)
                            .testTag("change_class_option_${opt.key}"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimeHunterAvatar(
                            level = profile.level,
                            characterClass = opt.key,
                            bodyType = profile.bodyType,
                            headgearKey = profile.headgearKey,
                            auraKey = opt.defaultAura,
                            hairStyle = opt.defaultHairStyle,
                            hairColorKey = opt.defaultHairColor,
                            skinToneKey = profile.skinToneKey,
                            weaponKey = profile.weaponKey,
                            modifier = Modifier.width(64.dp).height(84.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = opt.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "CURRENT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = soloColors.cyan
                                    )
                                }
                            }
                            Text(
                                text = opt.bestFor,
                                style = MaterialTheme.typography.labelSmall,
                                color = soloColors.gold
                            )
                            Text(
                                text = opt.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val isDifferent = selectedClassKey != profile.characterClass
            Button(
                onClick = { onConfirmClassChange(selectedClassKey) },
                enabled = canSwitchClass && isDifferent,
                colors = ButtonDefaults.buttonColors(
                    containerColor = soloColors.cyan,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("confirm_change_class_button")
            ) {
                Text(
                    text = when {
                        !canSwitchClass -> "Cooldown Active"
                        !isDifferent -> "Current Class"
                        else -> "Switch Class"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
