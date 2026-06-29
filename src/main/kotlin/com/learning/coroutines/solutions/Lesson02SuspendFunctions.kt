package com.learning.coroutines.solutions

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients

suspend fun fetchFirstBreedId(api: DogApiClient = DogApiClients.get()): String =
    api.listBreeds().first().id

suspend fun fetchBreedName(api: DogApiClient, breedId: String): String =
    api.getBreed(breedId).name

suspend fun loadBreedLabel(api: DogApiClient = DogApiClients.get()): String {
    val breedId = fetchFirstBreedId(api)
    val name = fetchBreedName(api, breedId)
    return "$name ($breedId)"
}
