package com.spacetec.diagnostic.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class VCIService : Service() {

    private lateinit var vciManager: VCIManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val binder = LocalBinder()

    companion object {
        const val CHANNEL_ID = "VCIServiceChannel"
        const val NOTIFICATION_ID = 1
    }

    inner class LocalBinder : Binder() {
        fun getService(): VCIService = this@VCIService
    }

    override fun onCreate() {
        super.onCreate()
        vciManager = VCIManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Start as foreground service to maintain connection
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("VCI Connection")
            .setContentText("Maintaining connection to VCI device")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        startForeground(NOTIFICATION_ID, notification)

        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "VCI Service Channel",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Channel for VCI connection service"
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun getVCIManager(): VCIManager = vciManager
}
