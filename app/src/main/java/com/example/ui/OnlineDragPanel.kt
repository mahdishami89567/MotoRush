package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.entities.MotorcycleCatalog
import com.example.entities.BikeCustomization
import com.example.ui.components.BikePreviewCanvas
import com.example.ui.theme.*

@Composable
fun OnlineDragPanel(club:Club,name:String) {
    var capacity by remember { mutableIntStateOf(2) }
    var invitation by remember { mutableStateOf("") }
    val state=club.raceState
    if(state==null) {
        Text("مسابقهٔ ۴۰۰ متری • موتورهای برابر، نتیجهٔ ثبت‌شده",color=TextSecondary)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(capacity==2,{capacity=2},{Text("۲ نفر")})
            FilterChip(capacity==4,{capacity=4},{Text("۴ نفر")})
        }
        Button({club.startRace("quick",capacity,"",name)},enabled=!club.raceBusy,modifier=Modifier.fillMaxWidth()) { Text("پیدا کردن حریف") }
        OutlinedButton({club.startRace("create",capacity,"",name)},enabled=!club.raceBusy,modifier=Modifier.fillMaxWidth()) { Text("اتاق خصوصی") }
        OutlinedTextField(invitation,{invitation=it.lowercase().filter { c->c in "0123456789abcdef" }.take(8)},label={Text("کد دعوت")},singleLine=true)
        TextButton({club.startRace("join",capacity,invitation,name)},enabled=!club.raceBusy&&invitation.length==8){Text("ورود به اتاق")}
    } else {
        val waiting=state.optLong("delay")<0
        val ended=state.optBoolean("ended")
        val countdown=state.optLong("delay").coerceAtLeast(0)
        val players=state.optJSONArray("players")
        val me=(0 until (players?.length()?:0)).mapNotNull { players?.optJSONObject(it) }.firstOrNull { it.optBoolean("me") }
        val heading=if(waiting) "منتظر بازیکنان • "+(players?.length()?:0)+"/"+state.optInt("capacity") else if(countdown>0) "شروع تا "+((countdown+999)/1000) else if(ended) "نتیجهٔ نهایی" else "مسابقه در جریان است"
        Text(heading,style=MaterialTheme.typography.titleLarge,color=CyberCyan)
        if(waiting) SelectionContainer { Text(state.optString("room"),color=TrophyGold,style=MaterialTheme.typography.headlineLarge) }
        for(i in 0 until (players?.length()?:0)) {
            val p=players?.optJSONObject(i) ?: continue
            val fraction=(p.optDouble("x",0.0)/state.optInt("track",400)).toFloat().coerceIn(0f,1f)
            val mine=p.optBoolean("me")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ElevatedCard).padding(10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(p.optInt("rank").toString()+" • "+(if(mine)"شما" else p.optString("name")),modifier=Modifier.weight(1f),color=TextPrimary)
                    Text(if(p.optBoolean("left"))"خارج شد" else if(p.optBoolean("finished"))"پایان" else p.optInt("speed").toString()+" کیلومتر/ساعت",color=TextSecondary)
                }
                LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth().height(8.dp),color=if(mine)CyberCyan else TrophyGold)
            }
        }
        if(!waiting&&!ended&&me!=null&&!me.optBoolean("finished")) {
            BikePreviewCanvas(MotorcycleCatalog.bikes.first(),BikeCustomization(),Modifier.fillMaxWidth().height(108.dp),animateIdle=club.gas)
            Text("دنده "+me.optInt("gear",1)+" • "+me.optInt("speed")+" کیلومتر بر ساعت",color=TextPrimary)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Button({club.toggleGas()},enabled=countdown==0L,modifier=Modifier.weight(1f).height(56.dp)){Text(if(club.gas)"رها کردن گاز" else "گاز")}
                Button({club.shiftGear()},enabled=countdown==0L&&me.optBoolean("shift"),modifier=Modifier.weight(1f).height(56.dp)){Text("تعویض دنده")}
            }
        }
        TextButton({club.leaveRace()}) { Text(if(ended)"مسابقهٔ جدید" else "خروج از مسابقه") }
    }
    if(club.notice.isNotBlank())Text(club.notice,color=CyberCyan)
}
