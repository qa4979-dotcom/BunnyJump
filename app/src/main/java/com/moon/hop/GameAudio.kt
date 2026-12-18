package com.moon.hop

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log

enum class Cue(val resource: Int) {
    HOP(R.raw.hop), SPRING(R.raw.spring), PICKUP(R.raw.pickup),
    CRUMBLE(R.raw.crumble), RESCUE(R.raw.rescue), GAME_OVER(R.raw.game_over)
}

// 한 번의 물리 갱신에서 발생한 사건만 재생한다. 재구성으로 소리가 반복되지 않는다.
fun cues(before: GameUiState, after: GameUiState): List<Cue> = buildList {
    if (before.status != Status.PLAYING || before.tick == after.tick) return@buildList
    if (after.status == Status.OVER) {
        add(Cue.GAME_OVER)
        return@buildList
    }
    if (after.coins > before.coins) add(Cue.PICKUP)
    if (before.platforms.any { it.expiresAt != null && it.expiresAt <= after.elapsedMs }) add(Cue.CRUMBLE)
    when {
        after.lives < before.lives -> add(Cue.RESCUE)
        before.vy >= 0 && after.vy < 0 -> add(if (after.vy < -15f) Cue.SPRING else Cue.HOP)
    }
}

// AI 활용 · SoundPool에 짧은 효과음을 미리 읽어 두고 사건별로 재생한다.
class GameAudio(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(6)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val samples = Cue.entries.associateWith { pool.load(context,it.resource,1) }

    var volume = 0f

    fun play(cue: Cue) {
        val stream = pool.play(samples.getValue(cue),volume,volume,1,0,1f)
        if (stream != 0) Log.d("MoonAudio",cue.name)
    }

    fun pause() = pool.autoPause()
    fun release() = pool.release()
}
