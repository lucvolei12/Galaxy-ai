package com.lucvolei12.galaxyai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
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
            GalaxyAiScreen(onSpeak = { speak(it) })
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
    val scope = rememberCoroutineScope()
    val preferences = remember {
        context.getSharedPreferences("galaxy_ai_private", Context.MODE_PRIVATE)
    }
    val modelFile = remember { File(context.filesDir, "models/assistant.gguf") }

    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            val stored = runCatching {
                JSONArray(preferences.getString("history", "[]"))
            }.getOrNull()
            if (stored != null) {
                for (index in 0 until stored.length()) {
                    val item = stored.optJSONObject(index) ?: continue
                    val text = item.optString("text")
                    if (text.isNotBlank()) add(ChatMessage(text, item.optBoolean("fromUser")))
                }
            }
        }
    }

    val memories = remember {
        mutableStateListOf<String>().apply {
            addAll(preferences.getStringSet("memories", emptySet())?.toList() ?: emptyList())
        }
    }

    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }
    var readAloud by remember { mutableStateOf(false) }
    var loadedModel by remember { mutableStateOf<LlamaModel?>(null) }
    var modelStatus by remember { mutableStateOf("IA local: nenhum modelo carregado") }
    var isLoadingModel by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var showRemoveModelDialog by remember { mutableStateOf(false) }

    fun unloadModel() {
        val activeModel = loadedModel ?: return
        scope.launch {
            withContext(Dispatchers.IO) { Llama.releaseModel(activeModel) }
            loadedModel = null
            modelStatus = "Modelo descarregado da memória • arquivo preservado"
        }
    }

    fun removeModelFile() {
        val activeModel = loadedModel
        loadedModel = null
        scope.launch {
            withContext(Dispatchers.IO) {
                activeModel?.let { Llama.releaseModel(it) }
                if (modelFile.exists()) modelFile.delete()
            }
            modelStatus = "Modelo removido • importe um GGUF para usar a IA local"
        }
    }

    fun reloadSavedModel() {
        if (!modelFile.exists() || isLoadingModel || isGenerating) return
        scope.launch {
            isLoadingModel = true
            modelStatus = "Carregando modelo salvo..."
            try {
                loadedModel = Llama.loadModel(
                    modelPath = modelFile.absolutePath,
                    config = LlamaConfig(contextSize = 2048, threads = 3, gpuLayers = 0)
                )
                modelStatus = "IA local pronta • modelo carregado no aparelho"
            } catch (_: Throwable) {
                modelStatus = "Não foi possível carregar o modelo salvo. Confira a memória livre."
            } finally {
                isLoadingModel = false
            }
        }
    }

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

    fun displayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                    } else null
                }
        }.getOrNull()
    }

    fun importAndLoadModel(uri: Uri) {
        val name = displayName(uri).orEmpty()
        if (!name.endsWith(".gguf", ignoreCase = true)) {
            messages.add(ChatMessage("Selecione um arquivo de modelo com extensão .gguf.", false))
            persistMessages()
            return
        }

        scope.launch {
            isLoadingModel = true
            modelStatus = "Copiando o modelo para o armazenamento privado..."
            try {
                val directory = File(context.filesDir, "models")
                if (!directory.exists() && !directory.mkdirs()) {
                    error("Não foi possível criar a pasta privada do modelo.")
                }
                val temporaryFile = File(directory, "assistant.incoming")
                withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Não foi possível abrir o arquivo selecionado.")
                    input.use { source ->
                        temporaryFile.outputStream().use { target -> source.copyTo(target) }
                    }
                }

                loadedModel?.let { previous ->
                    withContext(Dispatchers.IO) { Llama.releaseModel(previous) }
                    loadedModel = null
                }
                if (modelFile.exists() && !modelFile.delete()) {
                    error("Não foi possível substituir o modelo anterior.")
                }
                if (!temporaryFile.renameTo(modelFile)) {
                    temporaryFile.copyTo(modelFile, overwrite = true)
                    temporaryFile.delete()
                }

                modelStatus = "Carregando IA local... isso pode levar um pouco."
                val model = Llama.loadModel(
                    modelPath = modelFile.absolutePath,
                    config = LlamaConfig(contextSize = 2048, threads = 3, gpuLayers = 0)
                )
                loadedModel = model
                modelStatus = "IA local pronta • modelo carregado no aparelho"
                messages.add(ChatMessage("Modelo de IA carregado! Agora posso responder perguntas sem internet.", false))
                persistMessages()
            } catch (error: Throwable) {
                modelStatus = "Não foi possível carregar o modelo. Confira o arquivo e a memória livre."
                messages.add(ChatMessage("Falha ao carregar a IA local: ${error.message ?: "erro desconhecido"}.", false))
                persistMessages()
            } finally {
                isLoadingModel = false
            }
        }
    }

    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) importAndLoadModel(uri)
    }

    LaunchedEffect(Unit) {
        if (modelFile.exists()) {
            isLoadingModel = true
            modelStatus = "Encontrado modelo salvo • carregando..."
            try {
                loadedModel = Llama.loadModel(
                    modelPath = modelFile.absolutePath,
                    config = LlamaConfig(contextSize = 2048, threads = 3, gpuLayers = 0)
                )
                modelStatus = "IA local pronta • modelo carregado no aparelho"
            } catch (_: Throwable) {
                modelStatus = "Modelo salvo não carregou • importe novamente ou libere memória"
            } finally {
                isLoadingModel = false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            loadedModel?.let { Llama.releaseModel(it) }
            loadedModel = null
        }
    }

    LaunchedEffect(messages.size, isGenerating, isLoadingModel) {
        val lastIndex = listState.layoutInfo.totalItemsCount - 1
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
    }

    val sendMessage: (String) -> Unit = { raw ->
        val text = raw.trim()
        if (text.isNotEmpty() && !isGenerating && !isLoadingModel) {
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

            if (result.useModel && loadedModel != null) {
                val model = loadedModel
                val recentHistory = messages.dropLast(1).takeLast(6).joinToString("\n") { item ->
                    val role = if (item.fromUser) "Usuário" else "Assistente"
                    "$role: ${item.text.take(250)}"
                }
                val memoryContext = memories.take(20).joinToString("; ")
                val historyPrompt = if (recentHistory.isNotBlank()) {
                    "Histórico recente da conversa:\n$recentHistory\n"
                } else {
                    ""
                }
                val memoryPrompt = if (memoryContext.isNotBlank()) {
                    "Memórias que o usuário pediu para guardar: $memoryContext"
                } else {
                    ""
                }
                val systemPrompt =
                    "Você é o Galaxy AI, um assistente pessoal útil e educado. " +
                    "Responda sempre em português do Brasil, com clareza e sem inventar ações que não executou. " +
                    "Prefira respostas curtas. " + historyPrompt + memoryPrompt
                isGenerating = true
                persistMessages()
                scope.launch {
                    try {
                        val answer = Llama.complete(
                            model = model!!,
                            prompt = text,
                            systemPrompt = systemPrompt,
                            maxTokens = 180
                        ).text.trim()
                        messages.add(
                            ChatMessage(
                                answer.ifBlank { "Não consegui gerar uma resposta. Tente perguntar de outra forma." },
                                false
                            )
                        )
                        if (readAloud && answer.isNotBlank()) onSpeak(answer)
                    } catch (error: Throwable) {
                        messages.add(
                            ChatMessage(
                                "A IA local encontrou um erro: ${error.message ?: "falha na geração"}.",
                                false
                            )
                        )
                    } finally {
                        isGenerating = false
                        persistMessages()
                    }
                }
            } else {
                messages.add(ChatMessage(result.text, false))
                persistMessages()
                if (readAloud) onSpeak(result.text)
            }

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
                            messages.add(ChatMessage("Esse aplicativo não está instalado ou não pode ser aberto.", false))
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

    if (showRemoveModelDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveModelDialog = false },
            title = { Text("Remover modelo?") },
            text = {
                Text("O arquivo GGUF será apagado do armazenamento privado. Para usar a IA local novamente, será necessário baixá-lo e importá-lo outra vez.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveModelDialog = false
                    removeModelFile()
                }) { Text("Remover") }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveModelDialog = false }) { Text("Cancelar") }
            }
        )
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
                            Text("Assistente pessoal • offline", fontSize = 11.sp, color = Color(0xFFC7C5E8))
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
                            enabled = !isGenerating && !isLoadingModel,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    sendMessage(draft)
                                    draft = ""
                                }
                            )
                        )
                        Button(
                            enabled = !isGenerating && !isLoadingModel,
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
                                        ChatMessage("O reconhecimento de voz não está disponível neste aparelho.", false)
                                    )
                                    persistMessages()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5142A8))
                        ) { Text("Falar") }
                        Button(
                            enabled = !isGenerating && !isLoadingModel,
                            onClick = {
                                sendMessage(draft)
                                draft = ""
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                        ) { Text("Enviar") }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF17152D), Color(0xFF0C1020)))
                    )
                    .padding(innerPadding)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF202944)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(modelStatus, color = Color.White, fontSize = 13.sp)
                                if (isLoadingModel || isGenerating) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.padding(end = 8.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            if (isLoadingModel) "Preparando modelo..." else "Pensando no próprio aparelho...",
                                            color = Color(0xFFDAD7FF),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = !isLoadingModel && !isGenerating,
                                        onClick = {
                                            try {
                                                context.startActivity(
                                                    Intent(
                                                        Intent.ACTION_VIEW,
                                                        Uri.parse("https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/872f8a96064a1242ac3a3359cad77c3042548405/qwen2.5-0.5b-instruct-q4_k_m.gguf?download=true")
                                                    )
                                                )
                                            } catch (_: Exception) {
                                                messages.add(ChatMessage("Não consegui abrir a página do modelo.", false))
                                                persistMessages()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5142A8))
                                    ) { Text("Baixar modelo") }
                                    Button(
                                        enabled = !isLoadingModel && !isGenerating,
                                        onClick = { modelPicker.launch(arrayOf("*/*")) }
                                    ) { Text("Importar GGUF") }
                                }
                                if (loadedModel != null || modelFile.exists()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (loadedModel != null) {
                                            TextButton(
                                                enabled = !isLoadingModel && !isGenerating,
                                                onClick = { unloadModel() }
                                            ) {
                                                Text("Descarregar da RAM")
                                            }
                                        } else {
                                            TextButton(
                                                enabled = !isLoadingModel && !isGenerating,
                                                onClick = { reloadSavedModel() }
                                            ) {
                                                Text("Carregar modelo salvo")
                                            }
                                        }
                                        TextButton(
                                            enabled = !isLoadingModel && !isGenerating,
                                            onClick = { showRemoveModelDialog = true }
                                        ) {
                                            Text("Remover modelo")
                                        }
                                    }
                                }
                                Text(
                                    "Modelo recomendado: Qwen2.5 0.5B Instruct Q4_K_M (~491 MB). O botão Baixar modelo baixa o GGUF; depois importe o arquivo aqui.",
                                    color = Color(0xFFB5BCD5),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        Text(
                            "Comandos do aparelho",
                            color = Color(0xFFDAD7FF),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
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
                    }
                    items(messages) { message ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                        ) {
                            Card(
                                modifier = Modifier.widthIn(max = 320.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (message.fromUser) Color(0xFF5142A8) else Color(0xFF202944)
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
