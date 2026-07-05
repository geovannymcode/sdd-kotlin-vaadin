---
description: Clasifica el stack del repo y prepara el flujo SDD
allowed-tools: Read, Write, Bash(./mvnw:*)
---

# /onboard

Inspecciona este repositorio y prepáralo para el flujo spec-driven. No construyas ningún feature todavía.

Pasos:

1. Revisa `pom.xml`, `src/` y la configuración. Identifica el stack real.
2. Clasifica el repo como **greenfield** (solo el andamio) o **brownfield** (ya tiene código).
3. Escribe dos artefactos en `.specs/`:
   - `_stack.json` con las tecnologías detectadas (lenguaje, framework, build, base de datos, UI, versiones).
   - `_onboarding.md` con el estado base y los huecos a resolver antes de construir.

Para este stack, espera y verifica: **Kotlin 2.3, Java 25, Spring Boot 4.1, Vaadin 25, PostgreSQL 17, Maven**.

Marca como huecos típicos si faltan: herramienta de migración (Flyway), Testcontainers para los tests de integración, Karibu para testear la UI sin navegador, y un guardrail de arquitectura (ArchUnit) para el límite api/internal.

Recuerda: el andamio se genera en Spring Initializr, nunca con IA. Si el repo no tiene el andamio, dilo y detente.

Al final, resume la clasificación, los huecos y el siguiente comando recomendado (`/wire-harness` o `/spec`).
