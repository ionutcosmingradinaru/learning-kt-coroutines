package com.learning.coroutines.exercises

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients

/**
 * Lesson 04 — See docs/04-async-await-deferred.md
 */
suspend fun fetchMaleWeightMax(api: DogApiClient, breedId: String): Int {
    // TODO
    return 0
}

suspend fun totalMaleWeightMax(
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): Int {
    // TODO: coroutineScope + async + awaitAll
    return 0
}

suspend fun fetchBreedNameWithFallback(
    primaryId: String,
    fallbackId: String,
    api: DogApiClient = DogApiClients.get(),
): String {
    // TODO: supervisorScope + parallel async + runCatching on primary
    return ""
}
