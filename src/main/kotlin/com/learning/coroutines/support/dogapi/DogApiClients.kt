package com.learning.coroutines.support.dogapi

/**
 * Provides the active [DogApiClient]. Tests replace the factory with a mock engine.
 * Exercises use the default HTTP client (real API) when run manually outside tests.
 */
object DogApiClients {
    private var factory: () -> DogApiClient = { HttpDogApiClient() }

    fun get(): DogApiClient = factory()

    internal fun setFactory(newFactory: () -> DogApiClient) {
        factory = newFactory
    }

    internal fun reset() {
        factory = { HttpDogApiClient() }
    }
}
