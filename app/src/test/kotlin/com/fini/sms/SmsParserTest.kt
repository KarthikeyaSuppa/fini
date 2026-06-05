package com.fini.sms

import com.fini.data.sms.SmsParser
import com.fini.domain.model.TransactionType
import org.junit.Assert.*
import org.junit.Test

class SmsParserTest {

    @Test
    fun `parses HDFC debit via UPI`() {
        val body = "INR 2,500.00 debited from A/c *1234 on 01-Jun-26 14:30 via UPI to ZOMATO. Avl Bal: INR 45,670.00"
        val result = SmsParser.parse(body)
        assertNotNull(result)
        assertEquals(2500.0, result!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, result.type)
        assertEquals(45670.0, result.balance!!, 0.01)
    }

    @Test
    fun `parses SBI debit Rs format`() {
        val body = "Your A/C XXXXXX1234 is debited by Rs.500.00 on 01/06/2026 at ATM"
        val result = SmsParser.parse(body)
        assertNotNull(result)
        assertEquals(500.0, result!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, result.type)
    }

    @Test
    fun `parses GPay credit received`() {
        val body = "You have received Rs. 1000 from JOHN DOE via Google Pay on 01-Jun-26"
        val result = SmsParser.parse(body)
        assertNotNull(result)
        assertEquals(1000.0, result!!.amount, 0.01)
        assertEquals(TransactionType.CREDIT, result.type)
    }

    @Test
    fun `ignores OTP messages`() {
        val body = "Your OTP for HDFC Bank login is 123456. Valid for 5 minutes. Do not share."
        val result = SmsParser.parse(body)
        assertNull(result)
    }

    @Test
    fun `ignores messages with no amount`() {
        val body = "Dear Customer, your HDFC account has been updated. For queries call 18002"
        val result = SmsParser.parse(body)
        assertNull(result)
    }

    @Test
    fun `parses rupee symbol`() {
        val body = "₹5,000 debited from your account. Avl Bal: ₹12,345"
        val result = SmsParser.parse(body)
        assertNotNull(result)
        assertEquals(5000.0, result!!.amount, 0.01)
        assertEquals(12345.0, result.balance!!, 0.01)
    }

    @Test
    fun `parses investment app message`() {
        val body = "INR 5,000 debited for SIP in NIPPON INDIA GROWTH on 01-Jun-26"
        val result = SmsParser.parse(body)
        assertNotNull(result)
        assertEquals(5000.0, result!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, result.type)
    }

    @Test
    fun `parses refund as credit`() {
        val body = "INR 299.00 refunded to your account from AMAZON on 01-Jun-26. Avl Bal: INR 8,000"
        val result = SmsParser.parse(body)
        assertNotNull(result)
        assertEquals(TransactionType.CREDIT, result!!.type)
    }

    @Test
    fun `sender whitelist accepts HDFC`() {
        assertTrue(com.fini.data.sms.SenderWhitelist.isFinancialSender("HDFCBK"))
        assertTrue(com.fini.data.sms.SenderWhitelist.isFinancialSender("VM-HDFCBK"))
    }

    @Test
    fun `sender whitelist rejects unknown sender`() {
        assertFalse(com.fini.data.sms.SenderWhitelist.isFinancialSender("DEMOSDR"))
        assertFalse(com.fini.data.sms.SenderWhitelist.isFinancialSender("FLIPKART"))
    }
}
