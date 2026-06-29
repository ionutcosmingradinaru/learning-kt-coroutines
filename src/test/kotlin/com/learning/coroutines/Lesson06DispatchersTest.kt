package com.learning.coroutines

import com.learning.coroutines.solutions.loadFormattedBreedName
import com.learning.coroutines.support.DogApiTest
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Lesson06DispatchersTest : DogApiTest() {
    @Test
    fun `loadFormattedBreedName fetches on IO and formats on Default`() = runTest {
        assertEquals("AFFENPINSCHER", loadFormattedBreedName(KnownBreeds.AFFENPINSCHER))
    }
}
