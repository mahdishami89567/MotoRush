package com.example.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.PlayerDataStore
import com.example.data.ReceiptVerifier
import com.example.ui.theme.TextPrimary
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.entity.PurchaseState
import ir.cafebazaar.poolakey.request.PurchaseRequest
import kotlinx.coroutines.launch
import java.util.UUID

private const val PUBLIC_KEY="MIHNMA0GCSqGSIb3DQEBAQUAA4G7ADCBtwKBrwDZr8L6HsXew1snpZa03LZBTDhXz1ZTmRfavGyJREIEh1fLBAAd3rJTo6nDNLVAkPEEtdwadQSO0Gbwn5V+UwtF8FkRPf3cAz2oitN+/d6uMYhEORyQ3vidYcHsgOV4rct9ymwwESCwTpKn2X5o7XuSHjY2GtAulIZfnAiYYGT4ZmNKGabC8HCcPtEsdgMOw11jj6S/s7H6TDkBAIySaVVWwxtBKOlZAT/faC2wGpsCAwEAAQ=="
private val packs=linkedMapOf("coins_500" to 500,"coins_2000" to 2000,"coins_6500" to 6500)
private tailrec fun Context.host():ComponentActivity? = when(this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.host()
    else -> null
}

@Composable
fun CoinShop() {
    val activity=LocalContext.current.host() ?: return
    val billing=remember(activity) {
        Payment(context=activity,config=PaymentConfiguration(SecurityCheck.Enable(PUBLIC_KEY),false))
    }
    val pending=remember { activity.getSharedPreferences("pending_bazaar",Context.MODE_PRIVATE) }
    val store=remember { PlayerDataStore(activity.applicationContext) }
    val scope=rememberCoroutineScope()
    var prices by remember { mutableStateOf<Map<String,String>>(emptyMap()) }
    var message by remember { mutableStateOf("در حال اتصال به بازار…") }
    var busy by remember { mutableStateOf(true) }
    var closed by remember { mutableStateOf(false) }
    fun error() {
        message="خرید هنوز تأیید نشده. اینترنت را بررسی و فروشگاه را دوباره باز کن؛ دوباره پرداخت نکن."
        busy=false
    }
    fun deliver(p:PurchaseInfo,done:()->Unit) {
        val amount=packs[p.productId]
        val payload=p.payload
        if(amount==null || p.packageName!=activity.packageName || p.purchaseState!=PurchaseState.PURCHASED ||
            payload.isBlank() || (pending.getString(payload,null)?.let { it!=p.productId } == true) || p.purchaseToken.isBlank()) {
            error()
            return
        }
        scope.launch {
            try {
                val key=java.security.MessageDigest.getInstance("SHA-256").digest(p.purchaseToken.toByteArray())
                    .joinToString("") { "%02x".format(it) }
                ReceiptVerifier.verify(activity.applicationContext,"bazaar",p.originalJson,p.dataSignature,key,amount)
                store.deliverOnce(key,amount)
                if(!closed) billing.consumeProduct(p.purchaseToken) {
                    consumeSucceed {
                        pending.edit().remove(payload).apply()
                        message="$amount سکه به موجودی اضافه شد"
                        done()
                    }
                    consumeFailed {
                        message="سکه ثبت شد. برای تکمیل خرید دوباره وارد فروشگاه شو."
                        busy=false
                    }
                }
            } catch(e:Exception) { error() }
        }
    }
    DisposableEffect(activity) {
        closed=false
        val connection=billing.connect {
            connectionFailed { message="برای خرید، بازار را نصب یا به‌روز کن." }
            disconnected { busy=true;message="ارتباط با بازار قطع شد." }
            connectionSucceed {
                billing.getPurchasedProducts {
                    queryFailed { error() }
                    querySucceed { all ->
                        val waiting=all.filter { it.productId in packs }
                        fun next(i:Int) {
                            if(i<waiting.size) deliver(waiting[i]) { next(i+1) }
                            else if(!closed) billing.getInAppSkuDetails(packs.keys.toList()) {
                                getSkuDetailsFailed { error() }
                                getSkuDetailsSucceed { items ->
                                    prices=items.associate { it.sku to it.price }
                                    message=if(prices.isEmpty()) "محصولی از بازار دریافت نشد" else "قیمت‌ها از بازار دریافت شده‌اند"
                                    busy=false
                                }
                            }
                        }
                        next(0)
                    }
                }
            }
        }
        onDispose { closed=true; runCatching { connection.disconnect() } }
    }

    Text(message,color=TextPrimary)
    for ((id,amount) in packs) {
        val price=prices[id] ?: continue
        Button(enabled=!busy,modifier=Modifier.fillMaxWidth(),onClick={
            if(!busy) {
                val payload=UUID.randomUUID().toString()
                busy=true
                message="در انتظار تأیید بازار"
                if(pending.edit().putString(payload,id).commit()) {
                    try {
                        billing.purchaseProduct(activity.activityResultRegistry,PurchaseRequest(id,payload)) {
                            purchaseSucceed { p ->
                                if(p.productId==id && p.payload==payload) deliver(p) { busy=false }
                                else error()
                            }
                            purchaseCanceled { message="خرید لغو شد";busy=false }
                            purchaseFailed { error() }
                            failedToBeginFlow { error() }
                        }
                    } catch(e:Exception) {error()}
                } else error()
            }
        }) { Text("$amount سکه • $price") }
    }
}
