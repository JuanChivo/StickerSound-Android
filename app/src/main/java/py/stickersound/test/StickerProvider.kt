package py.stickersound.test
import android.content.ContentProvider
import android.content.ContentValues
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import java.io.FileNotFoundException
internal const val AUTHORITY = "py.stickersound.test.stickercontentprovider"
internal const val PACK_ID = "1"
internal const val PACK_NAME = "Sticker Sound - Prueba"
internal data class Sticker(val name:String,val title:String,val emoji:String,val description:String)
internal val STICKERS = listOf(Sticker("hola","¡Hola!","👋","A yellow smiling face with the Spanish text Hola."),Sticker("risa","¡Ja, ja, ja!","😂","A laughing face with Spanish text Ja ja."),Sticker("gol","¡Gooool!","⚽","A green circle with Spanish text Gol."))
class StickerProvider : ContentProvider() {
 override fun onCreate() = true
 private val files = STICKERS.flatMap { listOf(it.name+".webp",it.name+".opus") }.toSet() + "tray.png"
 private fun valid(uri:Uri) = uri.authority == AUTHORITY && uri.pathSegments.size == 3 && uri.pathSegments[0]=="stickers_asset" && uri.pathSegments[1]==PACK_ID && uri.pathSegments[2] in files
 override fun query(uri:Uri,projection:Array<out String>?,selection:String?,selectionArgs:Array<out String>?,sortOrder:String?):Cursor? {
 if(uri.authority!=AUTHORITY) return null
 val p=uri.pathSegments
 if(p==listOf("metadata") || p==listOf("metadata",PACK_ID)) return MatrixCursor(arrayOf("sticker_pack_identifier","sticker_pack_name","sticker_pack_publisher","sticker_pack_icon","android_play_store_link","ios_app_download_link","sticker_pack_publisher_email","sticker_pack_publisher_website","sticker_pack_privacy_policy_website","sticker_pack_license_agreement_website","image_data_version","whatsapp_will_not_cache_stickers","animated_sticker_pack")).apply {
 addRow(arrayOf<Any>(PACK_ID,PACK_NAME,"Sticker Sound Studio","tray.png","","","","","","","1",0,0))
 }
 if(p==listOf("stickers",PACK_ID)) return MatrixCursor(arrayOf("sticker_file_name","sticker_emoji","sticker_accessibility_text","sticker_sound_file_name")).apply {
 STICKERS.forEach { addRow(arrayOf(it.name+".webp",it.emoji,it.description,it.name+".opus")) }
 }
 return null
 }
 override fun getType(uri:Uri):String? {
 if(uri.authority!=AUTHORITY) return null
 val p=uri.pathSegments
 return when {
 p==listOf("metadata") -> "vnd.android.cursor.dir/vnd."+AUTHORITY+".metadata"
 p==listOf("metadata",PACK_ID) -> "vnd.android.cursor.item/vnd."+AUTHORITY+".metadata"
 p==listOf("stickers",PACK_ID) -> "vnd.android.cursor.dir/vnd."+AUTHORITY+".stickers"
 valid(uri) -> when { p[2].endsWith(".webp")->"image/webp"; p[2].endsWith(".opus")->"audio/ogg"; else->"image/png" }
 else->null
 }
 }
 override fun openAssetFile(uri:Uri,mode:String):AssetFileDescriptor {
 if(mode!="r" || !valid(uri)) throw FileNotFoundException(uri.toString())
 return context!!.assets.openFd(PACK_ID+"/"+uri.pathSegments[2])
 }
 override fun insert(uri:Uri,values:ContentValues?):Uri?=throw UnsupportedOperationException()
 override fun delete(uri:Uri,selection:String?,selectionArgs:Array<out String>?):Int=throw UnsupportedOperationException()
 override fun update(uri:Uri,values:ContentValues?,selection:String?,selectionArgs:Array<out String>?):Int=throw UnsupportedOperationException()
}
