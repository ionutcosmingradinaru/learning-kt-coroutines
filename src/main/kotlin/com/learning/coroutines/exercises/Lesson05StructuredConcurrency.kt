package com.learning.coroutines.exercises

import com.learning.coroutines.support.Dashboard
import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import com.learning.coroutines.support.dogapi.KnownBreeds

/**
 * Lesson 05 — See docs/05-structured-concurrency.md
 */
suspend fun fetchStats(api: DogApiClient = DogApiClients.get()): String {
    // TODO: return "breeds:${api.listBreeds().size}"
    return ""
}

suspend fun fetchAlerts(api: DogApiClient = DogApiClients.get()): String {
    // TODO: api.getBreed(KnownBreeds.INVALID).name — will throw
    return ""
}

suspend fun fetchWidgetBreedName(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): String {
    // TODO: api.getBreed(breedId).name
    return ""
}

suspend fun loadDashboard(api: DogApiClient = DogApiClients.get()): Dashboard {
    // TODO: coroutineScope + async
    return Dashboard("", "")
}

suspend fun loadBreedWidgets(
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): List<String> {
    // TODO: supervisorScope + async + runCatching
    return emptyList()
}
