package com.example.musaproject.util

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

private val polish = Locale.forLanguageTag("pl-PL")

fun formatMoney(cents: Long): String =
    NumberFormat.getCurrencyInstance(polish).format(BigDecimal(cents).movePointLeft(2))

fun centsToInput(cents: Long): String = BigDecimal(cents).movePointLeft(2).toPlainString()

fun YearMonth.displayName(): String =
    format(DateTimeFormatter.ofPattern("LLLL yyyy", polish)).replaceFirstChar { it.titlecase(polish) }

fun LocalDate.displayName(): String = format(DateTimeFormatter.ofPattern("d MMM yyyy", polish))

suspend fun <T> runCatchingSuspend(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
