package com.learning.coroutines.solutions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

class CounterStore {
    private val _state = MutableStateFlow(0)
    val state: StateFlow<Int> = _state.asStateFlow()

    fun increment() {
        _state.value += 1
    }
}

class EventBus {
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val events = _events

    fun publish(event: String): Boolean = _events.tryEmit(event)
}

fun stateFromCold(scope: CoroutineScope, source: Flow<Int>): StateFlow<Int> =
    source.stateIn(scope, SharingStarted.Eagerly, 0)
