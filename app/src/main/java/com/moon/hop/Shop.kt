package com.moon.hop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
fun Gold(amount: Int) {
    Row(Modifier.background(cream,RoundedCornerShape(12.dp)).border(2.dp,plum,RoundedCornerShape(12.dp))
        .padding(horizontal=9.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically) {
        Canvas(Modifier.size(19.dp).semantics { contentDescription="금화" }) {
            translate(center.x,center.y) { scale(size.width/18f,Offset.Zero) { coin() } }
        }
        Spacer(Modifier.width(5.dp))
        Label(amount.toString(),16)
    }
}

@Composable
fun Shop(w: Wardrobe, equip: (Outfit)->Unit, start: ()->Unit, home: ()->Unit) {
    val bunny = ImageBitmap.imageResource(R.drawable.bunny)
    // 교재 6.1.3 · 미리 보는 옷과 실제 착용한 옷을 구분한다.
    var item by rememberSaveable { mutableStateOf(w.wearing) }
    val owned = item in w.owned
    val active = item == w.wearing
    val affordable = w.balance >= item.price
    val edge = RoundedCornerShape(16.dp)
    // 교재 2.1.1~2 · 상점은 세로로, 코스튬 목록은 가로로 배치한다.
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(),Arrangement.SpaceBetween,Alignment.CenterVertically) {
            Tile("◀ 홈",size=16,action=home)
            Gold(w.balance)
        }
        Label("코스튬 상점",29,color=Color.White)
        Canvas(Modifier.size(210.dp)) {
            drawCircle(cream.copy(alpha=.6f))
            val side = size.width*.8f
            rabbit(bunny,item,side/8,side/8,side,side)
        }
        Column(Modifier.widthIn(max=430.dp).fillMaxWidth().background(cream,edge)
            .border(3.dp,plum,edge).padding(12.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Label(item.title,22)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                Outfit.entries.forEach { choice ->
                    val selected = item==choice
                    Column(Modifier.weight(1f).background(if(selected) pink else Color(0xffffe9ca),edge)
                        .border(if(selected) 3.dp else 1.dp,plum,edge)
                        .clickable { item=choice }.semantics { contentDescription=choice.title }
                        .padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Canvas(Modifier.fillMaxWidth(.88f).aspectRatio(1f)) {
                            rabbit(bunny,choice,0f,0f,size.width,size.height)
                        }
                        Label(when(choice) {
                            w.wearing -> "착용"
                            in w.owned -> "보유"
                            else -> "${choice.price}개"
                        },12)
                    }
                }
            }
            val caption = when {
                active -> "착용 중"
                owned -> "갈아입기"
                !affordable -> "금화 ${item.price-w.balance}개 부족"
                else -> "금화 ${item.price}개로 구매하고 착용"
            }
            val enabled = !active && (owned || affordable)
            Tile(caption,Modifier.fillMaxWidth(),if(enabled) Color(0xffffd664) else Color(0xffe4ddea),16,
                if(enabled) ({ equip(item) }) else null)
            Label(if(active) "금화는 게임에서 모을 수 있어요" else "미리보기  ·  현재 착용한 옷은 ${w.wearing.title}",13)
        }
        Tile("게임 시작",Modifier.width(214.dp),pink,21,action=start)
    }
}
