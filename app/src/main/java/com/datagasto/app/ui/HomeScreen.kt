package com.datagasto.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datagasto.app.data.DailyUsage
import com.datagasto.app.data.DashboardData
import com.datagasto.app.data.PlanConfig
import com.datagasto.app.data.UsageMode
import com.datagasto.app.ui.theme.Brand
import com.datagasto.app.util.dailyAverage
import com.datagasto.app.util.dailyBudget
import com.datagasto.app.util.daysLabel
import com.datagasto.app.util.formatBytes
import com.datagasto.app.util.formatDateRange
import com.datagasto.app.util.formatGb
import com.datagasto.app.util.formatShortDate
import com.datagasto.app.util.usageFraction
import com.datagasto.app.util.usagePercent
import com.datagasto.app.util.weekdayInitial
import java.time.LocalDate

@Composable
fun HomeScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onUsageModeChange: (UsageMode) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlan: () -> Unit,
    onSeeAllApps: () -> Unit,
) {
    val dashboard = state.dashboard
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            HomeHeader(refreshing = state.refreshing, onRefresh = onRefresh)
        }
        when {
            state.loading && dashboard == null -> {
                item(key = "loading") { LoadingCard() }
            }
            !state.hasUsageAccess -> {
                item(key = "permission") { PermissionCard(onOpenSettings = onOpenSettings) }
                item(key = "welcome") { WelcomeInfoCard() }
            }
            else -> {
                val includesUnlimited = state.usageMode == UsageMode.TOTAL
                item(key = "usage-mode") {
                    UsageModeToggle(selected = state.usageMode, onSelect = onUsageModeChange)
                }
                item(key = "hero") {
                    if (state.config.isConfigured && dashboard != null) {
                        HeroPlanCard(
                            config = state.config,
                            dashboard = dashboard,
                            includesUnlimited = includesUnlimited,
                        )
                    } else {
                        HeroSetupCard(onOpenPlan = onOpenPlan)
                    }
                }
                state.error?.let { message ->
                    item(key = "error") { ErrorBanner(message = message, onRetry = onRefresh) }
                }
                if (dashboard != null) {
                    if (state.config.isConfigured) {
                        item(key = "insights") {
                            InsightRow(
                                config = state.config,
                                dashboard = dashboard,
                                includesUnlimited = includesUnlimited,
                            )
                        }
                    }
                    item(key = "weekly") { WeeklyChartCard(daily = dashboard.daily, today = dashboard.today) }
                    item(key = "top-apps") {
                        TopAppsCard(
                            dashboard = dashboard,
                            includesUnlimited = includesUnlimited,
                            onSeeAllApps = onSeeAllApps,
                        )
                    }
                } else {
                    item(key = "loading-data") { LoadingCard() }
                }
                item(key = "disclaimer") {
                    DisclaimerNote("El consumo se calcula con las estadísticas de Android; tu operador podría facturar distinto.")
                }
            }
        }
    }
}

