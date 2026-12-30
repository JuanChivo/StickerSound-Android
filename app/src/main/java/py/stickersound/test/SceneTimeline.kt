package py.stickersound.test
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.max
internal class SceneTimeline(c:Context):View(c){
 private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
 private val d=resources.displayMetrics.density
 private var total=1
 private var start=0
 private var end=1
 private var pos=0
 private var drag=0
 private var downX=0f
 private var anchorStart=0
 private var anchorLength=0
 private var sliding=false
 private val slop=ViewConfiguration.get(c).scaledTouchSlop
 private var frames:List<Bitmap?> = emptyList()
 var changed:((Int,Int,Int,Boolean)->Unit)?=null
 fun configure(duration:Int,a:Int,b:Int){total=duration.coerceAtLeast(1);start=a;end=b;pos=a;frames.forEach{it?.recycle()};frames=emptyList();invalidate()}
 fun setFrames(f:List<Bitmap?>){frames.forEach{if(it!=null&&f.none{b->b===it})it.recycle()};frames=f;invalidate()}
 fun position(ms:Int){if(drag==0){pos=ms.coerceIn(0,total);invalidate()}}
 fun selected(a:Int,b:Int){start=a;end=b;pos=pos.coerceIn(a,b);invalidate()}
 private fun left()=2*d
 private fun right()=max(left()+1,width-2*d)
 private fun x(ms:Int)=left()+(right()-left())*ms/total.toFloat()
 private fun time(x:Float)=((x-left())/(right()-left())*total).toInt().coerceIn(0,total)
 override fun onDraw(c:Canvas){
 super.onDraw(c)
 val l=left();val r=right();val t=6*d;val b=height-9*d
 p.color=Color.rgb(14,19,39);c.drawRoundRect(l,t,r,b,8*d,8*d,p)
 for(i in 0 until 8){val tile=(r-l)/8;p.color=if(i%2==0)Color.rgb(51,65,94) else Color.rgb(60,76,109);c.drawRoundRect(l+tile*i,t,l+tile*(i+1)-2*d,b,4*d,4*d,p)}
 val n=frames.size
 frames.forEachIndexed{i,img->if(img!=null){
 val dest=RectF(l+(r-l)*i/n,t,l+(r-l)*(i+1)/n,b)
 val ratio=dest.width()/dest.height();val iw=img.width;val ih=img.height
 val cw=min(iw,(ih*ratio).toInt().coerceAtLeast(1));val ch=min(ih,(iw/ratio).toInt().coerceAtLeast(1))
 val src=Rect((iw-cw)/2,(ih-ch)/2,(iw+cw)/2,(ih+ch)/2)
 c.drawBitmap(img,src,dest,p)
 }}
 val a=x(start);val z=x(end)
 p.color=0xaa080b19.toInt();c.drawRect(l,t,a,b,p);c.drawRect(z,t,r,b,p)
 p.color=Color.rgb(183,166,248);p.style=Paint.Style.STROKE;p.strokeWidth=2*d;c.drawRect(a,t,z,b,p);p.style=Paint.Style.FILL
 for(h in listOf(a,z)){p.color=Color.rgb(183,166,248);c.drawRoundRect(h-8*d,t-3*d,h+8*d,b+3*d,5*d,5*d,p);p.color=Color.rgb(16,29,55);c.drawRect(h-d,t+10*d,h+d,b-10*d,p)}
 p.color=Color.WHITE;p.strokeWidth=2*d;c.drawLine(x(pos),t-4*d,x(pos),b+6*d,p)
 }
 override fun onTouchEvent(e:MotionEvent):Boolean{
 if(!isEnabled)return false
 when(e.actionMasked){
 MotionEvent.ACTION_DOWN->{
  parent?.requestDisallowInterceptTouchEvent(true)
  val a=x(start);val z=x(end)
  val edge=min(15*d,(z-a)/3).coerceAtLeast(4*d)
  val da=abs(e.x-a);val dz=abs(e.x-z)
  downX=e.x;anchorStart=start;anchorLength=end-start;sliding=false
  drag=when{
   min(da,dz)<=edge->if(da<=dz)1 else 2
   e.x<a||e.x>z->4
   else->3
  }
 }
 MotionEvent.ACTION_MOVE->{}
 MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{}
 else->return true
 }
 val finished=e.actionMasked==MotionEvent.ACTION_UP||e.actionMasked==MotionEvent.ACTION_CANCEL
 val m=time(e.x);val shortest=min(250,total)
 when(drag){
 1->{start=m.coerceIn(max(0,end-10000),end-shortest);pos=start}
 2->{end=m.coerceIn(start+shortest,min(total,start+10000));pos=max(start,end-850)}
 3->{
  sliding=sliding||abs(e.x-downX)>slop
  if(sliding){
   start=(anchorStart+m-time(downX)).coerceIn(0,total-anchorLength)
   end=start+anchorLength
  }
  pos=m.coerceIn(start,end)
 }
 4->{
  start=(m-anchorLength/2).coerceIn(0,total-anchorLength)
  end=start+anchorLength
  pos=m.coerceIn(start,end)
 }
 }
 changed?.invoke(start,end,pos,finished);invalidate()
 if(finished){drag=0;parent?.requestDisallowInterceptTouchEvent(false);performClick()}
 return true
 }
 override fun performClick():Boolean{super.performClick();return true}
}
