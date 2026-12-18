package com.moon.hop

import androidx.lifecycle.ViewModel
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.flow.*

class GameViewModel : ViewModel() {
    private val state = MutableStateFlow(GameUiState())
    val uiState = state.asStateFlow()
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
            if (status == Status.READY || status == Status.PLAYING && it.status != Status.PAUSED)
                GameUiState(status=status, best=it.best)
            else it.copy(status=status)
        }
    }

    fun pause() {
        if (state.value.status == Status.PLAYING) change(Status.PAUSED)
    }

    fun advance(dtMs: Long = 16) {
        // 한 프레임보다 짧은 터치도 한 번은 반영한다.
        val d = if (direction == 0) tap else direction
        tap = 0
        state.update { step(it,d,dtMs=dtMs) }
    }
}
