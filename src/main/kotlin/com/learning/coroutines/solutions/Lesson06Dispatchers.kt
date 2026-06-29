package com.learning.coroutines.solutions

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.DogApiClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun formatBreedNameOnDefault(name: String): String = withContext(Dispatchers.Default) {
    name.uppercase()
}

suspend fun fetchBreedOnIo(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
) = withContext(Dispatchers.IO) {
    api.getBreed(breedId)
}

suspend fun loadFormattedBreedName(
    breedId: String,
    api: DogApiClient = DogApiClients.get(),
): String {
    val breed = fetchBreedOnIo(breedId, api)
    return formatBreedNameOnDefault(breed.name)
}
