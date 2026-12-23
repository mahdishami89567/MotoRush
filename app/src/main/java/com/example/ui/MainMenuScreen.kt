package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PlayerProgress
import com.example.entities.MotorcycleCatalog
import com.example.game.Ride
import com.example.systems.RewardManager
import com.example.ui.components.BikePreviewCanvas
import com.example.ui.components.CoinBadge
import com.example.ui.theme.*
import kotlinx.coroutines.launch

internal val prizes=listOf(25,50,75,100,150,200)
private val faces=listOf("🦊","🐯","🦅","🐺","🐲")

@Composable
private fun RowScope.Tile(name:String,icon:ImageVector,tag:String,action:()->Unit) {
    Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(ElevatedCard)
        .clickable(onClick=action).testTag(tag).padding(vertical=10.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Icon(icon,null,tint=CyberCyan)
        Text(name,style=MaterialTheme.typography.labelLarge,color=TextPrimary)
    }
}

@Composable
fun MainMenuScreen(
    progress: PlayerProgress, onPlayClick:(Int)->Unit, onLevelsClick:()->Unit,
    onGarageClick:()->Unit, onDailyRewardsClick:()->Unit, onMissionsClick:()->Unit,
    onProfileClick:()->Unit, onSettingsClick:()->Unit,
    onRide:(Ride,Int)->Unit={_,_->}, onBonus:(Boolean,Int)->Unit={_,_->},
    onRider:(String,Int)->Unit={_,_->}, club:Club?=null
) {
    val bike=MotorcycleCatalog.byId(progress.selectedBikeId)
    var pane by remember { mutableStateOf("") }
    var track by remember { mutableIntStateOf(31) }
    var nickname by remember { mutableStateOf(progress.riderName) }
    var avatar by remember { mutableIntStateOf(progress.avatar) }
    var code by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf("") }
    fun close() {
        if(pane=="درگ آنلاین") club?.leaveRace()
        pane=""
        code=""
        secret=false
        confirm=""
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF192B45),MidnightNavy,DeepCarbon)))
        .windowInsetsPadding(WindowInsets.safeDrawing),contentAlignment=Alignment.Center) {
        val wide = maxWidth >= 540.dp && maxWidth > maxHeight
        val compact = maxHeight < 620.dp
        val hero: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text("موتوراش",style=MaterialTheme.typography.headlineLarge,color=TextPrimary)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.radialGradient(
                    listOf(Color(bike.defaultAccentColor).copy(alpha=0.22f),Color.Transparent))).clickable(onClick=onGarageClick)) {
                    BikePreviewCanvas(bike,progress.customizationFor(bike.id),Modifier.fillMaxWidth()
                        .height(if(wide) 144.dp else if(compact) 160.dp else 220.dp),animateIdle=false)
                }
                Text(bike.name,style=MaterialTheme.typography.titleMedium,color=TextSecondary,maxLines=1)
            }
        }
        val actions: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Button(onClick={onPlayClick(progress.highestUnlockedLevel)},modifier=Modifier.fillMaxWidth().height(56.dp).testTag("play_button"),
                    shape=RoundedCornerShape(16.dp)) {
                    Text("شروع مرحلهٔ ${progress.highestUnlockedLevel}",style=MaterialTheme.typography.titleLarge)
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Tile("مراحل",Icons.Rounded.Flag,"levels_button",onLevelsClick)
                    Tile("گاراژ",Icons.Rounded.TwoWheeler,"garage_button",onGarageClick)
                    Tile("مسابقه",Icons.Rounded.SportsScore,"modes"){pane="مسابقه"}
                }
                OutlinedButton(onClick={pane="باشگاه آنلاین";club?.notice=""},modifier=Modifier.fillMaxWidth().height(48.dp).testTag("online_button")) {
                    Text("مسابقه آنلاین",color=CyberCyan)
                }
                TextButton(onClick={pane="جایزه‌ها"},modifier=Modifier.fillMaxWidth().testTag("daily_rewards_button")) {
                    Text(if(progress.wheelDay<RewardManager.currentEpochDay()) "دریافت جایزهٔ امروز" else "جایزه‌ها",color=TrophyGold)
                }
            }
        }
        Column(Modifier.widthIn(max=if(wide) 900.dp else 540.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal=16.dp,vertical=if(wide) 6.dp else 12.dp),
            verticalArrangement=Arrangement.spacedBy(if(wide) 6.dp else 12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick={ nickname=progress.riderName; avatar=progress.avatar; pane="راننده" },modifier=Modifier.weight(1f).testTag("profile_button")) {
                    Text("${faces[progress.avatar.coerceIn(faces.indices)]}  ${progress.riderName}",color=TextPrimary,maxLines=1)
                }
                CoinBadge(coins=progress.coins,onClick={pane="سکه‌ها"})
                IconButton(onClick=onSettingsClick,modifier=Modifier.testTag("settings_button")) {
                    Icon(Icons.Rounded.Settings,"تنظیمات",tint=TextSecondary)
                }
            }
            if(wide) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(20.dp)) {
                hero(Modifier.weight(1f))
                actions(Modifier.weight(1f))
            } else {
                hero(Modifier.fillMaxWidth())
                actions(Modifier.fillMaxWidth())
            }
        }
    }
    if(pane.isNotBlank()) Dialog(onDismissRequest={close()},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp).widthIn(max=540.dp).fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)).background(DeepCarbon).verticalScroll(rememberScrollState()).padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Text(pane,style=MaterialTheme.typography.headlineMedium,color=TextPrimary)
            when(pane) {
                "سکه‌ها" -> {
                    Text("موجودی • ${progress.coins} سکه",color=TrophyGold)
                    CoinShop()
                    TextButton({pane="جایزه‌ها"}){Text("دریافت سکهٔ رایگان",color=CyberCyan)}
                }
                "مسابقه" -> {
                    val maps=listOf("تهران","چالوس","لوت","بزرگراه","باران")
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        maps.forEachIndexed { i,name -> FilterChip(track==31+i,{track=31+i},{Text(name)}) }
                    }
                    listOf(Ride.RACE,Ride.CHASE,Ride.PRACTICE,Ride.FREE,Ride.ENDLESS).forEach { mode ->
                        OutlinedButton(onClick={ close();onRide(mode,track) },modifier=Modifier.fillMaxWidth()){ Text(mode.title,color=TextPrimary) }
                    }
                }
                "جایزه‌ها" -> {
                    PrizeWheel(progress,onBonus)
                    OutlinedButton(onClick={close();onDailyRewardsClick()}) {Text("جایزهٔ هفت‌روزه",color=TextPrimary)}
                    TextButton(onClick={close();onMissionsClick()},modifier=Modifier.testTag("missions_button")) {Text("مأموریت‌های روزانه",color=CyberCyan)}
                }
                "راننده" -> {
                    OutlinedTextField(nickname,{nickname=it.take(18)},singleLine=true,label={Text("نام نمایشی")})
                    Row { faces.forEachIndexed { i,face ->
                        Text(face,modifier=Modifier.clip(RoundedCornerShape(12.dp)).background(if(i==avatar) CyberCyan else Color.Transparent)
                            .clickable{avatar=i}.padding(9.dp))
                    } }
                    Button(onClick={onRider(nickname,avatar);close()}) { Text("ذخیره") }
                    TextButton(onClick={close();onProfileClick()}){Text("آمار و دستاوردها",color=CyberCyan)}
                }
                "باشگاه آنلاین" -> if(club!=null) {
                    Text("برای بازی آنلاین اینترنت لازم است. در جام هفتگی نام نمایشی و امتیازت عمومی می‌شود.",color=TextSecondary)
                    Button({pane="درگ آنلاین";club.notice=""},modifier=Modifier.fillMaxWidth()){Text("رقابت آنلاین • ۲، ۴ یا ۸ نفره")}
                    OutlinedButton({pane="جام هفته";club.cloud("board",progress)}){Text("جام هفته و رتبه‌بندی",color=CyberCyan)}
                    OutlinedButton({pane="دوستان و تیم";club.social("profile",progress.riderName)}){Text("دوستان و تیم") }
                    TextButton({pane="ذخیرهٔ ابری";club.notice=""}){Text("ذخیره و بازیابی",color=TextPrimary)}
                }
                "جام هفته" -> if(club!=null) {
                    Text("رکوردهای هفته از نتیجهٔ مسابقه آنلاین ثبت می‌شوند.",color=TextSecondary)
                    Button({pane="درگ آنلاین";club.notice=""}){Text("ورود به مسابقه")}
                    Text(club.ranking,color=TextPrimary)
                }
                "دوستان و تیم" -> if(club!=null) { SocialPanel(club,progress.riderName) }
                "درگ آنلاین" -> if(club!=null) {
                    OnlineDragPanel(club,progress.riderName)
                }
                "ذخیرهٔ ابری" -> if(club!=null) {
                    Text("نسخهٔ پشتیبان شامل تنظیمات و پیشرفت بازی است. هرکس کد را داشته باشد به ذخیره‌ات دسترسی دارد.",color=TextSecondary)
                    TextButton({secret=!secret}) {Text(if(secret)"پنهان کردن کد" else "نمایش کد خصوصی")}
                    if(secret) SelectionContainer {Text(club.recoveryKey(),color=TrophyGold)}
                    Button({club.cloud("save",progress)},enabled=!club.busy){Text("ذخیره روی سرور")}
                    OutlinedTextField(code,{code=it.trim().take(32)},label={Text("کد بازیابی")},singleLine=true)
                    OutlinedButton({confirm="restore"},enabled=code.length==32 && !club.busy){Text("بازیابی",color=CyberCyan)}
                    TextButton({confirm="delete"},enabled=!club.busy){Text("حذف داده‌های آنلاین")}
                    if(confirm.isNotEmpty()) {
                        Text(if(confirm=="restore") "پیشرفت ذخیره‌شده با پیشرفت فعلی ادغام شود؟" else "ذخیرهٔ ابری و رکوردهای آنلاین حذف شوند؟",color=TrophyGold)
                        Button({club.cloud(confirm,progress,code);confirm=""}){Text("تأیید")}
                    }
                }
            }
            if (club!=null && pane in listOf("ذخیرهٔ ابری","جام هفته")) Text(club.notice,color=CyberCyan)
            TextButton({close()}) { Text("بستن",color=TextSecondary) }
        }
    }
}

