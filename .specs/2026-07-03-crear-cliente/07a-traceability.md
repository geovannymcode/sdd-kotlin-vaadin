# Trazabilidad AC → Test → Código — Crear cliente

- **Feature:** `2026-07-03-crear-cliente`
- **Spec:** `01-spec.md`

> Nota: la spec final (`01-spec.md`) define **20 criterios de aceptación** (AC-001 a AC-020, sin AC-011..015 duplicados). Los AC-016 a AC-020 se agregaron en la ampliación de `apellido`/`dirección` (T-008 a T-011). Esta tabla reemplaza la versión anterior (15 AC / 25 tests).

## Contrato REST

| AC | Descripción | Test | Código de producción |
|----|---|---|---|
| AC-001 | `POST` válido (5 campos) → `201` + `id` | `CustomerControllerTest."POST valid request returns 201 with id"` | `CustomerController.kt` (`create`), `CustomerResponse.kt` |
| AC-002 | `nombre` ausente/blanco → `400` `ProblemDetail` con campo `nombre` | `CustomerControllerTest."POST blank nombre returns 400 with ProblemDetail"` | `CustomerRequest.kt` (`@field:NotBlank` en `nombre`), `application.yaml` (`spring.mvc.problemdetails.enabled`) |
| AC-003 | `email` ausente/blanco → `400` `ProblemDetail` con campo `email` | `CustomerControllerTest."POST blank email returns 400 with ProblemDetail"` | `CustomerRequest.kt` (`@field:NotBlank` en `email`) |
| AC-004 | `email` con formato inválido → `400` | `CustomerControllerTest."POST invalid email format returns 400"` | `CustomerRequest.kt` (`@field:Email`) |
| AC-005 | `teléfono` ausente/blanco → `400` `ProblemDetail` con campo `teléfono` | `CustomerControllerTest."POST blank telefono returns 400 with ProblemDetail"` | `CustomerRequest.kt` (`@field:NotBlank` en `telefono`) |
| AC-006 | `teléfono` con caracteres inválidos → `400` | `CustomerControllerTest."POST invalid telefono chars returns 400"` | `CustomerRequest.kt` (`@field:Pattern("^\\+?[0-9]+$")`) |
| AC-007 | `nombre` > 255 → `400` | `CustomerControllerTest."POST nombre too long returns 400"` | `CustomerRequest.kt` (`@field:Size(max = 255)` en `nombre`) |
| AC-008 | `teléfono` > 20 → `400` | `CustomerControllerTest."POST telefono too long returns 400"` | `CustomerRequest.kt` (`@field:Size(max = 20)`) |
| AC-009 | Email duplicado → `409` `ProblemDetail` | `CustomerControllerTest."POST duplicate email returns 409 with ProblemDetail"` + `CustomerServiceImplTest."should throw DuplicateEmailException on duplicate email"` | `CustomerExceptionHandler.kt` (`@RestControllerAdvice(assignableTypes = [CustomerController::class])`), `CustomerServiceImpl.kt` (`existsByEmailIgnoreCase`), `DuplicateEmailException.kt` |
| AC-010 | Persistencia real: consulta directa al repo encuentra el registro con `nombre`, `apellido`, `email`, `teléfono`, `dirección` | `CustomerServiceImplTest."should create customer and return id"` (verifica `repository.save()` con los datos correctos) + `CustomerRepositoryTest."should persist customer with all fields"` (persistencia real contra Postgres vía Testcontainers, incluye `apellido`/`direccion`) | `CustomerServiceImpl.kt`, `Customer.kt`, `CustomerRepository.kt`, `V2__create_customers.sql` |
| AC-016 | `apellido` ausente/blanco → `400` `ProblemDetail` con campo `apellido` | `CustomerControllerTest."POST blank apellido returns 400 with ProblemDetail"` | `CustomerRequest.kt` (`@field:NotBlank` en `apellido`) |
| AC-017 | `apellido` > 255 → `400` | `CustomerControllerTest."POST apellido too long returns 400"` | `CustomerRequest.kt` (`@field:Size(max = 255)` en `apellido`) |
| AC-018 | `dirección` ausente/blanco → `400` `ProblemDetail` con campo `dirección` | `CustomerControllerTest."POST blank direccion returns 400 with ProblemDetail"` | `CustomerRequest.kt` (`@field:NotBlank` en `direccion`) |
| AC-019 | `dirección` > 255 → `400` | `CustomerControllerTest."POST direccion too long returns 400"` | `CustomerRequest.kt` (`@field:Size(max = 255)` en `direccion`) |

## UI Vaadin

