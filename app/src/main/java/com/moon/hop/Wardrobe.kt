package com.moon.hop

import android.content.SharedPreferences

enum class Outfit(val title: String, val price: Int) {
    CLASSIC("빨간 목도리",0),
    SPROUT("새싹 탐험가",3),
    BERRY("딸기 모자",8),
    WIZARD("별빛 마법사",15),
    ROYAL("달나라 왕자",25)
}

data class Wardrobe(
    val balance: Int = 0,
    val owned: Set<Outfit> = setOf(Outfit.CLASSIC),
    val wearing: Outfit = Outfit.CLASSIC
) {
    // AI 활용 · 이미 구매한 옷은 무료로 입고 잔액이 충분할 때만 새 옷을 구매한다.
    fun equip(item: Outfit): Wardrobe {
        if (item in owned) return copy(wearing=item)
        if (balance < item.price) return this
        return copy(balance=balance-item.price, owned=owned+item, wearing=item)
    }
}

// 금화 잔액과 옷장을 한 번에 저장한다. 앱 데이터 삭제 시 초기화된다.
// AI 활용 · 교재 6장 이후의 로컬 저장 기능을 적용해 앱을 닫아도 구매 내역을 유지한다.
class WardrobeStore(private val prefs: SharedPreferences) {
    fun load(): Wardrobe {
        val names = prefs.getStringSet("owned",emptySet()).orEmpty()
        val owned = Outfit.entries.filter { it.name in names }.toSet() + Outfit.CLASSIC
        val wearing = owned.find { it.name == prefs.getString("wearing",null) } ?: Outfit.CLASSIC
        return Wardrobe(prefs.getInt("balance",0).coerceAtLeast(0),owned,wearing)
    }

    fun save(w: Wardrobe) {
        prefs.edit().putInt("balance",w.balance)
            .putStringSet("owned",w.owned.map { it.name }.toSet())
            .putString("wearing",w.wearing.name).apply()
    }
}
