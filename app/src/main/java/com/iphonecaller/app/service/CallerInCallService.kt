package com.iphonecaller.app.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.InCallService
import androidx.core.app.NotificationCompat
import com.iphonecaller.app.CallerApplication
import com.iphonecaller.app.InCallActivity
import com.iphonecaller.app.IncomingCallActivity
import com.iphonecaller.app.R
import com.iphonecaller.app.manager.AudioRouteManager
import com.iphonecaller.app.manager.CallRecordingManager
import com.iphonecaller.app.manager.FlashlightManager
import com.iphonecaller.app.manager.RingtoneFadeManager
import com.iphonecaller.app.manager.TTSManager
import com.iphonecaller.app.util.ContactsUtil
import com.iphonecaller.app.util.PrefsManager

class CallerInCallService : InCallService() {

    private lateinit var prefs: PrefsManager
    private lateinit var ttsManager: TTSManager
    private lateinit var ringtoneFadeManager: RingtoneFadeManager
    private lateinit var audioRouteManager: AudioRouteManager
    private lateinit var recordingManager: CallRecordingManager
    private lateinit var flashlightManager: FlashlightManager

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            when (state) {
                Call.STATE_RINGING -> onCallRinging(call)
                Call.STATE_ACTIVE -> onCallActive(call)
                Call.STATE_DISCONNECTED -> onCallDisconnected(call)
                Call.STATE_HOLDING -> onCallHolding(call)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsManager(this)
        ttsManager = TTSManager(this)
        ringtoneFadeManager = RingtoneFadeManager(this)
        audioRouteManager = AudioRouteManager(this)
        recordingManager = CallRecordingManager(this)
        flashlightManager = FlashlightManager(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        call.registerCallback(callCallback)

        when (call.state) {
            Call.STATE_RINGING -> onCallRinging(call)
            Call.STATE_ACTIVE -> onCallActive(call)
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callCallback)
        ringtoneFadeManager.stopRingtone()
        ttsManager.shutdown()
        if (prefs.flashOnCall) flashlightManager.stopFlashing()
        if (recordingManager.isRecording) recordingManager.stopRecording()
    }

    private fun onCallRinging(call: Call) {
        val phoneNumber = call.details?.handle?.schemeSpecificPart ?: ""
        val contactInfo = if (phoneNumber.isNotBlank()) {
            ContactsUtil.lookupByNumber(this, phoneNumber)
        } else null

        val callerName = contactInfo?.name ?: phoneNumber.ifBlank { "Unknown" }

        // Launch full-screen incoming call UI
        val incomingIntent = Intent(this, IncomingCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(IncomingCallActivity.EXTRA_CALLER_NAME, callerName)
            putExtra(IncomingCallActivity.EXTRA_CALLER_NUMBER, phoneNumber)
            putExtra(IncomingCallActivity.EXTRA_CALLER_PHOTO, contactInfo?.photoUri?.toString())
            putExtra(IncomingCallActivity.EXTRA_IS_STARRED, contactInfo?.isStarred ?: false)
        }
        startActivity(incomingIntent)

        // Ringtone with fade-in
        if (prefs.ringtoneFadeIn) {
            ringtoneFadeManager.startRingtoneWithFade()
        }

        // Flashlight alert
        if (prefs.flashOnCall && flashlightManager.isSupported) {
            flashlightManager.startFlashing()
        }

        // TTS caller announcement if headset connected
        if (prefs.announceCaller) {
            val audioRoute = AudioRouteManager(this)
            val shouldAnnounce = (prefs.announceOnBluetooth && audioRoute.isBluetoothHeadsetConnected()) ||
                    (prefs.announceOnWiredHeadset && audioRoute.isWiredHeadsetConnected())
            if (shouldAnnounce) {
                ttsManager.announceCallerName(callerName)
            }
        }

        // Show foreground notification for incoming call
        startForeground(NOTIF_ID_INCOMING, buildIncomingCallNotification(callerName, phoneNumber))
    }

    private fun onCallActive(call: Call) {
        ringtoneFadeManager.stopRingtone()
        ttsManager.shutdown()
        if (prefs.flashOnCall) flashlightManager.stopFlashing()

        val phoneNumber = call.details?.handle?.schemeSpecificPart ?: ""
        val contactInfo = if (phoneNumber.isNotBlank()) {
            ContactsUtil.lookupByNumber(this, phoneNumber)
        } else null
        val callerName = contactInfo?.name ?: phoneNumber.ifBlank { "Unknown" }

        // Launch in-call UI
        val inCallIntent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(InCallActivity.EXTRA_CALLER_NAME, callerName)
            putExtra(InCallActivity.EXTRA_CALLER_NUMBER, phoneNumber)
        }
        startActivity(inCallIntent)

        // Auto record unknown callers
        if (prefs.callRecording || (prefs.autoRecordUnknown && contactInfo == null)) {
            recordingManager.startRecording()
        }

        startForeground(NOTIF_ID_ACTIVE, buildActiveCallNotification(callerName))
    }

    private fun onCallDisconnected(call: Call) {
        ringtoneFadeManager.stopRingtone()
        ttsManager.shutdown()
        if (prefs.flashOnCall) flashlightManager.stopFlashing()
        recordingManager.stopRecording()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun onCallHolding(call: Call) {
        // Notify UI to update hold state
    }

    fun answerActiveCall() {
        calls.firstOrNull { it.state == Call.STATE_RINGING }
            ?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY)
    }

    fun declineActiveCall() {
        calls.firstOrNull { it.state == Call.STATE_RINGING }?.reject(false, null)
    }

    fun declineWithMessage(message: String) {
        calls.firstOrNull { it.state == Call.STATE_RINGING }?.reject(true, message)
    }

    fun disconnectActiveCall() {
        calls.firstOrNull { it.state == Call.STATE_ACTIVE }?.disconnect()
    }

    fun holdCall(call: Call) = call.hold()
    fun unholdCall(call: Call) = call.unhold()
    fun mergeConference() = calls.firstOrNull { it.state == Call.STATE_ACTIVE }?.mergeConference()

    fun silenceRingtone() = ringtoneFadeManager.silenceRingtone()

    private fun buildIncomingCallNotification(name: String, number: String): Notification {
        val answerPi = PendingIntent.getActivity(
            this, 0,
            Intent(this, IncomingCallActivity::class.java).apply {
                action = IncomingCallActivity.ACTION_ANSWER
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val declinePi = PendingIntent.getActivity(
            this, 1,
            Intent(this, IncomingCallActivity::class.java).apply {
                action = IncomingCallActivity.ACTION_DECLINE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CallerApplication.CHANNEL_INCOMING_CALL)
            .setSmallIcon(R.drawable.ic_call_answer)
            .setContentTitle("Incoming call")
            .setContentText(name.ifBlank { number })
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(
                PendingIntent.getActivity(
                    this, 2,
                    Intent(this, IncomingCallActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                ), true
            )
            .addAction(R.drawable.ic_call_answer, "Answer", answerPi)
            .addAction(R.drawable.ic_call_decline, "Decline", declinePi)
            .build()
    }

    private fun buildActiveCallNotification(name: String): Notification {
        val openPi = PendingIntent.getActivity(
            this, 3,
            Intent(this, InCallActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CallerApplication.CHANNEL_IN_CALL)
            .setSmallIcon(R.drawable.ic_call_answer)
            .setContentTitle("Active call")
            .setContentText(name)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setContentIntent(openPi)
            .build()
    }

    companion object {
        private const val NOTIF_ID_INCOMING = 1001
        private const val NOTIF_ID_ACTIVE = 1002
    }
}
