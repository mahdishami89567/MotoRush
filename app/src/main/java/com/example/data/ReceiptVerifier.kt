package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object ClubIdentity {
    @Synchronized
    fun get(context:Context):String {
        val prefs=context.getSharedPreferences("club",Context.MODE_PRIVATE)
        return prefs.getString("key",null) ?: UUID.randomUUID().toString().replace("-","").also {
            check(prefs.edit().putString("key",it).commit())
        }
    }
}
object ReceiptVerifier {
    suspend fun verify(context:Context,market:String,raw:String,signature:String,expected:String,amount:Int) = withContext(Dispatchers.IO) {
        val payload=JSONObject().put("store",market).put("raw",raw).put("signature",signature).toString().toByteArray(Charsets.UTF_8)
        val connection=URL("https://motorush-club.vipzexnet.workers.dev/receipt").openConnection() as HttpURLConnection
        try {
            connection.requestMethod="POST"
            connection.connectTimeout=10000
            connection.readTimeout=12000
            connection.instanceFollowRedirects=false
            connection.doOutput=true
            connection.setFixedLengthStreamingMode(payload.size)
            connection.setRequestProperty("Authorization","Bearer "+ClubIdentity.get(context))
            connection.setRequestProperty("Content-Type","application/json")
            connection.outputStream.use { it.write(payload) }
            check(connection.responseCode==200)
            val r=JSONObject(connection.inputStream.bufferedReader().use{it.readText()})
            check(r.getString("receipt")==expected&&r.getInt("amount")==amount)
        } finally { connection.disconnect() }
    }
}
