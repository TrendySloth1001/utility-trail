package com.utilitytrail.app.feature.sidebar

/**
 * Works out which apps are on screen from activity events.
 *
 * An app counts as visible from when it resumes until it stops. A game behind a floating window is paused but not
 * stopped, so it stays visible.
 */
class VisibleActivities {
    private val visible = mutableSetOf<Activity>()

    val packages: Set<String>
        get() = visible.mapTo(mutableSetOf()) { it.packageName }

    fun onResumed(activity: Activity) {
        visible += activity
    }

    fun onStopped(activity: Activity) {
        visible -= activity
    }

    data class Activity(
        val packageName: String,
        val className: String,
    )
}
