# Feature: Crear cliente

- **ID:** 2026-07-03-crear-cliente
- **Actor:** Usuario de la aplicación
- **Objetivo:** Registrar un nuevo cliente con sus datos de contacto
- **Estado:** Draft

## Historia de usuario

Como usuario de la aplicación, quiero registrar un nuevo cliente con nombre, apellido, email, teléfono y dirección para tenerlo disponible en el sistema.

## Campos y reglas

| Campo     | Obligatorio | Max | Reglas                                                                 |
|-----------|-------------|-----|------------------------------------------------------------------------|
| nombre    | Sí          | 255 | No puede estar en blanco                                               |
| apellido  | Sí          | 255 | No puede estar en blanco                                               |
| email     | Sí          | 254 | Formato RFC 5322 básico; único en el sistema                           |
| teléfono  | Sí          | 20  | Solo dígitos; prefijo internacional `+` permitido únicamente al inicio |
| dirección | Sí          | 255 | No puede estar en blanco                                               |

Regex de teléfono aceptado: `^\+?[0-9]+$`

## Criterios de aceptacion

### Contrato REST — `POST /api/customers`

- **AC-001** Una petición `POST /api/customers` con `nombre`, `apellido`, `email`, `teléfono` y `dirección` válidos devuelve `201 Created` y un body JSON con el campo `id` del cliente recién creado.
- **AC-002** Si `nombre` está ausente o en blanco, la API devuelve `400 Bad Request` con un cuerpo `ProblemDetail` que identifica el campo `nombre`.
- **AC-003** Si `email` está ausente o en blanco, la API devuelve `400 Bad Request` con un cuerpo `ProblemDetail` que identifica el campo `email`.
- **AC-004** Si `email` no tiene formato de email válido (RFC 5322 básico), la API devuelve `400 Bad Request`.
- **AC-005** Si `teléfono` está ausente o en blanco, la API devuelve `400 Bad Request` con un cuerpo `ProblemDetail` que identifica el campo `teléfono`.
- **AC-006** Si `teléfono` contiene caracteres distintos de dígitos y del `+` inicial (ej. guiones, paréntesis, letras), la API devuelve `400 Bad Request`.
- **AC-007** Si `nombre` supera los 255 caracteres, la API devuelve `400 Bad Request`.
- **AC-008** Si `teléfono` supera los 20 caracteres, la API devuelve `400 Bad Request`.
- **AC-009** Si se envía un `email` que ya existe en la base de datos, la API devuelve `409 Conflict` con un cuerpo `ProblemDetail` que indica la causa.
- **AC-010** La API persiste el cliente en la base de datos: tras una creación exitosa, una consulta directa al repositorio encuentra un registro con los mismos `nombre`, `apellido`, `email`, `teléfono` y `dirección` enviados.
- **AC-016** Si `apellido` está ausente o en blanco, la API devuelve `400 Bad Request` con un cuerpo `ProblemDetail` que identifica el campo `apellido`.
- **AC-017** Si `apellido` supera los 255 caracteres, la API devuelve `400 Bad Request`.
- **AC-018** Si `dirección` está ausente o en blanco, la API devuelve `400 Bad Request` con un cuerpo `ProblemDetail` que identifica el campo `dirección`.
- **AC-019** Si `dirección` supera los 255 caracteres, la API devuelve `400 Bad Request`.

### UI Vaadin — Formulario de creación

- **AC-011** La vista Vaadin contiene un formulario con cinco campos (nombre, apellido, email, teléfono, dirección) y un botón de envío.
- **AC-012** Al hacer clic en enviar con todos los campos válidos, el formulario invoca el servicio de dominio directamente en la misma JVM (no realiza llamadas HTTP externas), el cliente queda persistido y aparece una notificación Vaadin con el texto exacto **"Cliente creado correctamente"**.
- **AC-013** La notificación de éxito se cierra automáticamente (auto-close).
- **AC-014** Tras una creación exitosa, los cinco campos del formulario quedan vacíos (reset).
- **AC-015** Si la validación del lado del servidor rechaza el envío, los mensajes de error se muestran inline junto a cada campo afectado (Vaadin Binder), y no aparece ninguna notificación de éxito.
- **AC-020** Los campos `apellido` y `dirección` siguen el mismo patrón de validación inline (Binder) que `nombre`: obligatorio, máximo 255 caracteres.

## Preguntas abiertas

Todas resueltas.

- **Q-001** ¿Es el teléfono obligatorio? → **Sí.**
- **Q-002** ¿Longitudes máximas? → **nombre 255, email 254, teléfono 20.**
- **Q-003** ¿Email único? ¿Código de error? → **Sí, único. Devuelve `409 Conflict`.**
- **Q-004** ¿Formato del teléfono? → **Solo dígitos; `+` permitido solo al inicio. Regex: `^\+?[0-9]+$`.**
- **Q-005** ¿Requiere autenticación? → **No en esta iteración.**
- **Q-006** ¿Texto de la notificación de éxito? → **"Cliente creado correctamente".**
- **Q-007** ¿El formulario se limpia tras el éxito? → **Sí, reset completo.**
- **Q-008** ¿Se agregan campos `apellido` y `dirección`? → **Sí. Ambos obligatorios, máximo 255 caracteres, sin regla de formato adicional (a diferencia de email/teléfono).**

## Non-Goals

- Navegar a una lista de clientes después de la creación.
- Autenticación o autorización (fuera de alcance en esta iteración).
- Editar o eliminar clientes.
- Búsqueda o filtrado de clientes.
- Importación masiva de clientes.
- Envío de email de bienvenida al cliente creado.
- Validación de que el número de teléfono es real o alcanzable (solo se valida el formato).

## NFR

- **NFR-001** El endpoint `POST /api/customers` debe responder en menos de 500 ms en condiciones normales (sin carga).
- **NFR-002** Los errores de validación de la API deben seguir el formato `ProblemDetail` (RFC 9457) que provee Spring Boot por defecto.
- **NFR-003** El formulario Vaadin invoca el servicio de dominio directamente en la misma JVM; no realiza llamadas HTTP externas.
- **NFR-004** La entidad `Customer` se persiste vía JPA; el esquema se crea mediante migración Flyway versionada (no con `ddl-auto: create`).
- **NFR-005** La unicidad del email debe estar garantizada también a nivel de base de datos mediante un índice `UNIQUE` en la columna `email`, no solo a nivel de aplicación.
