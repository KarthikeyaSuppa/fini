package com.fini.chatbot

import com.fini.data.chatbot.DatePhraseParser
import com.fini.data.chatbot.FinancialIntentParser
import com.fini.data.chatbot.IntentType
import com.fini.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialIntentParserTest {

    @Test
    fun `friend took money from me is a lend, not income`() {
        val intent = FinancialIntentParser.parse("my friend took 200rs from me and returns it tomorrow 9pm")
        assertEquals(IntentType.ADD_LEND, intent.type)
        assertEquals(200.0, intent.amount!!, 0.01)
        assertEquals("Friend", intent.person)
        assertNotNull("a due date should be parsed from 'tomorrow 9pm'", intent.dueDate)
        assertTrue("due date should be in the future", intent.dueDate!! > System.currentTimeMillis())
    }

    @Test
    fun `explicit lent-to maps to lend with the named person`() {
        val intent = FinancialIntentParser.parse("I lent ₹500 to Rahul")
        assertEquals(IntentType.ADD_LEND, intent.type)
        assertEquals(500.0, intent.amount!!, 0.01)
        assertEquals("Rahul", intent.person)
    }

    @Test
    fun `spending is a debit transaction`() {
        val intent = FinancialIntentParser.parse("I spent ₹300 at Swiggy on food")
        assertEquals(IntentType.ADD_TRANSACTION, intent.type)
        assertEquals(TransactionType.DEBIT, intent.txnType)
        assertEquals(300.0, intent.amount!!, 0.01)
    }

    @Test
    fun `received salary is a credit transaction`() {
        val intent = FinancialIntentParser.parse("received 5000 salary")
        assertEquals(IntentType.ADD_TRANSACTION, intent.type)
        assertEquals(TransactionType.CREDIT, intent.txnType)
    }

    @Test
    fun `spending question is a query, not a mutation`() {
        val intent = FinancialIntentParser.parse("how much did I spend on food this month")
        assertEquals(IntentType.QUERY_SPENDING, intent.type)
        assertNull(intent.txnType)
    }

    @Test
    fun `date parser understands tomorrow and a pm time`() {
        val ms = DatePhraseParser.parse("tomorrow 9pm")
        assertNotNull(ms)
        assertTrue(ms!! > System.currentTimeMillis())
    }

    @Test
    fun `date parser returns null when no date phrase present`() {
        assertNull(DatePhraseParser.parse("just a normal sentence with no time"))
    }
}
