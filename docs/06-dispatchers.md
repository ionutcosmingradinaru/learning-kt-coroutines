# Lesson 06 — Dispatchers and `withContext`

## 1. What is a dispatcher?

A **`CoroutineDispatcher`** is the component that decides **which thread or thread pool** will execute a coroutine's code. It is the scheduler of the coroutine world.

When a continuation is resumed (see Lesson 02), the dispatcher answers: "which thread do I give this work to right now?"

```mermaid
flowchart LR
    Cont["Continuation.resume(value) called"]
    D["Dispatcher"]
    T1["Thread-1 (from pool)"]
    T2["Thread-2 (from pool)"]
    SM["State machine advances to next step"]

    Cont --> D
    D --> T1
    D --> T2
    T1 --> SM
    T2 --> SM
```

---

## 2. The four built-in dispatchers

### 2.1 `Dispatchers.Default` — CPU-bound work

```kotlin
withContext(Dispatchers.Default) {
    breeds.sortedBy { it.name }  // sorting, parsing, hashing
}
```

| Property | Value |
|----------|-------|
| Thread pool size | `max(2, CPU cores)` |
| Shared with | `Dispatchers.IO` (same thread pool, different limits) |
| Best for | Sorting, parsing JSON, computing hashes, image decoding |
| Avoid | Blocking I/O (clogs the limited pool) |

### 2.2 `Dispatchers.IO` — blocking I/O

```kotlin
withContext(Dispatchers.IO) {
    api.getBreed(id)           // HTTP GET (Ktor wraps NIO, but still "IO" context)
    File("data.json").readText()  // actual blocking file read
    database.query(sql)           // JDBC blocking query
}
```

| Property | Value |
|----------|-------|
| Thread pool size | Up to 64 threads (or `kotlinx.coroutines.io.parallelism` system property) |
| Shared with | `Dispatchers.Default` (they share threads, IO adds extras) |
| Best for | Network, disk, database, anything that blocks a thread |
| Avoid | CPU-heavy computation (wastes an IO slot that should wait for I/O) |

### 2.3 `Dispatchers.Main` — UI thread

```kotlin
withContext(Dispatchers.Main) {
    textView.text = breed.name  // must run on Android main thread
}
```

| Property | Value |
|----------|-------|
| Thread | Single UI thread |
| Requires | Platform dependency: `kotlinx-coroutines-android` (Android) or `kotlinx-coroutines-swing`, etc. |
| Best for | Updating UI after loading data on IO |
| Avoid | Anything CPU or I/O heavy — blocks UI |

### 2.4 `Dispatchers.Unconfined` — caller's thread, no redispatch

```kotlin
withContext(Dispatchers.Unconfined) {
    // Starts on whatever thread called it
    // After first suspension point, resumes on whatever thread resumed it
}
```

| Property | Value |
|----------|-------|
| Thread | Starts on caller; resumes on whatever thread fires the continuation |
| Use case | Advanced: custom testing, trampolining, tight actor loops |
| Avoid | Production application code — thread is unpredictable |

---

## 3. Thread pool architecture — how Default and IO share threads

Default and IO use the same `CoroutineScheduler` under the hood, but with different **limits**:

```mermaid
flowchart TD
    subgraph scheduler [CoroutineScheduler — shared thread pool]
        T1["Worker-1"]
        T2["Worker-2"]
        T3["Worker-3"]
        TN["Worker-N (up to 64)"]
    end

    Default["Dispatchers.Default\nmax = CPU cores\nCPU permit required"]
    IO["Dispatchers.IO\nmax = 64\nI/O permit required"]

    Default --> T1
    Default --> T2
    IO --> T1
    IO --> T2
    IO --> T3
    IO --> TN
```

- A `Default` task needs a **CPU permit** — at most `nCPUs` can run simultaneously.
- An `IO` task needs an **IO permit** — at most 64 can run simultaneously.
- The same physical threads may alternate between Default and IO tasks — the permit system provides back-pressure.

---

## 4. `withContext` — switching dispatchers

`withContext(context)` is the main way to change dispatcher inside a coroutine:

```kotlin
suspend fun loadFormattedBreedName(breedId: String, api: DogApiClient): String {
    // Step 1: fetch on IO pool (blocking I/O)
    val breed = withContext(Dispatchers.IO) {
        api.getBreed(breedId)
    }
    // Automatically resumed on original dispatcher after withContext returns

    // Step 2: format on Default pool (CPU work)
    val formatted = withContext(Dispatchers.Default) {
        breed.name.uppercase()
    }

    return formatted
}
```

**Thread timeline:**

```mermaid
sequenceDiagram
    participant OD as Original Dispatcher (e.g. Main)
    participant IO as Dispatchers.IO pool
    participant DEF as Dispatchers.Default pool

    Note over OD: loadFormattedBreedName starts on Main

    OD->>IO: withContext(IO) — suspend & switch
    activate IO
    IO->>IO: api.getBreed(breedId) — HTTP GET
    IO->>IO: JSON decoded → DogBreed
    deactivate IO
    IO->>OD: resume on original dispatcher (Main)

    Note over OD: breed object available

    OD->>DEF: withContext(Default) — suspend & switch
    activate DEF
    DEF->>DEF: breed.name.uppercase()
    deactivate DEF
    DEF->>OD: resume on original dispatcher (Main)

    Note over OD: returns formatted string
```

Key behaviour: **`withContext` always restores the original dispatcher** when it returns. The outer coroutine continues where it was, on its original thread.

---

## 5. What happens inside `withContext`

Under the hood, `withContext` is equivalent to `async(context) { ... }.await()` but implemented more efficiently:

