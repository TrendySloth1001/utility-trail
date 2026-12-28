package com.utilitytrail.app.feature.sidebar.key

import kotlinx.coroutines.flow.StateFlow

enum class PairingStep {
    Idle,

    /** Waits for the user to open the pairing dialog in the phone's settings. */
    WaitingForDialog,

    /** The dialog is open, and the notification asks for its code. */
    WaitingForCode,
    Working,
    Done,
    WrongCode,
    Failed,
    ;

    val isActive: Boolean get() = this == WaitingForDialog || this == WaitingForCode || this == Working
}

/** ADB-level access the app gets from the phone itself, by pairing with its wireless debugging once. */
interface OwnAccess {
    val isSupported: Boolean

    /** Whether commands can run without pairing first. Android forgets a pairing that isn't used for a week. */
    val isPaired: StateFlow<Boolean>
    val step: StateFlow<PairingStep>

    /** Pairs, then runs [commands]. The user enters the code in a notification. */
    fun pairAndRun(commands: List<SpaceCommand>)

    fun cancel()

    /** Returns false if it couldn't connect. */
    suspend fun run(commands: List<SpaceCommand>): Boolean

    /** Gives the access up for good. */
    suspend fun forget()
}