@Composable
private fun PrizeWheel(p:PlayerProgress,credit:(Boolean,Int)->Unit) {
    val scope=rememberCoroutineScope()
    val turn=remember { Animatable(0f) }
    var result by remember { mutableIntStateOf(0) }
    Text(if(result>0) "$result سکه" else "▼",color=TrophyGold)
    androidx.compose.foundation.Canvas(Modifier.size(158.dp).graphicsLayer{rotationZ=turn.value}) {
        val ink=android.graphics.Paint(1).apply {color=android.graphics.Color.WHITE;textSize=size.width*0.09f;textAlign=android.graphics.Paint.Align.CENTER}
        prizes.forEachIndexed { i,v ->
            drawArc(if(i%2==0) Color(0xFF146D83) else Color(0xFF803C92),i*60f-120f,60f,true)
            val c=drawContext.canvas.nativeCanvas
            c.save()
            c.rotate(i*60f,center.x,center.y)
            c.drawText(v.toString(),center.x,size.height*0.23f,ink)
            c.restore()
        }
        drawCircle(TrophyGold,size.width*0.07f)
    }
    val ready=p.wheelDay<RewardManager.currentEpochDay()
    Button(onClick={scope.launch {
        val choice=prizes.indices.random()
        turn.animateTo(1440f-60*choice,tween(2200,easing=FastOutSlowInEasing))
        result=prizes[choice]
        credit(true,choice)
    }},enabled=ready && !turn.isRunning && result==0){Text(if(ready)"گردونهٔ رایگان" else "فردا دوباره بچرخان")}
    val available=p.totalLevelsCompleted/3>p.chestCount
    OutlinedButton({credit(false,0)},enabled=available) {
        Text(if(available)"باز کردن صندوق • ۱۲۰ سکه" else "تا صندوق بعدی ${3-p.totalLevelsCompleted%3} برد",color=TextSecondary)
    }
}