1. It creates a new child continuation with the specified context.
2. The continuation is submitted to the new dispatcher.
3. The original coroutine **suspends** (releases its dispatcher's thread).
4. The new dispatcher picks up the continuation on one of its threads.
5. The block runs.
6. When the block finishes, the result is passed back via `resume`.
7. The original dispatcher is asked to schedule the continuation with the result.
8. The original coroutine resumes.

```mermaid
sequenceDiagram
    participant C as Coroutine (on Main)
    participant DM as Dispatcher.Main queue
    participant DI as Dispatcher.IO queue
    participant TI as IO Worker Thread

    C->>DI: withContext(IO) { ... } — post task to IO
    Note over C: SUSPEND — Main thread released
    DM->>DM: Main is free for other UI work

    DI->>TI: schedule task on IO thread
    activate TI
    TI->>TI: execute block: api.getBreed(id)
    deactivate TI

    TI->>DM: resume(result) — post to Main
    DM->>C: resume coroutine on Main thread
    Note over C: continues with result
```

---

## 6. Dispatcher selection guide

```mermaid
flowchart TD
    Start["What does my code do?"]

    Start --> CPU{"Compute-intensive?\nsort, parse, hash, compress"}
    Start --> IO_Q{"I/O-intensive?\nHTTP, disk, DB (JDBC), legacy blocking"}
    Start --> UI_Q{"Update UI?\nAndroid/Desktop View, Compose"}
    Start --> Test{"Testing coroutines?\nunit tests"}

    CPU --> Default["Dispatchers.Default"]
    IO_Q --> IO["Dispatchers.IO"]
    UI_Q --> Main["Dispatchers.Main"]
    Test --> TestD["TestCoroutineDispatcher\nor UnconfinedTestDispatcher"]
```

---

## 7. Common mistakes

### 7.1 Putting CPU work on IO

```kotlin
// ❌ CPU work on IO pool — wastes an IO slot waiting, blocks an IO thread
withContext(Dispatchers.IO) {
    breeds.sortedBy { it.name }.take(10)  // pure computation
}

// ✅ CPU work on Default
withContext(Dispatchers.Default) {
    breeds.sortedBy { it.name }.take(10)
}
```

### 7.2 Blocking on Default

```kotlin
// ❌ Blocking call on Default — clogs the limited CPU pool
withContext(Dispatchers.Default) {
    Thread.sleep(100)     // blocks the thread
    File("x.json").readText()  // blocking file I/O
}

// ✅ Blocking on IO
withContext(Dispatchers.IO) {
    Thread.sleep(100)
    File("x.json").readText()
}
```

### 7.3 Over-switching context

```kotlin
// ❌ switching context for every tiny operation — overhead
suspend fun getNames(ids: List<String>): List<String> =
    ids.map { id ->
        withContext(Dispatchers.IO) { api.getBreed(id).name } // switch per item
    }

// ✅ one withContext block for the whole batch
suspend fun getNames(ids: List<String>): List<String> =
    withContext(Dispatchers.IO) {
        ids.map { id -> api.getBreed(id).name }
    }
```

### 7.4 `Dispatchers.Main` on plain JVM

```kotlin
// ❌ Throws if no Main dispatcher is registered (plain JVM project)
withContext(Dispatchers.Main) { ... }
```

`Dispatchers.Main` requires a platform-specific dependency:
- Android: `kotlinx-coroutines-android`
- Swing: `kotlinx-coroutines-swing`
- JavaFX: `kotlinx-coroutines-javafx`

This project (plain JVM) does not have a Main dispatcher — IO and Default are used instead.

---

## 8. `CoroutineContext` + Dispatcher

A dispatcher is just one element in `CoroutineContext`. You can combine it with other elements:

```kotlin
val context = Dispatchers.IO +
    CoroutineName("BreedFetch") +
    CoroutineExceptionHandler { _, e -> log.error(e) }

scope.launch(context) {
    api.getBreed(id)  // runs on IO, named "BreedFetch", exception logged
}
```

---

## 9. Use cases

| Use case | Dispatcher |
|----------|-----------|
| `api.getBreed(id)` via Ktor (non-blocking NIO) | `IO` (or `Default` — Ktor suspends properly on either) |
| `File.readText()`, JDBC query | `IO` (blocking calls) |
| `sortedBy`, `map`, `filter`, JSON parsing | `Default` |
| UI label text, RecyclerView adapter update | `Main` |
| Coroutine tests with virtual time | `UnconfinedTestDispatcher` |

---

## 10. Drawbacks

| Drawback | Detail |
|----------|--------|
| `withContext` overhead | Not free — involves a dispatch + resume cycle; batch work in one block |
| IO pool exhaustion | 64 threads is generous but not infinite; avoid holding IO threads with `Thread.sleep` |
| Main-thread starvation | Long CPU work on `Main` freezes UI — always move to `Default` |
| No `Main` on plain JVM | Need platform dependency to use `Dispatchers.Main` |
| Thread-local variables lost | `ThreadLocal` values are not propagated across dispatcher switches; use `ThreadContextElement` |

---

## Exercise

In `Lesson06Dispatchers.kt`:

1. **`formatBreedNameOnDefault(name)`** — `withContext(Dispatchers.Default) { name.uppercase() }` (CPU transformation)
2. **`fetchBreedOnIo(breedId, api)`** — `withContext(Dispatchers.IO) { api.getBreed(breedId) }` (I/O operation)
3. **`loadFormattedBreedName(breedId, api)`** — chain: fetch on IO, then format on Default

Observe how execution switches between pools and returns to the original context automatically.

**Verify:** `./gradlew test --tests "Lesson06DispatchersTest"`
