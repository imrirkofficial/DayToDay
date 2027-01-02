package com.robin.daytoday.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsTransactionParserTest {

    @Test
    fun bkashReceivedIsIncome() {
        val parsed = SmsTransactionParser.parse(
            "You have received Tk 1,250.50 from 01700000000. Ref: ABC123. Fee Tk 0.00.",
            "bKash"
        )
        assertNotNull(parsed)
        parsed!!
        assertTrue(parsed.isIncome)
        assertEquals(125_050L, parsed.amountMinor)
    }

    @Test
    fun bkashSentIsExpense() {
        val parsed = SmsTransactionParser.parse(
            "You have sent Tk 500 to 01700000000. Ref: XYZ987. Fee Tk 0.00.",
            "bKash"
        )
        assertNotNull(parsed)
        parsed!!
        assertFalse(parsed.isIncome)
        assertEquals(50_000L, parsed.amountMinor)
    }

    @Test
    fun bkashPaymentAndCashOutAreExpenses() {
        val payment = SmsTransactionParser.parse(
            "Payment of Tk 250.00 to Shop Name successful. Ref: 123.",
            "bKash"
        )
        assertNotNull(payment)
        assertFalse(payment!!.isIncome)
        assertEquals(25_000L, payment.amountMinor)

        val cashOut = SmsTransactionParser.parse(
            "Cash Out Tk 2,000.00 from Agent 01700000000 successful.",
            "bKash"
        )
        assertNotNull(cashOut)
        assertFalse(cashOut!!.isIncome)
        assertEquals(200_000L, cashOut.amountMinor)
    }

    @Test
    fun bankDebitUsesTransactionAmountNotBalance() {
        val parsed = SmsTransactionParser.parse(
            "Tk 12,345.00 has been debited from your account 1234 on 01-01-2027. " +
                "Available Balance: Tk 50,000.00",
            "12345"
        )
        assertNotNull(parsed)
        parsed!!
        assertFalse(parsed.isIncome)
        assertEquals(1_234_500L, parsed.amountMinor)
    }

    @Test
    fun bankCreditIsIncome() {
        val parsed = SmsTransactionParser.parse(
            "Your A/C 1234 credited with BDT 50,000.00 on 01-01-2027. Available Balance BDT 75,000.00",
            "Bank"
        )
        assertNotNull(parsed)
        parsed!!
        assertTrue(parsed.isIncome)
        assertEquals(5_000_000L, parsed.amountMinor)
    }

    @Test
    fun nagadReceivedAndBanglaDigits() {
        val parsed = SmsTransactionParser.parse(
            "Money Received successfully. Amount: \u09F3 \u09EB\u09E6\u09E6.\u09E6\u09E6, Sender: 01800000000",
            "Nagad"
        )
        assertNotNull(parsed)
        parsed!!
        assertTrue(parsed.isIncome)
        assertEquals(50_000L, parsed.amountMinor)
    }

    @Test
    fun billPaymentGetsBillsHint() {
        val parsed = SmsTransactionParser.parse(
            "Tk 1,200.00 debited for electricity bill. Thank you.",
            "Bank"
        )
        assertNotNull(parsed)
        parsed!!
        assertFalse(parsed.isIncome)
        assertEquals("Bills", parsed.categoryHint)
    }

    @Test
    fun nonTransactionsAreIgnored() {
        assertNull(
            SmsTransactionParser.parse(
                "Your OTP for transaction of Tk 500 is 123456. Do not share.",
                "Bank"
            )
        )
        assertNull(
            SmsTransactionParser.parse(
                "Tk 500.00 payment failed. Please try again.",
                "bKash"
            )
        )
        assertNull(
            SmsTransactionParser.parse(
                "Get instant loan up to Tk 50,000! Apply now.",
                "Promo"
            )
        )
        assertNull(
            SmsTransactionParser.parse("Your account has been debited successfully.", "Bank")
        )
    }

    @Test
    fun batchIdIsStableAndUnique() {
        val a = SmsTransactionParser.batchId("bKash", "You have sent Tk 500  to 017.")
        val b = SmsTransactionParser.batchId("bkash", "  You have sent Tk 500 to 017. ")
        val c = SmsTransactionParser.batchId("bKash", "You have sent Tk 600 to 017.")
        assertEquals(a, b)
        assertNotEquals(a, c)
        assertTrue(a.startsWith("sms:"))
    }
}
