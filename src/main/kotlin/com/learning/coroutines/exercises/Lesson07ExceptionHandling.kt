package com.learning.coroutines.exercises

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Lesson 07 — See docs/07-exception-handling.md
 */
fun safeDivide(a: Int, b: Int): Result<Int> {
    // TODO: runCatching
    return Result.failure(NotImplementedError())
}

suspend fun fetchBreedName(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): String {
    // TODO: api.getBreed(breedId).name
    return ""
}

suspend fun fetchAllBreedNames(
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): List<String> {
    // TODO: supervisorScope + async + runCatching
    return emptyList()
}

fun launchWithHandler(
    scope: CoroutineScope,
    onError: (Throwable) -> Unit,
    block: suspend CoroutineScope.() -> Unit,
): Job {
    // TODO: CoroutineExceptionHandler
    return scope.launch { block() }
}
