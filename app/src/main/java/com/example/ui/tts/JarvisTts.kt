package com.example.ui.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.*

class JarvisTts(
    private val context: Context,
    private val onInitComplete: (Boolean) -> Unit = {}
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            Log.d("JarvisTts", "TTS initialized successfully.")
            onInitComplete(true)
        } else {
            isInitialized = false
            Log.e("JarvisTts", "TTS initialization failed.")
            onInitComplete(false)
        }
    }

    fun setLanguage(languageCode: String) {
        if (!isInitialized) return
        val locale = when (languageCode) {
            "SI" -> Locale("si", "LK")
            "TA" -> Locale("ta", "IN")
            else -> Locale.US
        }
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w("JarvisTts", "Language $languageCode is not supported or missing data. Falling back to default US.")
            tts?.setLanguage(Locale.US)
        }
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        if (!isInitialized) return
        tts?.setSpeechRate(speed)
        tts?.setPitch(pitch)
    }

    fun speak(text: String, languageCode: String, speed: Float, pitch: Float, onSpeakStart: () -> Unit = {}, onSpeakDone: () -> Unit = {}) {
        if (!isInitialized) {
            Log.e("JarvisTts", "TTS not initialized yet.")
            return
        }
        setLanguage(languageCode)
        setSpeedAndPitch(speed, pitch)
        
        onSpeakStart()
        // Provide a utteranceId for listeners
        val params = android.os.Bundle()
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "NECO_UTTERANCE")
        
        tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onSpeakStart()
            }

            override fun onDone(utteranceId: String?) {
                onSpeakDone()
            }

            override fun onError(utteranceId: String?) {
                onSpeakDone()
            }
        })
        
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "NECO_UTTERANCE")
    }

    fun stop() {
        if (isInitialized) {
            tts?.stop()
        }
    }

    fun shutdown() {
        if (isInitialized) {
            tts?.shutdown()
            tts = null
        }
    }
}
