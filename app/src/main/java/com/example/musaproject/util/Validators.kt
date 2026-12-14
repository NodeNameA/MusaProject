package com.example.musaproject.util

import androidx.annotation.StringRes
import com.example.musaproject.R
import java.math.BigDecimal

sealed interface AmountResult {
    data class Valid(val cents: Long) : AmountResult
    data class Invalid(@StringRes val error: Int) : AmountResult
    data object Empty : AmountResult
}

object Validators {
    const val MAX_NOTE_LENGTH = 100
    const val MAX_CATEGORY_NAME_LENGTH = 30

    private val amountRegex = Regex("""^\d{1,9}([.,]\d{1,2})?$""")

    /** Blank input is a valid "no value" ([AmountResult.Empty]). */
    fun parseOptionalAmount(input: String): AmountResult =
        if (input.isBlank()) AmountResult.Empty else parseAmount(input)

    fun parseAmount(input: String): AmountResult {
        val text = input.trim()
        if (text.isEmpty()) return AmountResult.Invalid(R.string.error_amount_empty)
        if (!amountRegex.matches(text)) return AmountResult.Invalid(R.string.error_amount_invalid)
        val cents = BigDecimal(text.replace(',', '.')).movePointRight(2).toLong()
        if (cents <= 0) return AmountResult.Invalid(R.string.error_amount_positive)
        return AmountResult.Valid(cents)
    }

    /** Returns an error string resource or null when the name is valid. */
    @StringRes
    fun validateCategoryName(name: String, otherNames: List<String>): Int? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> R.string.error_category_name_empty
            trimmed.length > MAX_CATEGORY_NAME_LENGTH -> R.string.error_category_name_long
            otherNames.any { it.equals(trimmed, ignoreCase = true) } -> R.string.error_category_name_taken
            else -> null
        }
    }
}
