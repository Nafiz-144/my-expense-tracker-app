package com.nafiz.expensetracker

import com.nafiz.expensetracker.core.common.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyUtilsTest {

    @Test
    fun parseTakaToPaisa_validInputs_returnsIntegerPaisa() {
        assertEquals(50000L, CurrencyUtils.parseTakaToPaisa("500"))
        assertEquals(125050L, CurrencyUtils.parseTakaToPaisa("1,250.50"))
        assertEquals(9905L, CurrencyUtils.parseTakaToPaisa("৳99.05"))
        assertEquals(10010L, CurrencyUtils.parseTakaToPaisa("100.1"))
    }

    @Test
    fun parseTakaToPaisa_invalidOrZero_returnsNull() {
        assertNull(CurrencyUtils.parseTakaToPaisa("0"))
        assertNull(CurrencyUtils.parseTakaToPaisa("-50"))
        assertNull(CurrencyUtils.parseTakaToPaisa("abc"))
        assertNull(CurrencyUtils.parseTakaToPaisa("12.345"))
    }

    @Test
    fun formatBDT_formatsPositiveNegativeAndCompact() {
        assertEquals("৳1,250", CurrencyUtils.formatBDT(125000L))
        assertEquals("৳1,250.50", CurrencyUtils.formatBDT(125050L))
        assertEquals("-৳500", CurrencyUtils.formatBDT(-50000L))
        assertEquals("+৳500", CurrencyUtils.formatBDT(50000L, includeSign = true))
        assertEquals("৳1.5L", CurrencyUtils.formatBDT(15000000L, compact = true))
    }

    @Test
    fun paisaToTakaInput_formatsCleanly() {
        assertEquals("500", CurrencyUtils.paisaToTakaInput(50000L))
        assertEquals("125.05", CurrencyUtils.paisaToTakaInput(12505L))
    }
}
