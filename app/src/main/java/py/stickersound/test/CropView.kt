package py.stickersound.test
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.min
import kotlin.math.max

internal data class CropSpec(val zoom:Float=1f,val x:Float=.5f,val y:Float=.5f){
 fun filter():String{
  val z=zoom.coerceIn(1f,4f)
  val side="max(2\\,trunc(min(iw\\,ih)/"+z+"/2)*2)"
  return "crop=w="+side+":h="+side+":x=trunc((iw-ow)*"+x.coerceIn(0f,1f)+"/2)*2:y=trunc((ih-oh)*"+y.coerceIn(0f,1f)+"/2)*2"
 }
}
internal class CropView(context:Context):View(context){
 private var bitmap:Bitmap?=null
 private val bounds=RectF()
 private val crop=RectF()
 private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
 private var lastX=0f;private var lastY=0f
 private var dragging=false
 private var enabledCrop=true
 var spec=CropSpec()
  private set
 var changed:((CropSpec)->Unit)?=null
 private val scale=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
  override fun onScale(d:ScaleGestureDetector):Boolean{if(!enabledCrop)return false;setZoom(spec.zoom*d.scaleFactor);return true}
 })
 fun setFrame(b:Bitmap?,reset:Boolean=false){val previous=bitmap;bitmap=b;if(previous!==b)previous?.recycle();if(reset)spec=CropSpec();invalidate();changed?.invoke(spec)}
 fun setEditable(b:Boolean){enabledCrop=b;invalidate()}
 fun setZoom(z:Float){spec=spec.copy(zoom=z.coerceIn(1f,4f));changed?.invoke(spec);invalidate()}
 fun reset(){spec=CropSpec();changed?.invoke(spec);invalidate()}
 override fun onDraw(c:Canvas){
  super.onDraw(c);c.drawColor(Color.rgb(10,15,32))
  val b=bitmap?:return
  val side=min(b.width,b.height).toFloat()/spec.zoom
  val left=(b.width-side)*spec.x;val top=(b.height-side)*spec.y
  val factor=width/side
  bounds.set(0f,0f,b.width*factor,b.height*factor)
  crop.set(0f,0f,width.toFloat(),height.toFloat())
  p.color=Color.WHITE;c.save();c.clipRect(crop)
  c.translate(-left*factor,-top*factor);c.scale(factor,factor);c.drawBitmap(b,0f,0f,p)
  c.restore()
  val d=resources.displayMetrics.density;val w=width.toFloat();val h=height.toFloat()
  p.strokeWidth=d;p.color=0x70d1c6ff
  for(i in 1..2){val ox=i*w/3;val oy=i*h/3;c.drawLine(ox,0f,ox,h,p);c.drawLine(0f,oy,w,oy,p)}
  p.strokeWidth=2.5f*d;p.color=Color.WHITE;p.strokeCap=Paint.Cap.ROUND
  val m=3*d;val arm=18*d
  for(sx in listOf(1,-1))for(sy in listOf(1,-1)){
   val px=if(sx==1)m else w-m;val py=if(sy==1)m else h-m
   c.drawLine(px,py,px+sx*arm,py,p);c.drawLine(px,py,px,py+sy*arm,p)
  }
  p.strokeCap=Paint.Cap.BUTT
 }
 override fun onTouchEvent(e:MotionEvent):Boolean{
  if(!enabledCrop||bitmap==null)return false
  scale.onTouchEvent(e)
  when(e.actionMasked){
   MotionEvent.ACTION_DOWN->{parent.requestDisallowInterceptTouchEvent(true);lastX=e.x;lastY=e.y;dragging=true}
   MotionEvent.ACTION_POINTER_DOWN->{dragging=false}
   MotionEvent.ACTION_MOVE->{if(dragging&&!scale.isInProgress&&e.pointerCount==1){
    val dx=bounds.width()-crop.width();val dy=bounds.height()-crop.height()
    spec=spec.copy(x=if(dx>1)(spec.x-(e.x-lastX)/dx).coerceIn(0f,1f)else .5f,y=if(dy>1)(spec.y-(e.y-lastY)/dy).coerceIn(0f,1f)else .5f)
    lastX=e.x;lastY=e.y;changed?.invoke(spec);invalidate()
   }}
   MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{dragging=false;parent.requestDisallowInterceptTouchEvent(false);if(e.actionMasked==MotionEvent.ACTION_UP)performClick()}
  };return true
 }
 override fun performClick():Boolean{super.performClick();return true}
}
