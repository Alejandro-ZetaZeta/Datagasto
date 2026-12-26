package com.datagasto.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datagasto.app.BuildConfig
import com.datagasto.app.data.PlanConfig
import com.datagasto.app.data.UnlimitedAppInfo
import com.datagasto.app.data.UpdateState
import com.datagasto.app.util.daysLabel
import com.datagasto.app.util.formatBytes
import com.datagasto.app.util.formatFullDate
import com.datagasto.app.util.formatGb
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onEditPlan: () -> Unit,
    onResetPlanToday: () -> Unit,
    onToggleExcluded: (String, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onExportConsumption: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Ajustes",
                subtitle = "Personaliza tu plan y tus apps ilimitadas",
                refreshing = state.refreshing,
                onRefresh = onRefresh,
            )
        }
        item(key = "appearance-label") { SectionLabel("Apariencia") }
        item(key = "appearance") {
            AppearanceCard(darkTheme = state.darkTheme, onDarkThemeChange = onDarkThemeChange)
        }
        item(key = "plan-label") { SectionLabel("Plan Tigo") }
        item(key = "plan") {
            PlanCard(
                config = state.config,
                onEditPlan = onEditPlan,
                onResetPlanToday = onResetPlanToday,
            )
        }
        item(key = "unlimited-label") { SectionLabel("Apps que no descuentan") }
        item(key = "unlimited-help") {
            Text(
                "Su consumo se muestra aparte y no se resta de tus GB. En Inicio puedes verlo «Sin ilimitadas» " +
                    "o «Con ilimitadas» para comparar con Tigo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        item(key = "unlimited") {
            UnlimitedAppsCard(
                apps = state.unlimitedApps,
                excludedPackages = state.config.excludedPackages,
                onToggle = onToggleExcluded,
            )
        }
        item(key = "access-label") { SectionLabel("Acceso y privacidad") }
        item(key = "access") {
            AccessCard(hasAccess = state.hasUsageAccess, onOpenSettings = onOpenSettings)
        }
        item(key = "privacy") { PrivacyCard() }
        item(key = "export-label") { SectionLabel("Datos") }
        item(key = "export") {
            ExportCard(exporting = state.exporting, onExport = onExportConsumption)
        }
        item(key = "update-label") { SectionLabel("Actualizaciones") }
        item(key = "update") {
            UpdateCard(
                updateState = state.updateState,
                onCheck = onCheckForUpdates,
                onDownload = onDownloadUpdate,
                onInstall = onInstallUpdate,
            )
        }
        item(key = "about") { AboutFooter() }
    }
}

@Composable
private fun IconBadge(icon: ImageVector, contentDescription: String? = null, tint: Color = MaterialTheme.colorScheme.primary, container: Color = MaterialTheme.colorScheme.primaryContainer) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun PlanCard(
    config: PlanConfig,
    onEditPlan: () -> Unit,
    onResetPlanToday: () -> Unit,
) {
    val today = LocalDate.now()
    val period = config.period
    BrandCard(contentPadding = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEditPlan)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(Icons.Rounded.Star)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Datos del plan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (config.isConfigured) formatGb(config.allowanceBytes) else "Sin configurar",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Total comprado para tu plan o bolsa Tigo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Editar plan",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEditPlan)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(Icons.Rounded.DateRange)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Vigencia del plan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (period != null) {
                        "Del ${formatFullDate(period.start)} al ${formatFullDate(period.endInclusive)}"
                    } else {
                        "Sin fechas configuradas"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        period == null -> "Elige el inicio y el vencimiento de tu paquete."
                        period.isExpired(today) -> "Vencido el ${formatFullDate(period.endInclusive)} · ${daysLabel(period.totalDays)}"
                        period.isUpcoming(today) -> "Inicia el ${formatFullDate(period.start)} · ${daysLabel(period.totalDays)}"
                        else -> "Vigente · quedan ${daysLabel(period.remainingDays(today))}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        period?.isExpired(today) == true -> MaterialTheme.colorScheme.error
                        period?.isActive(today) == true -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Cambiar vigencia",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("¿Compraste un paquete hoy?", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Inicia hoy y vence en 30 días; conserva tus GB y apps ilimitadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onResetPlanToday) {
                Text("Reiniciar", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun UnlimitedAppsCard(
    apps: List<UnlimitedAppInfo>,
    excludedPackages: Set<String>,
    onToggle: (String, Boolean) -> Unit,
) {
    BrandCard(contentPadding = PaddingValues(vertical = 4.dp)) {
        apps.forEachIndexed { index, app ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                )
            }
            val excluded = app.packageName in excludedPackages
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(icon = app.icon, label = app.label, size = 42.dp, excluded = excluded)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!app.installed) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    "No instalada",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (excluded) "Ilimitada: no descuenta de tus GB" else "Cuenta como consumo de tu plan",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (excluded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = excluded,
                    onCheckedChange = { onToggle(app.packageName, it) },
                )
            }
        }
    }
}

