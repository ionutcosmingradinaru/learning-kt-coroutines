package com.learning.coroutines.solutions

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow

fun countdown(from: Int): Flow<Int> = flow {
    for (i in from downTo 0) {
        delay(10)
        emit(i)
    }
}

suspend fun sumFlow(flow: Flow<Int>): Int {
    var sum = 0
    flow.collect { sum += it }
    return sum
}

fun breedNamesFlow(api: DogApiClient = DogApiClients.get()): Flow<String> = flow {
    api.listBreeds().forEach { breed ->
        emit(breed.name)
    }
}
