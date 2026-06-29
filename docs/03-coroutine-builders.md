# Lesson 03 — Coroutine Builders: `launch`, `Job`, and Coroutine Lifecycle

## 1. What is a coroutine builder?

A **coroutine builder** is a function that takes a lambda and **starts a coroutine**. The lambda becomes the coroutine's body. All builders require a `CoroutineScope` — either directly as a receiver or by being called inside one.

There are three primary builders:

| Builder | Return type | Calling style | Typical use |
|---------|-------------|---------------|-------------|
| `launch { }` | `Job` | `scope.launch { ... }` | Side effects, no result needed |
| `async { }` | `Deferred<T>` | `scope.async { ... }` | Parallel work that returns a value |
| `runBlocking { }` | `T` | `runBlocking { ... }` | Bridge to blocking world (tests, `main`) |

This lesson covers `launch` and `Job`. `async` is Lesson 04.

---

## 2. `launch` — fire-and-forget

`launch` starts a coroutine and immediately returns a `Job`. The caller continues running. The coroutine runs **concurrently**:

```kotlin
val scope = CoroutineScope(Dispatchers.IO)

val job: Job = scope.launch {
    val name = api.getBreed(KnownBreeds.AFFENPINSCHER).name
    println("Got: $name")                // may print at any time
}

println("launch returned") // prints BEFORE or CONCURRENTLY with the coroutine body
```

```mermaid
sequenceDiagram
    participant C as Caller
    participant J as Job (coroutine body)
    participant Net as Dog API

    C->>J: launch { } — starts coroutine
    Note over J: starts asynchronously
    C->>C: println("launch returned") ← immediate
    J->>Net: suspend: api.getBreed(...)
    Note over J: thread released during HTTP call
    Net-->>J: resume with breed
    J->>J: println("Got: Affenpinscher")
    Note over C: Caller may have moved on by now
```

### 2.1 Do you need `join()`?

`join()` is a **suspend** function that waits until the `Job` completes. Without it, the caller does not wait.

```kotlin
// WITHOUT join — caller continues immediately
val job = scope.launch { doWork() }
println("I run before doWork() finishes")

// WITH join — caller suspends until job completes
val job = scope.launch { doWork() }
job.join()
println("I run AFTER doWork() finishes")
```

**When is `join()` required explicitly?**

- When you launch inside a plain `CoroutineScope(...)` and need to wait.
- When processing a list of items concurrently and need all results before the next step.

**When is `join()` NOT required?**

