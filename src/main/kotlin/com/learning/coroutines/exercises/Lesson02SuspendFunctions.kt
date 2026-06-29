package com.learning.coroutines.exercises

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients

/**
 * Lesson 02 — See docs/02-suspend-functions.md
 */
suspend fun fetchFirstBreedId(api: DogApiClient = DogApiClients.get()): String {
    // TODO: api.listBreeds().first().id
    return ""
}

suspend fun fetchBreedName(api: DogApiClient, breedId: String): String {
    // TODO: api.getBreed(breedId).name
    return ""
}

suspend fun loadBreedLabel(api: DogApiClient = DogApiClients.get()): String {
    // TODO: sequential fetchFirstBreedId then fetchBreedName → "Name (id)"
    return ""
}
