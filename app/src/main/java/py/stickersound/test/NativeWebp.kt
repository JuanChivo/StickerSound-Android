package py.stickersound.test

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import kotlin.math.min
import kotlin.math.roundToInt

internal object NativeWebp {
 private fun OutputStream.tag(s:String){write(s.toByteArray(Charsets.US_ASCII))}
 private fun OutputStream.le(n:Int,count:Int){for(i in 0 until count)write((n ushr (8*i)) and 255)}
 private fun uint(b:ByteArray,p:Int):Int=(b[p].toInt() and 255) or ((b[p+1].toInt() and 255) shl 8) or ((b[p+2].toInt() and 255) shl 16) or ((b[p+3].toInt() and 255) shl 24)
 private fun OutputStream.chunk(name:String,data:ByteArray){tag(name);le(data.size,4);write(data);if(data.size%2!=0)write(0)}
 @Suppress("DEPRECATION")
 fun encode(bitmap:Bitmap,quality:Int):ByteArray{
 val out=ByteArrayOutputStream()
 val format=if(Build.VERSION.SDK_INT>=30)Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
 check(bitmap.compress(format,quality,out)){"Android no pudo codificar WebP"}
 return out.toByteArray()
 }
 fun crop(bitmap:Bitmap,spec:CropSpec,size:Int):Bitmap{
 val side=(min(bitmap.width,bitmap.height)/spec.zoom.coerceIn(1f,4f)).roundToInt().coerceAtLeast(1)
 val left=((bitmap.width-side)*spec.x.coerceIn(0f,1f)).roundToInt()
 val top=((bitmap.height-side)*spec.y.coerceIn(0f,1f)).roundToInt()
 val result=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888)
 Canvas(result).drawBitmap(bitmap,Rect(left,top,left+side,top+side),Rect(0,0,size,size),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
 return result
 }
 private fun payload(webp:ByteArray):Pair<ByteArray,Boolean>{
 require(webp.size>=12&&String(webp,0,4,Charsets.US_ASCII)=="RIFF"&&String(webp,8,4,Charsets.US_ASCII)=="WEBP"){"WebP inválido"}
 val out=ByteArrayOutputStream();var p=12;var alpha=false;var image=false
 while(p+8<=webp.size){
 val name=String(webp,p,4,Charsets.US_ASCII);val n=uint(webp,p+4)
 require(n>=0&&n<=webp.size-p-8){"Chunk WebP inválido"}
 val data=webp.copyOfRange(p+8,p+8+n)
 if(name=="ALPH"){alpha=true;out.chunk(name,data)}
 if(name=="VP8 "||name=="VP8L"){image=true;out.chunk(name,data);if(name=="VP8L"&&data.size>=5&&(data[4].toInt() and 16)!=0)alpha=true}
 p+=8+n+(n and 1)
 }
 require(image){"Fotograma WebP sin datos"}
 return Pair(out.toByteArray(),alpha)
 }
 fun animation(frames:List<ByteArray>,durations:List<Int>,size:Int=512):ByteArray{
 require(frames.size>=2&&frames.size==durations.size)
 val contents=frames.map{payload(it)}
 val body=ByteArrayOutputStream()
 body.tag("WEBP")
 val header=ByteArrayOutputStream()
 header.write(if(contents.any{it.second})18 else 2);header.le(0,3);header.le(size-1,3);header.le(size-1,3)
 body.chunk("VP8X",header.toByteArray())
 val anim=ByteArrayOutputStream();anim.le(0,4);anim.le(0,2);body.chunk("ANIM",anim.toByteArray())
 for(i in contents.indices){
 val frame=ByteArrayOutputStream()
 frame.le(0,3);frame.le(0,3);frame.le(size-1,3);frame.le(size-1,3);frame.le(durations[i].coerceIn(1,16777215),3);frame.write(2)
 frame.write(contents[i].first)
 body.chunk("ANMF",frame.toByteArray())
 }
 val out=ByteArrayOutputStream();out.tag("RIFF");out.le(body.size(),4);body.writeTo(out)
 return out.toByteArray()
 }
 fun savePng(bitmap:Bitmap,file:File){file.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}}
}
