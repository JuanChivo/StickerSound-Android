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
 private val bgColor=Color.rgb(15,20,44)
 private val panel=Color.rgb(33,39,72)
 private val accent=Color.rgb(86,235,224)
 private val muted=Color.rgb(183,190,219)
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
 private lateinit var cropView:CropView
 private lateinit var sceneView:VideoView
 private lateinit var timeline:SceneTimeline
 private lateinit var sceneTools:LinearLayout
 private lateinit var scenePlay:Button
 private lateinit var cropControls:LinearLayout
 private var sceneUri:Uri?=null
 private var scenePlayer:MediaPlayer?=null
 private var sceneAt=0
 private var scenePlaying=false
 private var sceneDragging=false
 private var sceneRequest=0
 private var lastSceneSeek=0L
 private lateinit var zoomBar:SeekBar
 private lateinit var zoomLabel:TextView
 private lateinit var resetCrop:Button
 private var frameReady=false
 private var frameTicket=0
 private var previewDialog:AlertDialog?=null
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
 private var player:MediaPlayer?=null
 private val handler=Handler(Looper.getMainLooper())
 private val worker=Executors.newSingleThreadExecutor()
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun label(t:String,s:Float=14f,c:Int=muted,bold:Boolean=false)=TextView(this).apply{text=t;textSize=s;setTextColor(c);if(bold)setTypeface(null,Typeface.BOLD)}
 private fun shape(color:Int,r:Int=16)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
 private fun section()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=shape(panel);setPadding(dp(14),dp(14),dp(14),dp(14))}
 private fun add(parent:LinearLayout,v:View,h:Int=-2,margin:Int=8){parent.addView(v,LinearLayout.LayoutParams(-1,if(h<0)h else dp(h)).apply{topMargin=dp(margin)})}
 private fun button(t:String,primary:Boolean=false,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;textSize=15f;setTextColor(Color.WHITE);background=if(primary)gradient() else shape(Color.rgb(56,64,106),12);setOnClickListener{action()}}
 private fun gradient()=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(0,137,158),Color.rgb(45,124,227),Color.rgb(126,75,211))).apply{cornerRadius=dp(24).toFloat()}
 private fun tile(icon:String,title:String,sub:String="",hero:Boolean=false,action:()->Unit):LinearLayout=LinearLayout(this).apply{
 orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(dp(9),dp(10),dp(9),dp(10))
 background=if(hero)gradient() else GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(65,60,127),Color.rgb(36,70,113))).apply{cornerRadius=dp(20).toFloat()}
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
 if(busy && page!=activePage)return
 if(activePage==1 && page!=1){stopPreview();stopScene(true)}
 activePage=page
 home.visibility=if(page==0)View.VISIBLE else View.GONE
 editor.visibility=if(page==1)View.VISIBLE else View.GONE
 library.visibility=if(page==2)View.VISIBLE else View.GONE
 if(page==2)showLibrary()
 nav.visibility=if(page==1)View.GONE else View.VISIBLE
 for(i in 0 until nav.childCount){
 val t=nav.getChildAt(i) as TextView
 val selected=(i==0&&page==0)||(i==1&&page==2)
 t.setTextColor(if(selected)accent else muted)
 t.background=if(selected)shape(Color.rgb(51,57,108),14) else null
 }
 scroll.post{scroll.scrollTo(0,0)}
 }
 private fun selectMedia(){if(busy)return;AlertDialog.Builder(this).setTitle("Crear sticker").setItems(arrayOf("Desde un video","Desde una imagen")){_,i->if(i==0)pick("video/*",101)else pick("image/*",102)}.show()}
 private fun buildHome(){
 add(home,label("CREA A TU MANERA",11f,accent,true),margin=0)
 add(home,label("Dale vida a tus stickers",25f,Color.WHITE,true),margin=5)
 add(home,label("Elige una foto o video y añade sonido."),margin=5)
 add(home,tile("▶","Crear desde video","Recorta el fragmento y conserva su audio",true){pick("video/*",101)},210,24)
 add(home,tile("▧","Crear desde imagen","Encuadra una foto y añade sonido"){pick("image/*",102)},145,14)
 add(home,label("Tus creaciones se guardan en Paquetes.",13f,muted).apply{gravity=Gravity.CENTER},margin=24)
 add(home,label("SIN PUBLICIDAD  ·  PROCESAMIENTO LOCAL",10f,muted,true).apply{gravity=Gravity.CENTER},margin=14)
 }
 override fun onCreate(b:Bundle?){
 super.onCreate(b);window.statusBarColor=bgColor;window.navigationBarColor=bgColor
 val shell=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(bgColor)}
 val header=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(18),dp(13),dp(18),dp(9))}
 header.addView(ImageView(this).apply{setImageResource(R.drawable.studio_icon);scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription="Logo Sticker Sound Studio"},LinearLayout.LayoutParams(dp(34),dp(34)).apply{rightMargin=dp(8)})
 header.addView(label("Sticker Sound Studio",18f,Color.WHITE,true),LinearLayout.LayoutParams(0,-2,1f))
 header.addView(label("0.7",12f,accent,true).apply{background=shape(panel,10);setPadding(dp(10),dp(6),dp(10),dp(6))})
 shell.addView(header)
 root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(9),dp(16),dp(24));setBackgroundColor(bgColor)}
 scroll=ScrollView(this).apply{isFillViewport=true;addView(root);isVerticalScrollBarEnabled=false}
 shell.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 nav=LinearLayout(this).apply{setPadding(dp(10),dp(7),dp(10),dp(8));setBackgroundColor(panel)}
 listOf("⌂\nInicio","▤\nPaquetes").forEachIndexed{i,t->weighted(nav,label(t,13f,muted,true).apply{gravity=Gravity.CENTER;setOnClickListener{go(if(i==0)0 else 2)}},height=56,left=if(i==0)0 else 6)}
 shell.addView(nav);setContentView(shell)
 home=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};add(root,home,margin=0);buildHome()
 editor=section();add(root,editor,margin=4)
 add(editor,button("‹  Volver al inicio"){go(0)},44,0)
 add(editor,label("Editor de sticker",22f,Color.WHITE,true),margin=12)
 pickVideo=button("Cambiar archivo"){selectMedia()}
 pickImage=button("Elegir imagen"){pick("image/*",102)}.apply{visibility=View.GONE}
 sourceLabel=label("Selecciona una imagen o video");add(editor,sourceLabel)
 add(editor,label("01  ·  Encuadre",17f,Color.WHITE,true),margin=16)
 cropView=CropView(this);add(editor,cropView,280)
 sceneView=VideoView(this).apply{
 visibility=View.GONE
 setOnPreparedListener{mp->scenePlayer=mp;mp.isLooping=false;applySceneSeek()}
 setOnCompletionListener{scenePlaying=false;scenePlay.text="▶ Reproducir";handler.removeCallbacks(sceneTick)}
 setOnErrorListener{_,_,_->stopScene(true);status.text="No se pudo reproducir el video original.";true}
 }
 add(editor,sceneView,280)
 cropControls=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 add(editor,cropControls,margin=0)
 add(cropControls,label("Arrastra el cuadro o usa dos dedos para ampliar.",12f))
 zoomLabel=label("Zoom 1,0×");add(cropControls,zoomLabel)
 zoomBar=SeekBar(this).apply{max=300}
 add(cropControls,zoomBar)
 zoomBar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
 override fun onStartTrackingTouch(s:SeekBar){}
 override fun onStopTrackingTouch(s:SeekBar){}
 override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean){if(user)cropView.setZoom(1f+p/100f)}
 })
 cropView.changed={spec->zoomLabel.text=String.format(Locale.US,"Zoom %.2f×",spec.zoom);zoomBar.progress=((spec.zoom-1f)*100f).toInt()}
 resetCrop=button("Restablecer encuadre"){cropView.reset()};add(cropControls,resetCrop,42)
 trimLabel=label("Selecciona el fragmento");add(editor,trimLabel)
 startBar=SeekBar(this);endBar=SeekBar(this)
 sceneTools=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 add(editor,sceneTools,margin=4)
 timeline=SceneTimeline(this);add(sceneTools,timeline,76)
 add(sceneTools,label("Arrastra los extremos para recortar; toca una escena para escucharla.",12f))
 val playback=LinearLayout(this)
 scenePlay=button("▶ Reproducir"){if(scenePlaying){pauseScene()}else{sceneDragging=false;seekScene(if(sceneAt>=endBar.progress-100)startBar.progress else sceneAt,true)}}
 weighted(playback,scenePlay,height=48)
 previewButton=button("Encuadre"){stopScene(true);loadFrame(false,sceneAt)}
 weighted(playback,previewButton,height=48,left=8);add(sceneTools,playback,48)
 timeline.changed={a,z,at,finished->
 updating=true;startBar.progress=a;endBar.progress=z;updating=false
 sceneDragging=!finished;trimLabel.text="Inicio "+time(a)+"  |  Final "+time(z)+"  |  "+time(z-a)
 seekScene(at,finished)
 }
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
 generate=button("▶  Previsualizar y guardar",true){convert()};add(editor,generate,54)
 add(editor,pickVideo,45)
 status=label("Ajusta el encuadre y el sonido.",14f,accent);add(editor,status)
 library=section();add(root,library,margin=4);libraryStatus=label("",14f,accent);showLibrary();refresh();go(0)
 val tint=ColorStateList.valueOf(accent)
 listOf(startBar,endBar,audioStartBar,audioEndBar,zoomBar).forEach{it.progressTintList=tint;it.thumbTintList=tint}
 keep.buttonTintList=tint
 }
 private fun pick(type:String,code:Int){
 if(busy)return;stopPreview();stopScene(true)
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
 stopScene(true);source=u;video=v;duration=d;alternate=null;audioDuration=0;keep.isChecked=true;sceneAt=0
 updating=true;startBar.max=d;endBar.max=d;startBar.progress=0;endBar.progress=d.coerceAtMost(10000);updating=false
 frameReady=false;cropView.setFrame(null,true);timeline.configure(d,0,endBar.progress);loadFrame(true);if(v)loadThumbnails(u,d)
 }
 status.text="Archivo seleccionado.";refresh();go(1)
 }catch(e:Exception){status.text=e.message?:"No se pudo abrir el archivo";Toast.makeText(this,status.text,Toast.LENGTH_LONG).show()}
 }
 private fun time(ms:Int)=String.format(Locale.US,"%d:%05.2f",ms/60000,(ms%60000)/1000.0)
 private fun listener(isStart:Boolean,audio:Boolean)=object:SeekBar.OnSeekBarChangeListener{
 override fun onStartTrackingTouch(s:SeekBar){stopPreview()}
 override fun onStopTrackingTouch(s:SeekBar){if(!audio && video)loadFrame(false)}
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
 sceneTools.visibility=trimLabel.visibility;timeline.isEnabled=!busy && video;scenePlay.isEnabled=!busy && video
 keep.visibility=if(video)View.VISIBLE else View.GONE
 previewButton.isEnabled=video && source!=null && !busy
 clearAudio.visibility=if(alternate!=null)View.VISIBLE else View.GONE
 audioLabel.text=if(alternate!=null)"Audio alternativo seleccionado" else "Sin audio alternativo"
 audioTrimLabel.text="Audio: "+time(audioStartBar.progress)+" — "+time(audioEndBar.progress)
 audioTrimLabel.visibility=if(alternate!=null)View.VISIBLE else View.GONE;audioStartBar.visibility=audioTrimLabel.visibility;audioEndBar.visibility=audioTrimLabel.visibility
 generate.isEnabled=source!=null && frameReady && !busy
 cropView.setEditable(!busy && frameReady);zoomBar.isEnabled=!busy && frameReady;resetCrop.isEnabled=!busy && frameReady
 listOf(pickVideo,pickImage,pickAudio,clearAudio).forEach{it.isEnabled=!busy}
 startBar.isEnabled=!busy;endBar.isEnabled=!busy;audioStartBar.isEnabled=!busy;audioEndBar.isEnabled=!busy;keep.isEnabled=!busy
 }
 private fun stopPreview(){player?.release();player=null}
 private fun loadFrame(reset:Boolean,at:Int=startBar.progress){
 val u=source?:return
 val ticket=++frameTicket;val v=video;val ms=at.coerceIn(0,(duration-1).coerceAtLeast(0))
 frameReady=false;refresh();status.text="Cargando encuadre…"
 worker.execute{
 try{
 val bitmap=if(v){
 val r=MediaMetadataRetriever()
 try{r.setDataSource(this,u);r.getScaledFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST,1000,1000)?:error("No se encontró un fotograma")}finally{r.release()}
 }else ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,u)){decoder,info,_->
 val maxSide=maxOf(info.size.width,info.size.height);decoder.setTargetSampleSize((maxSide/1400).coerceAtLeast(1));decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
 }
 runOnUiThread{if(ticket==frameTicket&&!isDestroyed){cropView.setFrame(bitmap,reset);frameReady=true;status.text="Ajusta el encuadre y el sonido.";refresh()}}
 }catch(e:Throwable){runOnUiThread{if(ticket==frameTicket&&!isDestroyed){status.text="No se pudo cargar el encuadre: "+(e.message?:"archivo no compatible");refresh()}}}
 }
 }
 private fun loadThumbnails(u:Uri,d:Int){
 worker.execute{
 val r=MediaMetadataRetriever()
 try{r.setDataSource(this,u);val frames=(0 until 8).map{i->try{r.getScaledFrameAtTime((d.toLong()*i/8)*1000,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,160,120)}catch(_:Exception){null}}
 runOnUiThread{if(!isDestroyed&&source==u)timeline.setFrames(frames)}
 }catch(_:Exception){}finally{r.release()}
 }
 }
 private val sceneTick=object:Runnable{override fun run(){
 if(!scenePlaying||sceneUri==null)return
 if(scenePlayer!=null){
 val p=sceneView.currentPosition;timeline.position(p)
 if(!sceneDragging&&p>=endBar.progress){pauseScene();sceneAt=startBar.progress;timeline.position(sceneAt);return}
 }
 handler.postDelayed(this,65)
 }}
 private fun pauseScene(){
 sceneRequest++;scenePlaying=false;sceneDragging=false;handler.removeCallbacks(sceneTick)
 if(scenePlayer!=null){sceneAt=sceneView.currentPosition.coerceIn(startBar.progress,endBar.progress);sceneView.pause()}
 scenePlay.text="▶ Reproducir"
 }
 private fun stopScene(showCrop:Boolean){
 if(!::sceneView.isInitialized)return
 pauseScene();sceneView.stopPlayback();scenePlayer=null;sceneUri=null
 if(showCrop){sceneView.visibility=View.GONE;cropView.visibility=View.VISIBLE;cropControls.visibility=View.VISIBLE}
 }
 private fun applySceneSeek(){
 val mp=scenePlayer?:return
 if(!scenePlaying)return
 try{mp.seekTo(sceneAt.toLong(),MediaPlayer.SEEK_CLOSEST);sceneView.start()}catch(_:Exception){}
 }
 private fun seekScene(at:Int,finished:Boolean){
 val u=source?:return
 if(!video||busy)return
 stopPreview()
 sceneAt=at.coerceIn(startBar.progress,(endBar.progress-1).coerceAtLeast(startBar.progress))
 scenePlaying=true;scenePlay.text="Ⅱ Pausar";cropView.visibility=View.GONE;cropControls.visibility=View.GONE;sceneView.visibility=View.VISIBLE
 timeline.position(sceneAt)
 if(sceneUri!=u){scenePlayer=null;sceneUri=u;sceneView.setVideoURI(u)}
 val now=android.os.SystemClock.uptimeMillis()
 if(finished||now-lastSceneSeek>=140L){lastSceneSeek=now;applySceneSeek()}
 handler.removeCallbacks(sceneTick);handler.postDelayed(sceneTick,90)
 }
 private fun showDraft(file:File,v:Boolean){
 val work=file.parentFile?:return
 val sound=File(work,"sound.opus")
 val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),dp(12))}
 val image=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_CENTER;background=shape(Color.rgb(17,22,45),14)}
 val drawable=try{ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))}catch(e:Exception){work.deleteRecursively();status.text="No se pudo reproducir la vista previa.";return}
 image.setImageDrawable(drawable);add(content,image,250,0)
 add(content,label(if(sound.exists())"Sticker con audio · archivo definitivo" else "Sticker sin audio · archivo definitivo",13f,muted).apply{gravity=Gravity.CENTER})
 fun play(){
 stopPreview()
 (drawable as? AnimatedImageDrawable)?.apply{stop();repeatCount=0;start()}
 if(sound.exists())try{player=MediaPlayer().apply{setDataSource(sound.path);prepare();start()}}catch(e:Exception){status.text="No se pudo reproducir el audio.";Toast.makeText(this,"Audio no reproducible",Toast.LENGTH_SHORT).show()}
 }
 add(content,button("▶  Reproducir otra vez"){play()},46)
 val dialog=AlertDialog.Builder(this).setTitle("Vista previa del sticker").setView(content)
 .setNegativeButton("Seguir editando",null)
 .setPositiveButton("Guardar"){_,_->
 try{Converter.saveDraft(this,file,v);status.text="Sticker guardado.";libraryStatus.text="Sticker guardado. Añade 3 del mismo tipo para exportar.";showLibrary();go(2)}
 catch(e:Exception){status.text="No se pudo guardar: "+e.message;Toast.makeText(this,status.text,Toast.LENGTH_LONG).show()}
 }.create()
 previewDialog=dialog
 dialog.setOnDismissListener{(drawable as? AnimatedImageDrawable)?.stop();stopPreview();work.deleteRecursively();previewDialog=null}
 dialog.show();play()
 }
 private fun convert(){
 val u=source?:return
 if(busy || !frameReady)return
 stopPreview();stopScene(true);busy=true;refresh()
 val v=video;val a=startBar.progress;val z=endBar.progress;val k=keep.isChecked;val alt=alternate;val aa=audioStartBar.progress;val az=audioEndBar.progress;val crop=cropView.spec
 worker.execute{
 try{val draft=Converter.render(this,u,v,a,z,k,alt,aa,az,crop){msg->runOnUiThread{status.text=msg}}
 runOnUiThread{if(isDestroyed){draft.parentFile?.deleteRecursively()}else{busy=false;status.text="Vista previa preparada.";refresh();showDraft(draft,v)}}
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
 @Deprecated("Back navigation") override fun onBackPressed(){if(busy)return;if(activePage!=0)go(0)else super.onBackPressed()}
 override fun onPause(){super.onPause();stopPreview();stopScene(true)}
 override fun onDestroy(){previewDialog?.dismiss();stopPreview();stopScene(true);worker.shutdown();super.onDestroy()}
}
