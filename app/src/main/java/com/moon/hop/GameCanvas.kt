package com.moon.hop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.*
import kotlin.math.*

private val ink = Color(0xff48274d)
private fun DrawScope.block(x:Int,y:Int,w:Int,h:Int,c:Color) =
    drawRect(c,Offset(x.toFloat(),y.toFloat()),Size(w.toFloat(),h.toFloat()))

private fun DrawScope.island(kind: Kind) {
    val cloud = kind == Kind.CLOUD
    val edge = if(cloud) Color(0xff394697) else ink
    val base = if(cloud) Color(0xff91baff) else Color(0xffb76045)
    val light = if(cloud) Color(0xffd7f6ff) else Color(0xffffbd70)
    block(-42,0,84,14,edge)
    block(-37,8,74,14,edge)
    block(-29,18,58,8,edge)
    block(-34,9,68,10,base)
    block(-26,18,52,5,base)
    for (i in -3..3) {
        block(i*9-3,10+abs(i)%2*4,6,5,light)
    }
    block(-39,2,78,9,if(cloud) light else Color(0xff62ad34))
    block(-38,2,76,5,if(cloud) Color.White else Color(0xffbbf34b))
    for(i in -3..3) block(i*10,2,5,2,Color(0xfffff8bf))
    if(kind == Kind.SPRING) {
        for(i in 1..3) {
            block(-8,-i*4,16,4,edge)
            block(-6,-i*4,12,2,Color.White)
        }
        block(-15,-20,30,9,edge)
        block(-12,-18,24,5,Color(0xffff384f))
        block(-9,-18,10,2,Color.White)
    } else if(!cloud) {
        block(-28,-6,3,6,Color(0xff499840))
        block(-31,-8,9,3,Color.White)
        block(-28,-11,3,9,Color.White)
        block(-28,-8,3,3,Color(0xffffad25))
    }
}

private fun DrawScope.star() {
    val rows = listOf("    #    ","   #+#   ","   #o#   ","###ooo###",
        "#+oooooo#"," #ooooo# ","  #ooo#  "," #oo#oo# "," ### ### ")
    rows.forEachIndexed { y,row -> row.forEachIndexed { x,c ->
        if(c!=' ') block(x*2-9,y*2-9,2,2,when(c){
            '#' -> Color(0xff9a4421)
            '+' -> Color.White
            else -> Color(0xffffd12f)
        })
    } }
}

@Composable
fun Sky(s: GameUiState) {
    Image(painterResource(R.drawable.sky),null,Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds)
    Canvas(Modifier.fillMaxSize()) {
        val sunset = (1f-abs(s.height-100)/100f).coerceAtLeast(0f)
        val night = ((s.height-100)/150f).coerceIn(0f,1f)
        drawRect(Brush.verticalGradient(listOf(Color(0xff913f9d),Color(0xffff824c))),alpha=sunset*0.55f)
        drawRect(Brush.verticalGradient(listOf(Color(0xff100d45),Color(0xff533688))),alpha=night*0.85f)
        if(night>0) {
            for(i in 1..68) {
                val center = Offset(size.width*((i*71)%101)/101f,
                    (size.height*((i*53)%97)/97f+s.scroll*0.2f)%size.height)
                drawCircle(Color.White, (1.5f+sin(s.tick/18f+i))*size.width/720,center,alpha=night)
            }
        }
    }
}

@Composable
fun GameCanvas(s: GameUiState) {
    val bunny = ImageBitmap.imageResource(R.drawable.bunny)
    Canvas(Modifier.fillMaxSize()) {
        clipRect {
        scale(size.width/360f,size.height/720f,Offset.Zero) {
            if (s.status == Status.READY) {
                translate(180f,407f) {
                    scale(1.55f,1.55f,Offset.Zero) { island(Kind.GRASS) }
                }
                drawImage(bunny,dstOffset=IntOffset(115,279),dstSize=IntSize(130,130),
                    filterQuality=FilterQuality.None)
            } else {
                for (p in s.platforms) {
                    translate(p.x,p.y) {
                        scale(p.width/84f,1f,Offset.Zero) { island(p.kind) }
                        val left = p.expiresAt?.minus(s.elapsedMs)
                        if (left != null && left <= 1200) {
                            val tint = if(left/120%2==0L) 0.85f else 0.30f
                            drawRect(Color(0xffff254b).copy(alpha=tint),
                                Offset(-p.width/2,0f),Size(p.width,14f))
                            block(-2,-20,4,10,Color.Red)
                            block(-2,-8,4,4,Color.Red)
                        }
                        if(p.star) translate(0f,-36f+3*sin(s.tick/9f)) { star() }
                    }
                }
                for (e in s.effects) {
                    val color = if(e.gold) Color(0xffffdf51) else Color.White
                    for (i in -3..3) {
                        val x = e.x + i*(3f+e.age*0.8f)
                        val y = e.y - (5-abs(i))*e.age*0.55f + e.age*e.age*0.06f
                        block(x.toInt(),y.toInt(),4,4,color.copy(alpha=1-e.age/19f))
                    }
                }
                translate(s.x,s.y) {
                    scale(s.facing.toFloat(),1f,Offset.Zero) {
                        rotate(if(s.vy>0) 12f else -5f,Offset(0f,-21f)) {
                            val h = if(s.vy>0) 40 else 46
                            drawImage(bunny,dstOffset=IntOffset(-23,-h),dstSize=IntSize(46,h),
                                filterQuality=FilterQuality.None)
                        }
                    }
                }
            }
        }
        }
    }
}
