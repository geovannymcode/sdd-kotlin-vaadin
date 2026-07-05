# Diseño técnico — Crear cliente

- **Feature:** 2026-07-03-crear-cliente
- **Fecha:** 2026-07-05

---

## 1. Estructura de paquetes

El feature vive enteramente bajo `com.geovannycode.customer`. Dentro de ese paquete hay tres zonas:

```
com.geovannycode.customer
├── api/           ← contrato público: interfaz de servicio, DTOs, excepciones, controlador
├── internal/      ← implementación oculta: entidad JPA, repositorio, servicio impl
└── ui/            ← vistas Vaadin; depende solo de api/, nunca de internal/
```

En Kotlin no existe `package-private`. El límite es una **convención reforzada por ArchUnit** (ver ADR-001). La regla está en `ArchitectureTest.kt` y ya pasa en verde.

```
src/main/kotlin/com/geovannycode/customer/
├── api/
│   ├── CustomerController.kt       REST endpoint POST /api/customers
│   ├── CustomerExceptionHandler.kt @RestControllerAdvice → 409 para DuplicateEmailException
│   ├── CustomerService.kt          interface: fun create(request: CustomerRequest): CustomerResponse
│   ├── CustomerRequest.kt          data class con anotaciones de validación Bean Validation
│   ├── CustomerResponse.kt         data class { id: UUID }
│   └── DuplicateEmailException.kt  RuntimeException lanzada por el servicio
├── internal/
│   ├── Customer.kt                 @Entity @Table(name="customers")
│   ├── CustomerRepository.kt       JpaRepository<Customer, UUID>
│   └── CustomerServiceImpl.kt      @Service implementa CustomerService
└── ui/
    ├── MainLayout.kt               @Layout @Route("") DrawerLayout de Vaadin
    ├── CustomerFormModel.kt        data class para Binder (campos: nombre, email, telefono)
    └── CustomerCreateView.kt       @Route("clientes") FormLayout + Binder + Notification
```

---

## 2. Entidad JPA

`Customer` es una entidad JPA simple, sin comportamiento de dominio. El esquema lo gestiona Flyway; Hibernate solo valida (`ddl-auto: validate`).

```
customers
┌────────────┬──────────────┬──────────────┐
│ id UUID PK │ nombre NN    │ email NN UQ  │  telefono NN
└────────────┴──────────────┴──────────────┘
```

Migración: `V2__create_customers.sql` (V1 es el baseline vacío).

---

## 3. Contrato REST

### Request

```
POST /api/customers
Content-Type: application/json

{
  "nombre":   "Juan García",
  "email":    "juan@example.com",
  "telefono": "+573001234567"
}
```

Validaciones Bean Validation sobre `CustomerRequest`:
- `nombre`: `@NotBlank`, `@Size(max = 255)`
- `email`: `@NotBlank`, `@Email`, `@Size(max = 254)`
- `telefono`: `@NotBlank`, `@Size(max = 20)`, `@Pattern(regexp = "^\\+?[0-9]+$")`

### Respuestas

| Código | Cuándo | Body |
|--------|--------|------|
| 201 Created | Creación exitosa | `{ "id": "<uuid>" }` |
| 400 Bad Request | Validación Bean Validation falla | `ProblemDetail` (RFC 9457) |
| 409 Conflict | Email duplicado | `ProblemDetail` con detail descriptivo |

Spring Boot 4.1 produce `ProblemDetail` automáticamente para `MethodArgumentNotValidException`. Para `DuplicateEmailException`, `CustomerExceptionHandler` lo construye manualmente.

---

## 4. Cómo la UI Vaadin llama al servicio

La vista `CustomerCreateView` recibe `CustomerService` inyectado por Spring (misma JVM). No hay HTTP entre la UI y el backend.

```
[Botón "Guardar"]
  → Binder.validate()
  → Si válido: customerService.create(model.toRequest())
      → CustomerServiceImpl → CustomerRepository.save()
      → Si email duplicado: lanza DuplicateEmailException
          → View captura la excepción → muestra error inline
      → Si éxito: Notification.show("Cliente creado correctamente", autoClose)
                  + Binder.readBean(CustomerFormModel()) // reset
  → Si inválido: Binder muestra errores inline, no hay llamada al servicio
```

`CustomerFormModel` es una `data class` con campos mutables para el Binder de Vaadin. No es el DTO de la API.

---

## 5. Capas y dependencias

```
CustomerCreateView (ui/)
  └─ depende de ──► CustomerService (api/)
                         ▲
                   implementado por
                         │
              CustomerServiceImpl (internal/)
                  └─ depende de ──► CustomerRepository (internal/)
                                         └─ mapea ──► Customer (internal/)

CustomerController (api/)
  └─ depende de ──► CustomerService (api/)

CustomerExceptionHandler (api/)
  └─ captura ──► DuplicateEmailException (api/)
```

La UI **nunca** importa nada de `internal/`. El controlador REST tampoco. Solo `CustomerServiceImpl` conoce `Customer` y `CustomerRepository`.
