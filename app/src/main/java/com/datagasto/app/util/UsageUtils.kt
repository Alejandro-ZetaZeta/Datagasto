package com.datagasto.app.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val KIB = 1024L
const val MIB = 1024L * 1024L
const val GIB = 1024L * 1024L * 1024L

private val ES: Locale = Locale.forLanguageTag("es-EC")
private val MONTHS_ES = arrayOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

/** Formatea bytes en KB/MB/GB con separador decimal español. */
fun formatBytes(bytes: Long): String {
    val b = bytes.coerceAtLeast(0L)
    return when {
        b >= GIB -> {
            val gb = b.toDouble() / GIB
            val pattern = when {
                gb >= 100 -> "%.0f GB"
                gb >= 10 -> "%.1f GB"
                else -> "%.2f GB"
            }
            String.format(ES, pattern, gb)
        }
        b >= MIB -> {
            val mb = b.toDouble() / MIB
            String.format(ES, if (mb >= 100) "%.0f MB" else "%.1f MB", mb)
        }
        b >= KIB -> String.format(ES, "%.0f KB", b.toDouble() / KIB)
        b > 0L -> "$b B"
        else -> "0 KB"
    }
}

private fun gbText(bytes: Long, decimals: Int): String =
    BigDecimal.valueOf(bytes.coerceAtLeast(0L))
        .divide(BigDecimal.valueOf(GIB), decimals, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
        .replace('.', ',')

/** Formatea una cantidad de GB sin ceros decimales innecesarios, p. ej. "20 GB" o "12,5 GB". */
fun formatGb(bytes: Long): String = "${gbText(bytes, 2)} GB"

/** Texto editable para el diálogo de plan; conserva hasta 4 decimales para no alterar planes pequeños. */
fun bytesToGbInput(bytes: Long): String = gbText(bytes, 4)

/** Acepta coma o punto decimal. Devuelve null si no es un número válido entre 0 y 100 000 GB. */
fun parseGbToBytes(text: String): Long? {
    val normalized = text.trim().replace(',', '.')
    if (normalized.isEmpty() || normalized.count { it == '.' } > 1) return null
    val gb = normalized.toDoubleOrNull() ?: return null
    if (!gb.isFinite() || gb <= 0.0 || gb > 100_000.0) return null
    return (gb * GIB).roundToLong()
}

/**
 * Vigencia concreta de un paquete Tigo: desde [start] hasta [endInclusive] (ambos días completos,
 * hora local). Es independiente del mes calendario; p. ej. 14 dic 2026 – 13 ene 2027 = 31 días.
 */
data class PlanPeriod(val start: LocalDate, val endInclusive: LocalDate) {
    init {
        require(!endInclusive.isBefore(start)) { "El vencimiento no puede ser anterior al inicio" }
    }

    val endExclusive: LocalDate get() = endInclusive.plusDays(1)
    val totalDays: Int get() = ChronoUnit.DAYS.between(start, endExclusive).toInt()

    fun isExpired(today: LocalDate): Boolean = today > endInclusive
    fun isUpcoming(today: LocalDate): Boolean = today < start
    fun isActive(today: LocalDate): Boolean = !isExpired(today) && !isUpcoming(today)

    /** Días transcurridos contando hoy; 0 si el plan aún no inicia y totalDays si ya venció. */
    fun elapsedDays(today: LocalDate): Int = when {
        today < start -> 0
        today > endInclusive -> totalDays
        else -> (ChronoUnit.DAYS.between(start, today).toInt() + 1).coerceIn(1, totalDays)
    }

    /** Días que quedan contando hoy; totalDays si aún no inicia y 0 si ya venció. */
    fun remainingDays(today: LocalDate): Int = when {
        today < start -> totalDays
        today > endInclusive -> 0
        else -> (ChronoUnit.DAYS.between(today, endInclusive).toInt() + 1).coerceIn(1, totalDays)
    }
}

/**
 * Período mensual que usaba la versión 1.0 (día de inicio 1..31, ajustado al último día del mes).
 * Se conserva solo para migrar las preferencias existentes a [PlanPeriod] sin perder su ventana.
 */
fun legacyMonthlyPeriod(date: LocalDate, startDay: Int): PlanPeriod {
    val day = startDay.coerceIn(1, 31)
    val thisMonth = YearMonth.from(date)
    val thisStart = thisMonth.atDay(minOf(day, thisMonth.lengthOfMonth()))
    return if (date >= thisStart) {
        val nextMonth = thisMonth.plusMonths(1)
        PlanPeriod(thisStart, nextMonth.atDay(minOf(day, nextMonth.lengthOfMonth())).minusDays(1))
    } else {
        val prevMonth = thisMonth.minusMonths(1)
        PlanPeriod(prevMonth.atDay(minOf(day, prevMonth.lengthOfMonth())), thisStart.minusDays(1))
    }
}

fun formatShortDate(date: LocalDate, includeYear: Boolean = false): String {
    val base = "${date.dayOfMonth} ${MONTHS_ES[date.monthValue - 1]}"
    return if (includeYear) "$base ${date.year}" else base
}

fun formatFullDate(date: LocalDate): String = formatShortDate(date, includeYear = true)

fun formatDateRange(start: LocalDate, endInclusive: LocalDate, referenceYear: Int? = null): String {
    val withYear = start.year != endInclusive.year || (referenceYear != null && referenceYear != endInclusive.year)
    return "${formatShortDate(start, withYear)} – ${formatShortDate(endInclusive, withYear)}"
}

fun weekdayInitial(date: LocalDate): String = when (date.dayOfWeek) {
    DayOfWeek.MONDAY -> "L"
    DayOfWeek.TUESDAY -> "M"
    DayOfWeek.WEDNESDAY -> "X"
    DayOfWeek.THURSDAY -> "J"
    DayOfWeek.FRIDAY -> "V"
    DayOfWeek.SATURDAY -> "S"
    DayOfWeek.SUNDAY -> "D"
}

fun billableBytes(totalBytes: Long, excludedBytes: Long): Long =
    (totalBytes - excludedBytes).coerceAtLeast(0L)

fun usageFraction(usedBytes: Long, allowanceBytes: Long): Float {
    if (allowanceBytes <= 0L) return 0f
    return (usedBytes.toDouble() / allowanceBytes.toDouble()).coerceIn(0.0, 1.0).toFloat()
}

fun dailyAverage(usedBytes: Long, elapsedDays: Int): Long =
    if (elapsedDays <= 0) usedBytes else usedBytes / elapsedDays

fun dailyBudget(remainingBytes: Long, remainingDays: Int): Long =
    if (remainingBytes <= 0L) 0L else remainingBytes / remainingDays.coerceAtLeast(1)

fun percentOf(part: Long, total: Long): Int =
    if (total <= 0L) 0 else ((part.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)

/** Porcentaje del plan usado; no se limita a 100 para poder mostrar el exceso. */
fun usagePercent(usedBytes: Long, allowanceBytes: Long): Int =
    if (allowanceBytes <= 0L) 0
    else ((usedBytes.toDouble() / allowanceBytes.toDouble()) * 100.0).roundToInt().coerceAtLeast(0)

fun daysLabel(days: Int): String = if (days == 1) "1 día" else "$days días"
