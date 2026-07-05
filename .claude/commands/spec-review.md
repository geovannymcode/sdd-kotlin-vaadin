---
description: Audita una especificación contra la lista de revisión
argument-hint: <nombre-del-feature>
allowed-tools: Read, Write
---

# /spec-review $ARGUMENTS

Audita `.specs/$ARGUMENTS/01-spec.md` contra la lista en `.claude/checklists/spec-review.md`.

Verifica cada punto: objetivo en términos de usuario, criterios atómicos y verificables, non-goals explícitos, preguntas abiertas resueltas, contrato definido.

Escribe el resultado en `.specs/$ARGUMENTS/02-spec-review.md` con un veredicto claro: **PASS** o **FAIL**.

- **PASS**: la spec está lista para diseñar. Puede incluir hallazgos menores (advisory) que no bloquean.
- **FAIL**: lista los puntos a resolver antes de planear.

No avances al plan si el veredicto es FAIL. Al final, di el veredicto y el siguiente comando.
