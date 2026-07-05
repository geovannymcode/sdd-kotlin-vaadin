---
description: Auditoría final del código contra la spec
allowed-tools: Read, Write
---

# /review

Audita la implementación contra la spec y los criterios de aceptación. Escribe `08-code-review.md` con un veredicto: **APPROVE** o **CHANGES REQUESTED**.

Clasifica los hallazgos: `must-fix`, `should-fix`, `nit`, `praise`.

Revisa cosas como: handlers de excepción demasiado amplios (el `@RestControllerAdvice` debe ir acotado con `assignableTypes`), validación duplicada entre capas, el límite api/internal respetado, y que todos los AC estén cubiertos.

Confirma que los 13 AC tienen cobertura. Al final, da el veredicto y, si aplica, un mensaje de commit sugerido.
