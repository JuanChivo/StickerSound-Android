package py.stickersound.test

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt
import android.widget.FrameLayout
import android.widget.ImageView

class SplashActivity : Activity() {
 private val handler=Handler(Looper.getMainLooper())
 private var startedAt=0L
 private var launched=false
 private val next=Runnable {
   if(!isFinishing && !isDestroyed && !launched){
     launched=true
     startActivity(Intent(this,MainActivity::class.java))
     finish()
     overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out)
   }
 }
 override fun onCreate(state:Bundle?){
   super.onCreate(state)
   window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
   window.navigationBarColor=Color.rgb(51,46,167)
   val root=FrameLayout(this).apply{
     background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xff04dcd5.toInt(),0xff1266ef.toInt(),0xff8f24ee.toInt()))
   }
   fun dp(v:Int)=(v*resources.displayMetrics.density).roundToInt()
   val words=Typeface.create("sans-serif-black",Typeface.ITALIC)
   val widthDp=resources.configuration.screenWidthDp
   val heightDp=resources.configuration.screenHeightDp
   val markDp=minOf(224,(widthDp*.60f).roundToInt(),(heightDp*.30f).roundToInt().coerceAtLeast(96))
   val column=LinearLayout(this).apply{
     orientation=LinearLayout.VERTICAL
     gravity=Gravity.CENTER
     setPadding(dp(22),dp(10),dp(22),dp(10))
   }
   val art=ImageView(this).apply{
     setImageResource(R.drawable.studio_splash_mark)
     scaleType=ImageView.ScaleType.FIT_CENTER
     contentDescription="Logo de Sticker Sound Studio"
   }
   column.addView(art,LinearLayout.LayoutParams(dp(markDp),dp((markDp*220f/240f).roundToInt())))
   val title=TextView(this).apply{
     text="Sticker Sound"; setTextColor(Color.WHITE); typeface=words
     textSize=if(widthDp<360) 28f else 34f
     gravity=Gravity.CENTER; isSingleLine=true; includeFontPadding=false
     setAutoSizeTextTypeUniformWithConfiguration(21,38,1,android.util.TypedValue.COMPLEX_UNIT_SP)
   }
   column.addView(title,LinearLayout.LayoutParams(-1,dp(50)).apply{topMargin=dp(6)})
   val badge=TextView(this).apply{
     text="Studio";setTextColor(Color.WHITE);typeface=words;textSize=27f
     gravity=Gravity.CENTER;isSingleLine=true;includeFontPadding=false
     setPadding(dp(30),dp(3),dp(30),dp(3))
     background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(0xff00c6d7.toInt(),0xff9853f1.toInt())).apply{cornerRadius=dp(22).toFloat()}
   }
   column.addView(badge,LinearLayout.LayoutParams(-2,dp(41)).apply{topMargin=dp(1)})
   val tagline=TextView(this).apply{
     text="Creá stickers con audio";setTextColor(0xffedf7ff.toInt())
     textSize=14f;gravity=Gravity.CENTER;isSingleLine=true
     setAutoSizeTextTypeUniformWithConfiguration(11,15,1,android.util.TypedValue.COMPLEX_UNIT_SP)
   }
   column.addView(tagline,LinearLayout.LayoutParams(-1,dp(27)).apply{topMargin=dp(16)})
   root.addView(column,FrameLayout.LayoutParams(-1,-2,Gravity.CENTER))
   setContentView(root)
   startedAt=SystemClock.uptimeMillis()
 }
 override fun onResume(){super.onResume();if(!launched){handler.removeCallbacks(next);handler.postDelayed(next,(3000L-(SystemClock.uptimeMillis()-startedAt)).coerceAtLeast(0L))}}
 override fun onPause(){handler.removeCallbacks(next);super.onPause()}
 override fun onDestroy(){handler.removeCallbacks(next);super.onDestroy()}
}
