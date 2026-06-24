package com.iphonecaller.app.util

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

object ContactsUtil {

    data class ContactInfo(
        val name: String,
        val photoUri: Uri?,
        val isStarred: Boolean
    )

    fun lookupByNumber(context: Context, phoneNumber: String): ContactInfo? {
        if (phoneNumber.isBlank()) return null
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_URI,
                ContactsContract.PhoneLookup.STARRED
            ),
            null, null, null
        ) ?: return null

        return cursor.use {
            if (it.moveToFirst()) {
                val name = it.getString(0) ?: return null
                val photoUri = it.getString(1)?.let { u -> Uri.parse(u) }
                val starred = it.getInt(2) == 1
                ContactInfo(name, photoUri, starred)
            } else null
        }
    }

    fun isKnownContact(context: Context, phoneNumber: String): Boolean =
        lookupByNumber(context, phoneNumber) != null
}
