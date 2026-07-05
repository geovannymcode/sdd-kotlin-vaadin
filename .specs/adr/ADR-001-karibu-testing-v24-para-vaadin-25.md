# ADR-001 — Usar `karibu-testing-v24` para Vaadin 25

**Fecha:** 2026-07-03
**Estado:** Aceptado

## Contexto

El proyecto usa Vaadin 25.2.0. Karibu Testing tiene dos líneas de artefactos:
- `karibu-testing-v10` — para Vaadin 10–23 (API antigua)
- `karibu-testing-v24` — para Vaadin 24+ (API renovada, Karibu 2.x)

El skill de wire-harness menciona `karibu-testing-v10-spring` pero ese artefacto apunta
a la API antigua y no cubre Vaadin 24+.

## Decisión

Usar `com.github.mvysny.kaributesting:karibu-testing-v24:2.2.2`.

- Es el artefacto correcto para Vaadin 24 y posteriores.
- El soporte Spring Boot está incluido en el artefacto principal desde Karibu 2.x.
- Versión 2.2.2 es la última estable verificada en la fecha de esta decisión.

## Consecuencias

- Si Karibu publica una versión 2.3.x compatible con Vaadin 25, actualizar `karibu.version`
  en `pom.xml` sin cambiar el artifact ID.
- Si Karibu introduce `karibu-testing-v25` como artifact ID separado en el futuro,
  migrar entonces y crear un nuevo ADR.
