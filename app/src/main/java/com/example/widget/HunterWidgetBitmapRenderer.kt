package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.local.HunterProfileEntity
import com.example.ui.components.resolveHeroDrawableRes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object HunterWidgetBitmapRenderer {

    fun renderCharacterBitmap(context: Context, profile: HunterProfileEntity, sizePx: Int = 280): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f + 4f
        val scale = sizePx / 140f

        val auraColor = resolveAuraInt(profile.auraKey)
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
            cy,
            66f * scale,
            intArrayOf(withAlpha(auraColor, 125), withAlpha(auraColor, 35), Color.TRANSPARENT),
            floatArrayOf(0.2f, 0.6f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, 66f * scale, fillPaint)
        fillPaint.shader = null

        // Stage II (Lv 3+): Arcane System Rune Halo
        if (level >= 3) {
            strokePaint.color = withAlpha(auraColor, 155)
            strokePaint.strokeWidth = 1.8f * scale
            canvas.drawCircle(cx, cy, 54f * scale, strokePaint)
            fillPaint.color = auraColor
            for (k in 0 until 6) {
                val ang = (k * 60.0 + 15.0) * PI / 180.0
                val rx = cx + cos(ang).toFloat() * 54f * scale
                val ry = cy + sin(ang).toFloat() * 54f * scale
                canvas.drawCircle(rx, ry, 2.5f * scale, fillPaint)
            }
        }

        // Stage IV (Lv 8+): Layered Feathered Anime Energy Wings
        if (level >= 8) {
            val wingSpan = (48f + (level.coerceAtMost(20) - 8) * 1.3f) * scale
            for (side in listOf(-1f, 1f)) {
                for (fIdx in 0 until 3) {
                    val spreadY = (-26f + fIdx * 13f) * scale
                    val spanFactor = 1f - fIdx * 0.14f
                    val wing = Path().apply {
                        moveTo(cx + side * 20f * scale, cy + 4f * scale)
                        quadTo(
                            cx + side * wingSpan * 0.72f * spanFactor,
                            cy + spreadY - 12f * scale,
                            cx + side * wingSpan * spanFactor,
                            cy + spreadY
                        )
                        quadTo(
                            cx + side * wingSpan * 0.68f * spanFactor,
                            cy + spreadY + 12f * scale,
                            cx + side * 18f * scale,
                            cy + 12f * scale
                        )
                        close()
                    }
                    fillPaint.shader = LinearGradient(
                        cx, cy - 25f * scale, cx + side * wingSpan, cy + 20f * scale,
                        withAlpha(auraColor, 190 - fIdx * 30), withAlpha(0xFF8A2BE2.toInt(), 50), Shader.TileMode.CLAMP
                    )
                    canvas.drawPath(wing, fillPaint)
                    fillPaint.shader = null
                }
            }
        }

        // 2. Semi-Realistic Anime Portrait Medallion
        val portraitRadius = 46f * scale
        val resId = resolveHeroDrawableRes(profile.characterClass, profile.bodyType)
        val rawPortrait = BitmapFactory.decodeResource(context.resources, resId)
        if (rawPortrait != null) {
            val shader = BitmapShader(rawPortrait, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val matrix = Matrix()
            val scaleFactor = (portraitRadius * 2f) / minOf(rawPortrait.width, rawPortrait.height).toFloat()
            val dx = cx - (rawPortrait.width * scaleFactor) / 2f
            val dy = cy - (rawPortrait.height * scaleFactor) / 2f
            matrix.setScale(scaleFactor, scaleFactor)
            matrix.postTranslate(dx, dy)
            shader.setLocalMatrix(matrix)

            fillPaint.shader = shader
            canvas.drawCircle(cx, cy, portraitRadius, fillPaint)
            fillPaint.shader = null
        }

        // Glowing Medallion Border
        strokePaint.color = if (level >= 10) 0xFFFACC15.toInt() else auraColor
        strokePaint.strokeWidth = 2f * scale
        canvas.drawCircle(cx, cy, portraitRadius, strokePaint)

        // Stage III (Lv 5+): Chest Core Glow
        if (level >= 5) {
            val coreY = cy + portraitRadius * 0.72f
            fillPaint.shader = RadialGradient(
                cx, coreY, 8f * scale,
                intArrayOf(Color.WHITE, auraColor, Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, coreY, 8f * scale, fillPaint)
            fillPaint.shader = null
        }

        // Stage V (Lv 10+): Sovereign Golden Crown
        if (level >= 10) {
            val crownY = cy - 52f * scale
            val crown = Path().apply {
                moveTo(cx - 12f * scale, crownY + 5f * scale)
                lineTo(cx - 9f * scale, crownY - 6f * scale)
                lineTo(cx - 3.5f * scale, crownY + 0.5f * scale)
                lineTo(cx, crownY - 9f * scale)
                lineTo(cx + 3.5f * scale, crownY + 0.5f * scale)
                lineTo(cx + 9f * scale, crownY - 6f * scale)
                lineTo(cx + 12f * scale, crownY + 5f * scale)
                close()
            }
            fillPaint.color = 0xFFFACC15.toInt()
            canvas.drawPath(crown, fillPaint)
        }

        // 3. Weapon Overlay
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
        val handX = cx + 44f * scale
        val handY = cy + 20f * scale
        when (weaponKey.uppercase()) {
            "DAGGERS" -> {
                for (s in listOf(-1f, 1f)) {
                    val hx = cx + s * 45f * scale
                    val blade = Path().apply {
                        moveTo(hx, handY)
                        lineTo(hx + s * 9f * scale, handY - 26f * scale)
                        lineTo(hx + s * 4f * scale, handY + 5f * scale)
                        close()
                    }
                    fillPaint.color = 0xFFE2E8F0.toInt()
                    canvas.drawPath(blade, fillPaint)
                    strokePaint.color = auraColor
                    strokePaint.strokeWidth = 1.5f * scale
                    canvas.drawPath(blade, strokePaint)
                }
            }
            "GREATSWORD" -> {
                val blade = Path().apply {
                    moveTo(handX - 3f * scale, handY + 12f * scale)
                    lineTo(handX + 13f * scale, handY - 40f * scale)
                    lineTo(handX + 20f * scale, handY - 34f * scale)
                    lineTo(handX + 4f * scale, handY + 12f * scale)
                    close()
                }
                fillPaint.color = 0xFF94A3B8.toInt()
                canvas.drawPath(blade, fillPaint)
                strokePaint.color = auraColor
                strokePaint.strokeWidth = 1.8f * scale
                canvas.drawPath(blade, strokePaint)
            }
            "HALBERD" -> {
                strokePaint.color = 0xFFCBD5E1.toInt()
                strokePaint.strokeWidth = 2.8f * scale
                canvas.drawLine(handX - 5f * scale, handY + 24f * scale, handX + 11f * scale, handY - 44f * scale, strokePaint)
                val tip = Path().apply {
                    moveTo(handX + 11f * scale, handY - 44f * scale)
                    lineTo(handX + 22f * scale, handY - 32f * scale)
                    lineTo(handX + 8f * scale, handY - 24f * scale)
                    close()
                }
                fillPaint.color = auraColor
                canvas.drawPath(tip, fillPaint)
            }
            "SCYTHE" -> {
                strokePaint.color = 0xFF1E293B.toInt()
                strokePaint.strokeWidth = 3.2f * scale
                canvas.drawLine(handX - 5f * scale, handY + 26f * scale, handX + 10f * scale, handY - 42f * scale, strokePaint)
                val crescent = Path().apply {
                    moveTo(handX + 10f * scale, handY - 42f * scale)
                    lineTo(handX - 16f * scale, handY - 38f * scale)
                    lineTo(handX - 24f * scale, handY - 23f * scale)
                    lineTo(handX + 6f * scale, handY - 32f * scale)
                    close()
                }
                fillPaint.color = auraColor
                canvas.drawPath(crescent, fillPaint)
            }
            else -> {
                fillPaint.color = withAlpha(auraColor, 160)
                canvas.drawCircle(cx - 42f * scale, handY, 6.5f * scale, fillPaint)
                canvas.drawCircle(cx + 42f * scale, handY, 6.5f * scale, fillPaint)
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

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
