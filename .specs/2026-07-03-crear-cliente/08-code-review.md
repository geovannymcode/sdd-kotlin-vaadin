# Code Review — Crear cliente

- **Feature:** `2026-07-03-crear-cliente`
- **Fecha:** 2026-07-06
- **Base:** `01-spec.md`, `03-design.md`, `07-validation-report.md`, `07a-traceability.md`
- **Suite:** 34/34 tests en verde (ver `07-validation-report.md`)

> Esta versión reemplaza la anterior (previa a la ampliación con `apellido`/`dirección`, 15 AC / 25 tests / veredicto APPROVE). El veredicto cambia a **CHANGES REQUESTED** por un hallazgo `must-fix` no detectado en esa revisión (lectura literal de AC-002/003/005 pendiente). Los dos `should-fix` de la revisión anterior (condición de carrera en email duplicado, AC-010 sin test de punta a punta) se verificaron de nuevo y **siguen sin resolver** — se mantienen aquí.

> Nota: el comando de `/review` referencia "13 AC", pero la spec vigente define **20** (AC-001 a AC-020, sin duplicados) tras la ampliación con `apellido`/`dirección`. Esta auditoría cubre los 20.

---

## Veredicto

## ❌ CHANGES REQUESTED

Un hallazgo `must-fix`: el `ProblemDetail` de validación no identifica el campo específico, como exigen literalmente AC-002, AC-003, AC-005, AC-016 y AC-018. El resto de la implementación es sólido — límites de paquete respetados y reforzados por ArchUnit, `@RestControllerAdvice` correctamente acotado, y 34/34 tests en verde. Hay además `should-fix` heredados de la revisión anterior que siguen sin resolver.

---

## must-fix

### 1. `ProblemDetail` no identifica el campo inválido (AC-002, AC-003, AC-005, AC-016, AC-018)

- **Dónde:** `CustomerExceptionHandler.kt` — no maneja `MethodArgumentNotValidException`; se apoya enteramente en el auto-handling de Spring vía `spring.mvc.problemdetails.enabled: true` (`application.yaml`).
- **Qué pasa:** la respuesta real a un `400` de validación (verificada corriendo la suite) es:
  ```json
  {"detail":"Invalid request content.","instance":"/api/customers","status":400,"title":"Bad Request"}
  ```
  No hay ningún campo que indique *cuál* propiedad falló. AC-002/003/005/016/018 piden explícitamente "un cuerpo `ProblemDetail` que identifica el campo X".
- **Por qué importa:** un cliente de la API que reciba este 400 no puede saber programáticamente qué corregir — el cuerpo es idéntico sin importar cuál de los 5 campos causó el error.
- **Ya estaba documentado como advisory** en `05-implementation-log.md` (T-010) y en `07-validation-report.md`, pero nunca se resolvió.
- **Fix sugerido** (sin ensanchar el radio del `@RestControllerAdvice`, que sigue acotado a `CustomerController`):
  ```kotlin
  @ExceptionHandler(MethodArgumentNotValidException::class)
  fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ProblemDetail> {
      val fields = ex.bindingResult.fieldErrors.joinToString { it.field }
      val problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid fields: $fields")
      problem.title = "Validation Failed"
      return ResponseEntity.badRequest().body(problem)
  }
  ```

---

## should-fix

### 2. Condición de carrera en la verificación de email duplicado *(heredado, sin resolver)*

`CustomerServiceImpl.create()` (`internal/CustomerServiceImpl.kt:17`) hace `existsByEmailIgnoreCase` y luego `save()` en dos pasos no atómicos. Si dos requests con el mismo email llegan casi simultáneamente, ambos pueden pasar el `exists` en `false` y ambos intentan `save()`. El primero gana; el segundo choca contra el índice `UNIQUE` de `V2__create_customers.sql` y lanza `DataIntegrityViolationException`, que `CustomerExceptionHandler` **no mapea** (solo maneja `DuplicateEmailException`) — el cliente recibiría un `500` genérico en vez del `409` que exige AC-009.

NFR-005 pide el índice `UNIQUE` explícitamente "no solo a nivel de aplicación" — se espera que la BD sea el backstop real. Ahora mismo el backstop existe pero su disparo no se traduce en el contrato HTTP correcto.

**Sugerencia:** capturar `DataIntegrityViolationException` alrededor del `save()` en `CustomerServiceImpl.create()` y relanzar `DuplicateEmailException`, o añadir un `@ExceptionHandler(DataIntegrityViolationException::class)` en `CustomerExceptionHandler`. Ningún test actual ejercita concurrencia, así que esto no falla hoy — es un gap real frente a la garantía que promete NFR-005.

