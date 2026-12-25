package com.azeryon.ai

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ChatLine(val role: String, val text: String)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
 private var speech: TextToSpeech? = null
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  speech = TextToSpeech(this, this)
  setContent { AzeryonApp { say(it) } }
 }
 override fun onInit(status: Int) { if (status == TextToSpeech.SUCCESS) speech?.language = Locale("ar") }
 private fun say(text: String) {
  val voices = mapOf("الراوي" to Pair(1f,1f), "أزريون" to Pair(.88f,.92f), "الشخصية2" to Pair(1.18f,1.08f))
  val chunks = Regex("\\[(الراوي|أزريون|الشخصية2)]\\s*([^\\[]+)").findAll(text).toList()
  if (chunks.isEmpty()) { speech?.setPitch(1f); speech?.setSpeechRate(1f); speech?.speak(text,TextToSpeech.QUEUE_FLUSH,null,"az-main"); return }
  chunks.forEach { part ->
   val v = voices[part.groupValues[1]] ?: Pair(1f,1f)
   speech?.setPitch(v.first); speech?.setSpeechRate(v.second)
   speech?.speak(part.groupValues[2].trim(),TextToSpeech.QUEUE_ADD,null,"az-speaker")
  }
 }
 override fun onDestroy() { speech?.stop(); speech?.shutdown(); super.onDestroy() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzeryonApp(onSpeak: (String)->Unit) {
 val scope = rememberCoroutineScope()
 var host by remember { mutableStateOf("http://10.0.2.2:11434") }
 var model by remember { mutableStateOf("llama3.2") }
 var input by remember { mutableStateOf("") }
 var busy by remember { mutableStateOf(false) }
 var tab by remember { mutableIntStateOf(0) }
 var notice by remember { mutableStateOf("اربط التطبيق بنموذج Ollama محلي على حاسوبك.") }
 val chat = remember { mutableStateListOf(ChatLine("assistant","مرحباً! أنا أزريون AI. اكتب رسالتك للبدء.")) }
 MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFFD9B86C),background=Color(0xFF10131B),surface=Color(0xFF20283A),onSurface=Color.White)) {
  Scaffold(topBar={ TopAppBar(title={ Column { Text("AZÉRYON AI",fontWeight=FontWeight.Bold); Text("المساعد الذكي الشخصي",fontSize=12.sp) } },colors=TopAppBarDefaults.topAppBarColors(containerColor=Color(0xFF171C29))) },
   bottomBar={ NavigationBar(containerColor=Color(0xFF171C29)) {
    NavigationBarItem(selected=tab==0,onClick={tab=0},icon={Text("✦")},label={Text("المحادثة")})
    NavigationBarItem(selected=tab==1,onClick={tab=1},icon={Text("⚙")},label={Text("الإعدادات")})
    NavigationBarItem(selected=tab==2,onClick={tab=2},icon={Text("▣")},label={Text("الحاسوب")})
   } },containerColor=Color(0xFF10131B)) { pad ->
   when(tab) {
    0 -> Column(Modifier.fillMaxSize().padding(pad).padding(12.dp)) {
     LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
      items(chat) { item ->
       Column(Modifier.fillMaxWidth(),horizontalAlignment=if(item.role=="user") Alignment.End else Alignment.Start) {
        Surface(color=if(item.role=="user") Color(0xFF343044) else Color(0xFF20283A),shape=RoundedCornerShape(16.dp)) {
         Column(Modifier.padding(12.dp)) {
          Text(if(item.role=="user") "أنت" else "أزريون",color=Color(0xFFD9B86C),fontSize=11.sp)
          Text(item.text,color=Color.White)
          if(item.role=="assistant") TextButton(onClick={onSpeak(item.text)}) { Text("استمع إلى الرد") }
         }
        }
       }
      }
     }
     if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
     Row(verticalAlignment=Alignment.CenterVertically) {
      OutlinedTextField(input,{input=it},Modifier.weight(1f),placeholder={Text("اكتب رسالتك...")},maxLines=4)
      IconButton(enabled=!busy && input.isNotBlank(),onClick={
       val q=input.trim(); input=""; chat.add(ChatLine("user",q)); busy=true
       scope.launch { val answer=ollama(host,model,chat.toList()); chat.add(ChatLine("assistant",answer)); notice=answer; busy=false }
      }) { Icon(Icons.Default.Send,contentDescription="إرسال") }
     }
    }
    1 -> Column(Modifier.fillMaxSize().padding(pad).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
     Text("إعدادات الذكاء الاصطناعي",fontSize=20.sp,fontWeight=FontWeight.Bold)
     Text("عنوان Ollama على الحاسوب")
     OutlinedTextField(host,{host=it},Modifier.fillMaxWidth(),singleLine=true)
     Text("اسم النموذج المثبّت")
     OutlinedTextField(model,{model=it},Modifier.fillMaxWidth(),singleLine=true)
     Text("النموذج يعمل على موارد حاسوبك ولا يحتاج مفتاح API.")
     Text(notice,color=Color(0xFFD9B86C))
    }
    else -> Column(Modifier.fillMaxSize().padding(pad).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
     Text("ربط الحاسوب",fontSize=20.sp,fontWeight=FontWeight.Bold)
     Text("مرافق الحاسوب يدعم ملفات مساحة عمل محددة فقط، بعد المصادقة.")
     Text("لا ينفذ أوامر طرفية عشوائية ولا يتحكم بالجهاز خفية.")
     Text("استخدم شبكة خاصة موثوقة ولا تعرض خدمة المرافق للإنترنت العام.")
     Text("لم يتم ربط الحاسوب بعد.",color=Color(0xFFD9B86C))
    }
   }
  }
 }
}

suspend fun ollama(host:String,model:String,history:List<ChatLine>):String = withContext(Dispatchers.IO) {
 try {
  val conn=(URL(host.trimEnd('/')+"/api/chat").openConnection() as HttpURLConnection).apply {
   requestMethod="POST"; connectTimeout=10000; readTimeout=120000; doOutput=true
   setRequestProperty("Content-Type","application/json")
  }
  val arr=org.json.JSONArray()
  history.takeLast(24).forEach { arr.put(JSONObject().put("role",it.role).put("content",it.text)) }
  val body=JSONObject().put("model",model).put("messages",arr).put("stream",false).toString()
  conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
  val code=conn.responseCode
  val stream=if(code in 200..299) conn.inputStream else conn.errorStream
  val result=stream.bufferedReader().use { it.readText() }
  if(code !in 200..299) "تعذّر الاتصال: HTTP "+code+" — "+result
  else JSONObject(result).optJSONObject("message")?.optString("content") ?: "لم يصل رد مفهوم."
 } catch(e:Exception) { "تعذّر الاتصال. تحقق من العنوان والشبكة والنموذج. "+(e.message ?: "خطأ غير معروف") }
}