# AI Agent Guidelines & Engineering Guardrails

This document establishes the mandatory architecture, design patterns, coding standards, Test-Driven Development (TDD) workflow, and AI agent guardrails for this multi-module Android codebase.

---

## 1. Core Principles & Architecture Overview

The project adheres strictly to **Clean Architecture**, **MVVM (Model-View-ViewModel)** with **Unidirectional Data Flow (UDF)**, the **Repository Pattern**, **Test-Driven Development (TDD)**, and **SOLID Principles**.

```
┌────────────────────────────────────────────────────────────────────────┐
│                          Feature / UI Layer                            │
│           (Composables, ViewModels, UI State, UI Events)                │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ depends on
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                             Domain Layer                               │
│     (Pure Kotlin: UseCases, Domain Models, Repository Interfaces)       │
└───────────────────────────────────▲────────────────────────────────────┘
                                    │ implemented by
                                    │
┌────────────────────────────────────────────────────────────────────────┐
│                              Data Layer                                │
│ (Repository Implementations, Local/Remote DataSources, DTOs, Mappers)  │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Test-Driven Development (TDD) Mandatory Workflow

AI Agents **MUST** strictly follow the **Red-Green-Refactor** TDD cycle whenever requested to implement any new feature, modify business rules, or refactor existing logic.

```
       ┌────────────────────────┐
       │   1. RED               │
       │   Write Failing Test   │
       └───────────┬────────────┘
                   │
                   ▼
       ┌────────────────────────┐
       │   2. GREEN             │
       │   Make Test Pass       │
       └───────────┬────────────┘
                   │
                   ▼
       ┌────────────────────────┐
       │   3. REFACTOR          │
       │   Clean & Optimize     │
       └────────────────────────┘
