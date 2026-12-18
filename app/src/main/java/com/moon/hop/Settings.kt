package com.moon.hop

import android.content.SharedPreferences
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt

data class GameSettings(
    val music: Int = 55,
    val effects: Int = 72,
    val buttonSize: Int = 82,
    val movingSky: Boolean = true
) {
    fun save(prefs: SharedPreferences) {
        prefs.edit().putInt("music",music).putInt("effects",effects)
            .putInt("buttons",buttonSize).putBoolean("movingSky",movingSky).apply()
    }

    companion object {
        fun load(prefs: SharedPreferences): GameSettings {
            val defaults = GameSettings()
            return GameSettings(
                prefs.getInt("music",defaults.music).coerceIn(0,100),
                prefs.getInt("effects",defaults.effects).coerceIn(0,100),
                prefs.getInt("buttons",defaults.buttonSize).takeIf { it in listOf(68,82,98) } ?: defaults.buttonSize,
                prefs.getBoolean("movingSky",defaults.movingSky)
            )
        }
    }
}

@Composable
private fun Volume(title:String, value:Int, update:(Int)->Unit) {
    Row(Modifier.fillMaxWidth(),Arrangement.SpaceBetween,Alignment.CenterVertically) {
        Label(title,17)
        Label(if(value==0) "음소거" else "$value%",16)
    }
    Slider(value=value.toFloat(),onValueChange={ update(it.roundToInt()) },
        valueRange=0f..100f,modifier=Modifier.semantics { contentDescription=title },
        colors=SliderDefaults.colors(thumbColor=plum,activeTrackColor=Color(0xffe4718c),
            inactiveTrackColor=Color(0xffe5d4ca)))
}

@Composable
fun SettingsDialog(current:GameSettings, dismiss:()->Unit, apply:(GameSettings)->Unit) {
    var draft by remember { mutableStateOf(current) }
    val edge = RoundedCornerShape(22.dp)
    Dialog(onDismissRequest=dismiss) {
        Column(Modifier.fillMaxWidth().background(cream,edge).border(3.dp,plum,edge)
            .verticalScroll(rememberScrollState()).padding(20.dp)) {
            Row(Modifier.fillMaxWidth(),Arrangement.SpaceBetween,Alignment.CenterVertically) {
                Label("게임 설정",25)
                TextButton(onClick={ draft=GameSettings() }) { Label("기본값 복원",14) }
            }
            Spacer(Modifier.height(12.dp))
            Volume("배경음악",draft.music) { draft=draft.copy(music=it) }
            Volume("효과음",draft.effects) { draft=draft.copy(effects=it) }
            HorizontalDivider(color=Color(0xffdcc8bc))
            Spacer(Modifier.height(16.dp))
            Label("이동 버튼 크기",17)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                for((name,dp) in listOf("작게" to 68,"보통" to 82,"크게" to 98)) {
                    val active = dp==draft.buttonSize
                    Tile(name,Modifier.weight(1f).semantics { selected=active },
                        if(active) Color(0xffffdb79) else Color.White,15) { draft=draft.copy(buttonSize=dp) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(),Arrangement.SpaceBetween,Alignment.CenterVertically) {
                Label("배경 움직임",17)
                Switch(checked=draft.movingSky,onCheckedChange={ draft=draft.copy(movingSky=it) },
                    modifier=Modifier.semantics { contentDescription="배경 움직임" },
                    colors=SwitchDefaults.colors(checkedTrackColor=plum,checkedThumbColor=pink))
            }
            Text(if(draft.movingSky) "높이에 따라 하늘이 바뀌어요." else "낮 하늘로 고정돼요.",
                color=plum,style=MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Tile("취소",Modifier.weight(1f),Color.White,17,dismiss)
                Tile("저장",Modifier.weight(1f),pink,17) { apply(draft) }
            }
        }
    }
}
