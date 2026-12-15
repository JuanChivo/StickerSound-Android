package py.stickersound.test
import android.content.Context
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import android.util.Log
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import kotlin.math.ceil
import kotlin.math.roundToInt
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.util.Locale
internal object Converter{
 private fun seconds(ms:Int)=String.format(Locale.US,"%.3f",ms/1000.0)
 private fun exec(vararg a:String){
 val s=FFmpegKit.executeWithArguments(a)
 if(!ReturnCode.isSuccess(s.returnCode))throw IllegalStateException("Conversión multimedia fallida: "+(s.output ?: "").takeLast(500))
 }
 private fun copy(c:Context,uri:Uri,f:File){
 c.contentResolver.openInputStream(uri)?.use{input->f.outputStream().use{input.copyTo(it)}}?:error("No se pudo abrir el archivo")
 }
 private fun openSeekable(c:Context,uri:Uri):ParcelFileDescriptor?{
  val d=try{c.contentResolver.openFileDescriptor(uri,"r")}catch(_:Exception){null} ?: return null
  return try{Os.lseek(d.fileDescriptor,0L,OsConstants.SEEK_SET);d}catch(_:Exception){d.close();null}
 }
 private fun sourceHasAudio(c:Context,u:Uri):Boolean{
  val r=MediaMetadataRetriever()
  return try{r.setDataSource(c,u);r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes"}catch(_:Exception){false}finally{r.release()}
 }
 private fun hasAudio(path:String):Boolean{
 val m=MediaMetadataRetriever()
 return try{m.setDataSource(path);m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes"}catch(e:Exception){false}finally{m.release()}
 }
 private data class Attempt(val fps:Int,val quality:Int,val detail:Int)
 private fun resize(bitmap:Bitmap,detail:Int):Bitmap{
 if(detail>=512)return bitmap
 val small=Bitmap.createScaledBitmap(bitmap,detail,detail,true)
 val full=Bitmap.createScaledBitmap(small,512,512,true)
 small.recycle();return full
 }
 private fun frame(r:MediaMetadataRetriever,ms:Int,crop:CropSpec):Bitmap{
 val src=r.getScaledFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST,1024,1024)?:r.getFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST)?:error("No se encontró un fotograma")
 try{return NativeWebp.crop(src,crop,512)}finally{src.recycle()}
 }
 private fun encodeVideo(input:String,image:File,tray:File,start:Int,length:Int,crop:CropSpec,onProgress:(String)->Unit){
 val r=MediaMetadataRetriever()
 try{
 r.setDataSource(input)
 val first=frame(r,start,crop)
 try{val icon=Bitmap.createScaledBitmap(first,96,96,true);try{NativeWebp.savePng(icon,tray)}finally{icon.recycle()}}finally{first.recycle()}
 // Prefer lowering spatial detail over sacrificing motion; never silently fall below 10 fps.
 val attempts=listOf(Attempt(15,64,512),Attempt(15,46,384),Attempt(15,32,256),Attempt(12,28,224),Attempt(10,20,160),Attempt(10,12,112),Attempt(10,8,80))
 for((attemptIndex,a) in attempts.withIndex()){
 val count=ceil(length*a.fps/1000.0).toInt().coerceAtLeast(2)
 val frames=ArrayList<ByteArray>();val durations=ArrayList<Int>();var bytes=0
 for(i in 0 until count){
 val offset=i*length/count
 val b=frame(r,start+offset,crop)
 val reduced=resize(b,a.detail)
 val encoded=try{NativeWebp.encode(reduced,a.quality)}finally{if(reduced!==b)reduced.recycle();b.recycle()}
 frames.add(encoded);durations.add((i+1)*length/count-offset);bytes+=encoded.size+32
 if(bytes>490000)break
 if(i%5==0)onProgress("Creando animación · intento "+(attemptIndex+1)+"/"+attempts.size+" · "+((i+1)*100/count)+"%")
 }
 if(frames.size==count){
 val output=NativeWebp.animation(frames,durations)
 if(output.size<=490000){image.writeBytes(output);return}
 }
 }
 error("No se pudo mantener una animación fluida dentro del límite de WhatsApp. Elegí un recorte más corto.")
 }finally{r.release()}
 }
 private fun encodeImage(c:Context,source:Uri,image:File,tray:File,crop:CropSpec){
 val bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver,source)){decoder,info,_->
 decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
 decoder.setTargetSampleSize((maxOf(info.size.width,info.size.height)/2048).coerceAtLeast(1))
 }
 val b=try{NativeWebp.crop(bitmap,crop,512)}finally{bitmap.recycle()}
 try{
 val icon=Bitmap.createScaledBitmap(b,96,96,true);try{NativeWebp.savePng(icon,tray)}finally{icon.recycle()}
 for(q in listOf(85,70,55,40,25,12)){
 val data=NativeWebp.encode(b,q)
 if(data.size<=98000){image.writeBytes(data);return}
 }
 error("No se pudo reducir el peso de la imagen.")
 }finally{b.recycle()}
 }
 fun render(c:Context,source:Uri,video:Boolean,start:Int,end:Int,keepAudio:Boolean,alternate:Uri?,audioStart:Int,audioEnd:Int,crop:CropSpec,allowFast:Boolean=true,onProgress:(String)->Unit):File{
 val id=if(video)"videos" else "imagenes"
 val token=java.util.UUID.randomUUID().toString().replace("-","")
 val work=File(c.cacheDir,"edit-"+token).apply{mkdirs()}
 val input=File(work,"source");val image=File(work,"sticker.webp");val sound=File(work,"sound.opus");val tray=File(work,"tray.png")
 val length=(end-start).coerceIn(250,10000)
 var success=false
 val begin=SystemClock.elapsedRealtime()
 var descriptor:ParcelFileDescriptor?=null
 var fast=false
 try{
 onProgress("Leyendo archivo…")
 val sourcePath=if(video){
  descriptor=if(allowFast)openSeekable(c,source) else null
  descriptor?.let{"/proc/self/fd/"+it.fd} ?: input.also{copy(c,source,it)}.path
 } else ""
 val ready=SystemClock.elapsedRealtime()
 onProgress("Preparando sticker…")
 if(video&&allowFast){
  fast=try{FastVideoFrames.encode(sourcePath,image,tray,start,length,crop);true}
  catch(e:Exception){
   Log.w("StickerRender","Optimized decoder unavailable; using compatible fallback: "+e.javaClass.simpleName)
   if(!input.isFile)copy(c,source,input)
   encodeVideo(input.path,image,tray,start,length,crop,onProgress);false
  }
 }else if(video)encodeVideo(sourcePath,image,tray,start,length,crop,onProgress) else encodeImage(c,source,image,tray,crop)
 val visual=SystemClock.elapsedRealtime()
 if(keepAudio || alternate!=null){
 val a=if(alternate!=null)File(work,"audio-source").also{copy(c,alternate,it)}.path else if(input.isFile)input.path else sourcePath
 if(alternate!=null || (video && (if(input.isFile)hasAudio(a) else sourceHasAudio(c,source)))){
 onProgress("Extrayendo y recortando sonido…")
 val ast=if(alternate!=null)audioStart else start
 val duration=if(alternate!=null)(audioEnd-audioStart).coerceIn(100,9950) else length.coerceAtMost(9950)
 val args=arrayOf("-y","-ss",seconds(ast),"-i",a,"-t",seconds(duration),"-map","0:a:0","-vn","-ac","1","-ar","48000","-map_metadata","-1")
 try{exec(*args,"-c:a","libopus","-b:a","32k","-f","ogg",sound.path)}
 catch(first:Exception){sound.delete();onProgress("Codificando sonido con el motor Opus alternativo…");exec(*args,"-c:a","opus","-strict","-2","-b:a","32k","-f","ogg",sound.path)}
 require(sound.length() in 1L..256000L){"Audio fuera de límite."}
 }
 }
 require(tray.length() in 1L..50000L){"Icono inválido."}
 onProgress(if(fast)"Ruta rápida completada" else "Ruta compatible completada")
 input.delete();File(work,"audio-source").delete()
 val done=SystemClock.elapsedRealtime()
 Log.i("StickerRender","fast=$fast inputMs="+(ready-begin)+" visualMs="+(visual-ready)+" audioMs="+(done-visual)+" totalMs="+(done-begin))
 success=true;return image
 }finally{descriptor?.close();if(!success)work.deleteRecursively()}
 }
 fun saveDraft(c:Context,image:File,video:Boolean):File{
 val id=if(video)"videos" else "imagenes"
 require(stickers(c,id).size<30){"El paquete ya contiene 30 stickers."}
 require(image.isFile){"Vista previa no disponible."}
 val work=image.parentFile?:error("Borrador inválido.")
 val sound=File(work,"sound.opus");val tray=File(work,"tray.png")
 val dest=packDir(c,id);val token=java.util.UUID.randomUUID().toString().replace("-","")
 val result=File(dest,token+".webp");val outputSound=File(dest,token+".opus")
 try{
 if(!File(dest,"tray.png").exists())tray.copyTo(File(dest,"tray.png"),overwrite=true)
 if(sound.exists())sound.copyTo(outputSound)
 image.copyTo(result)
 }catch(e:Exception){result.delete();outputSound.delete();throw e}
 bump(c,id);return result
 }
}
