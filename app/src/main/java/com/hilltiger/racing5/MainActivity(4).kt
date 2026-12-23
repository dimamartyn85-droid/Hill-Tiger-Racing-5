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
import java.util.Locale

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        setContentView(GameView())
    }

    private data class CarData(
        val name: String,
        val price: Int,
        val maxSpeed: Float,
        val acceleration: Float,
        val grip: Float,
        val color: Int,
        val weight: Float
    )

    private data class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        var life: Float, val maxLife: Float, var size: Float, val color: Int
    )

    inner class GameView : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val prefs = getSharedPreferences("tiger_garage", Context.MODE_PRIVATE)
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
        private var ownedMask = 1L
        private var selectedMap = 0
        private var engine = 0
        private var wheels = 0
        private var suspension = 0
        private var tank = 0
        private var bestDistance = 0
        private var lastDistance = 0
        private var lastReward = 0
        private var stuntCount = 0
        private var missionReward = 0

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
        private var stuntRotation = 0f
        private var stuntDirection = 0
        private var stuntInProgress = false
        private var stuntStartAngle = 0f
        private var stuntRewarded = false
        private var cameraShake = 0f
        private var landingFlash = 0f
        private var dustPower = 0f
        private var animationTime = 0f
        private var lastFrame = 0L
        private var initialized = false
        private val particles = ArrayList<Particle>()
        private val collectedCoins = HashSet<Int>()
        private val collectedCans = HashSet<Int>()
        private val completedMissions = HashSet<Int>()

        private val cars = arrayOf(
            CarData("TIGER BUGGY",0,550f,270f,1.00f,Color.rgb(244,145,35),1.00f),
            CarData("MONSTER",500,600f,290f,1.05f,Color.rgb(220,55,45),1.18f),
            CarData("THUNDER",1000,680f,320f,1.18f,Color.rgb(45,130,220),0.94f),
            CarData("TIGER X",2000,720f,340f,1.22f,Color.rgb(35,35,42),0.92f),
            CarData("JUNGLE",2800,660f,325f,1.35f,Color.rgb(45,155,65),1.02f),
            CarData("SANDSTORM",3500,700f,350f,1.12f,Color.rgb(210,155,65),1.04f),
            CarData("ICE BEAST",4200,710f,335f,1.28f,Color.rgb(100,205,235),1.08f),
            CarData("PHANTOM",5000,760f,350f,1.20f,Color.rgb(110,90,170),0.90f),
            CarData("RAPTOR",6000,790f,370f,1.30f,Color.rgb(65,75,85),1.00f),
            CarData("FIRE TIGER",7000,800f,385f,1.25f,Color.rgb(235,75,25),1.02f),
            CarData("BLIZZARD",8000,780f,370f,1.42f,Color.rgb(225,240,255),1.10f),
            CarData("TITAN",10000,820f,400f,1.48f,Color.rgb(100,105,115),1.28f),
            CarData("GOLDEN TIGER",12000,850f,410f,1.38f,Color.rgb(245,185,35),1.05f),
            CarData("NEON X",15000,900f,430f,1.50f,Color.rgb(35,230,210),0.88f),
            CarData("TIGER LEGEND",20000,950f,460f,1.60f,Color.rgb(245,80,155),0.95f),
            CarData("TIGER SPORT",22000,970f,475f,1.55f,Color.rgb(230,40,65),0.86f),
            CarData("DESERT WOLF",24000,920f,455f,1.62f,Color.rgb(190,145,80),1.02f),
            CarData("ARCTIC FOX",26000,940f,460f,1.68f,Color.rgb(150,225,255),0.93f),
            CarData("JUNGLE KING",28000,960f,470f,1.72f,Color.rgb(35,125,55),1.10f),
            CarData("RED DRAGON",30000,990f,490f,1.58f,Color.rgb(180,30,35),1.04f),
            CarData("THUNDER MAX",32000,1020f,500f,1.60f,Color.rgb(40,100,230),0.90f),
            CarData("MEGA MONSTER",35000,980f,510f,1.75f,Color.rgb(90,115,45),1.35f),
            CarData("CYBER TIGER",38000,1050f,520f,1.78f,Color.rgb(40,235,190),0.88f),
            CarData("SHADOW RIDER",40000,1030f,505f,1.70f,Color.rgb(45,45,65),0.92f),
            CarData("GOLDEN BEAST",43000,1080f,530f,1.74f,Color.rgb(245,195,45),1.12f),
            CarData("LAVA CRUSHER",46000,1010f,525f,1.82f,Color.rgb(225,75,20),1.30f),
            CarData("SNOW PANTHER",49000,1060f,520f,1.86f,Color.rgb(210,240,255),0.98f),
            CarData("TURBO RHINO",52000,1100f,550f,1.80f,Color.rgb(110,125,145),1.25f),
            CarData("NEON PHANTOM",56000,1120f,560f,1.88f,Color.rgb(155,65,240),0.86f),
            CarData("ROCKET BUGGY",60000,1160f,590f,1.72f,Color.rgb(245,100,35),0.82f),
            CarData("IRON TITAN",65000,1110f,575f,1.95f,Color.rgb(85,95,105),1.42f),
            CarData("STORM CHASER",70000,1180f,600f,1.90f,Color.rgb(70,170,220),0.94f),
            CarData("WILD EAGLE",76000,1200f,610f,1.92f,Color.rgb(160,105,55),0.90f),
            CarData("DIAMOND TIGER",85000,1240f,630f,2.00f,Color.rgb(100,235,255),0.92f),
            CarData("ULTIMATE LEGEND",100000,1300f,660f,2.08f,Color.rgb(255,80,185),0.88f)
        )

        private val mapNames = arrayOf(
            "ПУСТЫНЯ","СНЕЖНЫЕ ГОРЫ","ЗЕЛЁНЫЙ ЛЕС","ТРОПИКИ","ВУЛКАН",
            "ФЕРМА","НОЧНАЯ ДОЛИНА","КРАСНЫЙ КАНЬОН","ОСЕННИЙ ЛЕС","ПОБЕРЕЖЬЕ",
            "ТРОПИЧЕСКИЙ ОСТРОВ","ЛЕДЯНОЕ ОЗЕРО","ДЖУНГЛИ","ЛУНА","МАРС",
            "НОЧНОЙ ГОРОД","ДОЛИНА ДИНОЗАВРОВ","ЗАТЕРЯННЫЙ ХРАМ","РАДУЖНЫЕ ХОЛМЫ","ЗАБРОШЕННАЯ ШАХТА",
            "САВАННА","ГОРОД БУДУЩЕГО","КОСМИЧЕСКАЯ СТАНЦИЯ","ДОЛИНА ГИГАНТОВ","ОСТРОВ СОКРОВИЩ",
            "ГОРЫ ДРАКОНОВ","ПЕСЧАНАЯ БУРЯ","СЕВЕРНОЕ СИЯНИЕ","ЛЕС ГРИБОВ","ХРУСТАЛЬНЫЕ ПЕЩЕРЫ"
        )
        private val mapColors = intArrayOf(
            Color.rgb(220,145,65),Color.rgb(105,175,225),Color.rgb(50,145,75),
            Color.rgb(30,165,145),Color.rgb(195,70,40),Color.rgb(150,180,90),
            Color.rgb(45,55,110),Color.rgb(175,75,55),Color.rgb(195,125,50),
            Color.rgb(45,145,175),Color.rgb(30,175,155),Color.rgb(125,190,230),
            Color.rgb(35,115,65),Color.rgb(65,65,100),Color.rgb(190,75,45),
            Color.rgb(55,65,105),Color.rgb(110,145,65),Color.rgb(130,100,65),
            Color.rgb(160,100,210),Color.rgb(75,75,85),Color.rgb(180,155,75),
            Color.rgb(50,135,190),Color.rgb(45,65,125),Color.rgb(115,100,85),
            Color.rgb(35,145,155),Color.rgb(95,65,145),Color.rgb(200,145,65),
            Color.rgb(45,105,165),Color.rgb(75,155,100),Color.rgb(90,155,190)
        )

        init {
            coins = prefs.getInt("coins",250)
            engine = prefs.getInt("engine",0).coerceIn(0,5)
            wheels = prefs.getInt("wheels",0).coerceIn(0,5)
            suspension = prefs.getInt("suspension",0).coerceIn(0,5)
            tank = prefs.getInt("tank",0).coerceIn(0,5)
            selectedMap = prefs.getInt("selected_map",0).coerceIn(0,29)
            selectedCar = prefs.getInt("selected_car",0).coerceIn(0,34)
            previewCar = selectedCar
            ownedMask = prefs.getLong("owned_cars_mask",prefs.getInt("owned_cars",1).toLong()) or 1L
            bestDistance = prefs.getInt("best_distance",0)
        }

        private fun save() {
            prefs.edit().putInt("coins",coins).putInt("engine",engine)
                .putInt("wheels",wheels).putInt("suspension",suspension)
                .putInt("tank",tank).putInt("selected_map",selectedMap)
                .putInt("selected_car",selectedCar)
                .putInt("owned_cars",ownedMask.toInt())
                .putLong("owned_cars_mask",ownedMask)
                .putInt("best_distance",bestDistance).apply()
        }

        private fun owned(i:Int) = (ownedMask and (1L shl i)) != 0L

        private fun color(c:Int) {
            p.shader = null
            p.style = Paint.Style.FILL
            p.color = c
            p.alpha = 255
        }

        private fun gradient(c:Canvas,x:Float,y:Float,w:Float,h:Float,top:Int,bottom:Int,r:Float=12f) {
            p.shader = LinearGradient(x,y,x,y+h,top,bottom,Shader.TileMode.CLAMP)
            p.style = Paint.Style.FILL
            c.drawRoundRect(x,y,x+w,y+h,r,r,p)
            p.shader = null
        }

        private fun glow(c:Canvas,x:Float,y:Float,r:Float,center:Int,edge:Int) {
            p.shader = RadialGradient(x,y,r,intArrayOf(center,edge,Color.TRANSPARENT),
                floatArrayOf(0f,0.55f,1f),Shader.TileMode.CLAMP)
            c.drawCircle(x,y,r,p)
            p.shader = null
        }

        private fun text(c:Canvas,s:String,x:Float,y:Float,size:Float,col:Int=Color.WHITE,align:Paint.Align=Paint.Align.LEFT) {
            color(col)
            p.textSize = size
            p.textAlign = align
            p.typeface = Typeface.create("sans-serif-condensed",Typeface.BOLD)
            p.setShadowLayer(3f,1f,2f,Color.BLACK)
            c.drawText(s,x,y,p)
            p.clearShadowLayer()
            p.textAlign = Paint.Align.LEFT
        }

        private fun button(c:Canvas,x:Float,y:Float,w:Float,h:Float,label:String,base:Int) {
            val lighter = Color.rgb((Color.red(base)*1.2f).toInt().coerceAtMost(255),
                (Color.green(base)*1.2f).toInt().coerceAtMost(255),
                (Color.blue(base)*1.2f).toInt().coerceAtMost(255))
            glow(c,x+w/2f,y+h,w*0.7f,Color.argb(65,Color.red(base),Color.green(base),Color.blue(base)),Color.TRANSPARENT)
            gradient(c,x,y,w,h,lighter,base,14f)
            color(Color.argb(55,255,255,255))
            c.drawRoundRect(x+5f,y+4f,x+w-5f,y+h*.35f,8f,8f,p)
            text(c,label,x+w/2f,y+h*.64f,min(22f,h*.36f),Color.WHITE,Paint.Align.CENTER)
        }

        private fun groundY(x:Float):Float {
            val a:Float
            val b:Float
            val f1:Float
            val f2:Float
            when(selectedMap) {
                0,26 -> { a=38f;b=22f;f1=.008f;f2=.003f }
                1,11,27 -> { a=65f;b=38f;f1=.011f;f2=.005f }
                2,8,12,28 -> { a=30f;b=18f;f1=.007f;f2=.003f }
                3,10,24 -> { a=43f;b=24f;f1=.009f;f2=.004f }
                4,25 -> { a=58f;b=34f;f1=.012f;f2=.005f }
                5,20 -> { a=25f;b=17f;f1=.006f;f2=.003f }
                6,15,21,22 -> { a=48f;b=28f;f1=.009f;f2=.004f }
                7,16,23 -> { a=70f;b=35f;f1=.012f;f2=.004f }
                9 -> { a=32f;b=20f;f1=.007f;f2=.003f }
                13,14 -> { a=45f;b=27f;f1=.010f;f2=.004f }
                17,19,29 -> { a=52f;b=30f;f1=.010f;f2=.006f }
                18 -> { a=36f;b=26f;f1=.008f;f2=.003f }
                else -> { a=40f;b=22f;f1=.008f;f2=.004f }
            }
            return 425f-sin(x*f1)*a-sin(x*f2)*b
        }

        private fun upgradeCost(level:Int,base:Int)=base*(level+1)

        private fun buyUpgrade(type:Int) {
            val level=when(type){0->engine;1->wheels;2->suspension;else->tank}
            if(level>=5)return
            val base=when(type){0->100;1->120;2->110;else->90}
            val cost=upgradeCost(level,base)
            if(coins<cost)return
            coins-=cost
            when(type){0->engine++;1->wheels++;2->suspension++;3->tank++}
            save()
        }

        private fun drawUpgrade(c:Canvas,x:Float,y:Float,title:String,level:Int,base:Int) {
            gradient(c,x,y,250f,55f,Color.rgb(70,120,160),Color.rgb(18,35,60))
            text(c,title,x+12f,y+19f,15f)
            text(c,"УРОВЕНЬ $level/5",x+12f,y+41f,12f,Color.rgb(160,220,255))
            text(c,if(level>=5)"MAX" else "${upgradeCost(level,base)}",x+225f,y+34f,16f,Color.YELLOW,Paint.Align.RIGHT)
            for(i in 0 until 5){color(if(i<level)Color.YELLOW else Color.DKGRAY);c.drawCircle(x+115f+i*17f,y+39f,4f,p)}
        }

        private fun drawCar(c:Canvas,x:Float,y:Float,scale:Float,angle:Float,bodyColor:Int) {
            c.save()
            c.translate(x,y)
            c.rotate(angle*180f/PI.toFloat())
            c.scale(scale,scale)
            val dark=Color.rgb((Color.red(bodyColor)*.42f).toInt(),(Color.green(bodyColor)*.42f).toInt(),(Color.blue(bodyColor)*.42f).toInt())
            val light=Color.rgb((Color.red(bodyColor)*1.22f).toInt().coerceAtMost(255),(Color.green(bodyColor)*1.22f).toInt().coerceAtMost(255),(Color.blue(bodyColor)*1.22f).toInt().coerceAtMost(255))

            // Мягкая тень и подвеска.
            color(Color.argb(95,0,0,0));c.drawOval(-91f,34f,91f,59f,p)
            p.style=Paint.Style.STROKE;p.strokeWidth=8f;p.strokeCap=Paint.Cap.ROUND;p.color=Color.rgb(48,52,58)
            c.drawLine(-57f,10f,-48f,25f,p);c.drawLine(48f,10f,57f,25f,p);p.style=Paint.Style.FILL

            // Детализированные внедорожные колёса.
            for(wx in listOf(-55f,55f)) {
                color(Color.rgb(7,9,13));c.drawCircle(wx,22f,31f,p)
                color(Color.rgb(25,29,34));c.drawCircle(wx,22f,26f,p)
                p.style=Paint.Style.STROKE;p.strokeWidth=4f;p.strokeCap=Paint.Cap.ROUND;p.color=Color.rgb(78,83,91)
                for(i in 0..13){val a=wheelRotation+i*PI.toFloat()/7f;c.drawLine(wx+cos(a)*22f,22f+sin(a)*22f,wx+cos(a)*29f,22f+sin(a)*29f,p)}
                p.style=Paint.Style.FILL
                p.shader=RadialGradient(wx-6f,13f,23f,intArrayOf(Color.rgb(220,230,238),Color.rgb(105,120,135),Color.rgb(35,42,50)),null,Shader.TileMode.CLAMP)
                c.drawCircle(wx,22f,19f,p);p.shader=null
                color(Color.rgb(45,53,64));c.drawCircle(wx,22f,11f,p)
                color(Color.rgb(175,190,205));c.drawCircle(wx,22f,4f,p)
                p.style=Paint.Style.STROKE;p.strokeWidth=2f;p.color=Color.argb(150,210,220,230)
                for(i in 0..5){val a=i*PI.toFloat()/3f;c.drawLine(wx+cos(a)*5f,22f+sin(a)*5f,wx+cos(a)*15f,22f+sin(a)*15f,p)}
                p.style=Paint.Style.FILL
            }

            // Крылья, днище и кузов с градиентом.
            color(dark);c.drawRoundRect(-91f,-20f,91f,29f,15f,15f,p)
            gradient(c,-87f,-6f,174f,25f,Color.rgb(120,130,140),Color.rgb(35,40,48),7f)
            gradient(c,-91f,-31f,182f,49f,light,dark,15f)
            // Расширители арок.
            color(Color.argb(210,24,28,34));c.drawArc(-87f,-17f,-22f,48f,180f,180f,false,p);c.drawArc(22f,-17f,87f,48f,180f,180f,false,p)
            p.style=Paint.Style.STROKE;p.strokeWidth=5f;p.color=Color.rgb(28,32,38)
            c.drawArc(-87f,-17f,-22f,48f,180f,180f,false,p);c.drawArc(22f,-17f,87f,48f,180f,180f,false,p);p.style=Paint.Style.FILL

            // Кабина и панорамное стекло.
            val cabin=Path();cabin.moveTo(-55f,-32f);cabin.lineTo(-31f,-73f);cabin.quadTo(-24f,-82f,-9f,-82f);cabin.lineTo(31f,-82f);cabin.quadTo(48f,-79f,57f,-64f);cabin.lineTo(70f,-32f);cabin.close()
            p.shader=LinearGradient(-25f,-82f,45f,-30f,light,dark,Shader.TileMode.CLAMP);c.drawPath(cabin,p);p.shader=null
            p.style=Paint.Style.STROKE;p.strokeWidth=3f;p.color=Color.argb(190,35,42,50);c.drawPath(cabin,p);p.style=Paint.Style.FILL
            val glass=Path();glass.moveTo(-25f,-69f);glass.lineTo(29f,-69f);glass.lineTo(51f,-39f);glass.lineTo(-43f,-39f);glass.close()
            p.shader=LinearGradient(0f,-72f,0f,-37f,Color.rgb(190,235,255),Color.rgb(24,73,112),Shader.TileMode.CLAMP);c.drawPath(glass,p);p.shader=null
            p.style=Paint.Style.STROKE;p.strokeWidth=3f;p.color=Color.argb(190,235,250,255)
            c.drawLine(-18f,-65f,-7f,-44f,p);c.drawLine(4f,-67f,16f,-44f,p)
            p.strokeWidth=2f;p.color=Color.argb(100,255,255,255);c.drawLine(-35f,-63f,-18f,-63f,p);p.style=Paint.Style.FILL

            // Дверь, ручка, боковая полоса и бамперы.
            p.style=Paint.Style.STROKE;p.strokeWidth=2f;p.color=Color.argb(120,35,35,35);c.drawLine(4f,-30f,4f,10f,p);c.drawLine(4f,10f,48f,10f,p);p.style=Paint.Style.FILL
            color(Color.argb(180,255,255,255));c.drawRoundRect(-67f,-19f,34f,-15f,2f,2f,p)
            color(Color.rgb(65,70,78));c.drawRoundRect(12f,-18f,28f,-14f,3f,3f,p)
            gradient(c,70f,0f,27f,17f,Color.LTGRAY,Color.DKGRAY,5f)
            color(Color.rgb(45,50,58));c.drawRoundRect(-98f,3f,-83f,16f,4f,4f,p)
            glow(c,82f,-14f,27f,Color.argb(150,255,245,180),Color.TRANSPARENT)
            color(Color.rgb(255,250,205));c.drawRoundRect(72f,-25f,91f,-7f,5f,5f,p)
            color(Color.rgb(240,35,30));c.drawRoundRect(-91f,-25f,-80f,-8f,3f,3f,p)
            // Небольшой спортивный спойлер.
            gradient(c,-93f,-43f,25f,7f,Color.rgb(70,75,82),Color.rgb(20,25,30),3f)
            c.restore()
        }

        private fun addParticles(x:Float,y:Float,amount:Int,col:Int) {
            repeat(amount) {
                particles.add(Particle(x+Random.nextFloat()*24f-12f,y+Random.nextFloat()*12f-6f,
                    Random.nextFloat()*180f-90f,-Random.nextFloat()*130f-30f,.7f,.7f,Random.nextFloat()*6f+3f,col))
            }
            while(particles.size>140)particles.removeAt(0)
        }

        private fun updateParticles(dt:Float) {
            val it=particles.iterator()
            while(it.hasNext()){val a=it.next();a.x+=a.vx*dt;a.y+=a.vy*dt;a.vy+=220f*dt;a.life-=dt;if(a.life<=0f)it.remove()}
            cameraShake=(cameraShake-dt*2f).coerceAtLeast(0f)
            landingFlash=(landingFlash-dt*2f).coerceAtLeast(0f)
        }

        private fun drawParticles(c:Canvas) {
            for(a in particles){val alpha=(255f*a.life/a.maxLife).toInt().coerceIn(0,255);color(Color.argb(alpha,Color.red(a.color),Color.green(a.color),Color.blue(a.color)));c.drawCircle(a.x,a.y,a.size*a.life/a.maxLife,p)}
        }

        private fun drawGarage(c:Canvas) {
            gradient(c,0f,0f,SW,SH,Color.rgb(40,110,160),Color.rgb(5,12,28),0f)
            for(i in 0..7){val x=i*145f;p.shader=LinearGradient(x,0f,x+70f,350f,Color.TRANSPARENT,Color.argb(35,120,210,255),Shader.TileMode.CLAMP);c.drawRect(x,0f,x+70f,350f,p);p.shader=null}
            gradient(c,0f,355f,SW,205f,Color.rgb(75,90,105),Color.rgb(12,18,28),0f)
            p.color=Color.argb(60,200,220,240);p.strokeWidth=2f
            for(i in 0..12)c.drawLine(i*90f,355f,i*90f-60f,560f,p)
            glow(c,750f,260f,170f,Color.argb(75,80,190,255),Color.TRANSPARENT)
            text(c,"HILL TIGER RACING 5",25f,43f,30f)
            gradient(c,815f,15f,160f,42f,Color.rgb(120,85,25),Color.rgb(55,35,10),12f)
            text(c,"● $coins",835f,44f,22f,Color.YELLOW)
            val car=cars[previewCar]
            text(c,"ТВОЯ МАШИНА",650f,83f,18f)
            text(c,"${previewCar+1}/${cars.size}  ${car.name}",650f,110f,18f,Color.YELLOW)
            drawCar(c,790f,230f,1f,0f,car.color)
            text(c,"МАКС. СКОРОСТЬ: ${(car.maxSpeed+engine*65f).toInt()}",650f,310f,14f)
            text(c,"УСКОРЕНИЕ: ${(car.acceleration+engine*45f).toInt()}",650f,333f,14f)
            text(c,"СЦЕПЛЕНИЕ: ${String.format(Locale.US,"%.2f",car.grip+wheels*.12f)}",650f,356f,14f)
            button(c,650f,370f,115f,43f,"◀",Color.rgb(55,115,175))
            button(c,815f,370f,115f,43f,"▶",Color.rgb(55,115,175))
            val label=when{!owned(previewCar)->"КУПИТЬ: ${car.price}";selectedCar==previewCar->"✓ ВЫБРАНА";else->"ВЫБРАТЬ"}
            button(c,650f,420f,280f,43f,label,if(owned(previewCar))Color.rgb(35,165,80) else Color.rgb(190,130,25))
            drawUpgrade(c,25f,105f,"ДВИГАТЕЛЬ",engine,100)
            drawUpgrade(c,300f,105f,"КОЛЁСА",wheels,120)
            drawUpgrade(c,25f,175f,"ПОДВЕСКА",suspension,110)
            drawUpgrade(c,300f,175f,"ТОПЛИВНЫЙ БАК",tank,90)
            text(c,"РЕКОРД: $bestDistance м",25f,285f,18f,Color.YELLOW)
            button(c,650f,480f,280f,60f,"ВЫБРАТЬ КАРТУ",Color.rgb(35,175,85))
            text(c,"${cars.size} МАШИН • ${mapNames.size} МИРОВ • 4 УЛУЧШЕНИЯ",25f,520f,17f,Color.LTGRAY)
        }

        private fun drawMaps(c:Canvas) {
            gradient(c,0f,0f,SW,SH,Color.rgb(15,30,55),Color.rgb(5,12,25),0f)
            text(c,"ВЫБЕРИ МИР",500f,48f,32f,Color.WHITE,Paint.Align.CENTER)
            // 6 columns x 5 rows: все 30 карт доступны на одном экране
            for(i in mapNames.indices) {
                val col=i%6
                val row=i/6
                val x=15f+col*163f
                val y=68f+row*78f
                gradient(c,x,y,151f,67f,mapColors[i],Color.rgb(20,30,45),10f)
                color(Color.argb(90,0,0,0))
                val hill=Path();hill.moveTo(x,y+55f);hill.quadTo(x+35f,y+12f,x+70f,y+50f)
                hill.quadTo(x+110f,y+5f,x+151f,y+48f);hill.lineTo(x+151f,y+67f);hill.lineTo(x,y+67f);hill.close();c.drawPath(hill,p)
                if(selectedMap==i){p.style=Paint.Style.STROKE;p.strokeWidth=3f;p.color=Color.YELLOW;c.drawRoundRect(x,y,x+151f,y+67f,10f,10f,p);p.style=Paint.Style.FILL}
                text(c,"${i+1}. ${mapNames[i]}",x+75f,y+59f,11.5f,Color.WHITE,Paint.Align.CENTER)
            }
            button(c,350f,470f,300f,65f,"НАЧАТЬ ГОНКУ",Color.rgb(35,175,85))
        }

        private fun startRace() {
            screen=GAME;finished=false;gas=false;brake=false;airborne=false
            speed=0f;distance=0f;carHeight=0f;verticalVelocity=0f;carAngle=0f;angularVelocity=0f;wheelRotation=0f
            fuel=(100f+tank*15f).coerceAtMost(175f)
            particles.clear();collectedCoins.clear();collectedCans.clear()
            stuntCount=0;missionReward=0;completedMissions.clear();stuntRotation=0f;stuntInProgress=false;stuntRewarded=false
            cameraShake=0f;landingFlash=0f;dustPower=0f;lastFrame=0L;initialized=false
        }

        private fun finishGame() {
            if(finished)return
            finished=true;gas=false;brake=false
            lastDistance=(distance/10f).toInt()
            lastReward=25+lastDistance/10+stuntCount*20+missionReward
            coins+=lastReward
            if(lastDistance>bestDistance)bestDistance=lastDistance
            save();screen=RESULT
        }

        private fun updatePhysics(dt:Float) {
            if(finished)return
            val step=dt.coerceIn(0f,.035f)
            val car=cars[selectedCar]
            val enginePower=1f+engine*.12f
            val gripPower=car.grip+wheels*.055f
            val suspensionPower=1f+suspension*.12f
            val fuelPower=1f+tank*.15f
            if(gas){speed+=car.acceleration*enginePower*step;fuel-=2.8f/fuelPower*step;dustPower=(dustPower+step*2f).coerceAtMost(1f)}
            else{speed*=1f-.30f*step;dustPower*=.94f}
            if(brake)speed=(speed-520f*step).coerceAtLeast(0f)
            speed=speed.coerceIn(0f,car.maxSpeed*enginePower)
            distance+=speed*step
            wheelRotation+=speed*step/25f
            val ground=groundY(distance)
            if(airborne) {
                verticalVelocity-=1050f*step/suspensionPower
                carHeight+=verticalVelocity*step
                if(gas){angularVelocity+=3.8f*step;stuntDirection=1;stuntInProgress=true}
                if(brake){angularVelocity-=3.8f*step;stuntDirection=-1;stuntInProgress=true}
                carAngle+=angularVelocity*step
                if(stuntInProgress) {
                    val delta=abs(carAngle-stuntStartAngle)
                    stuntRotation=max(stuntRotation,delta)
                }
                if(carHeight<=0f) {
                    carHeight=0f;verticalVelocity=0f;airborne=false
                    cameraShake=.7f;landingFlash=.4f
                    addParticles(320f,ground-5f,18,if(selectedMap==1||selectedMap==11)Color.WHITE else Color.rgb(190,165,125))
                    if(stuntInProgress && stuntRotation>=PI.toFloat()*1.75f && !stuntRewarded) {
                        stuntCount++;stuntRewarded=true
                        addParticles(320f,ground-75f,22,Color.YELLOW)
                    }
                    angularVelocity*=.25f
                    carAngle=atan2(sin(carAngle),cos(carAngle))
                    stuntInProgress=false;stuntRotation=0f
                }
            } else {
                val slope=(groundY(distance+30f)-groundY(distance-30f))/60f
                val target=-atan(slope)
                carAngle+=(target-carAngle)*(4.5f*gripPower).coerceAtMost(9f)*step
                if(speed>220f && Random.nextFloat()<step*.65f) {
                    airborne=true;verticalVelocity=390f;carHeight=1f
                    stuntStartAngle=carAngle;stuntRotation=0f;stuntInProgress=false;stuntRewarded=false
                }
            }
            if(!airborne){carAngle+=( -carAngle)*.03f}
            if(dustPower>.1f && Random.nextFloat()<.7f) {
                addParticles(280f,ground-carHeight+5f,1,when(selectedMap){1,11,27->Color.WHITE;4,25->Color.rgb(95,75,65);else->Color.rgb(190,155,110)})
            }
            val coinIndex=((distance-450f)/260f).toInt()
            for(i in (coinIndex-1).coerceAtLeast(0)..(coinIndex+2).coerceAtLeast(0)) {
                val coinX=450f+i*260f
                if(abs(coinX-distance)<35f && !collectedCoins.contains(i)) {
                    collectedCoins.add(i);coins+=5;addParticles(320f,ground-75f,8,Color.YELLOW);save()
                }
            }
            val canIndex=((distance-900f)/1200f).toInt()
            for(i in (canIndex-1).coerceAtLeast(0)..(canIndex+2).coerceAtLeast(0)) {
                val canX=900f+i*1200f
                if(abs(canX-distance)<45f && !collectedCans.contains(i)) {
                    collectedCans.add(i);fuel=(fuel+35f).coerceAtMost(100f+tank*15f)
                    addParticles(320f,ground-65f,12,Color.GREEN)
                }
            }
            fuel=fuel.coerceAtLeast(0f)
            updateParticles(step)
            val current=(distance/10f).toInt()
            if(current>bestDistance){bestDistance=current;prefs.edit().putInt("best_distance",bestDistance).apply()}
            // Награды за первые три дистанционные миссии за одну гонку
            val milestones=intArrayOf(500,1000,2000)
            for(i in milestones.indices) if(current>=milestones[i] && completedMissions.add(i)) {
                missionReward+=50
            }
            if(fuel<=0f)finishGame()
        }

        private fun drawTerrain(c:Canvas) {
            val fill=Path();val edge=Path();var x=0f;var first=true
            while(x<=SW+8f) {
                val y=groundY(distance+(x-320f))
                if(first){fill.moveTo(x,y);edge.moveTo(x,y);first=false}else{fill.lineTo(x,y);edge.lineTo(x,y)}
                x+=5f
            }
            fill.lineTo(SW,SH);fill.lineTo(0f,SH);fill.close()
            val snow=selectedMap==1||selectedMap==11||selectedMap==27
            val desert=selectedMap in listOf(0,3,10,26)
            val volcanic=selectedMap==4||selectedMap==25
            val night=selectedMap in listOf(6,13,15,21,22)
            val top=when{snow->Color.rgb(239,249,255);desert->Color.rgb(235,185,105);volcanic->Color.rgb(175,73,45);night->Color.rgb(76,119,88);selectedMap==9||selectedMap==24->Color.rgb(73,166,158);else->Color.rgb(105,184,78)}
            val bottom=when{snow->Color.rgb(92,132,165);desert->Color.rgb(120,73,39);volcanic->Color.rgb(48,22,21);night->Color.rgb(22,45,43);selectedMap==9||selectedMap==24->Color.rgb(20,78,91);else->Color.rgb(48,49,38)}
            p.shader=LinearGradient(0f,390f,0f,SH,top,bottom,Shader.TileMode.CLAMP);c.drawPath(fill,p);p.shader=null

            // Узкая мягкая кромка поверхности без неоновой полосы.
            p.style=Paint.Style.STROKE;p.strokeWidth=2f;p.strokeCap=Paint.Cap.ROUND
            p.color=if(snow)Color.argb(185,255,255,255) else if(desert)Color.argb(120,255,224,166) else if(volcanic)Color.argb(125,255,155,95) else Color.argb(115,210,245,150)
            c.drawPath(edge,p);p.style=Paint.Style.FILL

            // Фактура грунта: повторяемые точки и короткие штрихи, без мерцания.
            for(i in 0..78) {
                val tx=((i*37f-distance*.42f)%(SW+45f)+SW+45f)%(SW+45f)-20f
                val gy=groundY(distance+(tx-320f))
                val yy=gy+18f+(i%5)*13f
                if(yy<SH-4f) {
                    val shade=if(i%3==0)Color.argb(55,255,255,255) else Color.argb(45,15,20,18)
                    color(shade);c.drawCircle(tx,yy,1.5f+(i%3),p)
                }
            }
            if(!snow&&!desert&&!volcanic) {
                for(i in 0..55) {
                    val tx=((i*23f-distance*.48f)%(SW+30f)+SW+30f)%(SW+30f)-15f
                    val gy=groundY(distance+(tx-320f))
                    p.style=Paint.Style.STROKE;p.strokeWidth=1.5f;p.strokeCap=Paint.Cap.ROUND
                    p.color=Color.argb(125,210,250,150)
                    c.drawLine(tx,gy-1f,tx-2f,gy-7f,p);c.drawLine(tx,gy-1f,tx+4f,gy-6f,p)
                }
                p.style=Paint.Style.FILL
            }
            // Мелкие камешки у поверхности.
            for(i in 0..17) {
                val tx=((i*61f-distance*.65f)%(SW+70f)+SW+70f)%(SW+70f)-35f
                val gy=groundY(distance+(tx-320f))
                color(if(snow)Color.argb(130,235,245,255) else Color.argb(100,45,42,35))
                c.drawOval(tx,gy+4f,tx+5f,gy+7f,p)
            }
        }

        private fun drawMountains(c:Canvas,baseY:Float,factor:Float,col1:Int,col2:Int,parallax:Float) {
            val path=Path();var x=-220f;var index=0;val offset=(distance*parallax)%220f
            path.moveTo(-240f,SH);path.lineTo(-240f-offset,baseY)
            while(x<SW+240f) {
                val peak=baseY-(48f+((index*37)%92).toFloat())*factor
                path.cubicTo(x+38f-offset,baseY-8f*factor,x+52f-offset,peak-24f*factor,x+110f-offset,peak)
                path.cubicTo(x+165f-offset,peak-12f*factor,x+178f-offset,baseY-5f*factor,x+220f-offset,baseY)
                x+=220f;index++
            }
            path.lineTo(SW+250f,SH);path.close()
            p.shader=LinearGradient(0f,baseY-170f,0f,SH,col1,col2,Shader.TileMode.CLAMP);c.drawPath(path,p);p.shader=null
            // Светлые грани дальних вершин создают ощущение глубины.
            if(selectedMap==1||selectedMap==11||selectedMap==27) {
                p.style=Paint.Style.STROKE;p.strokeWidth=2f;p.color=Color.argb(95,245,250,255)
                var px=-220f;var n=0
                while(px<SW+220f){val peak=baseY-(48f+((n*37)%92).toFloat())*factor;c.drawLine(px+70f-offset,peak+9f*factor,px+110f-offset,peak,p);px+=220f;n++}
                p.style=Paint.Style.FILL
            }
        }

        private fun drawTree(c:Canvas,x:Float,y:Float,s:Float,autumn:Boolean=false) {
            color(Color.argb(100,0,0,0));c.drawOval(x-25f*s,y-5f*s,x+25f*s,y+7f*s,p)
            gradient(c,x-6f*s,y-48f*s,12f*s,53f*s,Color.rgb(145,100,58),Color.rgb(65,38,25),4f)
            val leaf=if(autumn)Color.rgb(190,88,30) else Color.rgb(22,95,43)
            val mid=if(autumn)Color.rgb(225,130,40) else Color.rgb(35,135,55)
            color(leaf);c.drawCircle(x,y-69f*s,29f*s,p);c.drawCircle(x-22f*s,y-51f*s,24f*s,p);c.drawCircle(x+22f*s,y-51f*s,24f*s,p)
            color(mid);c.drawCircle(x-7f*s,y-79f*s,19f*s,p);c.drawCircle(x+17f*s,y-62f*s,17f*s,p)
            color(if(autumn)Color.rgb(250,177,70) else Color.rgb(90,185,75));c.drawCircle(x-10f*s,y-82f*s,10f*s,p)
        }

        private fun drawPickups(c:Canvas) {
            val firstCoin=((distance-450f)/260f).toInt()
            for(i in (firstCoin-1).coerceAtLeast(0)..(firstCoin+5).coerceAtLeast(0)) if(!collectedCoins.contains(i)) {
                val wx=450f+i*260f;val sx=320f+wx-distance
                if(sx in -30f..1030f){val y=groundY(wx)-65f;glow(c,sx,y,23f,Color.argb(100,255,220,50),Color.TRANSPARENT);color(Color.rgb(255,195,20));c.drawCircle(sx,y,12f,p);color(Color.rgb(255,240,100));c.drawCircle(sx-3f,y-3f,4f,p)}
            }
            val firstCan=((distance-900f)/1200f).toInt()
            for(i in (firstCan-1).coerceAtLeast(0)..(firstCan+3).coerceAtLeast(0)) if(!collectedCans.contains(i)) {
                val wx=900f+i*1200f;val sx=320f+wx-distance
                if(sx in -30f..1030f){val y=groundY(wx)-55f;glow(c,sx,y,28f,Color.argb(90,50,255,90),Color.TRANSPARENT);gradient(c,sx-12f,y-18f,24f,35f,Color.rgb(130,255,120),Color.rgb(15,130,45),5f);color(Color.WHITE);c.drawRect(sx-5f,y-22f,sx+5f,y-17f,p)}
            }
        }

        private fun drawGame(c:Canvas) {
            val night=selectedMap in listOf(6,13,15,21,22)
            val skyTop=when(selectedMap){1,11,27->Color.rgb(65,135,195);4,25->Color.rgb(65,25,30);else->if(night)Color.rgb(8,12,38) else Color.rgb(55,145,220)}
            val skyBottom=when(selectedMap){1,11,27->Color.rgb(195,225,245);4,25->Color.rgb(230,105,45);else->if(night)Color.rgb(55,65,115) else Color.rgb(190,225,245)}
            gradient(c,0f,0f,SW,SH,skyTop,skyBottom,0f)
            if(night) {
                for(i in 0..62){val sx=((i*173f-distance*.025f)%(SW+30f)+SW+30f)%(SW+30f);val sy=22f+(i*47%205);color(Color.argb(150,255,255,225));c.drawCircle(sx,sy,if(i%7==0)2.2f else 1.25f,p)}
            }
            val sunX=780f;val sunY=100f
            glow(c,sunX,sunY,150f,Color.argb(if(night)70 else 115,255,225,150),Color.TRANSPARENT)
            if(night) {
                color(Color.rgb(225,235,255));c.drawCircle(sunX,sunY,27f,p)
                color(Color.rgb(175,190,220));c.drawCircle(sunX+10f,sunY-7f,23f,p)
            } else {
                color(Color.rgb(255,240,180));c.drawCircle(sunX,sunY,31f,p)
                color(Color.argb(90,255,255,225));c.drawCircle(sunX-8f,sunY-9f,8f,p)
            }
            // Объёмные мягкие облака с подсветкой.
            for(i in 0..6) {
                val cx=((i*230f-distance*.08f)%(SW+250f)+SW+250f)%(SW+250f)-100f
                val cy=72f+(i%3)*57f
                color(Color.argb(if(night)28 else 45,20,35,55));c.drawOval(cx-12f,cy+12f,cx+78f,cy+35f,p)
                color(Color.argb(if(night)48 else 145,235,245,255))
                c.drawCircle(cx+15f,cy,19f,p);c.drawCircle(cx+39f,cy-9f,25f,p);c.drawCircle(cx+65f,cy+1f,18f,p)
                color(Color.argb(if(night)30 else 75,255,255,255));c.drawRoundRect(cx+2f,cy-5f,cx+72f,cy+16f,12f,12f,p)
            }
            val mountainA=if(selectedMap in listOf(1,11,27))Color.rgb(160,190,210) else Color.rgb(115,155,180)
            val mountainB=if(selectedMap in listOf(4,25))Color.rgb(100,35,25) else Color.rgb(65,95,125)
            drawMountains(c,350f,.85f,mountainA,mountainB,.12f)
            drawMountains(c,405f,1.15f,if(night)Color.rgb(50,75,100) else Color.rgb(75,125,110),Color.rgb(35,80,65),.28f)
            if(selectedMap in listOf(1,11,27)) {
                color(Color.argb(210,240,250,255))
                for(i in 0..6){val x=i*180f-distance*.12f%180f;val path=Path();path.moveTo(x+55f,300f);path.lineTo(x+95f,235f);path.lineTo(x+135f,300f);path.close();c.drawPath(path,p)}
            }
            if(selectedMap in listOf(2,5,8,12,16,17,20,28)) {
                for(i in 0..12){val x=((i*120f-distance*.38f)%(SW+150f)+SW+150f)%(SW+150f)-70f;drawTree(c,x,410f,.7f+(i%3)*.15f,selectedMap==8)}
            }
            if(selectedMap==15||selectedMap==21) {
                for(i in 0..5){val bx=((i*210f-distance*.35f)%(SW+200f)+SW+200f)%(SW+200f)-100f;gradient(c,bx,265f,75f,90f,Color.rgb(80,125,160),Color.rgb(25,45,75),8f);color(Color.rgb(160,220,255));c.drawCircle(bx+38f,290f,8f,p)}
            }
            if(selectedMap==28) {
                for(i in 0..8){val mx=((i*145f-distance*.22f)%(SW+160f)+SW+160f)%(SW+160f)-70f;color(Color.rgb(190,80,160));c.drawOval(mx-18f,350f,mx+18f,405f,p);color(Color.rgb(240,190,220));c.drawCircle(mx,350f,12f,p)}
            }
            // Атмосферная дымка у горизонта отделяет дальний план от трассы.
            p.shader=LinearGradient(0f,315f,0f,455f,Color.argb(0,220,240,255),Color.argb(if(night)18 else 38,220,240,255),Shader.TileMode.CLAMP)
            c.drawRect(0f,315f,SW,455f,p);p.shader=null
            drawTerrain(c);drawPickups(c)
            val sx=if(cameraShake>.01f)Random.nextFloat()*cameraShake*8f else 0f
            val sy=if(cameraShake>.01f)Random.nextFloat()*cameraShake*5f else 0f
            c.save();c.translate(sx,sy)
            val gy=groundY(distance);drawCar(c,320f,gy-carHeight-25f,1f,carAngle,cars[selectedCar].color)
            drawParticles(c);c.restore()
            if(landingFlash>0f){p.color=Color.argb((landingFlash*80f).toInt().coerceIn(0,80),255,255,255);c.drawRect(0f,0f,SW,SH,p)}
            // Компактные отдельные панели не дают надписям накладываться друг на друга.
            gradient(c,12f,10f,365f,105f,Color.argb(225,8,18,34),Color.argb(185,13,29,48),13f)
            text(c,"ДИСТАНЦИЯ: ${(distance/10f).toInt()} м",27f,40f,21f)
            text(c,"ТОПЛИВО",27f,77f,14f,Color.rgb(225,240,255))
            gradient(c,112f,59f,240f,20f,Color.DKGRAY,Color.BLACK,7f)
            val maxFuel=100f+tank*15f
            val ratio=(fuel/maxFuel).coerceIn(0f,1f)
            if(ratio>0f)gradient(c,112f,59f,240f*ratio,20f,
                if(ratio<.25f)Color.rgb(255,85,65) else Color.rgb(95,245,115),
                Color.rgb(20,125,55),7f)

            gradient(c,735f,10f,253f,105f,Color.argb(225,8,18,34),Color.argb(185,13,29,48),13f)
            text(c,"МОНЕТЫ: $coins",970f,39f,20f,Color.YELLOW,Paint.Align.RIGHT)
            text(c,"РЕКОРД: $bestDistance м",970f,67f,15f,Color.WHITE,Paint.Align.RIGHT)
            text(c,"ТРЮКИ: $stuntCount",970f,91f,14f,Color.CYAN,Paint.Align.RIGHT)
            button(c,700f,420f,125f,115f,"ТОРМОЗ",Color.rgb(190,60,55))
            button(c,855f,420f,125f,115f,"ГАЗ",Color.rgb(35,165,75))
        }

        private fun drawResult(c:Canvas) {
            gradient(c,0f,0f,SW,SH,Color.rgb(10,25,45),Color.rgb(30,55,80),0f)
            glow(c,500f,200f,250f,Color.argb(75,60,170,255),Color.TRANSPARENT)
            text(c,"ГОНКА ЗАВЕРШЕНА",500f,85f,38f,Color.WHITE,Paint.Align.CENTER)
            drawCar(c,500f,205f,.85f,0f,cars[selectedCar].color)
            text(c,"ДИСТАНЦИЯ",500f,305f,20f,Color.LTGRAY,Paint.Align.CENTER)
            text(c,"$lastDistance м",500f,350f,42f,Color.YELLOW,Paint.Align.CENTER)
            text(c,"+$lastReward МОНЕТ",500f,390f,24f,Color.rgb(255,220,70),Paint.Align.CENTER)
            text(c,"РЕКОРД: $bestDistance м",500f,422f,18f,Color.WHITE,Paint.Align.CENTER)
            text(c,"ВЫПОЛНЕНО ТРЮКОВ: $stuntCount",500f,450f,16f,Color.CYAN,Paint.Align.CENTER)
            button(c,350f,475f,300f,65f,"В ГАРАЖ",Color.rgb(35,165,85))
        }

        override fun onDraw(canvas:Canvas) {
            super.onDraw(canvas)
            val scale=min(width.toFloat()/SW,height.toFloat()/SH)
            val offsetX=(width.toFloat()-SW*scale)/2f
            val offsetY=(height.toFloat()-SH*scale)/2f
            canvas.save();canvas.translate(offsetX,offsetY);canvas.scale(scale,scale);animationTime+=.016f
            when(screen) {
                GARAGE->drawGarage(canvas)
                MAPS->drawMaps(canvas)
                GAME->{
                    val now=System.nanoTime()
                    if(!initialized){lastFrame=now;initialized=true}
                    val dt=((now-lastFrame)/1_000_000_000f).coerceIn(0f,.035f)
                    lastFrame=now;updatePhysics(dt);drawGame(canvas)
                }
                RESULT->drawResult(canvas)
            }
            canvas.restore()
            if(screen==GAME)postInvalidateOnAnimation()
        }

        override fun onTouchEvent(event:MotionEvent):Boolean {
            val scale=min(width.toFloat()/SW,height.toFloat()/SH)
            val offsetX=(width.toFloat()-SW*scale)/2f
            val offsetY=(height.toFloat()-SH*scale)/2f
            val x=(event.x-offsetX)/scale
            val y=(event.y-offsetY)/scale
            when(event.actionMasked) {
                MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE->{
                    if(screen==GAME){gas=x>840f&&y>390f;brake=x in 680f..840f&&y>390f}
                    return true
                }
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                    if(screen==GAME){gas=false;brake=false;return true}
                    if(screen==GARAGE) {
                        when {
                            x in 640f..780f&&y in 365f..420f->previewCar=(previewCar-1+cars.size)%cars.size
                            x in 805f..950f&&y in 365f..420f->previewCar=(previewCar+1)%cars.size
                            x in 640f..950f&&y in 415f..470f->{
                                val car=cars[previewCar]
                                if(owned(previewCar)){selectedCar=previewCar;save()}
                                else if(coins>=car.price){coins-=car.price;ownedMask=ownedMask or (1L shl previewCar);selectedCar=previewCar;save()}
                            }
                            x in 640f..960f&&y>470f->screen=MAPS
                            x in 20f..280f&&y in 95f..165f->buyUpgrade(0)
                            x in 295f..570f&&y in 95f..165f->buyUpgrade(1)
                            x in 20f..280f&&y in 165f..235f->buyUpgrade(2)
                            x in 295f..570f&&y in 165f..235f->buyUpgrade(3)
                        }
                    } else if(screen==MAPS) {
                        if(y in 65f..455f) {
                            val col=((x-15f)/163f).toInt();val row=((y-68f)/78f).toInt()
                            val index=row*6+col
                            if(col in 0..5&&row in 0..4&&index in mapNames.indices) {selectedMap=index;save()}
                        } else if(y>450f){save();startRace()}
                    } else if(screen==RESULT&&y>450f) {
                        screen=GARAGE;previewCar=selectedCar
                    }
                    invalidate();return true
                }
            }
            return true
        }

        override fun performClick():Boolean {super.performClick();return true}
    }
}
