package com.robin.daytoday.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmiCalculatorTest {

    @Test
    fun zeroInterestSplitsPrincipalEqually() {
        val result = EmiCalculator.calculate(120_000L, 0.0, 12)
        assertNotNull(result)
        result!!
        assertEquals(10_000L, result.monthlyEmiMinor)
        assertEquals(0L, result.totalInterestMinor)
        assertEquals(120_000L, result.totalPayableMinor)
        assertEquals(12, result.installments.size)
        assertTrue(result.installments.all { it.principalMinor == 10_000L })
        assertEquals(0L, result.installments.last().remainingMinor)
    }

    @Test
    fun standardLoanMatchesFormulaAndClosesBalance() {
        // 10,000 at 12% per year for 12 months => EMI around 888.49
        val result = EmiCalculator.calculate(1_000_000L, 12.0, 12)
        assertNotNull(result)
        result!!
        assertEquals(88_849L, result.monthlyEmiMinor)
        assertEquals(10_000L, result.installments.first().interestMinor)
        assertEquals(0L, result.installments.last().remainingMinor)
        assertEquals(result.totalPayableMinor, result.installments.sumOf { it.paymentMinor })
        assertEquals(result.totalInterestMinor, result.installments.sumOf { it.interestMinor })
        assertEquals(result.principalMinor, result.installments.sumOf { it.principalMinor })
        assertEquals(
            result.principalMinor + result.totalInterestMinor,
            result.totalPayableMinor
        )
        assertTrue(result.totalInterestMinor > 0L)
    }

    @Test
    fun singleMonthLoanAddsOneMonthInterest() {
        val result = EmiCalculator.calculate(100_000L, 12.0, 1)
        assertNotNull(result)
        result!!
        assertEquals(100_000L, result.installments.single().principalMinor)
        assertEquals(1_000L, result.installments.single().interestMinor)
        assertEquals(101_000L, result.totalPayableMinor)
    }

    @Test
    fun invalidInputsReturnNull() {
        assertNull(EmiCalculator.calculate(0L, 10.0, 12))
        assertNull(EmiCalculator.calculate(100_000L, 10.0, 0))
        assertNull(EmiCalculator.calculate(100_000L, -1.0, 12))
        assertNull(EmiCalculator.calculate(100_000L, 150.0, 12))
        assertNull(EmiCalculator.calculate(100_000L, 10.0, EmiCalculator.MAX_MONTHS + 1))
    }
}
