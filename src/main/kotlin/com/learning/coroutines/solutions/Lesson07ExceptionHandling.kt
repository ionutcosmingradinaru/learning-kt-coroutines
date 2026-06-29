package com.learning.coroutines.solutions

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

fun safeDivide(a: Int, b: Int): Result<Int> = runCatching {
    if (b == 0) throw ArithmeticException("divide by zero")
    a / b
}

suspend fun fetchBreedName(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): String = api.getBreed(breedId).name

suspend fun fetchAllBreedNames(
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): List<String> = supervisorScope {
    breedIds.map { id ->
        async {
            runCatching { fetchBreedName(id, api) }.getOrNull()
        }
    }.mapNotNull { it.await() }
}

fun launchWithHandler(
    scope: CoroutineScope,
    onError: (Throwable) -> Unit,
    block: suspend CoroutineScope.() -> Unit,
): Job {
    val handler = CoroutineExceptionHandler { _, throwable ->
        onError(throwable)
    }
    return scope.launch(handler, block = block)
}
