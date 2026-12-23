package com.netguardx.app.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.netguardx.app.NetGuardApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class NetworkMonitoringService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var observeJob: Job? = null

    companion object {
        const val ACTION_START_MONITORING = "com.netguardx.app.START_MONITORING"
        const val ACTION_STOP_MONITORING = "com.netguardx.app.STOP_MONITORING"
        var isServiceRunning = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_MONITORING

        if (action == ACTION_STOP_MONITORING) {
            stopMonitoring()
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundServiceInternal()
        return START_STICKY
    }

    private fun startForegroundServiceInternal() {
        isServiceRunning = true
        val app = application as NetGuardApp
        val notificationHelper = app.notificationHelper
        val networkRepo = app.networkRepository

        networkRepo.startContinuousMonitoring()

        val initialScore = networkRepo.currentSecurityScore.value
        val initialNet = networkRepo.networkState.value

        val notification = notificationHelper.buildForegroundNotification(
            networkType = initialNet.transportType.displayName,
            securityScore = initialScore.totalScore,
            statusText = initialScore.status.displayName
        )

        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }

        try {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.NOTIFICATION_MONITORING_ID,
                notification,
                foregroundServiceType
            )
        } catch (e: Exception) {
            // Android 14 fallback
            startForeground(NotificationHelper.NOTIFICATION_MONITORING_ID, notification)
        }

        observeJob?.cancel()
        observeJob = serviceScope.launch {
            networkRepo.currentSecurityScore.collectLatest { scoreResult ->
                val netState = networkRepo.networkState.value
                notificationHelper.updateForegroundNotification(
                    networkType = netState.transportType.displayName,
                    securityScore = scoreResult.totalScore,
                    statusText = scoreResult.status.displayName
                )
            }
        }
    }

    private fun stopMonitoring() {
        isServiceRunning = false
        observeJob?.cancel()
        observeJob = null
        val app = application as NetGuardApp
        app.networkRepository.stopContinuousMonitoring()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        stopMonitoring()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
