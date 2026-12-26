package com.datagasto.app.ui

import android.app.Activity
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.datagasto.app.ui.theme.DatagastoTheme

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Rounded.Home),
    APPS("Apps", Icons.AutoMirrored.Rounded.List),
    SETTINGS("Ajustes", Icons.Rounded.Settings),
}

@Composable
fun DatagastoApp(viewModel: DatagastoViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !state.darkTheme
                isAppearanceLightNavigationBars = !state.darkTheme
            }
        }
    }

    var tab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showPlanDialog by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.messageShown()
        }
    }

    DatagastoTheme(darkTheme = state.darkTheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                BottomBar(selected = tab, onSelect = { tab = it })
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Crossfade(
                targetState = tab,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "pestañas",
            ) { current ->
                when (current) {
                    AppTab.HOME -> HomeScreen(
                        state = state,
                        onRefresh = viewModel::refresh,
                        onUsageModeChange = viewModel::setUsageMode,
                        onOpenSettings = { openUsageAccessSettings(context) },
                        onOpenPlan = { showPlanDialog = true },
                        onSeeAllApps = { tab = AppTab.APPS },
                    )
                    AppTab.APPS -> AppsScreen(
                        state = state,
                        onRefresh = viewModel::refresh,
                        onRangeChange = viewModel::setRange,
                        onOpenSettings = { openUsageAccessSettings(context) },
                    )
                    AppTab.SETTINGS -> SettingsScreen(
                        state = state,
                        onRefresh = viewModel::refresh,
                        onEditPlan = { showPlanDialog = true },
                        onResetPlanToday = viewModel::resetPlanToday,
                        onToggleExcluded = viewModel::setExcluded,
                        onOpenSettings = { openUsageAccessSettings(context) },
                        onDarkThemeChange = viewModel::setDarkTheme,
                        onExportConsumption = viewModel::exportConsumption,
                        onCheckForUpdates = viewModel::checkForUpdates,
                        onDownloadUpdate = viewModel::downloadUpdate,
                        onInstallUpdate = viewModel::installUpdate,
                    )
                }
            }
        }
        if (showPlanDialog) {
            PlanDialog(
                config = state.config,
                onDismiss = { showPlanDialog = false },
                onSave = { allowanceBytes, planStart, planEnd ->
                    showPlanDialog = false
                    viewModel.savePlan(allowanceBytes, planStart, planEnd)
                },
            )
        }
    }
}

@Composable
private fun BottomBar(selected: AppTab, onSelect: (AppTab) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
            NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
            ) {
                AppTab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { onSelect(tab) },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(22.dp),
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}
