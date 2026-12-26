package com.datagasto.app.data

import androidx.compose.ui.graphics.ImageBitmap
import com.datagasto.app.util.PlanPeriod
import java.time.LocalDate

const val WHATSAPP_PACKAGE = "com.whatsapp"
const val SPOTIFY_PACKAGE = "com.spotify.music"

data class UnlimitedCandidate(val packageName: String, val fallbackLabel: String)

val UNLIMITED_CANDIDATES = listOf(
    UnlimitedCandidate(WHATSAPP_PACKAGE, "WhatsApp"),
    UnlimitedCandidate(SPOTIFY_PACKAGE, "Spotify"),
)

data class PlanConfig(
    val allowanceBytes: Long = 0L,
    val planStart: LocalDate? = null,
    val planEnd: LocalDate? = null,
    val excludedPackages: Set<String> = setOf(WHATSAPP_PACKAGE, SPOTIFY_PACKAGE),
) {
    val period: PlanPeriod?
        get() = if (planStart != null && planEnd != null && !planEnd.isBefore(planStart)) {
            PlanPeriod(planStart, planEnd)
        } else {
            null
        }

    val isConfigured: Boolean get() = allowanceBytes > 0L && period != null
}

/** Cómo se cuenta el tráfico de las apps ilimitadas al calcular el saldo del plan. */
enum class UsageMode(val label: String) {
    PLAN("Sin ilimitadas"),
    TOTAL("Con ilimitadas"),
}

data class AppUsage(
    val key: String,
    val label: String,
    val packageName: String?,
    val icon: ImageBitmap?,
    val bytes: Long,
    val excluded: Boolean,
)

data class DailyUsage(
    val date: LocalDate,
    val billableBytes: Long,
    val unlimitedBytes: Long,
) {
    val totalBytes: Long get() = billableBytes + unlimitedBytes
}

enum class UsageRange(val label: String) {
    TODAY("Hoy"),
    WEEK("7 días"),
    CYCLE("Plan"),
}

data class RangeUsage(
    val range: UsageRange,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val apps: List<AppUsage>,
    val totalBytes: Long,
    val billableBytes: Long,
    val excludedBytes: Long,
)

data class DashboardData(
    val period: PlanPeriod,
    val today: LocalDate,
    val apps: List<AppUsage>,
    val totalBytes: Long,
    val billableBytes: Long,
    val excludedBytes: Long,
    val daily: List<DailyUsage>,
)

data class UnlimitedAppInfo(
    val packageName: String,
    val label: String,
    val installed: Boolean,
    val icon: ImageBitmap?,
)
