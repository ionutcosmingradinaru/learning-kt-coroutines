# Lesson 01 — Introduction to Coroutines

## 1. The problem coroutines solve

Most real applications spend most of their time **waiting**: waiting for a network response, a database query, a file read, a timer. Modern JVM programs have two classical answers to that wait:

### Classic answer 1 — blocking threads

```kotlin
// Blocking: the OS thread stalls until the HTTP response arrives
val breed = httpClient.get("https://dogapi.dog/api/v2/breeds/id")
```

You need **one thread per concurrent request**. Threads are expensive:
- ~1 MB of stack memory each
- OS-level scheduling (kernel context-switch overhead)
- Typically limited to ~a few thousand before the JVM crashes

A server handling 10,000 concurrent requests must keep 10,000 threads alive — mostly doing nothing but sleeping.

### Classic answer 2 — callbacks / Futures

```kotlin
httpClient.getAsync("https://dogapi.dog/api/v2/breeds/id")
    .thenApply { breed ->
        database.save(breed)
    }
    .thenApply { result ->
        notifyUser(result)
    }
```

Non-blocking, but the logic is fragmented. Error handling, loops, and sequential steps become a deeply nested tree — "callback hell" or "pyramid of doom".

### Coroutines — the third way

A coroutine lets you write **sequential-looking code** that is **non-blocking under the hood**:

```kotlin
// Reads like blocking code, but thread is NOT blocked
val breed = api.getBreed(id)   // suspend point: releases thread, resumes later
database.save(breed)           // runs after resume
notifyUser(breed.name)
```

The secret is **suspension**: when `api.getBreed(id)` is waiting for the network, the coroutine **suspends** — it saves its state and gives the thread back to the pool. When the response arrives, the runtime **resumes** the coroutine exactly where it left off.

```mermaid
sequenceDiagram
    participant T as Thread-1 (pool)
    participant C1 as Coroutine A
    participant C2 as Coroutine B
    participant Net as Network

    Note over T: Thread-1 is free
    T->>C1: resume and run
    activate C1
    C1->>Net: start HTTP GET (non-blocking)
    Note over C1: suspend — saves state
    deactivate C1
    Note over T: Thread-1 is free again!

    T->>C2: resume and run a different coroutine
    activate C2
    C2->>C2: do CPU work
    deactivate C2

    Net-->>C1: response arrives
    T->>C1: resume C1 where it left off
    activate C1
    C1->>C1: process response
    deactivate C1
```

One thread can interleave thousands of suspended coroutines. No extra threads, no callbacks.

---

## 2. Threads vs coroutines — a full comparison

| Aspect | OS Thread | Coroutine |
|--------|-----------|-----------|
| Memory cost | ~1 MB stack | A few hundred bytes (heap object) |
| Scheduling | OS kernel | Kotlin runtime (cooperative) |
| Parallelism | True parallel (multi-core) | Parallel only with `Dispatchers.Default` |
| Blocking call | Stalls the thread | Should use `withContext(IO)` |
| Context switch | Kernel trap (~microseconds) | Function call (~nanoseconds) |
| Creation cost | High | Very low |
| Cancellation | `Thread.interrupt` (unreliable) | Structured, cooperative |
| Error handling | `UncaughtExceptionHandler` | Structured scope propagation |

---

## 3. Core vocabulary

Before writing a single coroutine, understand these four concepts. Everything else builds on them.

### 3.1 `CoroutineContext`

A `CoroutineContext` is an **immutable map** of elements. Each element is keyed by its type:

| Element | What it controls |
|---------|-----------------|
| `Job` | Lifecycle: active, cancelling, cancelled |
| `CoroutineDispatcher` | Which thread pool runs the coroutine |
| `CoroutineName` | Debug name shown in logs/stack traces |
| `CoroutineExceptionHandler` | What to do with uncaught exceptions |

You combine elements with `+`:

```kotlin
val context = Dispatchers.IO + CoroutineName("FetchBreeds") + Job()
```

When you `launch`, the child inherits the parent's context but gets a **new `Job`** as a child of the parent's `Job`.

### 3.2 `Job`

A `Job` is the **lifecycle handle** of a coroutine. Every coroutine has exactly one `Job`. It forms a parent-child tree.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> New : created (lazy start)
    New --> Active : start() / launch
    Active --> Completing : body finishes normally
    Active --> Cancelling : cancel() or child failure
    Completing --> Completed : all children completed
    Completing --> Cancelling : child fails
    Cancelling --> Cancelled : cleanup done
    Cancelled --> [*]
    Completed --> [*]
