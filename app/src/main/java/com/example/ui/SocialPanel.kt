package com.example.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

@Composable fun SocialPanel(club:Club,name:String){
    var friend by remember{mutableStateOf("")}
    var teamCode by remember{mutableStateOf("")}
    var teamName by remember{mutableStateOf("")}
    val profile=club.socialState
    if(profile!=null){
        Text("کد عمومی راننده",color=TextSecondary)
        SelectionContainer{Text(profile.optString("code"),style=MaterialTheme.typography.headlineMedium,color=CyberCyan)}
        Text("دوستان",color=TextPrimary)
        OutlinedTextField(friend,{friend=it.lowercase().filter{c->c in "0123456789abcdef"}.take(10)},label={Text("کد عمومی دوست")},singleLine=true)
        Button({club.social("friendAdd",name,friend);friend=""},enabled=friend.length==10&&!club.socialBusy){Text("افزودن")}
        val friends=profile.optJSONArray("friends")
        for(i in 0 until (friends?.length()?:0)){
            val f=friends?.optJSONObject(i)?:continue
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Text(f.optString("name"),color=TextPrimary)
                TextButton({club.social("friendRemove",name,f.optString("code"))},enabled=!club.socialBusy){Text("حذف")}
            }
        }
        HorizontalDivider()
        val team=profile.optJSONObject("team")
        if(team!=null){
            Text(team.optString("name"),style=MaterialTheme.typography.titleLarge,color=TrophyGold)
            SelectionContainer{Text(team.optString("code"),color=CyberCyan)}
            val members=team.optJSONArray("members")
            Text("اعضا: "+(members?.length()?:0)+"/۳۰",color=TextSecondary)
            for(i in 0 until (members?.length()?:0))Text(members?.optJSONObject(i)?.optString("name").orEmpty(),color=TextPrimary)
            TextButton({club.social("teamLeave",name)},enabled=!club.socialBusy){Text("خروج از تیم")}
        }else{
            OutlinedTextField(teamName,{teamName=it.take(18)},label={Text("نام تیم")},singleLine=true)
            Button({club.social("teamCreate",name,teamName=teamName)},enabled=teamName.isNotBlank()&&!club.socialBusy){Text("ساخت تیم")}
            OutlinedTextField(teamCode,{teamCode=it.lowercase().filter{c->c in "0123456789abcdef"}.take(10)},label={Text("کد تیم")},singleLine=true)
            OutlinedButton({club.social("teamJoin",name,teamCode)},enabled=teamCode.length==10&&!club.socialBusy){Text("عضویت")}
        }
    }
    TextButton({club.social("profile",name)},enabled=!club.socialBusy){Text("به‌روزرسانی")}
    if(club.socialNotice.isNotBlank())Text(club.socialNotice,color=CyberCyan)
}