@Composable
private fun UsageModeToggle(selected: UsageMode, onSelect: (UsageMode) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .selectableGroup()
                .padding(4.dp),
        ) {
            UsageMode.entries.forEach { mode ->
                val isSelected = mode == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.Tab) { onSelect(mode) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (selected == UsageMode.TOTAL) {
                "Suma WhatsApp y Spotify al consumo; úsalo para comparar con la app de Tigo."
            } else {
                "Descuenta WhatsApp y Spotify: es el consumo que resta de tus GB."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun HeroPlanCard(
    config: PlanConfig,
    dashboard: DashboardData,
    includesUnlimited: Boolean,
) {
    val allowance = config.allowanceBytes
    val used = if (includesUnlimited) dashboard.totalBytes else dashboard.billableBytes
    val excluded = dashboard.excludedBytes
    val period = dashboard.period
    val today = dashboard.today
    val expired = period.isExpired(today)
    val upcoming = period.isUpcoming(today)
    val remaining = if (expired) 0L else (allowance - used).coerceAtLeast(0L)
    val overBy = (used - allowance).coerceAtLeast(0L)
    val over = overBy > 0L
    val progress = if (over) 1f else usageFraction(used, allowance)
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(Brand.HeroGradient)),
    ) {
        HeroDecoration()
        Column(Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Brand.Green),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "PLAN TIGO",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Rounded.DateRange,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = formatDateRange(period.start, period.endInclusive, today.year),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (expired) "PLAN VENCIDO" else "DISPONIBLE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                    color = if (expired) Color(0xFFFFD0A6) else Color.White.copy(alpha = 0.6f),
                )
                if (includesUnlimited) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.13f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            "CON ILIMITADAS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                letterSpacing = 0.8.sp,
                            ),
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatGb(remaining),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    maxLines = 1,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "de ${formatGb(allowance)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            GradientProgressBar(
                progress = progress,
                height = 10.dp,
                trackColor = Color.White.copy(alpha = 0.16f),
                brush = Brush.horizontalGradient(if (over || expired) Brand.WarningGradient else Brand.AccentGradient),
            )
            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${usagePercent(used, allowance)} % usado",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.68f),
                )
                Text(
                    text = when {
                        expired -> "Venció el ${formatShortDate(period.endInclusive, includeYear = true)}"
                        over -> "Excedido por ${formatBytes(overBy)}"
                        upcoming -> "Inicia el ${formatShortDate(period.start, includeYear = true)}"
                        else -> "Quedan ${daysLabel(period.remainingDays(today))}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (over || expired) Color(0xFFFFC9BC) else Color.White.copy(alpha = 0.82f),
                )
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Consumido",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = formatBytes(used),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
                Box(
                    Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(Color.White.copy(alpha = 0.12f)),
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (includesUnlimited) "Incluye ilimitadas" else "Ahorro ilimitado",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = formatBytes(excluded),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Brand.Mint,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSetupCard(onOpenPlan: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(Brand.HeroGradient)),
    ) {
        HeroDecoration()
        Column(Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Brand.Green),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "PLAN TIGO",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                    color = Color.White.copy(alpha = 0.92f),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Empieza por tu plan",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Ingresa los GB que compraste y las fechas de inicio y vencimiento de tu paquete. " +
                    "Datagasto calculará cuánto te queda y qué apps lo consumen.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onOpenPlan,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Brand.Navy,
                ),
            ) {
                Text("Configurar plan")
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun BoxScope.HeroDecoration() {
    Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
            color = Brand.Green.copy(alpha = 0.16f),
            radius = size.width * 0.46f,
            center = Offset(size.width * 0.98f, size.height * 0.02f),
        )
        drawCircle(
            color = Brand.Cyan.copy(alpha = 0.16f),
            radius = size.width * 0.38f,
            center = Offset(size.width * 0.02f, size.height * 1.02f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.04f),
            radius = size.width * 0.22f,
            center = Offset(size.width * 0.82f, size.height * 0.72f),
        )
    }
}

