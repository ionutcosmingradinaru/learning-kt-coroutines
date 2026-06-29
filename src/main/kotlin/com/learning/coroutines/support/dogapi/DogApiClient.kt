package com.learning.coroutines.support.dogapi

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Suspend-friendly client for [The Dog API](https://dogapi.dog/documentation).
 */
interface DogApiClient {
    suspend fun listBreeds(): List<DogBreed>
    suspend fun getBreed(id: String): DogBreed
    suspend fun close()
}

class BreedNotFoundException(id: String) : IllegalArgumentException("Breed not found: $id")

class HttpDogApiClient(
    private val httpClient: HttpClient = createDogHttpClient(),
    private val baseUrl: String = "https://dogapi.dog",
) : DogApiClient {

    override suspend fun listBreeds(): List<DogBreed> {
        val response: HttpResponse = httpClient.get("$baseUrl/api/v2/breeds")
        ensureSuccess(response)
        return response.body<BreedListResponse>().data.map { it.toDogBreed() }
    }

    override suspend fun getBreed(id: String): DogBreed {
        val response: HttpResponse = httpClient.get("$baseUrl/api/v2/breeds/$id")
        if (response.status == HttpStatusCode.NotFound) {
            throw BreedNotFoundException(id)
        }
        ensureSuccess(response)
        return response.body<BreedSingleResponse>().data.toDogBreed()
    }

    override suspend fun close() {
        httpClient.close()
    }

    private fun ensureSuccess(response: HttpResponse) {
        if (response.status.value !in 200..299) {
            throw IllegalStateException("Dog API error: ${response.status}")
        }
    }
}

internal fun createDogHttpClient(engine: io.ktor.client.engine.HttpClientEngine? = null): HttpClient {
    val config: io.ktor.client.HttpClientConfig<*>.() -> Unit = {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                },
            )
        }
    }
    return if (engine != null) {
        HttpClient(engine, config)
    } else {
        HttpClient(CIO, config)
    }
}
