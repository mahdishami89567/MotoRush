package com.example.ui

import android.app.Application
import androidx.compose.runtime.*
import com.example.data.*
import com.example.game.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class Club(private val app:Application, private val scope:CoroutineScope,
           private val store:PlayerDataStore, private val engine:GameEngine) {
    private val prefs = app.getSharedPreferences("club",0)
    private var key = ClubIdentity.get(app)
    var notice by mutableStateOf("")
    var ranking by mutableStateOf("")
    var busy by mutableStateOf(false)
    var room by mutableStateOf("")
    private var match: Job? = null
    private var raceJob: Job? = null
    var raceState by mutableStateOf<JSONObject?>(null)
        private set
    var raceBusy by mutableStateOf(false)
        private set
    var gas by mutableStateOf(false)
        private set
    private var shiftPending = false
    private var spectator=false
    var weakNetwork by mutableStateOf(prefs.getBoolean("weak_network",false))
        private set
    fun changeWeakNetwork(value:Boolean){weakNetwork=value;prefs.edit().putBoolean("weak_network",value).apply()}
    var socialState by mutableStateOf<JSONObject?>(null)
        private set
    var socialBusy by mutableStateOf(false)
        private set
    var socialNotice by mutableStateOf("")
        private set
    fun social(action:String,name:String,code:String="",teamName:String=""){
        if(socialBusy)return
        socialBusy=true
        socialNotice="در حال ارتباط…"
        scope.launch{
            try{socialState=request("social",JSONObject().put("action",action).put("name",name).put("code",code).put("teamName",teamName));socialNotice=""}
            catch(e:CancellationException){throw e}
            catch(e:Exception){socialNotice="درخواست انجام نشد؛ کد و اینترنت را بررسی کن."}
            finally{socialBusy=false}
        }
    }
    fun reportPlayer(slot:String){
        val r=raceState?.optString("room").orEmpty()
        if(r.isBlank()||spectator)return
        scope.launch{
            try{request("race3",JSONObject().put("action","report").put("room",r).put("target",slot));notice="گزارش ثبت شد"}
            catch(e:Exception){notice="ثبت گزارش انجام نشد"}
        }
    }
    fun toggleGas() { gas = !gas }
    fun shiftGear() { shiftPending = true }
    fun leaveRace() {
        val oldRoom = raceState?.optString("room").orEmpty()
        val wasSpectator=spectator
        spectator=false
        raceJob?.cancel()
        raceJob=null
        raceState=null
        raceBusy=false
        gas=false
        shiftPending=false
        if(oldRoom.isNotEmpty()&&!wasSpectator)scope.launch {
            runCatching { request("race3",JSONObject().put("action","leave").put("room",oldRoom)) }
        }
    }
    fun startRace(action:String,capacity:Int,join:String,name:String,mode:String="drag") {
        leaveRace()
        spectator=action=="spectate"
        raceBusy=true
        notice="در حال اتصال…"
        raceJob=scope.launch {
            try {
                var state=request("race3",JSONObject().put("action",action).put("capacity",capacity).put("room",join).put("name",name).put("mode",mode))
                raceState=state
                raceBusy=false
                var failures=0
                while(isActive && !state.optBoolean("ended")) {
                    delay(if(weakNetwork)1200 else if(state.optLong("delay")<0) 900 else 350)
                    val a=if(spectator) "spectate" else if(shiftPending) "shift" else if(gas) "gas" else "brake"
                    shiftPending=false
                    try {
                        state=request("race3",JSONObject().put("action",a).put("room",state.getString("room")))
                        raceState=state
                        failures=0
                        notice=""
                    } catch(e:CancellationException) { throw e }
                    catch(e:Exception) {
                        failures++
                        notice="ارتباط ضعیف؛ تلاش برای اتصال دوباره"
                        gas=false
                        if(failures >= (if(weakNetwork)8 else 5)) throw e
                        delay(minOf(3000L,500L*failures))
                    }
                }
                notice="مسابقه به پایان رسید"
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { notice="ارتباط برقرار نشد. دوباره تلاش کن.";raceState=null }
            finally { raceBusy=false }
        }
    }
    fun recoveryKey() = key

    private suspend fun request(path:String, body:JSONObject, secret:String=key) = withContext(Dispatchers.IO) {
        val conn = URL("https://motorush-club.vipzexnet.workers.dev/"+path).openConnection() as HttpURLConnection
        try {
            val bytes=body.toString().toByteArray()
            conn.requestMethod="POST"
            conn.connectTimeout=6500
            conn.readTimeout=7000
            conn.instanceFollowRedirects=false
            conn.doOutput=true
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.setRequestProperty("Authorization","Bearer "+secret)
            conn.setRequestProperty("Content-Type","application/json")
            conn.outputStream.use { it.write(bytes) }
            check(conn.responseCode==200)
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally { conn.disconnect() }
    }

    fun cloud(action:String,p:PlayerProgress,code:String="") {
        if(busy) return
        busy=true
        notice="در حال ارتباط…"
        scope.launch {
            try {
                notice=when(action) {
                    "save" -> {
                        request("save",JSONObject().put("data",JSONObject(PlayerDataStore.encodeProgress(p))))
                        "ذخیره شد. کد بازیابی را خصوصی نگه دار."
                    }
                    "restore" -> {
                        val id=code.trim().lowercase()
                        require(id.matches(Regex("[0-9a-f]{32}")))
                        val value=request("restore",JSONObject(),id).getJSONObject("data")
                        require(value.has("levelRecords") && value.has("selectedBikeId"))
                        val backup=PlayerDataStore.decodeProgress(value.toString())
                        store.restoreBackup(backup)
                        key=id
                        prefs.edit().putString("key",id).apply()
                        "پیشرفت بازی بازیابی شد"
                    }
                    "delete" -> {
                        request("delete",JSONObject())
                        ranking=""
                        socialState=null
                        "اطلاعات آنلاین حذف شد"
                    }
                    else -> {
                        val r=request("rank",JSONObject())
                        val top=r.getJSONArray("top")
                        ranking=(0 until top.length()).joinToString("\n") { i ->
                            val row=top.getJSONObject(i)
                            "${i+1}.  ${row.getString("name")}    ${row.getInt("score")} • ${row.optString("league","")}"
                        }.ifEmpty { "هنوز رکوردی ثبت نشده" }
                        "برترین‌های هفته"
                    }
                }
            } catch(e:Exception) { notice="اتصال برقرار نشد یا کد درست نیست" }
            finally { busy=false }
        }
    }

    fun submit(p:PlayerProgress,points:Int) {
        notice="رکوردهای رسمی از مسابقات آنلاین ثبت می‌شوند."
    }

    fun stopMatch() {
        match?.cancel()
        match=null
        room=""
    }

    fun connect(join:String?,start:()->Unit) {
        stopMatch()
        notice="در حال اتصال…"
        match=scope.launch {
            try {
                var state=request("ride",JSONObject().put("action",if(join==null) "create" else "join").put("room",join))
                room=state.getString("room")
                while(state.getLong("delay")<0) {
                    notice="کد را برای دوستت بفرست"
                    delay(1500)
                    state=request("ride",JSONObject().put("action","sync").put("room",room))
                }
                notice="حریف آماده است"
                val ms=state.getLong("delay")
                var wait=ms
                while(wait>0) {
                    notice="شروع تا ${(wait+999)/1000} ثانیه"
                    delay(minOf(1000L,wait))
                    wait-=1000
                }
                ensureActive()
                start()
                notice=""
                while(isActive) {
                    delay(350)
                    val phase=engine.hudState.value.phase
                    val finish=phase==PlayPhase.VICTORY
                    val r=request("ride",JSONObject().put("action","sync").put("room",room)
                        .put("x",engine.distance.toDouble()).put("finish",finish))
                    engine.onlineX=r.getDouble("x").toFloat()
                    engine.onlineFinished=r.getInt("result")==2
                    if(finish || phase==PlayPhase.CRASHED) {
                        if(finish) engine.duelResult(if(engine.onlineFinished) "نفر دوم" else "برنده شدی!")
                        break
                    }
                }
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) {
                notice="اتصال قطع شد یا اتاق پیدا نشد"
                if(engine.ride==Ride.DUEL) engine.onlineX=-200f
                room=""
            }
        }
    }
}
