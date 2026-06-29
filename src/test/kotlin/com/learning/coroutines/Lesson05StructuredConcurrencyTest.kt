package com.learning.coroutines

import com.learning.coroutines.solutions.loadBreedWidgets
import com.learning.coroutines.solutions.loadDashboard
import com.learning.coroutines.support.DogApiTest
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class Lesson05StructuredConcurrencyTest : DogApiTest() {
    @Test
    fun `loadDashboard fails when alerts request fails`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            loadDashboard()
        }
    }

    @Test
    fun `loadBreedWidgets returns only successful breeds`() = runTest {
        val widgets = loadBreedWidgets(
            listOf(
                KnownBreeds.AFFENPINSCHER,
                KnownBreeds.INVALID,
                KnownBreeds.AIREDALE_TERRIER,
            ),
        )
        assertEquals(listOf("Affenpinscher", "Airedale Terrier"), widgets)
    }
}
