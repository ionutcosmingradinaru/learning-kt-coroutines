package com.learning.coroutines

import com.learning.coroutines.solutions.loadBreedLabel
import com.learning.coroutines.support.DogApiTest
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Lesson02SuspendFunctionsTest : DogApiTest() {
    @Test
    fun `loadBreedLabel chains list and detail calls`() = runTest {
        assertEquals(
            "Affenpinscher (${KnownBreeds.AFFENPINSCHER})",
            loadBreedLabel(),
        )
    }
}
