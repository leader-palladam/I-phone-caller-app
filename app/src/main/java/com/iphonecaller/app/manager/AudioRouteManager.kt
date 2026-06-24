package com.iphonecaller.app.manager

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager

class AudioRouteManager(private val context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var bluetoothHeadset: BluetoothHeadset? = null
    private val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()

    enum class AudioRoute { EARPIECE, SPEAKER, BLUETOOTH, WIRED_HEADSET }

    fun isBluetoothHeadsetConnected(): Boolean {
        val adapter = bluetoothAdapter ?: return false
        if (!adapter.isEnabled) return false
        return adapter.getProfileConnectionState(BluetoothProfile.HEADSET) ==
                BluetoothProfile.STATE_CONNECTED
    }

    fun isWiredHeadsetConnected(): Boolean {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return devices.any { device ->
            device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            device.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
    }

    fun isHeadsetConnected(): Boolean =
        isBluetoothHeadsetConnected() || isWiredHeadsetConnected()

    fun getCurrentRoute(): AudioRoute {
        if (isBluetoothHeadsetConnected() && audioManager.isBluetoothScoOn) return AudioRoute.BLUETOOTH
        if (isWiredHeadsetConnected()) return AudioRoute.WIRED_HEADSET
        if (audioManager.isSpeakerphoneOn) return AudioRoute.SPEAKER
        return AudioRoute.EARPIECE
    }

    fun setSpeakerOn(on: Boolean) {
        audioManager.isSpeakerphoneOn = on
    }

    fun startBluetoothSco() {
        audioManager.startBluetoothSco()
        audioManager.isBluetoothScoOn = true
    }

    fun stopBluetoothSco() {
        audioManager.stopBluetoothSco()
        audioManager.isBluetoothScoOn = false
    }

    fun requestAudioFocus(): Boolean {
        val result = audioManager.requestAudioFocus(
            android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
        )
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun abandonAudioFocus() {
        audioManager.abandonAudioFocusRequest(
            android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).build()
        )
    }

    fun setMicMuted(muted: Boolean) {
        audioManager.isMicrophoneMute = muted
    }

    fun isMicMuted(): Boolean = audioManager.isMicrophoneMute
}
