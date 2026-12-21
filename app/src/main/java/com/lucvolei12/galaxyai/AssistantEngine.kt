package com.lucvolei12.galaxyai

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class AssistantResult(
    val text: String,
    val intentAction: String? = null,
    val packageName: String? = null,
    val dataUri: String? = null,
    val integerExtras: Map<String, Int> = emptyMap(),
    val stringExtras: Map<String, String> = emptyMap(),
    val memoryToSave: String? = null,
    val clearMemories: Boolean = false,
    val useModel: Boolean = false
)

/**
 * Motor de comandos local. Não acessa a internet nem envia dados a servidores.
 * As respostas generativas exigem uma integração de modelo local em etapa futura.
 */
object AssistantEngine {
    private val mathPattern =
        Regex("""(-?\d+(?:[.,]\d+)?)\s*([+\-x×*/])\s*(-?\d+(?:[.,]\d+)?)""")
    private val alarmPattern =
        Regex("""(?:definir|criar|colocar|programar)?\s*alarme(?:\s+para)?\s+(\d{1,2}):(\d{2})""")
    private val timerPattern =
        Regex("""(?:temporizador|timer)(?:\s+de)?\s+(\d+)\s*(segundos?|minutos?|horas?)""")
    private val smsPattern =
        Regex("""(?:enviar|mandar)\s+(?:uma\s+)?mensagem\s+para\s+([+\d][\d\s().-]{7,})\s+(?:dizendo|com\s+texto)\s+(.+)""")
    private val callPattern =
        Regex("""(?:ligar|telefone|chamar)\s+(?:para\s+)?([+\d][\d\s().-]{7,})""")

