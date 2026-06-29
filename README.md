# learning-kt-coroutines

A hands-on Kotlin course for **coroutines** — from `suspend` and `launch` through `async`/`await`, `runCatching`, Flow (`emit`/`collect`), hot streams (`StateFlow`/`SharedFlow`), and `Channel`.

Exercises use the free **[The Dog API](https://dogapi.dog/api/v2/breeds)** for real `suspend` HTTP calls (Ktor client). Tests use a mock engine with fixture JSON so `./gradlew test` works offline.

## Quick start

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)   # JDK 21
./gradlew test          # verify reference solutions (mocked API)
./gradlew build
```

Requirements: **JDK 21+**

## Study path

1. Open the curriculum index: [docs/00-index.md](docs/00-index.md)
2. Read lessons `01` → `12` in order
3. Implement exercises in `src/main/kotlin/com/learning/coroutines/exercises/`
4. Compare with `src/main/kotlin/com/learning/coroutines/solutions/`

### Verifying your exercises

Tests import **`solutions`** by default. To test your code, switch the import to `exercises` in a test file, then:

```bash
./gradlew test --tests "Lesson02SuspendFunctionsTest"
```

### Calling the live API

Exercises accept `api: DogApiClient = DogApiClients.get()`. Outside tests, that hits `https://dogapi.dog`. You can also explore:

- `GET https://dogapi.dog/api/v2/breeds` — list breeds
- `GET https://dogapi.dog/api/v2/breeds/{id}` — single breed

Stable IDs for exercises live in `KnownBreeds` (e.g. Affenpinscher, Afghan Hound).

## Project layout

```
docs/                                    Lessons + Mermaid diagrams
src/main/kotlin/.../support/dogapi/      DogApiClient, models, KnownBreeds
src/main/kotlin/.../exercises/           Your implementations
src/main/kotlin/.../solutions/           Reference implementations
src/test/resources/dogapi/               JSON fixtures for tests
src/test/kotlin/.../support/DogApiMock.kt Mock engine (no network in CI)
```

## Further reading

- [Kotlin coroutines guide](https://kotlinlang.org/docs/coroutines-guide.html)
- [The Dog API documentation](https://dogapi.dog/documentation)