### 3. AC-010 se verifica combinando dos tests distintos, no de punta a punta *(heredado, sin resolver)*

`CustomerServiceImplTest."should create customer and return id"` usa `CustomerRepository` mockeado — no toca Postgres. `CustomerRepositoryTest."should persist customer with all fields"` sí usa Postgres real (Testcontainers), pero construye el `Customer` directamente, sin pasar por `CustomerServiceImpl`. Ningún test ejercita "el servicio crea el cliente → una consulta directa al repositorio real encuentra el registro con los 5 campos", que es literalmente lo que pide AC-010.

**Sugerencia:** en `CustomerRepositoryTest` (que ya corre con `@DataJpaTest` + Testcontainers), instanciar `CustomerServiceImpl(repository)` directamente, llamar `.create(request)` y verificar con `repository.findById(...)` que los 5 campos coinciden.

### 4. Tests negativos de T-003 no aíslan el campo bajo prueba (AC-002 a AC-008)

- **Dónde:** `CustomerControllerTest.kt`, los 7 tests `POST blank nombre...`, `POST blank email...`, `POST invalid email format...`, `POST blank telefono...`, `POST invalid telefono chars...`, `POST nombre too long...`, `POST telefono too long...`.
- **Qué pasa:** ninguno de estos bodies incluye `apellido`/`direccion`. Como `CustomerRequest.apellido`/`direccion` tienen default `""` (agregado en T-009), esos requests también violan `@NotBlank` en `apellido`/`direccion` — el 400 observado no prueba de forma aislada que la anotación del campo bajo prueba sea la causante. Si alguien quitara `@field:NotBlank` de `nombre` mañana, estos tests seguirían en verde (porque `apellido`/`direccion` siguen fallando), ocultando la regresión.
- **Sugerencia:** agregar `"apellido":"Pérez","direccion":"Calle 123 #45-67"` (valores válidos) a esos 7 bodies, replicando el patrón de aislamiento que ya usan los tests de AC-016/017/018/019 agregados en T-010.

### 5. Defaults `= ""` en `CustomerRequest.apellido`/`direccion` y en `Customer.kt` ya no son necesarios

