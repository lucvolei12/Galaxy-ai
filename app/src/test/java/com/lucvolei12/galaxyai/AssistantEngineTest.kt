package com.lucvolei12.galaxyai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun createsAlarmIntentForValidTime() {
        val result = AssistantEngine.reply("Definir alarme para 07:30")
        assertEquals("android.intent.action.SET_ALARM", result.intentAction)
        assertEquals(7, result.integerExtras["android.intent.extra.alarm.HOUR"])
        assertEquals(30, result.integerExtras["android.intent.extra.alarm.MINUTES"])
    }

    @Test
    fun rejectsInvalidAlarmTime() {
        val result = AssistantEngine.reply("Alarme para 25:90")
        assertTrue(result.intentAction == null)
        assertTrue(result.text.contains("horário"))
    }

    @Test
    fun createsTimerIntentInSeconds() {
        val result = AssistantEngine.reply("Temporizador de 10 minutos")
        assertEquals("android.intent.action.SET_TIMER", result.intentAction)
        assertEquals(600, result.integerExtras["android.intent.extra.alarm.LENGTH"])
    }

    @Test
    fun opensDialerInsteadOfCallingDirectly() {
        val result = AssistantEngine.reply("Ligar para 14999990000")
        assertEquals("android.intent.action.DIAL", result.intentAction)
        assertEquals("tel:14999990000", result.dataUri)
    }

    @Test
    fun preparesSmsForUserReview() {
        val result = AssistantEngine.reply("Enviar mensagem para 14999990000 dizendo Olá, tudo bem?")
        assertEquals("android.intent.action.SENDTO", result.intentAction)
        assertEquals("smsto:14999990000", result.dataUri)
        assertEquals("Olá, tudo bem?", result.stringExtras["sms_body"])
    }

    @Test
    fun savesMemoryLocallyThroughResult() {
        val result = AssistantEngine.reply("Lembre que gosto de respostas curtas")
        assertEquals("gosto de respostas curtas", result.memoryToSave)
    }

    @Test
    fun listsSavedMemories() {
        val result = AssistantEngine.reply(
            "O que você lembra?",
            memories = setOf("gosto de respostas curtas")
        )
        assertTrue(result.text.contains("gosto de respostas curtas"))
    }

    @Test
    fun clearsSavedMemoriesOnRequest() {
        val result = AssistantEngine.reply("Apague minhas memórias")
        assertTrue(result.clearMemories)
        assertFalse(result.text.isBlank())
    }

    @Test
    fun unknownQuestionIsRoutedToLocalLanguageModel() {
        val result = AssistantEngine.reply("Me explique como funciona a gravidade")
        assertTrue(result.useModel)
    }

    @Test
    fun helpCommandListsLocalFeatures() {
        val result = AssistantEngine.reply("ajuda")
        assertTrue(result.text.contains("memórias"))
        assertFalse(result.useModel)
    }
}
