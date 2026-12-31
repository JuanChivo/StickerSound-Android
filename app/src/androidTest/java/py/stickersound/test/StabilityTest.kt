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
 @Test fun fullTenSecondVariableRateClipWithAndWithoutSound(){
  val inst=InstrumentationRegistry.getInstrumentation()
  val c=inst.targetContext
  val input=File(c.cacheDir,"variable-long.mp4")
  inst.context.assets.open("variable.mp4").use{src->input.outputStream().use{src.copyTo(it)}}
  try{
   for(audio in listOf(true,false)){
    val begin=android.os.SystemClock.elapsedRealtime()
    val start=if(audio)0 else 11_000
    var fast=false
    val result=Converter.render(c,Uri.fromFile(input),true,start,start+10_000,audio,null,0,0,CropSpec()){if(it=="Ruta rápida completada")fast=true}
    try{
     val elapsed=android.os.SystemClock.elapsedRealtime()-begin
     android.util.Log.i("StickerBenchmark","full10s audio="+audio+" elapsedMs="+elapsed+" bytes="+result.length())
     assertTrue("Debe completar mediante la ruta rápida",fast)
     assertTrue(result.length() in 1L..490000L)
     val drawable=ImageDecoder.decodeDrawable(ImageDecoder.createSource(result))
     assertTrue(drawable is AnimatedImageDrawable)
     assertEquals(512,drawable.intrinsicWidth);assertEquals(512,drawable.intrinsicHeight)
     val b=result.readBytes()
     fun le(p:Int,n:Int):Int=(0 until n).fold(0){v,i->v or ((b[p+i].toInt() and 255) shl (8*i))}
     var p=12;var total=0;var frames=0
     while(p+8<=b.size){
      val bytes=le(p+4,4);assertTrue(bytes>=0&&bytes<=b.size-p-8)
      if(String(b,p,4,Charsets.US_ASCII)=="ANMF"){
       val ms=le(p+20,3);assertTrue(ms in 8..100);total+=ms;frames++
      }
      p+=8+bytes+(bytes and 1)
     }
     assertEquals(10_000,total);assertTrue(frames>=100)
     val sound=File(result.parentFile,"sound.opus")
     if(audio)assertTrue(sound.length() in 1L..256_000L)else assertFalse(sound.exists())
     assertFalse(File(result.parentFile,"crop.rgba").exists())
    }finally{result.parentFile?.deleteRecursively()}
   }
  }finally{input.delete()}
 }
 @Test fun tightBudgetStillProducesTenSecondAnimation(){
  val inst=InstrumentationRegistry.getInstrumentation()
  val c=inst.targetContext
  val work=File(c.cacheDir,"stress-"+java.util.UUID.randomUUID()).apply{mkdirs()}
  val input=File(work,"variable.mp4")
  inst.context.assets.open("variable.mp4").use{src->input.outputStream().use{src.copyTo(it)}}
  val image=File(work,"sticker.webp")
  val tray=File(work,"tray.png")
  try{
   val begin=android.os.SystemClock.elapsedRealtime()
   // Intentionally much stricter than the production 490 KB limit:
   // exercise per-frame adjustment, including the smaller emergency tiers.
   FastVideoFrames.encode(input.path,image,tray,0,10_000,CropSpec(),RenderControl(),260_000)
   assertTrue(image.length() in 1L..260_000L)
   val drawable=ImageDecoder.decodeDrawable(ImageDecoder.createSource(image))
   assertTrue(drawable is AnimatedImageDrawable)
   assertEquals(512,drawable.intrinsicWidth);assertEquals(512,drawable.intrinsicHeight)
   val b=image.readBytes()
   fun le(p:Int,n:Int):Int=(0 until n).fold(0){v,i->v or ((b[p+i].toInt() and 255) shl (8*i))}
   var p=12;var total=0;var frames=0
   while(p+8<=b.size){
    val bytes=le(p+4,4);assertTrue(bytes>=0&&bytes<=b.size-p-8)
    if(String(b,p,4,Charsets.US_ASCII)=="ANMF"){
     val ms=le(p+20,3);assertTrue(ms in 8..100);total+=ms;frames++
    }
    p+=8+bytes+(bytes and 1)
   }
   assertEquals(10_000,total);assertTrue(frames>=100)
   assertFalse(File(work,"crop.rgba").exists())
   android.util.Log.i("StickerBenchmark","tightBudget260k elapsedMs="+(android.os.SystemClock.elapsedRealtime()-begin)+" bytes="+image.length())
  }finally{work.deleteRecursively()}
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
