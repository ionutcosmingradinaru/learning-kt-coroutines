package com.learning.coroutines.exercises

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.channels.produce

/**
 * Lesson 12 — See docs/12-channels.md
 */
suspend fun pingPong(rounds: Int): List<String> {
    // TODO: Channel ping-pong between two coroutines
    return emptyList()
}

fun CoroutineScope.produceSquares(n: Int) = produce<Int>(Dispatchers.Default) {
    // TODO: send squares 1..n
}

suspend fun drainChannel(channel: ReceiveChannel<Int>): Int {
    // TODO: consumeEach and sum
    return 0
}
