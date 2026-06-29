# Lesson 08 — Cancellation and Timeouts

## Theory

Coroutine cancellation is **cooperative**: code must check cancellation or call cancellable suspend functions (`delay`, `withContext`, etc.).

### Key APIs

| API | Purpose |
|-----|---------|
| `job.cancel()` | Request cancellation |
| `ensureActive()` | Throw `CancellationException` if cancelled |
| `isActive` | Non-throwing check |
| `withTimeout(ms)` | Cancel if block exceeds limit |
| `withTimeoutOrNull` | Return null on timeout instead of exception |

```mermaid
sequenceDiagram
    participant P as Parent
    participant C as Child coroutine

    P->>C: cancel()
    C->>C: delay() throws CancellationException
    C-->>P: child completes (cancelled)
```

### Cancellation vs failure

`CancellationException` is **normal completion** for cancellation — do not treat as business error.

## Use cases

- **User navigates away** — cancel screen's coroutines.
- **Search debounce** — cancel previous search `Job` when query changes.
- **SLA enforcement** — `withTimeout` on network calls.
- **Shutdown hooks** — cancel scope on server drain.

## Drawbacks

- **Non-cancellable blocking** — `Thread.sleep`, synchronized IO ignore cancellation unless in `withContext(IO)` + close resources.
- **Cleanup required** — use `try/finally` or `invokeOnCompletion` to release locks.
- **`withTimeout` granularity** — timeout applies to entire block; nested calls need careful design.
- **Race on cancel** — work may partially complete before cancellation is observed.

## Exercise

In `Lesson08Cancellation.kt`, implement:

1. **`sumWithProgress(items, onProgress)`** — loop items, `ensureActive()` each iteration, `delay(10)`, call `onProgress`, return sum. Must stop promptly when scope cancelled.
2. **`fetchWithTimeout(id: String): String?`** — `withTimeoutOrNull(50)` around `fetchSlow(id)` (stub delays 100ms for `"slow"`, 10ms otherwise).
3. **`cancellableJob(scope): Job`** — returns a `launch` that loops until cancelled; use `isActive` in while condition.

**Verify:** `./gradlew test --tests "Lesson08CancellationTest"`
