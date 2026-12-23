package dev.nextdroider.oldestbrawl
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val bg=Color(0xFF11131A);private val panel=Color(0xFF1D2230);private val green=Color(0xFF69E58E)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{App()}}}
private data class Res(val name:String,val ext:String,val size:Long,val uri:Uri)
@Composable private fun App(){
 val ctx= LocalContext.current
 var tab by remember{mutableStateOf("Главная")};var root by remember{mutableStateOf<Uri?>(null)}
 var files by remember{mutableStateOf<List<Res>>(emptyList())};var picked by remember{mutableStateOf<Res?>(null)}
 var filter by remember{mutableStateOf("ALL")};var loading by remember{mutableStateOf(false)};var err by remember{mutableStateOf<String?>(null)}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()){u->if(u!=null){root=u;ctx.contentResolver.takePersistableUriPermission(u,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}}
 LaunchedEffect(root){val u=root?:return@LaunchedEffect;loading=true;err=null;try{files=withContext(Dispatchers.IO){val d=DocumentFile.fromTreeUri(ctx,u)?:error("Не удалось открыть папку");val out=mutableListOf<Res>();fun scan(dir:DocumentFile,depth:Int){if(depth>8||out.size>=5000)return;dir.listFiles().forEach{f->if(f.isDirectory)scan(f,depth+1) else {val n=f.name?:return@forEach;val e=n.substringAfterLast('.',"").lowercase(Locale.ROOT);if(e in setOf("scw","sc","pvr","csv","png","jpg","jpeg","webp","wav","m4a","fnt","otf","ttf","fsh","vsh"))out+=Res(n,e,f.length(),f.uri)}}};scan(d,0);out.sortedWith(compareBy<Res>{it.ext}.thenBy{it.name})}}catch(t:Throwable){err=t.message}finally{loading=false}}
 MaterialTheme(colorScheme=darkColorScheme(background=bg,surface=panel,primary=green,onSurface=Color.White,onBackground=Color.White)){
 Scaffold(containerColor=bg,bottomBar={NavigationBar(containerColor=panel){listOf("Главная","Ресурсы","Сервер").forEach{v->NavigationBarItem(selected=tab==v,onClick={tab=v},icon={Text(when(v){"Главная"->"⌂";"Ресурсы"->"▦";else->"⇄"})},label={Text(v)})}}}){pad->
 Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)){
 Text("OLDESTBRAWL",color=green,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp))
 when(tab){
 "Главная"->{Text("Android client",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold);Text("v0.1.0 • resource browser",color=Color.LightGray);Spacer(Modifier.height(18.dp));Card(colors=CardDefaults.cardColors(containerColor=panel)){Column(Modifier.padding(16.dp)){Text("Ресурсы игры",style=MaterialTheme.typography.titleLarge);Text(if(root==null)"Выбери папку с ресурсами" else "Найдено файлов: ${files.size}");Button(onClick={picker.launch(null)}){Text("Выбрать папку")};TextButton(onClick={tab="Ресурсы"}){Text("Открыть каталог")}}};Spacer(Modifier.height(16.dp));Text("Поддерживаемые категории: SCW, SC, PVR, CSV, изображения, аудио, шрифты и шейдеры.",color=Color.LightGray)}
 "Ресурсы"->{Text("Resource browser",style=MaterialTheme.typography.headlineMedium);Button(onClick={picker.launch(null)}){Text("Выбрать папку")};Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("ALL","SCW","SC","PVR","CSV","IMAGE","AUDIO").forEach{v->FilterChip(selected=filter==v,onClick={filter=v},label={Text(v)})}};if(loading)LinearProgressIndicator(Modifier.fillMaxWidth());err?.let{Text(it,color=Color.Red)};val shown=files.filter{when(filter){"ALL"->true;"IMAGE"->it.ext in setOf("png","jpg","jpeg","webp");"AUDIO"->it.ext in setOf("wav","m4a");else->it.ext.equals(filter,true)}};Text("${shown.size} файлов",color=Color.LightGray);LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){items(shown,key={it.uri.toString()}){r->Row(Modifier.fillMaxWidth().background(panel,RoundedCornerShape(10.dp)).clickable{picked=r}.padding(10.dp),verticalAlignment=Alignment.CenterVertically){Text(r.ext.uppercase(),color=green,modifier=Modifier.width(55.dp));Column(Modifier.weight(1f)){Text(r.name,maxLines=1);Text(sizeText(r.size),color=Color.LightGray,style=MaterialTheme.typography.labelSmall)}}}};picked?.let{Details(it){picked=null}}}
 else->{Text("Сервер",style=MaterialTheme.typography.headlineMedium);Card(colors=CardDefaults.cardColors(containerColor=panel)){Column(Modifier.padding(16.dp)){Text("Kotlin PacketClient добавлен");Text("Соединение, авторизация и обработчики пакетов пока не запускаются — подключим после завершения Rust-сервера.",color=Color.LightGray);Text("TCP port: 9339",color=green);Text("Status: offline",color=Color.LightGray)}}}
 }
 }
 }}
}
@Composable private fun Details(r:Res,close:()->Unit){
 val ctx=LocalContext.current;var info by remember(r.uri){mutableStateOf("Чтение заголовка…")}
 LaunchedEffect(r.uri){info=withContext(Dispatchers.IO){try{ctx.contentResolver.openInputStream(r.uri)?.use{s->val b=ByteArray(32);val n=s.read(b);if(n<=0)"Пустой файл" else {val hex=b.take(n).joinToString(" "){"%02X".format(it)};val ascii=b.take(n).map{it.toInt().toChar().takeIf{c->c.code in 32..126}?:'.'}.joinToString("");if(r.ext=="scw"&&ascii.startsWith("SC3D"))"SC3D / SCW v0 header: $hex" else "Header: $hex"}}?:"Не удалось прочитать"}catch(t:Throwable){"Ошибка: ${t.message}"}}}
 AlertDialog(onDismissRequest=close,confirmButton={TextButton(onClick=close){Text("Закрыть")}},title={Text(r.name)},text={Column{Text(".${r.ext} • ${sizeText(r.size)}");if(r.ext in setOf("png","jpg","jpeg","webp"))AsyncImage(model=r.uri,contentDescription=r.name,modifier=Modifier.fillMaxWidth().height(170.dp));Text(info,style=MaterialTheme.typography.bodySmall);if(r.ext=="scw")Text("Сигнатура SC3D распознана. Полный mesh/skeleton/animation decoder и 3D viewport — следующий этап.");if(r.ext=="pvr")Text("PVR container распознан по расширению; декодер текстур ещё не подключён.")}})
}
private fun sizeText(n:Long)=if(n<1024)"$n B" else if(n<1048576)String.format(Locale.US,"%.1f KB",n/1024.0) else String.format(Locale.US,"%.2f MB",n/1048576.0)
