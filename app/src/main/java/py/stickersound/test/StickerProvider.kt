package py.stickersound.test
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException
internal val AUTHORITY = BuildConfig.APPLICATION_ID + ".stickercontentprovider"
internal val PACKS = listOf("videos","imagenes")
internal fun packName(id:String) = if(id=="videos") "Studio · Animados" else "Studio · Imágenes"
internal fun packDir(c:Context,id:String)=File(c.filesDir,"packs/"+id).apply{mkdirs()}
internal fun stickers(c:Context,id:String)=packDir(c,id).listFiles()?.filter{it.isFile && it.name.matches(Regex("[a-f0-9]{32}\\.webp"))}?.sortedBy{it.lastModified()} ?: emptyList()
internal fun version(c:Context,id:String)=c.getSharedPreferences("packs",0).getString(id,"1") ?: "1"
internal fun bump(c:Context,id:String){c.getSharedPreferences("packs",0).edit().putString(id,java.util.UUID.randomUUID().toString()).commit()}
class StickerProvider:ContentProvider(){
 override fun onCreate()=true
 private fun ready(id:String)=id in PACKS && stickers(context!!,id).size in 3..30 && File(packDir(context!!,id),"tray.png").isFile
 private fun allowed(p:List<String>):File?{
 if(p.size!=3 || p[0]!="stickers_asset" || p[1] !in PACKS) return null
 val n=p[2]; if(n!="tray.png" && !n.matches(Regex("[a-f0-9]{32}\\.(webp|opus)"))) return null
 val f=File(packDir(context!!,p[1]),n)
 return f.takeIf{it.isFile}
 }
 override fun query(uri:Uri,projection:Array<out String>?,selection:String?,selectionArgs:Array<out String>?,sortOrder:String?):Cursor?{
 if(uri.authority!=AUTHORITY)return null
 val p=uri.pathSegments
 if(p.isNotEmpty() && p[0]=="metadata" && p.size<=2){
 val ids=if(p.size==1) PACKS else listOf(p[1])
 return MatrixCursor(arrayOf("sticker_pack_identifier","sticker_pack_name","sticker_pack_publisher","sticker_pack_icon","android_play_store_link","ios_app_download_link","sticker_pack_publisher_email","sticker_pack_publisher_website","sticker_pack_privacy_policy_website","sticker_pack_license_agreement_website","image_data_version","whatsapp_will_not_cache_stickers","animated_sticker_pack")).apply{
 ids.filter{ready(it)}.forEach{id->addRow(arrayOf<Any>(id,packName(id),"Sticker Sound Studio","tray.png","","","","","","",version(context!!,id),0,if(id=="videos")1 else 0))}
 }
 }
 if(p.size==2 && p[0]=="stickers" && p[1] in PACKS)return MatrixCursor(arrayOf("sticker_file_name","sticker_emoji","sticker_accessibility_text","sticker_sound_file_name")).apply{
 stickers(context!!,p[1]).forEach{f->addRow(arrayOf(f.name,"😄","",File(f.parentFile,f.nameWithoutExtension+".opus").takeIf{it.exists()}?.name))}
 }
 return null
 }
 override fun getType(uri:Uri):String?{
 if(uri.authority!=AUTHORITY)return null
 val p=uri.pathSegments
 return when{
 p==listOf("metadata")->"vnd.android.cursor.dir/vnd."+AUTHORITY+".metadata"
 p.size==2 && p[0]=="metadata" && p[1] in PACKS->"vnd.android.cursor.item/vnd."+AUTHORITY+".metadata"
 p.size==2 && p[0]=="stickers" && p[1] in PACKS->"vnd.android.cursor.dir/vnd."+AUTHORITY+".stickers"
 allowed(p)!=null->when{p[2].endsWith(".webp")->"image/webp";p[2].endsWith(".opus")->"audio/ogg";else->"image/png"}
 else->null
 }
 }
 override fun openAssetFile(uri:Uri,mode:String):AssetFileDescriptor{
 if(uri.authority!=AUTHORITY || mode!="r")throw FileNotFoundException()
 val f=allowed(uri.pathSegments)?:throw FileNotFoundException()
 return AssetFileDescriptor(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY),0,f.length())
 }
 override fun insert(uri:Uri,values:ContentValues?):Uri?=throw UnsupportedOperationException()
 override fun delete(uri:Uri,selection:String?,selectionArgs:Array<out String>?):Int=throw UnsupportedOperationException()
 override fun update(uri:Uri,values:ContentValues?,selection:String?,selectionArgs:Array<out String>?):Int=throw UnsupportedOperationException()
}
