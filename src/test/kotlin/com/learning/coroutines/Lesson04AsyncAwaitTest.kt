package com.learning.coroutines

import com.learning.coroutines.solutions.fetchBreedNameWithFallback
import com.learning.coroutines.solutions.totalMaleWeightMax
import com.learning.coroutines.support.DogApiTest
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Lesson04AsyncAwaitTest : DogApiTest() {
    @Test
    fun `totalMaleWeightMax sums async breed weights`() = runTest {
        val total = totalMaleWeightMax(
            listOf(
                KnownBreeds.AFFENPINSCHER,
                KnownBreeds.AFGHAN_HOUND,
                KnownBreeds.AIREDALE_TERRIER,
            ),
        )
        assertEquals(5 + 27 + 23, total)
    }

    @Test
    fun `fetchBreedNameWithFallback uses fallback when primary id is invalid`() = runTest {
        val result = fetchBreedNameWithFallback(
            KnownBreeds.INVALID,
            KnownBreeds.AFGHAN_HOUND,
        )
        assertEquals("Afghan Hound", result)
    }
}
