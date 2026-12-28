package com.utilitytrail.app.feature.sidebar.key

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.utilitytrail.app.MainActivity
import com.utilitytrail.app.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Asks for the pairing code in a notification. The dialog with the code closes as soon as the user leaves the settings,
 * so it can't be typed into the app.
 */
@AndroidEntryPoint
class PairingService : Service() {
    @Inject lateinit var access: WirelessAccess

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var isFollowing = false
    private var isCodeInvalid = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        show(access.step.value)
        when (intent?.action) {
            ENTER_CODE -> {
                val code =
                    RemoteInput
                        .getResultsFromIntent(intent)
                        ?.getCharSequence(CODE)
                        ?.toString()
                        .orEmpty()
                        .filter(Char::isDigit)
                isCodeInvalid = code.length != CODE_LENGTH
                if (isCodeInvalid) show(access.step.value) else access.enterCode(code)
            }

            CANCEL -> {
                access.cancel()
            }
        }
        if (!isFollowing) {
            isFollowing = true
            scope.launch { access.step.collect(::follow) }
        }
        return START_NOT_STICKY
    }

    private fun follow(step: PairingStep) {
        when (step) {
            PairingStep.WaitingForDialog, PairingStep.WaitingForCode, PairingStep.Working -> {
                show(step)
            }

            PairingStep.Idle -> {
                stopSelf()
            }

            PairingStep.Done, PairingStep.WrongCode, PairingStep.Failed -> {
                stopSelf()
                showResult(step)
            }
        }
    }

    /** The user is still in the phone's settings, so tell them there. */
    private fun showResult(step: PairingStep) {
        val text =
            when (step) {
                PairingStep.Done -> R.string.pairing_done
                PairingStep.WrongCode -> R.string.pairing_wrong_code
                else -> R.string.space_failed
            }
        val open = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val notification =
            NotificationCompat
                .Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_key)
                .setContentTitle(getString(R.string.space_title))
                .setContentText(getString(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
                .build()
        getSystemService(NotificationManager::class.java).notify(RESULT, notification)
    }

    private fun show(step: PairingStep) {
        val text =
            when {
                step == PairingStep.WaitingForCode && isCodeInvalid -> R.string.pairing_code_invalid
                step == PairingStep.WaitingForCode -> R.string.pairing_code_ready
                step == PairingStep.Working -> R.string.pairing_working
                else -> R.string.pairing_open_dialog
            }
        val open = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val builder =
            NotificationCompat
                .Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_key)
                .setContentTitle(getString(R.string.space_stop_title))
                .setContentText(getString(text))
                .setStyle(NotificationCompat.BigTextStyle().bigText(getString(text)))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setOngoing(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
        if (step == PairingStep.WaitingForCode) builder.addAction(codeAction())
        if (step != PairingStep.Working) {
            builder.addAction(0, getString(R.string.pairing_cancel), toSelf(CANCEL, PendingIntent.FLAG_IMMUTABLE))
        }
        startInForeground(builder.build())
    }

    private fun codeAction(): NotificationCompat.Action {
        // Android writes the code into this intent, so it has to be changeable. It can only reach this service.
        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return NotificationCompat.Action
            .Builder(0, getString(R.string.pairing_enter_code), toSelf(ENTER_CODE, mutable))
            .addRemoteInput(RemoteInput.Builder(CODE).setLabel(getString(R.string.pairing_code)).build())
            .setAllowGeneratedReplies(false)
            .build()
    }

    private fun toSelf(
        action: String,
        flags: Int,
    ): PendingIntent =
        PendingIntent.getService(
            this,
            0,
            Intent(this, PairingService::class.java).setAction(action),
            flags or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun startInForeground(notification: Notification) {
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
            } else {
                0
            }
        ServiceCompat.startForeground(this, NOTIFICATION, notification, type)
    }

    override fun onTimeout(startId: Int) {
        access.cancel()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "pairing"
        private const val NOTIFICATION = 2
        private const val RESULT = 3
        private const val CODE = "code"
        private const val CODE_LENGTH = 6
        private const val ENTER_CODE = "enter_code"
        private const val CANCEL = "cancel"

        fun start(context: Context) {
            val channel =
                NotificationChannel(
                    CHANNEL,
                    context.getString(R.string.space_stop_title),
                    NotificationManager.IMPORTANCE_HIGH,
                )
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            ContextCompat.startForegroundService(context, Intent(context, PairingService::class.java))
        }
    }
}
