package com.netguardx.app.ui.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netguardx.app.ui.theme.CyberPrimary
import com.netguardx.app.ui.theme.CyberSurface
import com.netguardx.app.ui.theme.CyberSurfaceVariant
import com.netguardx.app.ui.theme.CyberTextMuted

@Composable
fun BottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Screen.Dashboard,
        Screen.PreConnection,
        Screen.Scanner,
        Screen.DeviceDiscovery,
        Screen.Monitor,
        Screen.Events,
        Screen.Settings
    )

    NavigationBar(
        modifier = modifier,
        containerColor = CyberSurface,
        tonalElevation = 8.dp
    ) {
        items.forEach { screen ->
            val isSelected = currentRoute == screen.route
            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(screen.route) },
                icon = {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title
                    )
                },
                label = {
                    Text(
                        text = screen.title,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CyberPrimary,
                    selectedTextColor = CyberPrimary,
                    indicatorColor = CyberSurfaceVariant,
                    unselectedIconColor = CyberTextMuted,
                    unselectedTextColor = CyberTextMuted
                )
            )
        }
    }
}
