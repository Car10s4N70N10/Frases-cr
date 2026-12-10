package br.com.crsoftware.frases

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Fundo do cartão da frase do dia: céu em gradiente escuro com sol,
 * montanhas e lago estilizados, desenhado no app (sem foto externa).
 */
class QuoteBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // Céu: gradiente do azul escuro ao laranja do pôr do sol.
        val sky = LinearGradient(
            0f, 0f, 0f, h * 0.62f,
            intArrayOf(Color.parseColor("#0B1E3A"), Color.parseColor("#274B73"), Color.parseColor("#C96A1E")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h * 0.62f, paint)
        paint.shader = null

        // Sol.
        paint.color = Color.parseColor("#FFD27A")
        canvas.drawCircle(w * 0.72f, h * 0.30f, w * 0.09f, paint)
        paint.color = Color.parseColor("#FFE9B8")
        canvas.drawCircle(w * 0.72f, h * 0.30f, w * 0.06f, paint)

        // Montanhas ao fundo (mais claras, longe).
        paint.color = Color.parseColor("#3A5A80")
        val far = Path().apply {
            moveTo(0f, h * 0.62f)
            lineTo(w * 0.18f, h * 0.34f)
            lineTo(w * 0.38f, h * 0.62f)
            lineTo(w * 0.58f, h * 0.40f)
            lineTo(w * 0.82f, h * 0.62f)
            lineTo(w, h * 0.50f)
            lineTo(w, h * 0.62f)
            close()
        }
        canvas.drawPath(far, paint)

        // Montanhas na frente (mais escuras, perto).
        paint.color = Color.parseColor("#1E3A52")
        val near = Path().apply {
            moveTo(0f, h * 0.62f)
            lineTo(w * 0.28f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.62f)
            lineTo(w * 0.74f, h * 0.47f)
            lineTo(w, h * 0.62f)
            close()
        }
        canvas.drawPath(near, paint)

        // Lago: gradiente escuro com reflexo do sol.
        val lake = LinearGradient(
            0f, h * 0.62f, 0f, h,
            intArrayOf(Color.parseColor("#16324A"), Color.parseColor("#0A1826")),
            null, Shader.TileMode.CLAMP
        )
        paint.shader = lake
        canvas.drawRect(0f, h * 0.62f, w, h, paint)
        paint.shader = null

        // Reflexo do sol na água.
        paint.color = Color.parseColor("#E8A94F")
        var y = h * 0.66f
        var rw = w * 0.16f
        while (y < h * 0.96f) {
            val cx = w * 0.72f
            canvas.drawRect(cx - rw / 2, y, cx + rw / 2, y + h * 0.012f, paint)
            rw *= 1.18f
            y += h * 0.055f
        }

        // Sombra suave embaixo para o texto ficar legível.
        val shade = LinearGradient(
            0f, h * 0.55f, 0f, h,
            intArrayOf(Color.TRANSPARENT, Color.argb(140, 0, 0, 0)),
            null, Shader.TileMode.CLAMP
        )
        paint.shader = shade
        canvas.drawRect(0f, h * 0.55f, w, h, paint)
        paint.shader = null
    }
}
