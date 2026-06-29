package com.learning.coroutines.solutions

import com.learning.coroutines.support.Dashboard
import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import com.learning.coroutines.support.dogapi.KnownBreeds
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.supervisorScope

suspend fun fetchStats(api: DogApiClient = DogApiClients.get()): String =
    "breeds:${api.listBreeds().size}"

suspend fun fetchAlerts(api: DogApiClient = DogApiClients.get()): String =
    api.getBreed(KnownBreeds.INVALID).name

suspend fun fetchWidgetBreedName(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): String = api.getBreed(breedId).name

suspend fun loadDashboard(api: DogApiClient = DogApiClients.get()): Dashboard = coroutineScope {
    val stats = async { fetchStats(api) }
    val alerts = async { fetchAlerts(api) }
    Dashboard(stats.await(), alerts.await())
}

suspend fun loadBreedWidgets(
    breedIds: List<String>,
    api: DogApiClient = DogApiClients.get(),
): List<String> = supervisorScope {
    breedIds.map { id ->
        async {
            runCatching { fetchWidgetBreedName(id, api) }.getOrNull()
        }
    }.mapNotNull { it.await() }
}
