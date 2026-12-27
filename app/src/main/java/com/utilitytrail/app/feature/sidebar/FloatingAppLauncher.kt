package com.utilitytrail.app.feature.sidebar

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Opens apps in the system's own floating windows.
 *
 * Android has no public API for this, but it accepts the window mode as a launch option from any app. The system draws
 * the window, including its minimize and close buttons.
 */
class FloatingAppLauncher
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val windowMode: Int? =
            when {
                hasNothingPopUpView() -> NOTHING_POP_UP_VIEW
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT) -> FREEFORM
                else -> null
            }

        /** When false, apps open full screen instead. */
        val isSupported: Boolean = windowMode != null

        fun launch(packageName: String) {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (windowMode == NOTHING_POP_UP_VIEW) {
                // Nothing OS shows an empty window when it reopens an app that is already running, so start it fresh.
                // The bubble left behind by the minimize button reopens the app where the user was.
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            val options = ActivityOptions.makeBasic().toBundle()
            windowMode?.let { options?.putInt(KEY_WINDOWING_MODE, it) }
            try {
                context.startActivity(intent, options)
            } catch (error: ActivityNotFoundException) {
                Log.w(TAG, "Could not open $packageName", error)
            } catch (error: SecurityException) {
                Log.w(TAG, "Not allowed to open $packageName", error)
            }
        }

        /** Nothing OS ships this resource only in versions that have pop-up view. */
        @SuppressLint("DiscouragedApi") // It is a vendor resource, so there is no R constant for it.
        private fun hasNothingPopUpView(): Boolean =
            Resources.getSystem().getIdentifier("zzz_popupview_decor_caption_height_port", "dimen", "android") != 0

        private companion object {
            const val TAG = "FloatingAppLauncher"
            const val KEY_WINDOWING_MODE = "android.activity.windowingMode"
            const val FREEFORM = 5
            const val NOTHING_POP_UP_VIEW = 102
        }
    }
