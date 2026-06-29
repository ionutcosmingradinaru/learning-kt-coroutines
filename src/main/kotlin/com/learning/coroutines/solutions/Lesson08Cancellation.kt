package com.learning.coroutines.solutions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.coroutineContext

suspend fun sumWithProgress(
    items: List<Int>,
    onProgress: (Int) -> Unit,
): Int {
    var sum = 0
    for (item in items) {
        coroutineContext.ensureActive()
        delay(10)
        sum += item
        onProgress(sum)
    }
    return sum
}

suspend fun fetchSlow(id: String): String {
    delay(if (id == "slow") 100 else 10)
    return "data-$id"
}

suspend fun fetchWithTimeout(id: String): String? =
    withTimeoutOrNull(50) { fetchSlow(id) }

fun cancellableJob(scope: CoroutineScope): Job = scope.launch {
    while (isActive) {
        delay(10)
    }
}
