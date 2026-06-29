package com.learning.coroutines.exercises

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import kotlinx.coroutines.CoroutineScope
import java.util.Collections

/**
 * Lesson 03 — See docs/03-coroutine-builders.md
 */
suspend fun processBreedIds(
    scope: CoroutineScope,
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): List<String> {
    val results = Collections.synchronizedList(mutableListOf<String>())
    // TODO: launch per id, api.getBreed(id).name → "processed:$name", join all
    return results
}
