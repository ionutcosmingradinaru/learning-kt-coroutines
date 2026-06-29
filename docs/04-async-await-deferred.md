# Lesson 04 — `async`, `Deferred`, `await`, and `awaitAll`

## Theory

**`async`** is like `launch`, but returns a **`Deferred<T>`** — a future you can **`await`** later.

```kotlin
coroutineScope {
    val weights = breedIds.map { id ->
        async { api.getBreed(id).maleWeightMaxKg }
    }
    val total = weights.awaitAll().sum()
}
```

```mermaid
sequenceDiagram
    participant S as coroutineScope
    participant A as async Affenpinscher
    participant B as async Afghan Hound

    S->>A: start (parallel HTTP)
    S->>B: start (parallel HTTP)
    A-->>S: await → 5 kg
    B-->>S: await → 27 kg
    S->>S: sum = 32
```

### `awaitAll`

```kotlin
breedIds.map { async { fetchWeight(it) } }.awaitAll()
```

## Use cases

- **Parallel breed detail fetches** — multiple `GET /breeds/{id}` at once.
- **Fork-join** — split work, merge results in parent.
- **Fallback** — `supervisorScope` + `runCatching` when primary ID is invalid (404).

## Drawbacks

- **Over-async** — one sequential call is simpler for a single breed.
- **Failure coupling** — in `coroutineScope`, one failed `async` cancels siblings; use `supervisorScope` for fallback.
- **API rate limits** — unbounded parallel calls may throttle; use semaphores or `flatMapMerge` limits.

## Exercise

In `Lesson04AsyncAwait.kt`:

1. **`fetchMaleWeightMax(api, breedId)`** — `api.getBreed(breedId).maleWeightMaxKg`
2. **`totalMaleWeightMax(breedIds)`** — `coroutineScope` + `async` + `awaitAll` + sum
3. **`fetchBreedNameWithFallback(primaryId, fallbackId)`** — `supervisorScope`; invalid `primaryId` (404) falls back to valid ID

**Verify:** `./gradlew test --tests "Lesson04AsyncAwaitTest"`
