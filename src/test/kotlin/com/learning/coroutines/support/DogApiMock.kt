package com.learning.coroutines.support

import com.learning.coroutines.support.dogapi.DogApiClient
import com.learning.coroutines.support.dogapi.HttpDogApiClient
import com.learning.coroutines.support.dogapi.KnownBreeds
import com.learning.coroutines.support.dogapi.createDogHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel

object DogApiMock {

    fun client(): DogApiClient = HttpDogApiClient(
        httpClient = createDogHttpClient(mockEngine()),
        baseUrl = "https://dogapi.test",
    )

    private fun mockEngine(): MockEngine = MockEngine { request ->
        val path = request.url.encodedPath
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

        when {
            path.endsWith("/api/v2/breeds/${KnownBreeds.INVALID}") -> {
                respond(
                    content = ByteReadChannel("Not Found"),
                    status = HttpStatusCode.NotFound,
                    headers = jsonHeaders,
                )
            }
            path.endsWith("/api/v2/breeds/${KnownBreeds.AFFENPINSCHER}") -> {
                respond(
                    content = ByteReadChannel(readResource("dogapi/breed-affenpinscher.json")),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
            }
            path.endsWith("/api/v2/breeds/${KnownBreeds.AFGHAN_HOUND}") -> {
                respond(
                    content = ByteReadChannel(readResource("dogapi/breed-afghan-hound.json")),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
            }
            path.endsWith("/api/v2/breeds/${KnownBreeds.AIREDALE_TERRIER}") -> {
                respond(
                    content = ByteReadChannel(readResource("dogapi/breed-airedale-terrier.json")),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
            }
            path.endsWith("/api/v2/breeds") -> {
                respond(
                    content = ByteReadChannel(readResource("dogapi/breeds-list.json")),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
            }
            else -> respond(
                content = ByteReadChannel("""{"error":"unexpected ${request.url}"}"""),
                status = HttpStatusCode.NotFound,
                headers = jsonHeaders,
            )
        }
    }

    private fun readResource(path: String): String =
        requireNotNull(javaClass.classLoader.getResourceAsStream(path)) {
            "Missing test resource: $path"
        }.bufferedReader().readText()
}
