package com.learning.coroutines.solutions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Collections

suspend fun pingPong(rounds: Int): List<String> = coroutineScope {
    val log = Collections.synchronizedList(mutableListOf<String>())
    val requests = Channel<String>()
    val responses = Channel<String>()

    val sender = launch {
        repeat(rounds) {
            log.add("sent:ping")
            requests.send("ping")
            responses.receive()
            log.add("recv:pong")
        }
    }

    val replier = launch {
        repeat(rounds) {
            requests.receive()
            log.add("recv:ping")
            responses.send("pong")
            log.add("sent:pong")
        }
    }

    sender.join()
    replier.join()
    log.toList()
}

fun CoroutineScope.produceSquares(n: Int) = produce(Dispatchers.Default) {
    for (i in 1..n) {
        send(i * i)
    }
}

suspend fun drainChannel(channel: ReceiveChannel<Int>): Int {
    var sum = 0
    channel.consumeEach { sum += it }
    return sum
}
