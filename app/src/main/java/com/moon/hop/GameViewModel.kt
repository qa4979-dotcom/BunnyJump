package com.moon.hop

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.*

class GameViewModel : ViewModel() {
    private val state = MutableStateFlow(GameUiState())
    val uiState = state.asStateFlow()
    var direction = 0

    fun change(status: Status) {
        direction = 0
        state.update {
            if (status == Status.READY || status == Status.PLAYING && it.status != Status.PAUSED)
                GameUiState(status=status, best=it.best)
            else it.copy(status=status)
        }
    }

    fun pause() {
        if (state.value.status == Status.PLAYING) change(Status.PAUSED)
    }

    fun advance() { state.update { step(it,direction) } }
}