@Composable
private fun AccessCard(hasAccess: Boolean, onOpenSettings: () -> Unit) {
    BrandCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (hasAccess) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.errorContainer,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (hasAccess) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = if (hasAccess) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (hasAccess) "Acceso de uso activo" else "Acceso de uso pendiente",
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (hasAccess) "Datagasto puede leer el consumo móvil de cada app."
                    else "Actívalo para ver tu desglose de datos por app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onOpenSettings,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(if (hasAccess) "Abrir" else "Activar", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PrivacyCard() {
    BrandCard(contentPadding = PaddingValues(16.dp)) {
        PrivacyRow(
            icon = Icons.Rounded.Lock,
            title = "Solo lectura",
            body = "Datagasto lee las estadísticas de tráfico que Android guarda en tu teléfono. No modifica nada.",
        )
        Spacer(Modifier.height(14.dp))
        PrivacyRow(
            icon = Icons.Rounded.Info,
            title = "Sin VPN ni rastreo",
            body = "No usa VPN, cuentas ni anuncios. Solo se conecta a GitHub para comprobar e instalar actualizaciones.",
        )
        Spacer(Modifier.height(14.dp))
        PrivacyRow(
            icon = Icons.Rounded.Warning,
            title = "Consumo estimado",
            body = "Tu operador podría facturar distinto. Las apps ilimitadas se excluyen según tu configuración.",
        )
    }
}

@Composable
private fun PrivacyRow(icon: ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppearanceCard(darkTheme: Boolean, onDarkThemeChange: (Boolean) -> Unit) {
    BrandCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Settings)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Modo oscuro", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (darkTheme) "Fondo oscuro y texto claro activados."
                    else "Tema claro activado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = darkTheme,
                onCheckedChange = onDarkThemeChange,
            )
        }
    }
}

@Composable
private fun ExportCard(exporting: Boolean, onExport: () -> Unit) {
    BrandCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Share)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Exportar consumo", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Genera un CSV con el consumo móvil crudo por app y UID (plan, hoy y últimos 7 días) " +
                        "para comparar con Tigo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onExport,
            enabled = !exporting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (exporting) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(if (exporting) "Generando CSV…" else "Exportar CSV")
        }
    }
}

@Composable
private fun UpdateCard(
    updateState: UpdateState,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    BrandCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Refresh)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Actualizaciones", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Versión instalada: ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        when (updateState) {
            UpdateState.Idle -> FilledTonalButton(onClick = onCheck, modifier = Modifier.fillMaxWidth()) {
                Text("Buscar actualización")
            }
            UpdateState.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Buscando actualizaciones…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            UpdateState.UpToDate -> Column {
                Text(
                    "Tienes la última versión disponible.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                TextButton(onClick = onCheck, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text("Comprobar de nuevo")
                }
            }
            is UpdateState.Available -> Column {
                Text(
                    "Nueva versión v${updateState.version} disponible",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (updateState.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = updateState.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = onDownload, modifier = Modifier.fillMaxWidth()) {
                    val size = updateState.asset.sizeBytes
                    Text(
                        if (size > 0L) "Descargar e instalar · ${formatBytes(size)}"
                        else "Descargar e instalar",
                    )
                }
            }
            is UpdateState.Downloading -> Column {
                Text(
                    "Descargando v${updateState.version}…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                val progress = updateState.progress
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (progress != null) "${(progress * 100).roundToInt()} %" else "Descargando…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            is UpdateState.ReadyToInstall -> Column {
                Text(
                    "v${updateState.version} descargada y lista para instalar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onInstall, modifier = Modifier.fillMaxWidth()) {
                    Text("Instalar actualización")
                }
            }
            is UpdateState.Failed -> Column {
                Text(
                    updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onCheck, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text("Reintentar")
                }
            }
        }
    }
}

@Composable
private fun AboutFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandLogo(size = 42.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Datagasto ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            "Tus datos, claros.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
