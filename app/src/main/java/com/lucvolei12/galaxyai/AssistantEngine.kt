package com.lucvolei12.galaxyai

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class AssistantResult(
    val text: String,
    val intentAction: String? = null,
    val packageName: String? = null
)

/**
 * Motor local inicial. Não usa rede nem serviços externos.
 * Um modelo generativo local poderá ser integrado em uma etapa futura.
 */
object AssistantEngine {
    private val mathPattern =
        Regex("""(-?\d+(?:[.,]\d+)?)\s*([+\-x×*/])\s*(-?\d+(?:[.,]\d+)?)""")

    fun reply(input: String, now: LocalDateTime = LocalDateTime.now()): AssistantResult {
        val message = input.trim()
        val normalized = message.lowercase(Locale("pt", "BR"))

        if (normalized.isBlank()) {
            return AssistantResult("Pode escrever uma mensagem para começarmos.")
        }

        if (normalized == "oi" || normalized == "olá" || normalized == "ola" ||
            normalized.startsWith("bom dia") || normalized.startsWith("boa tarde") ||
            normalized.startsWith("boa noite")
        ) {
            return AssistantResult("Olá! Sou o Galaxy AI, seu assistente local em versão inicial. Como posso ajudar?")
        }

        if (normalized.contains("que horas") || normalized == "hora" ||
            normalized.contains("qual a hora") || normalized.contains("horário")
        ) {
            val time = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale("pt", "BR")))
            return AssistantResult("Agora são " + time + ".")
        }

        if (normalized.contains("qual a data") || normalized.contains("que dia é") ||
            normalized.contains("data de hoje") || normalized == "data"
        ) {
            val date = now.format(
                DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", Locale("pt", "BR"))
            )
            return AssistantResult("Hoje é " + date + ".")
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
                        if (right == 0.0) {
                            return AssistantResult("Não é possível dividir por zero.")
                        }
                        left / right
                    }
                    else -> return AssistantResult("Não consegui interpretar essa conta.")
                }

                val formatted = if (answer.isFinite() && answer % 1.0 == 0.0) {
                    answer.toLong().toString()
                } else {
                    String.format(Locale("pt", "BR"), "%.2f", answer)
                }
                return AssistantResult("O resultado é " + formatted + ".")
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
            else -> null
        }

        if (appPackage != null) {
            return AssistantResult("Vou tentar abrir o aplicativo.", packageName = appPackage)
        }

        if (normalized.contains("quem é você") || normalized.contains("quem e voce")) {
            return AssistantResult(
                "Sou o Galaxy AI, um projeto independente para Android. Nesta versão, respondo comandos simples sem internet."
            )
        }

        return AssistantResult(
            "Ainda estou na versão inicial e não tenho um modelo de IA generativa instalado. " +
                "Por enquanto consigo responder saudações, informar hora e data, fazer contas simples " +
                "e abrir alguns aplicativos ou configurações do Android."
        )
    }
}
