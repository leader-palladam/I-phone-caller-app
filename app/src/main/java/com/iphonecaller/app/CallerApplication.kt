package com.iphonecaller.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class CallerApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_INCOMING_CALL,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_MAX
            ).apply {
                description = "Notifications for incoming phone calls"
                setBypassDnd(true)
                setShowBadge(false)
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_IN_CALL,
                "Active Call",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Ongoing call status"
                setShowBadge(false)
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MISSED_CALL,
                "Missed Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Missed call notifications"
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SPAM,
                "Spam Alerts",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Blocked and screened call notifications"
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDER,
                "Call Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Remind me to call back"
            }
        )
    }

    companion object {
        const val CHANNEL_INCOMING_CALL = "incoming_call"
        const val CHANNEL_IN_CALL = "in_call"
        const val CHANNEL_MISSED_CALL = "missed_call"
        const val CHANNEL_SPAM = "spam_call"
        const val CHANNEL_REMINDER = "call_reminder"
    }
}
