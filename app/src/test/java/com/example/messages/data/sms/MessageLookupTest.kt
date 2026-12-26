package com.example.messages.data.sms

import org.junit.Assert.*
import org.junit.Test

class MessageLookupTest {
    private fun sms(id: Long, thread: Long = 1, body: String = "synthetic $id", sender: String = "FAKE", date: Long = id) =
        SmsRecord(id, thread, sender, body, date, true, 1, 0, 0)

    @Test fun pinLibraryFindsOriginalsAcrossThreadsOnly() {
        val messages = listOf(sms(1), sms(2), sms(3, 2, sender = "TEST-BANK"), sms(-4, 2, date = 4))
        assertEquals(listOf(-4L, 3L, 1L), MessageLookup.results(messages, "", setOf(1, 3, -4, 99)).map { it.id })
        assertEquals(listOf(3L), MessageLookup.results(messages, "test-bank", setOf(1, 3)).map { it.id })
        assertTrue(MessageLookup.results(messages, "not there", setOf(1, 3)).isEmpty())
        assertTrue(MessageLookup.results(messages.dropLast(1), "", setOf(-4)).isEmpty())
    }

    @Test fun inChatSearchIsBodyOnlyAndDoesNotCrossThreads() {
        val messages = listOf(sms(1, 1, "Parcel arrived"), sms(2, 2, "PARCEL arrived"), sms(3, 1, sender = "parcel sender"))
        assertEquals(listOf(1L), MessageLookup.results(messages, " parcel ", threadId = 1).map { it.id })
    }

    @Test fun historyTargetCanBeOlderThanFirstPage() {
        val messages = (1L..135L).map { sms(it) }
        assertEquals(50, MessageLookup.requiredHistoryLimit(messages, 135))
        assertEquals(100, MessageLookup.requiredHistoryLimit(messages, 50))
        assertEquals(150, MessageLookup.requiredHistoryLimit(messages, 1))
        assertNull(MessageLookup.requiredHistoryLimit(messages, 999))
    }

    @Test fun tiesAreDeterministicAndDuplicateProviderRowsDoNotDuplicateResults() {
        val list = listOf(sms(8, date = 100), sms(7, date = 100), sms(8, date = 100), sms(9, date = 101))
        assertEquals(listOf(9L, 8L, 7L), MessageLookup.results(list, "").map { it.id })
    }
}
