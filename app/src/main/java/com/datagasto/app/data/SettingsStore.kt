package com.datagasto.app.data

import android.content.Context
import androidx.core.content.edit
import com.datagasto.app.util.legacyMonthlyPeriod
import java.time.LocalDate

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("datagasto_settings", Context.MODE_PRIVATE)

    /** Null si el usuario nunca eligió tema; la app usa el tema del sistema. */
    fun loadDarkTheme(): Boolean? =
        if (prefs.contains(KEY_DARK_THEME)) prefs.getBoolean(KEY_DARK_THEME, false) else null

    fun saveDarkTheme(darkTheme: Boolean) {
        prefs.edit { putBoolean(KEY_DARK_THEME, darkTheme) }
    }

    fun load(): PlanConfig {
        val allowance = prefs.getLong(KEY_ALLOWANCE, 0L).coerceAtLeast(0L)
        val excluded = if (prefs.contains(KEY_EXCLUDED)) {
            prefs.getStringSet(KEY_EXCLUDED, emptySet()).orEmpty().toSet()
        } else {
            setOf(WHATSAPP_PACKAGE, SPOTIFY_PACKAGE)
        }

        var startEpochDay = prefs.getLong(KEY_PLAN_START, NO_DATE)
        var endEpochDay = prefs.getLong(KEY_PLAN_END, NO_DATE)
        var migrated = false
        if ((startEpochDay == NO_DATE || endEpochDay == NO_DATE) && allowance > 0L) {
            // Versión 1.0: solo guardaba el día de inicio mensual. Mantener su ventana actual.
            val legacyDay = prefs.getInt(KEY_LEGACY_START_DAY, 1).coerceIn(1, 31)
            val legacy = legacyMonthlyPeriod(LocalDate.now(), legacyDay)
            startEpochDay = legacy.start.toEpochDay()
            endEpochDay = legacy.endInclusive.toEpochDay()
            migrated = true
        }

        val start = startEpochDay.takeIf { it != NO_DATE }?.let { runCatching { LocalDate.ofEpochDay(it) }.getOrNull() }
        val end = endEpochDay.takeIf { it != NO_DATE }?.let { runCatching { LocalDate.ofEpochDay(it) }.getOrNull() }
        val hasValidDates = start != null && end != null && !end.isBefore(start)
        val config = PlanConfig(
            allowanceBytes = allowance,
            planStart = start.takeIf { hasValidDates },
            planEnd = end.takeIf { hasValidDates },
            excludedPackages = excluded,
        )
        if (migrated && config.planStart != null && config.planEnd != null) save(config)
        return config
    }

    fun save(config: PlanConfig) {
        prefs.edit {
            putLong(KEY_ALLOWANCE, config.allowanceBytes.coerceAtLeast(0L))
            putStringSet(KEY_EXCLUDED, config.excludedPackages.toSet())
            val start = config.planStart
            val end = config.planEnd
            if (start != null && end != null && !end.isBefore(start)) {
                putLong(KEY_PLAN_START, start.toEpochDay())
                putLong(KEY_PLAN_END, end.toEpochDay())
            } else {
                remove(KEY_PLAN_START)
                remove(KEY_PLAN_END)
            }
            remove(KEY_LEGACY_START_DAY)
        }
    }

    private companion object {
        const val NO_DATE = Long.MIN_VALUE
        const val KEY_ALLOWANCE = "allowance_bytes"
        const val KEY_EXCLUDED = "excluded_packages"
        const val KEY_PLAN_START = "plan_start_epoch_day"
        const val KEY_PLAN_END = "plan_end_epoch_day"
        const val KEY_LEGACY_START_DAY = "cycle_start_day"
        const val KEY_DARK_THEME = "dark_theme"
    }
}
