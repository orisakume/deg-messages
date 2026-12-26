package com.example.messages.feature.lookup

import com.example.messages.core.design.MessagesDesign
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.messages.data.sms.MessageLookup
import com.example.messages.data.sms.SmsRecord
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** No SMS-role or provider access required; only synthetic messages reach this composable. */
class MessageLookupScreenTest {
    @get:Rule val compose = createComposeRule()

    private val older = SmsRecord(2L, 2L, "TEST-COURIER", "Pickup code 001324", 1_700_000_000_000L, true, 1, 0, 0)
    private val newer = SmsRecord(8L, 8L, "TEST-RECEIPT", "Synthetic receipt", 1_800_000_000_000L, true, 1, 0, 0)

    @Test fun searchPinnedOpenOriginalAndUnpinWithoutDeletingSms() {
        var opened: Long? = null
        compose.setContent {
            var query by remember { mutableStateOf("") }
            var pins by remember { mutableStateOf(setOf(2L, 8L)) }
            MessagesDesign {
                MessageLookupContent(true, query, MessageLookup.results(listOf(older, newer), query, pins),
                    { query = it }, { pins = pins - it }, {}, { opened = it.id })
            }
        }
        compose.onNodeWithText("Pinned messages").assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("pickup")
        compose.onNodeWithText("Synthetic receipt").assertDoesNotExist()
        compose.onNodeWithText("Pickup code 001324").performClick()
        compose.runOnIdle { assertEquals(2L, opened) }
        compose.onNodeWithContentDescription("Unpin message").performClick()
        compose.onNodeWithText("No matching messages.").assertExists()
        compose.onNodeWithText("Clear").performClick()
        compose.onNodeWithText("Synthetic receipt").assertExists()
    }
    @Test fun inChatFindReturnsOnlyTheSelectedConversation() {
        var opened: Long? = null
        compose.setContent {
            var query by remember { mutableStateOf("") }
            MessagesDesign {
                MessageLookupContent(false, query,
                    if (query.isBlank()) emptyList() else MessageLookup.results(listOf(older, newer), query, threadId = 2),
                    { query = it }, { error("No unpin in chat search") }, {}, { opened = it.id })
            }
        }
        compose.onNodeWithText("Find in chat").assertExists()
        compose.onNodeWithText("Enter text to find a message.").assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("receipt")
        compose.onNodeWithText("No matching messages.").assertExists()
        compose.onNodeWithText("Clear").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("001324")
        compose.onNodeWithContentDescription("Unpin message").assertDoesNotExist()
        compose.onNodeWithText("Pickup code 001324").performClick()
        compose.runOnIdle { assertEquals(2L, opened) }
    }
}