```

Key operations:
```kotlin
val job = scope.launch { ... }
job.cancel()         // request cancellation
job.join()           // suspend until job completes
job.isActive         // true if still running
job.isCancelled      // true if cancelled
job.isCompleted      // true if done (success or failure)
job.invokeOnCompletion { cause -> ... } // callback on finish
```

### 3.3 `CoroutineDispatcher`

Decides **which thread** runs the coroutine code. Covered deeply in Lesson 06.

### 3.4 `CoroutineScope`

A `CoroutineScope` is a **container** that holds a `CoroutineContext`. Every coroutine must be launched inside a scope. When the scope is cancelled, all coroutines in it are cancelled. This is the foundation of **structured concurrency**.

---

## 4. `CoroutineScope` types — the full taxonomy

This is the most important table in the course. Choosing the wrong scope causes resource leaks.

### 4.1 `GlobalScope` — avoid in production

```kotlin
GlobalScope.launch {
    // Lives until the JVM process exits
    api.getBreed(id)
}
```

- Tied to the **JVM process**, not to any screen or request.
- Cancellation never happens automatically.
- In servers: if a request finishes but the coroutine is still running, it wastes resources and may write to a closed DB connection.
- In Android: if the user navigates away, the coroutine keeps consuming memory and making network calls.
- **Rule: never use `GlobalScope` in production app code.**

### 4.2 `CoroutineScope(context)` — manual lifecycle scope

```kotlin
class BreedRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun startBackgroundSync() {
        scope.launch { /* runs on IO pool */ }
    }

    fun destroy() {
        scope.cancel() // cancel all children — call from onDestroy / shutdown hook
    }
}
```

- You control when it starts and when it ends.
- You **must** call `scope.cancel()` manually at lifecycle end.
- If you forget: coroutines live forever (same problem as `GlobalScope`).
- `SupervisorJob()` vs `Job()`:
  - `Job()` — one child failure cancels all siblings and the scope
  - `SupervisorJob()` — each child is independent; failures stay isolated

### 4.3 `coroutineScope { }` — structured suspending scope

```kotlin
suspend fun loadDashboard(): Dashboard = coroutineScope {
    val stats = async { api.listBreeds().size }
    val breed  = async { api.getBreed(id) }
    Dashboard(stats.await(), breed.await())
}
// coroutineScope returns ONLY after both async children complete (or fail)
```

- A **suspend function** that creates a temporary scope.
- The caller is **suspended** until all children finish.
- If any child throws, **all siblings are cancelled** and the exception propagates to the caller.
- Does NOT create a new `Job` root; it inherits the parent's cancellation.
- **Use when:** you need parallel work inside a suspend function and want all-or-nothing semantics.

### 4.4 `supervisorScope { }` — partial-failure scope

```kotlin
suspend fun loadWidgets(): List<String> = supervisorScope {
    widgetIds.map { id ->
        async {
            runCatching { api.getBreed(id).name }.getOrNull()
        }
    }.mapNotNull { it.await() }
}
// If one breed ID is invalid (404), others continue
```

- Like `coroutineScope` but uses a `SupervisorJob` internally.
- Child failures do **not** cancel siblings.
- The exception from a child is **not re-thrown** to the parent scope — each child must handle its own errors.
- **Use when:** you want best-effort success (load what you can, skip failures).

### 4.5 `MainScope()` — convenience for UI

```kotlin
class MyPresenter {
    private val scope = MainScope() // CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun loadBreeds() {
        scope.launch {
            val breeds = withContext(Dispatchers.IO) { api.listBreeds() }
            view.showBreeds(breeds) // back on Main
        }
    }

    fun destroy() = scope.cancel()
}
```

- Combines `SupervisorJob` + `Dispatchers.Main`.
- Convenient for presenters/controllers not using a framework lifecycle.

### 4.6 Framework-provided scopes (Android)

```kotlin
// In ViewModel — cancelled when ViewModel is cleared
viewModelScope.launch { ... }

