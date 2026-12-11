package py.stickersound.test
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Typeface
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
class MainActivity:Activity(){
 private val bgColor=Color.rgb(12,23,27)
 private val panel=Color.rgb(24,42,46)
 private val accent=Color.rgb(51,224,160)
 private val muted=Color.rgb(172,192,193)
 private lateinit var root:LinearLayout
 private lateinit var editor:LinearLayout
 private lateinit var library:LinearLayout
 private lateinit var status:TextView
 private lateinit var sourceLabel:TextView
 private lateinit var audioLabel:TextView
 private lateinit var trimLabel:TextView
 private lateinit var audioTrimLabel:TextView
 private lateinit var startBar:SeekBar
 private lateinit var endBar:SeekBar
 private lateinit var audioStartBar:SeekBar
 private lateinit var audioEndBar:SeekBar
 private lateinit var videoView:VideoView
 private lateinit var photo:ImageView
 private lateinit var keep:CheckBox
 private lateinit var generate:Button
 private lateinit var pickVideo:Button
 private lateinit var pickImage:Button
 private lateinit var pickAudio:Button
 private lateinit var clearAudio:Button
 private lateinit var previewButton:Button
 private var source:Uri?=null
 private var alternate:Uri?=null
 private var video=false
 private var duration=0
 private var audioDuration=0
 private var updating=false
 private var busy=false
 private var previewing=false
 private var player:MediaPlayer?=null
 private val handler=Handler(Looper.getMainLooper())
 private val worker=Executors.newSingleThreadExecutor()
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun label(t:String,s:Float=14f,c:Int=muted,bold:Boolean=false)=TextView(this).apply{text=t;textSize=s;setTextColor(c);if(bold)setTypeface(null,Typeface.BOLD)}
 private fun shape(color:Int,r:Int=16)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
 private fun section()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=shape(panel);setPadding(dp(14),dp(14),dp(14),dp(14))}
 private fun add(parent:LinearLayout,v:View,h:Int=-2,margin:Int=8){parent.addView(v,LinearLayout.LayoutParams(-1,if(h<0)h else dp(h)).apply{topMargin=dp(margin)})}
 private fun button(t:String,primary:Boolean=false,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;textSize=15f;setTextColor(if(primary)bgColor else Color.WHITE);background=shape(if(primary)accent else Color.rgb(45,67,72),12);setOnClickListener{action()}}
 override fun onCreate(b:Bundle?){
 super.onCreate(b);window.statusBarColor=bgColor;window.navigationBarColor=bgColor
 root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(18),dp(16),dp(24));setBackgroundColor(bgColor)}
 setContentView(ScrollView(this).apply{isFillViewport=true;addView(root)})
 add(root,label("STICKER SOUND  /  STUDIO",12f,accent,true),margin=0)
 add(root,label("Crea. Recorta. Comparte.",27f,Color.WHITE,true),margin=3)
 add(root,label("Editor local · Versión 0.2 de prueba"),margin=2)
 editor=section();add(root,editor,margin=16)
 add(editor,label("01  ·  Selecciona tu contenido",17f,Color.WHITE,true),margin=0)
 pickVideo=button("Elegir video de galería",true){pick("video/*",101)}
 pickImage=button("Elegir imagen"){pick("image/*",102)}
 add(editor,pickVideo,49);add(editor,pickImage,49)
 sourceLabel=label("No seleccionaste ningún archivo");add(editor,sourceLabel)
 videoView=VideoView(this).apply{visibility=View.GONE;setOnPreparedListener{it.isLooping=false;seekTo(startBar.progress)};setOnCompletionListener{stopPreview()};setOnErrorListener{_,_,_->status.text="No se pudo previsualizar el video.";true}}
 photo=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_CENTER;visibility=View.GONE}
 add(editor,videoView,210);add(editor,photo,210)
 trimLabel=label("Selecciona el fragmento");add(editor,trimLabel)
 startBar=SeekBar(this);endBar=SeekBar(this)
 add(editor,label("Inicio"));add(editor,startBar);add(editor,label("Final"));add(editor,endBar)
 startBar.setOnSeekBarChangeListener(listener(true,false));endBar.setOnSeekBarChangeListener(listener(false,false))
 previewButton=button("▶  Previsualizar fragmento"){preview()}
 add(editor,previewButton,48)
 add(editor,label("02  ·  Sonido",17f,Color.WHITE,true),margin=18)
 keep=CheckBox(this).apply{text="Conservar audio original del video";setTextColor(Color.WHITE);isChecked=true}
 add(editor,keep)
 pickAudio=button("Elegir otro audio"){pick("audio/*",103)};add(editor,pickAudio,48)
 clearAudio=button("Quitar audio alternativo"){alternate=null;audioDuration=0;refresh()};add(editor,clearAudio,48)
 audioLabel=label("Sin audio alternativo");add(editor,audioLabel)
 audioTrimLabel=label("");add(editor,audioTrimLabel)
 audioStartBar=SeekBar(this);audioEndBar=SeekBar(this)
 add(editor,audioStartBar);add(editor,audioEndBar)
 audioStartBar.setOnSeekBarChangeListener(listener(true,true));audioEndBar.setOnSeekBarChangeListener(listener(false,true))
 generate=button("Crear sticker",true){convert()};add(editor,generate,54)
 status=label("Elige una imagen o un video para empezar.",14f,accent);add(editor,status)
 library=section();add(root,library,margin=16);showLibrary();refresh()
 }
 private fun pick(type:String,code:Int){if(busy)return;stopPreview();startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);this.type=type},code)}
 private fun getDuration(u:Uri):Int{val r=MediaMetadataRetriever();return try{r.setDataSource(this,u);r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull()?:0}finally{r.release()}}
 @Deprecated("Activity result") override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
 super.onActivityResult(requestCode,resultCode,data)
 if(requestCode==200){status.text=if(resultCode==RESULT_OK)"Paquete añadido. Prueba los stickers en WhatsApp." else data?.getStringExtra("validation_error")?:"Importación sin confirmación.";return}
 if(resultCode!=RESULT_OK)return
 val u=data?.data?:return
 try{
 if(requestCode==103){val d=getDuration(u);require(d>0){"Audio inválido"};alternate=u;audioDuration=d;updating=true;audioStartBar.max=d;audioEndBar.max=d;audioStartBar.progress=0;audioEndBar.progress=d.coerceAtMost(10000);updating=false}
 else if(requestCode==101 || requestCode==102){
 val v=requestCode==101;val d=if(v)getDuration(u) else 0
 if(v)require(d>=250){"El video debe durar al menos 0,25 s."}
 source=u;video=v;duration=d;alternate=null;audioDuration=0;keep.isChecked=true
 updating=true;startBar.max=d;endBar.max=d;startBar.progress=0;endBar.progress=d.coerceAtMost(10000);updating=false
 if(v){photo.visibility=View.GONE;videoView.visibility=View.VISIBLE;videoView.setVideoURI(u)}else{videoView.stopPlayback();videoView.visibility=View.GONE;photo.visibility=View.VISIBLE;photo.setImageURI(u)}
 }
 status.text="Archivo seleccionado.";refresh()
 }catch(e:Exception){status.text=e.message?:"No se pudo abrir el archivo"}
 }
 private fun time(ms:Int)=String.format(Locale.US,"%d:%05.2f",ms/60000,(ms%60000)/1000.0)
 private fun listener(isStart:Boolean,audio:Boolean)=object:SeekBar.OnSeekBarChangeListener{
 override fun onStartTrackingTouch(s:SeekBar){stopPreview()}
 override fun onStopTrackingTouch(s:SeekBar){if(!audio && video)videoView.seekTo(startBar.progress)}
 override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean){
 if(updating || !user)return
 val a=if(audio)audioStartBar else startBar;val z=if(audio)audioEndBar else endBar
 val d=if(audio)audioDuration else duration;val min=250.coerceAtMost(d)
 updating=true
 if(isStart){a.progress=p.coerceAtMost((d-min).coerceAtLeast(0));if(z.progress<a.progress+min)z.progress=a.progress+min;if(z.progress-a.progress>10000)z.progress=a.progress+10000}
 else{z.progress=p.coerceAtLeast(min);if(a.progress>z.progress-min)a.progress=z.progress-min;if(z.progress-a.progress>10000)a.progress=z.progress-10000}
 updating=false;refresh()
 }
 }
 private fun refresh(){
 sourceLabel.text=if(source==null)"No seleccionaste ningún archivo" else if(video)"Video seleccionado · "+time(duration) else "Imagen seleccionada"
 trimLabel.text="Inicio "+time(startBar.progress)+"   |   Final "+time(endBar.progress)+"   |   "+time(endBar.progress-startBar.progress)
 trimLabel.visibility=if(video)View.VISIBLE else View.GONE
 startBar.visibility=trimLabel.visibility;endBar.visibility=trimLabel.visibility
 keep.visibility=if(video)View.VISIBLE else View.GONE
 previewButton.isEnabled=video && source!=null && !busy
 audioLabel.text=if(alternate!=null)"Audio alternativo seleccionado" else "Sin audio alternativo"
 audioTrimLabel.text="Audio: "+time(audioStartBar.progress)+" — "+time(audioEndBar.progress)
 audioTrimLabel.visibility=if(alternate!=null)View.VISIBLE else View.GONE;audioStartBar.visibility=audioTrimLabel.visibility;audioEndBar.visibility=audioTrimLabel.visibility
 generate.isEnabled=source!=null && !busy
 listOf(pickVideo,pickImage,pickAudio,clearAudio).forEach{it.isEnabled=!busy}
 startBar.isEnabled=!busy;endBar.isEnabled=!busy;audioStartBar.isEnabled=!busy;audioEndBar.isEnabled=!busy;keep.isEnabled=!busy
 }
 private fun stopPreview(){previewing=false;handler.removeCallbacks(tick);if(::videoView.isInitialized && videoView.isPlaying)videoView.pause();player?.release();player=null}
 private val tick=object:Runnable{override fun run(){if(!previewing)return;if(videoView.currentPosition>=endBar.progress){stopPreview();videoView.seekTo(startBar.progress)}else handler.postDelayed(this,50)}}
 private fun preview(){if(!video)return;stopPreview();videoView.seekTo(startBar.progress);previewing=true;videoView.start();handler.postDelayed(tick,100)}
 private fun convert(){
 val u=source?:return
 if(busy)return
 stopPreview();busy=true;refresh()
 val v=video;val a=startBar.progress;val z=endBar.progress;val k=keep.isChecked;val alt=alternate;val aa=audioStartBar.progress;val az=audioEndBar.progress
 worker.execute{
 try{Converter.create(this,u,v,a,z,k,alt,aa,az){msg->runOnUiThread{status.text=msg}}
 runOnUiThread{busy=false;status.text="Sticker guardado. Añade al menos 3 del mismo tipo para exportar.";showLibrary();refresh()}
 }catch(e:Throwable){runOnUiThread{busy=false;status.text="Error: "+(e.message?:"No se pudo convertir.");refresh()}}
 }
 }
 private fun showLibrary(){
 library.removeAllViews();add(library,label("03  ·  Mis paquetes",20f,Color.WHITE,true),margin=0)
 PACKS.forEach{id->
 val items=stickers(this,id)
 add(library,label(packName(id)+"  ·  "+items.size+"/30",17f,Color.WHITE,true),margin=15)
 if(items.isEmpty())add(library,label("Todavía no hay stickers."))
 items.forEach{f->
 val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 val iv=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
 try{iv.setImageDrawable(ImageDecoder.decodeDrawable(ImageDecoder.createSource(f)));(iv.drawable as? AnimatedImageDrawable)?.start()}catch(e:Exception){}
 row.addView(iv,LinearLayout.LayoutParams(dp(62),dp(62)))
 val sound=File(f.parentFile,f.nameWithoutExtension+".opus")
 row.addView(label((f.length()/1024).toString()+" KB · "+if(sound.exists())"Con audio" else "Sin audio",13f,Color.WHITE),LinearLayout.LayoutParams(0,-2,1f))
 row.addView(button("▶"){if(sound.exists()){stopPreview();try{player=MediaPlayer().apply{setDataSource(sound.path);prepare();start()}}catch(e:Exception){status.text="Error de reproducción"}}},LinearLayout.LayoutParams(dp(46),dp(46)))
 row.addView(button("×"){if(!busy)AlertDialog.Builder(this).setMessage("¿Eliminar este sticker del paquete?").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar"){_,_->f.delete();sound.delete();bump(this,id);showLibrary()}.show()},LinearLayout.LayoutParams(dp(46),dp(46)))
 add(library,row,64)
 }
 val b=button(if(items.size<3)"Faltan "+(3-items.size)+" stickers para exportar" else "Añadir paquete a WhatsApp",true){if(!busy)chooseWhatsApp(id)}
 b.isEnabled=items.size>=3;add(library,b,50)
 }
 add(library,label("WhatsApp requiere 3–30 stickers del mismo tipo por paquete."))
 }
 private fun chooseWhatsApp(id:String){AlertDialog.Builder(this).setTitle("Exportar paquete").setItems(arrayOf("WhatsApp","WhatsApp Business")){_,n->
 try{startActivityForResult(Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").apply{setPackage(if(n==0)"com.whatsapp" else "com.whatsapp.w4b");putExtra("sticker_pack_id",id);putExtra("sticker_pack_authority",AUTHORITY);putExtra("sticker_pack_name",packName(id))},200)}catch(e:Exception){status.text="No se pudo abrir WhatsApp: "+e.message}
 }.show()}
 override fun onPause(){super.onPause();stopPreview()}
 override fun onDestroy(){stopPreview();worker.shutdown();super.onDestroy()}
}
