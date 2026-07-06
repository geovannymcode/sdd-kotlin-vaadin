# Trazabilidad AC → Test → Código — Crear cliente

- **Feature:** `2026-07-03-crear-cliente`
- **Spec:** `01-spec.md`

> Nota: la spec final (`01-spec.md`) define **15 criterios de aceptación** (AC-001 a AC-015), no 13. El spec-review (`02-spec-review.md`) recomendó partir el AC-012 original en tres afirmaciones separadas (invocación al servicio, persistencia, notificación) y así quedó reflejado en `04-tasks.md`/`.tdd-state.json` como AC-012, AC-013, AC-014. La tabla cubre las 15.

## Contrato REST

| AC | Descripción | Test | Código de producción |
|----|---|---|---|
| AC-001 | `POST` válido → `201` + `id` | `CustomerControllerTest."POST valid request returns 201 with id"` | `CustomerController.kt` (`create`), `CustomerResponse.kt` |
| AC-002 | `nombre` ausente/blanco → `400` `ProblemDetail` con campo `nombre` | `CustomerControllerTest."POST blank nombre returns 400 with ProblemDetail"` | `CustomerRequest.kt` (`@field:NotBlank` en `nombre`), `application.yaml` (`spring.mvc.problemdetails.enabled`) |
| AC-003 | `email` ausente/blanco → `400` `ProblemDetail` con campo `email` | `CustomerControllerTest."POST blank email returns 400 with ProblemDetail"` | `CustomerRequest.kt` (`@field:NotBlank` en `email`) |
| AC-004 | `email` con formato inválido → `400` | `CustomerControllerTest."POST invalid email format returns 400"` | `CustomerRequest.kt` (`@field:Email`) |
| AC-005 | `teléfono` ausente/blanco → `400` `ProblemDetail` con campo `teléfono` | `CustomerControllerTest."POST blank telefono returns 400 with ProblemDetail"` | `CustomerRequest.kt` (`@field:NotBlank` en `telefono`) |
| AC-006 | `teléfono` con caracteres inválidos → `400` | `CustomerControllerTest."POST invalid telefono chars returns 400"` | `CustomerRequest.kt` (`@field:Pattern("^\\+?[0-9]+$")`) |
| AC-007 | `nombre` > 255 → `400` | `CustomerControllerTest."POST nombre too long returns 400"` | `CustomerRequest.kt` (`@field:Size(max = 255)`) |
| AC-008 | `teléfono` > 20 → `400` | `CustomerControllerTest."POST telefono too long returns 400"` | `CustomerRequest.kt` (`@field:Size(max = 20)`) |
| AC-009 | Email duplicado → `409` `ProblemDetail` | `CustomerControllerTest."POST duplicate email returns 409 with ProblemDetail"` + `CustomerServiceImplTest."should throw DuplicateEmailException on duplicate email"` | `CustomerExceptionHandler.kt` (`@RestControllerAdvice(assignableTypes = [CustomerController::class])`), `CustomerServiceImpl.kt` (`existsByEmailIgnoreCase`), `DuplicateEmailException.kt` |
| AC-010 | Persistencia real: consulta directa al repo encuentra el registro | `CustomerServiceImplTest."should create customer and return id"` (verifica `repository.save()` con los datos correctos) + `CustomerRepositoryTest."should persist customer with all fields"` (persistencia real contra Postgres vía Testcontainers) | `CustomerServiceImpl.kt`, `Customer.kt`, `CustomerRepository.kt`, `V2__create_customers.sql` |

## UI Vaadin

| AC | Descripción | Test | Código de producción |
|----|---|---|---|
| AC-011 | Formulario con 3 campos + botón de envío | `CustomerCreateViewTest."view has nombre email telefono fields and submit button"` | `CustomerCreateView.kt` (campos + `submitButton`) |
| AC-012 | Envío válido invoca el servicio en la misma JVM y aparece notificación "Cliente creado correctamente" | `CustomerCreateViewSuccessTest."submit valid form calls customer service"` + `"submit valid form shows success notification"` | `CustomerCreateView.kt` (listener: `customerService.create(...)`, `Notification.show("Cliente creado correctamente", ...)`), `CustomerService.kt` (inyectado directo, sin cliente HTTP) |
| AC-013 | Notificación de éxito se auto-cierra | `CustomerCreateViewSuccessTest."success notification is autocloseable"` | `CustomerCreateView.kt` (`Notification.show(text, 3000, ...)` — `duration > 0`) |
| AC-014 | Formulario se vacía tras éxito | `CustomerCreateViewSuccessTest."form resets after successful creation"` | `CustomerCreateView.kt` (`binder.readBean(CustomerFormModel())`) |
| AC-015 | Validación de servidor rechaza → errores inline, sin notificación de éxito | `CustomerCreateViewValidationTest` (3 tests: nombre/email/teléfono inválidos) + `CustomerCreateViewSuccessTest."invalid form does not call customer service"` | `CustomerFormModel.kt` (anotaciones `@field:`), `CustomerCreateView.kt` (`BeanValidationBinder`, `binder.writeBeanIfValid`) |

## NFR

| NFR | Descripción | Estado | Evidencia |
|---|---|---|---|
| NFR-001 | `POST /api/customers` < 500ms | ⚠️ No verificado | Sin test de rendimiento |
| NFR-002 | Errores como `ProblemDetail` (RFC 9457) | ✅ | `CustomerControllerTest` (asserts `content().contentTypeCompatibleWith("application/problem+json")`), `application.yaml` |
| NFR-003 | UI llama al servicio en la misma JVM, sin HTTP externo | ✅ (por inspección de código) | `CustomerCreateView.kt` inyecta `CustomerService` directo; sin `RestTemplate`/`WebClient` en `ui/`. No hay regla ArchUnit dedicada — solo el límite `internal` |
| NFR-004 | Esquema vía Flyway, no `ddl-auto: create` | ✅ | `application.yaml` (`hibernate.ddl-auto: validate`, `flyway.locations`), `V2__create_customers.sql` |
| NFR-005 | Índice `UNIQUE` en `email` a nivel de BD | ✅ | `V2__create_customers.sql` (`CONSTRAINT uq_customers_email UNIQUE (email)`), `CustomerRepositoryTest."should reject duplicate email at db level"` |

## Resumen

- **15/15 AC** con test y código de producción identificados.
- **25/25 tests** en verde (`07-validation-report.md`).
- **NFR-001** queda como gap advisory: no bloquea, pero no está verificado automáticamente.

## Siguiente paso

`/review`
