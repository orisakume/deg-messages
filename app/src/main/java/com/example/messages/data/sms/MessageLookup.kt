package com.example.messages.data.sms

/** Local-only exact message search. Results point at original provider records, not stored copies. */
object MessageLookup {
    fun results(
        records: List<SmsRecord>,
        query: String,
        pinnedIds: Set<Long>? = null,
        threadId: Long? = null,
    ): List<SmsRecord> {
        val needle = query.trim()
        return records.asSequence()
            .filter { it.threadId >= 0 && (threadId == null || it.threadId == threadId) }
            .filter { pinnedIds == null || it.id in pinnedIds }
            .filter { record ->
                needle.isEmpty() || record.body.contains(needle, ignoreCase = true) ||
                    (threadId == null && record.address.contains(needle, ignoreCase = true))
            }
            .distinctBy(SmsRecord::id)
            .sortedWith(compareByDescending<SmsRecord> { it.date }.thenByDescending { it.id })
            .toList()
    }

    /** The newest item is at index zero in the reverse-layout conversation. */
    fun requiredHistoryLimit(messagesNewestLast: List<SmsRecord>, messageId: Long, pageSize: Int = 50): Int? {
        require(pageSize > 0)
        val index = messagesNewestLast.indexOfFirst { it.id == messageId }
        if (index < 0) return null
        val count = messagesNewestLast.size - index
        return ((count - 1) / pageSize + 1) * pageSize
    }
}
