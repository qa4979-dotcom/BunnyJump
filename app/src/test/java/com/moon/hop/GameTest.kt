package com.moon.hop

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
import kotlin.math.abs

class GameTest {
    private val play = GameUiState(status=Status.PLAYING)

    @Test fun soundsFollowEventsOnce() {
        val land = play.copy(y=564f,vy=2f)
        val bounce = step(land,0)
        assertEquals(listOf(Cue.HOP),cues(land,bounce))
        assertTrue(cues(bounce,step(bounce,0)).isEmpty())
        val spring = land.copy(platforms=land.platforms.map { it.copy(kind=Kind.SPRING) })
        assertEquals(listOf(Cue.SPRING),cues(spring,step(spring,0)))
        val fall = play.copy(y=765f,vy=10f)
        assertEquals(listOf(Cue.GAME_OVER),cues(fall,step(fall,0)))
        val save = fall.copy(stars=3)
        assertEquals(listOf(Cue.RESCUE),cues(save,step(save,0)))
        val star = play.copy(x=265f,y=446f,vy=0f)
        assertEquals(listOf(Cue.PICKUP),cues(star,step(star,0)))
        val late = step(play,0,dtMs=30000)
        assertEquals(listOf(Cue.CRUMBLE),cues(late,step(late,0,dtMs=2100)))
    }

    @Test fun difficultyOnlyChangesNewPlatforms() {
        val late = step(play.copy(elapsedMs=60000),0)
        assertEquals(7,late.level)
        assertEquals(84f,late.platforms.first().width,0f)
        val rng = Random(19)
        var top = play.platforms.last()
        repeat(1000) {
            val p = nextPlatform(top,rng,6)
            assertEquals(48f,p.width,0f)
            assertTrue(top.y-p.y in 120f..132f)
            assertTrue(abs(p.origin-top.origin)<=142f)
            top = p
        }
    }

    @Test fun disappearingPlatformsPauseAndExpireInOrder() {
        val early = step(play,0,dtMs=29999)
        assertTrue(early.platforms.all { it.expiresAt==null })
        val late = step(early,0,dtMs=1)
        val frozen = late.copy(status=Status.PAUSED)
        assertEquals(frozen,step(frozen,0,dtMs=60000))
        val expired = step(late.copy(y=564f,vy=2f),0,dtMs=2100)
        assertTrue(expired.vy>0)
        assertEquals(465f,expired.platforms.first().y,0f)
        assertEquals(365f,step(expired,0,dtMs=500).platforms.first().y,0f)
    }

    @Test fun narrowPlatformHasNarrowCollision() {
        val s = play.copy(y=564f,vy=2f,x=218f)
        assertTrue(step(s,0).vy<0)
        val narrow = s.platforms.map { it.copy(width=48f) }
        assertTrue(step(s.copy(platforms=narrow),0).vy>0)
    }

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
