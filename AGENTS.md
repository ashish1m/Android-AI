# AI Agent Guidelines & Engineering Guardrails

This document is the **single source of truth** for architecture, TDD workflow, coding standards, skill precedence, and non-negotiable AI guardrails in this multi-module Android codebase.

---

## 1. Skill Routing & Precedence

Specialized domain checklists live under `.agents/skills/`. Load the relevant `SKILL.md` (and its `references/` on demand) before starting non-trivial work in that domain:

| Task / Domain | Skill Path | Scope & Notes |
| :--- | :--- | :--- |
| App/feature architecture, DI, error strategy | `.agents/skills/architecture/SKILL.md` | Layer boundaries, ViewModel/Repository patterns |
| Compose UI, M3 theming, navigation, a11y | `.agents/skills/compose-ui/SKILL.md` | State hoisting, side effects, previews, semantics |
| Kotlin quality, coroutines, Flow, types | `.agents/skills/kotlin-quality/SKILL.md` | Structured concurrency, null safety, collections |
| Performance, recomposition, ANRs, startup | `.agents/skills/performance/SKILL.md` | Recomposition stability, memory, lazy lists |
| Security & privacy review (OWASP MASVS) | `.agents/skills/security-audit/SKILL.md` | Secrets, logging, IPC/network/storage hardening |
| Google Play policy audits | `.agents/skills/play-store/SKILL.md` | **Audit-only**; note its template defaults to personal-loan policy unless user scopes otherwise |

### Precedence Rule (Skills vs. `AGENTS.md`)
Whenever a generic example in `.agents/skills/` conflicts with this repository's rules, **`AGENTS.md` wins**:
1. **Domain is mandatory, pure JVM, and DI-annotation-free** (`:core:domain` has zero `android.*`, `androidx.*`, or `javax.inject` imports).
2. **Use `DomainResult<T>` / `DomainError`** (`:core:common`), not `kotlin.Result<T>` + `AppException`.
3. **Never swallow `CancellationException`**: avoid naive `runCatching { ... }` in suspend/Repository code unless `CancellationException` is explicitly rethrown.
4. **Always inject `CoroutineDispatchers`** (`:core:common`) instead of hardcoding `Dispatchers.IO` / `Dispatchers.Default`.

---

## 2. Test-Driven Development (TDD) Workflow

AI Agents **MUST** follow **Red-Green-Refactor** for all new features, business-rule changes, and refactors:

1. **RED — Write Failing Unit Tests First**: Define domain/UI contracts first, then write tests covering happy paths, error/failure states, and edge cases before any production logic. Verify the test fails as expected.
2. **GREEN — Write Minimal Production Code**: Implement only what is needed to pass the failing tests.
3. **REFACTOR — Clean & Verify**: Refactor for Clean Architecture, SOLID, and Kotlin quality while keeping tests green.

### Testing Standards & Verification Commands
- **Tooling**: JUnit4, `kotlinx-coroutines-test` (`StandardTestDispatcher` / `UnconfinedTestDispatcher`), `Turbine` for Flow/Channel assertions, and hand-written Fakes (e.g., `FakeGenerativeAiRepository`, `TestCoroutineDispatchers`)—prefer Fakes over mocking libraries.
- **Commands** (run via `gradlew` on the affected module(s)):
  - Pure JVM modules: `./gradlew :core:domain:test :core:common:test`
  - Android library/feature tests: `./gradlew :core:data:testDebugUnitTest` or `./gradlew :feature:<name>:testDebugUnitTest`
  - Full unit test suite: `./gradlew testDebugUnitTest`

---

## 3. Multi-Module Architecture & Dependencies

Dependency direction is strictly **inward**: `Presentation (:app / :feature:*) → Domain (:core:domain) ← Data (:core:data)`.

| Module | Type | Purpose & Allowed Dependencies |
| :--- | :--- | :--- |
| **`:app`** | Android App | `Application`, `MainActivity`, top-level navigation, Hilt root DI wiring (including `UseCaseModule`), depends on `:feature:*` and `:core:*`. Keep thin. |
| **`:feature:<name>`** | Android Library | Screens, ViewModels, `UiState`, `UiEvent` (e.g., `greeting`, `sampling`, `roast`, `interview`, `crorepati`). May depend **only** on `:core:common`, `:core:domain`, `:core:ui`. **Never** depend on `:core:data` or other `:feature:*` modules. |
| **`:core:domain`** | Pure Kotlin JVM | Pure business logic: `UseCase`s, domain models, repository interfaces. Depends **only** on `:core:common` and `kotlinx-coroutines-core`. Zero Android/DI framework imports. |
| **`:core:data`** | Android Library | Repository impls, Firebase AI / ML Kit data sources, DTOs/mappers, `DomainErrorMapper`, Hilt `@Binds` modules (`RepositoryModule`, `DispatchersModule`). Depends on `:core:common`, `:core:domain`. |
| **`:core:ui`** | Android Library | Shared Compose theme, reusable UI components, dimensions/string resources. Depends on `:core:common` and Compose/M3. |
| **`:core:common`** | Pure Kotlin JVM | Cross-cutting contracts: `DomainResult`, `DomainError`, `CoroutineDispatchers`. |

*(If Room or Retrofit/Ktor modules are added in the future, isolate them behind `:core:data` data sources and keep DTOs/entities inside Data.)*

---

## 4. SOLID & Layer Standards

