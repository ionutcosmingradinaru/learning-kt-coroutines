package com.learning.coroutines.solutions

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import java.util.Collections

suspend fun processBreedIds(
    scope: CoroutineScope,
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): List<String> {
    val results = Collections.synchronizedList(mutableListOf<String>())
    val jobs = breedIds.map { id ->
        scope.launch {
            val name = api.getBreed(id).name
            results.add("processed:$name")
        }
    }
    jobs.joinAll()
    return results.toList()
}
