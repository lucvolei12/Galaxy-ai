package com.lucvolei12.galaxyai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GalaxyAiScreen()
        }
    }
}

private data class ChatMessage(val text: String, val fromUser: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalaxyAiScreen() {
    val context = LocalContext.current
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "Olá! Sou o Galaxy AI. Esta versão funciona localmente e já entende alguns comandos básicos.",
                false
            )
        )
    }
    var draft by remember { mutableStateOf("") }

    val sendMessage: (String) -> Unit = { raw ->
        val text = raw.trim()
        if (text.isNotEmpty()) {
            messages.add(ChatMessage(text, true))
            val result = AssistantEngine.reply(text)
            messages.add(ChatMessage(result.text, false))

            try {
                when {
                    result.intentAction != null -> {
                        context.startActivity(Intent(result.intentAction))
                    }
                    result.packageName != null -> {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(result.packageName)
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        } else {
                            messages.add(ChatMessage("Esse aplicativo não está instalado ou não pode ser aberto.", false))
                        }
                    }
                }
            } catch (_: Exception) {
                messages.add(ChatMessage("Não consegui abrir esse destino neste aparelho.", false))
            }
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
                            Text("Assistente local • versão inicial", fontSize = 11.sp, color = Color(0xFFC7C5E8))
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
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                sendMessage(draft)
                                draft = ""
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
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
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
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
                            ) {
                                Text("Hora")
                            }
                            Button(
                                onClick = { sendMessage("Abrir Wi-Fi") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5142A8))
                            ) {
                                Text("Wi-Fi")
                            }
                            Button(
                                onClick = { sendMessage("Quanto é 25 x 4?") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5142A8))
                            ) {
                                Text("Calcular")
                            }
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
