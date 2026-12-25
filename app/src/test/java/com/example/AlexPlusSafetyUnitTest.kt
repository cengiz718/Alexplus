package com.example

import com.example.voice.TurkishVoiceAssistant
import com.example.voice.VoiceCommandAction
import org.junit.Assert.assertEquals
import org.junit.Test

class AlexPlusSafetyUnitTest {

    @Test
    fun voiceAssistantBlocksLaserControlCommands() {
        val blockedInputs = listOf(
            "lazeri başlat",
            "enerjiyi artır",
            "pulse ayarını değiştir",
            "soğutma aç",
            "acil durdur",
            "atış yap"
        )
        blockedInputs.forEach { cmd ->
            val parsed = TurkishVoiceAssistant.parseTurkishCommand(cmd)
            assertEquals("Expected safety block for: $cmd", VoiceCommandAction.BLOCKED_LASER_SAFETY, parsed.action)
        }
    }

    @Test
    fun voiceAssistantParsesSafeTurkishNavigationCommands() {
        assertEquals(
            VoiceCommandAction.ADD_CUSTOMER,
            TurkishVoiceAssistant.parseTurkishCommand("yeni müşteri ekle").action
        )
        assertEquals(
            VoiceCommandAction.OPEN_CAMERA,
            TurkishVoiceAssistant.parseTurkishCommand("kamera merkezini aç").action
        )
        assertEquals(
            VoiceCommandAction.OPEN_LATEST_REPORT,
            TurkishVoiceAssistant.parseTurkishCommand("son raporu aç").action
        )
        assertEquals(
            VoiceCommandAction.SHOW_SESSIONS,
            TurkishVoiceAssistant.parseTurkishCommand("seans geçmişini göster").action
        )
    }
}
