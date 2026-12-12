# Claude AI Guidelines

> **IMPORTANT**: [AGENTS.md](./AGENTS.md) is the **single source of truth** for all architectural principles, coding standards, multi-module design rules, SOLID principles, MVVM/Clean Architecture patterns, Test-Driven Development (TDD) workflows, and mandatory AI guardrails in this repository.

## Primary Mandate

Before generating, refactoring, or reviewing any code in this project, Claude MUST read and strictly obey all instructions outlined in [AGENTS.md](./AGENTS.md). If any conflict arises between this file and [AGENTS.md](./AGENTS.md), [AGENTS.md](./AGENTS.md) takes precedence.

### Core Summary (Refer to AGENTS.md for full details):
- **Skill Routing & Precedence**: Load relevant domain checklists from `.agents/skills/` on demand; [AGENTS.md](./AGENTS.md) overrides generic skill examples on conflict.
- **TDD Workflow**: Always follow the Red-Green-Refactor cycle (write failing unit tests before production feature implementation).
- **Clean Architecture & MVVM**: Maintain strict separation between UI, Domain (pure Kotlin, zero `android.*`, `androidx.*`, or DI-annotation dependencies), and Data layers.
- **Repository Pattern & UDF**: Expose immutable `StateFlow<UiState>` and `Channel`-backed `Flow<UiEvent>` from ViewModels, use explicit `DomainResult`/`DomainError` mappers across layer boundaries, and enforce single source of truth.
- **Multi-Module Boundaries**: Feature modules MUST NEVER depend on `:core:data` or other feature modules directly; `:core:domain` must remain pure JVM.
- **SOLID Principles & AI Guardrails**: Strict compliance with SRP, OCP, LSP, ISP, DIP, and non-negotiable guardrails (G1–G11).
