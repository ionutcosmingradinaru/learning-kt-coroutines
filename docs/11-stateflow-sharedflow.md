# Lesson 11 — StateFlow, SharedFlow, and the Publisher Pattern

## Theory

**Hot flows** keep state or events alive independent of collectors — closer to reactive **publishers**.

### `StateFlow`

- Holds **current value** (state holder).
- New collectors immediately receive the latest value.
- Conflated — slow collectors may skip intermediate values.
- Requires initial value.

```kotlin
private val _uiState = MutableStateFlow(UiState.Loading)
val uiState: StateFlow<UiState> = _uiState.asStateFlow()

_uiState.value = UiState.Success(data)
```

### `SharedFlow`

- **Event stream** — no single "current value" (optional replay buffer).
- Use for one-shot events: snackbars, navigation, analytics ticks.

```kotlin
private val _events = MutableSharedFlow<UiEvent>()
val events: SharedFlow<UiEvent> = _events.asSharedFlow()

_events.emit(UiEvent.ShowMessage("Saved"))
```

```mermaid
flowchart TD
    subgraph state [StateFlow - state]
        SF[MutableStateFlow] -->|value| UI1[Collector A]
        SF -->|value| UI2[Collector B]
    end

    subgraph shared [SharedFlow - events]
        SH[MutableSharedFlow] -->|emit| E1[Collector present]
        SH -.->|missed if no subscriber| E2[offline collector]
    end
```

### vs Rx `Publisher`

| Concept | Kotlin | RxJava |
|---------|--------|--------|
| Cold stream | `Flow` | `Observable` from scratch |
| State | `StateFlow` | `BehaviorSubject` |
| Events | `SharedFlow` | `PublishSubject` |
| Emit | `emit` / `.value=` | `onNext` |

`callbackFlow { awaitClose { } }` bridges callback/push APIs into Flow.

## Use cases

- **`StateFlow`** — ViewModel UI state, feature flags, connection status.
- **`SharedFlow`** — button clicks, domain events, WebSocket fan-out with replay=0.
- **`stateIn` / `shareIn`** — convert cold `Flow` to hot in a scope.

## Drawbacks

- **`StateFlow` equality** — updates with same value (`equals`) are skipped — data classes must differ.
- **`SharedFlow` default** — no replay; late subscribers miss events — configure `replay`/`extraBufferCapacity`.
- **`emit` suspends** — if no buffer space and slow collectors, can suspend producer (use `tryEmit` carefully).
- **Memory** — hot flows need a owning scope; cancel `stateIn`/`shareIn` jobs when done.
- **Not multiplatform publisher** — interop with Reactive Streams needs `asPublisher()` (JVM).

## Exercise

In `Lesson11HotFlows.kt`, implement:

1. **`createCounterState()`** — return `MutableStateFlow(0)`; expose read-only `StateFlow` via `asStateFlow()` pattern in a small class `CounterStore` with `increment()` and `state`.
2. **`eventBus()`** — `MutableSharedFlow<String>` with `extraBufferCapacity = 1`; function `publish(event)` using `tryEmit`.
3. **`stateFromCold(source: Flow<Int>): StateFlow<Int>`** — use `stateIn(scope, SharingStarted.Eagerly, initial = 0)` (scope provided).

**Verify:** `./gradlew test --tests "Lesson11HotFlowsTest"`
