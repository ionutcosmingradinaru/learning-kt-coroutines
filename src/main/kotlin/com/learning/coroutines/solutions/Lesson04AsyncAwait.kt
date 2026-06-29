package com.learning.coroutines.solutions

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.supervisorScope

suspend fun fetchMaleWeightMax(api: DogApiClient, breedId: String): Int =
    api.getBreed(breedId).maleWeightMaxKg

suspend fun totalMaleWeightMax(
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): Int = coroutineScope {
    breedIds.map { id ->
        async { fetchMaleWeightMax(api, id) }
    }.awaitAll().sum()
}

suspend fun fetchBreedNameWithFallback(
    primaryId: String,
    fallbackId: String,
    api: DogApiClient = DogApiClients.get(),
): String = supervisorScope {
    val primaryDeferred = async { api.getBreed(primaryId).name }
    val fallbackDeferred = async { api.getBreed(fallbackId).name }

    runCatching { primaryDeferred.await() }
        .getOrElse { fallbackDeferred.await() }
}
