package com.iphonecaller.app.manager

import android.animation.ValueAnimator
import android.content.Context
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.view.animation.LinearInterpolator

class RingtoneFadeManager(private val context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var ringtone: Ringtone? = null
    private var fadeAnimator: ValueAnimator? = null
    private val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)

    fun startRingtoneWithFade(ringtoneUri: Uri? = null, fadeDurationMs: Long = 3000L) {
        val uri = ringtoneUri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ringtone = RingtoneManager.getRingtone(context, uri)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ringtone?.volume = 0f
            ringtone?.play()
            animateVolumeTo1(fadeDurationMs)
        } else {
            val savedVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
            audioManager.setStreamVolume(AudioManager.STREAM_RING, 0, 0)
            ringtone?.play()
            animateStreamVolume(savedVolume, fadeDurationMs)
        }
    }

    fun stopRingtone() {
        fadeAnimator?.cancel()
        fadeAnimator = null
        ringtone?.stop()
        ringtone = null
    }

    fun silenceRingtone() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ringtone?.volume = 0f
        } else {
            audioManager.setStreamVolume(AudioManager.STREAM_RING, 0, 0)
        }
    }

    private fun animateVolumeTo1(duration: Long) {
        fadeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone?.volume = animator.animatedValue as Float
                }
            }
            start()
        }
    }

    private fun animateStreamVolume(targetVolume: Int, duration: Long) {
        fadeAnimator = ValueAnimator.ofInt(0, targetVolume).apply {
            this.duration = duration
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                audioManager.setStreamVolume(
                    AudioManager.STREAM_RING,
                    animator.animatedValue as Int,
                    0
                )
            }
            start()
        }
    }
}
