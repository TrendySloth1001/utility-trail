package com.utilitytrail.app.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** Where a browser finds the newest version. */
const val LATEST_RELEASE_URL = "https://github.com/TrendySloth1001/utility-trail/releases/latest"

/** The app shows no web pages itself, so links open in the browser. */
fun Context.openInBrowser(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // No browser on this device.
    }
}
