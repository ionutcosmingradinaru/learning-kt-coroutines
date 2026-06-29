package com.learning.coroutines.exercises

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import com.learning.coroutines.support.dogapi.DogBreed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lesson 06 — See docs/06-dispatchers.md
 */
suspend fun formatBreedNameOnDefault(name: String): String {
    // TODO: withContext(Dispatchers.Default) { name.uppercase() }
    return ""
}

suspend fun fetchBreedOnIo(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): DogBreed = withContext(Dispatchers.IO) {
    // TODO: api.getBreed(breedId)
    throw NotImplementedError()
}

suspend fun loadFormattedBreedName(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): String {
    // TODO
    return ""
}