    fun reply(
        input: String,
        now: LocalDateTime = LocalDateTime.now(),
        memories: Set<String> = emptySet()
    ): AssistantResult {
        val message = input.trim()
        val normalized = message.lowercase(Locale("pt", "BR"))

        if (normalized.isBlank()) {
            return AssistantResult("Pode escrever uma mensagem para começarmos.")
        }

        if (normalized == "oi" || normalized == "olá" || normalized == "ola" ||
            normalized.startsWith("bom dia") || normalized.startsWith("boa tarde") ||
            normalized.startsWith("boa noite")
        ) {
            return AssistantResult("Olá! Sou o Galaxy AI, seu assistente local. Como posso ajudar?")
        }

        if (normalized == "ajuda" || normalized.contains("o que posso fazer") ||
            normalized.contains("quais comandos")
        ) {
            return AssistantResult(
                "Posso informar hora e data, fazer contas, guardar e apagar memórias, abrir apps e configurações, " +
                    "preparar alarmes e temporizadores, abrir o discador e preparar SMS para você confirmar. " +
                    "Com um modelo GGUF carregado, também respondo perguntas com IA local."
            )
        }

        if (normalized.contains("o que você lembra") || normalized.contains("o que voce lembra") ||
            normalized == "minhas memórias" || normalized == "minhas memorias"
        ) {
            val saved = memories.filter { it.isNotBlank() }
            val answer = if (saved.isEmpty()) {
                "Ainda não guardei nenhuma memória."
            } else {
                "Estas são as coisas que você me pediu para lembrar:\n" +
                    saved.take(20).joinToString("\n") { "• $it" }
            }
            return AssistantResult(answer)
        }

        if (normalized.contains("apague minhas memórias") || normalized.contains("apague minhas memorias") ||
            normalized.contains("esqueça tudo") || normalized.contains("esqueca tudo")
        ) {
            return AssistantResult("Certo. Apaguei as memórias salvas neste aplicativo.", clearMemories = true)
        }

        if (normalized.startsWith("lembre que ") || normalized.startsWith("lembre de ") ||
            normalized.startsWith("guarde que ") || normalized.startsWith("guarde ")
        ) {
            val memory = message.substringAfter(' ').trim()
                .removePrefix("que ").removePrefix("de ").trim()
            if (memory.isBlank()) {
                return AssistantResult("Escreva o que você quer que eu lembre.")
            }
            return AssistantResult("Vou guardar isso neste aparelho: $memory", memoryToSave = memory)
        }

        if (normalized.contains("que horas") || normalized == "hora" ||
            normalized.contains("qual a hora") || normalized.contains("horário")
        ) {
            val time = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale("pt", "BR")))
            return AssistantResult("Agora são $time.")
        }

        if (normalized.contains("qual a data") || normalized.contains("que dia é") ||
            normalized.contains("que dia e") || normalized.contains("data de hoje") ||
            normalized == "data"
        ) {
            val date = now.format(
                DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", Locale("pt", "BR"))
            )
            return AssistantResult("Hoje é $date.")
        }

        val sms = smsPattern.find(normalized)
        if (sms != null) {
            val number = sms.groupValues[1].filter { it.isDigit() || it == '+' }
            val bodyStart = message.indexOf(sms.groupValues[2], ignoreCase = true)
            val body = if (bodyStart >= 0) message.substring(bodyStart).trim() else sms.groupValues[2]
            if (number.count { it.isDigit() } in 8..15 && body.isNotBlank()) {
                return AssistantResult(
                    text = "Vou abrir seu aplicativo de SMS para você revisar e enviar a mensagem.",
                    intentAction = "android.intent.action.SENDTO",
                    dataUri = "smsto:$number",
                    stringExtras = mapOf("sms_body" to body)
                )
            }
        }

        val call = callPattern.find(normalized)
        if (call != null) {
            val number = call.groupValues[1].filter { it.isDigit() || it == '+' }
            if (number.count { it.isDigit() } in 8..15) {
                return AssistantResult(
                    text = "Abrindo o discador para você confirmar a ligação.",
                    intentAction = "android.intent.action.DIAL",
                    dataUri = "tel:$number"
                )
            }
        }

        val alarm = alarmPattern.find(normalized)
        if (alarm != null) {
            val hour = alarm.groupValues[1].toIntOrNull()
            val minute = alarm.groupValues[2].toIntOrNull()
            if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
                return AssistantResult(
                    text = "Abrindo o relógio para configurar o alarme às %02d:%02d.".format(hour, minute),
                    intentAction = "android.intent.action.SET_ALARM",
                    integerExtras = mapOf(
                        "android.intent.extra.alarm.HOUR" to hour,
                        "android.intent.extra.alarm.MINUTES" to minute
                    )
                )
            }
            return AssistantResult("Não reconheci esse horário. Use o formato 07:30.")
        }

        val timer = timerPattern.find(normalized)
        if (timer != null) {
            val amount = timer.groupValues[1].toLongOrNull()
            val unit = timer.groupValues[2]
            if (amount != null && amount in 1..86400) {
                val multiplier = when {
                    unit.startsWith("segundo") -> 1L
                    unit.startsWith("minuto") -> 60L
                    else -> 3600L
                }
                val seconds = (amount * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                return AssistantResult(
                    text = "Abrindo o relógio para iniciar um temporizador de $amount $unit.",
                    intentAction = "android.intent.action.SET_TIMER",
                    integerExtras = mapOf("android.intent.extra.alarm.LENGTH" to seconds)
                )
            }
        }

        val calculation = mathPattern.find(normalized)
        if (calculation != null) {
            val left = calculation.groupValues[1].replace(',', '.').toDoubleOrNull()
            val operator = calculation.groupValues[2]
            val right = calculation.groupValues[3].replace(',', '.').toDoubleOrNull()

            if (left != null && right != null) {
                val answer = when (operator) {
                    "+" -> left + right
                    "-" -> left - right
                    "x", "×", "*" -> left * right
                    "/" -> {
                        if (right == 0.0) return AssistantResult("Não é possível dividir por zero.")
                        left / right
                    }
                    else -> return AssistantResult("Não consegui interpretar essa conta.")
                }

                val formatted = if (answer.isFinite() && answer % 1.0 == 0.0) {
                    answer.toLong().toString()
                } else {
                    String.format(Locale("pt", "BR"), "%.2f", answer)
                }
                return AssistantResult("O resultado é $formatted.")
            }
        }

        if (normalized.contains("abrir wi-fi") || normalized.contains("abrir wifi") ||
            normalized.contains("configurar wi-fi") || normalized.contains("configurar wifi")
        ) {
            return AssistantResult("Abrindo as configurações de Wi-Fi.", "android.settings.WIFI_SETTINGS")
        }

        if (normalized.contains("abrir bluetooth") || normalized.contains("configurar bluetooth")) {
            return AssistantResult("Abrindo as configurações de Bluetooth.", "android.settings.BLUETOOTH_SETTINGS")
        }

        if (normalized.contains("abrir som") || normalized.contains("configurar som") ||
            normalized.contains("volume")
        ) {
            return AssistantResult("Abrindo as configurações de som.", "android.settings.SOUND_SETTINGS")
        }

        if (normalized.contains("abrir tela") || normalized.contains("configurar tela") ||
            normalized.contains("brilho")
        ) {
            return AssistantResult("Abrindo as configurações de tela.", "android.settings.DISPLAY_SETTINGS")
        }

        if (normalized.contains("abrir configurações") || normalized.contains("abrir configuracoes") ||
            normalized.contains("configurações do celular") || normalized.contains("configuracoes do celular")
        ) {
            return AssistantResult("Abrindo as configurações do aparelho.", "android.settings.SETTINGS")
        }

        val appPackage = when {
            normalized.contains("abrir youtube") -> "com.google.android.youtube"
            normalized.contains("abrir whatsapp") -> "com.whatsapp"
            normalized.contains("abrir spotify") -> "com.spotify.music"
            normalized.contains("abrir instagram") -> "com.instagram.android"
            normalized.contains("abrir chrome") -> "com.android.chrome"
            normalized.contains("abrir tiktok") -> "com.zhiliaoapp.musically"
            normalized.contains("abrir câmera") || normalized.contains("abrir camera") -> "com.sec.android.app.camera"
            else -> null
        }

        if (appPackage != null) {
            return AssistantResult("Vou tentar abrir o aplicativo.", packageName = appPackage)
        }

        if (normalized.contains("quem é você") || normalized.contains("quem e voce")) {
            return AssistantResult(
                "Sou o Galaxy AI, um projeto independente para Android. Nesta versão, meus comandos e memórias funcionam localmente."
            )
        }

        return AssistantResult(
            text = "Ainda não tenho um modelo de IA generativa instalado. Importe um modelo GGUF para ativar a conversa com IA local.",
            useModel = true
        )
    }
}
