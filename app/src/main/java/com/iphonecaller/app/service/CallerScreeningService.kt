package com.iphonecaller.app.service

import android.telecom.Call
import android.telecom.CallScreeningService
import com.iphonecaller.app.util.ContactsUtil
import com.iphonecaller.app.util.PrefsManager

class CallerScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val prefs = PrefsManager(this)
        val phoneNumber = callDetails.handle?.schemeSpecificPart ?: ""

        val contactInfo = if (phoneNumber.isNotBlank()) {
            ContactsUtil.lookupByNumber(this, phoneNumber)
        } else null

        val isKnown = contactInfo != null
        val responseBuilder = CallResponse.Builder()

        when {
            prefs.silenceUnknownCallers && !isKnown -> {
                responseBuilder
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(false)
            }
            prefs.spamDetection && isLikelySpam(phoneNumber) -> {
                responseBuilder
                    .setDisallowCall(false)
                    .setSilenceCall(true)
                    .setSkipNotification(false)
            }
            else -> {
                responseBuilder.setDisallowCall(false)
            }
        }

        respondToCall(callDetails, responseBuilder.build())
    }

    private fun isLikelySpam(phoneNumber: String): Boolean {
        // Known spam number patterns (prefix-based heuristic)
        val spamPrefixes = listOf("1800", "1888", "1866", "1877", "1855")
        val normalized = phoneNumber.replace("[^0-9]".toRegex(), "")
        return spamPrefixes.any { normalized.startsWith(it) }
    }
}
