package py.stickersound.test
import android.net.Uri
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SpeedAndTrimTest {
 @Test fun moveTenSecondWindowToAnyPartOfMinute() {
  val inst=InstrumentationRegistry.getInstrumentation()
  val task=java.util.concurrent.FutureTask(java.util.concurrent.Callable {
   val t=SceneTimeline(inst.targetContext)
   t.layout(0,0,600,72)
   t.configure(60000,0,10000)
   var a=-1;var z=-1;var at=-1
   t.changed={s,e,p,_->a=s;z=e;at=p}
   fun send(action:Int,x:Float){
    val now=SystemClock.uptimeMillis()
    val e=MotionEvent.obtain(now,now,action,x,32f,0)
    try{assertTrue(t.onTouchEvent(e))}finally{e.recycle()}
   }
   fun touch(x:Float){send(MotionEvent.ACTION_DOWN,x);send(MotionEvent.ACTION_UP,x)}
   touch(450f)
   assertTrue("Tap must go straight to approximately 0:45",at in 44000..46000)
   assertEquals(10000,z-a)
   send(MotionEvent.ACTION_DOWN,450f)
   send(MotionEvent.ACTION_MOVE,250f)
   send(MotionEvent.ACTION_UP,250f)
   assertTrue("Drag moves selected scene, not just playhead",a in 19000..21000)
   assertEquals(10000,z-a)
   touch(595f)
   assertEquals(50000,a);assertEquals(60000,z)
   touch(2f)
   assertEquals(0,a);assertEquals(10000,z)
   true
  })
  inst.runOnMainSync(task)
  assertTrue(task.get())
 }
 @Test fun benchmarkLateClipWithAudioAndExactTiming(){
  val inst=InstrumentationRegistry.getInstrumentation()
  val c=inst.targetContext
  val input=File(c.cacheDir,"minute-720p.mp4")
  inst.context.assets.open("long.mp4").use{src->input.outputStream().use{src.copyTo(it)}}
  val files=mutableListOf<File>()
  fun run(fast:Boolean):Long {
   val begin=SystemClock.elapsedRealtime()
   var optimized=false
   val out=Converter.render(c,Uri.fromFile(input),true,43000,45400,true,null,0,0,CropSpec(1.12f,.35f,.5f),fast,RenderControl(if(fast)RenderControl.MAX_MS else 180_000L)){
    if(it=="Ruta rápida completada")optimized=true
   }
   val ms=SystemClock.elapsedRealtime()-begin
   files.add(out)
   if(fast)assertTrue("debe medirse la ruta rápida, no el rescate",optimized)
   assertTrue(out.length() in 1L..490000L)
   val art=ImageDecoder.decodeDrawable(ImageDecoder.createSource(out))
   assertTrue(art is AnimatedImageDrawable)
   assertEquals(512,art.intrinsicWidth);assertEquals(512,art.intrinsicHeight)
   val sound=File(out.parentFile,"sound.opus")
   assertTrue("Necesita conservar sonido válido",sound.length() in 1L..256000L)
   val b=out.readBytes()
   fun le(p:Int,n:Int):Int=(0 until n).fold(0){v,i->v or ((b[p+i].toInt() and 255) shl (8*i))}
   var p=12;var duration=0;var n=0
   while(p+8<=b.size){
    val bytes=le(p+4,4);assertTrue(bytes>=0&&bytes<=b.size-p-8)
    if(String(b,p,4,Charsets.US_ASCII)=="ANMF"){
     val msFrame=le(p+20,3);assertTrue(msFrame in 8..100)
     duration+=msFrame;n++
    }
    p+=8+bytes+(bytes and 1)
   }
   assertEquals(2400,duration);assertTrue("Mantener al menos 10 fps",n>=24)
   return ms
  }
  try{
   val old=run(false)
   val fast=run(true)
   Log.i("StickerBenchmark","720p 60s, cut 43.0→45.4 with sound: baselineMs="+old+" optimizedMs="+fast)
   assertTrue("La ruta rápida tardó "+fast+" ms, la anterior "+old+" ms",fast<old)
  }finally{files.forEach{it.parentFile?.deleteRecursively()};input.delete()}
 }
}
