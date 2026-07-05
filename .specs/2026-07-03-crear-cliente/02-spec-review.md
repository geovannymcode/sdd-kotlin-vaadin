# Spec Review — Crear cliente

- **Spec:** `.specs/2026-07-03-crear-cliente/01-spec.md`
- **Checklist:** `.claude/checklists/spec-review.md`
- **Fecha revisión:** 2026-07-03
- **Veredicto:** ✅ PASS

---

## Resultados por punto del checklist

### ✅ 1. Objetivo en términos visibles al usuario

Historia de usuario bien formada: "Como usuario de la aplicación, quiero registrar un nuevo cliente con nombre, email y teléfono para tenerlo disponible en el sistema." Sin jerga técnica. No hay confusión de actor.

### ⚠️ 2. Cada AC es atómico (una sola cosa)

**AC-012** combina tres afirmaciones en un mismo criterio:

> "…el formulario invoca el servicio en la misma JVM, **el cliente queda persistido** y **aparece una notificación Vaadin**…"

Son tres comportamientos observables distintos. Si el test de AC-012 falla, no queda claro qué parte falló. Se recomienda separar en:

- AC-012a: el envío válido invoca el servicio de dominio (mismo proceso JVM, no HTTP).
- AC-012b: el cliente queda persistido tras el envío.
- AC-012c: aparece la notificación con el texto "Cliente creado correctamente".

**AC-015** también combina dos aserciones:

> "…los mensajes de error se muestran inline **y no aparece ninguna notificación de éxito**."

Son verificables con Karibu pero en el mismo test puede ocultar cuál falló. Advisory menor.

> **Impacto:** No bloquea. Los AC son ejecutables aunque no sean óptimos para diagnóstico de fallos.

### ✅ 3. Cada AC es verificable (convertible en test)

| AC | Mecanismo de test | Veredicto |
|----|-------------------|-----------|
| AC-001 a AC-009 | `@WebMvcTest` + MockMvc | ✅ |
| AC-010 | `@DataJpaTest` + repositorio real | ✅ |
| AC-011 a AC-015 | Karibu Testing (UI sin navegador) | ✅ |

### ✅ 4. Non-goals explícitos

7 non-goals declarados: navegación a lista, autenticación, CRUD, búsqueda, importación masiva, email de bienvenida, validación de alcanzabilidad de teléfono. Cubre los riesgos de scope creep más probables.

### ✅ 5. Preguntas abiertas resueltas

Las 7 preguntas (Q-001 a Q-007) tienen respuesta. Sección marcada "Todas resueltas."

### ⚠️ 6. Contrato definido (códigos de respuesta y formato de error)

Códigos de respuesta completos: 201, 400, 409. Formato ProblemDetail mencionado en NFR-002 y en AC-002, AC-003, AC-005, AC-009.

**Inconsistencia menor:** AC-004, AC-006, AC-007 y AC-008 dicen solo "400 Bad Request" sin mencionar `ProblemDetail`. No es bloqueante porque NFR-002 lo cubre globalmente, pero puede confundir a quien implemente el test sin leer el NFR.

> Advisory: añadir "con cuerpo `ProblemDetail`" a AC-004, AC-006, AC-007, AC-008 antes de `/build` para que cada AC sea autocontenido.

### ✅ 7. Reglas de campo completas

| Campo    | Obligatorio | Max | Formato       |
|----------|-------------|-----|---------------|
| nombre   | Sí          | 255 | no blank      |
| email    | Sí          | 254 | RFC 5322      |
| teléfono | Sí          | 20  | `^\+?[0-9]+$` |

Tabla completa. Regex explícito. Sin ambigüedad.

### ✅ 8. NFR medible

| NFR | Medible | Verificable |
|-----|---------|-------------|
| NFR-001 | Sí — < 500 ms | Test de rendimiento o aserción de tiempo en @SpringBootTest |
| NFR-002 | Sí — formato ProblemDetail | Assertj sobre body del 400/409 |
| NFR-003 | Sí — sin HTTP externo | Inspección de código / test de arquitectura |
| NFR-004 | Sí — migración Flyway | `@FlywayTest` / test contextLoads |
| NFR-005 | Sí — índice UNIQUE en BD | Test de inserción duplicada a nivel de repositorio (DataJpaTest) |

---

## Resumen de hallazgos

| Severidad | Hallazgo | AC afectado |
|-----------|----------|-------------|
| Advisory  | AC-012 no es atómico (combina 3 afirmaciones) | AC-012 |
| Advisory  | AC-015 combina 2 afirmaciones | AC-015 |
| Advisory  | AC-004, AC-006, AC-007, AC-008 no mencionan `ProblemDetail` | AC-004, AC-006, AC-007, AC-008 |

Ningún hallazgo es bloqueante. La spec cubre todos los puntos críticos del checklist.

---

## Veredicto

```
✅ PASS
```

La spec está lista para diseñar. Los tres hallazgos son advisory y pueden resolverse al escribir los tests (el test hace la aserción precisa que el AC no explicita) o antes de `/build`.

**Siguiente paso:** `/plan`
