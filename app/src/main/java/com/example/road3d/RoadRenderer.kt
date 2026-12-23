package com.example.road3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20.*
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.entities.MotorcycleSpec
import com.example.entities.BikeStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

/** Original mesh-based OpenGL ES scene: perspective camera, depth, lighting, fog and real geometry. */
class RoadRenderer(private val world:RoadWorld,private val bike:MotorcycleSpec,private val bodyColor:Int,
                   private val plate:String,private val riderColor:Int,private val helmetColor:Int,private val quality:Int):GLSurfaceView.Renderer {
    private data class Mesh(val vertices:FloatBuffer,val count:Int)
    private lateinit var cube:Mesh
    private lateinit var wheel:Mesh
    private lateinit var cylinder:Mesh
    private lateinit var wedge:Mesh
    private lateinit var plateMesh:Mesh
    private val projection=FloatArray(16);private val view=FloatArray(16);private val model=FloatArray(16)
    private val vp=FloatArray(16);private val mvp=FloatArray(16);private val base=FloatArray(16)
    private var program=0;private var aPos=0;private var aNormal=0;private var aUv=0
    private var uMvp=0;private var uModel=0;private var uColor=0;private var uFog=0;private var uEye=0;private var uTexture=0;private var uSampler=0
    private var texture=0;private var last=0L;private var aspect=1f
    private val metal=0xFF8394A6.toInt();private val black=0xFF1B222B.toInt()
    private var fog=world.map.sky
    private val camera=FloatArray(3)
    private fun mesh(a:List<Float>):Mesh {
        val buffer=ByteBuffer.allocateDirect(a.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buffer.put(a.toFloatArray());buffer.position(0);return Mesh(buffer,a.size/8)
    }
    private fun tri(out:MutableList<Float>,a:FloatArray,b:FloatArray,c:FloatArray){
        val ux=b[0]-a[0];val uy=b[1]-a[1];val uz=b[2]-a[2]
        val vx=c[0]-a[0];val vy=c[1]-a[1];val vz=c[2]-a[2]
        var nx=uy*vz-uz*vy;var ny=uz*vx-ux*vz;var nz=ux*vy-uy*vx
        val length=sqrt(nx*nx+ny*ny+nz*nz).coerceAtLeast(0.0001f);nx/=length;ny/=length;nz/=length
        for(p in listOf(a,b,c)){out.addAll(listOf(p[0],p[1],p[2],nx,ny,nz,if(p.size>3)p[3] else 0f,if(p.size>4)p[4] else 0f))}
    }
    private fun shape(top:Float):Mesh{
        val p=arrayOf(floatArrayOf(-.5f,-.5f,-.5f),floatArrayOf(.5f,-.5f,-.5f),floatArrayOf(.5f,-.5f,.5f),floatArrayOf(-.5f,-.5f,.5f),floatArrayOf(-top,.5f,-top),floatArrayOf(top,.5f,-top),floatArrayOf(top,.5f,top),floatArrayOf(-top,.5f,top))
        val f=arrayOf(intArrayOf(0,1,5,4),intArrayOf(1,2,6,5),intArrayOf(2,3,7,6),intArrayOf(3,0,4,7),intArrayOf(4,5,6,7),intArrayOf(3,2,1,0))
        val v=ArrayList<Float>();for(q in f){tri(v,p[q[0]],p[q[1]],p[q[2]]);tri(v,p[q[0]],p[q[2]],p[q[3]])};return mesh(v)
    }
    private fun ring(torus:Boolean):Mesh{
        val v=ArrayList<Float>();val n=if(quality==0)16 else 24;val k=if(torus)8 else 4
        fun point(i:Int,j:Int):FloatArray {
            val a=2*PI*i/n
            if(torus){val b=2*PI*j/k;val r=.38+.12*cos(b);return floatArrayOf((.12*sin(b)).toFloat(),(r*cos(a)).toFloat(),(r*sin(a)).toFloat())}
            val radius=if(j==0||j==3)0.0 else .5;return floatArrayOf(if(j<2)-.5f else .5f,(radius*cos(a)).toFloat(),(radius*sin(a)).toFloat())
        }
        for(i in 0 until n)for(j in 0 until k){val a=point(i,j);val b=point(i+1,j);val c=point(i+1,(j+1)%k);val d=point(i,(j+1)%k);tri(v,a,b,c);tri(v,a,c,d)}
        return mesh(v)
    }
    private fun shader(type:Int,code:String):Int{val id=glCreateShader(type);glShaderSource(id,code);glCompileShader(id);val ok=IntArray(1);glGetShaderiv(id,GL_COMPILE_STATUS,ok,0);check(ok[0]!=0){glGetShaderInfoLog(id)};return id}
    override fun onSurfaceCreated(gl:GL10?,config:EGLConfig?){
        val vert="""attribute vec3 aPos; attribute vec3 aNormal; attribute vec2 aUv; uniform mat4 uMvp; uniform mat4 uModel; varying vec3 vNormal; varying vec3 vPos; varying vec2 vUv; void main(){vec4 p=uModel*vec4(aPos,1.0);vPos=p.xyz;vNormal=normalize(mat3(uModel)*aNormal);vUv=aUv;gl_Position=uMvp*vec4(aPos,1.0);}"""
        val frag="""precision mediump float; uniform vec4 uColor; uniform vec3 uFog; uniform vec3 uEye; uniform float uTexture; uniform sampler2D uSampler; varying vec3 vNormal; varying vec3 vPos; varying vec2 vUv; void main(){float lit=0.42+0.58*abs(dot(normalize(vNormal),normalize(vec3(-0.45,0.8,0.55))));vec3 c=mix(uColor.rgb,texture2D(uSampler,vUv).rgb,uTexture)*lit;float fog=clamp(length(vPos-uEye)/145.0,0.0,1.0);gl_FragColor=vec4(mix(c,uFog,fog*fog),uColor.a);}"""
        program=glCreateProgram();glAttachShader(program,shader(GL_VERTEX_SHADER,vert));glAttachShader(program,shader(GL_FRAGMENT_SHADER,frag));glLinkProgram(program)
        val ok=IntArray(1);glGetProgramiv(program,GL_LINK_STATUS,ok,0);check(ok[0]!=0){glGetProgramInfoLog(program)}
        glUseProgram(program);aPos=glGetAttribLocation(program,"aPos");aNormal=glGetAttribLocation(program,"aNormal");aUv=glGetAttribLocation(program,"aUv")
        uMvp=glGetUniformLocation(program,"uMvp");uModel=glGetUniformLocation(program,"uModel");uColor=glGetUniformLocation(program,"uColor");uFog=glGetUniformLocation(program,"uFog");uEye=glGetUniformLocation(program,"uEye");uTexture=glGetUniformLocation(program,"uTexture");uSampler=glGetUniformLocation(program,"uSampler")
        cube=shape(.5f);wedge=shape(.23f);wheel=ring(true);cylinder=ring(false)
        val pl=ArrayList<Float>();val p0=floatArrayOf(-.5f,-.5f,0f,0f,1f);val p1=floatArrayOf(.5f,-.5f,0f,1f,1f);val p2=floatArrayOf(.5f,.5f,0f,1f,0f);val p3=floatArrayOf(-.5f,.5f,0f,0f,0f);tri(pl,p0,p1,p2);tri(pl,p0,p2,p3);plateMesh=mesh(pl)
        val bitmap=Bitmap.createBitmap(256,128,Bitmap.Config.ARGB_8888);val c=Canvas(bitmap);c.drawColor(Color.WHITE)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.rgb(12,26,45);textAlign=Paint.Align.CENTER;textSize=44f;isFakeBoldText=true}
        c.drawText(plate.take(12),128f,78f,paint)
        val textures=IntArray(1);glGenTextures(1,textures,0);texture=textures[0];glBindTexture(GL_TEXTURE_2D,texture)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);GLUtils.texImage2D(GL_TEXTURE_2D,0,bitmap,0);bitmap.recycle()
        glEnable(GL_DEPTH_TEST);glDisable(GL_CULL_FACE);last=0L
    }
    override fun onSurfaceChanged(gl:GL10?,width:Int,height:Int){glViewport(0,0,width,height);aspect=width.toFloat()/height.coerceAtLeast(1);Matrix.perspectiveM(projection,0,if(aspect<1)72f else 58f,aspect,.12f,180f)}
    private fun colorValue(color:Int)=floatArrayOf(Color.red(color)/255f,Color.green(color)/255f,Color.blue(color)/255f)
    private fun draw(mesh:Mesh,x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,color:Int,yaw:Float=0f,roll:Float=0f,local:Boolean=false,textured:Boolean=false,alpha:Float=1f){
        if(local)System.arraycopy(base,0,model,0,16)else Matrix.setIdentityM(model,0)
        Matrix.translateM(model,0,x,y,z);if(yaw!=0f)Matrix.rotateM(model,0,yaw,0f,1f,0f);if(roll!=0f)Matrix.rotateM(model,0,roll,0f,0f,1f);Matrix.scaleM(model,0,sx,sy,sz)
        Matrix.multiplyMM(mvp,0,vp,0,model,0);glUniformMatrix4fv(uMvp,1,false,mvp,0);glUniformMatrix4fv(uModel,1,false,model,0)
        glUniform4f(uColor,Color.red(color)/255f,Color.green(color)/255f,Color.blue(color)/255f,alpha);glUniform1f(uTexture,if(textured)1f else 0f)
        mesh.vertices.position(0);glVertexAttribPointer(aPos,3,GL_FLOAT,false,32,mesh.vertices);mesh.vertices.position(3);glVertexAttribPointer(aNormal,3,GL_FLOAT,false,32,mesh.vertices);mesh.vertices.position(6);glVertexAttribPointer(aUv,2,GL_FLOAT,false,32,mesh.vertices)
        glDrawArrays(GL_TRIANGLES,0,mesh.count)
    }
    private fun car(x:Float,z:Float,color:Int,police:Boolean=false){
        draw(cube,x,.42f,z,1.65f,.67f,3.45f,color);draw(wedge,x,.93f,z+.12f,1.45f,.55f,1.80f,0xFF314B5D.toInt())
        for(side in listOf(-1f,1f))for(axle in listOf(-1.02f,1.02f))draw(cylinder,x+side*.81f,.30f,z+axle,.22f,.60f,.60f,black)
        draw(cube,x-.5f,.61f,z+1.74f,.32f,.12f,.05f,0xFFFF433A.toInt());draw(cube,x+.5f,.61f,z+1.74f,.32f,.12f,.05f,0xFFFF433A.toInt())
        if(police){draw(cube,x-.35f,1.28f,z,.50f,.14f,.24f,if((world.time*6).toInt()%2==0)0xFF3399FF.toInt() else black);draw(cube,x+.35f,1.28f,z,.50f,.14f,.24f,if((world.time*6).toInt()%2==1)0xFFFF4444.toInt() else black)}
    }
    private fun motorcycle(x:Float){
        Matrix.setIdentityM(base,0);Matrix.translateM(base,0,x,world.jump,0f);Matrix.rotateM(base,0,-world.lean,0f,0f,1f);Matrix.rotateM(base,0,world.pitch,1f,0f,0f)
        val color=bodyColor;val radius=bike.wheelRadiusM*2;val long=bike.wheelBaseM*.5f
        fun part(m:Mesh,x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,c:Int,yaw:Float=0f,roll:Float=0f)=draw(m,x,y,z,sx,sy,sz,c,yaw,roll,true)
        val sporty=bike.style!=BikeStyle.MOTOCROSS&&bike.style!=BikeStyle.CAFE_RACER
        for(z in listOf(-long,long)){part(wheel,0f,radius/2,z,1.1f,radius,radius,black);part(cylinder,0f,radius/2,z,.13f,radius*.69f,radius*.69f,metal)
            part(cylinder,0f,radius/2,z,.18f,radius*.30f,radius*.30f,black)}
        part(cube,0f,.56f,0f,.31f,.40f,.87f,metal);part(wedge,0f,.83f,-.24f,.57f,.41f,.88f,color)
        part(wedge,0f,.92f,.49f,.41f,.24f,.80f,color);part(cube,0f,1.06f,.40f,.38f,.10f,.60f,black)
        part(wedge,0f,.76f,-.72f,if(sporty).60f else .39f,.43f,.43f,color)
        if(sporty)for(s in listOf(-1f,1f))part(wedge,s*.23f,.59f,-.24f,.14f,.55f,.75f,color)
        for(s in listOf(-1f,1f)){part(cube,s*.15f,.59f,-long,.065f,.56f,.09f,metal);part(cube,s*.24f,.52f,.62f,.10f,.14f,.62f,metal)}
        part(cube,0f,1.08f,-.57f,.75f,.075f,.09f,black)
        part(cube,0f,.85f,-.95f,.33f,.12f,.07f,if(world.lights)0xFFFEF6B5.toInt() else 0xFF646A67.toInt())
        part(cube,0f,.88f,.98f,.25f,.10f,.06f,if(world.brake)0xFFFF3322.toInt() else 0xFF92342B.toInt())
        if(world.steer!=0&&(world.time*3).toInt()%2==0)part(cube,world.steer*.30f,.86f,.96f,.14f,.10f,.08f,0xFFFFAA17.toInt())
        draw(plateMesh,0f,.64f,1.02f,.30f,.15f,1f,Color.WHITE,local=true,textured=true)
        if(!world.firstPerson){
            part(wedge,0f,1.36f,.12f,.43f,.61f,.35f,riderColor);part(wedge,0f,1.83f,-.09f,.34f,.33f,.34f,helmetColor)
            part(cube,0f,1.83f,-.26f,.28f,.10f,.05f,black)
            for(s in listOf(-1f,1f)){part(cube,s*.24f,1.22f,-.30f,.12f,.12f,.50f,riderColor);part(cube,s*.26f,.89f,.23f,.18f,.56f,.19f,riderColor);part(cube,s*.24f,.60f,.12f,.17f,.16f,.28f,black)}
        }
    }
    override fun onDrawFrame(gl:GL10?){
        val now=System.nanoTime();val dt=if(last==0L)1f/60 else ((now-last)/1e9).toFloat().coerceIn(0f,.05f);last=now;world.tick(dt)
        val c=colorValue(world.map.sky);val night=if(world.mode==WorldMode.CHASE).42f else (.08f+.08f*sin(world.time*.035f))
        val sky=floatArrayOf(c[0]*(1-night),c[1]*(1-night),c[2]*(1-night));glClearColor(sky[0],sky[1],sky[2],1f);glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        val pos=world.center(world.distance)+world.lateral
        val eyeY=if(world.firstPerson)1.50f+world.jump else 3.45f+world.jump
        val eyeZ=if(world.firstPerson)-.32f else 6.5f
        camera[0]=pos;camera[1]=eyeY;camera[2]=eyeZ
        Matrix.setLookAtM(view,0,pos,eyeY,eyeZ,world.center(world.distance+18)+world.lateral*.55f,if(world.firstPerson)1.18f else 1.0f,-18f,0f,1f,0f)
        Matrix.multiplyMM(vp,0,projection,0,view,0);glUseProgram(program);glUniform3f(uFog,sky[0],sky[1],sky[2]);glUniform3f(uEye,camera[0],camera[1],camera[2]);glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,texture);glUniform1i(uSampler,0)
        glEnableVertexAttribArray(aPos);glEnableVertexAttribArray(aNormal);glEnableVertexAttribArray(aUv)
        draw(cube,0f,-.58f,-50f,160f,1f,160f,world.map.ground)
        val origin=floor(world.distance/10f)*10f
        for(i in -2..(if(quality==0)10 else 15)){
            val d=origin+i*10+5;val z=world.distance-d;val x=world.center(d)
            val yaw=-atan2(world.center(d+5)-world.center(d-5),10f)*180f/PI.toFloat()
            draw(cube,x,-.035f,z,10f,.13f,10.4f,0xFF333D47.toInt(),yaw)
            for(s in listOf(-1f,1f)){
                draw(cube,x+s*4.8f,.04f,z,.12f,.025f,10.1f,0xFFE5D7B0.toInt(),yaw)
                draw(cube,x+s*1.58f,.045f,z,.095f,.028f,3.7f,0xFFDEE6E6.toInt(),yaw)
                if(i%2==0)when(world.map){
                    WorldMap.CITY->{val h=5f+abs((d.toInt()*13+s.toInt()*3)%16);val bx=x+s*(8f+(i%3)*2f)
                        draw(cube,bx,h/2,z,3.7f,h,6f,if(i%3==0)0xFF505E70.toInt() else 0xFF8394A2.toInt())
                        for(j in 1..3)draw(cube,bx,j*h/4,z+3.01f,2.8f,.3f,.03f,0xFFACD0DD.toInt())
                        if(i%4==0&&s>0){draw(cube,x+6.1f,2.0f,z,.1f,4f,.1f,metal);draw(cube,x+5.5f,4f,z,1.3f,.1f,.2f,0xFFFEF8CC.toInt())}}
                    WorldMap.MOUNTAIN->{draw(wedge,x+s*18f,4f,z,17f,12f,15f,0xFF597D62.toInt());draw(cube,x+s*7f,.9f,z,.35f,2.1f,.35f,0xFF74563F.toInt());draw(wedge,x+s*7f,2.3f,z,2.4f,3.1f,2.4f,0xFF235444.toInt())}
                    WorldMap.DESERT->draw(wedge,x+s*20f,2.4f,z,25f,5f,16f,0xFFDCAA70.toInt())
                    WorldMap.COAST->{if(s>0)draw(cube,x+21f,-.12f,z,30f,.12f,10.2f,0xFF3999B6.toInt())else{draw(cube,x-7f,1.65f,z,.22f,3.3f,.22f,0xFF89613D.toInt());for(a in 0..3)draw(wedge,x-7f,3.4f,z,3.5f,.4f,.65f,0xFF36764F.toInt(),a*45f)}}
                }
            }
            if(world.rampAt(d))draw(wedge,x,.20f,z,3.0f,.4f,7f,0xFFC99748.toInt(),yaw)
        }
        if(world.lights&&world.mode==WorldMode.CHASE) {
            glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);glDepthMask(false)
            draw(wedge,pos,.07f,-4.8f,2.8f,.015f,9f,0xFFFFF0B4.toInt(),alpha=.22f)
            glDepthMask(true);glDisable(GL_BLEND)
        }
        for(vehicle in world.cars()){if(vehicle.distance-world.distance in -14f..120f)car(world.center(vehicle.distance)+vehicle.lane,world.distance-vehicle.distance,vehicle.color)}
        if(world.mode==WorldMode.CHASE&&world.police<28f)car(world.center(world.distance-world.police),world.police,0xFFE2E5E6.toInt(),true)
        motorcycle(pos)
        if(world.gas&&!world.firstPerson&&world.speed>1&&quality>0){
            glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);glDepthMask(false)
            for(i in 0..4){
                val life=(world.time*2+i*.21f)%1f
                draw(wedge,pos+.24f+life*.2f,.50f+life*.25f,1.05f+life*2.4f,.11f+life*.14f,.11f+life*.14f,.13f,0xFFA1A9AC.toInt(),alpha=(1-life)*.28f)
            }
            glDepthMask(true);glDisable(GL_BLEND)
        }
        if(quality==0){val wait=33L-(System.nanoTime()-now)/1000000L;if(wait>0)Thread.sleep(wait)}
    }
}
