package com.learning.coroutines.exercises

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Lesson 09 — See docs/09-flow-basics.md
 */
fun countdown(from: Int): Flow<Int> = flow {
    // TODO: emit from down to 0
}

suspend fun sumFlow(flow: Flow<Int>): Int {
    // TODO: collect and sum
    return 0
}

fun breedNamesFlow(api: DogApiClient = DogApiClients.get()): Flow<String> = flow {
    // TODO: api.listBreeds().forEach { emit(it.name) }
}
