# Lesson 02 — Suspend Functions: How They Work Under the Hood

## 1. What does `suspend` actually mean?

When you write `suspend fun`, you are telling the Kotlin compiler: "this function may pause execution, release the calling thread, and be resumed later — possibly on a different thread". The word `suspend` appears in your source code, but the compiler transforms it heavily before it reaches the JVM.

Let's see what that transformation looks like.

---

## 2. The `Continuation` — the engine of suspension

The key interface is `Continuation<T>` in the Kotlin standard library:

```kotlin
// Simplified from kotlinx.coroutines
interface Continuation<in T> {
    val context: CoroutineContext

    /** Called when the suspended computation finishes successfully with [value] */
    fun resumeWith(result: Result<T>)
}
```

Think of a `Continuation` as a **bookmark + return address**: it stores everything a function needs to know to continue where it left off when a result becomes available.

Two convenience extensions:
```kotlin
continuation.resume(value)          // success path
continuation.resumeWithException(e) // failure path
```

---

## 3. What the compiler does to your `suspend` function

Consider a simple suspend function:

```kotlin
// What you write
suspend fun loadBreedLabel(api: DogApiClient): String {
    val breedId = fetchFirstBreedId(api)   // suspension point 1
    val name    = fetchBreedName(api, breedId) // suspension point 2
    return "$name ($breedId)"
}
```

The Kotlin compiler transforms this into a **state machine** that looks roughly like:

```kotlin
// What the compiler generates (simplified — real bytecode is similar)
fun loadBreedLabel(api: DogApiClient, continuation: Continuation<String>): Any {

    val sm = continuation as? LoadBreedLabelSM ?: LoadBreedLabelSM(continuation)

    when (sm.label) {
        0 -> {
            sm.label = 1
            val result = fetchFirstBreedId(api, sm)  // pass SM as continuation
            if (result == COROUTINE_SUSPENDED) return COROUTINE_SUSPENDED
            sm.breedId = result as String
            // fall through to label 1 if not suspended
        }
        1 -> {
            sm.breedId = sm.result as String
            sm.label = 2
            val result = fetchBreedName(api, sm.breedId, sm)
            if (result == COROUTINE_SUSPENDED) return COROUTINE_SUSPENDED
            sm.name = result as String
        }
        2 -> {
            sm.name = sm.result as String
            val label = "${sm.name} (${sm.breedId})"
            sm.originalContinuation.resume(label) // done!
            return label
        }
    }
    return COROUTINE_SUSPENDED
}
```

The state machine (`sm`) is a heap object that stores:
- `label` — which step we are at (0, 1, 2 …)
- Local variables captured at each step (`breedId`, `name`)
- A reference to the **outer continuation** to call when fully done

This is why suspending does not consume stack space — there is **no call stack frame** held during suspension; everything is in a heap object.

---

## 4. Who resumes the coroutine, and how?

This is the most common question beginners have. The answer depends on **what you are waiting for**.

### 4.1 Scenario: `delay(100)`

```kotlin
suspend fun wait100ms() {
    delay(100)       // suspend here
    println("done")  // resume here
}
```

Sequence of events:

```mermaid
sequenceDiagram
    participant C as Coroutine (state machine)
    participant D as Dispatcher (e.g. Default pool)
    participant S as CoroutineScheduler (internal timer)

    C->>S: delay(100ms) — register timer callback
    Note over C: Continuation saved in heap
    Note over C: returns COROUTINE_SUSPENDED
    Note over D: Thread is released back to pool

    Note over S: 100ms elapses

    S->>D: schedule continuation.resume(Unit)
    D->>D: pick a free thread from pool
    D->>C: call continuation.resumeWith(Success(Unit))
    Note over C: state machine: label = next step
    C->>C: println("done")
```

The `delay` implementation calls `continuation.invokeOnTimeout` on the `CoroutineScheduler`'s internal timer. When the timer fires, it calls `continuation.resume(Unit)` — which posts a task to the dispatcher.

### 4.2 Scenario: `api.getBreed(id)` (network IO via Ktor)

