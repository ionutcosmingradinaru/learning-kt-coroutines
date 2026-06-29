# Lesson 12 — Channels

## Theory

A **Channel** is a **hot** conduit between coroutines — like a blocking queue with suspend semantics. Producers **send**, consumers **receive**.

```kotlin
val channel = Channel<String>()
launch { channel.send("hello") }
launch { println(channel.receive()) }
```

### Channel types

| Factory | Behavior |
|---------|----------|
| `Channel.RENDEZVOUS` (default) | Send suspends until receive |
| `Channel.BUFFERED` | Fixed buffer |
| `Channel.CONFLATED` | Keeps latest only |
| `Channel.UNLIMITED` | Unbounded (careful) |

```mermaid
flowchart LR
    P[Producer coroutine] -->|send| CH[Channel]
    CH -->|receive| C1[Consumer 1]
    CH -->|receive| C2[Consumer 2]
```

### `produce` builder

Builds a channel as a coroutine that closes when done:

```kotlin
fun numbers() = produce {
    for (i in 1..5) send(i)
}
```

### Flow vs Channel

| | Flow | Channel |
|---|------|---------|
| API style | Declarative operators | Imperative send/receive |
| Consumers | Typically one collector | Multiple readers (often one) |
| Preferred? | Default for streams | Pipeline stages, fan-out |

**Official guidance:** prefer **Flow** unless you need explicit multi-consumer or legacy pipeline APIs.

## Use cases

- **Worker pools** — producers send tasks, workers receive.
- **Fan-in aggregation** — multiple sources, one writer collecting.
- **`actor` pattern** — single coroutine owns mutable state, others send messages.
- **Interop** — bridge callback APIs before wrapping in Flow.

## Drawbacks

- **Closed channel sends** — throws unless using `trySend`.
- **Leaks** — must close channels / cancel `produce` scope.
- **Rendezvous slow** — tight send/receive coupling can reduce throughput without buffering.
- **Harder than Flow** — no rich operator set; manual protocol design.
- **Multiple consumers** — broadcast needs `BroadcastChannel` (deprecated) or separate flows.

## Exercise

In `Lesson12Channels.kt`, implement:

1. **`pingPong(rounds: Int): List<String>`** — use `Channel<String>`; one coroutine sends `"ping"`, another replies `"pong"` for `rounds` iterations; collect log strings `"sent:ping"`, `"recv:pong"`, etc.
2. **`produceSquares(n: Int)`** — `CoroutineScope` extension using `produce` on `Dispatchers.Default`, `send(i * i)` for `1..n`.
3. **`drainChannel(channel: ReceiveChannel<Int>): Int`** — `consumeEach` and sum (extension provided in kotlinx.coroutines).

**Verify:** `./gradlew test --tests "Lesson12ChannelsTest"`
