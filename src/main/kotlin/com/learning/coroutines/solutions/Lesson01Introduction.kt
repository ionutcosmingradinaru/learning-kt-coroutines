package com.learning.coroutines.solutions

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import java.util.Collections

suspend fun fetchBreedNamesConcurrently(
    scope: CoroutineScope,
    api: DogApiClient = DogApiClients.get(),
    breedIds: List<String> = listOf(KnownBreeds.AFFENPINSCHER, KnownBreeds.AFGHAN_HOUND),
): List<String> {
    val results = Collections.synchronizedList(mutableListOf<String>())
    val jobs = breedIds.map { id ->
        scope.launch {
            results.add(api.getBreed(id).name)
        }
    }
    jobs.joinAll()
    return results.toList()
}