```kotlin
suspend fun loadName(id: String): String {
    val breed = api.getBreed(id)  // HTTP GET, suspend here
    return breed.name
}
```

```mermaid
sequenceDiagram
    participant C as Coroutine
    participant K as Ktor HttpClient
    participant OS as OS async I/O (NIO selector)
    participant D as Dispatcher

    C->>K: getBreed(id) — wraps NIO call in suspend
    K->>OS: register socket channel + continuation callback
    Note over C: Continuation stored in NIO callback
    Note over C: returns COROUTINE_SUSPENDED
    Note over D: Thread returned to pool

    OS-->>K: socket readable (data arrived)
    K->>K: decode JSON → DogBreed
    K->>D: schedule continuation.resume(DogBreed)
    D->>C: continuation.resumeWith(Success(DogBreed))
    Note over C: resumes with breed object
    C->>C: return breed.name
```

Ktor's `CIO` engine uses Java NIO (non-blocking I/O). The OS notifies a selector thread when the socket has data. The selector decodes the response and **calls `continuation.resume(result)`** on the dispatcher — which schedules the coroutine continuation on an available thread.

**The critical insight:** the OS or I/O library is always the one that signals "the data is ready". The coroutine runtime then schedules the continuation on the dispatcher. No thread is wasted waiting.

### 4.3 The full call chain

```mermaid
flowchart TD
    A[Your suspend fun] -- calls --> B[Ktor / delay / withContext]
    B -- registers --> C[OS callback / timer / selector]
    B -- returns COROUTINE_SUSPENDED --> D[Dispatcher: thread returned to pool]
    C -- fires when ready --> E[continuation.resume called]
    E -- posts task --> D
    D -- schedules on free thread --> F[State machine advances to next label]
    F -- might call --> A
```

---

## 5. What happens if you call a suspend function but do NOT await it?

This is one of the most important questions in coroutines. The answer depends on **how** you call it.

### 5.1 You cannot call `suspend fun` without a builder — compile error

```kotlin
fun main() {
    loadBreedLabel() // ❌ compile error: "Suspend function can only be called from a coroutine"
}
```

The compiler enforces that all `suspend` call sites are themselves inside a `suspend` context or a builder.

### 5.2 `launch` without `join()` — fire and forget

```kotlin
fun example() {
    val scope = CoroutineScope(Dispatchers.IO)
    val job = scope.launch {
        val name = api.getBreed(id).name  // network call
        println("Loaded: $name")
    }
    println("After launch")  // runs IMMEDIATELY — does NOT wait
    // job is running in background, we do not join it
    // If the process exits here, the coroutine is killed mid-flight!
}
```

Timeline:

```mermaid
sequenceDiagram
    participant Main as main() thread
    participant J as Job (coroutine)
    participant Net as Network

    Main->>J: launch { ... }
    Note over J: starts running asynchronously
    Main->>Main: println("After launch") — runs immediately!
    J->>Net: suspend: HTTP GET
    Note over Main: function may return here

    alt Process continues long enough
        Net-->>J: resume with breed
        J->>J: println("Loaded: ...")
    else Process exits before network returns
        Note over J: ❌ Coroutine killed — println never runs
    end
```

**Consequences of fire-and-forget without structured concurrency:**
- The function returns **before** the coroutine completes.
- If the scope is later cancelled (e.g. screen destroyed), the coroutine stops mid-flight — DB writes may be partial, UI updates may crash (NPE on null view).
- In a `runBlocking` test, the test will end and the JVM will exit before the coroutine finishes.

### 5.3 `launch` inside `coroutineScope { }` — safe fire and forget

```kotlin
suspend fun loadAll(): List<String> = coroutineScope {
    val job1 = launch { results.add(api.getBreed(id1).name) }
    val job2 = launch { results.add(api.getBreed(id2).name) }
    // coroutineScope WAITS here until both children finish
    results.toList()
}
// returns only after job1 AND job2 are done — even without explicit join()
```

`coroutineScope` **automatically waits for all children**. You do not need `join()` explicitly — but it is still good practice to be explicit when the order matters.

### 5.4 `runBlocking` — the bridge

