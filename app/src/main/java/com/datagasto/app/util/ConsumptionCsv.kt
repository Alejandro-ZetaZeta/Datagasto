package com.datagasto.app.util

import com.datagasto.app.data.PlanConfig
import com.datagasto.app.data.RawConsumptionExport
import java.time.Instant
import java.time.format.DateTimeFormatter

fun csvEscape(value: String): String {
    val clean = value.replace('\r', ' ').replace('\n', ' ')
    return if (clean.any { it == ',' || it == '"' || it == ';' }) {
        "\"" + clean.replace("\"", "\"\"") + "\""
    } else {
        clean
    }
}

fun buildRawConsumptionCsv(
    export: RawConsumptionExport,
    config: PlanConfig,
    appVersion: String,
    device: String,
): String = buildString {
    val generated = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
        Instant.ofEpochMilli(export.generatedAt).atZone(export.zone),
    )
    appendLine("# Datagasto $appVersion - exportación de consumo")
    appendLine("# Generado: $generated")
    appendLine("# Dispositivo: ${device.replace('\n', ' ')}")
    val period = config.period
    if (period != null) {
        appendLine(
            "# Plan: ${formatGb(config.allowanceBytes)} | " +
                "${formatFullDate(period.start)} a ${formatFullDate(period.endInclusive)} | ${daysLabel(period.totalDays)}",
        )
    } else {
        appendLine("# Plan: sin configurar | ventana de últimos 30 días")
    }
    appendLine("# Apps ilimitadas: ${config.excludedPackages.sorted().joinToString(", ").ifEmpty { "ninguna" }}")
    for (p in export.periods) {
        appendLine(
            "# ${p.title}: total=${formatBytes(p.totalBytes)} (${p.totalBytes} B) | " +
                "al_plan=${formatBytes(p.billableBytes)} (${p.billableBytes} B) | " +
                "ilimitadas=${formatBytes(p.excludedBytes)} (${p.excludedBytes} B)",
        )
    }
    appendLine("periodo,uid,paquetes,app,rx_bytes,tx_bytes,total_bytes,ilimitada,cuenta_para_plan")
    for (p in export.periods) {
        for (row in p.rows) {
            append(p.key).append(',')
            append(row.uid).append(',')
            append(csvEscape(row.packages.joinToString(";"))).append(',')
            append(csvEscape(row.label)).append(',')
            append(row.rxBytes).append(',')
            append(row.txBytes).append(',')
            append(row.totalBytes).append(',')
            append(if (row.excluded) "true" else "false").append(',')
            append(if (row.excluded) "false" else "true")
            appendLine()
        }
    }
}
