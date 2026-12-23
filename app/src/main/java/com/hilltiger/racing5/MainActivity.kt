package com.hilltiger.racing5

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.pm.ActivityInfo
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
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        setContentView(GameView())
    }

    private data class CarData(
        val name: String,
        val price: Int,
        val maxSpeed: Float,
        val acceleration: Float,
        val grip: Float,
        val color: Int
    )

    private data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float,
        val maxLife: Float,
        var size: Float,
        val color: Int
    )

    inner class GameView : View(this@MainActivity) {

        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val prefs = getSharedPreferences(
            "tiger_garage",
            Context.MODE_PRIVATE
        )

        private val SW = 1000f
        private val SH = 560f

        private val GARAGE = 0
        private val MAPS = 1
        private val GAME = 2
        private val RESULT = 3

        private var screen = GARAGE

        private var coins = 250
        private var selectedCar = 0
        private var previewCar = 0
        private var ownedCars = 1
        private var selectedMap = 0

        private var engine = 0
        private var wheels = 0
        private var suspension = 0
        private var tank = 0

        private var bestDistance = 0
        private var lastDistance = 0
        private var lastReward = 0

        private var gas = false
        private var brake = false

        private var speed = 0f
        private var distance = 0f
        private var carHeight = 0f
        private var verticalVelocity = 0f
        private var carAngle = 0f
        private var angularVelocity = 0f
        private var wheelRotation = 0f

        private var fuel = 100f
        private var finished = false
        private var airborne = false

        private var cameraShake = 0f
        private var landingFlash = 0f
        private var dustPower = 0f
        private var animationTime = 0f

        private var lastFrame = 0L
        private var initialized = false

        private val particles = ArrayList<Particle>()
        private val collectedCoins = HashSet<Int>()
        private val collectedCans = HashSet<Int>()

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

        private val mapColors = intArrayOf(
            Color.rgb(220,145,65),
            Color.rgb(105,175,225),
            Color.rgb(50,145,75),
            Color.rgb(30,165,145),
            Color.rgb(195,70,40),
            Color.rgb(150,180,90),
            Color.rgb(45,55,110),
            Color.rgb(175,75,55),
            Color.rgb(195,125,50),
            Color.rgb(45,145,175)
        )

        init {
            coins = prefs.getInt("coins", 250)
            engine = prefs.getInt("engine", 0).coerceIn(0, 5)
            wheels = prefs.getInt("wheels", 0).coerceIn(0, 5)
            suspension = prefs.getInt("suspension", 0).coerceIn(0, 5)
            tank = prefs.getInt("tank", 0).coerceIn(0, 5)
            selectedMap = prefs.getInt("selected_map", 0).coerceIn(0, 9)
            selectedCar = prefs.getInt("selected_car", 0).coerceIn(0, 14)
            previewCar = selectedCar
            ownedCars = prefs.getInt("owned_cars", 1) or 1
            bestDistance = prefs.getInt("best_distance", 0)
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
                .putInt("best_distance", bestDistance)
                .apply()
        }

        private fun owned(index: Int): Boolean {
            return (ownedCars and (1 shl index)) != 0
        }

        private fun color(c: Int) {
            p.shader = null
            p.style = Paint.Style.FILL
            p.color = c
            p.alpha = 255
        }

        private fun gradient(
            c: Canvas,
            x: Float,
            y: Float,
            w: Float,
            h: Float,
            top: Int,
            bottom: Int,
            radius: Float = 12f
        ) {
            p.shader = LinearGradient(
                x, y, x, y + h,
                top, bottom,
                Shader.TileMode.CLAMP
            )
            p.style = Paint.Style.FILL
            c.drawRoundRect(
                x, y, x + w, y + h,
                radius, radius, p
            )
            p.shader = null
        }

        private fun glow(
            c: Canvas,
            x: Float,
            y: Float,
            radius: Float,
            center: Int,
            edge: Int
        ) {
            p.shader = RadialGradient(
                x, y, radius,
                intArrayOf(center, edge, Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(x, y, radius, p)
            p.shader = null
        }

        private fun text(
            c: Canvas,
            value: String,
            x: Float,
            y: Float,
            size: Float,
            col: Int = Color.WHITE,
            align: Paint.Align = Paint.Align.LEFT
        ) {
            color(col)
            p.textSize = size
            p.textAlign = align
            p.typeface = Typeface.create(
                "sans-serif-condensed",
                Typeface.BOLD
            )
            p.setShadowLayer(3f, 1f, 2f, Color.BLACK)
            c.drawText(value, x, y, p)
            p.clearShadowLayer()
            p.textAlign = Paint.Align.LEFT
        }

        private fun button(
            c: Canvas,
            x: Float,
            y: Float,
            w: Float,
            h: Float,
            label: String,
            base: Int
        ) {
            val lighter = Color.rgb(
                (Color.red(base) * 1.2f).toInt().coerceAtMost(255),
                (Color.green(base) * 1.2f).toInt().coerceAtMost(255),
                (Color.blue(base) * 1.2f).toInt().coerceAtMost(255)
            )

            glow(
                c, x + w / 2f, y + h,
                w * 0.7f,
                Color.argb(
                    90,
                    Color.red(base),
                    Color.green(base),
                    Color.blue(base)
                ),
                Color.TRANSPARENT
            )

            gradient(c, x, y, w, h, lighter, base, 14f)

            color(Color.argb(65, 255, 255, 255))
            c.drawRoundRect(
                x + 5f, y + 4f,
                x + w - 5f, y + h * 0.35f,
                8f, 8f, p
            )

            text(
                c, label,
                x + w / 2f, y + h * 0.64f,
                min(22f, h * 0.36f),
                Color.WHITE,
                Paint.Align.CENTER
            )
        }

        private fun groundY(x: Float): Float {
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

            return 425f -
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
        }

        private fun drawUpgrade(
            c: Canvas,
            x: Float,
            y: Float,
            title: String,
            level: Int,
            base: Int
        ) {
            gradient(
                c, x, y, 250f, 55f,
                Color.rgb(70, 120, 160),
                Color.rgb(18, 35, 60)
            )

            text(c, title, x + 12f, y + 19f, 15f)
            text(
                c, "УРОВЕНЬ $level/5",
                x + 12f, y + 41f, 12f,
                Color.rgb(160, 220, 255)
            )

            val cost = if (level >= 5) "MAX"
            else "${upgradeCost(level, base)}"

            text(
                c, cost,
                x + 225f, y + 34f, 16f,
                Color.YELLOW,
                Paint.Align.RIGHT
            )

            for (i in 0 until 5) {
                color(
                    if (i < level) Color.YELLOW
                    else Color.DKGRAY
                )
                c.drawCircle(x + 115f + i * 17f, y + 39f, 4f, p)
            }
        }

        private fun drawCar(
            c: Canvas,
            x: Float,
            y: Float,
            scale: Float,
            angle: Float,
            bodyColor: Int
        ) {
            c.save()
            c.translate(x, y)
            c.rotate(angle * 180f / PI.toFloat())
            c.scale(scale, scale)

            val dark = Color.rgb(
                (Color.red(bodyColor) * 0.48f).toInt(),
                (Color.green(bodyColor) * 0.48f).toInt(),
                (Color.blue(bodyColor) * 0.48f).toInt()
            )

            val light = Color.rgb(
                (Color.red(bodyColor) * 1.2f).toInt().coerceAtMost(255),
                (Color.green(bodyColor) * 1.2f).toInt().coerceAtMost(255),
                (Color.blue(bodyColor) * 1.2f).toInt().coerceAtMost(255)
            )

            glow(c, 0f, 42f, 85f, Color.argb(80, 0, 0, 0), Color.TRANSPARENT)

            // Тень
            color(Color.argb(100, 0, 0, 0))
            c.drawOval(-85f, 34f, 85f, 55f, p)

            // Колёса
            for (wx in listOf(-55f, 55f)) {
                color(Color.rgb(8, 10, 14))
                c.drawCircle(wx, 22f, 29f, p)

                color(Color.rgb(35, 38, 42))
                c.drawCircle(wx, 22f, 23f, p)

                p.style = Paint.Style.STROKE
                p.strokeWidth = 3f
                p.color = Color.rgb(90, 95, 100)

                for (i in 0..11) {
                    val a = wheelRotation + i * PI.toFloat() / 6f
                    c.drawLine(
                        wx + cos(a) * 18f,
                        22f + sin(a) * 18f,
                        wx + cos(a) * 27f,
                        22f + sin(a) * 27f,
                        p
                    )
                }

                p.style = Paint.Style.FILL

                p.shader = RadialGradient(
                    wx - 5f, 15f, 20f,
                    intArrayOf(
                        Color.WHITE,
                        Color.rgb(135, 145, 155),
                        Color.rgb(35, 40, 45)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                c.drawCircle(wx, 22f, 17f, p)
                p.shader = null

                color(Color.rgb(45, 50, 60))
                c.drawCircle(wx, 22f, 10f, p)

                color(Color.WHITE)
                c.drawCircle(wx - 3f, 18f, 3f, p)
            }

            // Рама
            gradient(c, -85f, -5f, 170f, 24f,
                Color.rgb(100, 105, 110),
                Color.rgb(25, 28, 33), 5f)

            // Корпус
            gradient(c, -88f, -29f, 176f, 45f,
                light, dark, 13f)

            // Капот
            gradient(c, 25f, -37f, 59f, 29f,
                light, dark, 8f)

            // Кабина
            val cabin = Path()
            cabin.moveTo(-52f, -34f)
            cabin.lineTo(-27f, -72f)
            cabin.quadTo(-20f, -79f, -8f, -79f)
            cabin.lineTo(30f, -79f)
            cabin.quadTo(44f, -76f, 52f, -65f)
            cabin.lineTo(66f, -34f)
            cabin.close()

            p.shader = LinearGradient(
                -30f, -80f, 40f, -30f,
                light, dark, Shader.TileMode.CLAMP
            )
            c.drawPath(cabin, p)
            p.shader = null

            // Стекло
            val glass = Path()
            glass.moveTo(-21f, -68f)
            glass.lineTo(28f, -68f)
            glass.lineTo(48f, -40f)
            glass.lineTo(-40f, -40f)
            glass.close()

            p.shader = LinearGradient(
                0f, -70f, 0f, -38f,
                Color.rgb(185, 235, 255),
                Color.rgb(20, 65, 110),
                Shader.TileMode.CLAMP
            )
            c.drawPath(glass, p)
            p.shader = null

            // Блики на стекле
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3f
            p.color = Color.argb(170, 255, 255, 255)
            c.drawLine(-17f, -65f, -5f, -45f, p)
            c.drawLine(4f, -65f, 15f, -45f, p)
            p.style = Paint.Style.FILL

            // Бампер
            gradient(c, 68f, 1f, 29f, 15f,
                Color.LTGRAY, Color.DKGRAY, 4f)

            // Фары
            glow(c, 79f, -16f, 26f,
                Color.argb(180, 255, 245, 180),
                Color.TRANSPARENT)

            color(Color.rgb(255, 250, 195))
            c.drawRoundRect(71f, -25f, 88f, -8f, 5f, 5f, p)

            color(Color.RED)
            c.drawRoundRect(-89f, -22f, -78f, -6f, 3f, 3f, p)

            // Блики кузова
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3f
            p.color = Color.argb(120, 255, 255, 255)
            c.drawLine(-68f, -22f, 45f, -22f, p)
            p.style = Paint.Style.FILL

            // Детали двигателя
            color(Color.rgb(45, 50, 55))
            c.drawRoundRect(-5f, -13f, 27f, -5f, 3f, 3f, p)

            color(Color.LTGRAY)
            for (i in 0..2) {
                c.drawRect(
                    i * 8f + 1f, -17f,
                    i * 8f + 5f, -9f, p
                )
            }

            c.restore()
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
                        x + Random.nextFloat() * 24f - 12f,
                        y + Random.nextFloat() * 12f - 6f,
                        Random.nextFloat() * 180f - 90f,
                        -Random.nextFloat() * 130f - 30f,
                        0.7f,
                        0.7f,
                        Random.nextFloat() * 6f + 3f,
                        particleColor
                    )
                )
            }

            while (particles.size > 120) {
                particles.removeAt(0)
            }
        }

        private fun updateParticles(dt: Float) {
            val iterator = particles.iterator()

            while (iterator.hasNext()) {
                val a = iterator.next()
                a.x += a.vx * dt
                a.y += a.vy * dt
                a.vy += 220f * dt
                a.life -= dt

                if (a.life <= 0f) iterator.remove()
            }

            cameraShake = (cameraShake - dt * 2f).coerceAtLeast(0f)
            landingFlash = (landingFlash - dt * 2f).coerceAtLeast(0f)
        }

        private fun drawParticles(c: Canvas) {
            for (a in particles) {
                val alpha = (255f * a.life / a.maxLife)
                    .toInt().coerceIn(0, 255)

                color(Color.argb(
                    alpha,
                    Color.red(a.color),
                    Color.green(a.color),
                    Color.blue(a.color)
                ))

                c.drawCircle(
                    a.x, a.y,
                    a.size * a.life / a.maxLife,
                    p
                )
            }
        }

        private fun drawGarage(c: Canvas) {
            gradient(c, 0f, 0f, SW, SH,
                Color.rgb(40, 110, 160),
                Color.rgb(5, 12, 28), 0f)

            // Световые полосы
            for (i in 0..7) {
                val x = i * 145f
                p.shader = LinearGradient(
                    x, 0f, x + 70f, 350f,
                    Color.argb(0, 120, 210, 255),
                    Color.argb(35, 120, 210, 255),
                    Shader.TileMode.CLAMP
                )
                c.drawRect(x, 0f, x + 70f, 350f, p)
                p.shader = null
            }

            // Пол
            gradient(c, 0f, 355f, SW, 205f,
                Color.rgb(75, 90, 105),
                Color.rgb(12, 18, 28), 0f)

            p.color = Color.argb(60, 200, 220, 240)
            p.strokeWidth = 2f

            for (i in 0..12) {
                val x = i * 90f
                c.drawLine(x, 355f, x - 60f, 560f, p)
            }

            glow(c, 750f, 260f, 170f,
                Color.argb(75, 80, 190, 255),
                Color.TRANSPARENT)

            text(c, "HILL TIGER GARAGE", 25f, 43f, 30f)

            gradient(c, 815f, 15f, 160f, 42f,
                Color.rgb(120, 85, 25),
                Color.rgb(55, 35, 10), 12f)

            text(c, "● $coins", 835f, 44f, 22f, Color.YELLOW)

            val car = cars[previewCar]
            val isOwned = owned(previewCar)

            text(c, "ТВОЯ МАШИНА", 650f, 83f, 18f)
            text(c, "${previewCar + 1}/15  ${car.name}",
                650f, 110f, 18f, Color.YELLOW)

            drawCar(c, 790f, 230f, 1f, 0f, car.color)

            text(c, "МАКС. СКОРОСТЬ: ${(car.maxSpeed + engine * 65f).toInt()}",
                650f, 310f, 14f)

            text(c, "УСКОРЕНИЕ: ${(car.acceleration + engine * 45f).toInt()}",
                650f, 333f, 14f)

            text(c, "СЦЕПЛЕНИЕ: ${"%.2f".format(car.grip + wheels * 0.12f)}",
                650f, 356f, 14f)

            button(c, 650f, 370f, 115f, 43f, "◀", Color.rgb(55, 115, 175))
            button(c, 815f, 370f, 115f, 43f, "▶", Color.rgb(55, 115, 175))

            val carLabel = when {
                !isOwned -> "КУПИТЬ: ${car.price}"
                selectedCar == previewCar -> "✓ ВЫБРАНА"
                else -> "ВЫБРАТЬ"
            }

            button(
                c, 650f, 420f, 280f, 43f,
                carLabel,
                if (isOwned) Color.rgb(35, 165, 80)
                else Color.rgb(190, 130, 25)
            )

            drawUpgrade(c, 25f, 105f, "ДВИГАТЕЛЬ", engine, 100)
            drawUpgrade(c, 300f, 105f, "КОЛЁСА", wheels, 120)
            drawUpgrade(c, 25f, 175f, "ПОДВЕСКА", suspension, 110)
            drawUpgrade(c, 300f, 175f, "ТОПЛИВНЫЙ БАК", tank, 90)

            text(c, "РЕКОРД: $bestDistance м", 25f, 285f, 18f, Color.YELLOW)

            button(
                c, 650f, 480f, 280f, 60f,
                "ВЫБРАТЬ КАРТУ",
                Color.rgb(35, 175, 85)
            )

            text(c, "15 МАШИН • 10 МИРОВ • 4 УЛУЧШЕНИЯ",
                25f, 520f, 17f, Color.LTGRAY)
        }

        private fun drawMaps(c: Canvas) {
            gradient(c, 0f, 0f, SW, SH,
                Color.rgb(15, 30, 55),
                Color.rgb(5, 12, 25), 0f)

            text(c, "ВЫБЕРИ МИР", 500f, 65f, 35f,
                Color.WHITE, Paint.Align.CENTER)

            for (i in 0 until 10) {
                val col = i % 5
                val row = i / 5
                val x = 20f + col * 196f
                val y = 110f + row * 150f

                gradient(c, x, y, 180f, 125f,
                    mapColors[i],
                    Color.rgb(20, 30, 45), 15f)

                // Миниатюрные холмы
                color(Color.argb(100, 0, 0, 0))
                val hill = Path()
                hill.moveTo(x, y + 100f)
                hill.quadTo(x + 40f, y + 35f, x + 85f, y + 90f)
                hill.quadTo(x + 135f, y + 25f, x + 180f, y + 85f)
                hill.lineTo(x + 180f, y + 125f)
                hill.lineTo(x, y + 125f)
                hill.close()
                c.drawPath(hill, p)

                if (selectedMap == i) {
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 4f
                    p.color = Color.YELLOW
                    c.drawRoundRect(x, y, x + 180f, y + 125f,
                        15f, 15f, p)
                    p.style = Paint.Style.FILL
                }

                text(
                    c, mapNames[i],
                    x + 90f, y + 110f, 15f,
                    Color.WHITE,
                    Paint.Align.CENTER
                )
            }

            button(c, 350f, 430f, 300f, 75f,
                "НАЧАТЬ ГОНКУ",
                Color.rgb(35, 175, 85))
        }

        private fun startRace() {
            screen = GAME
            finished = false
            gas = false
            brake = false

            speed = 0f
            distance = 0f
            carHeight = 0f
            verticalVelocity = 0f
            carAngle = 0f
            angularVelocity = 0f
            wheelRotation = 0f

            fuel = (100f + tank * 15f).coerceAtMost(175f)
            particles.clear()
            collectedCoins.clear()
            collectedCans.clear()

            cameraShake = 0f
            landingFlash = 0f
            dustPower = 0f
            lastFrame = 0L
            initialized = false
        }

        private fun finishGame() {
            if (finished) return

            finished = true
            gas = false
            brake = false

            lastDistance = (distance / 10f).toInt()
            lastReward = 25 + lastDistance / 10

            coins += lastReward

            if (lastDistance > bestDistance) {
                bestDistance = lastDistance
            }

            save()
            screen = RESULT
        }

        private fun updatePhysics(dt: Float) {
            if (finished) return

            val step = dt.coerceIn(0f, 0.035f)
            val car = cars[selectedCar]

            val enginePower = 1f + engine * 0.12f
            val gripPower = car.grip + wheels * 0.055f
            val suspensionPower = 1f + suspension * 0.12f
            val fuelPower = 1f + tank * 0.15f

            if (gas) {
                speed += car.acceleration * enginePower * step
                fuel -= 2.8f / fuelPower * step
                dustPower = (dustPower + step * 2f).coerceAtMost(1f)
            } else {
                speed *= 1f - 0.30f * step
                dustPower *= 0.94f
            }

            if (brake) {
                speed -= 520f * step
                if (speed < 0f) speed = 0f
            }

            speed = speed.coerceIn(0f, car.maxSpeed * enginePower)
            distance += speed * step
            wheelRotation += speed * step / 25f

            val ground = groundY(distance)
            val wasAirborne = carHeight > 8f

            if (wasAirborne) {
                verticalVelocity -= 1050f * step / suspensionPower
                carHeight += verticalVelocity * step

                if (gas) angularVelocity += 3.8f * step
                if (brake) angularVelocity -= 3.8f * step

                if (carHeight <= 0f) {
                    carHeight = 0f
                    verticalVelocity = 0f

                    cameraShake = 0.7f
                    landingFlash = 0.4f

                    addParticles(
                        320f, ground - 5f,
                        16, Color.rgb(190, 165, 125)
                    )

                    angularVelocity *= 0.3f
                }
            } else {
                val slope = (
                    groundY(distance + 30f) -
                    groundY(distance - 30f)
                ) / 60f

                val target = -atan(slope)

                carAngle += (target - carAngle) *
                    (4.5f * gripPower).coerceAtMost(9f) * step

                if (speed > 220f && Random.nextFloat() < 0.012f) {
                    verticalVelocity = 360f
                    carHeight = 1f
                }
            }

            carAngle += angularVelocity * step
            angularVelocity *= 0.995f

            if (dustPower > 0.1f &&
                Random.nextFloat() < 0.7f
            ) {
                addParticles(
                    280f,
                    ground - carHeight + 5f,
                    1,
                    if (selectedMap == 1) Color.WHITE
                    else Color.rgb(190, 155, 110)
                )
            }

            // Монеты
            val coinIndex = ((distance - 450f) / 260f).toInt()
            for (i in (coinIndex - 1).coerceAtLeast(0)..(coinIndex + 2).coerceAtLeast(0)) {
                val coinX = 450f + i * 260f

                if (coinX > distance - 20f &&
                    coinX < distance + 25f &&
                    !collectedCoins.contains(i)
                ) {
                    collectedCoins.add(i)
                    coins += 5
                    addParticles(320f, ground - 75f, 8, Color.YELLOW)
                    save()
                }
            }

            // Канистры топлива
            val canIndex = ((distance - 900f) / 1200f).toInt()
            for (i in (canIndex - 1).coerceAtLeast(0)..(canIndex + 2).coerceAtLeast(0)) {
                val canX = 900f + i * 1200f

                if (canX > distance - 20f &&
                    canX < distance + 25f &&
                    !collectedCans.contains(i)
                ) {
                    collectedCans.add(i)
                    fuel = (fuel + 35f).coerceAtMost(100f + tank * 15f)
                    addParticles(320f, ground - 65f, 12, Color.GREEN)
                }
            }

            fuel = fuel.coerceAtLeast(0f)

            updateParticles(step)

            val currentDistance = (distance / 10f).toInt()
            if (currentDistance > bestDistance) {
                bestDistance = currentDistance
                prefs.edit().putInt("best_distance", bestDistance).apply()
            }

            if (fuel <= 0f) finishGame()
        }

        private fun drawTerrain(c: Canvas) {
            val path = Path()
            val line = Path()

            var first = true
            var x = 0f

            while (x <= SW + 12f) {
                val worldX = distance + (x - 320f)
                val y = groundY(worldX)

                if (first) {
                    path.moveTo(x, y)
                    line.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                    line.lineTo(x, y)
                }

                x += 8f
            }

            path.lineTo(SW, SH)
            path.lineTo(0f, SH)
            path.close()

            val top = when (selectedMap) {
                1 -> Color.rgb(230, 245, 255)
                0, 3 -> Color.rgb(230, 180, 100)
                4 -> Color.rgb(175, 70, 40)
                6 -> Color.rgb(80, 90, 130)
                9 -> Color.rgb(65, 155, 145)
                else -> Color.rgb(100, 175, 75)
            }

            val bottom = when (selectedMap) {
                1 -> Color.rgb(100, 140, 170)
                0, 3 -> Color.rgb(110, 65, 35)
                4 -> Color.rgb(55, 25, 20)
                6 -> Color.rgb(20, 25, 50)
                9 -> Color.rgb(25, 80, 95)
                else -> Color.rgb(65, 45, 30)
            }

            p.shader = LinearGradient(
                0f, 400f, 0f, SH,
                top, bottom,
                Shader.TileMode.CLAMP
            )
            c.drawPath(path, p)
            p.shader = null

            p.style = Paint.Style.STROKE
            p.strokeWidth = 8f

            color(
                if (selectedMap == 1) Color.WHITE
                else if (selectedMap == 0 || selectedMap == 3)
                    Color.rgb(235, 195, 115)
                else Color.rgb(75, 195, 75)
            )

            c.drawPath(line, p)
            p.style = Paint.Style.FILL
        }

        private fun drawMountains(
            c: Canvas,
            baseY: Float,
            factor: Float,
            col1: Int,
            col2: Int,
            parallax: Float
        ) {
            val path = Path()
            path.moveTo(0f, SH)

            var x = -220f
            var index = 0

            val offset = distance * parallax % 220f

            while (x < SW + 220f) {
                val peak = baseY -
                    (45f + ((index * 37) % 90).toFloat()) * factor

                path.lineTo(x - offset, baseY)
                path.lineTo(x + 105f - offset, peak)
                path.lineTo(x + 220f - offset, baseY)

                x += 220f
                index++
            }

            path.lineTo(SW, SH)
            path.close()

            p.shader = LinearGradient(
                0f, baseY - 150f, 0f, SH,
                col1, col2,
                Shader.TileMode.CLAMP
            )
            c.drawPath(path, p)
            p.shader = null
        }

        private fun drawTree(c: Canvas, x: Float, y: Float, scale: Float) {
            color(Color.rgb(90, 55, 30))
            c.drawRoundRect(
                x - 5f * scale, y - 45f * scale,
                x + 5f * scale, y + 5f * scale,
                3f, 3f, p
            )

            color(Color.rgb(25, 110, 45))
            c.drawCircle(x, y - 65f * scale, 26f * scale, p)
            c.drawCircle(x - 18f * scale, y - 47f * scale, 22f * scale, p)
            c.drawCircle(x + 18f * scale, y - 47f * scale, 22f * scale, p)

            color(Color.rgb(75, 175, 65))
            c.drawCircle(x - 8f * scale, y - 72f * scale, 12f * scale, p)
        }

        private fun drawPickups(c: Canvas) {
            val firstCoin = ((distance - 450f) / 260f).toInt()

            for (i in (firstCoin - 1).coerceAtLeast(0)..(firstCoin + 5).coerceAtLeast(0)) {
                if (collectedCoins.contains(i)) continue

                val worldX = 450f + i * 260f
                val screenX = 320f + worldX - distance

                if (screenX in -30f..1030f) {
                    val y = groundY(worldX) - 65f

                    glow(c, screenX, y, 23f,
                        Color.argb(100, 255, 220, 50),
                        Color.TRANSPARENT)

                    color(Color.rgb(255, 195, 20))
                    c.drawCircle(screenX, y, 12f, p)

                    color(Color.rgb(255, 240, 100))
                    c.drawCircle(screenX - 3f, y - 3f, 4f, p)
                }
            }

            val firstCan = ((distance - 900f) / 1200f).toInt()

            for (i in (firstCan - 1).coerceAtLeast(0)..(firstCan + 3).coerceAtLeast(0)) {
                if (collectedCans.contains(i)) continue

                val worldX = 900f + i * 1200f
                val screenX = 320f + worldX - distance

                if (screenX in -30f..1030f) {
                    val y = groundY(worldX) - 55f

                    glow(c, screenX, y, 28f,
                        Color.argb(90, 50, 255, 90),
                        Color.TRANSPARENT)

                    gradient(c, screenX - 12f, y - 18f,
                        24f, 35f,
                        Color.rgb(130, 255, 120),
                        Color.rgb(15, 130, 45), 5f)

                    color(Color.WHITE)
                    c.drawRect(screenX - 5f, y - 22f,
                        screenX + 5f, y - 17f, p)
                }
            }
        }

        private fun drawGame(c: Canvas) {
            val skyTop = when (selectedMap) {
                1 -> Color.rgb(65, 135, 195)
                4 -> Color.rgb(65, 25, 30)
                6 -> Color.rgb(8, 12, 38)
                9 -> Color.rgb(40, 145, 190)
                else -> Color.rgb(55, 145, 220)
            }

            val skyBottom = when (selectedMap) {
                1 -> Color.rgb(195, 225, 245)
                4 -> Color.rgb(230, 105, 45)
                6 -> Color.rgb(55, 65, 115)
                else -> Color.rgb(190, 225, 245)
            }

            gradient(c, 0f, 0f, SW, SH, skyTop, skyBottom, 0f)

            // Солнце
            val sunX = 780f
            val sunY = 100f

            glow(c, sunX, sunY, 115f,
                Color.argb(130, 255, 240, 160),
                Color.TRANSPARENT)

            color(Color.rgb(255, 240, 175))
            c.drawCircle(sunX, sunY, 30f, p)

            if (selectedMap == 6) {
                color(Color.rgb(235, 240, 255))
                c.drawCircle(sunX, sunY, 26f, p)
            }

            // Облака
            for (i in 0..6) {
                val cloudX =
                    ((i * 230f - distance * 0.08f) %
                        (SW + 250f) + SW + 250f) %
                        (SW + 250f) - 100f

                val cloudY = 75f + (i % 3) * 55f

                p.color = Color.argb(
                    if (selectedMap == 6) 65 else 175,
                    255, 255, 255
                )

                c.drawCircle(cloudX, cloudY, 20f, p)
                c.drawCircle(cloudX + 22f, cloudY - 8f, 25f, p)
                c.drawCircle(cloudX + 48f, cloudY, 19f, p)
                c.drawRoundRect(
                    cloudX - 5f, cloudY - 5f,
                    cloudX + 55f, cloudY + 13f,
                    12f, 12f, p
                )
            }

            // Далёкие горы
            drawMountains(
                c, 350f, 0.85f,
                Color.rgb(115, 155, 180),
                Color.rgb(65, 95, 125),
                0.12f
            )

            // Ближние горы
            drawMountains(
                c, 405f, 1.15f,
                Color.rgb(75, 125, 110),
                Color.rgb(35, 80, 65),
                0.28f
            )

            // Снег на зимней карте
            if (selectedMap == 1) {
                color(Color.argb(210, 240, 250, 255))
                for (i in 0..6) {
                    val x = i * 180f - (distance * 0.12f % 180f)
                    val path = Path()
                    path.moveTo(x + 55f, 300f)
                    path.lineTo(x + 95f, 235f)
                    path.lineTo(x + 135f, 300f)
                    path.close()
                    c.drawPath(path, p)
                }
            }

            // Деревья
            if (selectedMap == 2 || selectedMap == 5 || selectedMap == 8) {
                for (i in 0..12) {
                    val x =
                        ((i * 120f - distance * 0.38f) %
                            (SW + 150f) + SW + 150f) %
                            (SW + 150f) - 70f

                    drawTree(c, x, 410f, 0.7f + (i % 3) * 0.15f)
                }
            }

            // Земля
            drawTerrain(c)

            // Подбор предметов
            drawPickups(c)

            // Камера и машина
            val shakeX = if (cameraShake > 0.01f)
                Random.nextFloat() * cameraShake * 8f else 0f

            val shakeY = if (cameraShake > 0.01f)
                Random.nextFloat() * cameraShake * 5f else 0f

            c.save()
            c.translate(shakeX, shakeY)

            val carGround = groundY(distance)
            val carScreenY = carGround - carHeight - 25f

            drawCar(
                c, 320f, carScreenY,
                1f, carAngle,
                cars[selectedCar].color
            )

            drawParticles(c)
            c.restore()

            if (landingFlash > 0f) {
                p.color = Color.argb(
                    (landingFlash * 80f).toInt().coerceIn(0, 80),
                    255, 255, 255
                )
                c.drawRect(0f, 0f, SW, SH, p)
            }

            // HUD
            gradient(c, 12f, 10f, 330f, 105f,
                Color.argb(220, 10, 20, 35),
                Color.argb(170, 15, 30, 45), 12f)

            text(c, "ДИСТАНЦИЯ: ${(distance / 10f).toInt()} м",
                25f, 40f, 22f)

            text(c, "ТОПЛИВО",
                25f, 72f, 15f)

            gradient(c, 105f, 55f, 210f, 20f,
                Color.DKGRAY, Color.BLACK, 7f)

            val maxFuel = 100f + tank * 15f
            val fuelRatio = (fuel / maxFuel).coerceIn(0f, 1f)

            gradient(
                c, 105f, 55f,
                210f * fuelRatio, 20f,
                if (fuelRatio < 0.25f) Color.RED
                else Color.rgb(80, 230, 100),
                Color.rgb(20, 130, 50), 7f
            )

            text(c, "МОНЕТЫ: $coins",
                800f, 38f, 21f, Color.YELLOW)

            text(c, "РЕКОРД: $bestDistance м",
                800f, 65f, 15f)

            // Педали
            button(c, 700f, 420f, 125f, 115f,
                "ТОРМОЗ", Color.rgb(190, 60, 55))

            button(c, 855f, 420f, 125f, 115f,
                "ГАЗ", Color.rgb(35, 165, 75))
        }

        private fun drawResult(c: Canvas) {
            gradient(c, 0f, 0f, SW, SH,
                Color.rgb(10, 25, 45),
                Color.rgb(30, 55, 80), 0f)

            glow(c, 500f, 200f, 250f,
                Color.argb(75, 60, 170, 255),
                Color.TRANSPARENT)

            text(c, "ГОНКА ЗАВЕРШЕНА",
                500f, 100f, 38f,
                Color.WHITE, Paint.Align.CENTER)

            drawCar(c, 500f, 220f, 0.85f,
                0f, cars[selectedCar].color)

            text(c, "ДИСТАНЦИЯ",
                500f, 330f, 20f,
                Color.LTGRAY, Paint.Align.CENTER)

            text(c, "$lastDistance м",
                500f, 375f, 42f,
                Color.YELLOW, Paint.Align.CENTER)

            text(c, "+$lastReward МОНЕТ",
                500f, 415f, 24f,
                Color.rgb(255, 220, 70),
                Paint.Align.CENTER)

            text(c, "РЕКОРД: $bestDistance м",
                500f, 450f, 18f,
                Color.WHITE, Paint.Align.CENTER)

            button(c, 350f, 475f, 300f, 65f,
                "В ГАРАЖ", Color.rgb(35, 165, 85))
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val sx = width.toFloat() / SW
            val sy = height.toFloat() / SH

            canvas.save()
            canvas.scale(sx, sy)

            animationTime += 0.016f

            when (screen) {
                GARAGE -> drawGarage(canvas)
                MAPS -> drawMaps(canvas)
                GAME -> {
                    val now = System.nanoTime()

                    if (!initialized) {
                        lastFrame = now
                        initialized = true
                    }

                    val dt = ((now - lastFrame) / 1_000_000_000f)
                        .coerceIn(0f, 0.035f)

                    lastFrame = now

                    updatePhysics(dt)
                    drawGame(canvas)
                }
                RESULT -> drawResult(canvas)
            }

            canvas.restore()

            if (screen == GAME) {
                postInvalidateOnAnimation()
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val x = event.x * SW / width.toFloat()
            val y = event.y * SH / height.toFloat()

            when (event.action) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE -> {
                    if (screen == GAME) {
                        gas = x > 840f && y > 390f
                        brake = x in 680f..840f && y > 390f
                    }
                    return true
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    if (screen == GAME) {
                        gas = false
                        brake = false
                        return true
                    }

                    if (screen == GARAGE) {
                        if (x in 640f..780f && y in 365f..420f) {
                            previewCar =
                                (previewCar - 1 + cars.size) % cars.size
                        } else if (x in 805f..950f && y in 365f..420f) {
                            previewCar =
                                (previewCar + 1) % cars.size
                        } else if (x in 640f..950f && y in 415f..470f) {
                            val car = cars[previewCar]

                            if (owned(previewCar)) {
                                selectedCar = previewCar
                                save()
                            } else if (coins >= car.price) {
                                coins -= car.price
                                ownedCars = ownedCars or (1 shl previewCar)
                                selectedCar = previewCar
                                save()
                            }
                        } else if (x in 640f..960f && y > 470f) {
                            screen = MAPS
                        } else if (x in 20f..280f && y in 95f..165f) {
                            buyUpgrade(0)
                        } else if (x in 295f..570f && y in 95f..165f) {
                            buyUpgrade(1)
                        } else if (x in 20f..280f && y in 165f..235f) {
                            buyUpgrade(2)
                        } else if (x in 295f..570f && y in 165f..235f) {
                            buyUpgrade(3)
                        }
                    } else if (screen == MAPS) {
                        if (y in 100f..390f) {
                            val col = ((x - 20f) / 196f).toInt()
                            val row = if (y > 260f) 1 else 0

                            if (col in 0..4) {
                                selectedMap = row * 5 + col
                                save()
                            }
                        } else if (y > 420f) {
                            save()
                            startRace()
                        }
                    } else if (screen == RESULT) {
                        if (y > 450f) {
                            screen = GARAGE
                            previewCar = selectedCar
                        }
                    }

                    invalidate()
                    return true
                }
            }

            return true
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }
}