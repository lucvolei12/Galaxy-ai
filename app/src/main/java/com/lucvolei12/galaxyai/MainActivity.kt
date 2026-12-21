package com.lucvolei12.galaxyai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var textToSpeech: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        textToSpeech = TextToSpeech(this) { status ->
            if (status != TextToSpeech.ERROR) {
                textToSpeech?.language = Locale("pt", "BR")
            }
        }

        setContent {
            GalaxyAiScreen(
                onSpeak = { speak(it) }
            )
        }
    }

    private fun speak(text: String) {
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "galaxy-ai-response")
    }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }
}

private data class ChatMessage(val text: String, val fromUser: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalaxyAiScreen(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("galaxy_ai_private", Context.MODE_PRIVATE)
    }

    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            val stored = runCatching {
                JSONArray(preferences.getString("history", "[]"))
            }.getOrNull()
            if (stored != null) {
                for (index in 0 until stored.length()) {
                    val item = stored.optJSONObject(index) ?: continue
                    val text = item.optString("text")
                    if (text.isNotBlank()) {
                        add(ChatMessage(text, item.optBoolean("fromUser")))
                    }
                }
            }
        }
    }

    val memories = remember {
        mutableStateListOf<String>().apply {
            addAll(preferences.getStringSet("memories", emptySet())?.toList() ?: emptyList())
        }
    }

    var draft by remember { mutableStateOf("") }
    var readAloud by remember { mutableStateOf(false) }

    fun persistMessages() {
        val history = JSONArray()
        messages.takeLast(100).forEach { message ->
            history.put(
                JSONObject()
                    .put("text", message.text)
                    .put("fromUser", message.fromUser)
            )
        }
        preferences.edit().putString("history", history.toString()).apply()
    }

    fun persistMemories() {
        preferences.edit().putStringSet("memories", memories.toSet()).apply()
    }

    val sendMessage: (String) -> Unit = { raw ->
        val text = raw.trim()
        if (text.isNotEmpty()) {
            messages.add(ChatMessage(text, true))
            val result = AssistantEngine.reply(text, memories = memories.toSet())

            result.memoryToSave?.let { memory ->
                if (!memories.contains(memory)) memories.add(memory)
                persistMemories()
            }
            if (result.clearMemories) {
                memories.clear()
                persistMemories()
            }

            messages.add(ChatMessage(result.text, false))
            persistMessages()

            if (readAloud) onSpeak(result.text)

            try {
                when {
                    result.intentAction != null -> {
                        val intent = Intent(result.intentAction).apply {
                            result.dataUri?.let { data = Uri.parse(it) }
                            result.integerExtras.forEach { (key, value) -> putExtra(key, value) }
                            result.stringExtras.forEach { (key, value) -> putExtra(key, value) }
                        }
                        context.startActivity(intent)
                    }
                    result.packageName != null -> {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(result.packageName)
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        } else {
                            messages.add(
                                ChatMessage("Esse aplicativo não está instalado ou não pode ser aberto.", false)
                            )
                            persistMessages()
                        }
                    }
                }
            } catch (_: Exception) {
                messages.add(ChatMessage("Não consegui abrir esse destino neste aparelho.", false))
                persistMessages()
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val recognized = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!recognized.isNullOrBlank()) sendMessage(recognized)
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFB7AAFF),
            secondary = Color(0xFF8E82E8),
            background = Color(0xFF0C1020),
            surface = Color(0xFF17152D)
        )
    ) {
        Scaffold(
            containerColor = Color(0xFF0C1020),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Galaxy AI", fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                "Assistente local • versão inicial",
                                fontSize = 11.sp,
                                color = Color(0xFFC7C5E8)
                            )
                        }
                    },
                    actions = {
                        TextButton(onClick = { readAloud = !readAloud }) {
                            Text(if (readAloud) "Voz ligada" else "Voz desligada")
                        }
                        TextButton(onClick = {
                            messages.clear()
                            persistMessages()
                        }) {
                            Text("Limpar")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF17152D),
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                Surface(color = Color(0xFF17152D), tonalElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Escreva uma mensagem...") },
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    sendMessage(draft)
                                    draft = ""
                                }
                            )
                        )
                        Button(
                            onClick = {
                                val voiceIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale com o Galaxy AI")
                                }
                                try {
                                    speechLauncher.launch(voiceIntent)
                                } catch (_: Exception) {
                                    messages.add(
                                        ChatMessage(
                                            "O reconhecimento de voz não está disponível neste aparelho.",
                                            false
                                        )
                                    )
                                    persistMessages()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5142A8))
                        ) {
                            Text("Falar")
                        }
                        Button(
                            onClick = {
                                sendMessage(draft)
                                draft = ""
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Text("Enviar")
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF17152D), Color(0xFF0C1020))
                        )
                    )
                    .padding(innerPadding)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            "Experimente um comando",
                            color = Color(0xFFDAD7FF),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { sendMessage("Que horas são?") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5142A8))
                            ) { Text("Hora") }
                            Button(
                                onClick = { sendMessage("Abrir Wi-Fi") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5142A8))
                            ) { Text("Wi-Fi") }
                            Button(
                                onClick = { sendMessage("Quanto é 25 x 4?") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5142A8))
                            ) { Text("Calcular") }
                        }
                        Spacer(modifier = Modifier.padding(top = 2.dp))
                        Text(
                            "Também posso criar alarmes e temporizadores, abrir o discador e preparar mensagens SMS.",
                            color = Color(0xFFB5BCD5),
                            fontSize = 12.sp
                        )
                    }
                    items(messages) { message ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (message.fromUser) {
                                Arrangement.End
                            } else {
                                Arrangement.Start
                            }
                        ) {
                            Card(
                                modifier = Modifier.widthIn(max = 320.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (message.fromUser) {
                                        Color(0xFF5142A8)
                                    } else {
                                        Color(0xFF202944)
                                    }
                                )
                            ) {
                                Text(
                                    text = message.text,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    lineHeight = 21.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
