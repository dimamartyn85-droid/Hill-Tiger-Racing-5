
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
import android.graphics.RadialGradient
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

        private data class CarData(
            val name: String,
            val price: Int,
            val maxSpeed: Float,
            val acceleration: Float,
            val grip: Float,
            val color: Int
        )

        private val cars = arrayOf(
            CarData("TIGER BUGGY", 0, 550f, 270f, 1.00f, Color.rgb(244, 145, 35)),
            CarData("MONSTER", 500, 600f, 290f, 1.05f, Color.rgb(220, 55, 45)),
            CarData("THUNDER", 1000, 680f, 320f, 1.18f, Color.rgb(45, 130, 220)),
            CarData("TIGER X", 2000, 720f, 340f, 1.22f, Color.rgb(35, 35, 42)),
            CarData("JUNGLE", 2800, 660f, 325f, 1.35f, Color.rgb(45, 155, 65)),
            CarData("SANDSTORM", 3500, 700f, 350f, 1.12f, Color.rgb(210, 155, 65)),
            CarData("ICE BEAST", 4200, 710f, 335f, 1.28f, Color.rgb(100, 205, 235)),
            CarData("PHANTOM", 5000, 760f, 350f, 1.20f, Color.rgb(110, 90, 170)),
            CarData("RAPTOR", 6000, 790f, 370f, 1.30f, Color.rgb(65, 75, 85)),
            CarData("FIRE TIGER", 7000, 800f, 385f, 1.25f, Color.rgb(235, 75, 25)),
            CarData("BLIZZARD", 8000, 780f, 370f, 1.42f, Color.rgb(225, 240, 255)),
            CarData("TITAN", 10000, 820f, 400f, 1.48f, Color.rgb(100, 105, 115)),
            CarData("GOLDEN TIGER", 12000, 850f, 410f, 1.38f, Color.rgb(245, 185, 35)),
            CarData("NEON X", 15000, 900f, 430f, 1.50f, Color.rgb(35, 230, 210)),
            CarData("TIGER LEGEND", 20000, 950f, 460f, 1.60f, Color.rgb(245, 80, 155))
        )

        // Выбранная машина и машина, которую сейчас просматриваем в гараже
        private var selectedCar = 0
        private var previewCar = 0

        // Битовая маска купленных автомобилей
        private var ownedCars = 1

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
        private var animationTime = 0f

        private val wheelRadius = 25f

        private val mapNames = arrayOf(
            "ПУСТЫНЯ", "СНЕЖНЫЕ ГОРЫ", "ЗЕЛЁНЫЙ ЛЕС",
            "ТРОПИКИ", "ВУЛКАН", "ФЕРМА",
            "НОЧНАЯ ДОЛИНА", "КРАСНЫЙ КАНЬОН",
            "ОСЕННИЙ ЛЕС", "ПОБЕРЕЖЬЕ"
        )

        private val mapDescriptions = arrayOf(
            "Песчаные холмы", "Снег и склоны",
            "Лесные дороги", "Пальмы и острова",
            "Огненные горы", "Зелёные поля",
            "Ночная поездка", "Красные скалы",
            "Золотые деревья", "Холмы у моря"
        )

        init {
            coins = prefs.getInt("coins", 250)
            engine = prefs.getInt("engine", 0).coerceIn(0, 5)
            wheels = prefs.getInt("wheels", 0).coerceIn(0, 5)
            suspension = prefs.getInt("suspension", 0).coerceIn(0, 5)
            tank = prefs.getInt("tank", 0).coerceIn(0, 5)
            selectedMap = prefs.getInt("selected_map", 0).coerceIn(0, 9)

            selectedCar = prefs.getInt("selected_car", 0).coerceIn(0, cars.lastIndex)
            previewCar = selectedCar
            ownedCars = prefs.getInt("owned_cars", 1) or 1
        }

        private fun save() {
            prefs.edit()
                .putInt("coins", coins)
                .putInt("engine", engine)
                .putInt("wheels", wheels)
                .putInt("suspension", suspension)
                .putInt("tank", tank)
                .putInt("selected_map", selectedMap)
                .putInt("selected_car", selectedCar)
                .putInt("owned_cars", ownedCars)
                .apply()
        }

        private fun isCarOwned(index: Int): Boolean {
            return (ownedCars and (1 shl index)) != 0
        }

        private fun changeCar(direction: Int) {
            previewCar = (previewCar + direction + cars.size) % cars.size
            invalidate()
        }

        private fun buyOrSelectCar() {
            val car = cars[previewCar]

            if (isCarOwned(previewCar)) {
                selectedCar = previewCar
                save()
                invalidate()
                return
            }

            if (coins >= car.price) {
                coins -= car.price
                ownedCars = ownedCars or (1 shl previewCar)
                selectedCar = previewCar
                save()
                invalidate()
            }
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

        private fun gradientRect(
            canvas: Canvas,
            left: Float,
            top: Float,
            right: Float,
            bottom: Float,
            topColor: Int,
            bottomColor: Int,
            radius: Float
        ) {
            p.shader = LinearGradient(
                left, top, left, bottom,
                topColor, bottomColor,
                Shader.TileMode.CLAMP
            )
            p.style = Paint.Style.FILL
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, p)
            p.shader = null
        }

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

        // Машина меняет цвет в зависимости от выбранного автомобиля
        private fun drawCar(
            canvas: Canvas,
            x: Float,
            y: Float,
            scale: Float,
            angle: Float,
            bodyColor: Int = cars[selectedCar].color
        ) {
            canvas.save()
            canvas.translate(x, y)
            canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
            canvas.scale(scale, scale)

            val darkBodyColor = Color.rgb(
                (Color.red(bodyColor) * 0.62f).toInt(),
                (Color.green(bodyColor) * 0.62f).toInt(),
                (Color.blue(bodyColor) * 0.62f).toInt()
            )

            color(Color.argb(75, 0, 0, 0))
            canvas.drawOval(-80f, 35f, 82f, 55f, p)

            p.color = Color.DKGRAY
            p.strokeWidth = 7f
            p.style = Paint.Style.STROKE
            canvas.drawLine(-55f, 0f, -55f, 22f, p)
            canvas.drawLine(55f, 0f, 55f, 22f, p)
            p.style = Paint.Style.FILL

            for (wx in listOf(-55f, 55f)) {
                color(Color.rgb(15, 17, 20))
                canvas.drawCircle(wx, 22f, 27f, p)

                color(Color.rgb(38, 40, 43))
                canvas.drawCircle(wx, 22f, 22f, p)

                p.color = Color.rgb(85, 88, 92)
                p.strokeWidth = 3f
                p.style = Paint.Style.STROKE

                for (i in 0..7) {
                    val a = wheelRotation + i * PI.toFloat() / 4f
                    val x1 = wx + cos(a) * 19f
                    val y1 = 22f + sin(a) * 19f
                    val x2 = wx + cos(a) * 25f
                    val y2 = 22f + sin(a) * 25f
                    canvas.drawLine(x1, y1, x2, y2, p)
                }

                p.style = Paint.Style.FILL

                color(Color.rgb(110, 115, 120))
                canvas.drawCircle(wx, 22f, 14f, p)

                color(Color.rgb(190, 195, 200))
                canvas.drawCircle(wx, 22f, 9f, p)

                color(Color.WHITE)
                canvas.drawCircle(wx - 3f, 19f, 3f, p)
            }

            gradientRect(
                canvas, -88f, -27f, 88f, 13f,
                bodyColor, darkBodyColor, 14f
            )

            gradientRect(
                canvas, -69f, -43f, 65f, -5f,
                bodyColor, darkBodyColor, 13f
            )

            val cabin = Path()
            cabin.moveTo(-50f, -37f)
            cabin.lineTo(-27f, -72f)
            cabin.lineTo(35f, -72f)
            cabin.lineTo(65f, -37f)
            cabin.close()

            p.shader = LinearGradient(
                -30f, -72f, 20f, -30f,
                bodyColor, darkBodyColor,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(cabin, p)
            p.shader = null

            val glass = Path()
            glass.moveTo(-20f, -65f)
            glass.lineTo(30f, -65f)
            glass.lineTo(52f, -42f)
            glass.lineTo(-36f, -42f)
            glass.close()

            gradientRect(
                canvas, -35f, -65f, 52f, -42f,
                Color.rgb(155, 220, 245),
                Color.rgb(35, 95, 145),
                5f
            )

            color(Color.rgb(100, 175, 210))
            canvas.drawPath(glass, p)

            p.color = darkBodyColor
            p.strokeWidth = 5f
            canvas.drawLine(8f, -65f, 8f, -42f, p)

            color(Color.rgb(70, 75, 80))
            canvas.drawRoundRect(65f, 4f, 91f, 14f, 4f, 4f, p)

            color(Color.rgb(255, 245, 160))
            canvas.drawRoundRect(69f, -22f, 86f, -7f, 5f, 5f, p)

            color(Color.argb(80, 255, 250, 170))
            canvas.drawCircle(78f, -15f, 17f, p)

            color(Color.rgb(255, 50, 35))
            canvas.drawRoundRect(-89f, -19f, -78f, -5f, 3f, 3f, p)

            color(Color.rgb(255, 205, 70))
            canvas.drawRoundRect(-35f, -28f, 38f, -23f, 3f, 3f, p)

            canvas.restore()
        }

        private fun drawGarage(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()

            gradientRect(
                canvas, 0f, 0f, w, h,
                Color.rgb(30, 65, 105),
                Color.rgb(8, 15, 28),
                0f
            )

            color(Color.rgb(45, 65, 85))
            canvas.drawRect(0f, h * 0.64f, w, h, p)

            color(Color.rgb(30, 40, 55))
            canvas.drawRect(0f, h * 0.78f, w, h, p)

            color(Color.argb(35, 100, 190, 255))
            canvas.drawRect(w * 0.58f, 0f, w * 0.60f, h * 0.65f, p)
            canvas.drawRect(w * 0.92f, 0f, w * 0.94f, h * 0.65f, p)

            text(canvas, "🐯 HILL TIGER GARAGE", 22f, 38f, 27f)

            color(Color.rgb(90, 65, 20))
            canvas.drawRoundRect(w - 180f, 12f, w - 18f, 48f, 15f, 15f, p)

            text(
                canvas, "🟡 $coins",
                w - 162f, 38f, 21f,
                Color.rgb(255, 220, 75)
            )

            val car = cars[previewCar]
            val owned = isCarOwned(previewCar)
            val equipped = selectedCar == previewCar

            text(canvas, "ТВОЯ МАШИНА", w * 0.64f, 75f, 17f)
            text(
                canvas,
                "${previewCar + 1}/15  ${car.name}",
                w * 0.64f, 101f, 16f,
                Color.YELLOW
            )

            drawCar(
                canvas,
                w * 0.79f,
                h * 0.36f,
                0.88f,
                0f,
                car.color
            )

            text(
                canvas,
                "МАКС. СКОРОСТЬ: ${(car.maxSpeed + engine * 65f).toInt()}",
                w * 0.64f, h * 0.51f, 12f
            )
            text(
                canvas,
                "УСКОРЕНИЕ: ${(car.acceleration + engine * 45f).toInt()}",
                w * 0.64f, h * 0.55f, 12f
            )
            text(
                canvas,
                "СЦЕПЛЕНИЕ: ${"%.2f".format(car.grip + wheels * 0.12f)}",
                w * 0.64f, h * 0.59f, 12f
            )

            gradientRect(
                canvas,
                w * 0.64f, h * 0.62f,
                w * 0.77f, h * 0.70f,
                Color.rgb(65, 105, 145),
                Color.rgb(25, 45, 75),
                10f
            )

            gradientRect(
                canvas,
                w * 0.82f, h * 0.62f,
                w * 0.95f, h * 0.70f,
                Color.rgb(65, 105, 145),
                Color.rgb(25, 45, 75),
                10f
            )

            text(canvas, "◀", w * 0.685f, h * 0.68f, 23f)
            text(canvas, "▶", w * 0.865f, h * 0.68f, 23f)

            val buttonTop = if (owned) {
                Color.rgb(65, 200, 100)
            } else {
                Color.rgb(225, 165, 35)
            }

            val buttonBottom = if (owned) {
                Color.rgb(20, 115, 55)
            } else {
                Color.rgb(145, 85, 15)
            }

            gradientRect(
                canvas,
                w * 0.64f, h * 0.715f,
                w - 20f, h * 0.78f,
                buttonTop, buttonBottom, 10f
            )

            val carButtonText = when {
                !owned -> "КУПИТЬ: ${car.price} 🟡"
                equipped -> "✓ ВЫБРАНА"
                else -> "ВЫБРАТЬ"
            }

            text(
                canvas,
                carButtonText,
                w * 0.665f,
                h * 0.755f,
                15f
            )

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

            gradientRect(
                canvas, w * 0.65f, h * 0.80f, w - 20f, h - 15f,
                Color.rgb(65, 220, 100),
                Color.rgb(20, 115, 55),
                15f
            )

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
            gradientRect(
                canvas, x, y, x + width, y + height,
                Color.rgb(75, 95, 120),
                Color.rgb(35, 48, 68),
                10f
            )

            text(canvas, title, x + 10f, y + 20f, 14f)
            text(canvas, "УРОВЕНЬ $level/5", x + 10f, y + 42f, 12f, Color.rgb(150, 220, 255))

            val cost = upgradeCost(level, base)
            val buttonText = if (level >= 5) "MAX" else "🟡 $cost"

            color(if (level >= 5) Color.rgb(65, 110, 75) else Color.rgb(35, 135, 75))
            canvas.drawRoundRect(
                x + width - 78f, y + 9f,
                x + width - 7f, y + height - 8f,
                8f, 8f, p
            )

            text(canvas, buttonText, x + width - 73f, y + 34f, 12f)

            for (i in 0 until 5) {
                color(if (i < level) Color.rgb(255, 205, 45) else Color.rgb(80, 90, 105))
                canvas.drawCircle(x + 12f + i * 13f, y + height - 6f, 4f, p)
            }
        }

        private fun drawMapSelect(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()

            gradientRect(
                canvas, 0f, 0f, w, h,
                Color.rgb(25, 75, 115),
                Color.rgb(8, 15, 30),
                0f
            )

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
                canvas.drawRoundRect(
                    x - 2f, y - 2f,
                    x + cardW + 2f, y + cardH + 2f,
                    11f, 11f, p
                )

                color(cardColor)
                canvas.drawRoundRect(x, y, x + cardW, y + cardH, 10f, 10f, p)

                text(canvas, "${i + 1}. ${mapNames[i]}", x + 7f, y + 24f, 11f)
                text(canvas, mapDescriptions[i], x + 7f, y + 45f, 9f, Color.WHITE)

                if (selected) {
                    text(canvas, "ВЫБРАНО", x + 7f, y + 63f, 9f, Color.YELLOW)
                }
            }

            gradientRect(
                canvas, w * 0.34f, h - 49f, w * 0.66f, h - 8f,
                Color.rgb(65, 220, 100),
                Color.rgb(20, 115, 55),
                12f
            )

            text(canvas, "НАЧАТЬ ГОНКУ ▶", w * 0.365f, h - 21f, 17f)
        }

        private fun updatePhysics(w: Float, h: Float) {
            val dt = 0.016f
            val carX = w * 0.34f
            animationTime += dt

            if (!initialized) {
                carY = groundY(carX + distance, h) - 47f
                initialized = true
            }

            val currentCar = cars[selectedCar]
            val maxSpeed = currentCar.maxSpeed + engine * 65f
            val acceleration = currentCar.acceleration + engine * 45f
            val grip = currentCar.grip + wheels * 0.12f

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

        private fun drawMountainLayer(
            canvas: Canvas,
            w: Float,
            h: Float,
            offset: Float,
            baseY: Float,
            amplitude: Float,
            col: Int
        ) {
            val path = Path()
            path.moveTo(0f, h)

            for (x in 0..w.toInt() step 8) {
                val xx = x.toFloat()
                val y = baseY +
                        sin((xx + distance * offset) * 0.004f) * amplitude +
                        sin((xx + distance * offset) * 0.009f) * amplitude * 0.35f
                path.lineTo(xx, y)
            }

            path.lineTo(w, h)
            path.close()

            color(col)
            canvas.drawPath(path, p)
        }

        private fun drawTree(
            canvas: Canvas,
            x: Float,
            y: Float,
            scale: Float,
            treeColor: Int
        ) {
            canvas.save()
            canvas.translate(x, y)
            canvas.scale(scale, scale)

            color(Color.rgb(90, 55, 30))
            canvas.drawRoundRect(-5f, -5f, 5f, 50f, 3f, 3f, p)

            color(treeColor)
            canvas.drawCircle(0f, -22f, 25f, p)
            canvas.drawCircle(-17f, -9f, 17f, p)
            canvas.drawCircle(17f, -9f, 17f, p)

            color(Color.argb(45, 255, 255, 255))
            canvas.drawCircle(-8f, -29f, 8f, p)

            canvas.restore()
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

            p.shader = LinearGradient(
                0f, 0f, 0f, h,
                skyTop, skyBottom,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, p)
            p.shader = null

            val sunX = w * 0.82f
            val sunY = h * 0.18f

            if (selectedMap != 6) {
                val sunColor = if (selectedMap == 4) {
                    Color.rgb(255, 130, 45)
                } else {
                    Color.rgb(255, 239, 145)
                }

                p.shader = RadialGradient(
                    sunX, sunY, 65f,
                    intArrayOf(
                        Color.argb(100, 255, 245, 170),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(sunX, sunY, 65f, p)
                p.shader = null

                color(sunColor)
                canvas.drawCircle(sunX, sunY, 32f, p)
            } else {
                color(Color.rgb(235, 235, 210))
                canvas.drawCircle(sunX, sunY, 30f, p)

                color(Color.rgb(45, 50, 100))
                canvas.drawCircle(sunX + 12f, sunY - 9f, 26f, p)
            }

            if (selectedMap != 6) {
                for (i in 0..5) {
                    val x = (
                        (i * 230f - distance * 0.12f) %
                                (w + 300f) + w + 300f
                        ) % (w + 300f) - 100f

                    val y = h * (0.18f + (i % 3) * 0.09f)

                    color(Color.argb(65, 70, 90, 110))
                    canvas.drawCircle(x + 4f, y + 5f, 24f, p)
                    canvas.drawCircle(x + 29f, y - 5f, 30f, p)
                    canvas.drawCircle(x + 57f, y + 5f, 23f, p)

                    color(Color.WHITE)
                    canvas.drawCircle(x, y, 24f, p)
                    canvas.drawCircle(x + 25f, y - 10f, 30f, p)
                    canvas.drawCircle(x + 53f, y, 23f, p)
                }
            }

            val farColor = when (selectedMap) {
                0 -> Color.rgb(205, 165, 110)
                1 -> Color.rgb(165, 195, 215)
                2, 8 -> Color.rgb(90, 145, 100)
                3 -> Color.rgb(65, 150, 125)
                4 -> Color.rgb(125, 65, 55)
                5 -> Color.rgb(145, 170, 105)
                6 -> Color.rgb(45, 50, 100)
                7 -> Color.rgb(175, 100, 75)
                9 -> Color.rgb(100, 165, 180)
                else -> Color.rgb(95, 155, 175)
            }

            drawMountainLayer(canvas, w, h, 0.06f, h * 0.59f, 55f, farColor)

            val nearColor = when (selectedMap) {
                0 -> Color.rgb(175, 125, 70)
                1 -> Color.rgb(125, 160, 185)
                2, 8 -> Color.rgb(55, 105, 65)
                3 -> Color.rgb(40, 125, 100)
                4 -> Color.rgb(90, 45, 40)
                5 -> Color.rgb(105, 135, 75)
                6 -> Color.rgb(35, 40, 85)
                7 -> Color.rgb(145, 70, 55)
                9 -> Color.rgb(65, 135, 155)
                else -> Color.rgb(85, 140, 160)
            }

            drawMountainLayer(canvas, w, h, 0.11f, h * 0.67f, 38f, nearColor)

            if (selectedMap == 1) {
                for (i in 0..6) {
                    val mx = i * 155f - (distance * 0.07f % 155f)
                    val my = h * 0.55f + sin(mx * 0.004f) * 45f

                    val snow = Path()
                    snow.moveTo(mx - 23f, my + 12f)
                    snow.lineTo(mx, my - 25f)
                    snow.lineTo(mx + 23f, my + 12f)
                    snow.close()

                    color(Color.WHITE)
                    canvas.drawPath(snow, p)
                }
            }

            val ground = Path()
            ground.moveTo(0f, h)

            for (x in 0..w.toInt() step 4) {
                ground.lineTo(x.toFloat(), groundY(x + distance, h))
            }

            ground.lineTo(w, h)
            ground.close()

            val groundColor = when (selectedMap) {
                0 -> Color.rgb(190, 130, 55)
                1 -> Color.rgb(205, 220, 230)
                2 -> Color.rgb(85, 65, 42)
                3 -> Color.rgb(145, 105, 55)
                4 -> Color.rgb(60, 45, 40)
                5 -> Color.rgb(110, 85, 50)
                6 -> Color.rgb(45, 45, 65)
                7 -> Color.rgb(145, 70, 48)
                8 -> Color.rgb(110, 70, 42)
                9 -> Color.rgb(165, 130, 85)
                else -> Color.rgb(125, 78, 42)
            }

            p.shader = LinearGradient(
                0f, h * 0.70f, 0f, h,
                groundColor,
                Color.rgb(35, 35, 38),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(ground, p)
            p.shader = null

            val road = Path()

            for (x in 0..w.toInt() step 4) {
                val xx = x.toFloat()
                val yy = groundY(xx + distance, h)

                if (x == 0) road.moveTo(xx, yy)
                else road.lineTo(xx, yy)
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

            p.color = surfaceColor
            p.style = Paint.Style.STROKE
            p.strokeWidth = 16f
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawPath(road, p)

            p.color = Color.argb(100, 255, 255, 255)
            p.strokeWidth = 3f
            canvas.drawPath(road, p)
            p.style = Paint.Style.FILL

            if (selectedMap == 2 || selectedMap == 8 || selectedMap == 5) {
                for (i in 0..9) {
                    val tx = (
                        (i * 145f - distance * 0.25f) %
                                (w + 200f) + w + 200f
                        ) % (w + 200f) - 80f

                    val ty = h * 0.56f

                    val treeColor = if (selectedMap == 8) {
                        Color.rgb(210, 115, 30)
                    } else if (selectedMap == 5) {
                        Color.rgb(75, 155, 50)
                    } else {
                        Color.rgb(35, 115, 45)
                    }

                    drawTree(canvas, tx, ty, 0.9f, treeColor)
                }
            }

            if (selectedMap == 3) {
                for (i in 0..7) {
                    val tx = (
                        (i * 180f - distance * 0.22f) %
                                (w + 250f) + w + 250f
                        ) % (w + 250f) - 100f

                    val ty = h * 0.55f

                    color(Color.rgb(115, 75, 35))
                    canvas.drawRect(tx - 5f, ty - 5f, tx + 5f, ty + 55f, p)

                    color(Color.rgb(30, 135, 65))
                    for (j in 0..4) {
                        val a = j * PI.toFloat() / 2.5f
                        canvas.drawLine(
                            tx, ty,
                            tx + cos(a) * 35f,
                            ty + sin(a) * 22f - 18f,
                            p
                        )
                    }
                }
            }

            if (selectedMap == 9) {
                color(Color.rgb(35, 135, 195))
                canvas.drawRect(0f, h * 0.68f, w, h * 0.76f, p)

                p.color = Color.argb(100, 255, 255, 255)
                p.strokeWidth = 2f
                for (i in 0..7) {
                    val wx = (i * 130f - distance * 0.15f) % w
                    canvas.drawLine(wx, h * 0.72f, wx + 45f, h * 0.72f, p)
                }
            }

            if (speed > 50f && !airborne) {
                for (i in 0..5) {
                    val px = w * 0.34f - 70f - i * 12f -
                            (animationTime * (20f + i * 5f) % 35f)
                    val py = carY + 25f + sin(animationTime * 4f + i) * 9f
                    val radius = 3f + (i % 3) * 2f

                    color(Color.argb(90, 210, 190, 155))
                    canvas.drawCircle(px, py, radius, p)
                }
            }

            val carX = w * 0.34f
            drawCar(canvas, carX, carY, 1f, carAngle)

            color(Color.argb(150, 10, 20, 35))
            canvas.drawRoundRect(12f, 12f, 280f, 151f, 15f, 15f, p)

            text(canvas, "HILL TIGER RACING 5", 22f, 35f, 23f)
            text(canvas, mapNames[selectedMap], 22f, 58f, 15f, Color.YELLOW)
            text(canvas, "SPEED: ${speed.toInt()}", 22f, 85f, 17f)
            text(canvas, "COINS: $coins", 22f, 110f, 16f)

            color(Color.argb(150, 20, 25, 30))
            canvas.drawRoundRect(22f, 120f, 210f, 138f, 8f, 8f, p)

            val maxFuel = 100f + tank * 25f
            val fuelWidth = 188f * fuel / maxFuel

            color(if (fuel > 25f) Color.rgb(60, 210, 80) else Color.rgb(235, 65, 45))
            canvas.drawRoundRect(
                22f, 120f,
                22f + fuelWidth,
                138f, 8f, 8f, p
            )

            text(canvas, "FUEL", 220f, 136f, 14f)

            gradientRect(
                canvas, w - 130f, 15f, w - 15f, 55f,
                Color.rgb(65, 100, 135),
                Color.rgb(25, 45, 70),
                10f
            )
            text(canvas, "ГАРАЖ", w - 117f, 42f, 17f)

            drawButton(canvas, 35f, h - 92f, 155f, "ТОРМОЗ")
            drawButton(canvas, w - 190f, h - 92f, 155f, "ГАЗ")

            if (airborne) {
                text(canvas, "В ПОЛЁТЕ!", w * 0.44f, 45f, 22f, Color.YELLOW)
            }

            if (finished) {
                color(Color.argb(220, 10, 20, 35))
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
            gradientRect(
                c, x, y, x + width, y + 65f,
                Color.rgb(65, 85, 105),
                Color.rgb(20, 30, 45),
                18f
            )

            color(Color.argb(100, 255, 255, 255))
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2f
            c.drawRoundRect(x, y, x + width, y + 65f, 18f, 18f, p)
            p.style = Paint.Style.FILL

            text(c, label, x + 22f, y + 41f, 22f)
        }

        private fun startRace() {
            if (!isCarOwned(selectedCar)) {
                garage = true
                mapSelect = false
                invalidate()
                return
            }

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
            animationTime = 0f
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
                    // Стрелки переключения машин
                    if (y >= h * 0.62f && y <= h * 0.70f) {
                        if (x >= w * 0.64f && x <= w * 0.77f) {
                            changeCar(-1)
                            return true
                        }

                        if (x >= w * 0.82f && x <= w * 0.95f) {
                            changeCar(1)
                            return true
                        }
                    }

                    // Покупка или выбор автомобиля
                    if (y >= h * 0.715f && y <= h * 0.78f && x >= w * 0.64f) {
                        buyOrSelectCar()
                        return true
                    }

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
                    previewCar = selectedCar
                    invalidate()

                } else if (x > w - 140f && y < 70f) {
                    garage = true
                    mapSelect = false
                    previewCar = selectedCar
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

