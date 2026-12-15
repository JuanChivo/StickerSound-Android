package py.stickersound.test
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class EditorPlaybackTest {
 @Test fun tapPlayAdvancesWithoutMovingTheEditor() {
  val inst=InstrumentationRegistry.getInstrumentation()
  val c=inst.targetContext
  val clip=File(c.cacheDir,"editor-playback.mp4")
  inst.context.assets.open("fixture.mp4").use{src->clip.outputStream().use{src.copyTo(it)}}
  val a=inst.startActivitySync(Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
  fun field(n:String):Any?=MainActivity::class.java.getDeclaredField(n).run{isAccessible=true;get(a)}
  fun <T> onUi(fn:()->T):T{
   val task=java.util.concurrent.FutureTask(java.util.concurrent.Callable{fn()})
   inst.runOnMainSync(task)
   return task.get()
  }
  fun expect(reason:String, check:()->Boolean){
   val deadline=SystemClock.uptimeMillis()+9500
   while(SystemClock.uptimeMillis()<deadline){
    if(onUi(check))return
    SystemClock.sleep(40)
   }
   fail(reason+" (status: "+onUi{(field("status") as TextView).text}+")")
  }
  fun tap(button:Button){
   val xy=onUi{
    val r=Rect()
    check(button.getGlobalVisibleRect(r)&&r.width()>10&&r.height()>10)
    floatArrayOf(r.exactCenterX(),r.exactCenterY())
   }
   val now=SystemClock.uptimeMillis()
   for(action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)){
    val e=MotionEvent.obtain(now,SystemClock.uptimeMillis(),action,xy[0],xy[1],0)
    try{inst.sendPointerSync(e)}finally{e.recycle()}
   }
  }
  fun bounds(v:View):Rect{
   val xy=IntArray(2);v.getLocationOnScreen(xy)
   return Rect(xy[0],xy[1],xy[0]+v.width,xy[1]+v.height)
  }
  fun capture(name:String){
   val bitmap=inst.uiAutomation.takeScreenshot()?:error("No se pudo capturar el editor")
   try{File(c.filesDir,name).outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}}finally{bitmap.recycle()}
  }
  try{
   onUi{
    MainActivity::class.java.getDeclaredMethod("onActivityResult",Int::class.javaPrimitiveType,Int::class.javaPrimitiveType,Intent::class.java).apply{isAccessible=true}
     .invoke(a,101,Activity.RESULT_OK,Intent().setData(Uri.fromFile(clip)))
   }
   expect("el clip no abrió en el editor"){field("frameReady")==true}
   val play=onUi{field("scenePlay") as Button}
   val visor=onUi{field("visor") as View}
   val timeline=onUi{field("timeline") as View}
   val action=onUi{field("generate") as View}
   val baseline=onUi{listOf(bounds(visor),bounds(timeline),bounds(action))}
   assertEquals(baseline[0].width(),baseline[0].height())
   inst.waitForIdleSync()
   SystemClock.sleep(800)
   capture("editor-recortar.png")
   val shown=android.graphics.BitmapFactory.decodeFile(File(c.filesDir,"editor-recortar.png").path)
   try{
    val r=baseline[0];val colors=mutableSetOf<Int>()
    for(i in 2..8) for(j in 3..8)colors.add(shown.getPixel(r.left+r.width()*i/10,r.top+r.height()*j/10))
    assertTrue("El encuadre inicial está vacío",colors.size>=8)
   }finally{shown.recycle()}
   tap(play)
   expect("el video no avanza tras tocar Reproducir"){
    val mp=field("scenePlayer") as? MediaPlayer
    field("prepared")==true && mp?.isPlaying==true && mp.currentPosition>=300 && (field("sceneView") as View).alpha==1f
   }
   assertEquals(baseline,onUi{listOf(bounds(visor),bounds(timeline),bounds(action))})
   assertEquals("Pausar",onUi{play.contentDescription.toString()})
   capture("editor-reproducir.png")
   tap(play)
   expect("Pausar no volvió al encuadre"){field("scenePlaying")==false && (field("sceneView") as View).alpha==0f}
   assertEquals(baseline,onUi{listOf(bounds(visor),bounds(timeline),bounds(action))})
   tap(play)
   expect("el video no se reanudó"){
    val mp=field("scenePlayer") as? MediaPlayer
    field("prepared")==true && mp?.isPlaying==true && (field("sceneView") as View).alpha==1f
   }
  } finally {
   onUi{a.finish()}
   clip.delete()
  }
 }
}
