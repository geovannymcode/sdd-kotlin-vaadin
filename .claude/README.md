# Flujo SDD para Kotlin + Spring Boot + Vaadin

Esta carpeta `.claude` trae los comandos del flujo spec-driven, ajustados a este stack:
Kotlin 2.3, Spring Boot 4.1, Vaadin 25, PostgreSQL 17. Arquitectura en capas, paquete
por feature, con split `api` / `internal`. Nada de hexagonal, nada de Angular.

Esta basado en el framework de Loiane Groner (specs-driven-development), traducido a
este stack. La UI es Vaadin Flow en la misma JVM, asi que no hay app de frontend aparte.

## Como instalarlo

1. Genera el proyecto en start.spring.io (Spring Initializr): Kotlin, Java 25,
   Spring Boot 4.1, y agrega las dependencias Vaadin, Spring Web, Spring Data JPA,
   Validation, Flyway, PostgreSQL Driver.
2. Copia esta carpeta `.claude` a la raiz del proyecto.
3. Abre el proyecto con Claude Code.

## Orden de los comandos

```
/onboard                                  # clasifica el stack, detecta huecos
/wire-harness                             # arma las barandas (tests, cobertura, guardrail)
/spec <url-del-issue o descripcion>       # escribe la especificacion
/spec-review 2026-05-09-create-new-customer
/plan 2026-05-09-create-new-customer
/build T-001                              # ... una tarea a la vez (red, green, refactor)
/build T-006
/validate                                 # corre todo el harness + trazabilidad
/review                                   # auditoria final contra la spec
```

Cada comando deja un artefacto en `.specs/`. Al terminar, levantas el proyecto:

```
docker compose up -d
./mvnw spring-boot:run
```
