package com.learning.coroutines

import com.learning.coroutines.solutions.cancellableJob
import com.learning.coroutines.solutions.fetchWithTimeout
import com.learning.coroutines.solutions.sumWithProgress
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Lesson08CancellationTest {
    @Test
    fun `sumWithProgress reports progress`() = runTest {
        val progress = mutableListOf<Int>()
        val sum = sumWithProgress(listOf(1, 2, 3)) { progress.add(it) }
        assertEquals(6, sum)
        assertEquals(listOf(1, 3, 6), progress)
    }

    @Test
    fun `fetchWithTimeout returns null on slow id`() = runTest {
        assertNull(fetchWithTimeout("slow"))
        assertEquals("data-fast", fetchWithTimeout("fast"))
    }

    @Test
    fun `cancellableJob stops when scope cancelled`() = runTest {
        val job = cancellableJob(this)
        delay(30)
        job.cancel()
        job.join()
        assertTrue(job.isCancelled)
    }
}
