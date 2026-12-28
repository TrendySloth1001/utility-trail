package com.utilitytrail.app.feature.sidebar.key

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.utilitytrail.app.core.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.muntashirakon.adb.AdbPairingRequiredException
import io.github.muntashirakon.adb.android.AdbMdns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs commands through the phone's own wireless debugging. While pairing, it also lets this app switch wireless
 * debugging, so later it can turn it on for a moment and off again by itself.
 */
@Singleton
class WirelessAccess
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        @param:ApplicationScope private val scope: CoroutineScope,
    ) : OwnAccess {
        private val store = context.getSharedPreferences("own_access", Context.MODE_PRIVATE)
        private val lock = Mutex()
        private var pairing: Job? = null
        private var code: CompletableDeferred<String>? = null

        override val isSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

        // Only pairing grants that permission, so having it means the pairing worked, even if a later step didn't.
        private val mutablePaired = MutableStateFlow(store.getBoolean(PAIRED, true) && canSwitchDebugging())
        override val isPaired: StateFlow<Boolean> = mutablePaired.asStateFlow()

        private val mutableStep = MutableStateFlow(PairingStep.Idle)
        override val step: StateFlow<PairingStep> = mutableStep.asStateFlow()

        override fun pairAndRun(commands: List<SpaceCommand>) {
            if (pairing?.isActive == true) return
            val wasOn = isDebuggingOn()
            mutableStep.value = PairingStep.WaitingForDialog
            PairingService.start(context)
            pairing =
                scope.launch {
                    mutableStep.value =
                        try {
                            withTimeout(PAIRING_MILLIS) {
                                pair()
                                execute(listOf(grantCommand()))
                                setPaired(canSwitchDebugging())
                                execute(commands.map { it.arguments })
                            }
                            if (!wasOn) switchDebugging(false)
                            PairingStep.Done
                        } catch (_: TimeoutCancellationException) {
                            PairingStep.Failed
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: WrongCodeException) {
                            Log.w(TAG, "Pairing was refused", error)
                            PairingStep.WrongCode
                        } catch (
                            @Suppress("TooGenericExceptionCaught") error: Exception,
                        ) {
                            Log.w(TAG, "Pairing failed", error)
                            PairingStep.Failed
                        }
                }
        }

        fun enterCode(entered: String) {
            code?.complete(entered)
        }

        override fun cancel() {
            pairing?.cancel()
            mutableStep.value = PairingStep.Idle
        }

        private suspend fun pair() {
            val entered = CompletableDeferred<String>().also { code = it }
            // The port only exists while the dialog with the code is open.
            ports(AdbMdns.SERVICE_TYPE_TLS_PAIRING).first()
            mutableStep.value = PairingStep.WaitingForCode
            val digits = entered.await()
            mutableStep.value = PairingStep.Working
            // The dialog may have been opened again since.
            val port = ports(AdbMdns.SERVICE_TYPE_TLS_PAIRING).first()
            withContext(Dispatchers.IO) {
                val isAccepted =
                    try {
                        PhoneAdb().pairWith(port, digits)
                    } catch (
                        @Suppress("TooGenericExceptionCaught") error: Exception,
                    ) {
                        throw WrongCodeException(error)
                    }
                if (!isAccepted) throw WrongCodeException(null)
            }
        }

        override suspend fun run(commands: List<SpaceCommand>): Boolean {
            val wasOn = isDebuggingOn()
            return try {
                if (!wasOn) switchDebugging(true)
                withTimeout(CONNECT_MILLIS) { execute(commands.map { it.arguments }) }
                true
            } catch (_: AdbPairingRequiredException) {
                setPaired(false)
                false
            } catch (_: TimeoutCancellationException) {
                false
            } catch (error: CancellationException) {
                throw error
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                Log.w(TAG, "Couldn't use wireless debugging", error)
                false
            } finally {
                if (!wasOn) switchDebugging(false)
            }
        }

        override suspend fun forget() {
            setPaired(false)
            withContext(Dispatchers.IO) { PhoneAdb.deleteKey() }
        }

        private suspend fun execute(commands: List<List<String>>) =
            lock.withLock {
                val port = ports(AdbMdns.SERVICE_TYPE_TLS_CONNECT).first()
                // Can be interrupted, so the time limit also ends a wait inside the library.
                runInterruptible(Dispatchers.IO) {
                    PhoneAdb().use { adb ->
                        check(adb.connectTo(port)) { "No connection" }
                        commands.forEach(adb::shell)
                    }
                }
            }

        /** The phone announces its own ports on the network. The library leaves out other devices. */
        private fun ports(type: String): Flow<Int> =
            callbackFlow {
                val search = AdbMdns(context, type) { _, port -> if (port > 0) trySend(port) }
                search.start()
                awaitClose { search.stop() }
            }

        private fun grantCommand() =
            listOf("pm", "grant", context.packageName, Manifest.permission.WRITE_SECURE_SETTINGS)

        private fun canSwitchDebugging(): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) ==
                PackageManager.PERMISSION_GRANTED

        private fun isDebuggingOn() = Settings.Global.getInt(context.contentResolver, DEBUGGING, 0) == 1

        private fun switchDebugging(on: Boolean) {
            if (canSwitchDebugging()) Settings.Global.putInt(context.contentResolver, DEBUGGING, if (on) 1 else 0)
        }

        private fun setPaired(paired: Boolean) {
            store.edit { putBoolean(PAIRED, paired) }
            mutablePaired.value = paired
        }

        private class WrongCodeException(
            cause: Exception?,
        ) : Exception(cause)

        private companion object {
            const val TAG = "WirelessAccess"
            const val PAIRED = "paired"
            const val DEBUGGING = "adb_wifi_enabled"

            /** Less than the three minutes Android gives a short service. */
            const val PAIRING_MILLIS = 165_000L
            const val CONNECT_MILLIS = 25_000L
        }
    }
