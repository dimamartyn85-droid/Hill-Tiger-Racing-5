
package com.hilltiger.racing5

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.MotionEvent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.content.Context
import kotlin.math.*

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        setContentView(GameView())
    }

    inner class GameView : View(this@MainActivity) {

        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val prefs = getSharedPreferences("tiger_garage", Context.MODE_PRIVATE)

        private var garage = true
        private var mapSelect = false
        private var selectedMap = 0

        private var gas = false
        private var brake = false
        private var finished = false

        private var coins = 250
        private var engine = 0
        private var wheels = 0
        private var suspension = 0
        private var tank = 0

        private var speed = 0f
        private var distance = 0f
        private var carY = 0f
        private var velocityY = 0f
        private var carAngle = 0f
        private var angularVelocity = 0f
        private var wheelRotation = 0f
        private var fuel = 100f
        private var initialized = false
        private var airborne = false
        private var rewardedDistance = 0

        private val wheelRadius = 25f

        private val mapNames = arrayOf(
            "ПУСТЫНЯ",
            "СНЕЖНЫЕ ГОРЫ",
            "ЗЕЛЁНЫЙ ЛЕС",
            "ТРОПИКИ",
            "ВУЛКАН",
            "ФЕРМА",
            "НОЧНАЯ ДОЛИНА",
            "КРАСНЫЙ КАНЬОН",
            "ОСЕННИЙ ЛЕС",
            "ПОБЕРЕЖЬЕ"
        )

        private val mapDescriptions = arrayOf(
            "Песчаные холмы",
            "Снег и склоны",
            "Лесные дороги",
            "Пальмы и острова",
            "Огненные горы",
            "Зелёные поля",
            "Ночная поездка",
            "Красные скалы",
            "Золотые деревья",
            "Холмы у моря"
        )

        init {
            coins = prefs.getInt("coins", 250)
            engine = prefs.getInt("engine", 0)
            wheels = prefs.getInt("wheels", 0)
            suspension = prefs.getInt("suspension", 0)
            tank = prefs.getInt("tank", 0)
            selectedMap = prefs.getInt("selected_map", 0).coerceIn(0, 9)
        }

        private fun save() {
            prefs.edit()
                .putInt("coins", coins)
                .putInt("engine", engine)
                .putInt("wheels", wheels)
                .putInt("suspension", suspension)
                .putInt("tank", tank)
                .putInt("selected_map", selectedMap)
                .apply()
        }

        private fun color(c: Int) {
            p.color = c
            p.shader = null
            p.style = Paint.Style.FILL
        }

        private fun text(
            c: Canvas,
            value: String,
            x: Float,
            y: Float,
            size: Float,
            col: Int = Color.WHITE
        ) {
            color(col)
            p.textSize = size
            p.typeface = Typeface.DEFAULT_BOLD
            c.drawText(value, x, y, p)
        }

        // У каждой карты собственный рельеф
        private fun groundY(x: Float, h: Float): Float {
            val a: Float
            val b: Float
            val f1: Float
            val f2: Float

            when (selectedMap) {
                0 -> { a = 38f; b = 22f; f1 = 0.008f; f2 = 0.003f }
                1 -> { a = 65f; b = 38f; f1 = 0.011f; f2 = 0.005f }
                2 -> { a = 30f; b = 18f; f1 = 0.007f; f2 = 0.003f }
                3 -> { a = 43f; b = 24f; f1 = 0.009f; f2 = 0.004f }
                4 -> { a = 58f; b = 34f; f1 = 0.012f; f2 = 0.005f }
                5 -> { a = 25f; b = 17f; f1 = 0.006f; f2 = 0.003f }
                6 -> { a = 48f; b = 28f; f1 = 0.009f; f2 = 0.004f }
                7 -> { a = 70f; b = 35f; f1 = 0.012f; f2 = 0.004f }
                8 -> { a = 34f; b = 25f; f1 = 0.008f; f2 = 0.004f }
                else -> { a = 32f; b = 20f; f1 = 0.007f; f2 = 0.003f }
            }

            return h * 0.76f -
                    sin(x * f1) * a -
                    sin(x * f2) * b
        }

        private fun upgradeCost(level: Int, base: Int): Int {
            return base * (level + 1)
        }

        private fun buyUpgrade(type: Int) {
            val level = when (type) {
                0 -> engine
                1 -> wheels
                2 -> suspension
                else -> tank
            }

            if (level >= 5) return

            val base = when (type) {
                0 -> 100
                1 -> 120
                2 -> 110
                else -> 90
            }

            val cost = upgradeCost(level, base)
            if (coins < cost) return

            coins -= cost

            when (type) {
                0 -> engine++
                1 -> wheels++
                2 -> suspension++
                3 -> tank++
            }

            save()
            invalidate()
        }

        private fun drawCar(
            canvas: Canvas,
            x: Float,
            y: Float,
            scale: Float,
            angle: Float
        ) {
            canvas.save()
            canvas.translate(x, y)
            canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
            canvas.scale(scale, scale)

            for (wx in listOf(-55f, 55f)) {
                color(Color.rgb(25, 25, 28))
                canvas.drawCircle(wx, 22f, wheelRadius, p)

                color(Color.rgb(75, 75, 80))
                canvas.drawCircle(wx, 22f, 17f, p)

                color(Color.LTGRAY)
                canvas.drawCircle(wx, 22f, 9f, p)

                color(Color.WHITE)
                canvas.drawCircle(wx - 3f, 19f, 3f, p)
            }

            p.color = Color.DKGRAY
            p.strokeWidth = 6f
            p.style = Paint.Style.STROKE
            canvas.drawLine(-55f, 0f, -55f, 22f, p)
            canvas.drawLine(55f, 0f, 55f, 22f, p)
            p.style = Paint.Style.FILL

            color(Color.rgb(195, 30, 25))
            canvas.drawRoundRect(-85f, -25f, 85f, 12f, 15f, 15f, p)

            color(Color.rgb(245, 65, 35))
            canvas.drawRoundRect(-65f, -40f, 58f, -5f, 13f, 13f, p)

            val cabin = Path()
            cabin.moveTo(-48f, -36f)
            cabin.lineTo(-25f, -68f)
            cabin.lineTo(38f, -68f)
            cabin.lineTo(65f, -36f)
            cabin.close()

            color(Color.rgb(225, 50, 30))
            canvas.drawPath(cabin, p)

            val glass = Path()
            glass.moveTo(-20f, -62f)
            glass.lineTo(32f, -62f)
            glass.lineTo(52f, -41f)
            glass.lineTo(-36f, -41f)
            glass.close()

            color(Color.rgb(65, 135, 175))
            canvas.drawPath(glass, p)

            color(Color.rgb(255, 245, 165))
            canvas.drawRoundRect(68f, -18f, 84f, -5f, 5f, 5f, p)

            canvas.restore()
        }

        private fun drawGarage(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()

            p.shader = LinearGradient(
                0f, 0f, 0f, h,
                Color.rgb(35, 55, 85),
                Color.rgb(12, 20, 35),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, p)
            p.shader = null

            color(Color.rgb(45, 65, 85))
            canvas.drawRect(0f, h * 0.64f, w, h, p)

            color(Color.rgb(30, 40, 55))
            canvas.drawRect(0f, h * 0.78f, w, h, p)

            text(canvas, "🐯 HILL TIGER GARAGE", 22f, 38f, 27f)

            color(Color.rgb(90, 65, 20))
            canvas.drawRoundRect(w - 180f, 12f, w - 18f, 48f, 15f, 15f, p)

            text(
                canvas, "🟡 $coins",
                w - 162f, 38f, 21f,
                Color.rgb(255, 220, 75)
            )

            text(canvas, "ТВОЯ МАШИНА", w * 0.64f, 85f, 18f)
            drawCar(canvas, w * 0.76f, h * 0.46f, 1.15f, 0f)

            text(canvas, "ДВИГАТЕЛЬ: ${engine * 10}%", w * 0.64f, h * 0.65f, 15f)
            text(canvas, "СКОРОСТЬ: ${100 + engine * 15}", w * 0.64f, h * 0.72f, 15f)

            val cardW = w * 0.27f
            val cardH = 57f
            val left = 20f
            val right = left + cardW + 12f
            val row1 = h * 0.42f
            val row2 = row1 + cardH + 10f

            drawUpgrade(canvas, left, row1, cardW, cardH, "ДВИГАТЕЛЬ", engine, 100)
            drawUpgrade(canvas, right, row1, cardW, cardH, "КОЛЁСА", wheels, 120)
            drawUpgrade(canvas, left, row2, cardW, cardH, "ПОДВЕСКА", suspension, 110)
            drawUpgrade(canvas, right, row2, cardW, cardH, "ТОПЛИВНЫЙ БАК", tank, 90)

            color(Color.rgb(35, 165, 70))
            canvas.drawRoundRect(w * 0.65f, h * 0.80f, w - 20f, h - 15f, 15f, 15f, p)

            text(canvas, "▶ ВЫБРАТЬ КАРТУ", w * 0.665f, h * 0.80f + 32f, 20f)

            text(canvas, "МАКС. УРОВЕНЬ: 5", 22f, h - 8f, 13f, Color.LTGRAY)
        }

        private fun drawUpgrade(
            canvas: Canvas,
            x: Float,
            y: Float,
            width: Float,
            height: Float,
            title: String,
            level: Int,
            base: Int
        ) {
            color(Color.rgb(50, 65, 85))
            canvas.drawRoundRect(x, y, x + width, y + height, 10f, 10f, p)

            text(canvas, title, x + 10f, y + 20f, 14f)
            text(canvas, "УРОВЕНЬ $level/5", x + 10f, y + 42f, 12f, Color.rgb(150, 220, 255))

            val cost = upgradeCost(level, base)
            val buttonText = if (level >= 5) "MAX" else "🟡 $cost"

            color(if (level >= 5) Color.rgb(65, 110, 75) else Color.rgb(35, 135, 75))
            canvas.drawRoundRect(x + width - 78f, y + 9f, x + width - 7f, y + height - 8f, 8f, 8f, p)

            text(canvas, buttonText, x + width - 73f, y + 34f, 12f)

            for (i in 0 until 5) {
                color(if (i < level) Color.rgb(255, 205, 45) else Color.rgb(80, 90, 105))
                canvas.drawCircle(x + 12f + i * 13f, y + height - 6f, 4f, p)
            }
        }

        // Экран выбора десяти миров
        private fun drawMapSelect(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()

            p.shader = LinearGradient(
                0f, 0f, 0f, h,
                Color.rgb(25, 65, 100),
                Color.rgb(10, 20, 38),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, p)
            p.shader = null

            text(canvas, "ВЫБЕРИ МИР", 22f, 38f, 27f)
            text(canvas, "Доступно 10 карт", 22f, 61f, 14f, Color.LTGRAY)

            val cardW = (w - 52f) / 5f
            val cardH = 73f
            val gap = 8f

            for (i in 0 until 10) {
                val col = i % 5
                val row = i / 5
                val x = 18f + col * (cardW + gap)
                val y = 82f + row * 82f

                val selected = selectedMap == i

                val cardColor = when (i) {
                    0 -> Color.rgb(160, 105, 45)
                    1 -> Color.rgb(90, 145, 190)
                    2 -> Color.rgb(45, 125, 65)
                    3 -> Color.rgb(30, 145, 125)
                    4 -> Color.rgb(150, 55, 35)
                    5 -> Color.rgb(100, 145, 65)
                    6 -> Color.rgb(45, 50, 100)
                    7 -> Color.rgb(155, 75, 50)
                    8 -> Color.rgb(165, 105, 35)
                    else -> Color.rgb(40, 115, 150)
                }

                color(if (selected) Color.rgb(255, 205, 55) else Color.rgb(70, 85, 105))
                canvas.drawRoundRect(x - 2f, y - 2f, x + cardW + 2f, y + cardH + 2f, 11f, 11f, p)

                color(cardColor)
                canvas.drawRoundRect(x, y, x + cardW, y + cardH, 10f, 10f, p)

                text(canvas, "${i + 1}. ${mapNames[i]}", x + 7f, y + 24f, 11f)
                text(canvas, mapDescriptions[i], x + 7f, y + 45f, 9f, Color.WHITE)

                if (selected) {
                    text(canvas, "ВЫБРАНО", x + 7f, y + 63f, 9f, Color.YELLOW)
                }
            }

            color(Color.rgb(35, 165, 70))
            canvas.drawRoundRect(w * 0.34f, h - 49f, w * 0.66f, h - 8f, 12f, 12f, p)
            text(canvas, "НАЧАТЬ ГОНКУ ▶", w * 0.365f, h - 21f, 17f)
        }

        private fun updatePhysics(w: Float, h: Float) {
            val dt = 0.016f
            val carX = w * 0.34f

            if (!initialized) {
                carY = groundY(carX + distance, h) - 47f
                initialized = true
            }

            val maxSpeed = 550f + engine * 65f
            val acceleration = 270f + engine * 45f
            val grip = 1f + wheels * 0.12f

            if (gas && fuel > 0f) {
                speed += acceleration * grip * dt
                fuel -= (5f - tank * 0.55f) * dt
            } else {
                speed -= 28f * dt
            }

            if (brake) speed -= 420f * dt

            speed = speed.coerceIn(0f, maxSpeed)
            fuel = fuel.coerceAtLeast(0f)

            distance += speed * dt
            wheelRotation += speed * dt / wheelRadius

            val cosA = cos(carAngle)
            val sinA = sin(carAngle)

            val rearX = carX - 55f * cosA - 22f * sinA
            val rearY = carY - 55f * sinA + 22f * cosA

            val frontX = carX + 55f * cosA - 22f * sinA
            val frontY = carY + 55f * sinA + 22f * cosA

            val rearGround = groundY(rearX + distance, h)
            val frontGround = groundY(frontX + distance, h)

            val rearPen = (rearY + wheelRadius - rearGround).coerceAtLeast(0f)
            val frontPen = (frontY + wheelRadius - frontGround).coerceAtLeast(0f)

            val spring = 75f + suspension * 12f
            val damping = 13f + suspension * 1.8f

            val rearForce = (rearPen * spring - velocityY * damping).coerceIn(0f, 5000f)
            val frontForce = (frontPen * spring - velocityY * damping).coerceIn(0f, 5000f)

            val rearContact = rearPen > 0f
            val frontContact = frontPen > 0f

            airborne = !rearContact && !frontContact

            val accelerationY = 1450f - (rearForce + frontForce) * 0.5f
            velocityY += accelerationY * dt
            carY += velocityY * dt

            if (airborne) {
                if (gas) angularVelocity += 3.8f * dt
                if (brake) angularVelocity -= 3.8f * dt
                angularVelocity *= 0.997f
            } else {
                val slope = atan2(
                    groundY(frontX + distance, h) - groundY(rearX + distance, h),
                    110f
                )

                angularVelocity += (slope - carAngle).coerceIn(-1.2f, 1.2f) * 9f * dt
                angularVelocity += (rearForce - frontForce) * 0.00045f * dt
                angularVelocity *= 0.94f
                carAngle = carAngle.coerceIn(-1.3f, 1.3f)
            }

            carAngle += angularVelocity * dt

            if (carY > h + 200f) {
                carY = groundY(carX + distance, h) - 47f
                velocityY = 0f
                angularVelocity = 0f
                carAngle = 0f
            }

            val newReward = (distance / 500f).toInt()
            if (newReward > rewardedDistance) {
                coins += (newReward - rewardedDistance) * 10
                rewardedDistance = newReward
                save()
            }

            if (fuel <= 0f) {
                finished = true
                speed = 0f
            }
        }

        private fun drawGame(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()

            val skyTop = when (selectedMap) {
                1 -> Color.rgb(75, 135, 190)
                4 -> Color.rgb(100, 45, 35)
                6 -> Color.rgb(15, 20, 65)
                7 -> Color.rgb(170, 90, 60)
                9 -> Color.rgb(65, 160, 200)
                else -> Color.rgb(65, 165, 240)
            }

            val skyBottom = when (selectedMap) {
                1 -> Color.rgb(210, 235, 250)
                4 -> Color.rgb(230, 105, 45)
                6 -> Color.rgb(35, 35, 85)
                7 -> Color.rgb(235, 155, 100)
                9 -> Color.rgb(190, 230, 240)
                else -> Color.rgb(195, 230, 250)
            }

            p.shader = LinearGradient(0f, 0f, 0f, h, skyTop, skyBottom, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, p)
            p.shader = null

            if (selectedMap != 6) {
                color(if (selectedMap == 4) Color.rgb(255, 130, 45) else Color.rgb(255, 239, 145))
                canvas.drawCircle(w * 0.82f, h * 0.18f, 39f, p)
            } else {
                color(Color.rgb(235, 235, 210))
                canvas.drawCircle(w * 0.82f, h * 0.18f, 30f, p)
            }

            // Облака
            if (selectedMap != 6) {
                for (i in 0..5) {
                    val x = (
                        (i * 230f - distance * 0.12f) %
                                (w + 300f) + w + 300f
                        ) % (w + 300f) - 100f

                    val y = h * (0.18f + (i % 3) * 0.09f)

                    color(Color.WHITE)
                    canvas.drawCircle(x, y, 24f, p)
                    canvas.drawCircle(x + 25f, y - 10f, 30f, p)
                    canvas.drawCircle(x + 53f, y, 23f, p)
                }
            }

            // Дальние горы
            val mountain = Path()
            mountain.moveTo(0f, h * 0.68f)

            for (x in 0..w.toInt() step 8) {
                val y = h * 0.57f +
                        sin((x + distance * 0.08f) * 0.004f) * 65f +
                        sin((x + distance * 0.08f) * 0.009f) * 25f
                mountain.lineTo(x.toFloat(), y)
            }

            mountain.lineTo(w, h)
            mountain.lineTo(0f, h)
            mountain.close()

            val mountainColor = when (selectedMap) {
                0 -> Color.rgb(190, 140, 80)
                1 -> Color.rgb(125, 160, 185)
                2, 8 -> Color.rgb(65, 115, 75)
                3 -> Color.rgb(45, 135, 110)
                4 -> Color.rgb(100, 55, 50)
                5 -> Color.rgb(115, 150, 80)
                6 -> Color.rgb(40, 45, 100)
                7 -> Color.rgb(150, 75, 55)
                9 -> Color.rgb(75, 140, 160)
                else -> Color.rgb(95, 155, 175)
            }

            color(mountainColor)
            canvas.drawPath(mountain, p)

            // Земля
            val ground = Path()
            ground.moveTo(0f, h * 0.76f)

            for (x in 0..w.toInt() step 4) {
                ground.lineTo(x.toFloat(), groundY(x + distance, h))
            }

            ground.lineTo(w, h)
            ground.lineTo(0f, h)
            ground.close()

            val groundColor = when (selectedMap) {
                0 -> Color.rgb(190, 130, 55)
                1 -> Color.rgb(210, 225, 235)
                2 -> Color.rgb(90, 70, 45)
                3 -> Color.rgb(155, 115, 65)
                4 -> Color.rgb(65, 50, 45)
                5 -> Color.rgb(115, 90, 55)
                6 -> Color.rgb(55, 55, 75)
                7 -> Color.rgb(150, 75, 50)
                8 -> Color.rgb(115, 75, 45)
                9 -> Color.rgb(175, 140, 90)
                else -> Color.rgb(125, 78, 42)
            }

            color(groundColor)
            canvas.drawPath(ground, p)

            // Поверхность дороги
            val grass = Path()
            for (x in 0..w.toInt() step 4) {
                val y = groundY(x + distance, h)
                if (x == 0) grass.moveTo(0f, y)
                else grass.lineTo(x.toFloat(), y)
            }

            val surfaceColor = when (selectedMap) {
                0 -> Color.rgb(225, 175, 85)
                1 -> Color.WHITE
                2 -> Color.rgb(55, 155, 55)
                3 -> Color.rgb(55, 175, 105)
                4 -> Color.rgb(110, 65, 45)
                5 -> Color.rgb(100, 175, 55)
                6 -> Color.rgb(85, 85, 125)
                7 -> Color.rgb(190, 95, 60)
                8 -> Color.rgb(190, 130, 45)
                9 -> Color.rgb(70, 165, 125)
                else -> Color.rgb(65, 185, 55)
            }

            color(surfaceColor)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 13f
            canvas.drawPath(grass, p)
            p.style = Paint.Style.FILL

            // Деревья в лесных мирах
            if (selectedMap == 2 || selectedMap == 8 || selectedMap == 5) {
                for (i in 0..8) {
                    val tx = ((i * 145f - distance * 0.25f) % (w + 200f) + w + 200f) % (w + 200f) - 80f
                    val ty = h * 0.56f

                    color(Color.rgb(85, 55, 30))
                    canvas.drawRect(tx - 5f, ty, tx + 5f, ty + 55f, p)

                    color(if (selectedMap == 8) Color.rgb(210, 115, 30) else Color.rgb(35, 115, 45))
                    canvas.drawCircle(tx, ty - 12f, 25f, p)
                    canvas.drawCircle(tx - 16f, ty + 2f, 17f, p)
                    canvas.drawCircle(tx + 16f, ty + 2f, 17f, p)
                }
            }

            // Море на побережье
            if (selectedMap == 9) {
                color(Color.rgb(35, 135, 195))
                canvas.drawRect(0f, h * 0.68f, w, h * 0.76f, p)
            }

            val carX = w * 0.34f
            drawCar(canvas, carX, carY, 1f, carAngle)

            text(canvas, "HILL TIGER RACING 5", 22f, 35f, 25f)
            text(canvas, mapNames[selectedMap], 22f, 58f, 16f, Color.YELLOW)
            text(canvas, "SPEED: ${speed.toInt()}", 22f, 85f, 18f)
            text(canvas, "COINS: $coins", 22f, 110f, 17f)

            color(Color.argb(150, 20, 25, 30))
            canvas.drawRoundRect(22f, 120f, 210f, 138f, 8f, 8f, p)

            color(if (fuel > 25f) Color.rgb(60, 210, 80) else Color.rgb(235, 65, 45))
            canvas.drawRoundRect(
                22f, 120f,
                22f + 188f * fuel / (100f + tank * 25f),
                138f, 8f, 8f, p
            )

            text(canvas, "FUEL", 220f, 136f, 14f)

            color(Color.rgb(40, 65, 90))
            canvas.drawRoundRect(w - 130f, 15f, w - 15f, 55f, 10f, 10f, p)
            text(canvas, "ГАРАЖ", w - 117f, 42f, 17f)

            drawButton(canvas, 35f, h - 92f, 155f, "ТОРМОЗ")
            drawButton(canvas, w - 190f, h - 92f, 155f, "ГАЗ")

            if (airborne) {
                text(canvas, "В ПОЛЁТЕ!", w * 0.44f, 45f, 22f, Color.YELLOW)
            }

            if (finished) {
                color(Color.argb(210, 15, 25, 40))
                canvas.drawRect(0f, 0f, w, h, p)

                text(canvas, "ТОПЛИВО ЗАКОНЧИЛОСЬ!", w * 0.25f, h * 0.40f, 27f)
                text(canvas, "Дистанция: ${distance.toInt()} м", w * 0.35f, h * 0.52f, 22f)
                text(canvas, "Награда сохранена!", w * 0.37f, h * 0.62f, 19f, Color.YELLOW)
                text(canvas, "НАЖМИ, ЧТОБЫ ВЕРНУТЬСЯ В ГАРАЖ", w * 0.20f, h * 0.78f, 18f)
            }
        }

        private fun drawButton(
            c: Canvas,
            x: Float,
            y: Float,
            width: Float,
            label: String
        ) {
            color(Color.argb(190, 25, 30, 35))
            c.drawRoundRect(x, y, x + width, y + 65f, 18f, 18f, p)

            color(Color.WHITE)
            p.textSize = 22f
            p.typeface = Typeface.DEFAULT_BOLD
            c.drawText(label, x + 22f, y + 41f, p)
        }

        private fun startRace() {
            garage = false
            mapSelect = false
            finished = false
            gas = false
            brake = false
            speed = 0f
            distance = 0f
            velocityY = 0f
            carAngle = 0f
            angularVelocity = 0f
            wheelRotation = 0f
            fuel = 100f + tank * 25f
            rewardedDistance = 0
            initialized = false
            save()
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            when {
                garage -> drawGarage(canvas)
                mapSelect -> drawMapSelect(canvas)
                else -> {
                    if (!finished) {
                        updatePhysics(width.toFloat(), height.toFloat())
                    }
                    drawGame(canvas)
                }
            }

            postInvalidateDelayed(16)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val x = event.x
            val y = event.y
            val w = width.toFloat()
            val h = height.toFloat()

            if (event.actionMasked == MotionEvent.ACTION_UP) {

                if (garage) {
                    val cardW = w * 0.27f
                    val left = 20f
                    val right = left + cardW + 12f
                    val row1 = h * 0.42f
                    val row2 = row1 + 67f

                    if (y in row1..(row1 + 57f)) {
                        if (x in left..(left + cardW)) buyUpgrade(0)
                        else if (x in right..(right + cardW)) buyUpgrade(1)
                    }

                    if (y in row2..(row2 + 57f)) {
                        if (x in left..(left + cardW)) buyUpgrade(2)
                        else if (x in right..(right + cardW)) buyUpgrade(3)
                    }

                    if (x > w * 0.65f && y > h * 0.78f) {
                        garage = false
                        mapSelect = true
                        invalidate()
                    }

                } else if (mapSelect) {

                    val cardW = (w - 52f) / 5f
                    val cardH = 73f
                    val gap = 8f

                    for (i in 0 until 10) {
                        val col = i % 5
                        val row = i / 5
                        val cardX = 18f + col * (cardW + gap)
                        val cardY = 82f + row * 82f

                        if (x >= cardX && x <= cardX + cardW &&
                            y >= cardY && y <= cardY + cardH) {
                            selectedMap = i
                            save()
                            invalidate()
                            return true
                        }
                    }

                    if (y >= h - 55f && x > w * 0.30f && x < w * 0.70f) {
                        startRace()
                    }

                } else if (finished) {
                    garage = true
                    mapSelect = false
                    invalidate()

                } else if (x > w - 140f && y < 70f) {
                    garage = true
                    mapSelect = false
                    gas = false
                    brake = false
                    save()
                    invalidate()
                }

                gas = false
                brake = false
                return true
            }

            if (!garage && !mapSelect && !finished) {
                if (event.actionMasked == MotionEvent.ACTION_DOWN ||
                    event.actionMasked == MotionEvent.ACTION_MOVE) {
                    gas = x > w * 0.65f && y > h * 0.75f
                    brake = x < w * 0.35f && y > h * 0.75f
                }
            }

            return true
        }
    }
}
