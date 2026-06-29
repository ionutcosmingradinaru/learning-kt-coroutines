# Lesson 09 — Flow Basics: `flow`, `emit`, and `collect`

## Theory

**Flow** is a **cold** asynchronous stream. Use it to emit **many values** from a single API response or paginated source.

```kotlin
fun breedNamesFlow(api: DogApiClient): Flow<String> = flow {
    api.listBreeds().forEach { breed ->
        emit(breed.name)
    }
}
```

```mermaid
sequenceDiagram
    participant F as breedNamesFlow
    participant API as listBreeds
    participant Col as collect

    Col->>F: start collection
    F->>API: suspend HTTP
    API-->>F: 3 breeds
    loop each breed
        F->>Col: emit(name)
    end
```

## Use cases

- **Stream breeds from list endpoint** — one emit per breed.
- **Pagination** — emit pages as they arrive (extend with `page[number]` query).
- **Progress** — emit download/parse steps.

## Drawbacks

- **Cold = re-fetches** — each collector calls `listBreeds()` again unless cached.
- **Single list in memory** — large APIs may need pagination in the flow.

## Exercise

In `Lesson09FlowBasics.kt`:

1. **`countdown(from)`** — emit integers (no API; practices `emit`).
2. **`sumFlow`** — `collect` and sum.
3. **`breedNamesFlow(api)`** — `flow { api.listBreeds().forEach { emit(it.name) } }`

**Verify:** `./gradlew test --tests "Lesson09FlowBasicsTest"`
