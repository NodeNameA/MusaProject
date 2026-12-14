package com.example.musaproject.util

import com.example.musaproject.data.local.TransactionType
import com.example.musaproject.data.local.TransactionWithCategory
import java.time.LocalDate

object CsvExporter {
    private const val SEPARATOR = ';'
    private val formulaPrefixes = setOf('=', '+', '-', '@')

    fun build(items: List<TransactionWithCategory>): String = buildString {
        append("Data;Typ;Kategoria;Kwota;Notatka\r\n")
        items.forEach { item ->
            val tx = item.transaction
            val type = if (tx.type == TransactionType.INCOME) "Przychód" else "Wydatek"
            appendLine(
                listOf(
                    LocalDate.ofEpochDay(tx.date).toString(),
                    type,
                    escape(item.categoryName),
                    centsToInput(tx.amountCents).replace('.', ','),
                    escape(tx.note),
                ).joinToString(SEPARATOR.toString()),
            )
        }
    }.replace("\r\n", "\n").replace("\n", "\r\n")

    /** Quotes the field and neutralises spreadsheet formula injection. */
    internal fun escape(value: String): String {
        val safe = if (value.isNotEmpty() && value.first() in formulaPrefixes) "'$value" else value
        val needsQuotes = safe.any { it == SEPARATOR || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }
}
