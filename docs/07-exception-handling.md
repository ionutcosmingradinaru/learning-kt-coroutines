# Lesson 07 — Exception Handling and `runCatching`

## Theory

Network code throws or returns errors — The Dog API returns **404** for unknown breed IDs (`BreedNotFoundException` in our client).

### `runCatching` with suspend

```kotlin
runCatching { api.getBreed(id).name }
    .getOrNull()  // null on 404
```

```mermaid
flowchart TD
    E[404 from API] --> R[runCatching]
    R -->|success| N[name]
    R -->|failure| Skip[skip in supervisorScope]
```

### `supervisorScope` + batch fetch

Load many breed names; invalid IDs should not cancel valid ones.

## Use cases

- **`runCatching`** — map API errors to `Result` or nullable values.
- **Batch breed lookup** — partial success lists.
- **`CoroutineExceptionHandler`** — fire-and-forget logging tasks.

## Drawbacks

- **`runCatching` swallows cancellation** — rethrow `CancellationException`.
- **Silent 404s** — log skipped IDs in production.

## Exercise

In `Lesson07ExceptionHandling.kt`:

1. **`safeDivide`** — `runCatching`, fail on divide by zero.
2. **`fetchAllBreedNames(breedIds)`** — `supervisorScope` + `async` + `runCatching`; skip invalid IDs.
3. **`launchWithHandler`** — `CoroutineExceptionHandler` on `launch`.

**Verify:** `./gradlew test --tests "Lesson07ExceptionHandlingTest"`
