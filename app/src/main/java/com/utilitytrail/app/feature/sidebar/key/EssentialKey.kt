package com.utilitytrail.app.feature.sidebar.key

import android.os.Handler
import android.os.Looper
import com.utilitytrail.app.core.model.KeyAction
import com.utilitytrail.app.core.model.KeyGesture
import com.utilitytrail.app.core.model.KeyMap
import com.utilitytrail.app.core.model.KeyTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Carries out what the key is set to do. */
interface KeyTarget {
    /** What the key does right now. */
    val keyMap: KeyMap

    fun run(task: KeyTask)
}

/** A recognized press. [number] tells two of the same kind apart. */
data class HeardGesture(
    val gesture: KeyGesture,
    val number: Int,
)

/**
 * Connects the accessibility service that hears the key with the sidebar, and tells the ways to press it apart. It only
 * waits for a second press if one would do something. Main thread only.
 */
@Singleton
class EssentialKey
    @Inject
    constructor() {
        private val handler = Handler(Looper.getMainLooper())
        private val holdReached = Runnable { finish(KeyGesture.Hold) }
        private val pressesOver = Runnable { finish(PressGestures[presses - 1]) }

        /** What the key did when this series of presses began. Null between series. */
        private var map: KeyMap? = null
        private var presses = 0

        /** The key is still down, but what it means was decided. */
        private var isDecided = false

        /** The first press was already carried out, because undoing it isn't needed if more follow. */
        private var isPressDone = false

        private val mutableConnected = MutableStateFlow(false)

        /** Whether the user turned the accessibility service on. */
        val isConnected: StateFlow<Boolean> = mutableConnected.asStateFlow()

        private val mutableHeard = MutableStateFlow<HeardGesture?>(null)

        /** The latest press, so the settings can show that it works. */
        val heard: StateFlow<HeardGesture?> = mutableHeard.asStateFlow()

        /** Null while the sidebar isn't there, so the key keeps its usual job. */
        var target: KeyTarget? = null
            set(value) {
                field = value
                if (value == null) reset()
            }

        /** Things only an accessibility service may do. Null while it is off. */
        var system: ((KeyAction) -> Unit)? = null

        fun setConnected(connected: Boolean) {
            mutableConnected.value = connected
            reset()
        }

        /** Returns whether to keep the press from the system. */
        fun onKey(
            isDown: Boolean,
            isRepeat: Boolean,
        ): Boolean {
            val current = map ?: target?.keyMap ?: return false
            if (KeyGesture.entries.none(current::isUsed)) return false
            map = current
            when {
                isDown && !isRepeat -> onDown(current)
                !isDown -> onUp(current)
            }
            return true
        }

        private fun onDown(map: KeyMap) {
            handler.removeCallbacks(pressesOver)
            isDecided = false
            presses++
            when {
                presses == 1 && map.isUsed(KeyGesture.Hold) -> {
                    handler.postDelayed(holdReached, HOLD_MILLIS)
                }

                // Nothing else it could become, so don't wait for the finger to lift.
                presses >= map.mostPresses -> {
                    isDecided = true
                    report(PressGestures[presses - 1])
                }
            }
        }

        private fun onUp(map: KeyMap) {
            handler.removeCallbacks(holdReached)
            when {
                presses == 0 || isDecided -> {
                    reset()
                }

                presses >= map.mostPresses -> {
                    finish(PressGestures[presses - 1])
                }

                else -> {
                    if (presses == 1 && map.pressCanRunEarly) {
                        isPressDone = true
                        report(KeyGesture.Press)
                    }
                    handler.postDelayed(pressesOver, NEXT_PRESS_MILLIS)
                }
            }
        }

        private fun finish(gesture: KeyGesture) {
            isDecided = true
            if (gesture != KeyGesture.Press || !isPressDone) report(gesture)
            // While it is held down, letting go ends the series.
            if (gesture != KeyGesture.Hold) reset()
        }

        private fun report(gesture: KeyGesture) {
            mutableHeard.value = HeardGesture(gesture, number = (mutableHeard.value?.number ?: 0) + 1)
            val task = map?.get(gesture) ?: return
            if (task.action != KeyAction.None) target?.run(task)
        }

        private fun reset() {
            handler.removeCallbacks(holdReached)
            handler.removeCallbacks(pressesOver)
            map = null
            presses = 0
            isDecided = false
            isPressDone = false
        }

        /** After this many presses there is nothing left to wait for. */
        private val KeyMap.mostPresses: Int
            get() = PressGestures.indexOfLast(::isUsed).coerceAtLeast(0) + 1

        /** Moving on to another app doesn't matter if the next press closes the sidebar anyway. */
        private val KeyMap.pressCanRunEarly: Boolean
            get() =
                this[KeyGesture.Press].action in Moves &&
                    listOf(KeyGesture.PressTwice, KeyGesture.PressThrice).all { this[it].action in Endings }

        companion object {
            /** What the kernel calls the key. Android has no name for it. */
            const val SCAN_CODE = 250
            const val HOLD_MILLIS = 400L
            const val NEXT_PRESS_MILLIS = 260L
            private val PressGestures = listOf(KeyGesture.Press, KeyGesture.PressTwice, KeyGesture.PressThrice)
            private val Moves = setOf(KeyAction.NextApp, KeyAction.PreviousApp)
            private val Endings = setOf(KeyAction.None, KeyAction.CloseSidebar)
        }
    }
