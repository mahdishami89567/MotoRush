package com.example.ui

import android.content.Context
import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.SoundManager
import com.example.data.PlayerProgress
import com.example.entities.MotorcycleCatalog
import com.example.road3d.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun RoadWorldScreen(progress:PlayerProgress,sound:SoundManager,onBack:()->Unit){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("road_world",Context.MODE_PRIVATE)}
    val bike=MotorcycleCatalog.byId(progress.selectedBikeId)
    var map by remember { mutableStateOf(WorldMap.CITY) }
    var mode by remember { mutableStateOf(WorldMode.FREE) }
    var plate by remember { mutableStateOf(prefs.getString("plate","موتوراش") ?: "موتوراش") }
    var outfit by remember { mutableIntStateOf(prefs.getInt("outfit",0)) }
    var helmet by remember { mutableIntStateOf(prefs.getInt("helmet",0)) }
    val colors=listOf(0xFF263D58.toInt(),0xFFAD402E.toInt(),0xFF386E59.toInt(),0xFFDEDBD1.toInt())
    var world by remember { mutableStateOf<RoadWorld?>(null) }
    BackHandler(world!=null){world=null}
    val active=world
    if(active==null){
        Column(Modifier.fillMaxSize().background(MidnightNavy).windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("سواری سه‌بعدی",style=MaterialTheme.typography.headlineLarge,modifier=Modifier.weight(1f),color=TextPrimary)
                TextButton(onClick=onBack){Text("بازگشت")}
            }
            com.example.ui.components.BikePreviewCanvas(bike,progress.customizationFor(bike.id),Modifier.fillMaxWidth().height(150.dp),animateIdle=false)
            Text("نقشه",color=TextPrimary,style=MaterialTheme.typography.titleMedium,modifier=Modifier.fillMaxWidth())
            WorldMap.entries.chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){row.forEach{m->
                FilterChip(map==m,{map=m},{Text(m.title)},modifier=Modifier.weight(1f))
            }}}
            Text("نوع سواری",color=TextPrimary,style=MaterialTheme.typography.titleMedium,modifier=Modifier.fillMaxWidth())
            WorldMode.entries.chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){row.forEach{m->
                FilterChip(mode==m,{mode=m},{Text(m.title)},modifier=Modifier.weight(1f))
            }}}
            OutlinedTextField(plate,{plate=it.take(12)},label={Text("پلاک دلخواه")},singleLine=true,modifier=Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                Text("لباس راننده",color=TextSecondary)
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){colors.forEachIndexed{i,c->FilterChip(outfit==i,{outfit=i},{Box(Modifier.size(18.dp).background(Color(c),RoundedCornerShape(8.dp)))})}}
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                Text("کلاه راننده",color=TextSecondary)
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){colors.forEachIndexed{i,c->FilterChip(helmet==i,{helmet=i},{Box(Modifier.size(18.dp).background(Color(c),RoundedCornerShape(8.dp)))})}}
            }
            val best=prefs.getInt("best_"+map.name+"_"+mode.name,0)
            Text("بهترین امتیاز محلی: "+best,color=TrophyGold)
            Button(onClick={
                prefs.edit().putString("plate",plate).putInt("outfit",outfit).putInt("helmet",helmet).apply()
                world=RoadWorld(map,mode,30f+bike.baseMaxSpeed*.30f)
            },modifier=Modifier.fillMaxWidth().height(58.dp)){Text("شروع سواری")}
            Text("آفلاین • امتیاز این بخش محلی است.",color=TextSecondary,style=MaterialTheme.typography.labelMedium)
        }
    }else{
        var surface by remember(active){mutableStateOf<GLSurfaceView?>(null)}
        var hud by remember(active){mutableStateOf(WorldStatus())}
        var first by remember(active){mutableStateOf(false)}
        var light by remember(active){mutableStateOf(true)}
        var paused by remember(active){mutableStateOf(false)}
        val owner=LocalLifecycleOwner.current
        DisposableEffect(surface,owner){
            val gl=surface
            val observer=LifecycleEventObserver{_,event->
                if(event==Lifecycle.Event.ON_PAUSE){active.gas=false;active.brake=false;active.steer=0;active.stunt=false;active.paused=true;paused=true;gl?.onPause();sound.pauseEngineLoop()}
                if(event==Lifecycle.Event.ON_RESUME){gl?.onResume()}
            }
            owner.lifecycle.addObserver(observer)
            onDispose{owner.lifecycle.removeObserver(observer);gl?.onPause();sound.pauseEngineLoop()}
        }
        LaunchedEffect(active){
            sound.setEngineProfile(bike.soundProfile);sound.startEngineLoop()
            var prevDamage=0
            while(true){
                delay(100)
                hud=active.status
                sound.updateEngineRpm(hud.speed/3.6f,if(active.gas)1f else 0f,paused||hud.over)
                if(hud.damage>prevDamage)sound.playLand(true)
                prevDamage=hud.damage
                val key="best_"+map.name+"_"+mode.name
                if(hud.score>prefs.getInt(key,0)&&hud.over)prefs.edit().putInt(key,hud.score).apply()
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black)){
            AndroidView(factory={ctx->GLSurfaceView(ctx).apply{
                setEGLContextClientVersion(2);setEGLConfigChooser(8,8,8,8,16,0)
                preserveEGLContextOnPause=true
                setRenderer(RoadRenderer(active,bike,progress.customizationFor(bike.id).bodyColor?:bike.defaultPrimaryColor,
                    plate.ifBlank{"موتوراش"},colors[outfit.coerceIn(colors.indices)],colors[helmet.coerceIn(colors.indices)],progress.settings.graphicsQuality.level))
                renderMode=GLSurfaceView.RENDERMODE_CONTINUOUSLY;surface=this
            }},modifier=Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp),verticalArrangement=Arrangement.SpaceBetween){
                Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                        Surface(color=MidnightNavy.copy(alpha=.85f),shape=RoundedCornerShape(14.dp)){
                            Column(Modifier.padding(horizontal=12.dp,vertical=8.dp)){
                                Text(hud.speed.toString()+" km/h",style=MaterialTheme.typography.headlineMedium,color=CyberCyan)
                                Text(hud.distance.toString()+" متر  •  "+hud.score+" امتیاز",color=TextPrimary)
                            }
                        }
                        FilledTonalButton(onClick={paused=!paused;active.paused=paused;active.gas=false;active.brake=false;active.steer=0;active.stunt=false}){Text(if(paused)"ادامه" else "توقف")}
                    }
                    LinearProgressIndicator(progress={1f-hud.damage/100f},modifier=Modifier.fillMaxWidth().height(7.dp),color=if(hud.damage>60)CrashCrimson else VictoryEmerald)
                    if(mode==WorldMode.CHASE)Text("فاصله پلیس: "+hud.police+" متر",color=TextPrimary,modifier=Modifier.background(MidnightNavy.copy(alpha=.8f)).padding(6.dp))
                    if(mode==WorldMode.STUNT)Text("حرکات نمایشی: "+hud.stunts,color=TextPrimary,modifier=Modifier.background(MidnightNavy.copy(alpha=.8f)).padding(6.dp))
                }
                if(!paused&&!hud.over){
                    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                            FilledTonalButton({first=!first;active.firstPerson=first}){Text(if(first)"نمای بیرونی" else "اول شخص")}
                            FilledTonalButton({light=!light;active.lights=light}){Text(if(light)"چراغ روشن" else "چراغ خاموش")}
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                DrivePad("چپ",Modifier.weight(1f)){active.steer=if(it)-1 else 0}
                                DrivePad("راست",Modifier.weight(1f)){active.steer=if(it)1 else 0}
                                DrivePad("تک‌چرخ",Modifier.weight(1f)){active.stunt=it}
                                DrivePad("ترمز",Modifier.weight(1f),CrashCrimson){active.brake=it}
                                DrivePad("گاز",Modifier.weight(1f),TurboOrange){active.gas=it}
                            }
                        }
                    }
                }
            }
            if(paused||hud.over){
                Column(Modifier.align(Alignment.Center).padding(20.dp).clip(RoundedCornerShape(22.dp)).background(DeepCarbon).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
                    Text(if(hud.over)"پایان سواری" else "توقف",style=MaterialTheme.typography.headlineMedium,color=TextPrimary)
                    Text("امتیاز "+hud.score,color=TrophyGold)
                    if(!hud.over)Button({paused=false;active.paused=false}){Text("ادامه")}
                    OutlinedButton({active.restart=true;active.paused=false;paused=false;sound.startEngineLoop()}){Text("شروع دوباره")}
                    TextButton({
                        val key="best_"+map.name+"_"+mode.name
                        prefs.edit().putInt(key,maxOf(hud.score,prefs.getInt(key,0))).apply()
                        world=null
                    }){Text("بازگشت به نقشه‌ها")}
                }
            }
        }
    }
}
@Composable private fun DrivePad(label:String,modifier:Modifier=Modifier,tint:Color=CyberCyan,onHeld:(Boolean)->Unit){
    var pressed by remember{mutableStateOf(false)}
    val callback by rememberUpdatedState(onHeld)
    Box(modifier.height(64.dp).clip(RoundedCornerShape(15.dp)).background(if(pressed)tint else MidnightNavy.copy(alpha=.9f))
        .pointerInput(Unit){detectTapGestures(onPress={pressed=true;callback(true);try{tryAwaitRelease()}finally{pressed=false;callback(false)}})},contentAlignment=Alignment.Center){
        Text(label,style=MaterialTheme.typography.labelLarge,color=if(pressed)MidnightNavy else TextPrimary)
    }
}
