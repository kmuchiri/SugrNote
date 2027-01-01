package com.example.sugrnote

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.sugrnote.data.local.AppDatabase
import com.example.sugrnote.data.repository.GlucoseRepository
import com.example.sugrnote.data.settings.SettingsRepository
import com.example.sugrnote.notification.GlucoseNotificationManager
import com.example.sugrnote.ui.navigation.AppNavHost
import com.example.sugrnote.ui.navigation.Routes
import com.example.sugrnote.ui.theme.SugrNoteTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            // Whether granted or denied, we still try – the system silently drops
            // notifications when permission is missing.
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create notification channel (idempotent)
        GlucoseNotificationManager.createChannel(this)

        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Observe latest entry + prefs and keep the notification in sync.
        val db = AppDatabase.getInstance(applicationContext)
        val glucoseRepo = GlucoseRepository(db.glucoseEntryDao())
        val settingsRepo = SettingsRepository(applicationContext)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    glucoseRepo.observeLatestEntry(),
                    settingsRepo.preferencesFlow
                ) { entry, prefs -> entry to prefs }
                    .collect { (entry, prefs) ->
                        if (entry != null) {
                            GlucoseNotificationManager.show(this@MainActivity, entry, prefs)
                        } else {
                            GlucoseNotificationManager.cancel(this@MainActivity)
                        }
                        // Keep widget in sync using the same reactive data
                        com.example.sugrnote.widget.AddEntryWidgetProvider.updateWidgetDirectly(
                            this@MainActivity, entry, prefs
                        )
                    }
            }
        }

        val initialRoute = if (intent?.action == "com.example.sugrnote.ACTION_ADD_ENTRY") {
            "${Routes.ENTRY}?entryId={entryId}"
        } else {
            Routes.OVERVIEW
        }

        setContent {
            val prefs by settingsRepo.preferencesFlow.collectAsState(
                initial = com.example.sugrnote.data.settings.UserPreferences()
            )
            SugrNoteTheme(
                themeMode = prefs.themeMode,
                darkThemeStyle = prefs.darkThemeStyle
            ) {
                MainScreen(initialRoute = initialRoute)
            }
        }
    }
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun MainScreen(initialRoute: String = Routes.OVERVIEW) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bottomNavItems = listOf(
        BottomNavItem(Routes.OVERVIEW, "Overview", Icons.Default.Home),
        BottomNavItem(Routes.INSIGHTS, "Insights", Icons.Default.BarChart),
        BottomNavItem(Routes.LOGBOOK, "Logbook", Icons.AutoMirrored.Filled.List),
        BottomNavItem(Routes.YOU, "You", Icons.Default.Person)
    )

    // Only show bottom nav for top-level destinations
    val showBottomNav = currentDestination?.route in bottomNavItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomNav) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == item.route
                        } == true
                        val indicatorColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.background
                            } else {
                                Color.Transparent
                            },
                            label = "navIndicatorColor"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "navContentColor"
                        )
                        val pillShape = RoundedCornerShape(16.dp)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .clip(pillShape)
                                .background(indicatorColor)
                                .selectable(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    role = Role.Tab
                                )
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        AppNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
            startDestination = initialRoute
        )
    }
}