- **`CustomerRequest.kt:25,29`:** el default era un compromiso temporal de T-009 para que Jackson deserializara los tests viejos que omiten estos campos (hallazgo #4). Una vez corregido #4, ningún caller sigue dependiendo del default — se puede quitar para un contrato más honesto (obligatorio de verdad, como pide AC-016/AC-018).
- **`Customer.kt:22,24`:** los únicos call sites (`CustomerServiceImpl.kt:21`, `CustomerRepositoryTest.kt` x4) ya pasan ambos parámetros explícitamente — el default es código muerto. La columna es `NOT NULL` en BD, así que un default vacío en Kotlin sugiere (incorrectamente) que el campo es opcional a nivel de dominio.

---

## nit

### 6. Reglas de validación duplicadas entre `CustomerRequest` (api) y `CustomerFormModel` (ui)

Ambas clases repiten el mismo set de anotaciones (`@field:NotBlank`, `@field:Email`, `@field:Size`, `@field:Pattern`, ahora también para `apellido`/`direccion`). Es duplicación consciente y justificada — `CustomerRequest` es `val` (DTO inmutable de la API) y `BeanValidationBinder` necesita propiedades `var`, así que no se pueden compartir sin acoplar `ui` a un tipo mutable en `api`. El riesgo es de mantenimiento: si cambia una regla, hay que recordar tocar los dos archivos. No amerita rediseño; un comentario corto en uno de los dos apuntando al otro evitaría que diverjan silenciosamente.

### 7. Cobertura de "sin notificación de éxito" en AC-015 solo probada para un campo

`CustomerCreateViewValidationTest` verifica `isInvalid` para cada campo por separado (incluidos `apellido`/`direccion` desde T-011), pero solo el caso de nombre en blanco (`CustomerCreateViewSuccessTest."invalid form does not call customer service"`) verifica además `expectNoNotifications()`. El guard en `CustomerCreateView.kt` (`binder.writeBeanIfValid`) cubre todos los campos por igual, así que no es un bug de producción — es una asimetría menor en la suite.

### 8. `Location` header relativo

`CustomerController.create()` construye `URI.create("/api/customers/${response.id}")` — relativo, no absoluto. Funciona y los tests lo validan así; no bloqueante (sin AC que exija URI absoluta).

---

## praise

- **`@RestControllerAdvice(assignableTypes = [CustomerController::class])`** — acotado correctamente desde T-003, no es un catch-all global. Es el único `@ControllerAdvice` del proyecto.
- **Límite `api`/`internal` respetado y reforzado**: `ArchitectureTest` (ArchUnit) pasa, y una búsqueda directa confirma que ni `ui` ni `api` importan nada de `internal` — en ningún archivo, incluidos los agregados en la ampliación (`CustomerFormModel.kt`, `CustomerCreateView.kt`).
- **Normalización de email a minúsculas** antes de chequear duplicado y antes de persistir (`CustomerServiceImpl.kt:15`), con test que lo verifica capturando el argumento pasado a `save()`.
- **Persistencia por migración Flyway versionada, `ddl-auto: validate`** — cumple NFR-004 al pie de la letra. Los campos `apellido`/`direccion` se consolidaron dentro de `V2__create_customers.sql` (en vez de una `V3` separada) porque el proyecto es greenfield: ningún ambiente tenía `V2` aplicada todavía, así que no aplica la regla de "nunca editar una migración ya aplicada".
- **Unicidad de email en dos capas, como pide NFR-005:** `existsByEmailIgnoreCase` (UX rápida) + constraint `UNIQUE` en BD (garantía real), con test dedicado — aunque ver should-fix #2 sobre el mapeo HTTP del caso de carrera.
- **Disciplina TDD honesta a lo largo de 11 tareas:** cuando una fase "red" no falló de verdad (T-010, parte de T-007), quedó documentado explícitamente en `05-implementation-log.md` en vez de simular un ciclo que no ocurrió. Cuando el código de T-007 ya existía de pruebas exploratorias previas, se dijo así en vez de fingir un ciclo completo.
- **UI sin cliente HTTP**: confirmado por inspección — `CustomerCreateView` inyecta `CustomerService` directo, sin `RestTemplate`/`WebClient` en el paquete `ui`. Cumple NFR-003 en espíritu (sin regla ArchUnit dedicada — gap ya documentado en `07a-traceability.md`).

---

## Cobertura de AC (20/20 con test — 5 con implementación parcial)

| AC | Cubierto por test | Implementación cumple el AC completo |
|----|---|---|
| AC-001 | ✅ | ✅ |
| AC-002 | ✅ (status+content-type; ver should-fix #4) | ⚠️ no identifica el campo (must-fix #1) |
| AC-003 | ✅ (status+content-type; ver should-fix #4) | ⚠️ no identifica el campo (must-fix #1) |
| AC-004 | ✅ (status) | ✅ (AC no pide identificar campo) |
| AC-005 | ✅ (status+content-type; ver should-fix #4) | ⚠️ no identifica el campo (must-fix #1) |
| AC-006 | ✅ (status) | ✅ |
| AC-007 | ✅ (status) | ✅ |
| AC-008 | ✅ (status) | ✅ |
| AC-009 | ✅ | ⚠️ ver should-fix #2 (caso de carrera → 500 en vez de 409) |
| AC-010 | ✅ (ver should-fix #3, no de punta a punta) | ✅ |
| AC-011 | ✅ | ✅ |
| AC-012 | ✅ | ✅ |
| AC-013 | ✅ | ✅ |
| AC-014 | ✅ | ✅ |
| AC-015 | ✅ (ver nit #7) | ✅ |
| AC-016 | ✅ (status+content-type) | ⚠️ no identifica el campo (must-fix #1) |
| AC-017 | ✅ (status) | ✅ |
| AC-018 | ✅ (status+content-type) | ⚠️ no identifica el campo (must-fix #1) |
| AC-019 | ✅ (status) | ✅ |
| AC-020 | ✅ | ✅ |

Detalle completo de test → código en `07a-traceability.md`.

## Suite

`34/34` tests en verde (`07-validation-report.md`). Ninguno de los hallazgos rompe un test existente: son gaps de comportamiento/precisión no cubiertos por aserciones, no regresiones.

## Siguiente paso

1. Aplicar must-fix #1 (`CustomerExceptionHandler.kt`).
2. Priorizar should-fix #2 y #3 (heredados, afectan garantías de NFR-005/AC-009/AC-010 bajo concurrencia y de punta a punta) antes de construir features nuevas sobre esta base (edición/eliminación de clientes).
3. Should-fix #4 y #5 son limpieza de bajo riesgo, se pueden hacer juntos en una sola pasada.
4. Volver a correr `/validate` y re-invocar `/review` para el veredicto final.

## Mensaje de commit sugerido (para este documento de review)

```
docs: actualizar code review de crear-cliente tras ampliación (CHANGES REQUESTED)

ProblemDetail de validacion no identifica el campo afectado
(AC-002/003/005/016/018). Se mantienen sin resolver los dos
should-fix de la revision anterior (condicion de carrera en
email duplicado, AC-010 sin test de punta a punta) y se
documentan 3 should-fix nuevos de limpieza introducidos por
la ampliacion de apellido/direccion.
```
