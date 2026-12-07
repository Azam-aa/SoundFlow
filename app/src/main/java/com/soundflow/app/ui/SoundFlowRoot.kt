package com.soundflow.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.soundflow.app.R
import com.soundflow.app.ui.screens.AutomationScreen
import com.soundflow.app.ui.screens.EditScheduleScreen
import com.soundflow.app.ui.screens.HomeScreen
import com.soundflow.app.ui.screens.ManualScreen
import com.soundflow.app.ui.screens.NEW_SCHEDULE_ID
import com.soundflow.app.ui.screens.SchedulesScreen
import kotlinx.coroutines.flow.collectLatest

private object Routes {
    const val HOME = "home"
    const val SCHEDULES = "schedules"
    const val SOUND = "sound"
    const val AUTOMATION = "automation"
    const val EDIT = "edit/{id}"
    fun edit(id: Long) = "edit/$id"
}

private data class Tab(val route: String, val label: String, val icon: @Composable () -> Unit)

@Composable
fun SoundFlowRoot(vm: MainViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(vm) {
        vm.messages.collectLatest { snackbar.showSnackbar(it) }
    }

    var notificationAsked by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.refreshSystem() }

    val actions = SystemActions(
        openDndAccess = {
            openSettings(
                context,
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                appDetails(context),
            )
        },
        openExactAlarmSettings = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                openSettings(
                    context,
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                    appDetails(context),
                )
            } else {
                openSettings(context, appDetails(context), appDetails(context))
            }
        },
        fixNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationAsked) {
                notificationAsked = true
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                openSettings(
                    context,
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    appDetails(context),
                )
            }
        },
        openAppSettings = { openSettings(context, appDetails(context), appDetails(context)) },
    )

    val tabs = listOf(
        Tab(Routes.HOME, "Home") { Icon(Icons.Default.Home, contentDescription = null) },
        Tab(Routes.SCHEDULES, "Schedules") { Icon(painterResource(R.drawable.ic_schedule), contentDescription = null) },
        Tab(Routes.SOUND, "Sound") { Icon(painterResource(R.drawable.ic_sound_normal), contentDescription = null) },
        Tab(Routes.AUTOMATION, "Automation") { Icon(Icons.Default.Settings, contentDescription = null) },
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBar = tabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = tab.icon,
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            NavHost(navController = navController, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    HomeScreen(
                        state = state,
                        padding = padding,
                        actions = actions,
                        onSelectMode = vm::setManualMode,
                        onToggleAutomation = vm::setAutomationEnabled,
                        onOpenSchedule = { navController.navigate(Routes.edit(it)) },
                    )
                }
                composable(Routes.SCHEDULES) {
                    SchedulesScreen(
                        state = state,
                        padding = padding,
                        onAdd = { navController.navigate(Routes.edit(NEW_SCHEDULE_ID)) },
                        onEdit = { navController.navigate(Routes.edit(it)) },
                        onToggle = { schedule, enabled -> vm.setScheduleEnabled(schedule.id, enabled) },
                        onToggleAutomation = vm::setAutomationEnabled,
                    )
                }
                composable(Routes.SOUND) {
                    ManualScreen(
                        state = state,
                        padding = padding,
                        actions = actions,
                        onSelectMode = vm::setManualMode,
                    )
                }
                composable(Routes.AUTOMATION) {
                    AutomationScreen(
                        state = state,
                        padding = padding,
                        actions = actions,
                        onToggleAutomation = vm::setAutomationEnabled,
                        onToggleNotify = vm::setNotifyOnChange,
                    )
                }
                composable(
                    route = Routes.EDIT,
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry ->
                    EditScheduleScreen(
                        scheduleId = entry.arguments?.getLong("id") ?: NEW_SCHEDULE_ID,
                        state = state,
                        padding = padding,
                        actions = actions,
                        onSave = vm::saveSchedule,
                        onDelete = vm::deleteSchedule,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}

private fun appDetails(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))

private fun openSettings(context: Context, primary: Intent, fallback: Intent) {
    try {
        context.startActivity(primary)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(fallback)
        } catch (_: ActivityNotFoundException) {
            // Nothing on this device can open the page. The status text stays visible.
        }
    }
}
