package com.moon.hop

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import android.media.MediaPlayer
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

class MainActivity : ComponentActivity() {
    private val game by viewModels<GameViewModel>()
    private var music: MediaPlayer? = null
    private lateinit var effects: GameAudio
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        music = MediaPlayer.create(this, R.raw.moon_hop)?.apply {
            isLooping = true
            setVolume(0.55f, 0.55f)
        }
        effects = GameAudio(this)
        setContent { MaterialTheme { GameScreen(game, music, effects) } }
    }
    override fun onPause() {
        effects.pause()
        music?.takeIf { it.isPlaying }?.pause()
        game.pause()
        super.onPause()
    }
    override fun onDestroy() {
        effects.release()
        music?.release()
        music = null
        super.onDestroy()
    }
}

private val plum = Color(0xff472551)
private val cream = Color(0xfffff6df)
private val pink = Color(0xffffafad)

@Composable
private fun Label(text:String, size:Int, modifier:Modifier=Modifier, color:Color=plum) {
    Text(text, modifier, color=color, fontSize=size.sp, fontWeight=FontWeight.Black,
        style=TextStyle(shadow=Shadow(if(color==plum) Color.White else plum,Offset(0f,5f))))
}

@Composable
private fun Tile(text:String, modifier:Modifier=Modifier, color:Color=cream,
                 size:Int=21, action:(()->Unit)?=null) {
    val shape = RoundedCornerShape(15.dp)
    Box(modifier.background(plum,shape).padding(bottom=5.dp)
        .clip(shape).background(color).border(3.dp,plum,shape)
        .then(if(action!=null) Modifier.clickable(onClick=action) else Modifier)
        .padding(horizontal=14.dp,vertical=9.dp),contentAlignment=Alignment.Center) {
        Label(text,size)
    }
}

@Composable
fun GameScreen(game: GameViewModel, music: MediaPlayer?, effects: GameAudio) {
    val s by game.uiState.collectAsState()
    var sound by rememberSaveable { mutableStateOf(true) }
    var fx by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(s.status, sound) {
        if (s.status == Status.PLAYING && sound) {
            music?.start()
            Log.d("MoonAudio","BGM")
        } else {
            music?.takeIf { it.isPlaying }?.pause()
            if (s.status == Status.OVER || s.status == Status.READY) music?.seekTo(0)
        }
    }
    LaunchedEffect(s.status) {
        if (s.status == Status.PAUSED || s.status == Status.READY) effects.pause()
        if (s.status != Status.PLAYING) return@LaunchedEffect
        if (fx && game.uiState.value.tick == 0) effects.play(Cue.HOP)
        Log.d("GameLoop","start tick=${s.tick}")
        try {
            var previous = android.os.SystemClock.elapsedRealtime()
            while(isActive) {
                val now = android.os.SystemClock.elapsedRealtime()
                val before = game.uiState.value
                game.advance(now-previous)
                if (fx) cues(before,game.uiState.value).forEach(effects::play)
                previous = now
                delay(16)
            }
        } finally {
            Log.d("GameLoop","stop tick=${game.uiState.value.tick} status=${game.uiState.value.status}")
        }
    }
    BackHandler(s.status != Status.READY) {
        if(s.status == Status.PLAYING) game.pause() else game.change(Status.READY)
    }
    Box(Modifier.fillMaxSize()) {
        Sky(s)
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            GameCanvas(s)
            if(s.status == Status.READY) {
                Row(Modifier.align(Alignment.TopStart).padding(14.dp),Arrangement.spacedBy(6.dp)) {
                    Tile(if(sound) "♫ 음악 ON" else "♫ 음악 OFF",size=14) { sound = !sound }
                    Tile(if(fx) "효과음 ON" else "효과음 OFF",size=14) { fx = !fx }
                }
                Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(1.5f))
                    Label("토끼는",32)
                    Label("달에 가고 싶어",40,color=Color.White)
                    Spacer(Modifier.weight(4f))
                    Label("최고 기록   ${s.best} m",19)
                    Spacer(Modifier.height(12.dp))
                    Tile("게임 시작",Modifier.width(208.dp),pink,25) { game.change(Status.PLAYING) }
                    Spacer(Modifier.height(18.dp))
                    Label("자동 점프  ·  ◀ ▶ 를 꾹 눌러 이동",15)
                    Label("별 3개를 모으면 떨어져도 한 번 더!",14)
                    Spacer(Modifier.weight(1.3f))
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(14.dp),Arrangement.SpaceBetween,Alignment.CenterVertically) {
                    Tile("★ ${s.availableStars}",color=if(s.availableStars>=3) Color(0xffffdc73) else cream,size=17)
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Label("${s.height} m",27,color=Color.White)
                        Label("Lv. ${s.level}",15,color=Color.White)
                    }
                    Tile("Ⅱ") { game.pause() }
                }
                if(s.status == Status.PLAYING) {
                    if(s.rescueTicks>0) Tile("★ −3   다시 점프!",Modifier.align(Alignment.Center).offset(y=(-95).dp),size=16)
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
                        Arrangement.SpaceBetween) {
                        for(d in listOf(-1,1)) {
                            Tile(if(d<0) "◀" else "▶",Modifier.size(82.dp).pointerInput(d) {
                                detectTapGestures(onPress={
                                    game.press(d)
                                    try { tryAwaitRelease() }
                                    finally { game.release(d) }
                                })
                            },color=if(game.direction==d) pink else cream,size=32)
                        }
                    }
                } else {
                    val paused = s.status == Status.PAUSED
                    Box(Modifier.fillMaxSize().background(plum.copy(alpha=0.48f)),Alignment.Center) {
                        Column(Modifier.background(cream,RoundedCornerShape(24.dp))
                            .border(3.dp,plum,RoundedCornerShape(24.dp)).padding(26.dp),
                            horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.spacedBy(14.dp)) {
                            Label(if(paused) "잠깐 쉬기" else "점프 종료!",28)
                            Label("${s.height} m   ·   최고 ${s.best} m",18)
                            Label("별 ${s.stars}개 수집   ·   구조 ${s.rescues}회",15)
                            Tile(if(sound) "♫ 음악 켜짐" else "♫ 음악 꺼짐",
                                Modifier.width(190.dp),size=16) { sound = !sound }
                            Tile(if(fx) "효과음 켜짐" else "효과음 꺼짐",
                                Modifier.width(190.dp),size=16) { fx = !fx }
                            Tile(if(paused) "계속하기" else "다시하기",Modifier.width(190.dp),pink) {
                                game.change(Status.PLAYING)
                            }
                            Tile("처음으로",Modifier.width(190.dp)) { game.change(Status.READY) }
                        }
                    }
                }
            }
        }
    }
}
