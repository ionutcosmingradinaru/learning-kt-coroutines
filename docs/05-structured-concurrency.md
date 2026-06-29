# Lesson 05 — Structured Concurrency

## 1. Why structured concurrency exists

In pre-coroutine Java, you could fire off a `Thread` or `CompletableFuture` and lose track of it forever:

```java
// Java — the future is detached, you cannot easily cancel or wait for it
CompletableFuture.supplyAsync(() -> dogApiClient.getBreed(id));
// If the server is shutting down, this future keeps running
```

Coroutines solve this with **structured concurrency**: coroutines form a strict **parent-child tree**, and a parent cannot finish before its children do. The consequence is:

1. **No coroutine can outlive its scope** — coroutines are always scoped to something.
2. **Failures propagate predictably** — a failing child can either kill all siblings or be isolated.
3. **Cancellation is automatic** — cancel the parent, and all children are cancelled.

---

## 2. The coroutine tree

Every coroutine has exactly one parent (another coroutine, or a `CoroutineScope`). This creates a tree:

```mermaid
flowchart TD
    Root["viewModelScope\n(root Job)\ndispatcher: Main"]

    C1["launch: loadDashboard()\nJob-1\ndispatcher: Main"]
    C2["launch: prefetchCache()\nJob-2\ndispatcher: IO"]

    C1A["async: fetchStats()\nJob-1A\ndispatcher: IO"]
    C1B["async: fetchAlerts()\nJob-1B\ndispatcher: IO"]

    Root --> C1
    Root --> C2
    C1 --> C1A
    C1 --> C1B

    style Root fill:#4a90d9,color:#fff
    style C1 fill:#5a9e6f,color:#fff
    style C2 fill:#5a9e6f,color:#fff
    style C1A fill:#d0a040,color:#fff
    style C1B fill:#d0a040,color:#fff
```

**Rules enforced by the tree:**
- `viewModelScope` waits until Job-1 and Job-2 both complete.
- Job-1 (`loadDashboard`) waits until Job-1A and Job-1B both complete.
- Cancelling `viewModelScope` immediately cancels Job-1, Job-2, Job-1A, Job-1B.
- Job-1A failing (404 on stats) will cancel Job-1B and then Job-1 — unless using `supervisorScope`.

---

## 3. `coroutineScope { }` — all-or-nothing parallel work

`coroutineScope` is a **suspend function** that:

1. Creates a child scope inheriting the current context.
2. Runs the given block.
3. **Suspends the caller** until the block AND all coroutines launched inside it complete.
4. Propagates exceptions: if any child fails, **all siblings are cancelled**, then the exception is rethrown to the caller.

```kotlin
suspend fun loadDashboard(api: DogApiClient): Dashboard = coroutineScope {
    val stats  = async { api.listBreeds().size }    // Job-A
    val breed  = async { api.getBreed(id) }         // Job-B

    // Both GETs run in parallel
    // If either throws (e.g. 404), the other is cancelled

    Dashboard(
        stats = "breeds:${stats.await()}",
        alerts = breed.await().name
    )
    // coroutineScope waits for stats and breed before returning
}
```

### Failure propagation in `coroutineScope`

```mermaid
sequenceDiagram
    participant CS as coroutineScope
    participant A as async fetchStats
    participant B as async fetchAlerts (invalid ID)
    participant API as Dog API

    CS->>A: launch async
    CS->>B: launch async
    activate A
    activate B

    A->>API: GET /breeds
    B->>API: GET /breeds/00000000 (invalid)

    API-->>B: 404 — BreedNotFoundException
    Note over B: throws exception
    B-->>CS: exception propagates to scope

    CS->>A: cancel Job A
    deactivate A
    Note over A: CancellationException thrown inside A
    deactivate B

    CS-->>CS: rethrows BreedNotFoundException to caller
    Note over CS: loadDashboard throws — NOT returning a Dashboard
```

---

## 4. `supervisorScope { }` — partial success / isolated failures