@Composable
private fun InsightRow(
    config: PlanConfig,
    dashboard: DashboardData,
    includesUnlimited: Boolean,
) {
    val allowance = config.allowanceBytes
    val used = if (includesUnlimited) dashboard.totalBytes else dashboard.billableBytes
    val period = dashboard.period
    val today = dashboard.today
    val expired = period.isExpired(today)
    val upcoming = period.isUpcoming(today)
    val remaining = if (expired) 0L else (allowance - used).coerceAtLeast(0L)
    val elapsed = period.elapsedDays(today)
    val remainingDays = period.remainingDays(today)
    val average = if (upcoming) 0L else dailyAverage(used, elapsed.coerceAtLeast(1))
    val totalDays = period.totalDays

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MetricTile(
            label = "Promedio diario",
            value = formatBytes(average),
            caption = if (upcoming) "Aún no inicia" else "Día $elapsed de $totalDays",
            accent = Brand.Cyan,
            modifier = Modifier.weight(1f),
        )
        MetricTile(
            label = "Puedes usar",
            value = formatBytes(if (expired) 0L else dailyBudget(remaining, remainingDays)),
            caption = when {
                expired -> "Plan vencido"
                remaining <= 0L -> "Plan agotado"
                else -> "por día · ${daysLabel(remainingDays)}"
            },
            accent = Brand.Green,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun WeeklyChartCard(daily: List<DailyUsage>, today: LocalDate) {
    BrandCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Últimos 7 días", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Consumo móvil diario",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = formatBytes(daily.sumOf { it.totalBytes }),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LegendDot(brush = Brush.horizontalGradient(Brand.AccentGradient), label = "Al plan")
            Spacer(Modifier.width(14.dp))
            LegendDot(
                brush = Brush.horizontalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                    ),
                ),
                label = "Ilimitadas",
            )
        }
        Spacer(Modifier.height(16.dp))
        if (daily.all { it.totalBytes == 0L }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Aún no hay consumo móvil en los últimos 7 días.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            val maxTotal = daily.maxOf { it.totalBytes }.coerceAtLeast(1L)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                daily.forEach { day ->
                    DayBar(day = day, maxTotal = maxTotal, isToday = day.date == today)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(brush: Brush, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(brush),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RowScope.DayBar(
    day: DailyUsage,
    maxTotal: Long,
    isToday: Boolean,
) {
    val scale = 92f / maxTotal.toFloat()
    val hasBillable = day.billableBytes > 0L
    val hasUnlimited = day.unlimitedBytes > 0L
    val billableHeight = if (hasBillable) maxOf(3f, day.billableBytes * scale).dp else 0.dp
    val unlimitedHeight = if (hasUnlimited) maxOf(3f, day.unlimitedBytes * scale).dp else 0.dp
    val unlimitedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)

    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(96.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                if (!hasBillable && !hasUnlimited) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
                if (hasUnlimited) {
                    Box(
                        Modifier
                            .width(16.dp)
                            .height(unlimitedHeight)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 6.dp,
                                    topEnd = 6.dp,
                                    bottomStart = if (hasBillable) 0.dp else 6.dp,
                                    bottomEnd = if (hasBillable) 0.dp else 6.dp,
                                ),
                            )
                            .background(unlimitedColor),
                    )
                }
                if (hasUnlimited && hasBillable) {
                    Spacer(Modifier.height(2.dp))
                }
                if (hasBillable) {
                    Box(
                        Modifier
                            .width(16.dp)
                            .height(billableHeight)
                            .clip(
                                RoundedCornerShape(
                                    topStart = if (hasUnlimited) 2.dp else 6.dp,
                                    topEnd = if (hasUnlimited) 2.dp else 6.dp,
                                    bottomStart = 6.dp,
                                    bottomEnd = 6.dp,
                                ),
                            )
                            .background(Brush.verticalGradient(Brand.AccentGradient)),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = weekdayInitial(day.date),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TopAppsCard(
    dashboard: DashboardData,
    includesUnlimited: Boolean,
    onSeeAllApps: () -> Unit,
) {
    val topApps = (if (includesUnlimited) dashboard.apps else dashboard.apps.filterNot { it.excluded }).take(4)
    val totalBasis = if (includesUnlimited) dashboard.totalBytes else dashboard.billableBytes
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionTitle(
            title = "Apps que más consumen",
            actionLabel = "Ver todas",
            onAction = onSeeAllApps,
        )
        if (topApps.isEmpty()) {
            EmptyStateCard(
                title = if (includesUnlimited) "Sin consumo móvil" else "Sin consumo al plan",
                body = if (includesUnlimited) {
                    "Cuando uses datos móviles verás aquí qué apps consumen más."
                } else {
                    "Cuando uses datos móviles verás aquí qué apps consumen tus GB."
                },
            )
        } else {
            BrandCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                val maxBytes = topApps.first().bytes.coerceAtLeast(1L)
                topApps.forEachIndexed { index, app ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                    }
                    AppUsageRow(
                        app = app,
                        totalBillable = totalBasis,
                        maxBytes = maxBytes,
                        shareNoun = if (includesUnlimited) "del total consumido" else "de tu consumo al plan",
                        excludedNote = if (includesUnlimited) "Ilimitada · incluida en el total" else "No descuenta de tu plan",
                    )
                }
                if (dashboard.excludedBytes > 0L) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (includesUnlimited) "Ilimitadas incluidas en el total" else "Ahorro ilimitado (no cuenta para tu plan)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = formatBytes(dashboard.excludedBytes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
        }
    }
}
