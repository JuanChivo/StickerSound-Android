package py.stickersound.test

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class StabilityTest {
 @Test fun repeatedlyConvertWithoutAudio(){
  val inst=InstrumentationRegistry.getInstrumentation()
  val c=inst.targetContext
  val input=File(c.cacheDir,"stability-fixture.mp4")
  inst.context.assets.open("fixture.mp4").use{src->input.outputStream().use{src.copyTo(it)}}
  try{
   repeat(2){
    val result=Converter.render(c,Uri.fromFile(input),true,200,2400,false,null,0,0,CropSpec()){}
    try{
     assertTrue(result.length() in 1L..490000L)
     assertTrue(ImageDecoder.decodeDrawable(ImageDecoder.createSource(result)) is AnimatedImageDrawable)
     assertFalse(File(result.parentFile,"sound.opus").exists())
     assertFalse(File(result.parentFile,"crop.rgba").exists())
     assertFalse(File(result.parentFile,"source").exists())
    }finally{result.parentFile?.deleteRecursively()}
   }
  }finally{input.delete()}
 }
 @Test fun silentPreviewCompletesInEditor(){
  val inst=InstrumentationRegistry.getInstrumentation()
  val c=inst.targetContext
  val clip=File(c.cacheDir,"stability-editor.mp4")
  inst.context.assets.open("fixture.mp4").use{src->clip.outputStream().use{src.copyTo(it)}}
  val activity=inst.startActivitySync(android.content.Intent(c,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
  fun <T> ui(fn:()->T):T{
   val task=java.util.concurrent.FutureTask(java.util.concurrent.Callable{fn()})
   inst.runOnMainSync(task);return task.get()
  }
  fun field(name:String):Any?=MainActivity::class.java.getDeclaredField(name).run{isAccessible=true;get(activity)}
  fun until(timeout:Long,condition:()->Boolean):Boolean{
   val end=android.os.SystemClock.uptimeMillis()+timeout
   while(android.os.SystemClock.uptimeMillis()<end){
    if(ui(condition))return true
    android.os.SystemClock.sleep(50)
   }
   return false
  }
  try{
   ui{
    MainActivity::class.java.getDeclaredMethod("onActivityResult",Int::class.javaPrimitiveType,Int::class.javaPrimitiveType,android.content.Intent::class.java).apply{isAccessible=true}
     .invoke(activity,101,android.app.Activity.RESULT_OK,android.content.Intent().setData(Uri.fromFile(clip)))
   }
   assertTrue("Editor debe cargar el video",until(15_000L){field("frameReady")==true})
   ui{
    (field("keep") as android.widget.CompoundButton).isChecked=false
    (field("generate") as android.widget.Button).performClick()
   }
   assertTrue("Debe terminar sin audio: "+ui{(field("status") as android.widget.TextView).text},until(45_000L){field("draft")!=null && field("busy")==false})
   ui{assertFalse(File((field("draft") as File).parentFile,"sound.opus").exists())}
  }finally{ui{activity.finish()};clip.delete()}
 }
 @Test fun cancelledRenderDoesNotCreateDraft(){
  val c=InstrumentationRegistry.getInstrumentation().targetContext
  val control=RenderControl()
  control.cancel()
  val before=c.cacheDir.list()?.filter{it.startsWith("edit-")}?.toSet()
  try{
   Converter.render(c,Uri.fromFile(File(c.cacheDir,"never-read.mp4")),true,0,1000,false,null,0,0,CropSpec(),control=control){}
   fail("Cancellation must stop render")
  }catch(_:RenderAborted){}
  assertEquals(before,c.cacheDir.list()?.filter{it.startsWith("edit-")}?.toSet())
  try{RenderControl(0L).check();fail("Deadline must stop render")}catch(_:RenderAborted){}
 }
 @Test fun staleScratchCleanupKeepsOtherFiles(){
  val c=InstrumentationRegistry.getInstrumentation().targetContext
  val old=File(c.cacheDir,"edit-"+java.util.UUID.randomUUID().toString().replace("-","")).apply{mkdirs()}
  val fresh=File(c.cacheDir,"edit-"+java.util.UUID.randomUUID().toString().replace("-","")).apply{mkdirs()}
  val other=File(c.cacheDir,"not-a-sticker-draft").apply{writeText("keep")}
  try{
   assertTrue(old.setLastModified(System.currentTimeMillis()-2*60*60*1000L))
   Converter.cleanStaleDrafts(c)
   assertFalse(old.exists());assertTrue(fresh.exists());assertTrue(other.exists())
  }finally{old.deleteRecursively();fresh.deleteRecursively();other.delete()}
 }
}
