package com.netguardx.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.netguardx.app.NetGuardApp
import com.netguardx.app.ui.navigation.BottomNavBar
import com.netguardx.app.ui.navigation.Screen
import com.netguardx.app.ui.screens.dashboard.DashboardScreen
import com.netguardx.app.ui.screens.dashboard.DashboardViewModel
import com.netguardx.app.ui.screens.dashboard.DashboardViewModelFactory
import com.netguardx.app.ui.screens.devices.DeviceDiscoveryScreen
import com.netguardx.app.ui.screens.devices.DeviceDiscoveryViewModel
import com.netguardx.app.ui.screens.devices.DeviceDiscoveryViewModelFactory
import com.netguardx.app.ui.screens.events.EventsScreen
import com.netguardx.app.ui.screens.events.EventsViewModel
import com.netguardx.app.ui.screens.events.EventsViewModelFactory
import com.netguardx.app.ui.screens.monitor.MonitorScreen
import com.netguardx.app.ui.screens.monitor.MonitorViewModel
import com.netguardx.app.ui.screens.monitor.MonitorViewModelFactory
import com.netguardx.app.ui.screens.network.NetworkDetailsScreen
import com.netguardx.app.ui.screens.network.NetworkDetailsViewModel
import com.netguardx.app.ui.screens.network.NetworkDetailsViewModelFactory
import com.netguardx.app.ui.screens.preconnection.PreConnectionScreen
import com.netguardx.app.ui.screens.preconnection.PreConnectionViewModel
import com.netguardx.app.ui.screens.preconnection.PreConnectionViewModelFactory
import com.netguardx.app.ui.screens.scanner.ScannerScreen
import com.netguardx.app.ui.screens.scanner.ScannerViewModel
import com.netguardx.app.ui.screens.scanner.ScannerViewModelFactory
import com.netguardx.app.ui.screens.settings.SettingsScreen
import com.netguardx.app.ui.screens.settings.SettingsViewModel
import com.netguardx.app.ui.screens.settings.SettingsViewModelFactory
import com.netguardx.app.ui.theme.CyberPrimary
import com.netguardx.app.ui.theme.CyberSurface
import com.netguardx.app.ui.theme.CyberTextMuted
import com.netguardx.app.ui.theme.NetGuardXTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as NetGuardApp

        setContent {
            NetGuardXTheme {
                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()

                val isRefreshing by app.networkRepository.isRefreshing.collectAsState()
                val lastRefreshed by app.networkRepository.lastRefreshedTimestamp.collectAsState()
                val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

                // Request optional permissions gracefully
                var hasRequestedPermissions by remember { mutableStateOf(false) }
                val permissionsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    app.networkRepository.triggerManualScan()
                }

                LaunchedEffect(Unit) {
                    if (!hasRequestedPermissions) {
                        hasRequestedPermissions = true
                        val needed = mutableListOf<String>()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                needed.add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        if (ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
                        }

                        if (needed.isNotEmpty()) {
                            permissionsLauncher.launch(needed.toTypedArray())
                        }
                    }
                }

                // Handle navigation extra if launched from security alert notification
                LaunchedEffect(intent) {
                    val targetScreen = intent?.getStringExtra("OPEN_SCREEN")
                    if (targetScreen == "EVENTS") {
                        navController.navigate(Screen.Events.route) {
                            popUpTo(Screen.Dashboard.route)
                        }
                    }
                }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Dashboard.route

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Surface(
                            color = CyberSurface,
                            tonalElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "NETGUARD-X",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 1.sp,
                                        color = CyberPrimary
                                    )
                                    Text(
                                        text = "Refreshed ${timeFormatter.format(Date(lastRefreshed))}",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = CyberTextMuted
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            app.networkRepository.refreshAll()
                                        }
                                    },
                                    enabled = !isRefreshing
                                ) {
                                    if (isRefreshing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = CyberPrimary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Refresh Network Status",
                                            tint = CyberPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        BottomNavBar(
                            currentRoute = currentRoute,
                            onNavigate = { route ->
                                if (route != currentRoute) {
                                    navController.navigate(route) {
                                        popUpTo(Screen.Dashboard.route) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(Screen.Dashboard.route) {
                            val vm: DashboardViewModel = viewModel(
                                factory = DashboardViewModelFactory(
                                    app.networkRepository,
                                    app.securityEventRepository
                                )
                            )
                            DashboardScreen(
                                viewModel = vm,
                                onNavigateToScanner = { navController.navigate(Screen.Scanner.route) },
                                onNavigateToEvents = { navController.navigate(Screen.Events.route) },
                                onNavigateToPreConnection = { navController.navigate(Screen.PreConnection.route) },
                                onNavigateToDevices = { navController.navigate(Screen.DeviceDiscovery.route) }
                            )
                        }

                        composable(Screen.PreConnection.route) {
                            val vm: PreConnectionViewModel = viewModel(
                                factory = PreConnectionViewModelFactory(app.networkRepository)
                            )
                            PreConnectionScreen(viewModel = vm)
                        }

                        composable(Screen.DeviceDiscovery.route) {
                            val vm: DeviceDiscoveryViewModel = viewModel(
                                factory = DeviceDiscoveryViewModelFactory(
                                    app.networkRepository,
                                    app.database.discoveredDeviceDao()
                                )
                            )
                            DeviceDiscoveryScreen(viewModel = vm)
                        }

                        composable(Screen.Monitor.route) {
                            val vm: MonitorViewModel = viewModel(
                                factory = MonitorViewModelFactory(
                                    app.networkRepository,
                                    app.securityEventRepository
                                )
                            )
                            MonitorScreen(viewModel = vm)
                        }

                        composable(Screen.NetworkDetails.route) {
                            val vm: NetworkDetailsViewModel = viewModel(
                                factory = NetworkDetailsViewModelFactory(app.networkRepository)
                            )
                            NetworkDetailsScreen(viewModel = vm)
                        }

                        composable(Screen.Scanner.route) {
                            val vm: ScannerViewModel = viewModel(
                                factory = ScannerViewModelFactory(app.networkRepository)
                            )
                            ScannerScreen(viewModel = vm)
                        }

                        composable(Screen.Events.route) {
                            val vm: EventsViewModel = viewModel(
                                factory = EventsViewModelFactory(app.securityEventRepository)
                            )
                            EventsScreen(viewModel = vm)
                        }

                        composable(Screen.Settings.route) {
                            val vm: SettingsViewModel = viewModel(
                                factory = SettingsViewModelFactory(
                                    app.keystoreManager,
                                    app.networkRepository,
                                    app.securityEventRepository
                                )
                            )
                            SettingsScreen(viewModel = vm)
                        }
                    }
                }
            }
        }
    }
}
