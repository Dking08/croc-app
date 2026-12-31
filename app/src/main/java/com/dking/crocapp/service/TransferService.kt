package com.dking.crocapp.service

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.dking.crocapp.MainActivity
import java.util.concurrent.ConcurrentHashMap

class TransferService : Service() {

    private data class ActiveTransfer(
        val id: String,
        val isSending: Boolean,
        val title: String,
        val text: String,
        val progressPercent: Int = 0,
        val indeterminate: Boolean = true,
        val startedAtMs: Long = SystemClock.elapsedRealtime()
    )

    companion object {
        private const val TAG = "TransferService"
        const val CHANNEL_ID = "croc_transfer_channel"
        const val COMPLETE_CHANNEL_ID = "croc_transfer_complete_channel"
        const val NOTIFICATION_ID = 1001
        private const val COMPLETE_NOTIFICATION_ID = 1002

        const val ACTION_START_SEND = "com.dking.crocapp.START_SEND"
        const val ACTION_START_RECEIVE = "com.dking.crocapp.START_RECEIVE"
        const val ACTION_CANCEL = "com.dking.crocapp.CANCEL"

        private const val WAKE_LOCK_TIMEOUT_MS = 60L * 60L * 1000L // 1 hour safety cap
        private const val PROGRESS_THROTTLE_MS = 400L

        private val activeTransfers = ConcurrentHashMap<String, ActiveTransfer>()
        private val cancelCallbacks = ConcurrentHashMap<String, () -> Unit>()

        @Volatile
        private var lastNotifyMs: Long = 0L

        @Volatile
        private var serviceInstance: TransferService? = null

        fun startTransfer(
            context: Context,
            transferId: String,
            isSending: Boolean,
            text: String = if (isSending) "Preparing transfer…" else "Connecting to sender…",
            onCancel: (() -> Unit)? = null
        ) {
            val appContext = context.applicationContext
            if (onCancel != null) {
                cancelCallbacks[transferId] = onCancel
            }
            val title = if (isSending) "Sending with croc" else "Receiving with croc"
            activeTransfers[transferId] = ActiveTransfer(
                id = transferId,
                isSending = isSending,
                title = title,
                text = text,
                indeterminate = true
            )
            lastNotifyMs = 0L

            val intent = Intent(appContext, TransferService::class.java).apply {
                action = if (isSending) ACTION_START_SEND else ACTION_START_RECEIVE
            }
            try {
                ContextCompat.startForegroundService(appContext, intent)
            } catch (e: Exception) {
                // On Android 12+, starting a foreground service from a restricted background
                // state can throw ForegroundServiceStartNotAllowedException. Keep the transfer
                // running rather than crashing.
                Log.w(TAG, "Unable to start foreground service for transfer $transferId", e)
            }
        }

        fun updateTransfer(
            context: Context,
            transferId: String,
            text: String,
            progressPercent: Int = 0,
            indeterminate: Boolean = false
        ) {
            val existing = activeTransfers[transferId] ?: return
            val clamped = progressPercent.coerceIn(0, 100)
            val updated = existing.copy(
                text = text,
                progressPercent = clamped,
                indeterminate = indeterminate
            )
            activeTransfers[transferId] = updated

            val now = SystemClock.elapsedRealtime()
            val stateChanged = existing.indeterminate != indeterminate || clamped >= 100
            if (!stateChanged && now - lastNotifyMs < PROGRESS_THROTTLE_MS) {
                return
            }
            lastNotifyMs = now

            val instance = serviceInstance ?: return
            try {
                val manager = context.applicationContext.getSystemService(NotificationManager::class.java)
                manager?.notify(NOTIFICATION_ID, instance.buildOngoingNotification())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to update transfer notification", e)
            }
        }

        fun stopTransfer(context: Context, transferId: String) {
            activeTransfers.remove(transferId)
            cancelCallbacks.remove(transferId)

            if (activeTransfers.isEmpty()) {
                val instance = serviceInstance
                if (instance != null) {
                    instance.stopForegroundAndSelf()
                } else {
                    runCatching {
                        context.applicationContext.stopService(
                            Intent(context.applicationContext, TransferService::class.java)
                        )
                    }
                }
            } else {
                val instance = serviceInstance ?: return
                try {
                    val manager = context.applicationContext.getSystemService(NotificationManager::class.java)
                    manager?.notify(NOTIFICATION_ID, instance.buildOngoingNotification())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to refresh transfer notification", e)
                }
            }
        }

        fun notifyCompleteIfBackground(context: Context, title: String, text: String) {
            val appContext = context.applicationContext
            if (isAppInForeground()) return
            try {
                ensureChannels(appContext)
                val notification = NotificationCompat.Builder(appContext, COMPLETE_CHANNEL_ID)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentIntent(createOpenAppIntent(appContext))
                    .setAutoCancel(true)
                    .build()
                val manager = appContext.getSystemService(NotificationManager::class.java)
                manager?.notify(COMPLETE_NOTIFICATION_ID, notification)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to post completion notification", e)
            }
        }

        private fun isAppInForeground(): Boolean {
            val info = ActivityManager.RunningAppProcessInfo()
            ActivityManager.getMyMemoryState(info)
            return info.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        }

        private fun ensureChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "File Transfers",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Shows ongoing file transfer progress"
                        setShowBadge(false)
                    }
                )
            }
            if (manager.getNotificationChannel(COMPLETE_CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        COMPLETE_CHANNEL_ID,
                        "Completed Transfers",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Notifies when a background transfer finishes"
                    }
                )
            }
        }

        private fun createOpenAppIntent(context: Context): PendingIntent {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onCreate() {
        super.onCreate()
        serviceInstance = this
        ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SEND, ACTION_START_RECEIVE -> {
                val notification = buildOngoingNotification()
                startForegroundCompat(notification)

                // Guard against the race where the transfer ended before onStartCommand ran.
                if (activeTransfers.isEmpty()) {
                    stopForegroundAndSelf(startId)
                    return START_NOT_STICKY
                }
                acquireLocks()
            }
            ACTION_CANCEL -> {
                val callbacks = cancelCallbacks.values.toList()
                activeTransfers.clear()
                cancelCallbacks.clear()
                callbacks.forEach { callback ->
                    runCatching { callback() }
                }
                stopForegroundAndSelf(startId)
            }
            else -> {
                if (activeTransfers.isEmpty()) {
                    stopForegroundAndSelf(startId)
                }
            }
        }
        return START_NOT_STICKY
    }

    // Android 15 (API 35) enforces a time limit on dataSync foreground services.
    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "Foreground service timeout reached for type=$fgsType; stopping cleanly")
        val callbacks = cancelCallbacks.values.toList()
        activeTransfers.clear()
        cancelCallbacks.clear()
        callbacks.forEach { callback ->
            runCatching { callback() }
        }
        stopForegroundAndSelf(startId)
    }

    override fun onDestroy() {
        releaseLocks()
        if (serviceInstance === this) {
            serviceInstance = null
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundCompat(notification: Notification) {
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
        } catch (e: Exception) {
            Log.w(TAG, "startForeground failed", e)
        }
    }

    private fun stopForegroundAndSelf(startId: Int? = null) {
        releaseLocks()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        if (startId != null) {
            stopSelf(startId)
        } else {
            stopSelf()
        }
    }

    private fun acquireLocks() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "croc-app:transfer")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(WAKE_LOCK_TIMEOUT_MS)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to acquire WakeLock", e)
        }

        try {
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm?.createWifiLock(mode, "croc-app:transfer-wifi")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to acquire WifiLock", e)
        }
    }

    private fun releaseLocks() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
    }

    private fun buildOngoingNotification(): Notification {
        val current = activeTransfers.values.maxByOrNull { it.startedAtMs }
        val isSending = current?.isSending ?: true
        val title = when {
            activeTransfers.size > 1 -> "${activeTransfers.size} active transfers"
            current != null -> current.title
            else -> "croc-app"
        }
        val text = current?.text ?: if (isSending) "Sending files…" else "Receiving files…"
        val indeterminate = current?.indeterminate ?: true
        val progress = current?.progressPercent ?: 0

        val cancelIntent = Intent(this, TransferService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPendingIntent = PendingIntent.getService(
            this,
            1,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(
                if (isSending) android.R.drawable.stat_sys_upload
                else android.R.drawable.stat_sys_download
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, progress, indeterminate)
            .setContentIntent(createOpenAppIntent(this))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPendingIntent)
            .build()
    }
}
