package py.stickersound.test

import android.os.SystemClock
import android.util.Log
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

internal class RenderAborted(message:String):IllegalStateException(message)
internal class RenderStageTimeout(message:String):IllegalStateException(message)

/** Per-render deadline and cancellation. Native Android calls can only be checked
 * before/after each call; the Activity also has a watchdog for calls that never return. */
internal class RenderControl(private val limitMs:Long=MAX_MS){
 companion object {
  const val MAX_MS=75_000L
  private val engineBlocked=AtomicBoolean(false)
  fun isEngineBlocked()=engineBlocked.get()
 }
 private val started=SystemClock.elapsedRealtime()
 private val cancelled=AtomicBoolean(false)
 @Volatile var phase:String="inicio"
  private set
 fun cancel(){cancelled.set(true)}
 fun remaining():Long=(limitMs-(SystemClock.elapsedRealtime()-started)).coerceAtLeast(0)
 fun check(){
  if(engineBlocked.get())throw RenderAborted("El motor no responde. Fuerza el cierre de la aplicación y vuelve a abrirla.")
  if(cancelled.get() || Thread.currentThread().isInterrupted)
   throw RenderAborted("Preparación cancelada.")
  if(remaining()==0L)throw RenderAborted("Tiempo de preparación agotado en "+phase+".")
 }
 fun stage(name:String){
  phase=name
  Log.i("StickerRender","stage="+name+" remainingMs="+remaining())
  check()
 }
 fun ffmpeg(name:String,args:Array<String>,stageLimitMs:Long=25_000L){
  stage(name)
  val done=CountDownLatch(1)
  val session=FFmpegKit.executeWithArgumentsAsync(args){done.countDown()}
  val until=SystemClock.elapsedRealtime()+minOf(stageLimitMs,remaining())
  try{
   while(!done.await(100,TimeUnit.MILLISECONDS)){
    check()
    if(SystemClock.elapsedRealtime()>=until)
     throw RenderStageTimeout("Tiempo agotado en "+name+".")
   }
   check()
   if(!ReturnCode.isSuccess(session.returnCode))
    throw IllegalStateException("No se pudo completar "+name+".")
  }catch(e:Exception){
   if(done.count!=0L){
    FFmpegKit.cancel(session.sessionId)
    // Never start another decoder while cancellation is still outstanding.
    if(!done.await(2000,TimeUnit.MILLISECONDS)){
     engineBlocked.set(true)
     throw RenderAborted("Motor bloqueado. Fuerza el cierre y abre la app de nuevo.")
    }
   }
   throw e
  }
 }
}
