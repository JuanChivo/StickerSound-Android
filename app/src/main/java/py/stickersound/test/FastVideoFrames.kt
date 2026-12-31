package py.stickersound.test

import android.graphics.Bitmap
import android.util.Log
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.math.ceil

/** Decode the selected interval once, at the animation's cadence, not once per frame or retry. */
internal class StickerSizeException(message:String="El fragmento no cabe en el límite de peso, prueba otro encuadre."):IllegalStateException(message)

internal object FastVideoFrames {
 private const val limit=490000
 private const val fps=15
 private data class Attempt(val fps:Int,val quality:Int,val detail:Int)
 private fun seconds(ms:Int)=String.format(Locale.US,"%.3f",ms/1000.0)

 fun encode(input:String,image:File,tray:File,start:Int,length:Int,crop:CropSpec,control:RenderControl,budgetBytes:Int=limit) {
  require(budgetBytes in 100_000..limit)
  val samples=ceil(length*fps/1000.0).toInt().coerceAtLeast(2)
  // Bounded scratch storage: even a full ten-second trim takes <69 MiB; unrelated minutes are never decoded.
  val side=if(samples<=48)512 else if(samples<=82)448 else 336
  val raw=File(image.parentFile,"crop.rgba")
  val frameBytes=side*side*4
  require(raw.parentFile!!.usableSpace >= frameBytes.toLong()*samples+8L*1024*1024){"Espacio insuficiente para preparar el sticker."}
  val filters=crop.filter()+",setpts=PTS-STARTPTS,scale="+side+":"+side+
   ",tpad=stop_mode=clone:stop_duration=0.20,fps="+(samples*1000)+"/"+length+":round=near,format=rgba"
  try {
   control.ffmpeg("decodificación rápida",arrayOf("-nostdin","-y","-v","error","-filter_threads","2","-threads","2",
    "-ss",seconds(start),"-t",seconds(length),"-i",input,"-map","0:v:0","-an","-sn","-dn",
    "-vf",filters,"-frames:v",samples.toString(),"-threads","1","-f","rawvideo",raw.path))
   check(raw.length()==frameBytes.toLong()*samples){"El fragmento no tiene todos sus fotogramas"}
   val buf=ByteArray(frameBytes)
   val pixels=ByteBuffer.wrap(buf)
   val b=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888)
   try{
    RandomAccessFile(raw,"r").use{data->
     fun frame(i:Int){
      data.seek(i.toLong()*frameBytes);data.readFully(buf);pixels.rewind();b.copyPixelsFromBuffer(pixels)
     }
     frame(0)
     val icon=Bitmap.createScaledBitmap(b,96,96,true)
     try{NativeWebp.savePng(icon,tray)}finally{icon.recycle()}
     // Long clips need an actual byte budget, not a fixed quality pass that
     // may exhaust all presets on a particular Android WebP implementation.
     if(length>=5000 || budgetBytes<limit){
      data class Quality(val detail:Int,val quality:Int)
      val levels=listOf(
       Quality(side,58),Quality(minOf(side,320),42),Quality(224,30),
       Quality(160,22),Quality(144,20),Quality(112,18),Quality(80,10),
       Quality(64,8),Quality(48,6),Quality(32,4),Quality(24,2),Quality(16,1)
      )
      var encodedCount=0
      fun load(i:Int,count:Int){frame((i*samples/count).coerceAtMost(samples-1))}
      fun compress(level:Int):ByteArray{
       control.check()
       val q=levels[level]
       val small=if(q.detail<side)Bitmap.createScaledBitmap(b,q.detail,q.detail,true)else b
       val full=if(small.width==512)small else Bitmap.createScaledBitmap(small,512,512,true)
       encodedCount++
       return try{NativeWebp.encode(full,q.quality)}finally{
        if(full!==small)full.recycle();if(small!==b)small.recycle()
       }
      }
      // Estimate on the actual device. Keep 15 fps for easy clips, 12 or
      // 10 fps for demanding ones; prioritize 10 fps for the emergency tiers.
      val plans=listOf(15 to 0,15 to 1,15 to 2,15 to 3,12 to 4,10 to 3,10 to 5,10 to 6,
       10 to 7,10 to 8,10 to 9,10 to 10,10 to 11)
      var selected=plans.last()
      var selectedProbes=HashMap<Int,ByteArray>()
      for((planIndex,plan) in plans.withIndex()){
       control.stage("WebP adaptativo · estimación "+(planIndex+1))
       val count=ceil(length*plan.first/1000.0).toInt().coerceAtLeast(2)
       val probes=HashMap<Int,ByteArray>()
       for(k in 0 until 4){
        val i=((2*k+1)*count/8).coerceAtMost(count-1)
        if(!probes.containsKey(i)){load(i,count);probes[i]=compress(plan.second)}
       }
       val predicted=44+probes.values.sumOf{it.size+28}.toLong()*count/probes.size
       if(predicted<=budgetBytes*0.96 || planIndex==plans.lastIndex){
        selected=plan;selectedProbes=probes;break
       }
      }
      val count=ceil(length*selected.first/1000.0).toInt().coerceAtLeast(2)
      val frames=ArrayList<ByteArray>(count)
      val times=ArrayList<Int>(count)
      var total=44
      var hint=selected.second
      var lowestDetail=levels[hint].detail
      var good=0
      control.stage("WebP adaptativo · ajustando peso")
      for(i in 0 until count){
       control.check()
       // Allocate the exact remaining bytes across remaining frames; unused
       // bytes stay available, while a complex frame is compressed locally.
       val cap=(budgetBytes-total)/(count-i)
       load(i,count)
       var at=hint
       var out=if(at==selected.second)selectedProbes.remove(i)?:compress(at)else compress(at)
       while(out.size+28>cap && at<levels.lastIndex){
        at++
        out=compress(at)
       }
       if(out.size+28>cap)throw StickerSizeException("Fotograma "+(i+1)+"/"+count+": "+(out.size+28)+" B > cuota "+cap+" B.")
       lowestDetail=minOf(lowestDetail,levels[at].detail)
       total+=out.size+28
       frames.add(out)
       times.add((i+1)*length/count-i*length/count)
       // Avoid repeated expensive failed attempts, but slowly restore quality
       // when the following frames have room. Never go above the chosen plan.
       if(at>hint){hint=at;good=0}
       else if(out.size+28<cap*0.72){good++;if(good>=4&&hint>selected.second){hint--;good=0}}
       else good=0
      }
      val output=NativeWebp.animation(frames,times)
      check(output.size<=budgetBytes){"El sticker supera el límite de peso."}
      control.check();image.writeBytes(output)
      Log.i("StickerRender","budgeted lengthMs="+length+" fps="+selected.first+" lowestDetail="+lowestDetail+" encodedFrames="+encodedCount+" outputBytes="+output.size+" budget="+budgetBytes)
      return
     }
     val attempts=listOf(
      Attempt(15,58,side),Attempt(15,42,320),Attempt(15,30,224),Attempt(15,22,160),
      Attempt(12,20,144),Attempt(10,22,160),Attempt(10,18,112),Attempt(10,10,80)
     )
     var encodes=0
     val adaptive=length>=5000
     val candidates=if(adaptive)attempts else attempts.filterNot{it.fps==10 && it.detail==160}
     for((attemptIndex,a) in candidates.withIndex()){
      control.stage("WebP rápido "+(attemptIndex+1))
      val count=ceil(length*a.fps/1000.0).toInt().coerceAtLeast(2)
      fun encodeAt(i:Int):ByteArray{
       control.check()
       frame((i*samples/count).coerceAtMost(samples-1))
       val small=if(a.detail<side)Bitmap.createScaledBitmap(b,a.detail,a.detail,true) else b
       val full=if(small.width==512)small else Bitmap.createScaledBitmap(small,512,512,true)
       encodes++
       return try{NativeWebp.encode(full,a.quality)}finally{
        if(full!==small)full.recycle();if(small!==b)small.recycle()
       }
      }
      // Four evenly distributed probes prevent repeatedly encoding long clips
      // at settings whose predicted total is already too large.
      // Reuse probe bytes in the successful pass; never relax the actual byte limit.
      val probes=HashMap<Int,ByteArray>()
      if(adaptive && attemptIndex<candidates.lastIndex){
       for(k in 0 until 4){
        val i=((2*k+1)*count/8).coerceAtMost(count-1)
        if(!probes.containsKey(i))probes[i]=encodeAt(i)
       }
       val estimated=44+probes.values.sumOf{it.size+28}.toLong()*count/probes.size
       Log.i("StickerRender","probe attempt="+(attemptIndex+1)+" expectedBytes="+estimated+" encodes="+encodes)
       if(estimated>limit*0.97)continue
      }
      val frames=ArrayList<ByteArray>(count)
      val times=ArrayList<Int>(count)
      var size=44
      for(i in 0 until count){
       control.check()
       val out=probes.remove(i)?:encodeAt(i)
       size+=out.size+28
       if(size>limit)break
       frames.add(out)
       times.add((i+1)*length/count-i*length/count)
      }
      if(frames.size==count){
       val output=NativeWebp.animation(frames,times)
       if(output.size<=limit){
        control.check()
        image.writeBytes(output)
        Log.i("StickerRender","webp lengthMs="+length+" fps="+a.fps+" detail="+a.detail+" encodedFrames="+encodes+" outputBytes="+output.size)
        return
       }
      }
     }
     throw StickerSizeException()
    }
   }finally{b.recycle()}
  }finally{raw.delete()}
 }
}
