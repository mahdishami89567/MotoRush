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
    private var key = prefs.getString("key",null) ?: UUID.randomUUID().toString().replace("-","").also {
        prefs.edit().putString("key",it).apply()
    }
    var notice by mutableStateOf("")
    var ranking by mutableStateOf("")
    var busy by mutableStateOf(false)
    var room by mutableStateOf("")
    private var match: Job? = null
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
                        store.updateProgress { backup }
                        key=id
                        prefs.edit().putString("key",id).apply()
                        "پیشرفت بازی بازیابی شد"
                    }
                    "delete" -> {
                        request("delete",JSONObject())
                        ranking=""
                        "اطلاعات آنلاین حذف شد"
                    }
                    else -> {
                        val r=request("board",JSONObject().put("submit",false))
                        val top=r.getJSONArray("top")
                        ranking=(0 until top.length()).joinToString("\n") { i ->
                            val row=top.getJSONObject(i)
                            "${i+1}.  ${row.getString("name")}    ${row.getInt("score")}"
                        }.ifEmpty { "هنوز رکوردی ثبت نشده" }
                        "برترین‌های هفته"
                    }
                }
            } catch(e:Exception) { notice="اتصال برقرار نشد یا کد درست نیست" }
            finally { busy=false }
        }
    }

    fun submit(p:PlayerProgress,points:Int) {
        scope.launch {
            try {
                val r=request("board",JSONObject().put("submit",true).put("name",p.riderName).put("score",points))
                val w=r.getLong("week")
                store.updateProgress { if(it.weekly==w) it else it.copy(weekly=w,coins=it.coins+200) }
                notice="رکورد ثبت شد. جایزهٔ اولین پایان هفته ۲۰۰ سکه است."
            } catch(e:Exception) { notice="ثبت رکورد انجام نشد" }
        }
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