```

### Mandatory TDD Steps for AI Agents:

1. **Step 1: RED (Write Unit Tests First)**
   - Define interfaces and contracts first (e.g. Repository interface, UseCase signature, UI State definitions).
   - Write unit tests **BEFORE** writing any production logic.
   - Tests must cover:
     - Expected happy path / success scenarios.
     - Error handling, invalid inputs, and failure cases.
     - Edge cases and state transitions.
   - Verify that tests fail as expected prior to implementation.

2. **Step 2: GREEN (Write Production Implementation)**
   - Write the **minimum** production implementation required to pass the failing tests.
   - Do NOT add extraneous un-tested logic during this step.

3. **Step 3: REFACTOR (Optimize & Clean Code)**
   - Refactor code to align with Clean Architecture, SOLID principles, and style guidelines while maintaining passing test status.

### Layer-Specific Testing Standard:
- **Domain Tests**: Unit test UseCases with Fakes (not Mocks where possible) for repository dependencies.
- **Data Tests**: Unit test Repositories and Data Mappers with Fake data sources or MockWebServer.
- **ViewModel Tests**: Unit test ViewModels using `StandardTestDispatcher` / `UnconfinedTestDispatcher` and `Turbine` for Flow assertion.

---

## 3. Multi-Module Rules & Dependency Constraints

### Module Hierarchy

1. **`:app`**
   - **Purpose**: App entry point, Application class, top-level navigation graph, Hilt/Koin root DI bindings.
   - **Dependencies**: Depends on `:feature:*` modules and `:core:*` modules.
   - **Rules**: Must contain minimal code; delegates feature implementations to feature modules.

2. **`:feature:<feature_name>`**
   - **Purpose**: UI screens, ViewModels, UI state management, feature-specific navigation.
   - **Dependencies**: May depend on `:core:domain`, `:core:model`, `:core:ui` / `:core:designsystem`, `:core:common`.
   - **STRICT RULE**: Feature modules **MUST NEVER** depend on other feature modules directly. Use explicit API/Impl module splits or core navigation interfaces for cross-feature navigation.

3. **`:core:domain` (or `:feature:<name>:domain`)**
   - **Purpose**: Pure business logic, UseCases, Domain Entities, Repository Interfaces.
   - **Dependencies**: Pure Kotlin only (`kotlin.*`, `kotlinx.coroutines.*`).
   - **STRICT RULE**: **ZERO** Android framework imports (`android.*`, `androidx.*`). Must compile as a pure JVM library.

4. **`:core:data` (or `:feature:<name>:data`)**
   - **Purpose**: Data layer implementation, Repository Impls, Data Sources (Room, Retrofit/Ktor), Data Mappers, DTOs.
   - **Dependencies**: Depends on `:core:domain` (or feature domain) and core network/database modules.

5. **`:core:designsystem` / `:core:ui`**
   - **Purpose**: Reusable Compose UI components, typography, color palettes, shapes, and themes.
   - **Dependencies**: Jetpack Compose libraries, Compose Foundation/Material3.

6. **`:core:network` & `:core:database`**
   - **Purpose**: Infrastructure for remote APIs (Retrofit/Ktor) and local persistence (Room/DataStore).

7. **`:core:common`**
   - **Purpose**: Cross-cutting utilities, Dispatcher providers, network result wrappers, extensions.

---

## 4. SOLID Principles Enforcement

AI agents MUST verify every generated or refactored class against SOLID principles:

1. **Single Responsibility Principle (SRP)**
   - ViewModels only manage UI state and handle user actions.
   - UseCases encapsulate a single business action (one public `operator fun invoke`).
   - Repositories only orchestrate data synchronization and single source of truth.
   - Mappers only convert between data models across boundaries (e.g., `DTO -> DomainModel`).

2. **Open/Closed Principle (OCP)**
   - Extend functionality via interfaces and composition rather than modifying existing stable classes.
   - Use polymorphism or strategy patterns for extensible business rules.

3. **Liskov Substitution Principle (LSP)**
   - Implementation classes (e.g., `NetworkRepositoryImpl`) must be fully substitutable for their Domain interfaces (`Repository`) without breaking behavioral contracts or throwing unexpected runtime exceptions.

4. **Interface Segregation Principle (ISP)**
   - Break large interfaces into small, cohesive contracts. Clients should only depend on methods they actually use.

5. **Dependency Inversion Principle (DIP)**
   - High-level modules (Domain/Presentation) must depend on abstractions (interfaces), never on concrete implementations (Room DB, Retrofit service, etc.).
   - Always inject dependencies via Hilt/Koin annotations (`@Inject constructor(...)`).

---

## 5. Layer Specifications & Best Practices

### A. Presentation / UI Layer (MVVM + Jetpack Compose)

- **Unidirectional Data Flow (UDF)**:
  - State flows down: ViewModel exposes an immutable `StateFlow<UiState>`.
  - Events flow up: Composables emit events (`UiEvent` / `UiAction`) to the ViewModel.
- **UI State**:
  - Model UI state as an immutable `sealed interface` or `data class`.
  - Prefer explicit states: `Loading`, `Success(val data: T)`, `Error(val message: String)` or state objects with copy semantics.
- **ViewModel Rules**:
  - Expose state as `val uiState: StateFlow<MyUiState> = _uiState.asStateFlow()`.
  - Keep `MutableStateFlow` private (`private val _uiState = MutableStateFlow(...)`).
  - Do NOT leak `Context` or Android views into ViewModels.
  - Execute async operations using `viewModelScope.launch`.
- **Composable Rules**:
  - Use `collectAsStateWithLifecycle()` to collect UI state safely in Compose.
  - Composables must be stateless whenever possible (state hoisting).
  - Do NOT perform side-effects or call repository/usecase directly inside `@Composable`.

### B. Domain Layer (Pure Business Logic)

- **UseCases**:
  - Named using verb + noun + `UseCase` (e.g., `GetUserProfileUseCase`, `AuthenticateUserUseCase`).
  - Expose a single entry point: `suspend operator fun invoke(...): Result<DomainModel>` or `operator fun invoke(...): Flow<DomainModel>`.
  - Domain entities are plain Kotlin `data class`es or `value class`es.
- **Repository Contracts**:
  - Define repository interfaces in Domain (e.g., `interface UserRepository`).
  - Use domain entities in method signatures, never DTOs or DB entities.

### C. Data Layer (Repository Pattern & Data Sources)

- **Single Source of Truth (SSOT)**:
  - Repositories mediate between local storage (Room/DataStore) and remote network (Retrofit/Ktor).
  - Prefer returning `Flow<Result<DomainModel>>` for reactive data streams.
- **Data Mappers**:
  - Provide explicit mapper functions or extensions: `NetworkUserDto.toDomain(): User` and `UserEntity.toDomain(): User`.
  - Never allow API DTOs or DB entities to escape the Data layer.
- **Threading & Dispatchers**:
  - Always switch to appropriate dispatchers (`Dispatchers.IO`) in Data Sources or Repositories.
  - Inject custom `CoroutineDispatchers` wrapper to ensure testability.

---

## 6. Async, Error Handling & Code Quality Standards

1. **Coroutines & Flow**:
   - Use `StateFlow` for state, `SharedFlow` / `Channel` for one-off events (e.g., navigation, snackbars).
   - Never use `GlobalScope` or `CoroutineScope(Dispatchers.IO)` directly without proper lifecycle management.
2. **Error Handling**:
   - Wrap remote calls and DB operations in type-safe `Result<T>` or `DomainResult<T>`.
   - Never let raw HTTP exceptions (`HttpException`, `IOException`) propagate to the UI layer; map them to Domain errors.
3. **Dependency Injection**:
   - Use Hilt (or Koin) for dependency injection.
   - Bind repository interfaces in DI modules using `@Binds` or `@Provides`.
4. **Code Quality**:
   - Keep files concise and focused.
   - Avoid hardcoded strings or dimensions in Composables—use `stringResource()` and design system tokens.
   - Write unit tests for all UseCases, ViewModels, and Repository mappers.

---

## 7. Strict AI Guardrails (NON-NEGOTIABLE)

AI Agents assisting in this repository **MUST STRICTLY OBEY** the following guardrails. Any violation is considered a critical error.

| Guardrail Rule | Forbidden Action ❌ | Mandatory Alternative ✅ |
| :--- | :--- | :--- |
| **G1: Framework Isolation in Domain** | Importing `android.*` or `androidx.*` in domain modules. | Use pure Kotlin types, standard libraries, or domain abstractions. |
| **G2: Cross-Feature Coupling** | Directly referencing another `:feature:B` module from `:feature:A`. | Use core navigation interfaces, deep links, or API/Impl module separation. |
| **G3: Data Model Leakage** | Exposing API DTOs or Room entities to ViewModels or Composables. | Map DTOs/Entities to Domain Models in the Data layer before returning. |
| **G4: Mutable State Exposure** | Exposing `MutableStateFlow` publicly from ViewModel. | Expose read-only `StateFlow` via `.asStateFlow()`. |
| **G5: Business Logic in UI** | Writing calculations, filtering, or API logic inside `@Composable` functions. | Move business logic to UseCases/ViewModels. |
| **G6: Hardcoded Dispatchers** | Hardcoding `Dispatchers.IO` directly inside classes without injection. | Inject a `CoroutineDispatchers` instance for testability. |
| **G7: Direct DataSource Access** | Accessing DAOs or Retrofit services directly from ViewModels. | Access data only through Repositories and UseCases. |
| **G8: Monolithic Files** | Creating massive multi-purpose files violating SRP. | Break code into modular, focused files and classes. |
| **G9: Non-TDD Feature Code** | Writing feature production code before unit tests exist. | Follow Red-Green-Refactor: Write failing unit tests first, then production implementation. |
