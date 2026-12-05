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
import androidx.compose.material.icons.filled.Send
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

private val Navy = Color(0xFF101827)
private val Panel = Color(0xFF1B293B)
private val Cyan = Color(0xFF42D7D0)

data class ChatMessage(val role: String, val content: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Cyan,
                    background = Navy,
                    surface = Panel,
                    onPrimary = Navy
                )
            ) {
                CyberChat()
            }
        }
    }
}

@Composable
private fun CyberChat() {
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth()
                .background(Panel)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "CyberGPT",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    "AI • Cybersecurity • Programming",
                    color = Cyan,
                    style = MaterialTheme.typography.bodySmall
                )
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
                Text(
                    "مرحباً بك في CyberGPT",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "مساعدك في الذكاء الاصطناعي والأمن السيبراني والبرمجة وPython وTermux وتحليل الأكواد.",
                    color = Color.LightGray
                )
                Spacer(Modifier.height(16.dp))
                Text("Developed by Djarahe", color = Cyan)
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (isUser) Color(0xFF174B59) else Panel,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 330.dp)
                        ) {
                            Text(
                                msg.content,
                                color = Color.White,
                                modifier = Modifier.padding(13.dp)
                            )
                        }
                    }
                }

                if (busy) {
                    item {
                        Text(
                            "CyberGPT يكتب...",
                            color = Cyan,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }

        error?.let {
            Text(
                it,
                color = Color(0xFFFF8A80),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        Row(
            Modifier.fillMaxWidth()
                .background(Panel)
                .padding(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اكتب رسالتك هنا...") },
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
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Send",
                    tint = Cyan
                )
            }
        }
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
