package com.datagasto.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.datagasto.app.data.AppUsage
import com.datagasto.app.data.RangeUsage
import com.datagasto.app.data.UsageRange
import com.datagasto.app.ui.theme.Brand
import com.datagasto.app.util.formatBytes
import com.datagasto.app.util.formatDateRange
import com.datagasto.app.util.formatFullDate
import com.datagasto.app.util.formatShortDate
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class AppFilter(val label: String) {
    ALL("Todos"),
    BILLABLE("Al plan"),
    EXCLUDED("Ilimitadas"),
}

@Composable
fun AppsScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onRangeChange: (UsageRange) -> Unit,
    onOpenSettings: () -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(AppFilter.ALL) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showBackToTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = "Consumo por app",
                    subtitle = "Datos móviles medidos por Android",
                    refreshing = state.refreshing || state.appsLoading,
                    onRefresh = onRefresh,
                )
            }
            when {
                state.loading && state.dashboard == null -> {
                    item(key = "loading") { LoadingCard() }
                }
                !state.hasUsageAccess -> {
                    item(key = "permission") { PermissionCard(onOpenSettings = onOpenSettings) }
                    item(key = "hint") {
                        EmptyStateCard(
                            title = "Desglose por app",
                            body = "Al activar el acceso verás cuántos datos móviles consume cada app, " +
                                "separando WhatsApp y Spotify como ilimitadas.",
                        )
                    }
                }
                else -> {
                    item(key = "range") { RangeSelector(selected = state.appsRange, onSelect = onRangeChange) }
                    state.error?.let { message ->
                        item(key = "error") { ErrorBanner(message = message, onRetry = onRefresh) }
                    }
                    val data = state.appsData?.takeIf { it.range == state.appsRange }
                    if (data == null) {
                        item(key = "loading-data") { LoadingCard(text = "Leyendo consumo…") }
                    } else {
                        item(key = "summary") {
                            RangeSummary(
                                data = data,
                                hasPlanPeriod = state.config.period != null,
                                today = LocalDate.now(),
                            )
                        }
                        item(key = "filters") {
                            FilterRow(selected = filter, onSelect = { filter = it })
                        }
                        val filtered = when (filter) {
                            AppFilter.ALL -> data.apps
                            AppFilter.BILLABLE -> data.apps.filterNot { it.excluded }
                            AppFilter.EXCLUDED -> data.apps.filter { it.excluded }
                        }
                        if (data.apps.isEmpty()) {
                            item(key = "empty") {
                                EmptyStateCard(
                                    title = "Sin consumo móvil",
                                    body = "No se registraron datos móviles en este periodo. Si estás usando Wi-Fi, el consumo no aparece aquí.",
                                )
                            }
                        } else if (filtered.isEmpty()) {
                            item(key = "empty-filter") {
                                EmptyStateCard(
                                    title = if (filter == AppFilter.EXCLUDED) "Sin apps ilimitadas" else "Sin consumo al plan",
                                    body = if (filter == AppFilter.EXCLUDED) {
                                        "WhatsApp y Spotify no registraron consumo móvil en este periodo."
                                    } else {
                                        "Todas las apps con consumo móvil en este periodo son ilimitadas."
                                    },
                                )
                            }
                        } else {
                            val maxBytes = data.apps.maxOf { it.bytes }.coerceAtLeast(1L)
                            items(items = filtered, key = { it.key }) { app ->
                                AppUsageCard(app = app, totalBillable = data.billableBytes, maxBytes = maxBytes)
                            }
                        }
                    }
                    item(key = "disclaimer") {
                        DisclaimerNote("Android mide el tráfico por app; tu operador podría agrupar o facturar distinto.")
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showBackToTop,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            ExtendedFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                    )
                },
                text = { Text("Volver arriba") },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun RangeSelector(selected: UsageRange, onSelect: (UsageRange) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .selectableGroup()
            .padding(4.dp),
    ) {
        UsageRange.entries.forEach { range ->
            val isSelected = range == selected
            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .then(
                        if (isSelected) {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f), shape)
                        } else {
                            Modifier
                        },
                    )
                    .selectable(selected = isSelected, role = Role.Tab) { onSelect(range) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = range.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RangeSummary(data: RangeUsage, hasPlanPeriod: Boolean, today: LocalDate) {
    val period = when (data.range) {
        UsageRange.TODAY -> "Hoy · ${formatShortDate(data.startDate)}"
        UsageRange.WEEK -> "Últimos 7 días · ${formatDateRange(data.startDate, data.endDate, today.year)}"
        UsageRange.CYCLE -> if (hasPlanPeriod) {
            "Plan · ${formatFullDate(data.startDate)} – ${formatFullDate(data.endDate)}"
        } else {
            "Últimos 30 días · ${formatDateRange(data.startDate, data.endDate, today.year)}"
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = period,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricTile(
                label = "Total móvil",
                value = formatBytes(data.totalBytes),
                caption = "Medido",
                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                compact = true,
            )
            MetricTile(
                label = "Al plan",
                value = formatBytes(data.billableBytes),
                caption = "Descuenta",
                accent = Brand.Cyan,
                modifier = Modifier.weight(1f),
                compact = true,
            )
            MetricTile(
                label = "Ilimitadas",
                value = formatBytes(data.excludedBytes),
                caption = "No descuenta",
                accent = Brand.Green,
                modifier = Modifier.weight(1f),
                compact = true,
            )
        }
    }
}

@Composable
private fun FilterRow(selected: AppFilter, onSelect: (AppFilter) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFilter.entries.forEach { filter ->
            val isSelected = filter == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(filter) },
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun AppUsageCard(app: AppUsage, totalBillable: Long, maxBytes: Long) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
    ) {
        AppUsageRow(app = app, totalBillable = totalBillable, maxBytes = maxBytes)
    }
}