`supervisorScope` works exactly like `coroutineScope` except it uses a `SupervisorJob` internally. The difference:

- A child that fails does **not** cancel its siblings.
- The exception from the failed child is **not** automatically rethrown to the parent.
- You must handle each child's failure individually (with `runCatching` or `try/catch` on `await()`).

```kotlin
suspend fun loadBreedWidgets(
    breedIds: List<String>,
    api: DogApiClient,
): List<String> = supervisorScope {

    breedIds.map { id ->
        async {
            runCatching { api.getBreed(id).name }
                .getOrNull()  // null for invalid IDs instead of crashing
        }
    }.mapNotNull { deferred ->
        deferred.await()     // each await may return null; mapNotNull filters those
    }
}
```

### Failure propagation in `supervisorScope`

```mermaid
sequenceDiagram
    participant SS as supervisorScope
    participant A as async Affenpinscher (OK)
    participant B as async INVALID ID (404)
    participant C as async Airedale (OK)
    participant API as Dog API

    SS->>A: launch async
    SS->>B: launch async
    SS->>C: launch async

    par three concurrent GETs
        A->>API: GET /breeds/affenpinscher
        B->>API: GET /breeds/00000000
        C->>API: GET /breeds/airedale-terrier
    end

    API-->>A: 200 — Affenpinscher
    A-->>SS: "Affenpinscher"

    API-->>B: 404 — exception
    Note over B: runCatching catches it → null
    B-->>SS: null

    API-->>C: 200 — Airedale Terrier
    C-->>SS: "Airedale Terrier"

    Note over SS: mapNotNull → ["Affenpinscher", "Airedale Terrier"]
    Note over SS: B's failure did NOT cancel A or C ✅
```

---

## 5. Side-by-side comparison: `coroutineScope` vs `supervisorScope`

```mermaid
flowchart LR
    subgraph cs [coroutineScope]
        direction TB
        P1[Parent] --> A1[Child A OK]
        P1 --> B1[Child B FAILS]
        B1 -- exception --> P1
        P1 -- cancels --> A1
        P1 -- rethrows --> Caller1[Caller gets exception]
    end

    subgraph ss [supervisorScope]
        direction TB
        P2[Parent] --> A2[Child A OK]
        P2 --> B2[Child B FAILS]
        B2 -- exception --> B2
        Note2[A continues unaffected]
        A2 --> Note2
        P2 --> Caller2[Caller gets partial results]
    end
```

| Aspect | `coroutineScope` | `supervisorScope` |
|--------|-----------------|-------------------|
| Child failure | Cancels all siblings | Only that child fails |
| Exception rethrown to caller? | Yes, automatically | Only if you rethrow it manually |
| Use case | All results required | Best-effort / partial success |
| Example | loadDashboard (need stats AND alerts) | loadWidgets (show what loaded) |

---

## 6. `Job` vs `SupervisorJob` in `CoroutineScope`

When building a long-lived scope manually, you choose the job type:

```kotlin
// Regular Job — one failing launch cancels the entire scope
val fragileScope = CoroutineScope(Job() + Dispatchers.IO)

// SupervisorJob — each launch is independent
val robustScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
```

```mermaid
flowchart TD
    subgraph fragile [CoroutineScope with Job]
        FRoot[Job]
        FL1[launch: fetchStats]
        FL2[launch: fetchCache — FAILS]
        FL3[launch: startSync]

        FRoot --> FL1
        FRoot --> FL2
        FRoot --> FL3

        FL2 -- exception --> FRoot
        FRoot -- cancels all --> FL1
        FRoot -- cancels all --> FL3
    end

    subgraph robust [CoroutineScope with SupervisorJob]
        SRoot[SupervisorJob]
        SL1[launch: fetchStats — continues]
        SL2[launch: fetchCache — FAILS]
        SL3[launch: startSync — continues]

        SRoot --> SL1
        SRoot --> SL2
        SRoot --> SL3

        SL2 -- exception isolated --> SL2
    end
```

