package com.iphonecaller.app.util

import android.content.Context
import android.content.SharedPreferences

class PrefsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var silenceUnknownCallers: Boolean
        get() = prefs.getBoolean(KEY_SILENCE_UNKNOWN, false)
        set(v) = prefs.edit().putBoolean(KEY_SILENCE_UNKNOWN, v).apply()

    var announceCaller: Boolean
        get() = prefs.getBoolean(KEY_ANNOUNCE_CALLER, true)
        set(v) = prefs.edit().putBoolean(KEY_ANNOUNCE_CALLER, v).apply()

    var announceOnBluetooth: Boolean
        get() = prefs.getBoolean(KEY_ANNOUNCE_BT, true)
        set(v) = prefs.edit().putBoolean(KEY_ANNOUNCE_BT, v).apply()

    var announceOnWiredHeadset: Boolean
        get() = prefs.getBoolean(KEY_ANNOUNCE_WIRED, true)
        set(v) = prefs.edit().putBoolean(KEY_ANNOUNCE_WIRED, v).apply()

    var ringtoneFadeIn: Boolean
        get() = prefs.getBoolean(KEY_FADE_IN, true)
        set(v) = prefs.edit().putBoolean(KEY_FADE_IN, v).apply()

    var callRecording: Boolean
        get() = prefs.getBoolean(KEY_CALL_RECORDING, false)
        set(v) = prefs.edit().putBoolean(KEY_CALL_RECORDING, v).apply()

    var autoRecordUnknown: Boolean
        get() = prefs.getBoolean(KEY_AUTO_RECORD_UNKNOWN, false)
        set(v) = prefs.edit().putBoolean(KEY_AUTO_RECORD_UNKNOWN, v).apply()

    var spamDetection: Boolean
        get() = prefs.getBoolean(KEY_SPAM_DETECTION, true)
        set(v) = prefs.edit().putBoolean(KEY_SPAM_DETECTION, v).apply()

    var flashOnCall: Boolean
        get() = prefs.getBoolean(KEY_FLASH_ON_CALL, false)
        set(v) = prefs.edit().putBoolean(KEY_FLASH_ON_CALL, v).apply()

    var defaultSim: Int
        get() = prefs.getInt(KEY_DEFAULT_SIM, -1)
        set(v) = prefs.edit().putInt(KEY_DEFAULT_SIM, v).apply()

    var vibrateDuringCall: Boolean
        get() = prefs.getBoolean(KEY_VIBRATE_CALL, true)
        set(v) = prefs.edit().putBoolean(KEY_VIBRATE_CALL, v).apply()

    companion object {
        private const val PREFS_NAME = "caller_prefs"
        private const val KEY_SILENCE_UNKNOWN = "silence_unknown"
        private const val KEY_ANNOUNCE_CALLER = "announce_caller"
        private const val KEY_ANNOUNCE_BT = "announce_bt"
        private const val KEY_ANNOUNCE_WIRED = "announce_wired"
        private const val KEY_FADE_IN = "fade_in"
        private const val KEY_CALL_RECORDING = "call_recording"
        private const val KEY_AUTO_RECORD_UNKNOWN = "auto_record_unknown"
        private const val KEY_SPAM_DETECTION = "spam_detection"
        private const val KEY_FLASH_ON_CALL = "flash_on_call"
        private const val KEY_DEFAULT_SIM = "default_sim"
        private const val KEY_VIBRATE_CALL = "vibrate_call"
    }
}
