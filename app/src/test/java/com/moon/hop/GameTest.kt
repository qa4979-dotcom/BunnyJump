package com.moon.hop

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
import kotlin.math.abs

class GameTest {
    private val play = GameUiState(status=Status.PLAYING)

    @Test fun rescueChargesOnlyOnce() {
        val saved = step(play.copy(stars=5,y=765f,vy=10f),0)
        assertEquals(Status.PLAYING,saved.status)
        assertEquals(2,saved.availableStars)
        assertTrue(saved.vy < 0 && saved.platforms.any { it.y==saved.y && it.x==saved.x })
        assertEquals(Status.OVER,step(saved.copy(y=765f,vy=10f),0).status)
    }

    @Test fun pickupDoesNotRepeat() {
        val s = step(play.copy(x=265f,y=446f,vy=0f),0)
        assertEquals(1,s.stars)
        assertEquals(1,step(s,0).stars)
        assertTrue(s.effects.single().gold)
        var later = s
        repeat(20) { later = step(later,0) }
        assertTrue(later.effects.none { it.gold })
    }

    @Test fun shortTapMovesOnce() {
        val vm = GameViewModel()
        vm.change(Status.PLAYING)
        vm.press(1)
        vm.release(1)
        repeat(2) { vm.advance() }
        assertEquals(186f,vm.uiState.value.x,0.01f)
    }

    @Test fun paused() {
        val s = play.copy(status=Status.PAUSED)
        assertEquals(s, step(s,1))
    }

    @Test fun springOnlyFromAbove() {
        val s = play.copy(y=467f,vy=-5f,platforms=listOf(Platform(180f,465f,Kind.SPRING),Platform(90f,-1f)))
        assertEquals(-4.45f,step(s,0).vy,0.01f)
        assertEquals(-18.5f,step(s.copy(y=463f,vy=5f),0).vy,0.01f)
    }

    @Test fun fallEndsGame() {
        var s = play
        repeat(100) { s=step(s,-1) }
        assertEquals(Status.OVER,s.status)
    }

    @Test fun climb() {
        val rng = Random(7)
        var s = play
        var target = s.platforms[1]
        repeat(5000) {
            val d = if(abs(target.x-s.x)<4) 0 else if(target.x>s.x) 1 else -1
            val old = s
            s = step(s,d,rng)
            assertTrue(s.platforms.size <= 10)
            assertEquals(Status.PLAYING,s.status)
            if(old.vy>0 && s.vy<0) target=s.platforms.first { it.y < s.y-10 }
        }
        assertTrue(s.height>1000)
        assertTrue(s.stars>0)
    }
}
