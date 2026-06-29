package com.learning.coroutines.support

import com.learning.coroutines.support.dogapi.DogApiClients
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

abstract class DogApiTest {
    @BeforeTest
    fun installMockDogApi() {
        DogApiClients.setFactory { DogApiMock.client() }
    }

    @AfterTest
    fun resetDogApi() {
        DogApiClients.reset()
    }
}
