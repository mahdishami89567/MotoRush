package com.example.game

import com.example.levels.LevelDefinition
import kotlin.math.sin

data class TrafficCar(val x:Float,val speed:Float,val color:Int)

// The same deterministic road state drives collision, rendering and warning indicators.
object RoadConditions {
    fun zone(level:Int)=if(level>=31)(level-31)%5 else -1
    fun rain(level:Int,time:Float):Float=when(zone(level)){
        4 -> (0.65f+0.35f*sin(time*0.18f)).coerceIn(0.25f,1f)
        1 -> ((sin(time*0.14f-1.5f)+0.15f)*0.8f).coerceIn(0f,0.9f)
        else -> 0f
    }
    fun cars(level:LevelDefinition,time:Float,around:Float):List<TrafficCar>{
        if(zone(level.levelNumber)!=3||level.finishX<60f)return emptyList()
        val span=level.finishX-35f
        val count=(span/38f).toInt().coerceIn(2,10)
        return (0 until count).mapNotNull { i->
            val speed=4.8f+(i%3)*1.4f
            val x=22f+((i*span/count+time*speed)%span)
            if(kotlin.math.abs(x-around)>30f||level.gaps.any{ x in (it.startX-3f)..(it.endX+3f) })null
            else TrafficCar(x,speed,when(i%3){0->0xFF46A0D6.toInt();1->0xFFE07849.toInt();else->0xFFB5C3CC.toInt()})
        }
    }
    fun hits(car:TrafficCar,bikeX:Float,bikeY:Float,groundY:Float):Boolean =
        kotlin.math.abs(car.x-bikeX)<1.22f && bikeY<groundY+1.10f && bikeY>groundY-0.4f
}
