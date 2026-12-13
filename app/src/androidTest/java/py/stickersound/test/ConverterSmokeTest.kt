package py.stickersound.test
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.media.MediaMetadataRetriever
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ConverterSmokeTest{
 @Test fun videoWithAudio(){
 val inst=InstrumentationRegistry.getInstrumentation()
 val c=inst.targetContext
 val input=File(c.cacheDir,"smoke.mp4")
 inst.context.assets.open("fixture.mp4").use{src->input.outputStream().use{src.copyTo(it)}}
 var draft:File?=null
 try{
 val out=Converter.render(c,Uri.fromFile(input),true,400,2200,true,null,0,0,CropSpec(1.2f,.3f,.5f)){}
 draft=out
 assertTrue(out.length() in 1L..490000L)
 val drawable=ImageDecoder.decodeDrawable(ImageDecoder.createSource(out))
 assertTrue("WebP must be animated",drawable is AnimatedImageDrawable)
 assertEquals(512,drawable.intrinsicWidth)
 assertEquals(512,drawable.intrinsicHeight)
 val audio=File(out.parentFile,"sound.opus")
 assertTrue("Audio absent",audio.length() in 1L..1000000L)
 val bytes=audio.readBytes()
 assertEquals("OggS",String(bytes,0,4,Charsets.US_ASCII))
 assertTrue(String(bytes,Charsets.ISO_8859_1).contains("OpusHead"))
 val m=MediaMetadataRetriever()
 try{m.setDataSource(audio.path);val duration=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toInt();assertTrue(duration in 1600..2100)}finally{m.release()}
 }finally{draft?.parentFile?.deleteRecursively();input.delete()}
 }
}
