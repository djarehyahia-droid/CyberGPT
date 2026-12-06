package com.cybergpt.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

private const val BACKEND_URL = "https://cybergpt-45e2.onrender.com"

data class ChatMessage(val role: String, val content: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CyberGPTApp() }
    }
}

@Composable
private fun CyberGPTApp() {
    var dark by remember { mutableStateOf(false) }

    val colors = if (dark) darkColorScheme(
        primary = Color(0xFF10A37F),
        background = Color(0xFF212121),
        surface = Color(0xFF303030),
        onBackground = Color.White,
        onSurface = Color.White
    ) else lightColorScheme(
        primary = Color(0xFF10A37F),
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFF7F7F8),
        onBackground = Color(0xFF202123),
        onSurface = Color(0xFF202123)
    )

    MaterialTheme(colorScheme = colors) {
        CyberChat(
            darkMode = dark,
            onToggleDarkMode = { dark = !dark }
        )
    }
}

@Composable
private fun CyberChat(darkMode: Boolean, onToggleDarkMode: () -> Unit) {
    val background = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    val foreground = MaterialTheme.colorScheme.onBackground
    val green = Color(0xFF10A37F)

    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }

    val messages = remember { mutableStateListOf<ChatMessage>() }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth()
                .background(surface)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.Menu, "القائمة", tint = foreground)
            }

            Column(Modifier.weight(1f)) {
                Text(
                    "CyberGPT",
                    color = foreground,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "AI Assistant",
                    color = green,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            IconButton(onClick = onToggleDarkMode) {
                Icon(
                    if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                    "المظهر",
                    tint = foreground
                )
            }

            IconButton(onClick = { messages.clear(); error = null }) {
                Icon(Icons.Default.Add, "محادثة جديدة", tint = foreground)
            }
        }

        if (messages.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = green.copy(alpha = 0.12f)
                ) {
                    Text("🛡️", modifier = Modifier.padding(22.dp),
                        style = MaterialTheme.typography.displayMedium)
                }

                Spacer(Modifier.height(22.dp))

                Text(
                    "مرحباً بك في CyberGPT",
                    color = foreground,
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    "مساعدك الذكي للبرمجة والذكاء الاصطناعي والأمن السيبراني.",
                    color = foreground.copy(alpha = 0.7f)
                )

                Spacer(Modifier.height(25.dp))

                listOf(
                    "تحليل الأكواد والبرمجة",
                    "الأمن السيبراني واختبار الاختراق المصرح",
                    "Python وLinux وTermux"
                ).forEach { suggestion ->
                    Surface(
                        color = surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(
                            suggestion,
                            color = foreground,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
                Text("Developed by Djarahe", color = green)
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(messages) { msg ->
                    val isUser = msg.role == "user"

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (isUser) green.copy(alpha = 0.13f) else surface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.widthIn(max = 340.dp)
                        ) {
                            Text(
                                msg.content,
                                color = foreground,
                                modifier = Modifier.padding(15.dp)
                            )
                        }
                    }
                }

                if (busy) {
                    item {
                        Text("CyberGPT يكتب...", color = green)
                    }
                }
            }
        }

        error?.let {
            Text(
                it,
                color = Color(0xFFD32F2F),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
            )
        }

        Row(
            Modifier.fillMaxWidth()
                .background(surface)
                .padding(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اسأل CyberGPT...") },
                maxLines = 5,
                enabled = !busy,
                shape = RoundedCornerShape(24.dp)
            )

            Spacer(Modifier.width(7.dp))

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
                            val answer = askBackend(messages.toList())
                            messages.add(ChatMessage("assistant", answer))
                        } catch (e: Exception) {
                            error = "تعذر الاتصال: ${e.message ?: "تحقق من الإنترنت والخادم"}"
                        } finally {
                            busy = false
                        }
                    }
                }
            ) {
                Icon(Icons.Default.Send, "إرسال", tint = green)
            }
        }

        Text(
            "CyberGPT • Developed by Djarahe",
            color = foreground.copy(alpha = 0.45f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 5.dp)
        )
    }


    if (menuOpen) {
        AlertDialog(
            onDismissRequest = { menuOpen = false },
            title = { Text("CyberGPT") },
            text = {
                Column {
                    TextButton(onClick = {
                        messages.clear()
                        error = null
                        menuOpen = false
                    }) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("محادثة جديدة")
                    }

                    TextButton(onClick = {
                        onToggleDarkMode()
                        menuOpen = false
                    }) {
                        Icon(Icons.Default.DarkMode, null)
                        Spacer(Modifier.width(8.dp))
                        Text("تبديل المظهر")
                    }

                    Text(
                        "Developed by Djarahe",
                        color = green,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { menuOpen = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}

private suspend fun askBackend(history: List<ChatMessage>): String =
    withContext(Dispatchers.IO) {
        val client = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()

        val array = JSONArray()
        history.takeLast(20).forEach { msg ->
            array.put(
                JSONObject()
                    .put("role", msg.role)
                    .put("content", msg.content)
            )
        }

        val payload = JSONObject().put("messages", array)
        val body = payload.toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url("$BACKEND_URL/chat")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()

            if (!response.isSuccessful) {
                val detail = runCatching {
                    JSONObject(raw).optString("error")
                }.getOrNull()

                throw IllegalStateException(
                    detail?.takeIf { it.isNotBlank() } ?: "HTTP ${response.code}"
                )
            }

            JSONObject(raw).optString("reply")
                .ifBlank { "لم يصل رد صالح من الخادم." }
        }
    }
