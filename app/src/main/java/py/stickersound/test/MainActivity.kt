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
 private val bgColor=Color.rgb(20,25,39)
 private val panel=Color.rgb(28,37,54)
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
 private lateinit var mainHeader:LinearLayout
 private lateinit var timeDisplay:TextView
 private lateinit var soundOptions:LinearLayout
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
 
 
 private var scenePlayer:MediaPlayer?=null
 private var sceneAt=0
 private var scenePlaying=false
 private var sceneDragging=false
 private lateinit var zoomBar:SeekBar
 private lateinit var zoomLabel:TextView
 private lateinit var resetCrop:Button
 private var frameReady=false
 @Volatile private var frameTicket=0
 @Volatile private var thumbnailTicket=0

 private lateinit var keep:Switch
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
 private var activeRender:RenderControl?=null
 private var renderWatchdog:Runnable?=null
 private val libraryAnimations=mutableListOf<AnimatedImageDrawable>()
 private var player:MediaPlayer?=null
 private val handler=Handler(Looper.getMainLooper())
 private val worker=Executors.newSingleThreadExecutor()
 private val thumbnails=Executors.newSingleThreadExecutor()
 private val frameWorker=Executors.newSingleThreadExecutor()
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun label(t:String,s:Float=14f,c:Int=muted,bold:Boolean=false)=TextView(this).apply{text=t;textSize=s;setTextColor(c);if(bold)setTypeface(null,Typeface.BOLD)}
 private fun shape(color:Int,r:Int=16)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
 private fun section()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=shape(panel);setPadding(dp(14),dp(14),dp(14),dp(14))}
 private fun add(parent:LinearLayout,v:View,h:Int=-2,margin:Int=8){parent.addView(v,LinearLayout.LayoutParams(-1,if(h<0)h else dp(h)).apply{topMargin=dp(margin)})}
 private fun button(t:String,primary:Boolean=false,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;textSize=15f;setTextColor(Color.WHITE);background=if(primary)gradient() else shape(Color.rgb(36,45,65),12);setOnClickListener{action()}}
 private fun gradient()=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(Color.rgb(39,87,180),Color.rgb(116,76,211))).apply{cornerRadius=dp(15).toFloat()}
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
 if(page==2)showLibrary() else {stopLibraryAnimations();library.removeAllViews()}
 nav.visibility=if(page==1)View.GONE else View.VISIBLE
 editorActions.visibility=if(page==1)View.VISIBLE else View.GONE
 mainHeader.visibility=if(page==1)View.GONE else View.VISIBLE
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
 mainHeader=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(18),dp(13),dp(18),dp(9))}
 val header=mainHeader
 header.addView(ImageView(this).apply{setImageResource(R.drawable.studio_icon);scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription="Logo Sticker Sound Studio"},LinearLayout.LayoutParams(dp(34),dp(34)).apply{rightMargin=dp(8)})
 header.addView(label("Sticker Sound Studio",18f,Color.WHITE,true),LinearLayout.LayoutParams(0,-2,1f))
 header.addView(label("0.15",12f,accent,true).apply{background=shape(panel,10);setPadding(dp(10),dp(6),dp(10),dp(6))})
 shell.addView(header)
 root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(9),dp(20),dp(10));setBackgroundColor(bgColor)}
 scroll=ScrollView(this).apply{isFillViewport=true;addView(root);isVerticalScrollBarEnabled=false}
 shell.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 nav=LinearLayout(this).apply{setPadding(dp(10),dp(7),dp(10),dp(8));setBackgroundColor(panel)}
 listOf("⌂\nInicio","▤\nPaquetes").forEachIndexed{i,t->weighted(nav,label(t,13f,muted,true).apply{gravity=Gravity.CENTER;setOnClickListener{go(if(i==0)0 else 2)}},height=56,left=if(i==0)0 else 6)}
 editorActions=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(6),dp(20),dp(10));setBackgroundColor(bgColor)}
 shell.addView(editorActions);shell.addView(nav);setContentView(shell)
 home=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};add(root,home,margin=0);buildHome()
 editor=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};add(root,editor,margin=0)
 add(editor,label("STICKER SOUND STUDIO",10f,muted,true),margin=4)
 val titleRow=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 titleRow.addView(label("Editar sticker",25f,Color.WHITE,true),LinearLayout.LayoutParams(0,-2,1f))
 pickVideo=button("VIDEO"){if(!busy&&draft==null)AlertDialog.Builder(this).setItems(arrayOf("Cambiar video o imagen","Elegir otro audio","Volver al inicio")){_,i->when(i){0->selectMedia();1->pick("audio/*",103);else->go(0)}}.show()}.apply{textSize=10f;setPadding(0,0,0,0);minWidth=0;contentDescription="Opciones del archivo"}
 titleRow.addView(pickVideo,LinearLayout.LayoutParams(dp(60),dp(34)))
 add(editor,titleRow,40,0)
 pickImage=button("Elegir imagen"){pick("image/*",102)}.apply{visibility=View.GONE}
 sourceLabel=label("",12f)
 visor=object:FrameLayout(this){
  override fun onMeasure(w:Int,h:Int){val width=View.MeasureSpec.getSize(w);val safe=(resources.displayMetrics.heightPixels/resources.displayMetrics.density).toInt();val side=minOf(width,dp((safe-382).coerceAtLeast(225)));super.onMeasure(View.MeasureSpec.makeMeasureSpec(side,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(side,View.MeasureSpec.EXACTLY))}
 }.apply{background=shape(Color.rgb(8,12,19),21);clipToOutline=true}
 cropView=CropView(this)
 sceneView=TextureView(this).apply{
  alpha=0f
  surfaceTextureListener=object:TextureView.SurfaceTextureListener{
   override fun onSurfaceTextureAvailable(t:SurfaceTexture,w:Int,h:Int){if(scenePlaying||sceneDragging||pendingSurfaceSeek)openScene()}
   override fun onSurfaceTextureSizeChanged(t:SurfaceTexture,w:Int,h:Int){updateSceneTransform()}
   override fun onSurfaceTextureUpdated(t:SurfaceTexture){if(scenePlaying&&prepared){sceneView.alpha=1f;cropView.setEditable(false)}}
   override fun onSurfaceTextureDestroyed(t:SurfaceTexture):Boolean{stopScene(draft==null);return true}
  }
 }
 draftView=ImageView(this).apply{visibility=View.GONE;scaleType=ImageView.ScaleType.FIT_CENTER;setBackgroundColor(Color.rgb(8,12,19))}
 listOf(cropView,sceneView,draftView).forEach{visor.addView(it,FrameLayout.LayoutParams(-1,-1))}
 visorLabel=label("ENCUADRE",10f,Color.WHITE,true).apply{
  gravity=Gravity.CENTER_VERTICAL;setPadding(dp(11),0,dp(11),0);background=shape(Color.rgb(20,26,44),16)
 }
 visor.addView(visorLabel,FrameLayout.LayoutParams(-2,dp(26),Gravity.TOP or Gravity.START).apply{leftMargin=dp(12);topMargin=dp(12)})
 editor.addView(visor,LinearLayout.LayoutParams(-1,-2).apply{gravity=Gravity.CENTER_HORIZONTAL;topMargin=dp(6)})
 val playback=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 scenePlay=button("▶"){
  if(scenePlaying){stopScene(true);updateTimes(sceneAt);loadFrame(false,sceneAt)}
  else {seekScene(if(sceneAt>=endBar.progress-100)startBar.progress else sceneAt,true)}
 }.apply{textSize=21f;minimumWidth=0;minWidth=0;setPadding(0,0,0,0);contentDescription="Reproducir"}
 playback.addView(scenePlay,LinearLayout.LayoutParams(dp(45),dp(42)))
 timeDisplay=label("00:00.0 / 00:00.0",15f,Color.rgb(232,236,250),true)
 playback.addView(timeDisplay,LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(12)})
 zoomLabel=label("Zoom 1×",11f,muted,true).apply{
  gravity=Gravity.CENTER;minWidth=dp(64);minHeight=dp(44);isFocusable=true;contentDescription="Ajustar zoom"
  setOnClickListener{if(!busy&&draft==null&&frameReady){
   if(sceneView.alpha>0f){stopScene(true);loadFrame(false,sceneAt)}
   zoomBar.progress=((cropView.spec.zoom-1f)*100).toInt()
   val box=LinearLayout(this@MainActivity).apply{setPadding(dp(14),dp(12),dp(14),dp(10));addView(zoomBar)}
   AlertDialog.Builder(this@MainActivity).setTitle("Ajustar zoom").setView(box)
    .setNeutralButton("Restablecer"){_,_->cropView.reset()}.setPositiveButton("Listo",null).create()
    .apply{setOnDismissListener{box.removeView(zoomBar)}}.show()
  }}
 }
 playback.addView(zoomLabel,LinearLayout.LayoutParams(-2,dp(44)))
 add(editor,playback,44,10)
 zoomBar=SeekBar(this).apply{max=300;contentDescription="Zoom del encuadre"}
 resetCrop=button("Restablecer"){cropView.reset()}
 zoomBar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
 override fun onStartTrackingTouch(s:SeekBar){}
 override fun onStopTrackingTouch(s:SeekBar){}
 override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean){if(user)cropView.setZoom(1f+p/100f)}
 })
 cropView.changed={spec->zoomLabel.text=if(spec.zoom==1f)"Zoom 1×" else String.format(Locale.US,"Zoom %.1f×",spec.zoom);updateSceneTransform()}
 startBar=SeekBar(this);endBar=SeekBar(this)
 sceneTools=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 val cutRow=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 cutRow.addView(label("Recorte",14f,Color.WHITE,true),LinearLayout.LayoutParams(0,-2,1f))
 trimLabel=label("Duración: 0,0 s",11f,muted,true);cutRow.addView(trimLabel)
 add(sceneTools,cutRow,22,0)
 timeline=SceneTimeline(this).apply{contentDescription="Línea de tiempo. Tocá para mover el recorte o arrastrá sus bordes."};add(sceneTools,timeline,50,0)
 add(editor,sceneTools,margin=7)
 previewButton=button("Recortar"){stopScene(true);loadFrame(false,sceneAt)}
 timeline.changed={a,z,at,finished->
  updating=true;startBar.progress=a;endBar.progress=z;updating=false
  if(scenePlaying||sceneView.alpha>0f)stopScene(true)
  sceneAt=at;updateTimes(at)
  handler.removeCallbacks(scrubFrame);handler.postDelayed(scrubFrame,if(finished)0 else 160)
 }
 val soundDetails=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;visibility=View.GONE}
 soundOptions=soundDetails
 keep=Switch(this).apply{
  text="Audio original";textSize=14f;setTypeface(null,Typeface.BOLD);setTextColor(Color.rgb(237,243,255));isChecked=true
  background=shape(Color.rgb(28,37,54),15);setPadding(dp(17),0,dp(15),0)
  thumbTintList=ColorStateList.valueOf(Color.WHITE)
  trackTintList=ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf()),intArrayOf(Color.rgb(78,199,185),Color.rgb(93,105,132)))
  setOnCheckedChangeListener{_,_->setSceneVolume()}
  setOnLongClickListener{soundDetails.visibility=if(soundDetails.visibility==View.VISIBLE)View.GONE else View.VISIBLE;true}
 }
 add(editor,keep,52,9);add(editor,soundDetails,margin=0)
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
 status=label("",12f,muted).apply{maxLines=1;addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){visibility=if(s.isNullOrBlank())View.GONE else View.VISIBLE};override fun afterTextChanged(s:android.text.Editable?){}});visibility=View.GONE};add(editorActions,status,margin=3)
 library=section();add(root,library,margin=4);libraryStatus=label("",14f,accent);refresh();go(0)
  worker.execute{Converter.cleanStaleDrafts(applicationContext)}
 val tint=ColorStateList.valueOf(accent)
 listOf(startBar,endBar,audioStartBar,audioEndBar,zoomBar).forEach{it.progressTintList=tint;it.thumbTintList=tint}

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
 if(requestCode==103){val d=getDuration(u);require(d>0){"Audio inválido"};alternate=u;audioDuration=d;soundOptions.visibility=View.VISIBLE;updating=true;audioStartBar.max=d;audioEndBar.max=d;audioStartBar.progress=0;audioEndBar.progress=d.coerceAtMost(10000);updating=false}
 else if(requestCode==101 || requestCode==102){
 val v=requestCode==101;val d=if(v)getDuration(u) else 0
 if(v)require(d>=250){"El video debe durar al menos 0,25 s."}
 stopScene(true);thumbnailTicket++;source=u;video=v;duration=d;alternate=null;audioDuration=0;soundOptions.visibility=View.GONE;pickVideo.text=if(v)"VIDEO" else "IMAGEN";keep.isChecked=true;sceneAt=0
 updating=true;startBar.max=d;endBar.max=d;startBar.progress=0;endBar.progress=d.coerceAtMost(10000);updating=false
 frameReady=false;cropView.setFrame(null,true);timeline.configure(d,0,endBar.progress);loadFrame(true);if(v)loadThumbnails(u,d)
 }
 ;refresh();go(1)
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
 updateTimes(sceneAt)
 trimLabel.visibility=if(video)View.VISIBLE else View.GONE
 timeDisplay.visibility=trimLabel.visibility;scenePlay.visibility=trimLabel.visibility
 sceneTools.visibility=trimLabel.visibility;timeline.isEnabled=editable && video;scenePlay.isEnabled=editable && video
 keep.visibility=if(video)View.VISIBLE else View.GONE
 previewButton.isEnabled=video && source!=null && editable
 clearAudio.visibility=if(alternate!=null)View.VISIBLE else View.GONE
 audioLabel.text=if(alternate!=null)"Audio alternativo seleccionado" else "Sin audio alternativo"
 audioTrimLabel.text="Audio: "+time(audioStartBar.progress)+" — "+time(audioEndBar.progress)
 audioTrimLabel.visibility=if(alternate!=null)View.VISIBLE else View.GONE;audioStartBar.visibility=audioTrimLabel.visibility;audioEndBar.visibility=audioTrimLabel.visibility
 generate.isEnabled=source!=null && frameReady && !busy && activeRender==null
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
 frameReady=false;refresh();
 frameWorker.execute{
 if(ticket!=frameTicket)return@execute
 try{
 val bitmap=if(v){
 val r=MediaMetadataRetriever()
 try{r.setDataSource(this,u);r.getScaledFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST,1000,1000)?:r.getScaledFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,1000,1000)?:error("No se encontró un fotograma")}finally{r.release()}
 }else ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,u)){decoder,info,_->
 val maxSide=maxOf(info.size.width,info.size.height);decoder.setTargetSampleSize((maxSide/1400).coerceAtLeast(1));decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
 }
 runOnUiThread{if(ticket==frameTicket&&!isDestroyed){cropView.setFrame(bitmap,reset);frameReady=true;if(activeRender==null)status.text="";refresh()}else bitmap.recycle()}
 }catch(e:Throwable){runOnUiThread{if(ticket==frameTicket&&!isDestroyed){status.text="No se pudo cargar el encuadre: "+(e.message?:"archivo no compatible");refresh()}}}
 }
 }
 private fun loadThumbnails(u:Uri,d:Int){
 val ticket=++thumbnailTicket
 thumbnails.execute{
 if(ticket!=thumbnailTicket)return@execute
 val r=MediaMetadataRetriever()
 val frames=ArrayList<android.graphics.Bitmap?>()
 try{
  r.setDataSource(this,u)
  for(i in 0 until 8){
   if(ticket!=thumbnailTicket)break
   frames.add(try{r.getScaledFrameAtTime((d.toLong()*i/8)*1000,MediaMetadataRetriever.OPTION_CLOSEST,160,120)?:r.getScaledFrameAtTime((d.toLong()*i/8)*1000,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,160,120)}catch(_:Exception){null})
  }
  runOnUiThread{if(!isDestroyed&&ticket==thumbnailTicket&&source==u)timeline.setFrames(frames)else frames.forEach{it?.recycle()}}
 }catch(_:Exception){frames.forEach{it?.recycle()}}finally{r.release()}
 }
 }
 private val scrubFrame=Runnable{if(!isDestroyed&&!scenePlaying&&draft==null&&activePage==1)loadFrame(false,sceneAt)}
 private fun updateTimes(at:Int){
  fun clock(ms:Int)=String.format(Locale.US,"%02d:%02d.%d",ms/60000,ms/1000%60,ms/100%10)
  timeDisplay.text=clock(at)+" / "+clock(duration)
  trimLabel.text="Duración: "+String.format(Locale.US,"%.1f s",(endBar.progress-startBar.progress)/1000.0).replace('.',',')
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
  timeline.position(p);updateTimes(p)
  if(!seeking&&p>=endBar.progress){finishScene();return}
  handler.postDelayed(this,33)
 }}
 private fun finishScene(){stopScene(true);sceneAt=startBar.progress;timeline.position(sceneAt);updateTimes(sceneAt);loadFrame(false,sceneAt)}
 private fun pauseScene(){
  scenePlaying=false;sceneDragging=false;handler.removeCallbacks(sceneTick)
  if(prepared)try{sceneAt=(scenePlayer?.currentPosition?:sceneAt).coerceIn(startBar.progress,endBar.progress);scenePlayer?.pause()}catch(_:Exception){}
  scenePlay.text="▶";scenePlay.contentDescription="Reproducir";visorLabel.text="ENCUADRE"
 }
 private fun stopScene(showCrop:Boolean){
  if(!::sceneView.isInitialized)return
  if(scenePlayer!=null||scenePlaying)pauseScene()
  pendingSurfaceSeek=false;prepared=false;seeking=false
  scenePlayer?.release();scenePlayer=null;surface?.release();surface=null
  if(showCrop){sceneView.alpha=0f;cropView.setEditable(!busy && frameReady && draft==null);visorLabel.text="ENCUADRE"}
 }
 private fun openScene(){
  val texture=sceneView.surfaceTexture?:return
  val u=source?:return
  pendingSurfaceSeek=false
  val s=Surface(texture);surface=s
  val mp=MediaPlayer();scenePlayer=mp
  try{
   mp.setDataSource(this,u);mp.setSurface(s);mp.isLooping=false
   mp.setOnInfoListener{p,what,_->if(p===scenePlayer&&scenePlaying&&what==MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START){sceneView.alpha=1f;cropView.setEditable(false)};false}
   mp.setOnVideoSizeChangedListener{p,_,_->if(p===scenePlayer)updateSceneTransform()}
   mp.setOnPreparedListener{p->if(p===scenePlayer){prepared=true;updateSceneTransform();setSceneVolume();if(sceneAt==0){beginScene(p)}else applySceneSeek()}}
   mp.setOnSeekCompleteListener{p->if(p===scenePlayer){
    seeking=false
    if(sceneAt!=pendingAt){applySceneSeek()}else{
     beginScene(p)
    }
   }}
   mp.setOnCompletionListener{p->if(p===scenePlayer)finishScene()}
   mp.setOnErrorListener{p,_,_->if(p===scenePlayer){stopScene(true);status.text="No se pudo reproducir el video original."};true}
   mp.prepareAsync()
  }catch(_:Exception){stopScene(true);status.text="No se pudo reproducir el video original."}
 }
 private fun beginScene(p:MediaPlayer){
  if(!scenePlaying)return
  try{p.start();handler.removeCallbacks(sceneTick);handler.post(sceneTick)}
  catch(_:IllegalStateException){stopScene(true);status.text="No se pudo reproducir el video original."}
 }
 private fun applySceneSeek(){
  val mp=scenePlayer?:return
  if(!prepared||seeking)return
  try{if(mp.isPlaying)mp.pause();pendingAt=sceneAt;seeking=true;mp.seekTo(sceneAt.toLong(),MediaPlayer.SEEK_CLOSEST)}
  catch(_:Exception){seeking=false;stopScene(true);status.text="No se pudo buscar ese momento."}
 }
 private fun seekScene(at:Int,play:Boolean){
  handler.removeCallbacks(scrubFrame)
  if(source==null||!video||busy||draft!=null)return
  stopPreview();sceneAt=at.coerceIn(startBar.progress,(endBar.progress-1).coerceAtLeast(startBar.progress))
  scenePlaying=play
  if(!play)handler.removeCallbacks(sceneTick)
  scenePlay.text=if(play)"Ⅱ" else "▶";scenePlay.contentDescription=if(play)"Pausar" else "Reproducir"
  visorLabel.text=if(play)"REPRODUCIENDO" else "ENCUADRE"
  timeline.position(sceneAt);updateTimes(sceneAt)
  if(scenePlayer==null){pendingSurfaceSeek=true;openScene();return}
  applySceneSeek()
 }
 private fun showDraft(file:File,drawable:android.graphics.drawable.Drawable){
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
  visorLabel.text="ENCUADRE";status.text=""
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
 if(busy || !frameReady || activeRender!=null)return
 if(RenderControl.isEngineBlocked()){Toast.makeText(this,"Fuerza el cierre de la app y vuelve a abrirla.",Toast.LENGTH_LONG).show();return}
 stopPreview();stopScene(true);busy=true;status.text="";refresh()
 val v=video;val a=startBar.progress;val z=endBar.progress;val k=keep.isChecked;val alt=alternate;val aa=audioStartBar.progress;val az=audioEndBar.progress;val crop=cropView.spec
 val control=RenderControl()
 activeRender=control
 val watchdog=Runnable{
  if(activeRender===control&&!isDestroyed){
   control.cancel();busy=false;refresh()
   status.text="Tiempo agotado · "+control.phase
   Toast.makeText(this,"Tiempo agotado en "+control.phase+". Si no se libera, fuerza el cierre y abre la app otra vez.",Toast.LENGTH_LONG).show()
  }
 }
 renderWatchdog=watchdog
 handler.postDelayed(watchdog,RenderControl.MAX_MS)
 worker.execute{
 var result:File?=null
 try{
  val file=Converter.render(applicationContext,u,v,a,z,k,alt,aa,az,crop,control=control){_ -> Unit}
  result=file
  control.stage("vista previa")
  val drawable=ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))
  control.check()
  runOnUiThread{
   handler.removeCallbacks(watchdog);renderWatchdog=null
   val accept=activeRender===control&&busy&&!isDestroyed
   if(activeRender===control){activeRender=null;busy=false}
   if(!isDestroyed){refresh();if(accept)showDraft(file,drawable)else status.text="Intenta preparar el sticker otra vez."}
   if(!accept)file.parentFile?.deleteRecursively()
  }
 }catch(e:Throwable){
  result?.parentFile?.deleteRecursively()
  runOnUiThread{
   handler.removeCallbacks(watchdog);renderWatchdog=null
   if(activeRender===control){activeRender=null;busy=false}
   if(!isDestroyed){status.text="Error en "+control.phase+": "+(e.message?:"No se pudo convertir.");refresh();Toast.makeText(this,"Error en "+control.phase+": "+(e.message?:"No se pudo convertir."),Toast.LENGTH_LONG).show()}
  }
 }
 }
 }
 private fun stopLibraryAnimations(){libraryAnimations.forEach{it.stop()};libraryAnimations.clear()}
 private fun showLibrary(){
 stopLibraryAnimations();library.removeAllViews();add(library,label("Mis paquetes",22f,Color.WHITE,true),margin=0);add(library,libraryStatus,margin=4)
 PACKS.forEach{id->
 val items=stickers(this,id)
 add(library,label(packName(id)+"  ·  "+items.size+"/30",17f,Color.WHITE,true),margin=15)
 if(items.isEmpty())add(library,label("Todavía no hay stickers."))
 items.forEach{f->
 val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 val iv=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
 try{iv.setImageDrawable(ImageDecoder.decodeDrawable(ImageDecoder.createSource(f)){decoder,_,_->decoder.setTargetSize(128,128)});(iv.drawable as? AnimatedImageDrawable)?.let{libraryAnimations.add(it);it.start()}}catch(e:Exception){}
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
 override fun onPause(){super.onPause();libraryAnimations.forEach{it.stop()};stopPreview();(draftView.drawable as? AnimatedImageDrawable)?.stop();stopScene(draft==null)}
 override fun onResume(){super.onResume();if(activePage==2)libraryAnimations.forEach{it.start()}}
 override fun onDestroy(){activeRender?.cancel();renderWatchdog?.let{handler.removeCallbacks(it)};thumbnailTicket++;frameTicket++;stopLibraryAnimations();closeDraft();stopPreview();stopScene(true);worker.shutdown();thumbnails.shutdown();frameWorker.shutdown();super.onDestroy()}
}
