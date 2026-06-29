package com.learning.coroutines

import com.learning.coroutines.solutions.drainChannel
import com.learning.coroutines.solutions.pingPong
import com.learning.coroutines.solutions.produceSquares
import kotlinx.coroutines.channels.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Lesson12ChannelsTest {
    @Test
    fun `pingPong logs sent and received messages`() = runTest {
        val log = pingPong(2)
        assertTrue(log.contains("sent:ping"))
        assertTrue(log.contains("recv:pong"))
        assertTrue(log.contains("recv:ping"))
        assertTrue(log.contains("sent:pong"))
        assertEquals(2, log.count { it == "sent:ping" })
    }

    @Test
    fun `produceSquares emits squares`() = runTest {
        val channel = produceSquares(4)
        assertEquals(listOf(1, 4, 9, 16), channel.toList())
    }

    @Test
    fun `drainChannel sums values`() = runTest {
        val channel = produceSquares(3)
        assertEquals(14, drainChannel(channel))
    }
}
