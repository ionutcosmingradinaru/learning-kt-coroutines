package com.learning.coroutines

import com.learning.coroutines.solutions.fetchAllBreedNames
import com.learning.coroutines.solutions.launchWithHandler
import com.learning.coroutines.solutions.safeDivide
import com.learning.coroutines.support.DogApiTest
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Lesson07ExceptionHandlingTest : DogApiTest() {
    @Test
    fun `safeDivide handles division by zero`() {
        val ok = safeDivide(10, 2)
        assertEquals(5, ok.getOrNull())

        val fail = safeDivide(10, 0)
        assertTrue(fail.isFailure)
    }

    @Test
    fun `fetchAllBreedNames skips invalid ids`() = runTest {
        val names = fetchAllBreedNames(
            listOf(
                KnownBreeds.AFFENPINSCHER,
                KnownBreeds.INVALID,
                KnownBreeds.AFGHAN_HOUND,
            ),
        )
        assertEquals(listOf("Affenpinscher", "Afghan Hound"), names)
    }

    @Test
    fun `launchWithHandler reports uncaught exceptions`() = runTest {
        var captured: Throwable? = null
        val scope = CoroutineScope(SupervisorJob())
        val job = launchWithHandler(scope, onError = { captured = it }) {
            throw IllegalStateException("boom")
        }
        job.join()
        assertTrue(captured is IllegalStateException)
    }
}
