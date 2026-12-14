package com.example.musaproject

import com.example.musaproject.util.AmountResult
import com.example.musaproject.util.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun `parses amounts with comma and dot`() {
        assertEquals(AmountResult.Valid(4550), Validators.parseAmount("45,50"))
        assertEquals(AmountResult.Valid(4550), Validators.parseAmount(" 45.5 "))
        assertEquals(AmountResult.Valid(1200), Validators.parseAmount("12"))
    }

    @Test
    fun `rejects empty, malformed and non-positive amounts`() {
        assertEquals(AmountResult.Invalid(R.string.error_amount_empty), Validators.parseAmount("  "))
        assertEquals(AmountResult.Invalid(R.string.error_amount_invalid), Validators.parseAmount("abc"))
        assertEquals(AmountResult.Invalid(R.string.error_amount_invalid), Validators.parseAmount("1,234"))
        assertEquals(AmountResult.Invalid(R.string.error_amount_invalid), Validators.parseAmount("-5"))
        assertEquals(AmountResult.Invalid(R.string.error_amount_positive), Validators.parseAmount("0,00"))
    }

    @Test
    fun `optional amount treats blank as empty`() {
        assertEquals(AmountResult.Empty, Validators.parseOptionalAmount(""))
        assertEquals(AmountResult.Valid(50000), Validators.parseOptionalAmount("500"))
        assertTrue(Validators.parseOptionalAmount("x") is AmountResult.Invalid)
    }

    @Test
    fun `validates category names`() {
        assertNull(Validators.validateCategoryName("Książki", listOf("Jedzenie")))
        assertEquals(R.string.error_category_name_empty, Validators.validateCategoryName("  ", emptyList()))
        assertEquals(R.string.error_category_name_long, Validators.validateCategoryName("a".repeat(31), emptyList()))
        assertEquals(R.string.error_category_name_taken, Validators.validateCategoryName("jedzenie", listOf("Jedzenie")))
    }
}
