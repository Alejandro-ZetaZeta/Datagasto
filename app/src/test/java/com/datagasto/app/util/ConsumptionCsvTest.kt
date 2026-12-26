package com.datagasto.app.util

import com.datagasto.app.data.PlanConfig
import com.datagasto.app.data.RawConsumptionExport
import com.datagasto.app.data.RawPeriodUsage
import com.datagasto.app.data.RawUidUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ConsumptionCsvTest {

    @Test
    fun csvEscape_quotesCommasQuotesAndNewlines() {
        assertEquals("Chrome", csvEscape("Chrome"))
        assertEquals("\"WhatsApp, Business\"", csvEscape("WhatsApp, Business"))
        assertEquals("\"App \"\"rara\"\"\"", csvEscape("App \"rara\""))
        assertEquals("dos lineas", csvEscape("dos\nlineas"))
    }

    @Test
    fun buildRawConsumptionCsv_includesSummaryAndRawRows() {
        val config = PlanConfig(
            allowanceBytes = 12L * GIB,
            planStart = LocalDate.of(2026, 12, 14),
            planEnd = LocalDate.of(2027, 1, 13),
            excludedPackages = setOf("com.whatsapp"),
        )
        val rows = listOf(
            RawUidUsage(10001, listOf("com.whatsapp"), "WhatsApp, \"Business\"", 100L, 50L, excluded = true),
            RawUidUsage(10002, listOf("com.android.chrome"), "Chrome", 200L, 100L, excluded = false),
        )
        val export = RawConsumptionExport(
            generatedAt = Instant.parse("2026-12-26T05:00:00Z").toEpochMilli(),
            zone = ZoneOffset.UTC,
            periods = listOf(
                RawPeriodUsage("plan", "Plan", 0L, 1L, rows),
            ),
        )

        val csv = buildRawConsumptionCsv(export, config, "1.3.0", "Pixel 8 · Android 15")
        assertTrue(csv.contains("# Plan: total=450 B (450 B) | al_plan=300 B (300 B) | ilimitadas=150 B (150 B)"))
        assertTrue(csv.contains("periodo,uid,paquetes,app,rx_bytes,tx_bytes,total_bytes,ilimitada,cuenta_para_plan"))
        assertTrue(csv.contains("plan,10001,com.whatsapp,\"WhatsApp, \"\"Business\"\"\",100,50,150,true,false"))
        assertTrue(csv.contains("plan,10002,com.android.chrome,Chrome,200,100,300,false,true"))
    }
}
