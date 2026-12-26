@file:Suppress("DEPRECATION")

package com.datagasto.app.data

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import com.datagasto.app.util.PlanPeriod
import com.datagasto.app.util.billableBytes
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

class UsageRepository(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val appOps: AppOpsManager = appContext.getSystemService(AppOpsManager::class.java)
    private val networkStatsManager: NetworkStatsManager =
        appContext.getSystemService(NetworkStatsManager::class.java)
    private val metaCache = ConcurrentHashMap<String, AppMeta>()

    private data class AppMeta(val label: String, val icon: ImageBitmap?)
    private data class UidIdentity(
        val key: String,
        val label: String,
        val packageName: String?,
        val icon: ImageBitmap?,
        val excluded: Boolean,
    )
    private class Aggregate(val identity: UidIdentity, var bytes: Long)
    private data class RawTraffic(val rxBytes: Long, val txBytes: Long)

    /** El permiso de "Acceso de uso" es un app-op especial que el usuario concede en Ajustes. */
    fun hasUsageAccess(): Boolean {
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            appContext.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun loadDashboard(
        config: PlanConfig,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): DashboardData {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val period = config.period ?: fallbackPeriod(today)
        val apps = loadPeriodApps(period, now, zone, config.excludedPackages)
        val total = apps.sumOf { it.bytes }
        val excluded = apps.filter { it.excluded }.sumOf { it.bytes }
        return DashboardData(
            period = period,
            today = today,
            apps = apps,
            totalBytes = total,
            billableBytes = billableBytes(total, excluded),
            excludedBytes = excluded,
            daily = loadDaily(period, today, now, zone, config.excludedPackages),
        )
    }

    fun loadRange(
        config: PlanConfig,
        range: UsageRange,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): RangeUsage {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val period = config.period
        val (startDate, endDate) = when (range) {
            UsageRange.TODAY -> today to today
            UsageRange.WEEK -> today.minusDays(6) to today
            UsageRange.CYCLE -> {
                val planPeriod = period ?: fallbackPeriod(today)
                planPeriod.start to planPeriod.endInclusive
            }
        }
        val startMillis = startOfDayMillis(startDate, zone)
        val endMillis = minOf(now, startOfDayMillis(endDate.plusDays(1), zone))
        val apps = if (endMillis > startMillis) {
            aggregate(queryMobilePerUid(startMillis, endMillis), config.excludedPackages)
        } else {
            emptyList()
        }
        val total = apps.sumOf { it.bytes }
        val excluded = apps.filter { it.excluded }.sumOf { it.bytes }
        return RangeUsage(
            range = range,
            startDate = startDate,
            endDate = endDate,
            apps = apps,
            totalBytes = total,
            billableBytes = billableBytes(total, excluded),
            excludedBytes = excluded,
        )
    }

    fun unlimitedAppInfo(candidate: UnlimitedCandidate): UnlimitedAppInfo {
        val installed = appInstalled(candidate.packageName)
        val meta = if (installed) appMeta(candidate.packageName, candidate.fallbackLabel) else null
        return UnlimitedAppInfo(
            packageName = candidate.packageName,
            label = meta?.label ?: candidate.fallbackLabel,
            installed = installed,
            icon = meta?.icon,
        )
    }

    /** Datos crudos por UID para exportar y comparar con la facturación del operador. */
    fun buildRawExport(
        config: PlanConfig,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): RawConsumptionExport {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val period = config.period ?: fallbackPeriod(today)
        val ranges = listOf(
            RawPeriodRange(
                key = "plan",
                title = "Plan",
                start = startOfDayMillis(period.start, zone),
                end = minOf(now, startOfDayMillis(period.endExclusive, zone)),
            ),
            RawPeriodRange(
                key = "hoy",
                title = "Hoy",
                start = startOfDayMillis(today, zone),
                end = now,
            ),
            RawPeriodRange(
                key = "7dias",
                title = "Últimos 7 días",
                start = startOfDayMillis(today.minusDays(6), zone),
                end = now,
            ),
        )
        val periods = ranges.map { range ->
            val rows = if (range.end > range.start) {
                rawRows(queryMobileRaw(range.start, range.end), config.excludedPackages)
            } else {
                emptyList()
            }
            RawPeriodUsage(range.key, range.title, range.start, range.end, rows)
        }
        return RawConsumptionExport(generatedAt = now, zone = zone, periods = periods)
    }

    fun writeExportCsv(csv: String): File {
        val dir = File(appContext.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "Datagasto-consumo.csv")
        file.writeText(csv, Charsets.UTF_8)
        return file
    }

    fun shareExportCsv(file: File): Boolean {
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Consumo Datagasto")
            clipData = ClipData.newUri(appContext.contentResolver, "Consumo Datagasto", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Compartir consumo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { appContext.startActivity(chooser) }.isSuccess
    }

    private fun appInstalled(packageName: String): Boolean = try {
        packageManager.getApplicationInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun loadPeriodApps(
        period: PlanPeriod,
        now: Long,
        zone: ZoneId,
        excludedPackages: Set<String>,
    ): List<AppUsage> {
        val start = startOfDayMillis(period.start, zone)
        val end = minOf(now, startOfDayMillis(period.endExclusive, zone))
        return if (end > start) {
            aggregate(queryMobilePerUid(start, end), excludedPackages)
        } else {
            emptyList()
        }
    }

    /** Sin plan configurado, Inicio y la pestaña Apps muestran los últimos 30 días. */
    private fun fallbackPeriod(today: LocalDate): PlanPeriod =
        PlanPeriod(today.minusDays(29), today)

    private fun loadDaily(
        period: PlanPeriod,
        today: LocalDate,
        now: Long,
        zone: ZoneId,
        excludedPackages: Set<String>,
    ): List<DailyUsage> {
        // Si el plan venció, el gráfico muestra sus últimos 7 días; si sigue vigente, hasta hoy.
        val endDate = if (today < period.start) today else minOf(today, period.endInclusive)
        val periodStart = startOfDayMillis(period.start, zone)
        val periodEndExclusive = startOfDayMillis(period.endExclusive, zone)
        return (6 downTo 0).map { daysAgo ->
            val day = endDate.minusDays(daysAgo.toLong())
            val start = maxOf(startOfDayMillis(day, zone), periodStart)
            val end = minOf(startOfDayMillis(day.plusDays(1), zone), periodEndExclusive, now)
            val apps = if (end > start) {
                aggregate(queryMobilePerUid(start, end), excludedPackages)
            } else {
                emptyList()
            }
            val excluded = apps.filter { it.excluded }.sumOf { it.bytes }
            val total = apps.sumOf { it.bytes }
            DailyUsage(day, billableBytes(total, excluded), excluded)
        }
    }

    /**
     * Resumen de tráfico móvil por UID en [startMillis, endMillis).
     * Se pasa subscriberId = null para incluir todas las redes móviles (SIM física y eSIM).
     */
    private fun queryMobileRaw(startMillis: Long, endMillis: Long): Map<Int, RawTraffic> {
        if (endMillis <= startMillis) return emptyMap()
        val stats = networkStatsManager.querySummary(
            ConnectivityManager.TYPE_MOBILE,
            null,
            startMillis,
            endMillis,
        ) ?: throw IllegalStateException("Android no devolvió estadísticas de red")
        val result = HashMap<Int, RawTraffic>()
        try {
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                if (!stats.getNextBucket(bucket)) break
                val rx = bucket.rxBytes.coerceAtLeast(0L)
                val tx = bucket.txBytes.coerceAtLeast(0L)
                if (rx + tx > 0L) {
                    val existing = result[bucket.uid]
                    result[bucket.uid] = if (existing == null) {
                        RawTraffic(rx, tx)
                    } else {
                        RawTraffic(existing.rxBytes + rx, existing.txBytes + tx)
                    }
                }
            }
        } finally {
            stats.close()
        }
        return result
    }

    private fun queryMobilePerUid(startMillis: Long, endMillis: Long): Map<Int, Long> =
        queryMobileRaw(startMillis, endMillis).mapValues { it.value.rxBytes + it.value.txBytes }

    private fun rawRows(uidTraffic: Map<Int, RawTraffic>, excludedPackages: Set<String>): List<RawUidUsage> =
        uidTraffic.map { (uid, traffic) ->
            val packages = packageManager.getPackagesForUid(uid)?.toList().orEmpty()
            val identity = identityForUid(uid, excludedPackages)
            RawUidUsage(
                uid = uid,
                packages = packages,
                label = identity.label,
                rxBytes = traffic.rxBytes,
                txBytes = traffic.txBytes,
                excluded = identity.excluded,
            )
        }.sortedWith(compareByDescending<RawUidUsage> { it.totalBytes }.thenBy { it.label.lowercase() })

    private fun aggregate(uidBytes: Map<Int, Long>, excludedPackages: Set<String>): List<AppUsage> {
        val aggregates = LinkedHashMap<String, Aggregate>()
        for ((uid, bytes) in uidBytes) {
            if (bytes <= 0L) continue
            val identity = identityForUid(uid, excludedPackages)
            val existing = aggregates[identity.key]
            if (existing == null) {
                aggregates[identity.key] = Aggregate(identity, bytes)
            } else {
                existing.bytes += bytes
            }
        }
        return aggregates.values
            .map { AppUsage(it.identity.key, it.identity.label, it.identity.packageName, it.identity.icon, it.bytes, it.identity.excluded) }
            .sortedWith(compareByDescending<AppUsage> { it.bytes }.thenBy { it.label.lowercase() })
    }

    private fun identityForUid(uid: Int, excludedPackages: Set<String>): UidIdentity {
        if (uid == NetworkStats.Bucket.UID_TETHERING) {
            return UidIdentity("__tethering__", "Anclaje y zona Wi-Fi", null, null, false)
        }
        if (uid == NetworkStats.Bucket.UID_REMOVED) {
            return UidIdentity("__removed__", "Apps desinstaladas", null, null, false)
        }
        val packages = packageManager.getPackagesForUid(uid)?.toList().orEmpty()
        if (packages.isNotEmpty()) {
            val excludedPackage = packages.firstOrNull { it in excludedPackages }
            val displayPackage = excludedPackage ?: pickDisplayPackage(packages)
            val meta = appMeta(displayPackage, null)
            return UidIdentity(
                key = displayPackage,
                label = meta?.label ?: displayPackage,
                packageName = displayPackage,
                icon = meta?.icon,
                excluded = excludedPackage != null,
            )
        }
        return if (uid == Process.SYSTEM_UID) {
            UidIdentity("__android__", "Sistema Android", null, null, false)
        } else {
            UidIdentity("__system__", "Servicios del sistema", null, null, false)
        }
    }

    private fun pickDisplayPackage(packages: List<String>): String =
        packages.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null } ?: packages.first()

    /** Devuelve null si el paquete no está instalado. */
    private fun appMeta(packageName: String, fallbackLabel: String?): AppMeta? {
        metaCache[packageName]?.let { return it }
        val meta = try {
            val info = packageManager.getApplicationInfo(packageName, 0)
            val label = packageManager.getApplicationLabel(info).toString()
            val icon = runCatching {
                packageManager.getApplicationIcon(info).toBitmap(128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
            }.getOrNull()
            AppMeta(label, icon)
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        } catch (_: Exception) {
            AppMeta(fallbackLabel ?: packageName, null)
        }
        metaCache[packageName] = meta
        return meta
    }

    private fun startOfDayMillis(date: LocalDate, zone: ZoneId): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    private data class RawPeriodRange(val key: String, val title: String, val start: Long, val end: Long)
}
