package com.learning.coroutines.exercises

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Lesson 11 — See docs/11-stateflow-sharedflow.md
 */
class CounterStore {
    // TODO: MutableStateFlow(0), asStateFlow, increment()
    val state: StateFlow<Int> = MutableStateFlow(0)

    fun increment() {
        // TODO
    }
}

class EventBus {
    // TODO: MutableSharedFlow extraBufferCapacity = 1
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val events = _events

    fun publish(event: String): Boolean {
        // TODO: tryEmit
        return false
    }
}

fun stateFromCold(scope: CoroutineScope, source: Flow<Int>): StateFlow<Int> {
    // TODO: stateIn Eagerly
    return MutableStateFlow(0)
}
