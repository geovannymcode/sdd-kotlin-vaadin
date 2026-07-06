# Code Review — Crear cliente

- **Feature:** `2026-07-03-crear-cliente`
- **Fecha:** 2026-07-06
- **Base:** `01-spec.md`, `03-design.md`, `07-validation-report.md`, `07a-traceability.md`
- **Suite:** 25/25 tests en verde (ver `07-validation-report.md`)

---

## Veredicto

## APPROVE

Los 15 AC de la spec (la spec tiene 15, no 13 — ver nota en `07a-traceability.md`) están cubiertos por test y código de producción, el límite `api`/`internal` se respeta y está reforzado por ArchUnit, y el `@RestControllerAdvice` está correctamente acotado. Hay hallazgos `should-fix` que no bloquean el merge pero conviene resolver antes de construir sobre esta base (edición/eliminación de clientes, por ejemplo).

---

## must-fix

Ninguno.

---

## should-fix

### 1. Condición de carrera en la verificación de email duplicado

`CustomerServiceImpl.create()` (internal/CustomerServiceImpl.kt:17) hace `existsByEmailIgnoreCase` y luego `save()` en dos pasos no atómicos. Si dos requests con el mismo email llegan casi simultáneamente, ambos pueden pasar el `exists` en `false` y ambos intentan `save()`. El primero gana; el segundo choca contra el índice `UNIQUE` de `V2__create_customers.sql` y lanza `DataIntegrityViolationException`.

`CustomerExceptionHandler` (api/CustomerExceptionHandler.kt) solo mapea `DuplicateEmailException` → `409`. `DataIntegrityViolationException` no está contemplada, así que en ese escenario el cliente recibe un `500` genérico (sin `ProblemDetail` coherente) en vez del `409` que exige AC-009.

NFR-005 pide el índice `UNIQUE` explícitamente "no solo a nivel de aplicación" — es decir, se espera que la BD sea el backstop real. Ahora mismo el backstop existe pero su disparo no se traduce en el contrato HTTP correcto.

**Sugerencia:** capturar `DataIntegrityViolationException` en `CustomerServiceImpl.create()` alrededor del `save()` y relanzar `DuplicateEmailException`, o añadir un `@ExceptionHandler(DataIntegrityViolationException::class)` en `CustomerExceptionHandler` que devuelva `409`. Ninguno de los tests actuales ejercita concurrencia, así que este caso no falla hoy — pero es un gap real frente a la garantía que NFR-005 promete.

### 2. AC-010 se verifica combinando dos tests distintos, no de punta a punta

`CustomerServiceImplTest."should create customer and return id"` usa `CustomerRepository` mockeado — no toca Postgres. `CustomerRepositoryTest."should persist customer with all fields"` sí usa Postgres real (Testcontainers), pero construye el `Customer` directamente, sin pasar por `CustomerServiceImpl`. Ningún test ejercita "el servicio crea el cliente → una consulta directa al repositorio real encuentra el registro", que es literalmente lo que pide AC-010.

**Sugerencia:** en `CustomerRepositoryTest` (que ya corre con `@DataJpaTest` + Testcontainers), instanciar `CustomerServiceImpl(repository)` directamente, llamar `.create(request)` y luego verificar con `repository.findById(...)` que los tres campos coinciden. Esto cierra el AC de punta a punta sin pelear con el conflicto Vaadin/`@SpringBootTest` ya documentado en `05-implementation-log.md`.

---

## nit

### 3. Reglas de validación duplicadas entre `CustomerRequest` (api) y `CustomerFormModel` (ui)

Ambas clases repiten el mismo set de anotaciones (`@field:NotBlank`, `@field:Email`, `@field:Size`, `@field:Pattern`). Es una duplicación consciente y justificada — `CustomerRequest` es `val` (DTO inmutable de la API) y `BeanValidationBinder` necesita propiedades `var` para el binder de Vaadin, así que no se pueden compartir directamente sin acoplar `ui` a un tipo mutable en `api`. El riesgo es de mantenimiento: si cambia una regla (ej. el máximo de `nombre`), hay que recordar tocar los dos archivos. No amerita rediseño, pero vale la pena un comentario corto en uno de los dos archivos apuntando al otro para que no diverjan silenciosamente.

### 4. Cobertura de "sin notificación de éxito" en AC-015 solo probada para un campo

`CustomerCreateViewValidationTest` verifica `isInvalid` para nombre/email/teléfono por separado, pero solo el caso de nombre en blanco (`CustomerCreateViewSuccessTest."invalid form does not call customer service"`) además verifica `expectNoNotifications()`. Los casos de email/teléfono inválido no repiten esa aserción. El guard en `CustomerCreateView.kt` (`binder.writeBeanIfValid`) cubre los tres casos por igual, así que no es un bug de producción — es una asimetría menor en la suite de tests.

### 5. `Location` header relativo

`CustomerController.create()` construye `URI.create("/api/customers/${response.id}")` — relativo, no absoluto. Funciona y los tests lo validan así, pero un cliente HTTP estricto podría preferir una URI absoluta. No bloqueante para esta iteración (sin AC que lo exija).

---

## praise

- **`@RestControllerAdvice(assignableTypes = [CustomerController::class])`** — acotado correctamente desde el principio, no es un catch-all global. Es el único `@ControllerAdvice` del proyecto.
- **Límite `api`/`internal` respetado y reforzado**: `ArchitectureTest` pasa, y una búsqueda directa confirma que ni `ui` ni `api` importan nada de `internal`. La regla de ArchUnit no es un check cosmético — de verdad está verde contra el código real.
- **Normalización de email a minúsculas** antes de chequear duplicado y antes de persistir (`CustomerServiceImpl.kt:15`), con test que lo verifica capturando el argumento pasado a `save()`.
- **Persistencia por migración Flyway versionada, `ddl-auto: validate`** — cumple NFR-004 al pie de la letra, nada de esquema implícito.
- **Diagnóstico de raíz documentado, no parchado por encima**: el `05-implementation-log.md` documenta con honestidad los bugs reales encontrados durante `/build T-006` (texto de notificación incorrecto, uso erróneo de la API de notificaciones de Karibu, mismatch de JDK) y sus causas, en vez de silenciarlos o hacer `@Disabled`.
- **UI sin cliente HTTP**: confirmado por inspección — `CustomerCreateView` inyecta `CustomerService` directo, sin `RestTemplate`/`WebClient` en el paquete `ui`. Cumple NFR-003 en espíritu, aunque sin una regla ArchUnit dedicada (ver gap en `07a-traceability.md`).

---

## Confirmación de cobertura de AC

Los 15 AC de `01-spec.md` tienen test y clase de producción identificados en `07a-traceability.md`. Sin gaps de cobertura funcional; los dos `should-fix` de arriba son sobre robustez/rigor del test, no sobre AC sin cubrir.

---

## Mensaje de commit sugerido

```
feat(customer): implementar creación de cliente (API REST + UI Vaadin)

Añade el flujo completo de alta de clientes: entidad y migración Flyway,
servicio de dominio con normalización de email y detección de duplicados,
endpoint POST /api/customers con errores RFC 9457, y formulario Vaadin
con validación inline (Binder) y notificación de éxito.

Cubre AC-001 a AC-015 de la spec 2026-07-03-crear-cliente.
```
