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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

// 교재 1.2 · setContent에서 Compose 화면을 시작한다. 교재 응용 코드도 AI와 함께 작성했다.
class MainActivity : ComponentActivity() {
    private val game by viewModels<GameViewModel>()
    private var music: MediaPlayer? = null
    private lateinit var effects: GameAudio
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        game.connect(WardrobeStore(getSharedPreferences("wardrobe",MODE_PRIVATE)))
        // AI 활용 · MediaPlayer로 BGM을 반복 재생하고 종료할 때 자원을 해제한다.
        music = MediaPlayer.create(this, R.raw.moon_hop)?.apply {
            isLooping = true
        }
        effects = GameAudio(this)
        setContent { MaterialTheme { GameScreen(game, music, effects) } }
    }
    // AI 활용 · 다른 앱으로 넘어가면 소리와 물리 갱신을 함께 멈춘다.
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

internal val plum = Color(0xff472551)
internal val cream = Color(0xfffff6df)
internal val pink = Color(0xffffafad)

@Composable
internal fun Label(text:String, size:Int, modifier:Modifier=Modifier, color:Color=plum) {
    // 교재 3.1 · 높이와 버튼 문구의 글자 모양을 통일한다.
    Text(text, modifier, color=color, fontSize=size.sp, fontWeight=FontWeight.Black,
        style=TextStyle(shadow=Shadow(if(color==plum) Color.White else plum,Offset(0f,5f))))
}

@Composable
internal fun Tile(text:String, modifier:Modifier=Modifier, color:Color=cream,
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
    // 교재 6.2.2 · StateFlow를 Compose 상태로 읽어 화면에 반영한다.
    val s by game.uiState.collectAsState()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings",0) }
    var settings by remember { mutableStateOf(GameSettings.load(prefs)) }
    // 교재 6.1.3 · 설정창을 열었는지 기억한다.
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val fx = settings.effects > 0
    SideEffect { effects.volume = settings.effects / 100f }
    // 교재 5.3.1 응용 · 상태나 음악 음량이 바뀌면 재생 조건을 다시 확인한다.
    LaunchedEffect(s.status, settings.music) {
        val volume = settings.music / 100f
        music?.setVolume(volume,volume)
        if (s.status == Status.PLAYING && volume > 0) {
            music?.start()
            Log.d("MoonAudio","BGM")
        } else {
            music?.takeIf { it.isPlaying }?.pause()
            if (s.status == Status.OVER || s.status == Status.READY) music?.seekTo(0)
        }
    }
    // 교재 5.3.2 · 상태가 바뀌면 이전 루프를 취소하고 플레이 중에만 반복한다.
    LaunchedEffect(s.status) {
        if (s.status == Status.PAUSED || s.status == Status.READY) effects.pause()
        if (s.status != Status.PLAYING) return@LaunchedEffect
        if (fx && game.uiState.value.tick == 0) effects.play(Cue.HOP)
        Log.d("GameLoop","start tick=${s.tick}")
        try {
            // AI 활용 · 단조 시계의 차이로 실제 진행 시간을 구해 일시정지 시간을 제외한다.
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
    if (showSettings) {
        SettingsDialog(settings, { showSettings=false }) {
            settings=it
            it.save(prefs)
            showSettings=false
        }
    }
    BackHandler(!showSettings && s.status != Status.READY) {
        if(s.status == Status.PLAYING) game.pause() else game.change(Status.READY)
    }
    // 교재 2.1.3 · 배경, 토끼와 발판, 조작 버튼을 차례로 겹친다.
    Box(Modifier.fillMaxSize()) {
        Sky(s, settings.movingSky)
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (s.status == Status.SHOP) {
                Shop(s.wardrobe,game::equip,{ game.change(Status.PLAYING) }) { game.change(Status.READY) }
                return@Box
            }
            GameCanvas(s)
            if(s.status == Status.READY) {
                Tile("⚙ 설정",Modifier.align(Alignment.TopStart).padding(14.dp),size=17) { showSettings=true }
                Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally) {
                    Spacer(Modifier.fillMaxHeight(.15f))
                    Label("토끼는",32)
                    Label("달에 가고 싶어",40,color=Color.White)
                }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxHeight(.38f),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceEvenly) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Label("최고  ${s.best} m    ",17)
                        Gold(s.wardrobe.balance)
                    }
                    Tile("게임 시작",Modifier.width(214.dp),pink,23) { game.change(Status.PLAYING) }
                    Tile("코스튬 상점",Modifier.width(214.dp),Color(0xffffdf83),18) { game.change(Status.SHOP) }
                    Label("목숨 3개  ·  ◀ ▶ 를 꾹 눌러 이동",14)
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(14.dp),Arrangement.SpaceBetween,Alignment.CenterVertically) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Label("♥".repeat(s.lives)+"♡".repeat(3-s.lives),21,color=Color(0xffff4264))
                        Gold(s.coins)
                    }
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Label("${s.height} m",27,color=Color.White)
                        Label("Lv. ${s.level}",15,color=Color.White)
                    }
                    Tile("Ⅱ") { game.pause() }
                }
                if(s.status == Status.PLAYING) {
                    if(s.rescueTicks>0) Tile("남은 목숨  ${s.lives}개",Modifier.align(Alignment.Center).offset(y=(-95).dp),size=16)
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
                        Arrangement.SpaceBetween) {
                        for(d in listOf(-1,1)) {
                            Tile(if(d<0) "◀" else "▶",Modifier.size(settings.buttonSize.dp).pointerInput(d) {
                                // AI 활용 · 손을 떼거나 터치가 취소될 때 이동 입력을 해제한다.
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
                            .border(3.dp,plum,RoundedCornerShape(24.dp)).verticalScroll(rememberScrollState()).padding(22.dp),
                            horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.spacedBy(14.dp)) {
                            Label(if(paused) "잠깐 쉬기" else "점프 종료!",28)
                            Label("${s.height} m   ·   최고 ${s.best} m",18)
                            Label("이번 판 +${s.coins}   ·   보유 금화 ${s.wardrobe.balance}개",15)
                            Tile("⚙ 설정",Modifier.width(190.dp),size=16) { showSettings=true }
                            Tile(if(paused) "계속하기" else "다시하기",Modifier.width(190.dp),pink) {
                                game.change(Status.PLAYING)
                            }
                            if(!paused) Tile("코스튬 상점",Modifier.width(190.dp),Color(0xffffdf83),17) { game.change(Status.SHOP) }
                            Tile("처음으로",Modifier.width(190.dp)) { game.change(Status.READY) }
                        }
                    }
                }
            }
        }
    }
}
