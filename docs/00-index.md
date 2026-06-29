# Kotlin Coroutines — Curriculum Index

Welcome to **learning-kt-coroutines**. This course teaches Kotlin coroutines from first principles through production-style patterns (parallelism, structured concurrency, error handling, and reactive streams with Flow).

## How to use this course

1. Read each lesson in order (`docs/01-…` through `docs/12-…`).
2. Each lesson contains **theory**, **use cases**, **drawbacks**, **Mermaid diagrams**, and an **exercise**.
3. Implement the exercise in `src/main/kotlin/com/learning/coroutines/exercises/`.
4. Compare your work with `src/main/kotlin/com/learning/coroutines/solutions/`.
5. Run tests: `./gradlew test`

## Prerequisites

- Kotlin basics (functions, classes, lambdas)
- JDK 21+
- Internet optional (tests use mocked API fixtures; live calls use [The Dog API](https://dogapi.dog/api/v2/breeds))

## Curriculum map

| # | Lesson | Key APIs | Primary use case |
|---|--------|----------|------------------|
| 01 | [Introduction](01-introduction.md) | `CoroutineScope`, mental model | Understand *why* coroutines exist |
| 02 | [Suspend functions](02-suspend-functions.md) | `suspend`, `delay` | Non-blocking sequential async code |
| 03 | [Coroutine builders](03-coroutine-builders.md) | `launch`, `Job`, `join` | Fire-and-forget background work |
| 04 | [Async & Deferred](04-async-await-deferred.md) | `async`, `await`, `awaitAll`, `Deferred` | Parallel work with a result |
| 05 | [Structured concurrency](05-structured-concurrency.md) | `coroutineScope`, `supervisorScope` | Safe parent/child lifecycles |
| 06 | [Dispatchers](06-dispatchers.md) | `Dispatchers`, `withContext` | Run work on the right thread pool |
| 07 | [Exception handling](07-exception-handling.md) | `runCatching`, `CoroutineExceptionHandler` | Recover from or surface failures |
| 08 | [Cancellation](08-cancellation.md) | `cancel`, `withTimeout`, `ensureActive` | Stop work when it is no longer needed |
| 09 | [Flow basics](09-flow-basics.md) | `flow`, `emit`, `collect` | Cold async streams of values |
| 10 | [Flow operators](10-flow-operators.md) | `map`, `filter`, `catch`, `flatMapMerge` | Transform and compose streams |
| 11 | [Hot flows](11-stateflow-sharedflow.md) | `StateFlow`, `SharedFlow`, `MutableStateFlow` | UI state & event broadcasting |
| 12 | [Channels](12-channels.md) | `Channel`, `produce`, `consumeEach` | Producer–consumer pipelines |

## Concept dependency graph

```mermaid
flowchart TD
    A[01 Introduction] --> B[02 Suspend]
    B --> C[03 launch / Job]
    C --> D[04 async / Deferred]
    D --> E[05 Structured concurrency]
    E --> F[06 Dispatchers]
    F --> G[07 Exceptions / runCatching]
    G --> H[08 Cancellation]
    H --> I[09 Flow / emit]
    I --> J[10 Flow operators]
    J --> K[11 StateFlow / SharedFlow]
    K --> L[12 Channels]
```

## Project layout

```
docs/                          ← Theory + exercises (you are here)
src/main/kotlin/.../dogapi/    ← DogApiClient + KnownBreeds
src/main/kotlin/.../exercises/ ← Your implementations
src/main/kotlin/.../solutions/ ← Reference solutions
src/test/resources/dogapi/     ← JSON fixtures for offline tests
src/test/kotlin/               ← Automated checks
```

## Quick reference: when to use what

| Need | API | Avoid when |
|------|-----|------------|
| Background task, no return value | `launch` | You need a result — use `async` |
| Parallel calls, combine results | `async` + `await` / `awaitAll` | Sequential is simpler and enough |
| Scoped parallel children | `coroutineScope { }` | Long-lived global scope without supervision |
| Switch thread pool | `withContext(Dispatchers.IO)` | Called on every tiny operation (overhead) |
| Safe try/catch around suspend | `runCatching { }` | Replacing structured cancellation handling |
| Stream of values over time | `flow { emit() }` | Single one-shot result — use `async` |
| UI state holder | `StateFlow` | Ephemeral event bursts — use `SharedFlow` |
| One-shot events (snackbar, nav) | `SharedFlow` / `Channel` | Long-lived state — use `StateFlow` |
| Backpressure between coroutines | `Channel` | Simple request/response — use `async` |
