package org.microg.vending.billing

import android.content.ContentResolver
import android.net.Uri
import android.os.Binder

// TODO: Move
object GServices {
    private val CONTENT_URI: Uri = Uri.parse("content://com.google.android.gsf.gservices")

    fun getString(resolver: ContentResolver, key: String, defaultValue: String?): String? {
        var result = defaultValue
        val identity = Binder.clearCallingIdentity()
        val cursor = try {
            resolver.query(CONTENT_URI, null, null, arrayOf(key), null)
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
        cursor?.use {
            if (cursor.moveToNext()) {
                result = cursor.getString(1)
            }
        }
        return result
    }
}