```kotlin
fun main() = runBlocking {
    val name = api.getBreed(id).name  // safe here — runBlocking waits
    println(name)
}
// runBlocking blocks the calling thread until the entire block + all children finish
```

`runBlocking` creates a new `CoroutineScope` on the current thread and **blocks** until all coroutines in it complete. Used in `main()` functions and tests. **Never** nest `runBlocking` inside a running coroutine — it will deadlock the thread.

### 5.5 Summary table — what happens with each pattern

| Call pattern | Does caller wait? | Coroutine lifecycle | Safe? |
|---|---|---|---|
| `launch { }` without `join` | No, immediate return | Runs until done or scope cancelled | Depends on scope |
| `launch { }` + `join()` | Yes, suspends caller | Runs until done or scope cancelled | Yes |
| `async { }.await()` | Yes, suspends caller | Runs until done or scope cancelled | Yes |
| `launch` inside `coroutineScope { }` | Yes, scope waits automatically | All children must complete before scope returns | Yes |
| `GlobalScope.launch` | No | Runs until JVM exits | No — leaks |
| `runBlocking { }` | Yes, **blocks** the thread | All children must complete | Only for tests/main |

---

## 6. The continuation chain — deep call stacks

In a real coroutine, many suspend functions call each other. Each creates its own state machine, and they form a **linked list of continuations**:

```mermaid
flowchart LR
    A["loadBreedLabel()\nstate machine\nlabel: 1"]
    B["fetchFirstBreedId()\nstate machine\nlabel: 0"]
    C["api.listBreeds()\nKtor internal\nNIO callback"]

    A -- "outer continuation ref" --> B
    B -- "outer continuation ref" --> C
    C -- "IO callback in OS" --> OS[OS NIO selector]
```

When the OS fires the NIO callback, Ktor calls `C.resume(breedList)`, which advances B's state machine, which calls `A.resume(breedId)`, which advances A's state machine to the next step.

This is the **coroutine call stack** — but stored in heap objects rather than the JVM stack. It can be many levels deep without stack overflow.

---

## 7. `suspend` vs `blocking` — how to tell

| You see this | What actually happens |
|---|---|
| `delay(100)` | Releases thread for 100 ms; timer resumes continuation |
| `api.getBreed(id)` (Ktor) | Registers NIO callback; Ktor resumes continuation on data |
| `withContext(IO) { ... }` | Switches dispatcher; resumes on IO thread |
| `Thread.sleep(100)` inside coroutine | **Blocks the thread!** — Bad practice |
| `synchronized(lock)` inside coroutine | **Blocks the thread if lock is held** — Bad; use `Mutex` instead |
| `channel.receive()` | Suspends until sender sends; resumed by the sender |

---

## 8. Use cases for `suspend` functions

- **HTTP client wrappers** — `suspend fun listBreeds(): List<DogBreed>`
- **Repository functions** — all DB / API / file operations
- **Retry helpers** — `suspend` loop with `delay` exponential backoff
- **Orchestrators** — call multiple suspend functions sequentially

## Drawbacks

| Drawback | Detail |
|---|---|
| Viral `suspend` | Callers must be `suspend` or use a builder; can spread through the codebase |
| Stack trace readability | In exceptions, coroutine stack traces can look unusual without `-ea` or debug mode |
| `Thread.sleep` vs `delay` | Accidental blocking calls inside suspend funs are not caught at compile time |
| Not callable from Java easily | Java code cannot call `suspend` functions naturally; need wrappers |

---

## Exercise

In `Lesson02SuspendFunctions.kt`:

1. **`fetchFirstBreedId(api)`** — calls `api.listBreeds().first().id` (one suspension point)
2. **`fetchBreedName(api, breedId)`** — calls `api.getBreed(breedId).name` (one suspension point)
3. **`loadBreedLabel(api)`** — chains them **sequentially**: the second call must wait for the first to finish because it needs the returned breed ID

Deliberately avoid `async` here — prove that sequential suspend calls work cleanly.

**Verify:** `./gradlew test --tests "Lesson02SuspendFunctionsTest"`
