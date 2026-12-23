package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.example.entities.*
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.*

private data class Vertex(val x:Float,val y:Float,val z:Float)
private data class Panel(val points:List<Vertex>,val color:Int)

// Real depth and perspective for a low-poly showroom model. Only regenerate geometry on paint changes.
@Composable
fun Showroom(spec:MotorcycleSpec, custom:BikeCustomization, modifier:Modifier) {
    var yaw by remember { mutableFloatStateOf(-0.55f) }
    var pitch by remember { mutableFloatStateOf(0.24f) }
    val mesh=remember(spec,custom) {
        val faces=mutableListOf<Panel>()
        val dark=0xFF242D40.toInt()
        val silver=0xFFA8BDD0.toInt()
        val paint=custom.bodyColor ?: spec.defaultPrimaryColor
        val accent=spec.defaultAccentColor
        val rim=CustomizationCatalog.rimById(custom.rimColorId).colorInt
        fun extrude(c:Int,d:Float,vararg xy:Float) {
            fun side(z:Float)=List(xy.size/2){Vertex(xy[it*2],xy[it*2+1],z)}
            val a=side(-d)
            val b=side(d)
            faces.add(Panel(a,c))
            faces.add(Panel(b,c))
            for(i in a.indices) {
                val j=(i+1)%a.size
                faces.add(Panel(listOf(a[i],a[j],b[j],b[i]),c))
            }
        }
        val axle=spec.wheelBaseM*50f
        for(x in listOf(-axle,axle)) {
            fun ring(radius:Float,z:Float)=List(32) { i ->
                val a=i*PI.toFloat()/16
                Vertex(x+radius*cos(a),radius*sin(a),z)
            }
            val radius=spec.wheelRadiusM*100
            val hoops=listOf(ring(radius-10,-8f),ring(radius-2,-8f),ring(radius,0f),ring(radius-2,8f),ring(radius-10,8f),ring(radius-10,-8f))
            for(k in 0..4) for(i in 0..31) {
                val j=(i+1)%32
                faces.add(Panel(listOf(hoops[k][i],hoops[k][j],hoops[k+1][j],hoops[k+1][i]),if(k==4)rim else dark))
            }
            for(i in 0..6) {
                val a=i*2*PI.toFloat()/7
                val dx=cos(a)*28
                val dy=sin(a)*28
                extrude(rim,3f,x,0f,x+dx,dy,x+dx-4*sin(a),dy+4*cos(a))
            }
        }
        extrude(silver,7f,-axle,-4f,-8f,-26f,-10f,-14f,-axle,4f)
        extrude(spec.forkColor,8f,axle,4f,axle+4,-2f,43f,-81f,35f,-76f)
        extrude(dark,14f,-39f,-44f,24f,-60f,39f,-29f,23f,6f,-21f,5f)
        val tail=if(spec.style==BikeStyle.MOTOCROSS) -112f else -92f
        extrude(paint,12f,tail,-65f,-21f,-55f,-4f,-40f,-55f,-42f)
        extrude(dark,13f,-63f,-62f,-17f,-58f,-8f,-52f,-51f,-54f)
        extrude(paint,16f,-25f,-52f,2f,-77f,28f,-76f,48f,-59f,26f,-30f,-8f,-37f)
        extrude(accent,17f,-8f,-53f,39f,-61f,12f,-43f)
        extrude(dark,23f,29f,-82f,36f,-83f,40f,-76f,34f,-76f)
        if(spec.style==BikeStyle.MOTOCROSS) extrude(paint,9f,43f,-62f,94f,-67f,115f,-57f,52f,-52f)
        else {
            extrude(0xFF487089.toInt(),10f,27f,-94f,52f,-85f,83f,-63f,40f,-62f)
            extrude(paint,13f,34f,-73f,88f,-61f,93f,-51f,48f,-42f)
            extrude(0xFFEEFFFF.toInt(),14f,62f,-64f,90f,-58f,83f,-53f)
        }
        faces
    }
    val brush=remember {Paint(Paint.ANTI_ALIAS_FLAG)}
    val path=remember {Path()}
    Canvas(modifier.pointerInput(Unit){detectDragGestures { change, delta ->
        change.consume()
        yaw+=delta.x*6.28f/size.width
        pitch=(pitch+delta.y*3f/size.height).coerceIn(-0.55f,1.15f)
    }}) {
        val a=cos(yaw);val b=sin(yaw);val co=cos(pitch);val si=sin(pitch)
        val scale=min(size.width/290f,size.height/300f)
        val canvas=drawContext.canvas.nativeCanvas
        brush.color=0x55000000
        canvas.drawOval(center.x-115*scale,center.y+44*scale,center.x+115*scale,center.y+75*scale,brush)
        val rotated=mesh.map { face->
            Panel(face.points.map { v->
                val z=-b*v.x+a*v.z
                Vertex(a*v.x+b*v.z,(v.y+28f)*co+z*si,z*co-(v.y+28f)*si)
            },face.color)
        }
        for(face in rotated.sortedBy { f->f.points.sumOf{it.z.toDouble()}/f.points.size }) {
            path.rewind()
            face.points.forEachIndexed { i,v->
                val k=scale*470f/(470f-v.z)
                if(i==0) path.moveTo(center.x+v.x*k,center.y+v.y*k) else path.lineTo(center.x+v.x*k,center.y+v.y*k)
            }
            path.close()
            val (u,v,w)=face.points
            val x=v.x-u.x; val y=v.y-u.y; val z=v.z-u.z
            val nx=y*(w.z-u.z)-z*(w.y-u.y)
            val ny=z*(w.x-u.x)-x*(w.z-u.z)
            val nz=x*(w.y-u.y)-y*(w.x-u.x)
            val light=0.58f+0.42f*abs(0.32f*nx-0.73f*ny+0.6f*nz)/sqrt(nx*nx+ny*ny+nz*nz+0.001f)
            brush.color=androidx.core.graphics.ColorUtils.blendARGB(android.graphics.Color.BLACK,face.color,light)
            canvas.drawPath(path,brush)
        }
    }
}
