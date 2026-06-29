package com.learning.coroutines

import com.learning.coroutines.solutions.fetchAllBreedNameFlows
import com.learning.coroutines.solutions.hypoallergenicMaleWeightMax
import com.learning.coroutines.solutions.safeBreedNames
import com.learning.coroutines.support.DogApiTest
import com.learning.coroutines.support.dogapi.DogBreed
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Lesson10FlowOperatorsTest : DogApiTest() {
    @Test
    fun `hypoallergenicMaleWeightMax filters and maps`() = runTest {
        val breeds = flowOf(
            DogBreed(KnownBreeds.AFFENPINSCHER, "Affenpinscher", "", true, 5),
            DogBreed(KnownBreeds.AFGHAN_HOUND, "Afghan Hound", "", false, 27),
        )
        val result = hypoallergenicMaleWeightMax(breeds).toList()
        assertEquals(listOf(5), result)
    }

    @Test
    fun `fetchAllBreedNameFlows merges with concurrency limit`() = runTest {
        val result = fetchAllBreedNameFlows(
            listOf(
                KnownBreeds.AFFENPINSCHER,
                KnownBreeds.AFGHAN_HOUND,
                KnownBreeds.AIREDALE_TERRIER,
            ),
        ).toList()
        assertEquals(
            setOf("Affenpinscher", "Afghan Hound", "Airedale Terrier"),
            result.toSet(),
        )
    }

    @Test
    fun `safeBreedNames emits fallback on error`() = runTest {
        assertEquals(listOf("Affenpinscher", "fallback"), safeBreedNames().toList())
    }
}
