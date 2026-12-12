package com.example.floatingsecure.service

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
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.floatingsecure.data.PrefsManager
import com.example.floatingsecure.model.WebServiceItem
import com.example.floatingsecure.overlay.FloatingBubbleView
import com.example.floatingsecure.overlay.FloatingWindowView
import com.example.floatingsecure.ui.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: PrefsManager
    private var bubbleView: FloatingBubbleView? = null
    private var floatingWindowView: FloatingWindowView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = PrefsManager(this)

        createNotificationChannel()
        startForegroundCompat(buildNotification("Floating window siap digunakan"))

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        initOverlayComponents()
        _isRunning.value = true
    }

    private fun initOverlayComponents() {
        bubbleView = FloatingBubbleView(
            context = this,
            windowManager = windowManager,
            prefs = prefs,
            onBubbleClicked = { expandWindow() }
        )

        floatingWindowView = FloatingWindowView(
            context = this,
            windowManager = windowManager,
            prefs = prefs,
            onMinimizeRequested = { minimizeWindow() },
            onCloseRequested = { stopSelf() }
        )

        bubbleView?.show()
        floatingWindowView?.hide()
        _isMinimizedState.value = false
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_OPEN_SERVICE -> {
                val serviceId = intent.getStringExtra(EXTRA_SERVICE_ID) ?: prefs.lastAiServiceId
                floatingWindowView?.selectService(WebServiceItem.fromId(serviceId))
                expandWindow()
            }
            ACTION_RESTORE_OVERLAY -> {
                restoreFromMinimize()
            }
            ACTION_MINIMIZE_OVERLAY -> {
                minimizeWindow()
            }
            ACTION_REFRESH_CONFIG -> {
                bubbleView?.updateSize()
                floatingWindowView?.applyConfigFromPrefs()
            }
            ACTION_CLEAR_BROWSER_DATA -> {
                floatingWindowView?.browserView?.clearBrowsingData()
            }
            ACTION_STOP_SERVICE -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun expandWindow() {
        bubbleView?.hide()
        floatingWindowView?.show()
        _isMinimizedState.value = false
        updateNotification("Jendela aktif • Ketuk Perkecil untuk menyembunyikan")
    }

    private fun minimizeWindow() {
        floatingWindowView?.hide()
        if (prefs.hideBubbleOnMinimize) {
            bubbleView?.hide()
            _isMinimizedState.value = true
            updateNotification("Diperkecil (Bubble tersembunyi) • Ketuk untuk memunculkan")
        } else {
            bubbleView?.show()
            _isMinimizedState.value = false
            updateNotification("Bubble aktif di tepi layar")
        }
    }

    private fun restoreFromMinimize() {
        _isMinimizedState.value = false
        floatingWindowView?.hide()
        bubbleView?.show()
        updateNotification("Bubble MUSIK aktif di layar")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Layanan Floating MUSIK",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Kontrol jendela mengambang dan bubble MUSIK"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val restoreIntent = PendingIntent.getService(
            this, 1,
            Intent(this, FloatingOverlayService::class.java).apply { action = ACTION_RESTORE_OVERLAY },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val openWindowIntent = PendingIntent.getService(
            this, 2,
            Intent(this, FloatingOverlayService::class.java).apply { action = ACTION_OPEN_SERVICE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this, 3,
            Intent(this, FloatingOverlayService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("MUSIK • Floating Service")
            .setContentText(statusText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, "Munculkan Bubble", restoreIntent)
            .addAction(0, "Buka Jendela", openWindowIntent)
            .addAction(0, "Matikan", stopIntent)
            .build()
    }

    private fun updateNotification(statusText: String) {
        try {
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(NOTIFICATION_ID, buildNotification(statusText))
        } catch (_: Exception) {
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        floatingWindowView?.removeFromWindow()
        bubbleView?.removeFromWindow()
        floatingWindowView = null
        bubbleView = null
        _isRunning.value = false
        _isMinimizedState.value = false
        val nm = getSystemService(NotificationManager::class.java)
        nm.cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "musik_floating_channel"
        const val NOTIFICATION_ID = 1042

        const val ACTION_OPEN_SERVICE = "com.example.floatingsecure.OPEN_SERVICE"
        const val ACTION_RESTORE_OVERLAY = "com.example.floatingsecure.RESTORE_OVERLAY"
        const val ACTION_MINIMIZE_OVERLAY = "com.example.floatingsecure.MINIMIZE_OVERLAY"
        const val ACTION_REFRESH_CONFIG = "com.example.floatingsecure.REFRESH_CONFIG"
        const val ACTION_CLEAR_BROWSER_DATA = "com.example.floatingsecure.CLEAR_BROWSER_DATA"
        const val ACTION_STOP_SERVICE = "com.example.floatingsecure.STOP_SERVICE"
        const val EXTRA_SERVICE_ID = "extra_service_id"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning

        private val _isMinimizedState = MutableStateFlow(false)
        val isMinimizedState: StateFlow<Boolean> = _isMinimizedState
    }
}
