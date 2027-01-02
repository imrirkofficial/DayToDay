package com.robin.daytoday.util

import kotlin.math.pow
import kotlin.math.roundToLong

/** One row of an EMI repayment schedule. All money values are in minor units. */
data class EmiInstallment(
    val number: Int,
    val paymentMinor: Long,
    val principalMinor: Long,
    val interestMinor: Long,
    val remainingMinor: Long
)

data class EmiResult(
    val principalMinor: Long,
    val annualRatePercent: Double,
    val months: Int,
    val monthlyEmiMinor: Long,
    val totalInterestMinor: Long,
    val totalPayableMinor: Long,
    val installments: List<EmiInstallment>
)

/**
 * Reducing-balance EMI (equated monthly installment) calculator.
 *
 * The standard formula is `P * r * (1 + r)^n / ((1 + r)^n - 1)` where `r` is
 * the monthly interest rate. A zero rate is handled as a simple equal split.
 * The schedule absorbs rounding differences in the final installment so the
 * closing balance is exactly zero.
 */
object EmiCalculator {

    const val MAX_MONTHS = 600
    const val MAX_RATE_PERCENT = 100.0

    fun calculate(principalMinor: Long, annualRatePercent: Double, months: Int): EmiResult? {
        if (principalMinor <= 0L) return null
        if (months <= 0 || months > MAX_MONTHS) return null
        if (annualRatePercent.isNaN() || annualRatePercent < 0.0 ||
            annualRatePercent > MAX_RATE_PERCENT
        ) {
            return null
        }

        val monthlyRate = annualRatePercent / 100.0 / 12.0
        val rawEmi = if (monthlyRate == 0.0) {
            principalMinor.toDouble() / months
        } else {
            val factor = (1.0 + monthlyRate).pow(months)
            principalMinor * monthlyRate * factor / (factor - 1.0)
        }
        val monthlyEmiMinor = rawEmi.roundToLong().coerceAtLeast(1L)

        val installments = ArrayList<EmiInstallment>(months)
        var remaining = principalMinor
        var totalInterest = 0L
        var totalPayable = 0L

        for (number in 1..months) {
            val interestMinor = if (monthlyRate == 0.0) {
                0L
            } else {
                (remaining * monthlyRate).roundToLong().coerceAtLeast(0L)
            }
            val principalMinorPart: Long
            val paymentMinor: Long
            if (number == months) {
                principalMinorPart = remaining
                paymentMinor = principalMinorPart + interestMinor
            } else {
                principalMinorPart = (monthlyEmiMinor - interestMinor)
                    .coerceAtLeast(0L)
                    .coerceAtMost(remaining)
                paymentMinor = principalMinorPart + interestMinor
            }
            remaining -= principalMinorPart
            totalInterest += interestMinor
            totalPayable += paymentMinor
            installments += EmiInstallment(
                number = number,
                paymentMinor = paymentMinor,
                principalMinor = principalMinorPart,
                interestMinor = interestMinor,
                remainingMinor = remaining.coerceAtLeast(0L)
            )
        }

        return EmiResult(
            principalMinor = principalMinor,
            annualRatePercent = annualRatePercent,
            months = months,
            monthlyEmiMinor = monthlyEmiMinor,
            totalInterestMinor = totalInterest,
            totalPayableMinor = totalPayable,
            installments = installments
        )
    }
}
