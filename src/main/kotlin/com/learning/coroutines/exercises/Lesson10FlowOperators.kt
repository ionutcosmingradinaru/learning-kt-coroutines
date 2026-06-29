package com.learning.coroutines.exercises

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import com.learning.coroutines.support.dogapi.DogBreed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Lesson 10 — See docs/10-flow-operators.md
 */
fun hypoallergenicMaleWeightMax(flow: Flow<DogBreed>): Flow<Int> {
    // TODO: filter hypoallergenic, map maleWeightMaxKg
    return flow { }
}

fun fetchBreedNameFlow(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): Flow<String> = flow {
    // TODO: emit api.getBreed(breedId).name
}

fun fetchAllBreedNameFlows(
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): Flow<String> {
    // TODO: flatMapMerge concurrency = 2
    return flow { }
}

fun unreliableBreedSource(api: DogApiClient = DogApiClients.get()): Flow<String> = flow {
    // TODO: emit first breed name then throw
}

fun safeBreedNames(api: DogApiClient = DogApiClients.get()): Flow<String> {
    // TODO: catch and emit fallback
    return flow { }
}
