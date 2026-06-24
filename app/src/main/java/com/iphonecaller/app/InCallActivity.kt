package com.iphonecaller.app

import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.iphonecaller.app.databinding.ActivityInCallBinding
import com.iphonecaller.app.manager.AudioRouteManager
import com.iphonecaller.app.manager.CallRecordingManager
import com.iphonecaller.app.manager.ProximityManager

class InCallActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInCallBinding
    private lateinit var audioRouteManager: AudioRouteManager
    private lateinit var recordingManager: CallRecordingManager
    private lateinit var proximityManager: ProximityManager

    private var isMuted = false
    private var isSpeaker = false
    private var isOnHold = false
    private var isRecording = false
    private var isKeypadVisible = false
    private var callStartTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        binding = ActivityInCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        audioRouteManager = AudioRouteManager(this)
        recordingManager = CallRecordingManager(this)
        proximityManager = ProximityManager(this)

        val callerName = intent.getStringExtra(EXTRA_CALLER_NAME) ?: ""
        val callerNumber = intent.getStringExtra(EXTRA_CALLER_NUMBER) ?: ""

        binding.tvCallerName.text = callerName.ifBlank { callerNumber }
        binding.tvCallerNumber.text = callerNumber

        callStartTime = SystemClock.elapsedRealtime()
        binding.chronometer.base = callStartTime
        binding.chronometer.start()

        setupButtons()
        setupDtmfKeypad()
        updateAudioRouteButton()

        // Proximity: screen off when held to ear
        proximityManager.onProximityChanged = { isCovered ->
            if (isCovered) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        proximityManager.start()
    }

    private fun setupButtons() {
        binding.btnMute.setOnClickListener {
            isMuted = !isMuted
            audioRouteManager.setMicMuted(isMuted)
            binding.btnMute.isSelected = isMuted
            binding.btnMute.contentDescription = if (isMuted) "Unmute" else "Mute"
        }

        binding.btnSpeaker.setOnClickListener {
            isSpeaker = !isSpeaker
            audioRouteManager.setSpeakerOn(isSpeaker)
            binding.btnSpeaker.isSelected = isSpeaker
        }

        binding.btnBluetooth.setOnClickListener {
            if (audioRouteManager.isBluetoothHeadsetConnected()) {
                val isScOn = audioRouteManager.getCurrentRoute() == AudioRouteManager.AudioRoute.BLUETOOTH
                if (isScOn) {
                    audioRouteManager.stopBluetoothSco()
                    binding.btnBluetooth.isSelected = false
                } else {
                    audioRouteManager.startBluetoothSco()
                    binding.btnBluetooth.isSelected = true
                }
            }
        }

        binding.btnHold.setOnClickListener {
            isOnHold = !isOnHold
            binding.btnHold.isSelected = isOnHold
            binding.tvCallStatus.text = if (isOnHold) "On Hold" else "Active"
        }

        binding.btnKeypad.setOnClickListener {
            isKeypadVisible = !isKeypadVisible
            binding.layoutKeypad.visibility = if (isKeypadVisible) View.VISIBLE else View.GONE
        }

        binding.btnRecord.setOnClickListener {
            isRecording = if (isRecording) {
                recordingManager.stopRecording()
                binding.btnRecord.isSelected = false
                false
            } else {
                recordingManager.startRecording()
                binding.btnRecord.isSelected = true
                true
            }
        }

        binding.btnEndCall.setOnClickListener {
            endCall()
        }

        binding.btnAddCall.setOnClickListener {
            startActivity(android.content.Intent(this, MainActivity::class.java).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("mode", "add_call")
            })
        }

        binding.btnBluetooth.visibility =
            if (audioRouteManager.isBluetoothHeadsetConnected()) View.VISIBLE else View.GONE
    }

    private fun setupDtmfKeypad() {
        val dtmfKeys = mapOf(
            binding.key0 to '0', binding.key1 to '1', binding.key2 to '2',
            binding.key3 to '3', binding.key4 to '4', binding.key5 to '5',
            binding.key6 to '6', binding.key7 to '7', binding.key8 to '8',
            binding.key9 to '9', binding.keyStar to '*', binding.keyHash to '#'
        )
        dtmfKeys.forEach { (button, digit) ->
            button.setOnClickListener {
                binding.tvDtmfInput.append(digit)
                // Actual DTMF tone playback happens via TelecomManager/Call.playDtmfTone()
            }
        }
    }

    private fun updateAudioRouteButton() {
        val isConnected = audioRouteManager.isBluetoothHeadsetConnected()
        binding.btnBluetooth.visibility = if (isConnected) View.VISIBLE else View.GONE
    }

    private fun endCall() {
        recordingManager.stopRecording()
        binding.chronometer.stop()
        finish()
    }

    override fun onResume() {
        super.onResume()
        proximityManager.start()
    }

    override fun onPause() {
        super.onPause()
        proximityManager.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        proximityManager.stop()
        recordingManager.stopRecording()
    }

    companion object {
        const val EXTRA_CALLER_NAME = "caller_name"
        const val EXTRA_CALLER_NUMBER = "caller_number"
    }
}
