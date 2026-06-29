# Lesson 10 — Flow Operators

## Theory

Flow operators transform streams **declaratively**.

### Breed-focused examples

```kotlin
breeds
    .filter { it.hypoallergenic }
    .map { it.maleWeightMaxKg }

breedIds.asFlow()
    .flatMapMerge(concurrency = 2) { id ->
        flow { emit(api.getBreed(id).name) }
    }
```

```mermaid
flowchart LR
    S[breed IDs] --> FM[flatMapMerge]
    FM --> API1[getBreed]
    FM --> API2[getBreed]
    API1 & API2 --> C[collect names]
```

## Use cases

- **`filter` / `map`** — hypoallergenic breeds and weight stats.
- **`flatMapMerge`** — parallel breed detail fetches with concurrency cap.
- **`catch`** — emit `"fallback"` when upstream flow fails after first emit.

## Drawbacks

- **`flatMapMerge` ordering** — names may arrive out of order.
- **`catch` placement** — only catches upstream exceptions.

## Exercise

In `Lesson10FlowOperators.kt`:

1. **`hypoallergenicMaleWeightMax(flow)`** — `filter` hypoallergenic, `map` `maleWeightMaxKg`
2. **`fetchAllBreedNameFlows(breedIds)`** — `flatMapMerge(concurrency = 2)` calling `api.getBreed`
3. **`safeBreedNames(api)`** — wrap `unreliableBreedSource` with `catch { emit("fallback") }`

**Verify:** `./gradlew test --tests "Lesson10FlowOperatorsTest"`
