# Tareas — Crear cliente

- **Feature:** 2026-07-03-crear-cliente
- **Diseño:** `03-design.md`

Los dos tracks pueden arrancar en paralelo. T-006 es el único que bloquea hasta que T-002 esté en verde (necesita `CustomerService` real para inyectarlo en la vista).

---

## Track Backend

### T-001 — Persistencia (Entidad + Repositorio + Migración)

**Descripción:** Crear la tabla `customers` en base de datos y el acceso JPA.

**Archivos a crear:**

| Archivo | Paquete |
|---------|---------|
| `Customer.kt` | `com.geovannycode.customer.internal` |
| `CustomerRepository.kt` | `com.geovannycode.customer.internal` |
| `V2__create_customers.sql` | `src/main/resources/db/migration/` |

**AC cubiertos:** AC-010 (parcial — persistencia), NFR-004, NFR-005

**Test (red → green → refactor):**

```
test: CustomerRepositoryTest (@DataJpaTest + @Import(TestcontainersConfiguration))
  - should_persist_customer_with_all_fields
  - should_find_customer_by_email
  - should_reject_duplicate_email_at_db_level  ← NFR-005
```

**Dependencias previas:** ninguna.

---

### T-002 — Capa de servicio

**Descripción:** Contrato público del servicio (interfaz + DTOs + excepción) e implementación.

**Archivos a crear:**

| Archivo | Paquete |
|---------|---------|
| `CustomerService.kt` | `com.geovannycode.customer.api` |
| `CustomerRequest.kt` | `com.geovannycode.customer.api` |
| `CustomerResponse.kt` | `com.geovannycode.customer.api` |
| `DuplicateEmailException.kt` | `com.geovannycode.customer.api` |
| `CustomerServiceImpl.kt` | `com.geovannycode.customer.internal` |

**AC cubiertos:** AC-001 (lógica), AC-009, AC-010

**Test (red → green → refactor):**

```
test: CustomerServiceImplTest (@SpringBootTest + @Import(TestcontainersConfiguration))
  - should_create_customer_and_return_id        ← AC-001, AC-010
  - should_throw_DuplicateEmailException_on_dup ← AC-009
```

**Dependencias previas:** T-001 completa.

---

### T-003 — Capa HTTP (Controlador + Handler de excepciones)

**Descripción:** Endpoint REST `POST /api/customers` y mapeo de errores a códigos HTTP.

**Archivos a crear:**

| Archivo | Paquete |
|---------|---------|
| `CustomerController.kt` | `com.geovannycode.customer.api` |
| `CustomerExceptionHandler.kt` | `com.geovannycode.customer.api` |

**AC cubiertos:** AC-001, AC-002, AC-003, AC-004, AC-005, AC-006, AC-007, AC-008, AC-009

**Test (red → green → refactor):**

```
test: CustomerControllerTest (@WebMvcTest(CustomerController::class) + mock CustomerService)
  - POST_valid_request_returns_201_with_id              ← AC-001
  - POST_blank_nombre_returns_400_with_ProblemDetail    ← AC-002
  - POST_blank_email_returns_400_with_ProblemDetail     ← AC-003
  - POST_invalid_email_format_returns_400               ← AC-004
  - POST_blank_telefono_returns_400_with_ProblemDetail  ← AC-005
  - POST_invalid_telefono_chars_returns_400             ← AC-006
  - POST_nombre_too_long_returns_400                    ← AC-007
  - POST_telefono_too_long_returns_400                  ← AC-008
  - POST_duplicate_email_returns_409_with_ProblemDetail ← AC-009
```

**Dependencias previas:** T-002 completa.

---

## Track Frontend (Vaadin)

### T-004 — Estructura del formulario

**Descripción:** Crear la vista con el layout, los tres campos y el botón. Sin lógica de envío todavía.

**Archivos a crear:**

| Archivo | Paquete |
|---------|---------|
| `MainLayout.kt` | `com.geovannycode.customer.ui` |
| `CustomerFormModel.kt` | `com.geovannycode.customer.ui` |
| `CustomerCreateView.kt` | `com.geovannycode.customer.ui` |

**AC cubiertos:** AC-011

**Test (red → green → refactor):**

```
test: CustomerCreateViewTest (Karibu Testing)
  - view_has_nombre_email_telefono_fields_and_submit_button ← AC-011
```

**Dependencias previas:** ninguna (usa `CustomerService` como stub/mock en tests).

---

### T-005 — Validación en UI (Binder)

**Descripción:** Configurar el Vaadin Binder con las mismas reglas que Bean Validation. Mostrar errores inline cuando el formulario es inválido.

**Archivos modificados:**

| Archivo | Cambio |
|---------|--------|
| `CustomerCreateView.kt` | Añadir configuración del Binder |
| `CustomerFormModel.kt` | Ajustar si hace falta para el Binder |

**AC cubiertos:** AC-015

**Test (red → green → refactor):**

```
test: CustomerCreateViewValidationTest (Karibu Testing)
  - submit_with_blank_nombre_shows_inline_error_no_notification  ← AC-015
  - submit_with_invalid_email_shows_inline_error                 ← AC-015
  - submit_with_invalid_telefono_shows_inline_error              ← AC-015
```

**Dependencias previas:** T-004 completa.

---

### T-006 — Wiring: flujo de éxito

**Descripción:** Conectar el botón de envío a `CustomerService.create()`, mostrar la notificación de éxito y limpiar el formulario.

**Archivos modificados:**

| Archivo | Cambio |
|---------|--------|
| `CustomerCreateView.kt` | Handler del botón, `Notification.show(...)`, reset del Binder |

**AC cubiertos:** AC-012, AC-013, AC-014

**Test (red → green → refactor):**

```
test: CustomerCreateViewSuccessTest (Karibu Testing + mock CustomerService)
  - submit_valid_form_calls_customer_service             ← AC-012 (invocación al servicio)
  - submit_valid_form_shows_success_notification        ← AC-012 (notificación)
  - success_notification_is_autocloseable               ← AC-013
  - form_resets_after_successful_creation               ← AC-014
```

**Dependencias previas:** T-005 completa + T-002 completa (interfaz `CustomerService` disponible).

---

## Cadena de dependencias

```
T-001 ──► T-002 ──► T-003
                         (backend listo)

T-004 ──► T-005 ──► T-006
               ▲
          requiere T-002
          (CustomerService disponible)
```

Los dos tracks arrancan en paralelo con T-001 y T-004. T-006 es el único punto de convergencia: necesita T-005 y T-002.

---

## Orden de ejecución sugerido

```
T-001 → T-002 → T-003     (backend completo)
T-004 → T-005             (UI scaffolding + validación, paralelo al backend)
T-006                     (wiring final, cuando T-002 y T-005 están verdes)
```
