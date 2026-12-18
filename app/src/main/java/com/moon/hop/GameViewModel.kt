package com.moon.hop

import androidx.lifecycle.ViewModel
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.flow.*

// 교재 6.2.1~2 · 화면과 게임 상태를 분리하고 읽기 전용 흐름을 공개한다.
class GameViewModel : ViewModel() {
    private val state = MutableStateFlow(GameUiState())
    val uiState = state.asStateFlow()
    private var save: (Wardrobe) -> Unit = {}

    // AI 활용 · 앱 재실행 때 저장한 옷장과 지갑을 복원한다.
    fun connect(store: WardrobeStore) {
        state.update { it.copy(wardrobe=store.load()) }
        save = store::save
    }

    fun equip(outfit: Outfit) {
        val current = state.value
        if (current.status != Status.SHOP) return
        val next = current.wardrobe.equip(outfit)
        if (next == current.wardrobe) return
        state.value = current.copy(wardrobe=next)
        save(next)
    }
    private val held = mutableIntStateOf(0)
    private var tap = 0
    val direction get() = held.intValue

    fun press(d: Int) {
        held.intValue = d
        tap = d
    }

    fun release(d: Int) {
        if (direction == d) held.intValue = 0
    }

    fun change(status: Status) {
        press(0)
        state.update {
            if (status == Status.READY || status == Status.SHOP || status == Status.PLAYING && it.status != Status.PAUSED)
                GameUiState(status=status, best=it.best, wardrobe=it.wardrobe)
            else it.copy(status=status)
        }
    }

    fun pause() {
        if (state.value.status == Status.PLAYING) change(Status.PAUSED)
    }

    // 교재 6.1.4 응용 · 버튼은 입력을 전달하고 상태 변경은 여기서 처리한다.
    fun advance(dtMs: Long = 16) {
        // 한 프레임보다 짧은 터치도 한 번은 반영한다.
        val d = if (direction == 0) tap else direction
        tap = 0
        val previous = state.value.wardrobe
        state.update { step(it,d,dtMs=dtMs) }
        if (state.value.wardrobe != previous) save(state.value.wardrobe)
    }
}
