package py.stickersound.test
import android.content.Context
import android.net.Uri
import android.media.MediaMetadataRetriever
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
 private fun hasAudio(path:String):Boolean{
 val m=MediaMetadataRetriever()
 return try{m.setDataSource(path);m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes"}catch(e:Exception){false}finally{m.release()}
 }
 private fun hasAnimation(f:File):Boolean{
 val b=f.readBytes()
 fun tag(i:Int)=String(b,i,4,Charsets.US_ASCII)
 if(b.size<12 || tag(0)!="RIFF" || tag(8)!="WEBP")return false
 var pos=12;var frames=0
 while(pos+8<=b.size){
 val n=(b[pos+4].toInt() and 255) or ((b[pos+5].toInt() and 255) shl 8) or ((b[pos+6].toInt() and 255) shl 16) or ((b[pos+7].toInt() and 255) shl 24)
 if(n<0 || n>b.size-pos-8)return false
 if(tag(pos)=="ANMF")frames++
 pos+=8+n+(n and 1)
 }
 return frames>=2
 }
 fun render(c:Context,source:Uri,video:Boolean,start:Int,end:Int,keepAudio:Boolean,alternate:Uri?,audioStart:Int,audioEnd:Int,crop:CropSpec,onProgress:(String)->Unit):File{
 val id=if(video)"videos" else "imagenes"
 val token=java.util.UUID.randomUUID().toString().replace("-","")
 val work=File(c.cacheDir,"edit-"+token).apply{mkdirs()}
 val input=File(work,"source");val image=File(work,"sticker.webp");val sound=File(work,"sound.opus");val tray=File(work,"tray.png")
 val length=(end-start).coerceIn(250,10000)
 var success=false
 try{
 onProgress("Leyendo archivo…");copy(c,source,input)
 val prefix=if(video)arrayOf("-ss",seconds(start),"-i",input.path,"-t",seconds(length)) else arrayOf("-i",input.path)
 val fpsList=if(video)listOf(12,10,8,5,4,3,2) else listOf(1,1,1,1,1,1,1)
 val qualities=listOf(82,68,56,45,34,25,18)
 val sizes=listOf(512,512,512,448,384,320,256)
 var ok=false
 onProgress("Convirtiendo imagen y optimizando tamaño…")
 for(i in fpsList.indices){
 image.delete()
 val sz=sizes[i]
 val scale="scale="+sz+":"+sz+":force_original_aspect_ratio=decrease:force_divisible_by=2,format=rgba,pad=512:512:(ow-iw)/2:(oh-ih)/2:color=0x00000000"
 val filter=crop.filter()+","+(if(video)"fps="+fpsList[i]+","+scale else scale)
 val opts=if(video)arrayOf("-c:v","libwebp_anim","-loop","0") else arrayOf("-c:v","libwebp","-frames:v","1")
 exec("-y",*prefix,"-map","0:v:0","-vf",filter,"-an",*opts,"-q:v",qualities[i].toString(),"-compression_level","4","-pix_fmt","yuva420p",image.path)
 if(image.length() in 1L..(if(video)490000L else 98000L) && (!video || hasAnimation(image))){ok=true;break}
 }
 require(ok){"No se pudo ajustar el sticker al límite de WhatsApp. Prueba un fragmento más corto."}
 if(keepAudio || alternate!=null){
 val a=if(alternate!=null)File(work,"audio-source").also{copy(c,alternate,it)} else input
 if(alternate!=null || (video && hasAudio(a.path))){
 onProgress("Extrayendo y recortando sonido…")
 val ast=if(alternate!=null)audioStart else start
 val duration=if(alternate!=null)(audioEnd-audioStart).coerceIn(100,9950) else length.coerceAtMost(9950)
 exec("-y","-ss",seconds(ast),"-i",a.path,"-t",seconds(duration),"-map","0:a:0","-vn","-ac","1","-ar","48000","-af","loudnorm","-c:a","libopus","-b:a","32k","-map_metadata","-1","-f","ogg",sound.path)
 require(sound.length() in 1L..1000000L){"Audio fuera de límite."}
 }
 }
 val trayPrefix=if(video)arrayOf("-ss",seconds(start),"-i",input.path) else arrayOf("-i",input.path)
 exec("-y",*trayPrefix,"-frames:v","1","-vf",crop.filter()+",scale=96:96,format=rgba","-an",tray.path)
 require(tray.length() in 1L..50000L){"Icono inválido."}
 input.delete();File(work,"audio-source").delete()
 success=true;return image
 }finally{if(!success)work.deleteRecursively()}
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
