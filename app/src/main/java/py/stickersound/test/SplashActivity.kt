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
   val art=ImageView(this).apply{
     setImageResource(R.drawable.studio_splash)
     scaleType=ImageView.ScaleType.FIT_CENTER
     contentDescription="Sticker Sound Studio. Crea stickers con audio."
   }
   root.addView(art,FrameLayout.LayoutParams(-1,-1,Gravity.CENTER))
   setContentView(root)
   startedAt=SystemClock.uptimeMillis()
 }
 override fun onResume(){super.onResume();if(!launched){handler.removeCallbacks(next);handler.postDelayed(next,(3000L-(SystemClock.uptimeMillis()-startedAt)).coerceAtLeast(0L))}}
 override fun onPause(){handler.removeCallbacks(next);super.onPause()}
 override fun onDestroy(){handler.removeCallbacks(next);super.onDestroy()}
}
