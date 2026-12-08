package com.thodu.familyassist.util

import android.content.Context
import android.speech.tts.TextToSpeech
import com.thodu.familyassist.data.Prefs
import java.util.Locale

/** Regional voice guidance using Android's built-in TextToSpeech (te-IN, hi-IN, en-IN). */
object VoiceGuide {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingText: String? = null
    private var pendingLang: String = LocaleHelper.TELUGU

    private fun localeFor(lang: String): Locale = when (lang) {
        LocaleHelper.TELUGU -> Locale("te", "IN")
        LocaleHelper.HINDI -> Locale("hi", "IN")
        else -> Locale("en", "IN")
    }

    fun speak(context: Context, text: String, force: Boolean = false) {
        val prefs = Prefs(context)
        if (!force && !prefs.voiceGuidance) return
        val lang = prefs.language
        val appCtx = context.applicationContext

        if (tts == null) {
            pendingText = text
            pendingLang = lang
            tts = TextToSpeech(appCtx) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ready = true
                    tts?.language = localeFor(pendingLang)
                    pendingText?.let { msg ->
                        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "thodu_tts")
                    }
                }
                pendingText = null
            }
            return
        }

        if (ready) {
            tts?.language = localeFor(lang)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "thodu_tts")
        } else {
            pendingText = text
            pendingLang = lang
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }
}
