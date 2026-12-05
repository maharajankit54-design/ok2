package com.vedicpanchang.core.data.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.widget.Toast
import java.util.Locale

/**
 * 100% Offline Android Hindi TTS helper for the 1-tap [सुनें] button.
 * Falls back gracefully to device default locale or shows a gentle Hindi Toast if unavailable.
 */
class HindiTtsHelper(private val appContext: Context) {
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false

    init {
        tts = TextToSpeech(appContext.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val hiRes = tts?.setLanguage(Locale("hi", "IN"))
                val hiOk = hiRes != TextToSpeech.LANG_MISSING_DATA && hiRes != TextToSpeech.LANG_NOT_SUPPORTED
                if (!hiOk) {
                    val defRes = tts?.setLanguage(Locale.getDefault())
                    ready = defRes != TextToSpeech.LANG_MISSING_DATA && defRes != TextToSpeech.LANG_NOT_SUPPORTED
                } else {
                    ready = true
                }
                tts?.setSpeechRate(0.92f)
            }
        }
    }

    fun speak(textHi: String) {
        if (!ready) {
            Toast.makeText(
                appContext.applicationContext,
                "ऑफ़लाइन हिंदी आवाज़ उपलब्ध नहीं है — फ़ोन सेटिंग्स में Google TTS हिंदी डाउनलोड करें",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        tts?.stop()
        tts?.speak(textHi, TextToSpeech.QUEUE_FLUSH, null, "vedic_tts_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
