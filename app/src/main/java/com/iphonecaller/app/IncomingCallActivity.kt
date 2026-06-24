package com.iphonecaller.app

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.iphonecaller.app.databinding.ActivityIncomingCallBinding
import com.iphonecaller.app.manager.ProximityManager
import com.iphonecaller.app.service.CallerInCallService

class IncomingCallActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIncomingCallBinding
    private lateinit var proximityManager: ProximityManager
    private val handler = Handler(Looper.getMainLooper())

    // Double-press detection for power button decline
    private var lastPowerPressTime = 0L
    private var isSilenced = false

    // Slide-to-answer tracking
    private var slideStartX = 0f
    private var slideStartY = 0f

    private var callerName = ""
    private var callerNumber = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on and show on lock screen
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )

        binding = ActivityIncomingCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        callerName = intent.getStringExtra(EXTRA_CALLER_NAME) ?: ""
        callerNumber = intent.getStringExtra(EXTRA_CALLER_NUMBER) ?: ""
        val photoUri = intent.getStringExtra(EXTRA_CALLER_PHOTO)
        val isStarred = intent.getBooleanExtra(EXTRA_IS_STARRED, false)

        setupUI(callerName, callerNumber, photoUri, isStarred)

        proximityManager = ProximityManager(this)
        proximityManager.onProximityChanged = { isCovered ->
            if (isCovered) showSlideMode() else showButtonMode()
        }
        proximityManager.start()

        val keyguardManager = getSystemService(KeyguardManager::class.java)
        val powerManager = getSystemService(PowerManager::class.java)
        if (!powerManager.isInteractive || keyguardManager.isKeyguardLocked) {
            showSlideMode()
        } else {
            showButtonMode()
        }

        // Handle direct intents from notification actions
        when (intent.action) {
            ACTION_ANSWER -> answerCall()
            ACTION_DECLINE -> declineCall()
        }
    }

    private fun setupUI(name: String, number: String, photoUri: String?, isStarred: Boolean) {
        binding.tvCallerName.text = name.ifBlank { "Unknown" }
        binding.tvCallerNumber.text = number

        if (!photoUri.isNullOrBlank()) {
            binding.ivCallerPhoto.setImageURI(Uri.parse(photoUri))
        }

        binding.ivStarred.visibility = if (isStarred) View.VISIBLE else View.GONE

        // Button mode — tap answer
        binding.btnAnswer.setOnClickListener { answerCall() }

        // Button mode — tap decline
        binding.btnDecline.setOnClickListener { declineCall() }

        // Decline options
        binding.btnDeclineMessage.setOnClickListener { showDeclineOptions() }
        binding.btnRemindMe.setOnClickListener { scheduleReminder() }

        // Quick reply messages
        binding.btnReply1.setOnClickListener { declineWithMessage("I'll call you back") }
        binding.btnReply2.setOnClickListener { declineWithMessage("On my way") }
        binding.btnReply3.setOnClickListener { declineWithMessage("Can't talk right now") }
        binding.btnReply4.setOnClickListener { declineWithMessage("What's up?") }

        setupSlideToAnswer()
    }

    private fun setupSlideToAnswer() {
        binding.slideTrack.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    slideStartX = event.x
                    slideStartY = event.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - slideStartX
                    val trackWidth = view.width.toFloat()
                    val progress = (dx / trackWidth).coerceIn(0f, 1f)
                    binding.slideThumb.translationX = dx.coerceIn(0f, trackWidth - binding.slideThumb.width)
                    binding.slideThumb.alpha = 1f - progress * 0.3f

                    if (progress > 0.70f) {
                        answerCall()
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    // Spring back
                    binding.slideThumb.animate().translationX(0f).alpha(1f).setDuration(200).start()
                    true
                }
                else -> false
            }
        }

        // Slide left to decline (from right anchor)
        binding.slideDeclineThumb.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    slideStartX = event.x
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - slideStartX
                    val trackWidth = binding.slideTrack.width.toFloat()
                    val progress = (-dx / trackWidth).coerceIn(0f, 1f)
                    binding.slideDeclineThumb.translationX = dx.coerceIn(-trackWidth + view.width, 0f)
                    if (progress > 0.70f) declineCall()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    binding.slideDeclineThumb.animate().translationX(0f).alpha(1f).setDuration(200).start()
                    true
                }
                else -> false
            }
        }
    }

    private fun showSlideMode() {
        binding.layoutButtonMode.visibility = View.GONE
        binding.layoutSlideMode.visibility = View.VISIBLE
    }

    private fun showButtonMode() {
        binding.layoutSlideMode.visibility = View.GONE
        binding.layoutButtonMode.visibility = View.VISIBLE
    }

    private fun showDeclineOptions() {
        val isVisible = binding.layoutDeclineOptions.visibility == View.VISIBLE
        binding.layoutDeclineOptions.visibility = if (isVisible) View.GONE else View.VISIBLE
    }

    private fun answerCall() {
        sendBroadcastToService { it.answerActiveCall() }
        startInCallActivity()
        finish()
    }

    private fun declineCall() {
        sendBroadcastToService { it.declineActiveCall() }
        finish()
    }

    private fun declineWithMessage(message: String) {
        sendBroadcastToService { it.declineWithMessage(message) }
        finish()
    }

    private fun scheduleReminder() {
        val alarmManager = getSystemService(AlarmManager::class.java)
        val reminderIntent = Intent(this, MainActivity::class.java).apply {
            putExtra("reminder_caller", callerName)
            putExtra("reminder_number", callerNumber)
        }
        val pi = PendingIntent.getActivity(
            this, callerNumber.hashCode(), reminderIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + 3600_000L // 1 hour
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        declineCall()
    }

    private fun startInCallActivity() {
        startActivity(Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(InCallActivity.EXTRA_CALLER_NAME, callerName)
            putExtra(InCallActivity.EXTRA_CALLER_NUMBER, callerNumber)
        })
    }

    private fun sendBroadcastToService(action: (CallerInCallService) -> Unit) {
        // CallerInCallService is bound by the system; we use a local broadcast approach.
        // In a real app, bind to the service and call the method directly.
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_POWER) {
            val now = System.currentTimeMillis()
            if (!isSilenced) {
                // First press: silence the ringer
                silenceRingtone()
                isSilenced = true
                lastPowerPressTime = now
            } else if (now - lastPowerPressTime < DOUBLE_PRESS_WINDOW_MS) {
                // Second press within window: decline the call
                declineCall()
            } else {
                lastPowerPressTime = now
            }
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            // Volume key: silence ringtone
            silenceRingtone()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun silenceRingtone() {
        val audioManager = getSystemService(AudioManager::class.java)
        audioManager.setStreamVolume(AudioManager.STREAM_RING, 0, 0)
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
        handler.removeCallbacksAndMessages(null)
    }

    companion object {
        const val EXTRA_CALLER_NAME = "caller_name"
        const val EXTRA_CALLER_NUMBER = "caller_number"
        const val EXTRA_CALLER_PHOTO = "caller_photo"
        const val EXTRA_IS_STARRED = "is_starred"
        const val ACTION_ANSWER = "com.iphonecaller.app.ACTION_ANSWER"
        const val ACTION_DECLINE = "com.iphonecaller.app.ACTION_DECLINE"
        private const val DOUBLE_PRESS_WINDOW_MS = 500L
    }
}
