package com.learning.coroutines

import com.learning.coroutines.solutions.fetchBreedNamesConcurrently
import com.learning.coroutines.support.DogApiTest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Lesson01IntroductionTest : DogApiTest() {
    @Test
    fun `fetchBreedNamesConcurrently returns names from Dog API`() = runTest {
        val result = fetchBreedNamesConcurrently(this)
        assertEquals(setOf("Affenpinscher", "Afghan Hound"), result.toSet())
    }
}
