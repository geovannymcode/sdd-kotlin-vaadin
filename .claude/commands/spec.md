---
description: Convierte un issue o una descripción en una especificación
argument-hint: <url-del-issue o descripción del feature>
allowed-tools: Read, Write, WebFetch
---

# /spec $ARGUMENTS

Convierte la entrada en una especificación estructurada. La entrada puede ser una URL de issue (léela) o una descripción de texto.

Escribe el archivo en `.specs/<fecha>-<slug>/01-spec.md`, usando la plantilla `.claude/templates/spec.template.md`.

La spec debe incluir:

- **Historia de usuario** en términos visibles al usuario.
- **Campos y reglas** (obligatorio, largo máximo, formato).
- **Criterios de aceptación** atómicos y verificables, numerados `AC-001`, `AC-002`, etc. Cada uno debe poder volverse un test.
- **Non-goals**: lo que queda fuera de alcance.
- **NFR**: requisitos no funcionales.
- **Preguntas abiertas** numeradas `Q-001`, etc.

Regla dura: **no inventes**. Lo que no esté claro va como pregunta abierta, no como suposición. Si quedan preguntas sin responder, dilo claramente: la spec no está lista para revisión hasta resolverlas.

Recuerda el stack: el contrato será REST (`POST /api/customers`) más una UI de Vaadin que llama al servicio en la misma JVM. La confirmación de éxito es una notificación de Vaadin (no navegación a una lista, que es non-goal).

Al final, resume los AC capturados y las preguntas abiertas, y di que el siguiente paso es responderlas y correr `/spec-review`.
