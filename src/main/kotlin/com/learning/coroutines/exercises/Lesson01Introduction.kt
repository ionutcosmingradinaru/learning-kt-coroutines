package com.learning.coroutines.exercises

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.CoroutineScope

/**
 * Lesson 01 — See docs/01-introduction.md
 */
suspend fun fetchBreedNamesConcurrently(
    scope: CoroutineScope,
    api: DogApiClient = DogApiClients.get(),
    breedIds: List<String> = listOf(KnownBreeds.AFFENPINSCHER, KnownBreeds.AFGHAN_HOUND),
): List<String> {
    // TODO: launch one coroutine per breedId, call api.getBreed(id).name, join all
    return emptyList()
}
