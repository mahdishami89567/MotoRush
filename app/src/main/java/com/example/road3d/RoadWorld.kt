package com.example.road3d

import kotlin.math.*

enum class WorldMap(val title:String,val sky:Int,val ground:Int) {
    CITY("تهران",0xFF708DA7.toInt(),0xFF43515B.toInt()),
    MOUNTAIN("چالوس",0xFF80B5C9.toInt(),0xFF486F51.toInt()),
    DESERT("دشت لوت",0xFFFFC795.toInt(),0xFFBD8753.toInt()),
    COAST("کیش",0xFF91D4E8.toInt(),0xFFCFB68A.toInt())
}
enum class WorldMode(val title:String) { FREE("گردش آزاد"), TRAFFIC("سبقت در ترافیک"), CHASE("تعقیب‌وگریز"), STUNT("پیست نمایشی") }
data class WorldStatus(val speed:Int=0,val distance:Int=0,val score:Int=0,val damage:Int=0,val police:Int=0,val over:Boolean=false,val stunts:Int=0)
data class WorldCar(val lane:Float,val distance:Float,val velocity:Float,val color:Int)

/** Independent offline arcade simulation. No currency or ranked results are awarded here. */
class RoadWorld(val map:WorldMap,val mode:WorldMode,val maxSpeed:Float=48f){
    @Volatile var gas=false
    @Volatile var brake=false
    @Volatile var steer=0
    @Volatile var stunt=false
    @Volatile var firstPerson=false
    @Volatile var lights=true
    @Volatile var paused=false
    @Volatile var restart=false
    @Volatile var status=WorldStatus()
        private set
    var distance=0f
        private set
    var speed=0f
        private set
    var lateral=0f
        private set
    var lean=0f
        private set
    var pitch=0f
        private set
    var jump=0f
        private set
    var time=0f
        private set
    var damage=0
        private set
    var score=0
        private set
    var stunts=0
        private set
    var police=30f
        private set
    private var hitCooldown=0f
    private var airVelocity=0f
    private var lastRamp=-1
    private var wheelieTime=0f
    private var lastPassed=0
    private val passed=HashSet<Int>()
    fun center(d:Float):Float=when(map){
        WorldMap.CITY->sin(d/125f)*5f
        WorldMap.MOUNTAIN->sin(d/62f)*9f+sin(d/155f)*6f
        WorldMap.DESERT->sin(d/105f)*6f
        WorldMap.COAST->sin(d/95f)*7f
    }
    fun cars():List<WorldCar>{
        if(mode==WorldMode.STUNT)return emptyList()
        val visible=if(mode==WorldMode.TRAFFIC)8 else 5
        val spacing=if(mode==WorldMode.TRAFFIC)28f else 49f
        return (0 until visible).map { i->
            val v=9f+(i%4)*3f
            val span=visible*spacing
            val raw=(i*spacing+time*v-distance)%span
            val offset=(raw+span)%span
            val lane=when(i%3){0->-2.6f;1->0f;else->2.6f}
            WorldCar(lane,distance+offset-12f,v,when(i%4){0->0xFFD86351.toInt();1->0xFF558EBB.toInt();2->0xFFE6D9C7.toInt();else->0xFF6B8271.toInt()})
        }
    }
    fun rampAt(d:Float):Boolean=mode==WorldMode.STUNT&&d>40&&d%90f in 70f..80f
    fun tick(delta:Float){
        if(restart){distance=0f;speed=0f;lateral=0f;lean=0f;pitch=0f;jump=0f;time=0f;damage=0;score=0;stunts=0;police=30f;hitCooldown=0f;airVelocity=0f;lastRamp=-1;wheelieTime=0f;lastPassed=0;passed.clear();status=WorldStatus();restart=false}
        if(paused||status.over)return
        val dt=delta.coerceIn(0f,0.05f)
        time+=dt
        val top=maxSpeed.coerceIn(30f,64f)
        val accel=if(brake)-16f else if(gas)10f*(1-speed/(top+6f)) else -2.5f
        speed=(speed+accel*dt).coerceIn(0f,top)
        lateral=(lateral+steer*(2.2f+speed*0.085f)*dt).coerceIn(-4.7f,4.7f)
        if(abs(lateral)>4.25f)speed=(speed-7f*dt).coerceAtLeast(0f)
        lean+=(steer*18f-lean)*(dt*8f).coerceAtMost(1f)
        distance+=speed*dt
        hitCooldown=(hitCooldown-dt).coerceAtLeast(0f)
        if(stunt&&gas&&speed>10f&&jump==0f){wheelieTime+=dt;pitch+=(22f-pitch)*dt*5f
            if(wheelieTime>1.2f){score+=100;stunts++;wheelieTime=0f}}
        else{wheelieTime=0f;pitch+=(0f-pitch)*dt*5f}
        val ramp=(distance/90).toInt()
        if(rampAt(distance)&&lastRamp!=ramp&&speed>8&&jump==0f){airVelocity=5f+speed*.06f;lastRamp=ramp;score+=180;stunts++}
        if(airVelocity!=0f||jump>0f){airVelocity-=12f*dt;jump=(jump+airVelocity*dt).coerceAtLeast(0f);if(jump==0f)airVelocity=0f}
        if(mode!=WorldMode.STUNT){
            for((i,car) in cars().withIndex()){
                val gap=car.distance-distance
                if(abs(gap)<2.1f&&abs(car.lane-lateral)<1.05f&&jump<.8f&&hitCooldown<=0f&&speed>car.velocity+1f){
                    damage=(damage+18).coerceAtMost(100);speed=car.velocity*.45f;hitCooldown=1.4f
                }
                val lap=(distance/200f).toInt()
                val key=lap*10+i
                if(gap in -7f..-2f&&speed>car.velocity+4&&passed.add(key))score+=60
            }
            if(passed.size>100){passed.removeAll{it<(distance/200f).toInt()*10-20}}
        }
        if(mode==WorldMode.CHASE){police=(police+(speed-18f)*dt*.7f).coerceIn(0f,80f)
            if(time>6&&police<1f&&hitCooldown<=0){damage=(damage+15).coerceAtMost(100);hitCooldown=2f;police=5f}}
        val points=(distance/10f).toInt()
        if(points>lastPassed){score+=points-lastPassed;lastPassed=points}
        status=WorldStatus((speed*3.6f).toInt(),distance.toInt(),score,damage,police.toInt(),damage>=100,stunts)
    }
}
