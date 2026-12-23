package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.PlayerDataStore
import com.example.data.ReceiptVerifier
import com.example.ui.theme.TextPrimary
import ir.myket.billingclient.IabHelper
import ir.myket.billingclient.util.Purchase
import kotlinx.coroutines.launch
import java.util.UUID

private const val PUBLIC_KEY="MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCUwTbecPIC3K23DJN8w67C3pyvTFnr+IDTDyBB13q7vgqqS/9jhmLC0kc1zWIAV4e6WyEXoQVpZkXshqIvBNYbTP/oT6cgrDxHEJlRn7MW5U1HQtxhYk5fhLtjd4eQYjibvkv9BtHno+8eQc0CJmL1zw9wUFzicVvsNV0INvWzAQIDAQAB"
private val packs=linkedMapOf("coins_500" to 500,"coins_2000" to 2000,"coins_6500" to 6500)
private tailrec fun Context.host():Activity? = when(this) {
    is Activity -> this
    is ContextWrapper -> baseContext.host()
    else -> null
}

@Composable
fun CoinShop() {
    val activity=LocalContext.current.host() ?: return
    val billing=remember(activity) { IabHelper(activity,PUBLIC_KEY) }
    val pending=remember { activity.getSharedPreferences("pending_myket",Context.MODE_PRIVATE) }
    val store=remember { PlayerDataStore(activity.applicationContext) }
    val scope=rememberCoroutineScope()
    var prices by remember { mutableStateOf<Map<String,String>>(emptyMap()) }
    var message by remember { mutableStateOf("در حال اتصال به مایکت…") }
    var busy by remember { mutableStateOf(true) }
    var closed by remember { mutableStateOf(false) }

    fun error() {
        message="خرید هنوز تأیید نشده. اینترنت را بررسی و فروشگاه را دوباره باز کن؛ دوباره پرداخت نکن."
        busy=false
    }

    fun deliver(p: Purchase, done:()->Unit) {
        val amount=packs[p.sku]
        val payload=p.developerPayload
        if(amount==null || p.packageName!=activity.packageName || p.purchaseState!=0 ||
            payload.isNullOrEmpty() || (pending.getString(payload,null)?.let { it!=p.sku } == true) || p.token.isNullOrBlank()) {
            error()
            return
        }
        // The SDK validates the signed receipt against PUBLIC_KEY before invoking the callback.
        scope.launch {
            try {
                val key=java.security.MessageDigest.getInstance("SHA-256").digest(p.token.toByteArray())
                    .joinToString("") { "%02x".format(it) }
                ReceiptVerifier.verify(activity.applicationContext,"myket",p.originalJson,p.signature,key,amount)
                store.deliverOnce(key,amount)
                if(!closed) billing.consumeAsync(p) { _:Purchase?, result ->
                    if(result.isSuccess) {
                        pending.edit().remove(payload).apply()
                        message="$amount سکه به موجودی اضافه شد"
                        done()
                    } else {
                        message="سکه ثبت شد. برای تکمیل خرید دوباره وارد فروشگاه شو."
                        busy=false
                    }
                }
            } catch(e:Exception) { error() }
        }
    }
    DisposableEffect(activity) {
        closed=false
        try {
            billing.startSetup { setup ->
                if(!closed && setup.isSuccess) {
                    try {
                        billing.queryInventoryAsync(true,packs.keys.toList()) { result,inventory ->
                            if(result.isSuccess && inventory!=null && !closed) {
                                prices=packs.keys.mapNotNull { id -> inventory.getSkuDetails(id)?.price?.let { id to it } }.toMap()
                                val waiting=packs.keys.mapNotNull { inventory.getPurchase(it) }
                                message=if(prices.isEmpty()) "محصولی از مایکت دریافت نشد" else "قیمت‌ها از مایکت دریافت شده‌اند"
                                fun next(i:Int) {
                                    if(i<waiting.size) deliver(waiting[i]) { next(i+1) } else busy=false
                                }
                                next(0)
                            } else error()
                        }
                    } catch(e:Exception) { error() }
                } else {message="برای خرید، مایکت را نصب یا به‌روز کن."}
            }
        } catch(e:Exception) { error() }
        onDispose { closed=true; runCatching { billing.dispose() } }
    }

    Text(message,color=TextPrimary)
    for ((id,amount) in packs) {
        val price=prices[id] ?: continue
        Button(enabled=!busy,modifier=Modifier.fillMaxWidth(),onClick={
            if(!busy) {
                val payload=UUID.randomUUID().toString()
                busy=true
                message="در انتظار تأیید مایکت"
                if(pending.edit().putString(payload,id).commit()) {
                    try {
                        billing.launchPurchaseFlow(activity,id,{ result,p ->
                            if(result.isSuccess && p!=null && p.sku==id && p.developerPayload==payload) {
                                deliver(p) { busy=false }
                            } else error()
                        },payload)
                    } catch(e:Exception) {error()}
                } else error()
            }
        }) { Text("$amount سکه • $price") }
    }
}
