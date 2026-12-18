# AI-assisted controlled mutations. Run in PowerShell 7 from project root.
$ErrorActionPreference='Stop'
$source = Get-Content app/src/main/java/com/moon/hop/GameUiState.kt -Raw -Encoding utf8
$step = $source.Substring($source.IndexOf('fun step('))
if (!$step.Contains('s.vy + 0.55f') -or !$step.Contains('p.width/2 + 9')) {throw 'Check step() version'}
$gravity=$step.Replace('fun step(', 'private fun heavy(').Replace('s.vy + 0.55f','s.vy + 0.85f')
$hit=$step.Replace('fun step(', 'private fun fixed(').Replace('p.width/2 + 9','51f')
$path='app/src/test/java/com/moon/hop/MeasuredVariantTest.kt'
if (Test-Path -LiteralPath $path) {throw 'Generated file already exists'}
$probe=@'
package com.moon.hop
import kotlin.math.*
import kotlin.random.Random
import org.junit.Test
import org.junit.Assert.*

class MeasuredVariantTest {
    private val play = GameUiState(status=Status.PLAYING)
    @Test fun gravity() {
        for (variant in listOf(false,true)) {
            var s = play
            var peak = s.y
            var up = 0
            var frames = 0
            do {
                val old = s
                s = if (variant) heavy(s,0) else step(s,0)
                frames++
                if (s.y<peak) { peak=s.y; up=frames }
                if(old.vy>0 && s.vy<0) break
            } while(frames<100)
            val rise=565f-peak
            val gaps=(120..132).count { it<=rise }
            println("gravity heavy=$variant apex=$up rise=$rise return=$frames reachable=$gaps/13")
            assertEquals(if(variant) 0 else 13,gaps)
        }
    }
    @Test fun landing() {
        for (width in listOf(84f,48f)) {
            val base=play.copy(y=564f,vy=2f,platforms=play.platforms.map{ it.copy(width=width) })
            val offsets=-60..60
            val actual=offsets.filter { step(base.copy(x=180f+it),0).vy<0 }
            val changed=offsets.filter { fixed(base.copy(x=180f+it),0).vy<0 }
            println("landing width=$width original=${actual.size} fixed=${changed.size} extra=${(changed-actual).size} at38=${38 in actual}/${38 in changed}")
            assertEquals(if(width==84f) 0 else 36,(changed-actual).size)
        }
    }
}
'@
try {
    Set-Content -LiteralPath $path -Value ($probe + [Environment]::NewLine + $gravity + [Environment]::NewLine + $hit) -Encoding utf8
    .\gradlew.bat testDebugUnitTest --tests com.moon.hop.MeasuredVariantTest --console=plain
    if ($LASTEXITCODE) {throw 'Test failed'}
    [xml]$xml = Get-Content app/build/test-results/testDebugUnitTest/TEST-com.moon.hop.MeasuredVariantTest.xml -Raw
    $xml.testsuite.'system-out'.InnerText
} finally {
    if (Test-Path -LiteralPath $path) { Remove-Item -LiteralPath $path }
}
