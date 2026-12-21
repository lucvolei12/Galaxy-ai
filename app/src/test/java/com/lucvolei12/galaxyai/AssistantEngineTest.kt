package com.lucvolei12.galaxyai

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class AssistantEngineTest {
    @Test
    fun calculatesMultiplicationOffline() {
        val result = AssistantEngine.reply("Quanto é 25 x 4?")
        assertEquals("O resultado é 100.", result.text)
    }

    @Test
    fun rejectsDivisionByZero() {
        val result = AssistantEngine.reply("10 / 0")
        assertEquals("Não é possível dividir por zero.", result.text)
    }

    @Test
    fun reportsTimeUsingInjectedClock() {
        val fixedTime = LocalDateTime.of(2026, 12, 21, 9, 7)
        val result = AssistantEngine.reply("Que horas são?", fixedTime)
        assertEquals("Agora são 09:07.", result.text)
    }

    @Test
    fun returnsWifiSettingsAction() {
        val result = AssistantEngine.reply("Abrir Wi-Fi")
        assertEquals("android.settings.WIFI_SETTINGS", result.intentAction)
    }
}
