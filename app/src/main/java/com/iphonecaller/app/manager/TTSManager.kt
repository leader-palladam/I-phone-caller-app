package com.iphonecaller.app.manager

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class TTSManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val audioRouteManager = AudioRouteManager(context)
    private var isReady = false

    fun announceCallerName(
        callerName: String,
        onDone: (() -> Unit)? = null
    ) {
        val useBluetoothSco = audioRouteManager.isBluetoothHeadsetConnected()

        if (useBluetoothSco) {
            audioManager.startBluetoothSco()
        }

        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .build()
        audioManager.requestAudioFocus(focusRequest)

        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isReady = true
                tts?.language = Locale.getDefault()

                val params = Bundle()
                if (useBluetoothSco) {
                    params.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_VOICE_CALL)
                }

                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (useBluetoothSco) audioManager.stopBluetoothSco()
                        audioManager.abandonAudioFocusRequest(focusRequest)
                        onDone?.invoke()
                        shutdown()
                    }
                    override fun onError(utteranceId: String?) {
                        if (useBluetoothSco) audioManager.stopBluetoothSco()
                        audioManager.abandonAudioFocusRequest(focusRequest)
                        shutdown()
                    }
                })

                val announcement = "Call from $callerName"
                tts?.speak(announcement, TextToSpeech.QUEUE_FLUSH, params, UTTERANCE_ID)
            }
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }

    companion object {
        private const val UTTERANCE_ID = "caller_announce"
    }
}
