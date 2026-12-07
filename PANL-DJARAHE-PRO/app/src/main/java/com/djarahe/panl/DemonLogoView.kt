package com.djarahe.panl

import android.content.Context
import android.view.View
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Color
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.LinearGradient
import android.graphics.Shader

class DemonLogoView(context: Context) : View(context) {

    private val p = Paint(3)

    private fun paint(color: Int, size: Float = 1f): Paint {
        return Paint(3).apply {
            this.color = color
            this.textSize = size
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        canvas.save()
        canvas.scale(w / 400f, h / 400f)

        p.shader = LinearGradient(
            0f, 0f, 400f, 400f,
            Color.BLACK, Color.rgb(90, 0, 12),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(
            RectF(4f, 4f, 396f, 396f),
            25f, 25f, p
        )
        p.shader = null

        // Red outer frame
        p.color = Color.RED
        p.style = Paint.Style.STROKE
        p.strokeWidth = 5f
        canvas.drawRoundRect(
            RectF(5f, 5f, 395f, 395f),
            25f, 25f, p
        )
        p.style = Paint.Style.FILL

        // Horns
        val horns = Path().apply {
            moveTo(125f, 145f)
            cubicTo(35f, 100f, 65f, 20f, 110f, 45f)
            lineTo(145f, 160f)
            moveTo(275f, 145f)
            cubicTo(365f, 100f, 335f, 20f, 290f, 45f)
            lineTo(255f, 160f)
        }
        p.color = Color.rgb(210, 20, 30)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 18f
        canvas.drawPath(horns, p)
        p.style = Paint.Style.FILL

        // Demon hood
        val hood = Path().apply {
            moveTo(90f, 145f)
            lineTo(200f, 65f)
            lineTo(310f, 145f)
            lineTo(335f, 285f)
            lineTo(65f, 285f)
            close()
        }
        p.color = Color.rgb(25, 20, 25)
        canvas.drawPath(hood, p)

        // Face
        val face = Path().apply {
            moveTo(115f, 145f)
            lineTo(285f, 145f)
            lineTo(260f, 255f)
            lineTo(200f, 300f)
            lineTo(140f, 255f)
            close()
        }
        p.color = Color.rgb(45, 10, 15)
        canvas.drawPath(face, p)

        // Glowing eyes
        p.setShadowLayer(18f, 0f, 0f, Color.RED)
        p.color = Color.RED
        canvas.drawOval(135f, 185f, 185f, 205f, p)
        canvas.drawOval(215f, 185f, 265f, 205f, p)
        p.clearShadowLayer()

        // Crown
        val crown = Path().apply {
            moveTo(125f, 75f)
            lineTo(110f, 25f)
            lineTo(160f, 55f)
            lineTo(200f, 12f)
            lineTo(240f, 55f)
            lineTo(290f, 25f)
            lineTo(275f, 75f)
            close()
        }
        p.color = Color.rgb(220, 160, 25)
        canvas.drawPath(crown, p)
        p.color = Color.RED
        canvas.drawCircle(200f, 55f, 8f, p)

        // Name
        p.color = Color.WHITE
        p.textAlign = Paint.Align.CENTER
        p.textSize = 42f
        canvas.drawText("PANL", 200f, 325f, p)

        p.color = Color.RED
        p.textSize = 39f
        canvas.drawText("DJARAHE", 200f, 365f, p)

        p.color = Color.WHITE
        p.textSize = 23f
        canvas.drawText("PRO", 200f, 390f, p)

        canvas.restore()
    }
}
