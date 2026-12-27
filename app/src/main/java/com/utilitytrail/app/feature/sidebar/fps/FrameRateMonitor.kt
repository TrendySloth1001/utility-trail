package com.utilitytrail.app.feature.sidebar.fps

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.os.RemoteException
import com.utilitytrail.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import rikka.shizuku.Shizuku
import javax.inject.Inject

/** Reads the frame rate in whichever way the user set up. Without one, every reading is null and nothing else changes. */
class FrameRateMonitor
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val access: FrameRateAccess,
        private val direct: DirectFrameRate,
    ) {
        fun connect(): Connection = Connection()

        /** Starts the Shizuku reader only when it is needed, and ends it on [close]. */
        inner class Connection :
            ServiceConnection,
            AutoCloseable {
            private val service =
                Shizuku
                    .UserServiceArgs(ComponentName(context.packageName, FrameRateService::class.java.name))
                    .tag("fps")
                    .processNameSuffix("fps")
                    .version(BuildConfig.VERSION_CODE)
                    .debuggable(BuildConfig.DEBUG)
                    .daemon(false)

            @Volatile private var reader: IFrameRateService? = null

            @Volatile private var bound = false

            /** Null while unavailable. Blocks for a moment, so don't call this on the main thread. */
            suspend fun read(): Float? =
                when (access.setup.value.source) {
                    FrameRateSource.Direct -> {
                        direct.read()
                    }

                    FrameRateSource.Shizuku -> {
                        readThroughShizuku()
                    }

                    null -> {
                        reader = null
                        bound = false
                        null
                    }
                }

            private fun readThroughShizuku(): Float? =
                try {
                    if (!bound) {
                        bound = true
                        Shizuku.bindUserService(service, this)
                    }
                    reader?.readFrameRate()?.takeIf { it >= 0 }
                } catch (_: RemoteException) {
                    null
                } catch (_: RuntimeException) {
                    null // Shizuku stopped, or the reader failed. The other stats go on without it.
                }

            override fun onServiceConnected(
                name: ComponentName?,
                binder: IBinder?,
            ) {
                reader = IFrameRateService.Stub.asInterface(binder)
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                reader = null
                bound = false
            }

            override fun close() {
                if (!bound) return
                try {
                    Shizuku.unbindUserService(service, this, true)
                } catch (_: RuntimeException) {
                    // Shizuku already stopped, and the reader with it.
                }
            }
        }
    }