// In Fragment/Activity — cancelled on lifecycle DESTROY
lifecycleScope.launch { ... }
lifecycleScope.launchWhenStarted { ... } // only runs while Started
```

These are the right scopes for Android production code. The framework cancels them automatically.

### Summary diagram — scope lifecycle comparison

```mermaid
flowchart TD
    subgraph process [JVM Process lifetime]
        GS["GlobalScope ❌\n(never cancelled)"]
    end

    subgraph manual [Manual lifecycle]
        CS["CoroutineScope(Job)\n⚠️ must cancel() manually"]
    end

    subgraph suspend [Inside a suspend function]
        direction LR
        CSC["coroutineScope { }\n✅ all-or-nothing\ncancels siblings on failure"]
        SS["supervisorScope { }\n✅ partial success\nfailures isolated per child"]
    end

    subgraph framework [Framework lifecycle — Android]
        VM["viewModelScope\n✅ cancelled on ViewModel.onCleared()"]
        LC["lifecycleScope\n✅ cancelled on lifecycle DESTROY"]
    end
```

---

## 5. Coroutine context inheritance

When you launch a child coroutine, context elements are **inherited** from the parent:

```kotlin
val scope = CoroutineScope(
    Dispatchers.Main + CoroutineName("Root") + SupervisorJob()
)

scope.launch {
    // inherits: Dispatchers.Main, CoroutineName("Root")
    // gets a NEW Job that is a child of SupervisorJob
    launch(Dispatchers.IO) {
        // overrides dispatcher to IO, still inherits CoroutineName
        // gets another new child Job
    }
}
```

Context **merge rules**:
- Elements explicitly provided override the parent's elements of the same type.
- `Job` is **always** a new child job (never inherited directly — that would break the tree).

```mermaid
flowchart TD
    Root["Root Scope\nDispatcher: Main\nJob: SupervisorJob\nName: Root"]
    C1["launch\nDispatcher: Main (inherited)\nJob: Job1 (child of Root)\nName: Root (inherited)"]
    C2["launch(Dispatchers.IO)\nDispatcher: IO (override)\nJob: Job2 (child of Root)\nName: Root (inherited)"]
    C3["launch inside C1\nDispatcher: Main\nJob: Job3 (child of Job1)"]

    Root --> C1
    Root --> C2
    C1 --> C3
```

---

## 6. What is structured concurrency?

Structured concurrency is a **guarantee**: a coroutine scope cannot exit until all the coroutines launched inside it have completed. This prevents the "leaked coroutine" problem that plagues callback-based code.

```kotlin
// Without structured concurrency (GlobalScope) — DANGEROUS
fun loadAndShow() {
    GlobalScope.launch { // fire and forget
        val name = api.getBreed(id).name // may run forever
        updateUI(name)                   // UI may be gone!
    }
    // returns immediately — coroutine is detached
}

// With structured concurrency — SAFE
suspend fun loadAndShow() = coroutineScope {
    val name = async { api.getBreed(id).name }.await()
    updateUI(name) // only runs when coroutine is done
    // coroutineScope returns only when ALL children are done
}
```

---

## 7. Use cases for coroutines

| Scenario | Why coroutines help |
|----------|---------------------|
| Fetching many dog breeds in parallel | `async` + `awaitAll` without spawning threads |
| Streaming paginated API results | `flow { emit() }` |
| Cancelling in-progress search when query changes | Structured cancellation — cancel previous `Job` |
| Android ViewModel loading data | `viewModelScope.launch` + auto-cancel on clear |
| Server request handling | Request-scoped `CoroutineScope` — all I/O cancels if request times out |

---

## 8. Drawbacks and pitfalls

| Pitfall | Description | Fix |
|---------|-------------|-----|
| `GlobalScope` leak | Coroutines outlive their callers | Use scoped builders |
| Forgetting `cancel()` | Manual scope leaks | Always pair `CoroutineScope(...)` with `cancel()` in destructor |
| Blocking on IO thread | `Thread.sleep` inside coroutine | Use `delay` or `withContext(IO)` |
| Swallowing `CancellationException` | `catch (e: Exception)` catches cancellation | Always rethrow `CancellationException` |
| Over-parallelism | 1000 `async` calls hammering an API | Use `flatMapMerge(concurrency = N)` or semaphore |

---

## Exercise

Implement `fetchBreedNamesConcurrently` in `Lesson01Introduction.kt`:

- For each `breedId` in the default list (`KnownBreeds.AFFENPINSCHER`, `KnownBreeds.AFGHAN_HOUND`), launch a child coroutine that calls `api.getBreed(id).name`.
- Accumulate results in a `synchronizedList`.
- `join()` all jobs before returning.

**Observe:** the two HTTP calls run **concurrently** (both launch before either joins), but without blocking any thread.

**Verify:** `./gradlew test --tests "Lesson01IntroductionTest"`