- When launching inside `coroutineScope { }` — the scope waits automatically.
- When the launched coroutine is truly fire-and-forget (e.g., logging, analytics — you don't care when it finishes).

---

## 3. What happens when you do NOT wait for jobs?

This is perhaps the most important thing to understand about `launch`.

### 3.1 Case A — No join, scope outlives the caller

```kotlin
fun startBackgroundSync(scope: CoroutineScope) {
    scope.launch {
        delay(5000)                     // simulates slow work
        println("Sync complete")        // does this run?
    }
    println("startBackgroundSync returned") // always runs
}
```

```mermaid
gantt
    title Timeline: launch without join
    dateFormat X
    axisFormat %s

    section Caller thread
    startBackgroundSync returns :done, a1, 0, 1
    Caller does other work       :done, a2, 1, 10

    section Coroutine (on dispatcher pool)
    delay(5000) — suspended   :active, b1, 0, 5
    println("Sync complete")  :b2, 5, 6
```

The coroutine runs independently. If the scope lives long enough (e.g. the server is still running at t=5s), `"Sync complete"` prints. If the scope is cancelled before t=5s, the coroutine is killed at the next cancellation check.

### 3.2 Case B — No join, process exits

```kotlin
fun main() = runBlocking {
    val scope = CoroutineScope(Dispatchers.IO)
    scope.launch {
        delay(5000)
        println("This will NEVER print")  // process exits before 5s
    }
    // runBlocking block ends here — JVM exits
    // CoroutineScope(IO) does NOT block runBlocking
    println("main done")
}
```

```mermaid
sequenceDiagram
    participant MB as main() / runBlocking
    participant SC as CoroutineScope(IO)
    participant J as launched Job

    MB->>SC: CoroutineScope(IO) created
    MB->>J: scope.launch { delay(5000) ... }
    Note over J: delay(5000) — suspended
    MB->>MB: println("main done")
    MB->>MB: runBlocking exits — JVM EXITS
    Note over J: ❌ Killed mid-delay — println never runs
```

**The fix:** use `runBlocking` as your root scope, or `job.join()`:

```kotlin
fun main() = runBlocking {
    launch {          // launches inside runBlocking scope
        delay(5000)
        println("This WILL print") // runBlocking waits for all children
    }
    println("main continues")
} // runBlocking only returns after ALL children complete
```

### 3.3 Case C — Unstructured `GlobalScope` in a test

```kotlin
@Test
fun badTest() = runTest {
    GlobalScope.launch {  // NOT a child of runTest scope
        delay(100)
        results.add("item")  // may run AFTER test asserts!
    }
    // Test ends, asserts — GlobalScope coroutine may not have run yet
    assertEquals(listOf("item"), results)  // ❌ flaky: can be empty or correct
}
```

**The fix:** use `this` (the `TestScope`) as the scope:

```kotlin
@Test
fun goodTest() = runTest {
    launch {            // child of runTest scope
        delay(100)
        results.add("item")
    }
    advanceUntilIdle()  // advances virtual clock, runs all pending coroutines
    assertEquals(listOf("item"), results)  // ✅ stable
}
```

---

## 4. `Job` — the lifecycle object in depth

Every `launch` returns a `Job`. Every `async` returns a `Deferred<T>` which is a `Job`. Jobs form a **tree** that mirrors the scope hierarchy.

### 4.1 Job states

```mermaid
stateDiagram-v2
    direction LR

    [*] --> New : created with LAZY start
    New --> Active : start() or first suspend point
    Active --> Completing : body finishes, waiting for children
    Active --> Cancelling : cancel() called, or parent cancelled, or child fails
    Completing --> Completing : waiting for children
    Completing --> Completed : all children done
    Completing --> Cancelling : child fails in coroutineScope
    Cancelling --> Cancelled : all children cancelled + cleanup done

    Completed --> [*]
    Cancelled --> [*]
```

### 4.2 Key `Job` operations

```kotlin
val job = scope.launch {
    try {
        delay(1000)
        println("Done!")
    } finally {
        println("Cleanup!") // always runs, even on cancel
    }
}

// Test state
println(job.isActive)     // true while running
println(job.isCancelled)  // true after cancel()
println(job.isCompleted)  // true after either success or cancel

// Wait
job.join()               // suspend until complete

// Cancel
job.cancel()             // cooperative cancellation request
job.cancelAndJoin()      // cancel + join (shorthand)

// Callback
job.invokeOnCompletion { cause: Throwable? ->
    if (cause == null) println("Success")
    else println("Failed: $cause")
}
```

### 4.3 Parent-child job tree

When you launch inside a scope, the new `Job` becomes a **child** of the scope's `Job`. This creates a tree:

```mermaid
flowchart TD
    Root["Root Job\n(scope's Job)"]
    J1["Job: launch A"]
    J2["Job: launch B"]
    J3["Job: launch B.1\n(inside B)"]

    Root --> J1
    Root --> J2
    J2 --> J3
```

Rules:
1. **Parent cancels → all children cancel.** Cancelling the root cancels J1, J2, and J3.
2. **Child fails → parent fails.** If J1 throws, the Root Job cancels, which cancels J2 and J3 too (unless using `SupervisorJob`).
3. **Parent waits for all children.** `coroutineScope { }` does not return until J1, J2, and J3 all complete.

---

## 5. Parallel execution with `launch`

Use multiple `launch` calls to run things concurrently:

```kotlin
suspend fun processBreedIds(
    scope: CoroutineScope,
    breedIds: List<String>,
    api: DogApiClient,
): List<String> {
    val results = Collections.synchronizedList(mutableListOf<String>())

    val jobs = breedIds.map { id ->
        scope.launch {
            val name = api.getBreed(id).name   // HTTP GET, suspend
            results.add("processed:$name")
        }
    }

    jobs.joinAll()   // suspend until all jobs complete
    return results.toList()
}
```

**Timeline** — all three HTTP calls happen concurrently:

```mermaid
sequenceDiagram
    participant S as processBreedIds
    participant J1 as Job: Affenpinscher
    participant J2 as Job: Afghan Hound
    participant J3 as Job: Airedale Terrier
    participant Net as Dog API

    S->>J1: launch
    S->>J2: launch
    S->>J3: launch
    Note over S: calls joinAll() — suspends here

    par Three concurrent HTTP GETs
        J1->>Net: GET /breeds/affenpinscher
        J2->>Net: GET /breeds/afghan-hound
        J3->>Net: GET /breeds/airedale-terrier
    end

    Net-->>J1: resume → "Affenpinscher"
    J1->>J1: results.add("processed:Affenpinscher")

    Net-->>J2: resume → "Afghan Hound"
    J2->>J2: results.add("processed:Afghan Hound")

    Net-->>J3: resume → "Airedale Terrier"
    J3->>J3: results.add("processed:Airedale Terrier")

    Note over S: all jobs done → joinAll() resumes
    S->>S: return results
```

**Why use `launch` + `synchronizedList` here instead of `async`?**

- `launch` is used when you want to **fire** many tasks and **aggregate results via side effects** (writing to a shared list).
- `async` (Lesson 04) is cleaner when each coroutine produces a direct return value.

---

## 6. `runBlocking` — the blocking bridge

`runBlocking` is a builder that **blocks the calling thread** until the coroutine (and all its children) completes. It is for:

1. `main()` functions — to keep the process alive until async work is done.
2. Tests — though `runTest` from `kotlinx-coroutines-test` is preferred.
3. Legacy Java interop — bridging a non-suspend callsite.

```kotlin
fun main() = runBlocking {
    // This is a CoroutineScope — you can call suspend funs here
    val breeds = api.listBreeds()
    breeds.forEach { println(it.name) }
}
// Thread is BLOCKED until the entire block finishes
```

**What it does NOT do:**

- It does NOT make the inner code synchronous — suspend functions inside still release the internal event loop.
- It does NOT create parallelism — by default, everything runs on a single event-loop thread unless you use `withContext` or pass `Dispatchers.IO`.

---

## 7. Use cases

| Builder | Real-world use |
|---------|----------------|
| `launch` without join | Analytics event, fire-and-forget cache write |
| `launch` with `joinAll` | Parallel breed lookups where order doesn't matter |
| `launch` inside `coroutineScope` | Scoped fan-out — collect results before returning |
| `runBlocking` | Integration tests, CLI tools, `main()` |

---

## 8. Drawbacks

| Drawback | Detail |
|----------|--------|
| No result from `launch` | Use `async` when the computation produces a value |
| Exception escapes to scope | Uncaught exception in a child `launch` cancels the parent scope (unless `supervisorScope`) |
| Thread-safety needed for shared state | Multiple `launch` writes need `synchronized`, `Mutex`, or atomic structures |
| `runBlocking` deadlock | Calling `runBlocking` inside a coroutine on a single-thread dispatcher deadlocks |

---

## Exercise

In `Lesson03CoroutineBuilders.kt`, implement `processBreedIds`:

- For each breed ID in the input list, `launch` a child coroutine.
- Each child calls `api.getBreed(id).name` and adds `"processed:$name"` to `results`.
- Call `joinAll()` on the collected jobs before returning.

Observe how all three HTTP calls are started **before** any of them are awaited — true concurrency with a single scope.

**Verify:** `./gradlew test --tests "Lesson03CoroutineBuildersTest"`
