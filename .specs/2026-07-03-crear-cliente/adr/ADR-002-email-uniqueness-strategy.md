# ADR-002 — Estrategia de unicidad de email

**Fecha:** 2026-07-05
**Estado:** Aceptado

## Contexto

El email debe ser único (Q-003 resuelto). Hay dos lugares donde se puede aplicar la restricción:

1. Solo en base de datos (índice UNIQUE): simple, pero el error de violación de constraint llega como `DataIntegrityViolationException`, que es genérica y difícil de mapear a un `409 Conflict` limpio.
2. Solo en aplicación (chequeo `existsByEmail`): rápido de implementar, pero vulnerable a condiciones de carrera en escrituras concurrentes.
3. **Ambos (elegido)**: chequeo proactivo en el servicio + índice UNIQUE en la BD como red de seguridad.

## Decisión

**Doble garantía: chequeo en servicio + constraint en base de datos.**

```kotlin
// CustomerServiceImpl.kt
fun create(request: CustomerRequest): CustomerResponse {
    if (customerRepository.existsByEmail(request.email)) {
        throw DuplicateEmailException(request.email)
    }
    // ...
}
```

```sql
-- V2__create_customers.sql
CONSTRAINT uq_customers_email UNIQUE (email)
```

El flujo normal devuelve `DuplicateEmailException` (capturada por `CustomerExceptionHandler` → 409). En el caso de carrera (dos requests simultáneos), la BD lanza `DataIntegrityViolationException`; si se necesita en el futuro, el handler también puede mapearla a 409.

## Consecuencias

- `CustomerRepository` necesita un método `existsByEmail(email: String): Boolean`.
- `DuplicateEmailException` es una `RuntimeException` en `api/` (visible para el handler).
- La migración V2 incluye `CONSTRAINT uq_customers_email UNIQUE (email)`.
- El test de AC-009 puede hacerse a nivel de `@WebMvcTest` (mockando el servicio para que lance `DuplicateEmailException`) sin necesidad de Docker/Testcontainers.
- El test de NFR-005 (constraint a nivel BD) se hace con `@DataJpaTest` intentando insertar dos clientes con el mismo email directamente al repositorio.
