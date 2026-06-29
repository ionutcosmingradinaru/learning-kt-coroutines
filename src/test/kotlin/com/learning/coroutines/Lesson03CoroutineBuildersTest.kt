package com.learning.coroutines

import com.learning.coroutines.solutions.processBreedIds
import com.learning.coroutines.support.DogApiTest
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Lesson03CoroutineBuildersTest : DogApiTest() {
    @Test
    fun `processBreedIds launches parallel API calls`() = runTest {
        val result = processBreedIds(
            this,
            listOf(
                KnownBreeds.AFFENPINSCHER,
                KnownBreeds.AFGHAN_HOUND,
                KnownBreeds.AIREDALE_TERRIER,
            ),
        )
        assertEquals(
            setOf(
                "processed:Affenpinscher",
                "processed:Afghan Hound",
                "processed:Airedale Terrier",
            ),
            result.toSet(),
        )
    }
}
