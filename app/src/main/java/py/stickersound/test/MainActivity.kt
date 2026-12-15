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
import android.graphics.Matrix
import android.view.TextureView
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.View
import android.widget.*
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
class MainActivity:Activity(){
 private val bgColor=Color.rgb(12,16,23)
 private val panel=Color.rgb(23,29,40)
 private val accent=Color.rgb(86,235,224)
 private val muted=Color.rgb(183,190,219)
 private lateinit var root:LinearLayout
 private lateinit var home:LinearLayout
 private lateinit var scroll:ScrollView
 private lateinit var nav:LinearLayout
 private var activePage=0
 private lateinit var libraryStatus:TextView
 private lateinit var editor:LinearLayout
 private lateinit var editorActions:LinearLayout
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
 private lateinit var sceneView:TextureView
 private lateinit var visor:FrameLayout
 private lateinit var draftView:ImageView
 private lateinit var previewControls:LinearLayout
 private lateinit var progress:ProgressBar
 private lateinit var visorLabel:TextView
 private var surface:Surface?=null
 private var pendingSurfaceSeek=false
 private var prepared=false
 private var seeking=false
 private var pendingAt=0
 private var draft:File?=null
 private lateinit var timeline:SceneTimeline
 private lateinit var sceneTools:LinearLayout
 private lateinit var scenePlay:Button
 private lateinit var cropControls:LinearLayout
 private var sceneUri:Uri?=null
 private var scenePlayer:MediaPlayer?=null
 private var sceneAt=0
 private var scenePlaying=false
 private var sceneDragging=false
 private lateinit var zoomBar:SeekBar
 private lateinit var zoomLabel:TextView
 private lateinit var resetCrop:Button
 private var frameReady=false
 private var frameTicket=0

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
 private fun button(t:String,primary:Boolean=false,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;textSize=15f;setTextColor(Color.WHITE);background=if(primary)gradient() else shape(Color.rgb(36,45,62),12);setOnClickListener{action()}}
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
 if(activePage==1 && page!=1){closeDraft();stopPreview();stopScene(true)}
 activePage=page
 home.visibility=if(page==0)View.VISIBLE else View.GONE
 editor.visibility=if(page==1)View.VISIBLE else View.GONE
 library.visibility=if(page==2)View.VISIBLE else View.GONE
 if(page==2)showLibrary()
 nav.visibility=if(page==1)View.GONE else View.VISIBLE
 editorActions.visibility=if(page==1)View.VISIBLE else View.GONE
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
 header.addView(label("0.10",12f,accent,true).apply{background=shape(panel,10);setPadding(dp(10),dp(6),dp(10),dp(6))})
 shell.addView(header)
 root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(9),dp(16),dp(24));setBackgroundColor(bgColor)}
 scroll=ScrollView(this).apply{isFillViewport=true;addView(root);isVerticalScrollBarEnabled=false}
 shell.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 nav=LinearLayout(this).apply{setPadding(dp(10),dp(7),dp(10),dp(8));setBackgroundColor(panel)}
 listOf("⌂\nInicio","▤\nPaquetes").forEachIndexed{i,t->weighted(nav,label(t,13f,muted,true).apply{gravity=Gravity.CENTER;setOnClickListener{go(if(i==0)0 else 2)}},height=56,left=if(i==0)0 else 6)}
 editorActions=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),0,dp(16),dp(9));setBackgroundColor(bgColor)}
 shell.addView(editorActions);shell.addView(nav);setContentView(shell)
 home=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};add(root,home,margin=0);buildHome()
 editor=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};add(root,editor,margin=0)
 val titleRow=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 titleRow.addView(button("‹"){go(0)}.apply{contentDescription="Volver al inicio"},LinearLayout.LayoutParams(dp(44),dp(42)))
 titleRow.addView(label("  Editar sticker",21f,Color.WHITE,true),LinearLayout.LayoutParams(0,-2,1f))
 pickVideo=button("Cambiar"){selectMedia()}
 titleRow.addView(pickVideo,LinearLayout.LayoutParams(dp(84),dp(42)))
 add(editor,titleRow,44,0)
 pickImage=button("Elegir imagen"){pick("image/*",102)}.apply{visibility=View.GONE}
 sourceLabel=label("Selecciona una imagen o video",12f);add(editor,sourceLabel,margin=4)
 visor=object:FrameLayout(this){
  override fun onMeasure(w:Int,h:Int){val side=View.MeasureSpec.getSize(w);super.onMeasure(w,View.MeasureSpec.makeMeasureSpec(side,View.MeasureSpec.EXACTLY))}
 }.apply{background=shape(Color.rgb(8,12,19),18);clipToOutline=true}
 cropView=CropView(this)
 sceneView=TextureView(this).apply{
  alpha=0f
  surfaceTextureListener=object:TextureView.SurfaceTextureListener{
   override fun onSurfaceTextureAvailable(t:SurfaceTexture,w:Int,h:Int){if(scenePlaying||sceneDragging||pendingSurfaceSeek)openScene()}
   override fun onSurfaceTextureSizeChanged(t:SurfaceTexture,w:Int,h:Int){updateSceneTransform()}
   override fun onSurfaceTextureUpdated(t:SurfaceTexture){}
   override fun onSurfaceTextureDestroyed(t:SurfaceTexture):Boolean{stopScene(draft==null);return true}
  }
 }
 draftView=ImageView(this).apply{visibility=View.GONE;scaleType=ImageView.ScaleType.FIT_CENTER;setBackgroundColor(Color.rgb(8,12,19))}
 listOf(cropView,sceneView,draftView).forEach{visor.addView(it,FrameLayout.LayoutParams(-1,-1))}
 add(editor,visor,margin=10)
 visorLabel=label("ENCUADRE   ·   Arrastrá o usá dos dedos",11f,accent,true).apply{gravity=Gravity.CENTER_VERTICAL;maxLines=1}
 add(editor,visorLabel,25,3)
 cropControls=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 add(editor,cropControls,margin=0)

 zoomLabel=label("Zoom 1,0×",12f)
 zoomBar=SeekBar(this).apply{max=300}

 zoomBar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
 override fun onStartTrackingTouch(s:SeekBar){}
 override fun onStopTrackingTouch(s:SeekBar){}
 override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean){if(user){if(sceneView.alpha>0f){stopScene(true);loadFrame(false,sceneAt)};cropView.setZoom(1f+p/100f)}}
 })
 cropView.changed={spec->zoomLabel.text=String.format(Locale.US,"Zoom %.2f×",spec.zoom);zoomBar.progress=((spec.zoom-1f)*100f).toInt();updateSceneTransform()}
 resetCrop=button("Restablecer"){if(sceneView.alpha>0f){stopScene(true);loadFrame(false,sceneAt)};cropView.reset()}
 val zoomRow=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 zoomRow.addView(zoomLabel,LinearLayout.LayoutParams(dp(67),-2))
 weighted(zoomRow,zoomBar,height=44)
 zoomRow.addView(resetCrop,LinearLayout.LayoutParams(dp(96),dp(40)))
 add(cropControls,zoomRow,44,0)
 trimLabel=label("Selecciona el fragmento");add(editor,trimLabel)
 startBar=SeekBar(this);endBar=SeekBar(this)
 sceneTools=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 add(editor,sceneTools,margin=4)
 timeline=SceneTimeline(this);add(sceneTools,timeline,62)

 val playback=LinearLayout(this)
 scenePlay=button("▶ Reproducir"){if(scenePlaying){pauseScene()}else{sceneDragging=false;seekScene(if(sceneAt>=endBar.progress-100)startBar.progress else sceneAt,true)}}
 weighted(playback,scenePlay,height=48)
 previewButton=button("Recortar"){stopScene(true);loadFrame(false,sceneAt)}
 weighted(playback,previewButton,height=48,left=8);add(sceneTools,playback,48)
 timeline.changed={a,z,at,finished->
 updating=true;startBar.progress=a;endBar.progress=z;updating=false
 sceneDragging=!finished;trimLabel.text="Inicio "+time(a)+"  |  Final "+time(z)+"  |  "+time(z-a)
 seekScene(at,false)
 }
 val soundDetails=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;visibility=View.GONE}
 val soundMenu=button("Opciones de audio  ▾"){soundDetails.visibility=if(soundDetails.visibility==View.VISIBLE)View.GONE else View.VISIBLE}
 keep=CheckBox(this).apply{text="Audio original";setTextColor(Color.WHITE);isChecked=true;setOnCheckedChangeListener{_,_->setSceneVolume()}}
 val soundRow=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 weighted(soundRow,keep,height=44);weighted(soundRow,soundMenu,height=44,left=8)
 add(editor,soundRow,44,8);add(editor,soundDetails,margin=0)
 pickAudio=button("Elegir otro audio"){pick("audio/*",103)};add(soundDetails,pickAudio,44)
 clearAudio=button("Quitar audio alternativo"){alternate=null;audioDuration=0;refresh()};add(soundDetails,clearAudio,44)
 audioLabel=label("Sin audio alternativo");add(soundDetails,audioLabel)
 audioTrimLabel=label("");add(soundDetails,audioTrimLabel)
 audioStartBar=SeekBar(this);audioEndBar=SeekBar(this)
 add(soundDetails,audioStartBar);add(soundDetails,audioEndBar)
 audioStartBar.setOnSeekBarChangeListener(listener(true,true));audioEndBar.setOnSeekBarChangeListener(listener(false,true))
 progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{isIndeterminate=true;indeterminateTintList=ColorStateList.valueOf(accent);visibility=View.INVISIBLE}
 add(editorActions,progress,4,3)
 generate=button("Ver sticker",true){if(draft==null)convert() else saveHere()};add(editorActions,generate,48,4)
 previewControls=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;visibility=View.GONE}
 weighted(previewControls,button("Editar"){closeDraft();refresh()},height=42)
 weighted(previewControls,button("▶ Repetir"){playDraft()},height=42,left=8)
 add(editorActions,previewControls,42,4)
 status=label("Ajustá el encuadre y el sonido.",12f,muted);add(editorActions,status,margin=4)
 library=section();add(root,library,margin=4);libraryStatus=label("",14f,accent);showLibrary();refresh();go(0)
 val tint=ColorStateList.valueOf(accent)
 listOf(startBar,endBar,audioStartBar,audioEndBar,zoomBar).forEach{it.progressTintList=tint;it.thumbTintList=tint}
 keep.buttonTintList=tint
 }
 private fun pick(type:String,code:Int){
 if(busy)return;closeDraft();stopPreview();stopScene(true);refresh()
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
 val editable=!busy && draft==null
 sourceLabel.text=if(source==null)"No seleccionaste ningún archivo" else if(video)"Video seleccionado · "+time(duration) else "Imagen seleccionada"
 trimLabel.text="Inicio "+time(startBar.progress)+"   |   Final "+time(endBar.progress)+"   |   "+time(endBar.progress-startBar.progress)
 trimLabel.visibility=if(video)View.VISIBLE else View.GONE
 sceneTools.visibility=trimLabel.visibility;timeline.isEnabled=editable && video;scenePlay.isEnabled=editable && video
 keep.visibility=if(video)View.VISIBLE else View.GONE
 previewButton.isEnabled=video && source!=null && editable
 clearAudio.visibility=if(alternate!=null)View.VISIBLE else View.GONE
 audioLabel.text=if(alternate!=null)"Audio alternativo seleccionado" else "Sin audio alternativo"
 audioTrimLabel.text="Audio: "+time(audioStartBar.progress)+" — "+time(audioEndBar.progress)
 audioTrimLabel.visibility=if(alternate!=null)View.VISIBLE else View.GONE;audioStartBar.visibility=audioTrimLabel.visibility;audioEndBar.visibility=audioTrimLabel.visibility
 generate.isEnabled=source!=null && frameReady && !busy
 cropView.setEditable(editable && frameReady && sceneView.alpha==0f);zoomBar.isEnabled=editable && frameReady;resetCrop.isEnabled=editable && frameReady
 listOf(pickVideo,pickImage,pickAudio,clearAudio).forEach{it.isEnabled=editable}
 startBar.isEnabled=editable;endBar.isEnabled=editable;audioStartBar.isEnabled=editable;audioEndBar.isEnabled=editable;keep.isEnabled=editable
 progress.visibility=if(busy)View.VISIBLE else View.INVISIBLE
 generate.text=if(busy)"Preparando sticker…" else if(draft!=null)"Guardar sticker" else "Ver sticker"
 previewControls.visibility=if(draft!=null)View.VISIBLE else View.GONE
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
 private fun updateSceneTransform(){
  val mp=scenePlayer?:return
  val w=sceneView.width.toFloat();val h=sceneView.height.toFloat()
  val vw=mp.videoWidth.toFloat();val vh=mp.videoHeight.toFloat()
  if(w<=0||h<=0||vw<=0||vh<=0)return
  val spec=cropView.spec;val side=minOf(vw,vh)/spec.zoom
  sceneView.setTransform(Matrix().apply{
   setScale(vw/side,vh/side)
   postTranslate(-(vw-side)*spec.x*w/side,-(vh-side)*spec.y*h/side)
  })
 }
 private fun setSceneVolume(){
  val volume=if(keep.isChecked)1f else 0f
  try{scenePlayer?.setVolume(volume,volume)}catch(_:Exception){}
 }
 private val sceneTick=object:Runnable{override fun run(){
  if(!scenePlaying||!prepared)return
  val p=try{scenePlayer?.currentPosition?:return}catch(_:Exception){return}
  timeline.position(p)
  if(!seeking&&p>=endBar.progress){pauseScene();sceneAt=startBar.progress;timeline.position(sceneAt);return}
  handler.postDelayed(this,33)
 }}
 private fun pauseScene(){
  scenePlaying=false;sceneDragging=false;handler.removeCallbacks(sceneTick)
  if(prepared)try{sceneAt=(scenePlayer?.currentPosition?:sceneAt).coerceIn(startBar.progress,endBar.progress);scenePlayer?.pause()}catch(_:Exception){}
  scenePlay.text="▶ Reproducir";visorLabel.text="VIDEO ORIGINAL  ·  En pausa"
 }
 private fun stopScene(showCrop:Boolean){
  if(!::sceneView.isInitialized)return
  if(scenePlayer!=null||scenePlaying)pauseScene()
  pendingSurfaceSeek=false;prepared=false;seeking=false
  scenePlayer?.release();scenePlayer=null;surface?.release();surface=null;sceneUri=null
  if(showCrop){sceneView.alpha=0f;cropView.setEditable(!busy && frameReady && draft==null);visorLabel.text="ENCUADRE   ·   Arrastrá o usá dos dedos"}
 }
 private fun openScene(){
  val texture=sceneView.surfaceTexture?:return
  val u=source?:return
  pendingSurfaceSeek=false;sceneUri=u
  val s=Surface(texture);surface=s
  val mp=MediaPlayer();scenePlayer=mp
  try{
   mp.setDataSource(this,u);mp.setSurface(s);mp.isLooping=false
   mp.setOnVideoSizeChangedListener{p,_,_->if(p===scenePlayer)updateSceneTransform()}
   mp.setOnPreparedListener{p->if(p===scenePlayer){prepared=true;updateSceneTransform();setSceneVolume();applySceneSeek()}}
   mp.setOnSeekCompleteListener{p->if(p===scenePlayer){
    seeking=false
    if(sceneAt!=pendingAt){applySceneSeek()}else{
     sceneView.alpha=1f;cropView.setEditable(false)
     if(scenePlaying){p.start();handler.removeCallbacks(sceneTick);handler.post(sceneTick)}
    }
   }}
   mp.setOnCompletionListener{p->if(p===scenePlayer){pauseScene();sceneAt=startBar.progress;timeline.position(sceneAt)}}
   mp.setOnErrorListener{p,_,_->if(p===scenePlayer){stopScene(true);status.text="No se pudo reproducir el video original."};true}
   mp.prepareAsync()
  }catch(_:Exception){stopScene(true);status.text="No se pudo reproducir el video original."}
 }
 private fun applySceneSeek(){
  val mp=scenePlayer?:return
  if(!prepared||seeking)return
  try{mp.pause();pendingAt=sceneAt;seeking=true;mp.seekTo(sceneAt.toLong(),MediaPlayer.SEEK_CLOSEST)}
  catch(_:Exception){seeking=false;stopScene(true);status.text="No se pudo buscar ese momento."}
 }
 private fun seekScene(at:Int,play:Boolean){
  if(source==null||!video||busy||draft!=null)return
  stopPreview();sceneAt=at.coerceIn(startBar.progress,(endBar.progress-1).coerceAtLeast(startBar.progress))
  scenePlaying=play
  if(!play)handler.removeCallbacks(sceneTick)
  scenePlay.text=if(play)"Ⅱ Pausar" else "▶ Reproducir"
  visorLabel.text=if(play)"VIDEO ORIGINAL   ·   Reproduciendo" else "VIDEO ORIGINAL   ·   Recortando"
  timeline.position(sceneAt)
  if(scenePlayer==null){pendingSurfaceSeek=true;openScene();return}
  applySceneSeek()
 }
 private fun showDraft(file:File){
  val drawable=try{ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))}catch(_:Exception){file.parentFile?.deleteRecursively();status.text="No se pudo mostrar el sticker.";return}
  draft=file;draftView.setImageDrawable(drawable);draftView.visibility=View.VISIBLE
  visorLabel.text="VISTA PREVIA   ·   Así se exporta el sticker"
  status.text=if(File(file.parentFile,"sound.opus").exists())"Sticker con audio" else "Sticker sin audio"
  refresh();playDraft()
 }
 private fun playDraft(){
  val file=draft?:return
  val drawable=draftView.drawable as? AnimatedImageDrawable
  val sound=File(file.parentFile,"sound.opus")
  stopPreview();drawable?.stop()
  fun animate(){drawable?.apply{repeatCount=0;start()}}
  if(!sound.exists()){animate();return}
  val mp=MediaPlayer();player=mp
  try{
   mp.setDataSource(sound.path)
   mp.setOnPreparedListener{p->if(p===player&&draft===file){p.start();animate()}}
   mp.setOnErrorListener{p,_,_->if(p===player){stopPreview();status.text="No se pudo reproducir el audio.";animate()};true}
   mp.prepareAsync()
  }catch(_:Exception){stopPreview();animate();status.text="No se pudo reproducir el audio."}
 }
 private fun closeDraft(){
  val file=draft?:return
  stopPreview();(draftView.drawable as? AnimatedImageDrawable)?.stop()
  draftView.setImageDrawable(null);draftView.visibility=View.GONE;draft=null
  file.parentFile?.deleteRecursively()
  visorLabel.text="ENCUADRE   ·   Arrastrá o usá dos dedos";status.text=""
 }
 private fun saveHere(){
  val file=draft?:return
  try{
   Converter.saveDraft(this,file,video)
   closeDraft();refresh();status.text="Guardado en Mis paquetes."
   libraryStatus.text="Sticker guardado.";Toast.makeText(this,"Sticker guardado",Toast.LENGTH_SHORT).show()
  }catch(e:Exception){status.text="No se pudo guardar: "+e.message}
 }
 private fun convert(){
 val u=source?:return
 if(busy || !frameReady)return
 stopPreview();stopScene(true);busy=true;status.text="";refresh()
 val v=video;val a=startBar.progress;val z=endBar.progress;val k=keep.isChecked;val alt=alternate;val aa=audioStartBar.progress;val az=audioEndBar.progress;val crop=cropView.spec
 worker.execute{
 try{val draft=Converter.render(this,u,v,a,z,k,alt,aa,az,crop){_ -> Unit}
 runOnUiThread{if(isDestroyed){draft.parentFile?.deleteRecursively()}else{busy=false;refresh();showDraft(draft)}}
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
 @Deprecated("Back navigation") override fun onBackPressed(){if(busy)return;if(draft!=null){closeDraft();refresh()}else if(activePage!=0)go(0)else super.onBackPressed()}
 override fun onPause(){super.onPause();stopPreview();(draftView.drawable as? AnimatedImageDrawable)?.stop();stopScene(draft==null)}
 override fun onDestroy(){closeDraft();stopPreview();stopScene(true);worker.shutdown();super.onDestroy()}
}
