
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
            CarData("TIGER BUGGY", 0, 550f, 270f, 1.00f, Color.rgb(244,145,35)),
            CarData("MONSTER", 500, 600f, 290f, 1.05f, Color.rgb(220,55,45)),
            CarData("THUNDER", 1000, 680f, 320f, 1.18f, Color.rgb(45,130,220)),
            CarData("TIGER X", 2000, 720f, 340f, 1.22f, Color.rgb(35,35,42)),
            CarData("JUNGLE", 2800, 660f, 325f, 1.35f, Color.rgb(45,155,65)),
            CarData("SANDSTORM", 3500, 700f, 350f, 1.12f, Color.rgb(210,155,65)),
            CarData("ICE BEAST", 4200, 710f, 335f, 1.28f, Color.rgb(100,205,235)),
            CarData("PHANTOM", 5000, 760f, 350f, 1.20f, Color.rgb(110,90,170)),
            CarData("RAPTOR", 6000, 790f, 370f, 1.30f, Color.rgb(65,75,85)),
            CarData("FIRE TIGER", 7000, 800f, 385f, 1.25f, Color.rgb(235,75,25)),
            CarData("BLIZZARD", 8000, 780f, 370f, 1.42f, Color.rgb(225,240,255)),
            CarData("TITAN", 10000, 820f, 400f, 1.48f, Color.rgb(100,105,115)),
            CarData("GOLDEN TIGER", 12000, 850f, 410f, 1.38f, Color.rgb(245,185,35)),
            CarData("NEON X", 15000, 900f, 430f, 1.50f, Color.rgb(35,230,210)),
            CarData("TIGER LEGEND", 20000, 950f, 460f, 1.60f, Color.rgb(245,80,155))
        )

        private var selectedCar = 0
        private var previewCar = 0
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

        // НОВЫЕ ГРАФИЧЕСКИЕ ПАРАМЕТРЫ
        private var cameraShake = 0f
        private var landingFlash = 0f
        private var dustPower = 0f
        private var headlightGlow = 0f

        private data class Particle(
            var x: Float,
            var y: Float,
            var vx: Float,
            var vy: Float,
            var life: Float,
            var maxLife: Float,
            var size: Float,
            var color: Int
        )

        private val particles = ArrayList<Particle>()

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
            p.alpha = 255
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
            p.typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            p.setShadowLayer(2f, 1f, 2f, Color.argb(120,0,0,0))
            c.drawText(value, x, y, p)
            p.clearShadowLayer()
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

        private fun glow(
            canvas: Canvas,
            x: Float,
            y: Float,
            radius: Float,
            core: Int,
            outer: Int
        ) {
            p.shader = RadialGradient(
                x, y, radius,
                intArrayOf(core, outer, Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, y, radius, p)
            p.shader = null
        }

        private fun addParticles(
            x: Float,
            y: Float,
            amount: Int,
            particleColor: Int
        ) {
            repeat(amount) {
                particles.add(
                    Particle(
                        x = x + (-12..12).random().toFloat(),
                        y = y + (-5..5).random().toFloat(),
                        vx = (-90..90).random().toFloat(),
                        vy = (-150..-30).random().toFloat(),
                        life = 0.65f,
                        maxLife = 0.65f,
                        size = (3..8).random().toFloat(),
                        color = particleColor
                    )
                )
            }

            while (particles.size > 100) {
                particles.removeAt(0)
            }
        }

        private fun updateParticles(dt: Float) {
            val iterator = particles.iterator()

            while (iterator.hasNext()) {
                val particle = iterator.next()
                particle.x += particle.vx * dt
                particle.y += particle.vy * dt
                particle.vy += 210f * dt
                particle.vx *= 0.985f
                particle.life -= dt

                if (particle.life <= 0f) {
                    iterator.remove()
                }
            }

            cameraShake = (cameraShake - dt * 30f).coerceAtLeast(0f)
            landingFlash = (landingFlash - dt * 2f).coerceAtLeast(0f)
        }

        private fun drawParticles(canvas: Canvas) {
            for (particle in particles) {
                val alpha = (255f * (particle.life / particle.maxLife))
                    .toInt().coerceIn(0, 255)

                color(Color.argb(
                    alpha,
                    Color.red(particle.color),
                    Color.green(particle.color),
                    Color.blue(particle.color)
                ))

                canvas.drawCircle(
                    particle.x,
                    particle.y,
                    particle.size * (particle.life / particle.maxLife),
                    p
                )
            }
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

        // Улучшенная 2D-модель автомобиля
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

            val dark = Color.rgb(
                (Color.red(bodyColor) * 0.52f).toInt(),
                (Color.green(bodyColor) * 0.52f).toInt(),
                (Color.blue(bodyColor) * 0.52f).toInt()
            )

            val light = Color.rgb(
                (Color.red(bodyColor) * 1.15f).toInt().coerceAtMost(255),
                (Color.green(bodyColor) * 1.15f).toInt().coerceAtMost(255),
                (Color.blue(bodyColor) * 1.15f).toInt().coerceAtMost(255)
            )

            // Мягкая тень под машиной
            glow(
                canvas, 0f, 43f, 85f,
                Color.argb(95, 0, 0, 0),
                Color.TRANSPARENT
            )

            color(Color.argb(75, 0, 0, 0))
            canvas.drawOval(-82f, 35f, 82f, 55f, p)

            // Подвеска
            p.color = Color.rgb(45, 48, 52)
            p.strokeWidth = 7f
            p.style = Paint.Style.STROKE
            canvas.drawLine(-55f, -2f, -55f, 22f, p)
            canvas.drawLine(55f, -2f, 55f, 22f, p)
            p.style = Paint.Style.FILL

            // Колёса
            for (wx in listOf(-55f, 55f)) {
                color(Color.rgb(10, 12, 15))
                canvas.drawCircle(wx, 22f, 28f, p)

                color(Color.rgb(28, 31, 35))
                canvas.drawCircle(wx, 22f, 23f, p)

                // Протектор
                p.color = Color.rgb(65, 68, 72)
                p.strokeWidth = 3f
                p.style = Paint.Style.STROKE

                for (i in 0..11) {
                    val a = wheelRotation + i * PI.toFloat() / 6f
                    val x1 = wx + cos(a) * 22f
                    val y1 = 22f + sin(a) * 22f
                    val x2 = wx + cos(a) * 27f
                    val y2 = 22f + sin(a) * 27f
                    canvas.drawLine(x1, y1, x2, y2, p)
                }

                p.style = Paint.Style.FILL

                // Металлический диск
                p.shader = RadialGradient(
                    wx - 5f, 16f, 20f,
                    intArrayOf(
                        Color.rgb(235, 240, 245),
                        Color.rgb(115, 125, 135),
                        Color.rgb(40, 45, 50)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(wx, 22f, 17f, p)
                p.shader = null

                color(Color.rgb(55, 60, 68))
                canvas.drawCircle(wx, 22f, 11f, p)

                color(Color.rgb(190, 200, 210))
                canvas.drawCircle(wx, 22f, 6f, p)

                color(Color.WHITE)
                canvas.drawCircle(wx - 3f, 19f, 2.5f, p)
            }

            // Нижняя рама
            gradientRect(
                canvas, -86f, -4f, 87f, 18f,
                Color.rgb(75, 80, 85),
                Color.rgb(25, 28, 32),
                6f
            )

            // Основной кузов
            gradientRect(
                canvas, -88f, -28f, 88f, 13f,
                light, dark, 13f
            )

            // Нижняя цветная линия кузова
            color(light)
            canvas.drawRoundRect(-75f, 5f, 75f, 10f, 3f, 3f, p)

            // Капот
            gradientRect(
                canvas, 25f, -36f, 83f, -8f,
                light, dark, 9f
            )

            // Кабина
            val cabin = Path()
            cabin.moveTo(-51f, -35f)
            cabin.lineTo(-27f, -72f)
            cabin.quadTo(-20f, -78f, -10f, -78f)
            cabin.lineTo(31f, -78f)
            cabin.quadTo(43f, -77f, 50f, -66f)
            cabin.lineTo(66f, -35f)
            cabin.close()

            p.shader = LinearGradient(
                -30f, -78f, 35f, -30f,
                light, dark,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(cabin, p)
            p.shader = null

            // Окна
            val glass = Path()
            glass.moveTo(-21f, -68f)
            glass.lineTo(27f, -68f)
            glass.lineTo(49f, -40f)
            glass.lineTo(-39f, -40f)
            glass.close()

            p.shader = LinearGradient(
                0f, -70f, 0f, -38f,
                Color.rgb(175, 230, 250),
                Color.rgb(25, 70, 110),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(glass, p)
            p.shader = null

            // Блик на стекле
            p.color = Color.argb(150, 255, 255, 255)
            p.strokeWidth = 3f
            p.style = Paint.Style.STROKE
            canvas.drawLine(-17f, -64f, -4f, -45f, p)
            canvas.drawLine(0f, -64f, 12f, -45f, p)
            p.style = Paint.Style.FILL

            // Разделитель окон
            color(dark)
            canvas.drawRect(5f, -68f, 10f, -39f, p)

            // Бампер
            gradientRect(
                canvas, 69f, 2f, 96f, 15f,
                Color.rgb(130, 140, 150),
                Color.rgb(35, 40, 45),
                4f
            )

            // Передняя фара
            glow(
                canvas, 78f, -18f, 25f,
                Color.argb(170, 255, 245, 180),
                Color.TRANSPARENT
            )

            color(Color.rgb(255, 250, 195))
            canvas.drawRoundRect(70f, -25f, 87f, -8f, 5f, 5f, p)

            color(Color.WHITE)
            canvas.drawCircle(76f, -20f, 3f, p)

            // Задний фонарь
            color(Color.rgb(255, 35, 25))
            canvas.drawRoundRect(-89f, -22f, -78f, -6f, 3f, 3f, p)

            // Световая полоса
            color(Color.argb(190, 255, 205, 65))
            canvas.drawRoundRect(-30f, -29f, 35f, -25f, 3f, 3f, p)

            // Блики на кузове
            p.color = Color.argb(100, 255, 255, 255)
            p.strokeWidth = 3f
            p.style = Paint.Style.STROKE
            canvas.drawLine(-67f, -22f, 48f, -22f, p)
            canvas.drawLine(34f, -32f, 72f, -29f, p)
            p.style = Paint.Style.FILL

            // Детали двигателя
            color(Color.rgb(45, 48, 52))
            canvas.drawRoundRect(-5f, -13f, 27f, -5f, 3f, 3f, p)

            color(Color.rgb(175, 180, 185))
            canvas.drawRect(1f, -17f, 5f, -9f, p)
            canvas.drawRect(9f, -17f, 13f, -9f, p)
            canvas.drawRect(17f, -17f, 21f, -9f, p)

            // Цветная эмблема
            color(Color.WHITE)
            canvas.drawCircle(-52f, -15f, 5f, p)
            color(bodyColor)
            canvas.drawCircle(-52f, -15f, 3f, p)

            canvas.restore()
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
                Color.rgb(90, 120, 150),
                Color.rgb(25, 38, 58),
                12f
            )

            color(Color.argb(100, 180, 220, 255))
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.5f
            canvas.drawRoundRect(x, y, x + width, y + height, 12f, 12f, p)
            p.style = Paint.Style.FILL

            text(canvas, title, x + 10f, y + 20f, 14f)
            text(
                canvas, "УРОВЕНЬ $level/5",
                x + 10f, y + 42f, 12f,
                Color.rgb(150, 220, 255)
            )

            val cost = upgradeCost(level, base)
            val buttonText = if (level >= 5) "MAX" else "🟡 $cost"

            gradientRect(
                canvas,
                x + width - 78f, y + 9f,
                x + width - 7f, y + height - 8f,
                Color.rgb(75, 220, 125),
                Color.rgb(20, 100, 55),
                8f
            )

            text(canvas, buttonText, x + width - 73f, y + 34f, 12f)

            for (i in 0 until 5) {
                color(
                    if (i < level) Color.rgb(255, 205, 45)
                    else Color.rgb(65, 80, 100)
                )
                canvas.drawCircle(x + 12f + i * 13f, y + height - 6f, 4f, p)
            }
        }

        private fun drawGarage(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()

            gradientRect(
                canvas, 0f, 0f, w, h,
                Color.rgb(40, 100, 150),
                Color.rgb(5, 12, 28),
                0f
            )

            // Световые панели гаража
            for (i in 0..4) {
                val x = i * w / 4f

                p.shader = LinearGradient(
                    x, 0f, x + 45f, h * 0.65f,
                    Color.argb(0, 120, 210, 255),
                    Color.argb(45, 120, 210, 255),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(x, 0f, x + 45f, h * 0.65f, p)
                p.shader = null
            }

            // Пол гаража
            gradientRect(
                canvas, 0f, h * 0.64f, w, h,
                Color.rgb(65, 78, 95),
                Color.rgb(15, 20, 30),
                0f
            )

            // Разметка пола
            p.color = Color.argb(65, 200, 220, 240)
            p.strokeWidth = 2f
            for (i in 0..10) {
                val x = i * w / 10f
                canvas.drawLine(x, h * 0.66f, x - 35f, h, p)
            }

            // Световое пятно под машиной
            glow(
                canvas, w * 0.79f, h * 0.51f, 145f,
                Color.argb(60, 80, 180, 255),
                Color.TRANSPARENT
            )

            text(canvas, "🐯 HILL TIGER GARAGE", 22f, 38f, 27f)

            gradientRect(
                canvas, w - 180f, 12f, w - 18f, 48f,
                Color.rgb(115, 85, 25),
                Color.rgb(55, 35, 10),
                15f
            )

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
                Color.rgb(65, 125, 175),
                Color.rgb(20, 45, 80),
                10f
            )

            gradientRect(
                canvas,
                w * 0.82f, h * 0.62f,
                w * 0.95f, h * 0.70f,
                Color.rgb(65, 125, 175),
                Color.rgb(20, 45, 80),
                10f
            )

            text(canvas, "◀", w * 0.685f, h * 0.68f, 23f)
            text(canvas, "▶", w * 0.865f, h * 0.68f, 23f)

            gradientRect(
                canvas,
                w * 0.64f, h * 0.715f,
                w - 20f, h * 0.78f,
                if (owned) Color.rgb(65, 220, 120)
                else Color.rgb(245, 185, 45),
                if (owned) Color.rgb(15, 105, 50)
                else Color.rgb(145, 75, 10),
                10f
            )

            val carButtonText = when {
                !owned -> "КУПИТЬ: ${car.price} 🟡"
                equipped -> "✓ ВЫБРАНА"
                else -> "ВЫБРАТЬ"
            }

            text(
                canvas, carButtonText,
                w * 0.665f, h * 0.755f, 15f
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
                Color.rgb(80, 245, 125),
                Color.rgb(10, 110, 50),
                15f
            )

            text(canvas, "▶ ВЫБРАТЬ КАРТУ", w * 0.665f, h * 0.80f + 32f, 20f)
            text(canvas, "МАКС. УРОВЕНЬ: 5", 22f, h - 8f, 13f, Color.LTGRAY)
        }
        private fun drawMapSelect(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()

            gradientRect(
                canvas, 0f, 0f, w, h,
                Color.rgb(12, 19, 35),
                Color.rgb(35, 48, 65)
            )

            glow(canvas, w * 0.5f, h * 0.15f, h * 0.65f,
                Color.rgb(55, 130, 210), 90)

            text(canvas, "ВЫБЕРИ МИР", w / 2f, h * 0.13f,
                h * 0.075f, Color.WHITE, Paint.Align.CENTER)

            val names = arrayOf(
                "ПУСТЫНЯ", "СНЕЖНЫЕ ГОРЫ", "ЗЕЛЁНЫЙ ЛЕС",
                "ТРОПИКИ", "ВУЛКАН", "ФЕРМА",
                "НОЧНАЯ ДОЛИНА", "КРАСНЫЙ КАНЬОН",
                "ОСЕННИЙ ЛЕС", "ПОБЕРЕЖЬЕ"
            )

            val cols = 5
            val rows = 2
            val gap = w * 0.012f
            val cardW = (w - gap * 6f) / cols
            val cardH = h * 0.27f
            val startY = h * 0.25f

            for (i in names.indices) {
                val col = i % cols
                val row = i / cols
                val x = gap + col * (cardW + gap)
                val y = startY + row * (cardH + h * 0.045f)

                val colors = intArrayOf(
                    Color.rgb(210, 135, 55),
                    Color.rgb(95, 170, 220),
                    Color.rgb(45, 135, 75),
                    Color.rgb(25, 155, 135),
                    Color.rgb(190, 65, 35),
                    Color.rgb(150, 175, 85),
                    Color.rgb(45, 55, 105),
                    Color.rgb(165, 65, 50),
                    Color.rgb(190, 115, 45),
                    Color.rgb(35, 140, 165)
                )

                val selected = selectedMap == i

                p.style = Paint.Style.FILL
                p.color = Color.argb(210, 8, 13, 25)
                canvas.drawRoundRect(
                    x + 3f, y + 5f, x + cardW + 3f, y + cardH + 5f,
                    13f, 13f, p
                )

                val shader = LinearGradient(
                    x, y, x + cardW, y + cardH,
                    colors[i], Color.rgb(20, 30, 45),
                    Shader.TileMode.CLAMP
                )
                p.shader = shader
                canvas.drawRoundRect(
                    x, y, x + cardW, y + cardH,
                    13f, 13f, p
                )
                p.shader = null

                // Декоративные силуэты ландшафта
                color(Color.argb(100, 5, 15, 25))
                val hill = Path()
                hill.moveTo(x, y + cardH * 0.78f)
                hill.cubicTo(
                    x + cardW * 0.25f, y + cardH * 0.35f,
                    x + cardW * 0.45f, y + cardH * 0.95f,
                    x + cardW * 0.68f, y + cardH * 0.55f
                )
                hill.cubicTo(
                    x + cardW * 0.82f, y + cardH * 0.35f,
                    x + cardW * 0.92f, y + cardH * 0.65f,
                    x + cardW, y + cardH * 0.5f
                )
                hill.lineTo(x + cardW, y + cardH)
                hill.lineTo(x, y + cardH)
                hill.close()
                canvas.drawPath(hill, p)

                if (selected) {
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 3.5f
                    p.color = Color.rgb(255, 220, 80)
                    canvas.drawRoundRect(
                        x, y, x + cardW, y + cardH,
                        13f, 13f, p
                    )
                    p.style = Paint.Style.FILL
                    glow(canvas, x + cardW / 2f, y + cardH,
                        cardW * 0.55f, Color.YELLOW, 70)
                }

                text(
                    canvas, names[i],
                    x + cardW / 2f, y + cardH * 0.88f,
                    h * 0.027f, Color.WHITE, Paint.Align.CENTER
                )
            }

            drawButton(
                canvas,
                w * 0.36f, h * 0.82f,
                w * 0.28f, h * 0.12f,
                "НАЧАТЬ ГОНКУ",
                Color.rgb(35, 165, 85)
            )
        }

        private fun updatePhysics(dt: Float) {
            if (finished) return

            val step = dt.coerceIn(0f, 0.035f)
            val car = cars[selectedCar]

            val enginePower = 1f + engine * 0.12f
            val gripPower = car.grip + wheels * 0.055f
            val suspensionPower = 1f + suspension * 0.12f
            val fuelPower = 1f + tank * 0.15f

            if (gasPressed) {
                velocity += car.accel * enginePower * step
                fuel -= 2.8f / fuelPower * step
                dustPower = (dustPower + step * 2.8f).coerceAtMost(1f)
            } else {
                velocity *= 1f - 0.32f * step
                dustPower *= 0.92f
            }

            if (brakePressed) {
                velocity -= 520f * step
                if (velocity < 0f) velocity = 0f
                fuel -= 0.25f * step
            }

            velocity = velocity.coerceIn(0f, car.speed * enginePower)
            carWorldX += velocity * step
            cameraX += ((carWorldX - width * 0.32f) - cameraX) * 5f * step

            val ground = groundY(carWorldX)
            val wasAirborne = carY < ground - 8f

            if (wasAirborne) {
                verticalVelocity += 1050f * step / suspensionPower

                if (gasPressed) {
                    angularVelocity += 3.8f * step
                }
                if (brakePressed) {
                    angularVelocity -= 3.8f * step
                }

                carY += verticalVelocity * step
            } else {
                if (verticalVelocity > 180f) {
                    cameraShake = (verticalVelocity / 900f).coerceAtMost(1f)
                    landingFlash = 0.45f
                    addParticles(
                        width * 0.32f,
                        ground - 5f,
                        15,
                        Color.rgb(190, 165, 125)
                    )
                }

                carY = ground
                verticalVelocity = 0f

                val targetAngle = (
                    groundY(carWorldX + 30f) -
                    groundY(carWorldX - 30f)
                ) / 60f

                val terrainAngle = -kotlin.math.atan(targetAngle)
                carAngle += (terrainAngle - carAngle) *
                    (4.5f * gripPower).coerceAtMost(9f) * step

                angularVelocity *= 0.86f
            }

            carAngle += angularVelocity * step
            angularVelocity *= 0.995f

            if (dustPower > 0.12f && kotlin.random.Random.nextFloat() < 0.7f) {
                addParticles(
                    width * 0.32f - 35f,
                    carY + 10f,
                    1,
                    Color.rgb(185, 155, 115)
                )
            }

            if (fuel < 0f) fuel = 0f
            if (landingFlash > 0f) landingFlash -= step
            if (cameraShake > 0f) cameraShake *= 0.88f

            updateParticles(step)

            val distanceNow = (carWorldX / 10f).toInt()
            if (distanceNow > bestDistance) {
                bestDistance = distanceNow
                prefs.edit().putInt("best_distance", bestDistance).apply()
            }

            if (fuel <= 0f) {
                finishGame()
            }
        }

        private fun drawMountainLayer(
            canvas: Canvas,
            camera: Float,
            baseY: Float,
            color1: Int,
            color2: Int,
            heightFactor: Float
        ) {
            val w = width.toFloat()
            val h = height.toFloat()
            val offset = camera * 0.18f
            val segment = 210f

            val paintMountain = Paint(Paint.ANTI_ALIAS_FLAG)
            val path = Path()
            path.moveTo(0f, h)

            var x = -segment - (offset % segment)
            var index = 0

            while (x < w + segment) {
                val peak = baseY - (
                    45f + ((index * 37) % 90).toFloat()
                ) * heightFactor

                path.lineTo(x, baseY)
                path.lineTo(x + segment * 0.48f, peak)
                path.lineTo(x + segment, baseY)

                x += segment
                index++
            }

            path.lineTo(w, h)
            path.close()

            paintMountain.shader = LinearGradient(
                0f, baseY - 150f, 0f, h,
                color1, color2, Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, paintMountain)
            paintMountain.shader = null

            // Снежные вершины на зимней карте
            if (selectedMap == 1) {
                val snow = Paint(Paint.ANTI_ALIAS_FLAG)
                snow.color = Color.argb(210, 235, 248, 255)

                x = -segment - (offset % segment)
                index = 0
                while (x < w + segment) {
                    val peak = baseY - (
                        45f + ((index * 37) % 90).toFloat()
                    ) * heightFactor

                    val snowPath = Path()
                    snowPath.moveTo(x + segment * 0.34f, peak + 24f)
                    snowPath.lineTo(x + segment * 0.48f, peak)
                    snowPath.lineTo(x + segment * 0.62f, peak + 25f)
                    snowPath.lineTo(x + segment * 0.53f, peak + 18f)
                    snowPath.lineTo(x + segment * 0.47f, peak + 22f)
                    snowPath.close()
                    canvas.drawPath(snowPath, snow)

                    x += segment
                    index++
                }
            }
        }

        private fun drawTree(canvas: Canvas, x: Float, y: Float, scale: Float) {
            val trunk = Paint(Paint.ANTI_ALIAS_FLAG)
            trunk.color = Color.rgb(90, 55, 30)
            canvas.drawRoundRect(
                x - 5f * scale, y - 45f * scale,
                x + 5f * scale, y + 5f * scale,
                3f * scale, 3f * scale, trunk
            )

            val leaf = Paint(Paint.ANTI_ALIAS_FLAG)
            leaf.shader = LinearGradient(
                x, y - 100f * scale,
                x, y - 20f * scale,
                Color.rgb(85, 190, 80),
                Color.rgb(20, 95, 45),
                Shader.TileMode.CLAMP
            )

            canvas.drawCircle(x, y - 68f * scale, 27f * scale, leaf)
            canvas.drawCircle(x - 17f * scale, y - 48f * scale,
                22f * scale, leaf)
            canvas.drawCircle(x + 17f * scale, y - 48f * scale,
                22f * scale, leaf)

            leaf.shader = null
        }
        private fun drawGame(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()

            val skyTop: Int
            val skyBottom: Int

            when (selectedMap) {
                1 -> {
                    skyTop = Color.rgb(65, 135, 195)
                    skyBottom = Color.rgb(195, 225, 245)
                }
                4 -> {
                    skyTop = Color.rgb(65, 25, 30)
                    skyBottom = Color.rgb(230, 105, 45)
                }
                6 -> {
                    skyTop = Color.rgb(8, 12, 38)
                    skyBottom = Color.rgb(55, 65, 115)
                }
                9 -> {
                    skyTop = Color.rgb(40, 145, 190)
                    skyBottom = Color.rgb(190, 225, 230)
                }
                else -> {
                    skyTop = Color.rgb(55, 145, 220)
                    skyBottom = Color.rgb(190, 225, 245)
                }
            }

            gradientRect(canvas, 0f, 0f, w, h,
                skyTop, skyBottom, 0f)

            // Солнце
            val sunX = w * 0.78f
            val sunY = h * 0.19f

            glow(canvas, sunX, sunY, h * 0.22f,
                Color.argb(150, 255, 240, 160), 0)

            color(Color.rgb(255, 240, 175))
            canvas.drawCircle(sunX, sunY, h * 0.055f, p)

            // Луна на ночной карте
            if (selectedMap == 6) {
                color(Color.rgb(235, 240, 255))
                canvas.drawCircle(sunX, sunY, h * 0.045f, p)
                color(Color.rgb(35, 45, 85))
                canvas.drawCircle(sunX + 13f, sunY - 8f,
                    h * 0.04f, p)
            }

            // Облака
            for (i in 0..5) {
                val cloudX =
                    ((i * 230f - distance * 0.08f) % (w + 250f) +
                        w + 250f) % (w + 250f) - 100f

                val cloudY = h * (0.13f + (i % 3) * 0.09f)

                val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                cloudPaint.color = Color.argb(
                    if (selectedMap == 6) 65 else 175,
                    255, 255, 255
                )

                canvas.drawCircle(cloudX, cloudY, 20f, cloudPaint)
                canvas.drawCircle(cloudX + 22f, cloudY - 8f,
                    25f, cloudPaint)
                canvas.drawCircle(cloudX + 48f, cloudY,
                    19f, cloudPaint)
                canvas.drawRoundRect(
                    cloudX - 5f, cloudY - 5f,
                    cloudX + 55f, cloudY + 13f,
                    12f, 12f, cloudPaint
                )
            }

            // Далёкие горы
            drawMountainLayer(
                canvas,
                distance,
                h * 0.67f,
                Color.rgb(105, 145, 175),
                Color.rgb(65, 95, 125),
                0.85f
            )

            // Ближние горы
            drawMountainLayer(
                canvas,
                distance * 0.65f,
                h * 0.76f,
                Color.rgb(75, 120, 110),
                Color.rgb(35, 80, 65),
                1.15f
            )

            // Деревья на лесных картах
            if (selectedMap == 2 || selectedMap == 5 ||
                selectedMap == 8
            ) {
                for (i in 0..12) {
                    val treeX =
                        ((i * 120f - distance * 0.38f) %
                            (w + 150f) + w + 150f) %
                            (w + 150f) - 70f

                    val treeY = h * 0.75f
                    val scale = 0.65f + (i % 3) * 0.16f

                    drawTree(canvas, treeX, treeY, scale)
                }
            }

            // Пальмы на тропической карте
            if (selectedMap == 3) {
                for (i in 0..7) {
                    val palmX =
                        ((i * 180f - distance * 0.32f) %
                            (w + 200f) + w + 200f) %
                            (w + 200f) - 100f

                    color(Color.rgb(110, 75, 35))
                    canvas.drawRect(
                        palmX - 5f, h * 0.48f,
                        palmX + 5f, h * 0.78f, p
                    )

                    color(Color.rgb(35, 135, 55))

                    for (leaf in 0..4) {
                        val angle = leaf * 72f * PI.toFloat() / 180f
                        val endX = palmX + cos(angle) * 45f
                        val endY = h * 0.48f + sin(angle) * 25f

                        p.strokeWidth = 7f
                        canvas.drawLine(
                            palmX, h * 0.48f,
                            endX, endY, p
                        )
                    }
                }
            }

            // Земля
            val groundPath = Path()
            val groundLine = Path()

            val baseGround = h * 0.79f
            val segment = 12f

            var x = 0f
            var first = true

            while (x <= w + segment) {
                val worldX = distance + (x - w * 0.32f)
                val y = groundY(worldX)

                if (first) {
                    groundPath.moveTo(x, y)
                    groundLine.moveTo(x, y)
                    first = false
                } else {
                    groundPath.lineTo(x, y)
                    groundLine.lineTo(x, y)
                }

                x += segment
            }

            groundPath.lineTo(w, h)
            groundPath.lineTo(0f, h)
            groundPath.close()

            val dirtTop: Int
            val dirtBottom: Int

            when (selectedMap) {
                1 -> {
                    dirtTop = Color.rgb(225, 240, 250)
                    dirtBottom = Color.rgb(105, 145, 175)
                }
                0, 3 -> {
                    dirtTop = Color.rgb(225, 175, 95)
                    dirtBottom = Color.rgb(115, 70, 35)
                }
                4 -> {
                    dirtTop = Color.rgb(180, 75, 40)
                    dirtBottom = Color.rgb(65, 35, 30)
                }
                6 -> {
                    dirtTop = Color.rgb(80, 90, 130)
                    dirtBottom = Color.rgb(25, 30, 55)
                }
                9 -> {
                    dirtTop = Color.rgb(65, 155, 145)
                    dirtBottom = Color.rgb(30, 85, 100)
                }
                else -> {
                    dirtTop = Color.rgb(110, 170, 75)
                    dirtBottom = Color.rgb(80, 55, 35)
                }
            }

            p.shader = LinearGradient(
                0f, baseGround, 0f, h,
                dirtTop, dirtBottom,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(groundPath, p)
            p.shader = null

            // Верхняя линия травы или снега
            p.style = Paint.Style.STROKE
            p.strokeWidth = 7f

            color(
                if (selectedMap == 1) Color.WHITE
                else if (selectedMap == 0 || selectedMap == 3)
                    Color.rgb(225, 190, 110)
                else Color.rgb(65, 190, 75)
            )

            canvas.drawPath(groundLine, p)
            p.style = Paint.Style.FILL

            // Камера и тряска
            val shakeX = if (cameraShake > 0.01f)
                (-cameraShake..cameraShake).random() * 5f else 0f

            val shakeY = if (cameraShake > 0.01f)
                (-cameraShake..cameraShake).random() * 3f else 0f

            canvas.save()
            canvas.translate(shakeX, shakeY)

            // Машина
            val carScreenX = w * 0.32f
            val carScreenY = groundY(distance) -
                (if (carY == 0f) 0f else 0f)

            canvas.save()
            canvas.rotate(
                carAngle * 180f / PI.toFloat(),
                carScreenX,
                carScreenY - 25f
            )

            drawCar(
                canvas,
                carScreenX,
                carScreenY - 25f,
                cars[selectedCar].color,
                1f
            )

            canvas.restore()

            drawParticles(canvas)
            canvas.restore()

            // Эффект приземления
            if (landingFlash > 0f) {
                p.color = Color.argb(
                    (landingFlash * 80f).toInt().coerceIn(0, 80),
                    255, 255, 255
                )
                canvas.drawRect(0f, 0f, w, h, p)
            }

            // HUD
            gradientRect(
                canvas,
                12f, 10f, w * 0.43f, h * 0.22f,
                Color.argb(210, 10, 20, 35),
                Color.argb(165, 15, 30, 45),
                12f
            )

            text(canvas, "ДИСТАНЦИЯ: ${distance.toInt()} м",
                24f, h * 0.09f, h * 0.045f)

            text(canvas, "ТОПЛИВО",
                24f, h * 0.17f, h * 0.035f)

            val fuelWidth = w * 0.23f
            val fuelRatio = (fuel / 100f).coerceIn(0f, 1f)

            color(Color.rgb(45, 55, 65))
            canvas.drawRoundRect(
                100f, h * 0.135f,
                100f + fuelWidth, h * 0.18f,
                8f, 8f, p
            )

            color(
                if (fuelRatio < 0.25f) Color.RED
                else Color.rgb(60, 220, 100)
            )

            canvas.drawRoundRect(
                100f, h * 0.135f,
                100f + fuelWidth * fuelRatio,
                h * 0.18f,
                8f, 8f, p
            )

            text(canvas, "МОНЕТЫ: $coins",
                w * 0.72f, h * 0.09f, h * 0.045f)

            // Педали
            drawButton(
                canvas,
                w * 0.72f, h * 0.70f,
                w * 0.12f, h * 0.23f,
                "ТОРМОЗ",
                Color.rgb(195, 65, 55)
            )

            drawButton(
                canvas,
                w * 0.86f, h * 0.70f,
                w * 0.12f, h * 0.23f,
                "ГАЗ",
                Color.rgb(45, 175, 75)
            )
        }

        private fun drawButton(
            canvas: Canvas,
            x: Float,
            y: Float,
            w: Float,
            h: Float,
            label: String,
            buttonColor: Int
        ) {
            glow(
                canvas,
                x + w / 2f,
                y + h,
                w * 0.8f,
                Color.argb(90,
                    Color.red(buttonColor),
                    Color.green(buttonColor),
                    Color.blue(buttonColor)
                ),
                0
            )

            gradientRect(
                canvas,
                x + 2f,
                y + 4f,
                x + w + 2f,
                y + h + 4f,
                Color.rgb(15, 20, 30),
                Color.rgb(5, 10, 20),
                12f
            )

            gradientRect(
                canvas,
                x,
                y,
                x + w,
                y + h,
                Color.argb(255,
                    (Color.red(buttonColor) * 1.2f).toInt()
                        .coerceAtMost(255),
                    (Color.green(buttonColor) * 1.2f).toInt()
                        .coerceAtMost(255),
                    (Color.blue(buttonColor) * 1.2f).toInt()
                        .coerceAtMost(255)
                ),
                buttonColor,
                12f
            )

            color(Color.argb(75, 255, 255, 255))
            canvas.drawRoundRect(
                x + 5f, y + 4f,
                x + w - 5f, y + h * 0.35f,
                8f, 8f, p
            )

            color(Color.WHITE)
            p.textSize = h * 0.23f
            p.typeface = Typeface.DEFAULT_BOLD
            p.textAlign = Paint.Align.CENTER

            canvas.drawText(
                label,
                x + w / 2f,
                y + h * 0.62f,
                p
            )

            p.textAlign = Paint.Align.LEFT
        }