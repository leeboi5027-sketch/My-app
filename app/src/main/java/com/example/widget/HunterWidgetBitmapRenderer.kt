package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.local.HunterProfileEntity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object HunterWidgetBitmapRenderer {

    fun renderCharacterBitmap(profile: HunterProfileEntity, sizePx: Int = 280): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f + 6f
        val scale = sizePx / 140f

        val auraColor = resolveAuraInt(profile.auraKey)
        val hairColor = resolveHairInt(profile.hairColorKey)
        val skinColor = resolveSkinInt(profile.skinToneKey)
        val level = profile.level

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // 1. Evolution Aura Pool
        fillPaint.shader = RadialGradient(
            cx,
            cy + 6f * scale,
            62f * scale,
            intArrayOf(withAlpha(auraColor, 105), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy + 6f * scale, 62f * scale, fillPaint)
        fillPaint.shader = null

        // Stage II (Lv 3+): System Rune Halo
        if (level >= 3) {
            strokePaint.color = withAlpha(auraColor, 145)
            strokePaint.strokeWidth = 2f * scale
            canvas.drawCircle(cx, cy + 6f * scale, 48f * scale, strokePaint)
            fillPaint.color = auraColor
            for (k in 0 until 4) {
                val ang = (k * 90.0 + 30.0) * PI / 180.0
                val rx = cx + cos(ang).toFloat() * 48f * scale
                val ry = cy + 6f * scale + sin(ang).toFloat() * 48f * scale
                canvas.drawCircle(rx, ry, 3f * scale, fillPaint)
            }
        }

        // Stage IV (Lv 8+): Blazing Anime Energy Wings
        if (level >= 8) {
            val wingSpan = (45f + (level.coerceAtMost(20) - 8) * 1.3f) * scale
            for (side in listOf(-1f, 1f)) {
                val wing = Path().apply {
                    moveTo(cx + side * 11f * scale, cy + 2f * scale)
                    lineTo(cx + side * wingSpan, cy - 28f * scale)
                    lineTo(cx + side * (wingSpan * 0.85f), cy + 5f * scale)
                    lineTo(cx + side * (wingSpan * 0.65f), cy + 22f * scale)
                    close()
                }
                fillPaint.shader = LinearGradient(
                    cx, cy - 25f * scale, cx + side * wingSpan, cy + 20f * scale,
                    withAlpha(auraColor, 190), withAlpha(0xFF8A2BE2.toInt(), 50), Shader.TileMode.CLAMP
                )
                canvas.drawPath(wing, fillPaint)
                fillPaint.shader = null
            }
        }

        // 2. Class Outfit & Torso
        val armorDark = when (profile.characterClass) {
            "RONIN" -> 0xFF13222B.toInt()
            "PHANTOM" -> 0xFF1A132B.toInt()
            "BERSERKER" -> 0xFF231820.toInt()
            else -> 0xFF141B2D.toInt()
        }
        val shoulderWidth = when (profile.characterClass) {
            "BERSERKER" -> 27f * scale
            "VALKYRIE" -> 18f * scale
            "PHANTOM" -> 21f * scale
            else -> 22f * scale
        }

        when (profile.characterClass) {
            "MONARCH", "VALKYRIE", "PHANTOM" -> {
                val cloak = Path().apply {
                    moveTo(cx - shoulderWidth * 0.95f, cy - 5f * scale)
                    lineTo(cx + shoulderWidth * 0.95f, cy - 5f * scale)
                    lineTo(cx + shoulderWidth * 1.36f, cy + 45f * scale)
                    lineTo(cx - shoulderWidth * 1.36f, cy + 45f * scale)
                    close()
                }
                fillPaint.color = 0xFF0C101C.toInt()
                canvas.drawPath(cloak, fillPaint)
                strokePaint.color = withAlpha(auraColor, 120)
                strokePaint.strokeWidth = 1.5f * scale
                canvas.drawPath(cloak, strokePaint)
            }
            "RONIN" -> {
                val scarf = Path().apply {
                    moveTo(cx - 6f * scale, cy - 8f * scale)
                    lineTo(cx - 34f * scale, cy - 2f * scale)
                    lineTo(cx - 28f * scale, cy + 12f * scale)
                    lineTo(cx - 4f * scale, cy - 1f * scale)
                    close()
                }
                fillPaint.color = withAlpha(auraColor, 210)
                canvas.drawPath(scarf, fillPaint)
            }
        }

        fillPaint.color = armorDark
        val torsoRect = RectF(
            cx - shoulderWidth * 0.78f,
            cy - 6f * scale,
            cx + shoulderWidth * 0.78f,
            cy + 32f * scale
        )
        canvas.drawRoundRect(torsoRect, 8f * scale, 8f * scale, fillPaint)

        // Chest trim & Stage III core
        strokePaint.color = withAlpha(auraColor, 215)
        strokePaint.strokeWidth = 2.4f * scale
        canvas.drawLine(cx, cy - 2f * scale, cx, cy + 25f * scale, strokePaint)
        if (level >= 5) {
            fillPaint.color = auraColor
            canvas.drawCircle(cx, cy + 8f * scale, 4.5f * scale, fillPaint)
        }

        // Pauldrons
        if (profile.characterClass == "BERSERKER" || level >= 5) {
            for (side in listOf(-1f, 1f)) {
                val px = cx + side * shoulderWidth * 0.85f
                val py = cy - 2f * scale
                fillPaint.color = armorDark
                canvas.drawCircle(px, py, 9f * scale, fillPaint)
                strokePaint.color = withAlpha(auraColor, 210)
                strokePaint.strokeWidth = 1.8f * scale
                canvas.drawCircle(px, py, 9f * scale, strokePaint)
            }
        }

        // 3. Tapered Anime Head
        val headY = cy - 23f * scale
        fillPaint.color = skinColor
        canvas.drawCircle(cx, headY - 3f * scale, 13.5f * scale, fillPaint)
        val face = Path().apply {
            moveTo(cx - 13.5f * scale, headY - 6f * scale)
            lineTo(cx + 13.5f * scale, headY - 6f * scale)
            lineTo(cx + 11.5f * scale, headY + 6f * scale)
            lineTo(cx, headY + 14.5f * scale)
            lineTo(cx - 11.5f * scale, headY + 6f * scale)
            close()
        }
        canvas.drawPath(face, fillPaint)

        // 4. Hair Style & Color
        fillPaint.color = hairColor
        when (profile.hairStyle.uppercase()) {
            "TWINTAILS" -> {
                for (side in listOf(-1f, 1f)) {
                    val tail = Path().apply {
                        moveTo(cx + side * 12f * scale, headY - 5f * scale)
                        lineTo(cx + side * 25f * scale, headY + 20f * scale)
                        lineTo(cx + side * 13f * scale, headY + 15f * scale)
                        close()
                    }
                    canvas.drawPath(tail, fillPaint)
                }
                val cap = RectF(cx - 15.5f * scale, headY - 17f * scale, cx + 15.5f * scale, headY + 9f * scale)
                canvas.drawArc(cap, 175f, 190f, true, fillPaint)
            }
            "PONYTAIL" -> {
                val tail = Path().apply {
                    moveTo(cx - 10f * scale, headY - 9f * scale)
                    lineTo(cx - 26f * scale, headY + 14f * scale)
                    lineTo(cx - 13f * scale, headY + 8f * scale)
                    close()
                }
                canvas.drawPath(tail, fillPaint)
                val cap = RectF(cx - 15f * scale, headY - 17f * scale, cx + 15f * scale, headY + 7f * scale)
                canvas.drawArc(cap, 180f, 180f, true, fillPaint)
            }
            "BOB" -> {
                val bob = Path().apply {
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
                canvas.drawPath(bob, fillPaint)
                val cap = RectF(cx - 16f * scale, headY - 18f * scale, cx + 16f * scale, headY + 8f * scale)
                canvas.drawArc(cap, 180f, 180f, true, fillPaint)
            }
            else -> {
                val spikes = Path().apply {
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
                canvas.drawPath(spikes, fillPaint)
            }
        }

        // 5. Eyes / Visor
        if (profile.hairStyle.uppercase() == "VISOR") {
            fillPaint.color = auraColor
            val visor = RectF(cx - 11.5f * scale, headY - 3f * scale, cx + 11.5f * scale, headY + 3f * scale)
            canvas.drawRoundRect(visor, 3f * scale, 3f * scale, fillPaint)
        } else {
            val eyeColor = if (level >= 3) auraColor else 0xFF1E293B.toInt()
            for (side in listOf(-1f, 1f)) {
                val ex = cx + side * 5.2f * scale
                val ey = headY + 1.2f * scale
                fillPaint.color = eyeColor
                canvas.drawOval(RectF(ex - 2.6f * scale, ey - 2.1f * scale, ex + 2.6f * scale, ey + 2.1f * scale), fillPaint)
                fillPaint.color = Color.WHITE
                canvas.drawCircle(ex - 0.8f * scale, ey - 0.7f * scale, 0.9f * scale, fillPaint)
            }
        }

        // Stage V (Lv 10+): Golden Crown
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
            fillPaint.color = 0xFFFACC15.toInt()
            canvas.drawPath(crown, fillPaint)
        }

        // 6. Weapon
        drawWeapon(canvas, profile.weaponKey, cx, cy, scale, auraColor, fillPaint, strokePaint)

        return bitmap
    }

    private fun drawWeapon(
        canvas: Canvas,
        weaponKey: String,
        cx: Float,
        cy: Float,
        scale: Float,
        auraColor: Int,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val handX = cx + 24f * scale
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
                    fillPaint.color = 0xFFE2E8F0.toInt()
                    canvas.drawPath(blade, fillPaint)
                    strokePaint.color = auraColor
                    strokePaint.strokeWidth = 1.6f * scale
                    canvas.drawPath(blade, strokePaint)
                }
            }
            "GREATSWORD" -> {
                val blade = Path().apply {
                    moveTo(handX - 3f * scale, handY + 12f * scale)
                    lineTo(handX + 16f * scale, handY - 42f * scale)
                    lineTo(handX + 24f * scale, handY - 36f * scale)
                    lineTo(handX + 5f * scale, handY + 12f * scale)
                    close()
                }
                fillPaint.color = 0xFF94A3B8.toInt()
                canvas.drawPath(blade, fillPaint)
                strokePaint.color = auraColor
                strokePaint.strokeWidth = 2f * scale
                canvas.drawPath(blade, strokePaint)
            }
            "HALBERD" -> {
                strokePaint.color = 0xFFCBD5E1.toInt()
                strokePaint.strokeWidth = 3f * scale
                canvas.drawLine(handX - 6f * scale, handY + 28f * scale, handX + 14f * scale, handY - 46f * scale, strokePaint)
                val tip = Path().apply {
                    moveTo(handX + 14f * scale, handY - 46f * scale)
                    lineTo(handX + 26f * scale, handY - 34f * scale)
                    lineTo(handX + 10f * scale, handY - 26f * scale)
                    close()
                }
                fillPaint.color = auraColor
                canvas.drawPath(tip, fillPaint)
            }
            "SCYTHE" -> {
                strokePaint.color = 0xFF1E293B.toInt()
                strokePaint.strokeWidth = 3.5f * scale
                canvas.drawLine(handX - 6f * scale, handY + 30f * scale, handX + 12f * scale, handY - 44f * scale, strokePaint)
                val crescent = Path().apply {
                    moveTo(handX + 12f * scale, handY - 44f * scale)
                    lineTo(handX - 18f * scale, handY - 40f * scale)
                    lineTo(handX - 26f * scale, handY - 24f * scale)
                    lineTo(handX + 8f * scale, handY - 34f * scale)
                    close()
                }
                fillPaint.color = auraColor
                canvas.drawPath(crescent, fillPaint)
            }
            else -> {
                fillPaint.color = withAlpha(auraColor, 145)
                canvas.drawCircle(cx - 22f * scale, handY, 7f * scale, fillPaint)
                canvas.drawCircle(cx + 22f * scale, handY, 7f * scale, fillPaint)
            }
        }
    }

    private fun resolveAuraInt(key: String): Int = when (key.uppercase()) {
        "VIOLET" -> 0xFF8A2BE2.toInt()
        "CRIMSON" -> 0xFFEF4444.toInt()
        "GOLD" -> 0xFFFACC15.toInt()
        "EMERALD" -> 0xFF10B981.toInt()
        else -> 0xFF00E5FF.toInt()
    }

    private fun resolveHairInt(key: String): Int = when (key.uppercase()) {
        "SILVER" -> 0xFFD8E4F8.toInt()
        "CRIMSON" -> 0xFFD93848.toInt()
        "VIOLET" -> 0xFF7B4DFF.toInt()
        "GOLD" -> 0xFFF5C443.toInt()
        "EMERALD" -> 0xFF1BD49F.toInt()
        else -> 0xFF13182A.toInt()
    }

    private fun resolveSkinInt(key: String): Int = when (key.uppercase()) {
        "PORCELAIN" -> 0xFFF6DFD2.toInt()
        "OLIVE" -> 0xFFD7A57E.toInt()
        "BRONZE" -> 0xFFA86F48.toInt()
        "DEEP" -> 0xFF6B422B.toInt()
        else -> 0xFFEBD0BC.toInt()
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
