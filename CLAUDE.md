# Claude AI Guidelines

> **IMPORTANT**: [AGENTS.md](file:///C:/Users/Ashis/AndroidStudioProjects/AndroidAI/AGENTS.md) is the **single source of truth** for all architectural principles, coding standards, multi-module design rules, SOLID principles, MVVM/Clean Architecture patterns, Test-Driven Development (TDD) workflows, and mandatory AI guardrails in this repository.

## Primary Mandate

Before generating, refactoring, or reviewing any code in this project, AI assistants MUST read and strictly obey all instructions outlined in [AGENTS.md](file:///C:/Users/Ashis/AndroidStudioProjects/AndroidAI/AGENTS.md).

### Core Summary (Refer to AGENTS.md for full details):
- **TDD Workflow**: Always follow the Red-Green-Refactor cycle (write failing unit tests before production feature implementation).
- **Clean Architecture & MVVM**: Maintain strict separation between UI, Domain (pure Kotlin, zero `android.*` framework dependencies), and Data layers.
- **Repository Pattern & UDF**: Expose immutable `StateFlow<UiState>` from ViewModels, use explicit data mappers across layer boundaries, and enforce single source of truth.
- **Multi-Module Boundaries**: Feature modules MUST NEVER depend on other feature modules directly; domain modules must remain pure JVM.
- **SOLID Principles & AI Guardrails**: Strict compliance with SRP, OCP, LSP, ISP, DIP, and non-negotiable guardrails (G1–G9).
