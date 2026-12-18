package com.moon.hop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.*

// 모든 좌표는 게임과 같은 360 x 720 기준이다.
// 교재 5.1.2 · 별과 행성의 윤곽을 사각형으로 그린다.
private fun DrawScope.pixel(x: Float,y: Float,w: Float,h: Float,c: Color) {
    drawRect(c,Offset(x.roundToInt().toFloat(),y.roundToInt().toFloat()),Size(w,h))
}

private fun DrawScope.disc(r: Int,c: Color) {
    for (y in -r until r step 2) {
        val w = sqrt((r*r-(y+1)*(y+1)).toFloat()).roundToInt().toFloat()
        pixel(-w,y.toFloat(),w*2,2f,c)
    }
}

private fun DrawScope.cloud(alpha: Float) {
    val shade = Color(0xffbc82ca).copy(alpha=alpha*.65f)
    val glow = Color(0xffffd1bd).copy(alpha=alpha)
    for(i in 0..4) {
        val r = 10 + (i*8)%18
        translate(i*21f,-r*.45f) { disc(r,shade) }
    }
    for(i in 0..4) {
        val r = 8 + (i*8)%18
        translate(i*21f,-r*.45f-6f) { disc(r,glow) }
    }
    pixel(-6f,2f,105f,4f,shade)
    pixel(22f,10f,70f,2f,glow)
}

private fun DrawScope.planet(r:Int, base:Color, light:Color, ring:Boolean) {
    if(ring) rotate(-19f,Offset.Zero) {
        drawOval(light,Offset(-r*1.65f,-r*.35f),Size(r*3.3f,r*.7f),style=Stroke(5f))
    }
    disc(r,base)
    translate(-r*.12f,-r*.12f) { disc(r-4,light) }
    for(i in 0..4) {
        val y=(i-2)*r*.29f
        val w=sqrt(r*r-y*y)*.88f
        pixel(-w,y,w*1.89f,if(i==2) 6f else 3f,base.copy(alpha=.38f))
    }
    if(ring) rotate(-19f,Offset.Zero) {
        drawArc(Color(0xffffeaaa),0f,180f,false,Offset(-r*1.65f,-r*.35f),Size(r*3.3f,r*.7f),style=Stroke(5f))
    }
}

@Composable
fun Sky(s:GameUiState, moving: Boolean) {
    // 도달한 높이뿐 아니라 카메라의 연속 이동량도 반영해 색 전환을 부드럽게 한다.
    // AI 활용 · 카메라 이동량에 따라 하늘 색과 천체 위치를 바꾼다.
    val altitude = if (moving) s.scroll / 6f else 0f
    val sky = ImageBitmap.imageResource(R.drawable.sky)
    Canvas(Modifier.fillMaxSize()) {
        if (altitude<85f) {
            val offset = (size.height*altitude/400f).toInt()
            drawRect(Color(0xff817df9))
            drawImage(sky,dstOffset=IntOffset(0,offset),dstSize=IntSize(size.width.toInt(),size.height.toInt()))
        }
        if(altitude<=0f) return@Canvas
        scale(size.width/360f,size.height/720f,Offset.Zero) {
            fun phase(start:Float,end:Float) = ((altitude-start)/(end-start)).coerceIn(0f,1f)
            val dusk=phase(0f,85f)
            val night=phase(100f,210f)
            val space=phase(230f,340f)
            fun wash(a:Long,b:Long,c:Long,alpha:Float) {
                if(alpha>0) drawRect(Brush.verticalGradient(listOf(Color(a),Color(b),Color(c)),endY=720f),
                    size=Size(360f,720f),alpha=alpha)
            }
            wash(0xff6152bc,0xffff8c9a,0xffffe5a0,dusk)
            wash(0xff11154b,0xff454ba8,0xffd685c2,night)
            wash(0xff080927,0xff242057,0xff553184,space)
            val glow=dusk*(1-night)
            if(glow>0) {
                translate(85f,90f+altitude*2.7f) {
                    disc(51,Color(0xffffb985).copy(alpha=glow*.36f))
                    disc(38,Color(0xffffedac).copy(alpha=glow))
                    for(i in 1..4) pixel(-44f,i*7f,88f,2f,Color(0xffff9d8a).copy(alpha=glow))
                }
                for(i in 0..7) {
                    val x=if(i%2==0) -28f else 297f
                    translate(x,((i*137f+altitude*3.7f)%820)-50) { cloud(glow*.8f) }
                }
            }
            val starAlpha=phase(70f,175f)
            if(starAlpha>0) {
                for(i in 1..116) {
                    val x=((i*157+i*i*13)%359).toFloat()
                    val y=(i*97f+altitude*(.3f+i%3*.4f))%720
                    val c=Color.White.copy(alpha=starAlpha*(.66f+.31f*sin(i+s.tick/21f)))
                    pixel(x,y,2f,2f,c)
                    if(i%11==0) {
                        pixel(x-2,y,6f,1f,c)
                        pixel(x,y-2,1f,6f,c)
                    }
                }
                val t=(s.tick%230)/65f
                if(t<=1) for(i in 0..13) pixel(370-t*420+i*3,65+t*235-i*2,
                    4f,2f,Color(0xffd1fbff).copy(alpha=starAlpha*(1-i/14f)))
            }
            if(night>0) translate(274f,(altitude-100)*2.3f-50) {
                disc(46,Color(0xffe8eaff).copy(alpha=.15f*night))
                disc(35,Color(0xfffff1c7).copy(alpha=night))
                for(i in 1..4) translate(i*9f-24,(i*17%37-19).toFloat()) {
                    disc(3+i,Color(0xffdfbfab).copy(alpha=night*.58f))
                }
            }
            if(altitude>=230f) {
                val drift=(altitude-230)*1.65f
                translate(72f,drift%1000-70) { planet(36,Color(0xffad577e),Color(0xffffae79),true) }
                if(drift>=440) translate(302f,(drift-440)%1000-70) { planet(23,Color(0xff4863ad),Color(0xff73ccdc),false) }
            }
        }
    }
}

