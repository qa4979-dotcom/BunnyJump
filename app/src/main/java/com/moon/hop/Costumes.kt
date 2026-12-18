package com.moon.hop

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.IntSize

// 같은 픽셀 도안을 미리보기, 시작 화면, 실제 점프에 공통으로 사용한다.
// AI 활용 · 문자별 색상을 지정한 모자 도안을 토끼 머리 위에 겹친다.
private val hats = mapOf(
    Outfit.SPROUT to listOf(
        "         #### ",
        " ####   #lll# ",
        "#lllg# #llgg# ",
        "#gggl##gggg#  ",
        " ####gg####   ",
        "     #g#      ",
        "   ###g###    ",
        "  #llggggg#   ",
        " #ggggggggg#  ",
        "  #########   "),
    Outfit.BERRY to listOf(
        "     #g#      ",
        "  ###ggg###   ",
        " #ggggggggg#  ",
        "  #rrggrrr#   ",
        " #pprrrryrr#  ",
        "#pprryrrrrrr# ",
        "#rryrrrrryrr# ",
        "#rrrrryrrrrr# ",
        " #ppppppppp#  ",
        "  #########   "),
    Outfit.WIZARD to listOf(
        "     #####      ",
        "    #vvuuy#     ",
        "   #vvuu# y     ",
        "   #vuuu#       ",
        "  #vvuyuu#      ",
        "  #uuyyyu#      ",
        " #uuuuyuuu#     ",
        " #yyyyyyyy#     ",
        "##vvvvvvvvv###  ",
        "#uuuuuuuuuuuuu# ",
        "  ############  "),
    Outfit.ROYAL to listOf(
        "      #      ",
        "     #y#     ",
        " #   #y#   # ",
        "#y# #ywy# #y#",
        "#yy#yyyyy#yy#",
        " #yyyyyyyyy# ",
        " #yyybbbyyy# ",
        " #ooybbbyoo# ",
        " #yyyyyyyyy# ",
        "  #########  ")
)

// 교재 5.1.3~4 · 같은 이미지를 좌표와 배율만 바꾸어 재사용한다.
fun DrawScope.rabbit(image: ImageBitmap, outfit: Outfit, x: Float, y: Float, w: Float, h: Float) {
    translate(x,y) {
        scale(w/32,h/32,Offset.Zero) {
            drawImage(image,dstSize=IntSize(32,32),filterQuality=FilterQuality.None)
            val art = hats[outfit] ?: return@scale
            art.forEachIndexed { j,row -> row.forEachIndexed { i,p ->
                val c = when(p) {
                    '#' -> Color(0xff3b2043)
                    'l' -> Color(0xffc7fc66)
                    'g' -> Color(0xff44bc70)
                    'p' -> Color(0xffff99b0)
                    'r' -> Color(0xffea334e)
                    'v' -> Color(0xffbb93ff)
                    'u' -> Color(0xff633ec4)
                    'y' -> Color(0xffffd752)
                    'o' -> Color(0xffea901d)
                    'b' -> Color(0xff339aeb)
                    else -> Color.White
                }
                if (p!=' ') drawRect(c,Offset(15f+i,10f-art.size+j),Size(1.04f,1.04f))
            } }
        }
    }
}
