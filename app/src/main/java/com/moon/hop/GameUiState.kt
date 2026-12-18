package com.moon.hop

import kotlin.math.*
import kotlin.random.Random

enum class Status { READY, PLAYING, PAUSED, OVER, SHOP }
enum class Kind { GRASS, CLOUD, SPRING }
data class Burst(val x:Float, val y:Float, val age:Int = 0, val gold:Boolean = false)

// 가상 화면 360 x 720. x는 중심, y는 발바닥과 발판 윗면 기준이다.
data class Platform(val x: Float, val y: Float, val kind: Kind = Kind.GRASS,
                    val coin: Boolean = false, val dx: Float = 0f, val origin: Float = x,
                    val width: Float = 84f, val expiresAt: Long? = null)

// 교재 6.2.2 · 한 시점의 화면 데이터를 하나의 상태로 묶는다.
data class GameUiState(
    val status: Status = Status.READY,
    val x: Float = 180f, val y: Float = 565f, val vy: Float = -13f,
    val facing: Int = 1, val scroll: Float = 0f, val coins: Int = 0,
    val best: Int = 0, val tick: Int = 0, val height: Int = 0,
    val lives: Int = 3, val rescueTicks: Int = 0,
    val wardrobe: Wardrobe = Wardrobe(),
    val elapsedMs: Long = 0,
    val effects: List<Burst> = emptyList(),
    val platforms: List<Platform> = listOf(
        Platform(180f,565f), Platform(265f,465f,coin=true),
        Platform(144f,365f), Platform(78f,265f,Kind.CLOUD,true,0.55f),
        Platform(207f,165f,Kind.SPRING), Platform(289f,65f,coin=true),
        Platform(171f,-35f)
    )
) {
    val level get() = difficulty(elapsedMs) + 1
}

fun difficulty(ms: Long) = (ms / 10000).coerceAtMost(6).toInt()

// AI 활용 · 진행 시간에 맞춰 폭과 간격을 바꾸되 일반 점프 범위를 고려한다.
fun nextPlatform(top: Platform, random: Random, stage: Int): Platform {
    // 이동 발판 두 개가 반대쪽 끝에 있어도 보통 점프로 건널 수 있게 제한한다.
    val delta = random.nextInt(82+7*stage,131+2*stage) * if (top.origin < 180) 1 else -1
    val roll = random.nextInt(100)
    val kind = when {
        roll < 10 -> Kind.SPRING
        roll < 30+5*stage -> Kind.CLOUD
        else -> Kind.GRASS
    }
    val gap = random.nextInt(90+5*stage,115+3*stage)
    return Platform((top.origin+delta).coerceIn(48f,312f),top.y-gap,
        kind,random.nextBoolean(),if(kind==Kind.CLOUD) 0.6f+stage*0.18f else 0f,
        width=84f-stage*6)
}

// delay(16)은 대기 요청값이다. 한 단계의 가로 이동량은 6, 일반 점프 높이는 약 147이다.
// AI 활용 · 매 갱신마다 중력과 이동을 계산하고 낙하 중 발판 윗면 통과를 검사한다.
fun step(s: GameUiState, direction: Int, random: Random = Random.Default, dtMs: Long = 16): GameUiState {
    if (s.status != Status.PLAYING) return s
    val now = s.elapsedMs + dtMs
    val stage = difficulty(now)
    val x = (s.x + direction * 6).coerceIn(23f,337f)
    val effects = s.effects.filter { it.age < 18 }.map { it.copy(age=it.age+1) }.toMutableList()
    var vy = s.vy + 0.55f
    var y = s.y + vy
    var coins = s.coins
    var height = s.height
    // 맨 아래부터 하나씩 제거한다. 사라진 발판은 같은 프레임부터 착지할 수 없다.
    val moved = s.platforms.mapNotNull { p ->
        if (p.expiresAt != null && now >= p.expiresAt) {
            effects.add(Burst(p.x,p.y))
            return@mapNotNull null
        }
        val range = if(p.width < 84f) 20f else 30f
        val left = max(46f,p.origin-range)
        val right = min(314f,p.origin+range)
        val px = (p.x + p.dx).coerceIn(left,right)
        val dx = if (px == left || px == right) -p.dx else p.dx
        val picked = p.coin && abs(x-px)<25 && abs(y-17-(p.y-36))<29
        if (picked) {
            coins++
            effects.add(Burst(px,p.y-36,gold=true))
        }
        if (vy > 0 && s.y <= p.y && y >= p.y && abs(x-px) <= p.width/2 + 9) {
            y = p.y
            height = max(height, ((565f + s.scroll - y) / 6).toInt())
            vy = if (p.kind == Kind.SPRING) -18.5f else -13f
            effects.add(Burst(x,y,gold=p.kind==Kind.SPRING))
        }
        p.copy(x=px,dx=dx,coin=p.coin && !picked)
    }
    val shift = max(0f,300f-y)
    val platforms = moved.map { it.copy(y=it.y+shift) }.filter { it.y < 720 }.toMutableList()
    while (platforms.last().y > 0) platforms.add(nextPlatform(platforms.last(), random, stage))
    // AI 활용 · 아래쪽 발판부터 소멸 시각을 달리 정해 동시에 없어지지 않게 한다.
    if (stage >= 3) {
        // 연속 등반 중에도 화면 밖으로 사라지기 전에 아래쪽 발판부터 무너진다.
        val lifetime = 2100L - (stage-3)*350
        var deadline = now + lifetime
        for (i in platforms.indices) {
            val p = platforms[i]
            if (p.y < 400f && i != 0 || p.y < 300f) break
            if (p.expiresAt == null) platforms[i] = p.copy(expiresAt=deadline)
            deadline = max(deadline, platforms[i].expiresAt!! + 500)
        }
    }
    // 목숨만 차감하고 이번 판에 모은 금화는 보존한다.
    if (y > 765 && s.lives > 1) {
        val safe = platforms.filter { it.expiresAt == null && it.y > 0 }.minBy { abs(it.y-490f) }
        return s.copy(x=safe.x, y=safe.y, vy=-13f, platforms=platforms,
            elapsedMs=now,
            tick=s.tick+1, lives=s.lives-1, rescueTicks=60,
            effects=listOf(Burst(safe.x,safe.y,gold=true)))
    }
    val over = y > 765
    val wallet = if (coins == s.coins) s.wardrobe
        else s.wardrobe.copy(balance=s.wardrobe.balance + (coins-s.coins))
    return s.copy(x=x,y=y+shift,vy=vy,scroll=s.scroll+shift,coins=coins,
        wardrobe=wallet, lives=if(over) 0 else s.lives,
        elapsedMs=now,
        facing=if(direction==0) s.facing else direction, tick=s.tick+1,
        height=height, best=max(s.best,height), platforms=platforms,
        effects=effects.map { it.copy(y=it.y+shift) },
        rescueTicks=max(0,s.rescueTicks-1),
        status=if(over) Status.OVER else s.status)
}
