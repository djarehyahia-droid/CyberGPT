package com.cybergpt.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.UUID

private val Navy = Color(0xFF101827)
private val Panel = Color(0xFF1B293B)
private val Cyan = Color(0xFF42D7D0)

data class ChatMessage(val role: String, val content: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("cybergpt", Context.MODE_PRIVATE)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Cyan,
                    background = Navy,
                    surface = Panel,
                    onPrimary = Navy
                )
            ) {
                CyberChat(
                    initialUrl = prefs.getString("backend_url", "") ?: "",
                    initialLicense = prefs.getString("license_key", "") ?: "",
                    deviceId = prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("device_id", it).apply() },
                    onSaveUrl = { prefs.edit().putString("backend_url", it).apply() },
                    onSaveLicense = { prefs.edit().putString("license_key", it).apply() }
                )
            }
        }
    }
}

@Composable
private fun CyberChat(initialUrl: String, initialLicense: String, deviceId: String, onSaveUrl: (String) -> Unit, onSaveLicense: (String) -> Unit) {
    var backendUrl by remember { mutableStateOf(initialUrl) }
    var licenseKey by remember { mutableStateOf(initialLicense) }
    var activationCode by remember { mutableStateOf("") }
    var activationBusy by remember { mutableStateOf(false) }
    var showActivation by remember { mutableStateOf(initialLicense.isBlank()) }
    var showSettings by remember { mutableStateOf(initialUrl.isBlank()) }
    var urlDraft by remember { mutableStateOf(initialUrl) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().background(Navy).statusBarsPadding().navigationBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().background(Panel).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("CyberGPT", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("مساعد الأمن السيبراني الذكي", color = Cyan, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { urlDraft = backendUrl; showSettings = true }) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
            }
        }

        if (messages.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🛡️", style = MaterialTheme.typography.displayLarge)
                Spacer(Modifier.height(12.dp))
                Text("مرحباً بك في CyberGPT", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    "اسأل عن أمن الشبكات، اختبار تطبيقات الويب، OWASP، Python، Android، والتحليل الجنائي الرقمي.",
                    color = Color.LightGray
                )
                Spacer(Modifier.height(14.dp))
                Text("استخدمه للتعلم والاختبار على الأنظمة التي تملكها أو لديك تصريح بفحصها.", color = Cyan)
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    val isUser = msg.role == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
                        Surface(
                            color = if (isUser) Color(0xFF174B59) else Panel,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 330.dp)
                        ) {
                            Text(msg.content, color = Color.White, modifier = Modifier.padding(13.dp))
                        }
                    }
                }
                if (busy) item {
                    Text("CyberGPT يكتب...", color = Cyan, modifier = Modifier.padding(8.dp))
                }
            }
        }

        error?.let {
            Text(it, color = Color(0xFFFF8A80), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }

        Row(
            Modifier.fillMaxWidth().background(Panel).padding(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اكتب سؤالك الأمني...") },
                maxLines = 5,
                enabled = !busy,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Cyan,
                    unfocusedBorderColor = Color.Gray
                )
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                enabled = !busy && input.isNotBlank(),
                onClick = {
                    val prompt = input.trim()
                    input = ""
                    messages.add(ChatMessage("user", prompt))
                    error = null
                    busy = true
                    scope.launch {
                        try {
                            val answer = askBackend(backendUrl, licenseKey, deviceId, messages.toList())
                            messages.add(ChatMessage("assistant", answer))
                        } catch (e: Exception) {
                            error = "تعذر الاتصال: ${e.message ?: "تحقق من رابط الخادم والإنترنت"}"
                        } finally {
                            busy = false
                        }
                    }
                }
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = Cyan)
            }
        }
    }

    if (showActivation) {
        AlertDialog(
            onDismissRequest = { if (licenseKey.isNotBlank()) showActivation = false },
            title = { Text("تفعيل CyberGPT") },
            text = {
                Column {
                    Text("أدخل كود التفعيل الذي حصلت عليه.")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = activationCode, onValueChange = { activationCode = it }, label = { Text("كود التفعيل") }, singleLine = true)
                    if (activationBusy) { Spacer(Modifier.height(8.dp)); CircularProgressIndicator() }
                }
            },
            confirmButton = {
                TextButton(enabled = !activationBusy && activationCode.isNotBlank() && backendUrl.startsWith("https://"), onClick = {
                    activationBusy = true
                    error = null
                    scope.launch {
                        try {
                            activateLicense(backendUrl, activationCode.trim(), deviceId)
                            licenseKey = activationCode.trim().uppercase()
                            onSaveLicense(licenseKey)
                            showActivation = false
                        } catch (e: Exception) { error = e.message ?: "فشل التفعيل" }
                        finally { activationBusy = false }
                    }
                }) { Text("تفعيل") }
            },
            dismissButton = { TextButton(onClick = { if (licenseKey.isNotBlank()) showActivation = false }) { Text("إلغاء") } }
        )
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { if (backendUrl.isNotBlank()) showSettings = false },
            title = { Text("إعداد الخادم") },
            text = {
                Column {
                    Text("أدخل رابط Backend المنشور، مثال: https://your-service.onrender.com")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text("Backend URL") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    backendUrl = urlDraft.trim().trimEnd('/')
                    onSaveUrl(backendUrl)
                    showSettings = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { if (backendUrl.isNotBlank()) showSettings = false }) { Text("إلغاء") }
            }
        )
    }
}

private suspend fun activateLicense(baseUrl: String, code: String, deviceId: String) = withContext(Dispatchers.IO) {
    require(baseUrl.startsWith("https://")) { "أدخل رابط HTTPS للخادم أولاً من الإعدادات" }
    val payload = JSONObject().put("code", code).put("deviceId", deviceId)
    val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    val request = Request.Builder().url("$baseUrl/license/activate").post(body).build()
    OkHttpClient().newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        if (!response.isSuccessful || !JSONObject(raw).optBoolean("activated")) {
            val detail = runCatching { JSONObject(raw).optString("error") }.getOrNull()
            throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "HTTP ${response.code}")
        }
    }
}

private suspend fun askBackend(baseUrl: String, licenseKey: String, deviceId: String, history: List<ChatMessage>): String =
    withContext(Dispatchers.IO) {
        require(baseUrl.startsWith("https://")) { "أدخل رابط HTTPS صحيحاً من الإعدادات" }
        val client = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()

        val array = JSONArray()
        history.takeLast(20).forEach { msg ->
            array.put(JSONObject().put("role", msg.role).put("content", msg.content))
        }
        val payload = JSONObject().put("messages", array)
        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$baseUrl/chat")
            .header("X-License-Key", licenseKey)
            .header("X-Device-Id", deviceId)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "HTTP ${response.code}")
            }
            JSONObject(raw).optString("reply").ifBlank { "لم يصل رد صالح من الخادم." }
        }
    }