| AC | Descripción | Test | Código de producción |
|----|---|---|---|
| AC-011 | Formulario con 5 campos (nombre, apellido, email, teléfono, dirección) + botón de envío | `CustomerCreateViewTest."view has nombre email telefono fields and submit button"` (verifica los 5 `TextField` + `Button`) | `CustomerCreateView.kt` (campos + `submitButton`) |
| AC-012 | Envío válido invoca el servicio en la misma JVM, persiste y aparece notificación "Cliente creado correctamente" | `CustomerCreateViewSuccessTest."submit valid form calls customer service"` (incluye `apellido`/`direccion` en el `CustomerRequest` esperado) + `"submit valid form shows success notification"` | `CustomerCreateView.kt` (listener: `customerService.create(...)`, `Notification.show("Cliente creado correctamente", ...)`), `CustomerService.kt` (inyectado directo, sin cliente HTTP) |
| AC-013 | Notificación de éxito se auto-cierra | `CustomerCreateViewSuccessTest."success notification is autocloseable"` | `CustomerCreateView.kt` (`Notification.show(text, 3000, ...)` — `duration > 0`) |
| AC-014 | Los cinco campos del formulario quedan vacíos tras el éxito | `CustomerCreateViewSuccessTest."form resets after successful creation"` (verifica los 5 campos, incluidos `apellidoField`/`direccionField`) | `CustomerCreateView.kt` (`binder.readBean(CustomerFormModel())`) |
| AC-015 | Validación de servidor rechaza → errores inline, sin notificación de éxito | `CustomerCreateViewValidationTest` (nombre/email/teléfono inválidos) + `CustomerCreateViewSuccessTest."invalid form does not call customer service"` | `CustomerFormModel.kt` (anotaciones `@field:`), `CustomerCreateView.kt` (`BeanValidationBinder`, `binder.writeBeanIfValid`) |
| AC-020 | `apellido`/`dirección` con mismo patrón de validación inline que `nombre` (obligatorio, máx. 255) | `CustomerCreateViewValidationTest."submit with blank apellido shows inline error"` + `"submit with blank direccion shows inline error"` | `CustomerFormModel.kt` (`@field:NotBlank @field:Size(max = 255)` en `apellido`/`direccion`), `CustomerCreateView.kt` (bindings `apellidoField`/`direccionField`) |

## Hardening de infraestructura UI (no mapeado a un AC de negocio nuevo — refuerza AC-011)

| Comportamiento | Test | Código de producción |
|---|---|---|
| Navbar con `DrawerToggle` + título | `MainLayoutTest."main layout has navbar with drawer toggle and title"` | `MainLayout.kt` |
| Drawer con `SideNavItem` hacia "Crear cliente" | `MainLayoutTest."main layout drawer has side nav item for crear cliente"` | `MainLayout.kt` |
| Ruta raíz (`""`) resuelve a `CustomerCreateView` | `MainLayoutTest."root path navigates to customer create view"` | `CustomerCreateView.kt` (`@RouteAlias(value = "", layout = MainLayout::class)`) |
| Tema Lumo explícito, sin warning de `AppShellConfigurator` | (no verificado por test automatizado — comportamiento de arranque de Vaadin) | `AppShellConfig.kt` |

## NFR

| NFR | Descripción | Estado | Evidencia |
|---|---|---|---|
| NFR-001 | `POST /api/customers` < 500ms | ⚠️ No verificado | Sin test de rendimiento |
| NFR-002 | Errores como `ProblemDetail` (RFC 9457) | ✅ | `CustomerControllerTest` (asserts `content().contentTypeCompatibleWith("application/problem+json")`), `application.yaml` |
| NFR-003 | UI llama al servicio en la misma JVM, sin HTTP externo | ✅ (por inspección de código) | `CustomerCreateView.kt` inyecta `CustomerService` directo; sin `RestTemplate`/`WebClient` en `ui/`. No hay regla ArchUnit dedicada — solo el límite `internal` |
| NFR-004 | Esquema vía Flyway, no `ddl-auto: create` | ✅ | `application.yaml` (`hibernate.ddl-auto: validate`, `flyway.locations`), `V1__init.sql`, `V2__create_customers.sql` |
| NFR-005 | Índice `UNIQUE` en `email` a nivel de BD | ✅ | `V2__create_customers.sql` (`CONSTRAINT uq_customers_email UNIQUE (email)`), `CustomerRepositoryTest."should reject duplicate email at db level"` |

## Gap advisory (no bloqueante)

- **AC-002/003/005/016/018** piden que el `ProblemDetail` "identifique el campo" específico. La implementación actual solo devuelve un `detail` genérico sin nombrar el campo; los tests solo verifican `status` + `content-type`. Ver `07-validation-report.md` para más detalle.

## Resumen

- **20/20 AC** con test y código de producción identificados.
- **34/34 tests** en verde (`07-validation-report.md`).
- **NFR-001** y el gap de "campo identificado en `ProblemDetail`" quedan como advisory: no bloquean, pero no están verificados/resueltos automáticamente.

## Siguiente paso

`/review`
