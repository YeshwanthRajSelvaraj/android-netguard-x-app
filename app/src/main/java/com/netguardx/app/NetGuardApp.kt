package com.netguardx.app

import android.app.Application
import com.netguardx.app.data.local.database.NetGuardDatabase
import com.netguardx.app.data.local.keystore.KeystoreManager
import com.netguardx.app.data.repository.NetworkRepository
import com.netguardx.app.data.repository.SecurityEventRepository
import com.netguardx.app.data.repository.SecurityEventRepositoryImpl
import com.netguardx.app.domain.engine.PreConnectionAssessmentEngine
import com.netguardx.app.domain.engine.SecurityScoreEngine
import com.netguardx.app.domain.engine.ThreatDetectionEngine
import com.netguardx.app.service.LocalNetworkDeviceScanner
import com.netguardx.app.service.LocalRuleThreatIntelligenceProvider
import com.netguardx.app.service.NetworkMonitor
import com.netguardx.app.service.NotificationHelper
import com.netguardx.app.service.TrafficMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class NetGuardApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var database: NetGuardDatabase
        private set

    lateinit var securityEventRepository: SecurityEventRepository
        private set

    lateinit var keystoreManager: KeystoreManager
        private set

    lateinit var notificationHelper: NotificationHelper
        private set

    lateinit var networkRepository: NetworkRepository
        private set

    override fun onCreate() {
        super.onCreate()

        database = NetGuardDatabase.getInstance(this)
        securityEventRepository = SecurityEventRepositoryImpl(database.securityEventDao())
        keystoreManager = KeystoreManager(this)
        notificationHelper = NotificationHelper(this)

        val networkMonitor = NetworkMonitor(this, applicationScope)
        val trafficMonitor = TrafficMonitor(applicationScope)
        val scoreEngine = SecurityScoreEngine()
        val threatEngine = ThreatDetectionEngine()
        val threatIntel = LocalRuleThreatIntelligenceProvider()
        val preConnectionEngine = PreConnectionAssessmentEngine(threatIntel)
        val deviceScanner = LocalNetworkDeviceScanner(database.discoveredDeviceDao())
        val wifiManager = applicationContext.getSystemService(android.content.Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
        val airwavesScanner = com.netguardx.app.service.WifiAirwavesScanner(this, wifiManager)

        networkRepository = NetworkRepository(
            networkMonitor = networkMonitor,
            trafficMonitor = trafficMonitor,
            scoreEngine = scoreEngine,
            threatEngine = threatEngine,
            threatIntel = threatIntel,
            securityEventRepository = securityEventRepository,
            notificationHelper = notificationHelper,
            repositoryScope = applicationScope,
            preConnectionEngine = preConnectionEngine,
            deviceScanner = deviceScanner,
            airwavesScanner = airwavesScanner
        )

        // Automatically start baseline connectivity monitoring
        networkMonitor.startMonitoring()
    }
}
