package com.learning.coroutines

import com.learning.coroutines.solutions.CounterStore
import com.learning.coroutines.solutions.EventBus
import com.learning.coroutines.solutions.stateFromCold
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Lesson11HotFlowsTest {
    @Test
    fun `CounterStore increments state`() = runTest {
        val store = CounterStore()
        assertEquals(0, store.state.value)
        store.increment()
        store.increment()
        assertEquals(2, store.state.value)
    }

    @Test
    fun `EventBus publishes events`() = runTest {
        val bus = EventBus()
        assertTrue(bus.publish("clicked"))
    }

    @Test
    fun `stateFromCold converts flow to StateFlow`() = runTest {
        val state = stateFromCold(this, flowOf(1, 2, 3))
        advanceUntilIdle()
        assertEquals(3, state.value)
    }
}
