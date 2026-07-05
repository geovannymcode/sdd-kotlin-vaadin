---
description: Corre todo el harness y produce la trazabilidad
allowed-tools: Read, Write, Bash(./mvnw:*), Bash(docker compose:*)
---

# /validate

Corre el harness completo y verifica que cada AC quedó cubierto.

1. `docker compose up -d` para tener Postgres.
2. `./mvnw test`. Deben pasar: el test de persistencia (Testcontainers), el del servicio, el del contrato HTTP, el de la vista (Karibu) y el de arquitectura (ArchUnit).
3. Escribe `07-validation-report.md` con el resultado: tests que pasaron, cobertura si aplica.
4. Escribe `07a-traceability.md`: una tabla AC → tests → código de producción. Cada uno de los 13 AC debe apuntar a su test y a la clase que lo cumple.

Si algo falla, di exactamente qué arreglar antes de seguir. Al final, sugiere `/review`.