**When to use each:**
- `Job()` — the scope's integrity depends on all coroutines; one failing means the whole operation is corrupt (e.g. a transaction).
- `SupervisorJob()` — independent coroutines that should not interfere with each other (e.g. `viewModelScope`, `MainScope`).

---

## 7. Unstructured coroutines — what goes wrong

```kotlin
// ❌ Unstructured: GlobalScope launches are invisible to the caller
class BreedScreen {
    fun onLoad() {
        GlobalScope.launch {         // NOT linked to screen lifecycle
            val breed = api.getBreed(id)
            updateUI(breed)          // screen may be gone!
        }
    }

    fun onDestroy() {
        // screen is gone, but GlobalScope coroutine is still running
        // → crash: "ViewBinding cannot be used after view is destroyed"
    }
}
```

```kotlin
// ✅ Structured: scope is tied to screen lifecycle
class BreedScreen {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun onLoad() {
        scope.launch {
            val breed = api.getBreed(id)
            updateUI(breed)   // safe: scope cancelled before screen is gone
        }
    }

    fun onDestroy() {
        scope.cancel()  // all coroutines stop here
    }
}
```

---

## 8. Scope context propagation

When a coroutine launches a child, the child **inherits** the parent's context but **always gets a new `Job`**:

```kotlin
coroutineScope {                    // creates scope with a new Job
    val parentJob = coroutineContext[Job]

    launch {                        // child gets new Job (child of parentJob)
        val childJob = coroutineContext[Job]
        println(childJob.parent === parentJob)  // true
    }
}
```

Cancellation flows **down** the tree:

```mermaid
flowchart TD
    subgraph tree [Job tree when parent is cancelled]
        Root["root.cancel()"]
        C1["Job-1: cancelled"]
        C2["Job-2: cancelled"]
        C3["Job-2.1: cancelled"]

        Root -->|"CancellationException propagates down"| C1
        Root --> C2
        C2 --> C3
    end
```

Exceptions flow **up** (unless `supervisorScope`):

```mermaid
flowchart BT
    C3["Job-2.1: throws IllegalStateException"]
    C2["Job-2: receives exception from child"]
    Root["root scope: rethrows / cancels all"]

    C3 -->|exception bubbles up| C2
    C2 -->|exception bubbles up| Root
```

---

## 9. Use cases

| Scenario | Builder / scope |
|----------|-----------------|
| Must have both stats and alerts to show dashboard | `coroutineScope` + two `async` |
| Load multiple UI widgets, show what succeeded | `supervisorScope` + `async` per widget + `runCatching` |
| Long-lived background sync | `CoroutineScope(SupervisorJob() + IO)` with explicit `cancel()` |
| Android ViewModel | `viewModelScope` (framework-provided, automatic cancel) |
| Unit tests | `runTest` from `kotlinx-coroutines-test` |

---

## 10. Drawbacks

| Drawback | Detail |
|----------|--------|
| `coroutineScope` is too strict | If you expect partial failures, it cancels more than needed → use `supervisorScope` |
| `supervisorScope` silences errors | Failing children are invisible unless you handle them explicitly |
| Manual scope leaks | Forgetting `scope.cancel()` in destructor causes leak |
| Deep scope nesting | Hard to reason about which scope owns which coroutine — keep hierarchy shallow |

---

## Exercise

In `Lesson05StructuredConcurrency.kt`:

1. **`fetchStats(api)`** — `"breeds:${api.listBreeds().size}"`
2. **`fetchAlerts(api)`** — calls `api.getBreed(KnownBreeds.INVALID)` which throws `BreedNotFoundException` (404)
3. **`loadDashboard(api)`** — `coroutineScope` with two `async` calls; observe that the 404 in `fetchAlerts` causes the entire dashboard to fail
4. **`loadBreedWidgets(breedIds, api)`** — `supervisorScope`; three IDs including `KnownBreeds.INVALID`; return only valid names

**Verify:** `./gradlew test --tests "Lesson05StructuredConcurrencyTest"`
