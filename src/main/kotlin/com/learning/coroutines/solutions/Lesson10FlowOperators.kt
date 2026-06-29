package com.learning.coroutines.solutions

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import com.learning.coroutines.support.dogapi.DogBreed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

fun hypoallergenicMaleWeightMax(flow: Flow<DogBreed>): Flow<Int> =
    flow.filter { it.hypoallergenic }.map { it.maleWeightMaxKg }

fun fetchBreedNameFlow(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): Flow<String> = flow {
    emit(api.getBreed(breedId).name)
}

fun fetchAllBreedNameFlows(
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): Flow<String> =
    breedIds.asFlow().flatMapMerge(concurrency = 2) { id ->
        fetchBreedNameFlow(id, api)
    }

fun unreliableBreedSource(api: DogApiClient = DogApiClients.get()): Flow<String> = flow {
    emit(api.listBreeds().first().name)
    throw IllegalStateException("network down")
}

fun safeBreedNames(api: DogApiClient = DogApiClients.get()): Flow<String> =
    unreliableBreedSource(api).catch { emit("fallback") }
