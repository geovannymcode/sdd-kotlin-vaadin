---
description: Arma las barandas de calidad del proyecto (tests, cobertura, guardrail)
allowed-tools: Read, Write, Edit, Bash(./mvnw:*)
---

# /wire-harness

Antes de escribir specs, arma el harness: las barandas que van a frenar el código que no cumple.

Pre-flight: revisa `.specs/_stack.json` y `pom.xml`. Si falta una decisión clave (por ejemplo, no hay herramienta de migración elegida), **detente y pregunta** en vez de asumir. Si eliges algo, déjalo escrito en un ADR.

Para este stack, asegura en el `pom.xml` y la configuración:

1. **Migración**: `spring-boot-starter-flyway` + `flyway-database-postgresql`. En Spring Boot 4 el starter de Flyway está separado.
2. **Web**: en Spring Boot 4 el starter es `spring-boot-starter-webmvc`, no `-web`.
3. **Tests de integración**: `spring-boot-testcontainers` + `org.testcontainers:postgresql`.
4. **Test de la UI**: `karibu-testing-v10-spring`, en la versión que corresponda a tu Vaadin 25.
5. **Guardrail de arquitectura**: `archunit-junit5`, para volver el límite api/internal un test.
6. **JPA**: `ddl-auto: validate`, porque Flyway es el dueño del esquema.

Escribe o actualiza `application.yml` y `compose.yaml` (Postgres 17) si hacen falta.

Al final, lista qué quedó cableado y qué decisión registraste, y sugiere `/spec`.
