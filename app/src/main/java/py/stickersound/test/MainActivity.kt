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
import android.os.Build
import android.provider.MediaStore
import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
class MainActivity:Activity(){
 private val bgColor=Color.rgb(8,23,29)
 private val panel=Color.rgb(24,47,53)
 private val accent=Color.rgb(56,225,182)
 private val muted=Color.rgb(172,192,193)
 private lateinit var root:LinearLayout
 private lateinit var home:LinearLayout
 private lateinit var scroll:ScrollView
 private lateinit var nav:LinearLayout
 private var activePage=0
 private lateinit var libraryStatus:TextView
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
 private fun gradient()=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(13,119,117),Color.rgb(38,194,157),Color.rgb(24,135,149))).apply{cornerRadius=dp(24).toFloat()}
 private fun tile(icon:String,title:String,sub:String="",hero:Boolean=false,action:()->Unit):LinearLayout=LinearLayout(this).apply{
 orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(dp(9),dp(10),dp(9),dp(10))
 background=if(hero)gradient() else shape(panel,20)
 val symbol=label(icon,if(hero)40f else 28f,if(hero)Color.WHITE else accent,true).apply{gravity=Gravity.CENTER}
 add(this,symbol,margin=0)
 add(this,label(title,if(hero)19f else 14f,Color.WHITE,true).apply{gravity=Gravity.CENTER},margin=8)
 if(sub.isNotBlank())add(this,label(sub,12f,if(hero)Color.WHITE else muted).apply{gravity=Gravity.CENTER},margin=4)
 isClickable=true;isFocusable=true;setOnClickListener{action()}
 }
 private fun weighted(row:LinearLayout,v:View,weight:Float=1f,height:Int=-1,left:Int=0){
 row.addView(v,LinearLayout.LayoutParams(0,if(height<0)height else dp(height),weight).apply{leftMargin=dp(left)})
 }
 private fun go(page:Int){
 if(activePage==1 && page!=1)stopPreview()
 activePage=page
 home.visibility=if(page==0)View.VISIBLE else View.GONE
 editor.visibility=if(page==1)View.VISIBLE else View.GONE
 library.visibility=if(page==2)View.VISIBLE else View.GONE
 if(page==2)showLibrary()
 for(i in 0 until nav.childCount){
 val t=nav.getChildAt(i) as TextView
 t.setTextColor(if(i==page)accent else muted)
 t.background=if(i==page)shape(Color.rgb(26,61,61),14) else null
 }
 scroll.post{scroll.scrollTo(0,0)}
 }
 private fun selectMedia(){if(busy)return;AlertDialog.Builder(this).setTitle("Crear sticker").setItems(arrayOf("Desde un video","Desde una imagen")){_,i->if(i==0)pick("video/*",101)else pick("image/*",102)}.show()}
 private fun buildHome(){
 add(home,label("ESTUDIO MULTIMEDIA",11f,accent,true),margin=0)
 add(home,label("Crea. Recorta. Comparte.",23f,Color.WHITE,true),margin=4)
 add(home,label("Tus momentos, ahora con sonido."),margin=4)
 val top=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
 weighted(top,tile("♫","Crear sticker\ncon audio","Imagen o video",true){selectMedia()},2f)
 val side=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 side.addView(tile("✂","Recortar video"){pick("video/*",101)},LinearLayout.LayoutParams(-1,0,1f))
 side.addView(tile("▧","Desde imagen"){pick("image/*",102)},LinearLayout.LayoutParams(-1,0,1f).apply{topMargin=dp(10)})
 weighted(top,side,1f,left=10);add(home,top,214,20)
 add(home,label("VIDEO",17f,Color.WHITE,true),margin=24)
 val videos=LinearLayout(this)
 weighted(videos,tile("▶","Galería de\nvideos"){pick("video/*",101)})
 weighted(videos,tile("✂","Editor de\nvideo"){if(source!=null && video)go(1)else pick("video/*",101)},left=9)
 weighted(videos,tile("▤","Mis\nanimados"){go(2)},left=9)
 add(home,videos,112,10)
 add(home,label("IMAGEN Y AUDIO",17f,Color.WHITE,true),margin=24)
 val audio=LinearLayout(this)
 weighted(audio,tile("▧","Galería de\nfotos"){pick("image/*",102)})
 weighted(audio,tile("♫","Añadir\nsonido"){if(source==null){Toast.makeText(this,"Selecciona primero una imagen o video",Toast.LENGTH_SHORT).show();selectMedia()}else{go(1);pick("audio/*",103)}},left=9)
 weighted(audio,tile("≋","Recortar\naudio"){if(source==null){Toast.makeText(this,"Selecciona primero el sticker que deseas editar",Toast.LENGTH_SHORT).show();selectMedia()}else{go(1);pick("audio/*",103)}},left=9)
 add(home,audio,112,10)
 add(home,label("PRIVADO · SIN PUBLICIDAD · PROCESAMIENTO LOCAL",10f,muted,true).apply{gravity=Gravity.CENTER},margin=26)
 }
 override fun onCreate(b:Bundle?){
 super.onCreate(b);window.statusBarColor=bgColor;window.navigationBarColor=bgColor
 val shell=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(bgColor)}
 val header=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(18),dp(13),dp(18),dp(9))}
 header.addView(label("Sticker Sound Studio",22f,Color.WHITE,true),LinearLayout.LayoutParams(0,-2,1f))
 header.addView(label("0.3",12f,accent,true).apply{background=shape(panel,10);setPadding(dp(10),dp(6),dp(10),dp(6))})
 shell.addView(header)
 root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(9),dp(16),dp(24));setBackgroundColor(bgColor)}
 scroll=ScrollView(this).apply{isFillViewport=true;addView(root);isVerticalScrollBarEnabled=false}
 shell.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 nav=LinearLayout(this).apply{setPadding(dp(10),dp(7),dp(10),dp(8));setBackgroundColor(panel)}
 listOf("⌂\nInicio","✂\nEditor","▤\nPaquetes").forEachIndexed{i,t->weighted(nav,label(t,13f,muted,true).apply{gravity=Gravity.CENTER;setOnClickListener{go(i)}},height=56,left=if(i==0)0 else 6)}
 shell.addView(nav);setContentView(shell)
 home=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};add(root,home,margin=0);buildHome()
 editor=section();add(root,editor,margin=4)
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
 library=section();add(root,library,margin=4);libraryStatus=label("",14f,accent);showLibrary();refresh();go(0)
 val tint=ColorStateList.valueOf(accent)
 listOf(startBar,endBar,audioStartBar,audioEndBar).forEach{it.progressTintList=tint;it.thumbTintList=tint}
 keep.buttonTintList=tint
 }
 private fun pick(type:String,code:Int){
 if(busy)return;stopPreview()
 if(code!=103){
 if(Build.VERSION.SDK_INT>=33){
 try{startActivityForResult(Intent(MediaStore.ACTION_PICK_IMAGES).apply{this.type=type},code);return}catch(_:Exception){}
 }
 try{startActivityForResult(Intent(Intent.ACTION_PICK).apply{setDataAndType(if(code==101)MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI,type);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},code);return}catch(_:Exception){}
 try{startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply{this.type=type;addCategory(Intent.CATEGORY_OPENABLE)},code);return}catch(_:Exception){}
 }
 try{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);this.type=type},code)}catch(_:Exception){Toast.makeText(this,"No hay un selector disponible",Toast.LENGTH_LONG).show()}
 }
 private fun getDuration(u:Uri):Int{val r=MediaMetadataRetriever();return try{r.setDataSource(this,u);r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull()?:0}finally{r.release()}}
 @Deprecated("Activity result") override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
 super.onActivityResult(requestCode,resultCode,data)
 if(requestCode==200){val msg=if(resultCode==RESULT_OK)"Paquete añadido. Prueba los stickers en WhatsApp." else data?.getStringExtra("validation_error")?:"Importación sin confirmación.";status.text=msg;libraryStatus.text=msg;Toast.makeText(this,msg,Toast.LENGTH_LONG).show();return}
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
 status.text="Archivo seleccionado.";refresh();go(1)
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
 library.removeAllViews();add(library,label("Mis paquetes",22f,Color.WHITE,true),margin=0);add(library,libraryStatus,margin=4)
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
 try{startActivityForResult(Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").apply{setPackage(if(n==0)"com.whatsapp" else "com.whatsapp.w4b");putExtra("sticker_pack_id",id);putExtra("sticker_pack_authority",AUTHORITY);putExtra("sticker_pack_name",packName(id))},200)}catch(e:Exception){libraryStatus.text="No se pudo abrir WhatsApp: "+e.message}
 }.show()}
 @Deprecated("Back navigation") override fun onBackPressed(){if(activePage!=0)go(0)else super.onBackPressed()}
 override fun onPause(){super.onPause();stopPreview()}
 override fun onDestroy(){stopPreview();worker.shutdown();super.onDestroy()}
}
