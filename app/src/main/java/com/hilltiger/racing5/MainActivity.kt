package com.hilltiger.racing5

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.MotionEvent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import kotlin.math.*

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        setContentView(GameView())
    }

    inner class GameView : View(this@MainActivity) {

        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var speed = 0f
        private var distance = 0f
        private var gas = false
        private var brake = false

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val w = width.toFloat()
            val h = height.toFloat()

            canvas.drawColor(Color.rgb(110, 190, 245))

            p.color = Color.WHITE
            canvas.drawCircle(w * .8f, h * .16f, 35f, p)

            p.color = Color.rgb(80, 145, 105)
            for (i in 0..5) {
                val x = i * w / 4f - (distance * 0.15f % (w / 4f))
                canvas.drawCircle(x, h * .65f, h * .24f, p)
            }

            val ground = PathBuilder()
            ground.moveTo(0f, h * .75f)

            for (x in 0..w.toInt() step 5) {
                val y = h * .75f -
                    sin(((x + distance) * 0.006f).toDouble()).toFloat() * 55f
                ground.lineTo(x.toFloat(), y)
            }

            ground.lineTo(w, h)
            ground.lineTo(0f, h)
            ground.close()

            p.color = Color.rgb(85, 155, 55)
            canvas.drawPath(ground.path, p)

            val carX = w * .35f
            val carY = h * .68f

            p.color = Color.BLACK
            canvas.drawCircle(carX, carY + 25f, 25f, p)
            canvas.drawCircle(carX + 105f, carY + 25f, 25f, p)

            p.color = Color.LTGRAY
            canvas.drawCircle(carX, carY + 25f, 12f, p)
            canvas.drawCircle(carX + 105f, carY + 25f, 12f, p)

            p.color = Color.rgb(220, 35, 30)
            canvas.drawRoundRect(
                carX - 35f, carY - 30f,
                carX + 140f, carY + 15f,
                15f, 15f, p
            )

            p.color = Color.rgb(30, 65, 95)
            canvas.drawRect(
                carX + 20f, carY - 65f,
                carX + 95f, carY - 30f, p
            )

            p.color = Color.WHITE
            p.textSize = 32f
            canvas.drawText(
                "HILL TIGER RACING 5",
                25f, 45f, p
            )

            p.textSize = 24f
            canvas.drawText(
                "Скорость: ${speed.toInt()}",
                25f, 80f, p
            )

            drawButton(canvas, 40f, h - 95f, 150f, "ТОРМОЗ")
            drawButton(canvas, w - 190f, h - 95f, 150f, "ГАЗ")

            if (gas) speed = (speed + 0.12f).coerceAtMost(100f)
            else speed = (speed - 0.08f).coerceAtLeast(0f)

            if (brake) speed = (speed - 0.35f).coerceAtLeast(0f)

            distance += speed * 0.12f

            postInvalidateDelayed(16)
        }

        private fun drawButton(
            c: Canvas, x: Float, y: Float,
            width: Float, label: String
        ) {
            p.color = Color.argb(190, 30, 30, 30)
            c.drawRoundRect(x, y, x + width, y + 65f, 15f, 15f, p)
            p.color = Color.WHITE
            p.textSize = 22f
            c.drawText(label, x + 20f, y + 40f, p)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val x = event.x
            val y = event.y
            val w = width.toFloat()
            val h = height.toFloat()

            if (event.action == MotionEvent.ACTION_DOWN ||
                event.action == MotionEvent.ACTION_MOVE) {
                gas = x > w * .65f && y > h * .75f
                brake = x < w * .35f && y > h * .75f
            } else {
                gas = false
                brake = false
            }
            return true
        }
    }

    class PathBuilder {
        val path = android.graphics.Path()
        fun moveTo(x: Float, y: Float) = path.moveTo(x, y)
        fun lineTo(x: Float, y: Float) = path.lineTo(x, y)
        fun close() = path.close()
    }
}