package py.stickersound.test
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Gravity
import android.widget.*
class MainActivity:Activity() {
 private var player:MediaPlayer?=null
 private lateinit var status:TextView
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private val green=Color.rgb(36,209,147)
 private val muted=Color.rgb(165,186,182)
 private fun bg(c:Int,r:Int=16)=GradientDrawable().apply { setColor(c); cornerRadius=dp(r).toFloat() }
 private fun label(t:String,s:Float,c:Int=Color.WHITE,bold:Boolean=false)=TextView(this).apply { text=t; textSize=s; setTextColor(c); if(bold) setTypeface(null,Typeface.BOLD) }
 override fun onCreate(savedInstanceState:Bundle?) {
 super.onCreate(savedInstanceState)
 val dark=Color.rgb(11,22,24); window.statusBarColor=dark; window.navigationBarColor=dark
 val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(24),dp(20),dp(20)); setBackgroundColor(dark) }
 setContentView(ScrollView(this).apply{addView(root);isFillViewport=true})
 root.addView(label("STICKER SOUND / LAB 01",12f,green,true))
 root.addView(label("Probemos el sonido",29f,Color.WHITE,true))
 root.addView(label("3 stickers · Opus · Prueba de integración",14f,muted))
 STICKERS.forEach { item ->
 val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;background=bg(Color.rgb(25,42,43));setPadding(dp(10),dp(8),dp(10),dp(8))}
 root.addView(row,LinearLayout.LayoutParams(-1,dp(105)).apply{topMargin=dp(12)})
 row.addView(ImageView(this).apply{setImageBitmap(assets.open("1/"+item.name+".webp").use{BitmapFactory.decodeStream(it)});contentDescription=item.title},LinearLayout.LayoutParams(dp(88),dp(88)))
 val info=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(10),0,0,0)}
 row.addView(info,LinearLayout.LayoutParams(0,-2,1f));info.addView(label(item.title,18f,Color.WHITE,true));info.addView(label("Audio de prueba",12f,muted))
 row.addView(Button(this).apply{text="▶";contentDescription="Escuchar "+item.title;setOnClickListener{play(item)}},LinearLayout.LayoutParams(dp(58),dp(48)))
 }
 root.addView(Button(this).apply{text="Añadir a WhatsApp";isAllCaps=false;setTextColor(Color.rgb(8,30,22));background=bg(green);setOnClickListener{addPack("com.whatsapp")}},LinearLayout.LayoutParams(-1,dp(56)).apply{topMargin=dp(20)})
 root.addView(Button(this).apply{text="Añadir a WhatsApp Business";isAllCaps=false;setOnClickListener{addPack("com.whatsapp.w4b")}},LinearLayout.LayoutParams(-1,dp(52)))
 status=label("Requiere WhatsApp 2.26.48.10 o superior. Envía un sticker a tu propio chat y comprueba el sonido.",14f,muted)
 root.addView(status,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(12)})
 }
 private fun play(item:Sticker) {
 player?.release(); player=null
 try{val p=MediaPlayer();player=p;assets.openFd("1/"+item.name+".opus").use{p.setDataSource(it.fileDescriptor,it.startOffset,it.length)};p.prepare();p.start();status.text="Reproduciendo "+item.title}catch(e:Exception){player?.release();player=null;status.text="Error de audio: "+e.message}
 }
 private fun addPack(pkg:String) {
 try{val i=Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").apply{setPackage(pkg);putExtra("sticker_pack_id",PACK_ID);putExtra("sticker_pack_authority",AUTHORITY);putExtra("sticker_pack_name",PACK_NAME)};startActivityForResult(i,200);status.text="Confirma la importación en WhatsApp."}catch(e:Exception){status.text="Error al abrir WhatsApp: "+e.message}
 }
 @Deprecated("Android activity result") override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==200)status.text=if(resultCode==RESULT_OK)"Paquete añadido. Comprueba los sonidos en WhatsApp." else data?.getStringExtra("validation_error")?.let{"WhatsApp: "+it}?:"Importación cancelada o sin confirmación."}
 override fun onDestroy(){player?.release();player=null;super.onDestroy()}
}
