package com.moon.hop

import kotlin.math.*
import kotlin.random.Random

enum class Status { READY, PLAYING, PAUSED, OVER }
enum class Kind { GRASS, CLOUD, SPRING }

// 가상 화면 360 x 720. x는 중심, y는 발바닥과 발판 윗면 기준이다.
data class Platform(val x: Float, val y: Float, val kind: Kind = Kind.GRASS,
                    val star: Boolean = false, val dx: Float = 0f, val origin: Float = x)

data class GameUiState(
    val status: Status = Status.READY,
    val x: Float = 180f, val y: Float = 565f, val vy: Float = -13f,
    val facing: Int = 1, val scroll: Float = 0f, val stars: Int = 0,
    val best: Int = 0, val tick: Int = 0, val height: Int = 0,
    val platforms: List<Platform> = listOf(
        Platform(180f,565f), Platform(265f,465f,star=true),
        Platform(144f,365f), Platform(78f,265f,Kind.CLOUD,true,0.55f),
        Platform(207f,165f,Kind.SPRING), Platform(289f,65f,star=true),
        Platform(171f,-35f)
    )
)

fun nextPlatform(top: Platform, random: Random): Platform {
    val delta = random.nextInt(82,131) * if (top.origin < 180) 1 else -1
    val kind = when(random.nextInt(10)) {
        0 -> Kind.SPRING
        1,2 -> Kind.CLOUD
        else -> Kind.GRASS
    }
    return Platform((top.origin+delta).coerceIn(48f,312f),top.y-random.nextInt(90,115),
        kind,random.nextBoolean(),if(kind==Kind.CLOUD) 0.6f else 0f)
}

// 한 단계는 16ms. 최대 점프 높이는 약 147, 이동 거리는 한 단계에 6.
fun step(s: GameUiState, direction: Int, random: Random = Random.Default): GameUiState {
    if (s.status != Status.PLAYING) return s
    val x = (s.x + direction * 6).coerceIn(18f,342f)
    var vy = s.vy + 0.55f
    var y = s.y + vy
    var stars = s.stars
    var height = s.height
    val moved = s.platforms.map { p ->
        val left = max(46f,p.origin-30)
        val right = min(314f,p.origin+30)
        val px = (p.x + p.dx).coerceIn(left,right)
        val dx = if (px == left || px == right) -p.dx else p.dx
        val picked = p.star && abs(x-px)<25 && abs(y-17-(p.y-36))<29
        if (picked) stars++
        if (vy > 0 && s.y <= p.y && y >= p.y && abs(x-px) <= 51) {
            y = p.y
            height = max(height, ((565f + s.scroll - y) / 6).toInt())
            vy = if (p.kind == Kind.SPRING) -18.5f else -13f
        }
        p.copy(x=px,dx=dx,star=p.star && !picked)
    }
    val shift = max(0f,300f-y)
    val platforms = moved.map { it.copy(y=it.y+shift) }.filter { it.y < 720 }.toMutableList()
    while (platforms.last().y > 0) platforms.add(nextPlatform(platforms.last(), random))
    val over = y > 765
    return s.copy(x=x,y=y+shift,vy=vy,scroll=s.scroll+shift,stars=stars,
        facing=if(direction==0) s.facing else direction, tick=s.tick+1,
        height=height, best=max(s.best,height), platforms=platforms,
        status=if(over) Status.OVER else s.status)
}
