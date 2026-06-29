package com.learning.coroutines

import com.learning.coroutines.solutions.breedNamesFlow
import com.learning.coroutines.solutions.countdown
import com.learning.coroutines.solutions.sumFlow
import com.learning.coroutines.support.DogApiTest
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Lesson09FlowBasicsTest : DogApiTest() {
    @Test
    fun `countdown emits descending values`() = runTest {
        assertEquals(listOf(3, 2, 1, 0), countdown(3).toList())
    }

    @Test
    fun `sumFlow aggregates values`() = runTest {
        assertEquals(6, sumFlow(countdown(3)))
    }

    @Test
    fun `breedNamesFlow emits all breed names from API`() = runTest {
        assertEquals(
            listOf("Affenpinscher", "Afghan Hound", "Airedale Terrier"),
            breedNamesFlow().toList(),
        )
    }
}
