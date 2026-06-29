package com.learning.coroutines.exercises

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lesson 08 — See docs/08-cancellation.md
 */
suspend fun sumWithProgress(
    items: List<Int>,
    onProgress: (Int) -> Unit,
): Int {
    // TODO: loop with ensureActive
    return 0
}

suspend fun fetchSlow(id: String): String {
    delay(if (id == "slow") 100 else 10)
    return "data-$id"
}

suspend fun fetchWithTimeout(id: String): String? {
    // TODO: withTimeoutOrNull(50)
    return null
}

fun cancellableJob(scope: CoroutineScope): Job {
    // TODO: launch loop while isActive
    return scope.launch { }
}