- **SRP / ISP / OCP / LSP**:
  - **UseCases**: Single business action with one public `operator fun invoke(...)` (or `suspend operator fun invoke(...)`). Plain Kotlin constructor (wired via `@Provides` in `:app`'s `UseCaseModule`).
  - **Repositories**: Interfaces live in `:core:domain`; implementations in `:core:data` act as Single Source of Truth and never leak DTOs, Firebase/MLKit types, or raw exceptions.
  - **Mappers**: Pure mapping functions/classes converting data-layer payloads and exceptions (`Throwable.toDomainError()`) at layer boundaries.
- **DIP & Hilt DI**:
  - `:core:data`: `@Inject constructor(...)` on implementations; bind interfaces with `@Binds` in `@InstallIn(SingletonComponent::class)` modules.
  - `:feature:*` / `:app`: `@HiltViewModel` + `@Inject constructor(...)` on ViewModels. Never inject `Context`, `Activity`, or Views into ViewModels.

### A. Presentation / UI Layer (MVVM + UDF + Compose)
- **State**: Expose `val uiState: StateFlow<MyUiState> = _uiState.asStateFlow()` from a private `MutableStateFlow`. Model state as an immutable `@Immutable data class` (for screens with inputs/streaming/forms) or a `sealed interface` (for mutually exclusive states).
- **One-off Events**: Use `private val _events = Channel<MyUiEvent>(Channel.BUFFERED)` exposed via `val events: Flow<MyUiEvent> = _events.receiveAsFlow()`.
- **Composables**:
  - Split each screen into a **wired container** (`hiltViewModel()`, `collectAsStateWithLifecycle()`, `LaunchedEffect` for events) and a **stateless `*Content` composable** (previewable, `modifier: Modifier = Modifier` as last parameter).
  - Never put business logic, filtering, or direct repository/usecase calls in `@Composable`.
  - Use `MaterialTheme.colorScheme` / `MaterialTheme.typography`, `stringResource()`, and `dimensionResource()`—avoid hardcoded colors, text sizes, strings, or dimensions.
  - Follow `compose-ui` & `performance` rules: stable/immutable parameters, `key =` in `LazyColumn`/`LazyRow`, remembered or method-referenced callbacks (`viewModel::onAction`), `contentDescription` on interactive elements (`null` for decorative), and ≥48dp touch targets.

### B. Domain & Data Layers (Coroutines & Error Handling)
- **Typed Results**: Return `DomainResult<T>` or `Flow<DomainResult<T>>` using `DomainError` (`Network`, `InvalidResponse`, `InvalidState`, `Unknown`).
- **Cancellation Safety**: Any `try/catch` or `runCatching` in suspend functions or Flows **must rethrow `CancellationException`** (`if (e is CancellationException) throw e`).
- **Coroutines & Flow Quality**:
  - Use `viewModelScope.launch` (never `GlobalScope` or unmanaged scopes; never `runBlocking` in production).
  - Place `.catch` and `.flowOn` upstream of `.collect`.
  - When converting cold Flows via `stateIn`, prefer `SharingStarted.WhileSubscribed(5_000)`.
  - Avoid `!!` and unsafe casts outside `when` branches; exhaust sealed types without `else`.

### C. Security & Privacy Hygiene
- Never hardcode API keys, tokens, or secrets in Kotlin source or `strings.xml`.
- Never log sensitive user inputs, prompts, tokens, or PII in release builds.
- Keep release R8/optimization enabled and avoid exporting Android components without explicit validation/permissions.

---

## 5. Strict AI Guardrails (NON-NEGOTIABLE)

| Guardrail Rule | Forbidden Action ❌ | Mandatory Alternative ✅ |
| :--- | :--- | :--- |
| **G1: Domain Isolation** | Importing `android.*`, `androidx.*`, or DI annotations in `:core:domain`. | Pure Kotlin + `kotlinx-coroutines-core` + `:core:common` only; provide UseCases in `:app` DI modules. |
| **G2: Cross-Feature Coupling** | Depending on `:feature:B` or `:core:data` from `:feature:A`. | Depend only on `:core:domain`, `:core:ui`, `:core:common`; route cross-feature navigation via `:app`. |
| **G3: Data Model Leakage** | Exposing Firebase/MLKit types, DTOs, or raw exceptions to ViewModels or UI. | Map to Domain models and `DomainResult` / `DomainError` in `:core:data`. |
| **G4: Mutable State Exposure** | Exposing `MutableStateFlow` / `MutableSharedFlow` publicly from ViewModels. | Keep mutable flows `private`; expose `.asStateFlow()` or `Channel.receiveAsFlow()`. |
| **G5: Business Logic in UI** | Calculations, parsing, or API/UseCase calls inside `@Composable`. | Keep logic in UseCases/ViewModels; pass state & lambdas to stateless `*Content`. |
| **G6: Hardcoded Dispatchers** | Hardcoding `Dispatchers.IO` / `Dispatchers.Default` in production classes. | Inject `CoroutineDispatchers` (`:core:common`). |
| **G7: Direct DataSource Access** | Accessing DataSources or SDK clients directly from ViewModels. | Access data exclusively through Domain Repository interfaces and UseCases. |
| **G8: Monolithic Files** | Massive multi-purpose files violating SRP. | Split into focused files (Screen, Content, Card/Components, ViewModel, UiState). |
| **G9: Non-TDD Feature Code** | Writing production feature/domain code before unit tests exist. | Follow Red-Green-Refactor: failing unit tests first, then implementation, then refactor. |
| **G10: Swallowing Cancellation** | Catching `Throwable`/`Exception` (including `runCatching`) and hiding `CancellationException`. | Explicitly rethrow `CancellationException` before mapping or handling errors. |
| **G11: Unsafe Secrets & Logs** | Hardcoding secrets or logging sensitive user prompts/PII unguarded. | Use secure build/runtime config and guard or redact sensitive logs. |
