# sdd-kotlin-vaadin

Proyecto de ejemplo desarrollado con **SDD (Spec-Driven Development)**: aplicación Kotlin + Spring Boot + Vaadin Flow para el registro de clientes.

## Stack

| Componente | Versión |
|---|---|
| Kotlin | 2.3.21 |
| Java | 25 |
| Spring Boot | 4.1.0 |
| Vaadin Flow | 25.2.0 |
| PostgreSQL | 17 |
| Flyway | (vía `flyway-database-postgresql`) |
| Build tool | Maven (wrapper incluido) |

## Requisitos previos

- **JDK 25** instalado y configurado como `JAVA_HOME`.
- **Docker Desktop** corriendo (para PostgreSQL vía `compose.yaml` y para los tests con Testcontainers).
- **Node.js** (lo gestiona automáticamente el `vaadin-maven-plugin` en el primer build).

## Levantar la base de datos

```bash
docker compose up -d
```

Esto levanta PostgreSQL 17 en `localhost:5432` con la base `sdd_kotlin_vaadin` (usuario/clave: `postgres`/`postgres`), configurada en `compose.yaml`.

## Ejecutar la aplicación

```bash
./mvnw spring-boot:run
```

La app queda disponible en [http://localhost:8080](http://localhost:8080). La ruta raíz (`/`) y `/crear-cliente` muestran el formulario de alta de clientes.

## Ejecutar los tests

```bash
./mvnw test
```

> Requiere Docker Desktop activo (Testcontainers para los tests de persistencia con PostgreSQL real).

## Build completo

```bash
./mvnw clean verify
```

## Estructura del proyecto

```
src/main/kotlin/com/geovannycode/
├── SddKotlinVaadinApplication.kt   # entry point Spring Boot
└── customer/
    ├── api/        # contratos públicos: Service, DTOs, Controller, excepciones
    ├── internal/   # implementación: entidad JPA, repositorio, ServiceImpl
    └── ui/         # vistas Vaadin: MainLayout, CustomerCreateView, AppShellConfig
```

- `api/` expone lo que otros módulos/paquetes pueden usar.
- `internal/` es de uso exclusivo del paquete `customer` (verificado con ArchUnit en `ArchitectureTest`).
- `ui/` contiene únicamente vistas Vaadin, que consumen `CustomerService` desde `api/`.

## Documentación de la feature (SDD)

Todo el proceso de especificación, diseño, tareas y log de implementación de la feature "Crear cliente" está en:

```
.specs/2026-07-03-crear-cliente/
├── 01-spec.md               # historia de usuario, criterios de aceptación, NFR
├── 02-spec-review.md
├── 03-design.md
├── 04-tasks.md              # desglose de tareas (T-001 a T-006)
├── 05-implementation-log.md # bitácora ciclo TDD (red/green/refactor) por tarea
└── .tdd-state.json          # estado de las tareas
```

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/customers` | Crea un cliente. Body: `{ "nombre", "email", "telefono" }`. Devuelve `201` + `Location` o `400`/`409` con `ProblemDetail`. |

## Notas del taller

Este repositorio se usa como material de un taller de SDD. Los comandos de build/test se ejecutan manualmente por cada asistente — no se automatizan como parte del proceso de especificación.
