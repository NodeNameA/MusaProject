package com.example.musaproject

import com.example.musaproject.data.local.TransactionEntity
import com.example.musaproject.data.local.TransactionType
import com.example.musaproject.data.local.TransactionWithCategory
import com.example.musaproject.util.CsvExporter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CsvExporterTest {

    private fun item(type: TransactionType, cents: Long, category: String, note: String) =
        TransactionWithCategory(
            TransactionEntity(1, type, cents, 1, LocalDate.of(2026, 12, 14).toEpochDay(), note),
            category,
        )

    @Test
    fun `builds header and rows with polish decimal separator`() {
        val csv = CsvExporter.build(listOf(item(TransactionType.EXPENSE, 4550, "Jedzenie", "obiad")))
        assertEquals("Data;Typ;Kategoria;Kwota;Notatka\r\n2026-12-14;Wydatek;Jedzenie;45,50;obiad\r\n", csv)
    }

    @Test
    fun `quotes separators and neutralises formulas`() {
        assertEquals("\"a;b\"", CsvExporter.escape("a;b"))
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escape("say \"hi\""))
        assertEquals("'=SUM(A1)", CsvExporter.escape("=SUM(A1)"))
    }
}
