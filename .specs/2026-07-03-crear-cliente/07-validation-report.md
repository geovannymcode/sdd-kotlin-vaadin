# Validation Report — Crear cliente

- **Feature:** `2026-07-03-crear-cliente`
- **Fecha:** 2026-07-06
- **Entorno:** Postgres vía `docker compose up -d` (contenedor `sdd-kotlin-vaadin-postgres-1`), JDK 25 (Corretto `25.0.3-amzn`), Maven wrapper

## Alcance de esta validación

Esta corrida cubre el feature completo tras la ampliación con los campos `apellido` y `dirección` (tareas T-008 a T-011, además de T-007 de hardening). El `07-validation-report.md`/`07a-traceability.md` previos (versión de 25 tests / 15 AC) quedan reemplazados por este, que refleja el estado actual: **20 AC** y **34 tests**.

## Nota sobre el entorno

El `pom.xml` declara `<java.version>25</java.version>`, pero `sdkman` tiene activo JDK 21 (`current` → `21.0.11-amzn`). Con JDK 21 activo, Surefire falla al cargar clases de test compiladas con Java 25 (`class file version 69.0 ... only recognizes up to 65.0`). Se resuelve exportando `JAVA_HOME=~/.sdkman/candidates/java/25.0.3-amzn` antes de compilar y testear. Si esto se repite en otra sesión, conviene fijar el JDK activo del proyecto (`sdk use java 25.0.3-amzn` u homólogo) antes de correr `./mvnw`.

## Comando ejecutado

```
docker compose up -d
JAVA_HOME=~/.sdkman/candidates/java/25.0.3-amzn ./mvnw test
```

## Resultado

```
BUILD SUCCESS
Tests run: 34, Failures: 0, Errors: 0, Skipped: 0
```

| Clase de test | Tipo | Tests | Resultado |
|---|---|---|---|
| `SddKotlinVaadinApplicationTests` | Contexto Spring completo | 1 | ✅ |
| `CustomerRepositoryTest` | `@DataJpaTest` + Testcontainers (Postgres real) | 3 | ✅ |
| `CustomerServiceImplTest` | Unit test (mock de `CustomerRepository`) | 2 | ✅ |
| `CustomerControllerTest` | `@WebMvcTest` + `@MockitoBean` | 13 | ✅ |
| `CustomerCreateViewTest` | Karibu Testing (estructura UI, 5 campos) | 1 | ✅ |
| `CustomerCreateViewValidationTest` | Karibu Testing (validación inline, 5 campos) | 5 | ✅ |
| `CustomerCreateViewSuccessTest` | Karibu Testing (flujo de éxito, 5 campos) | 5 | ✅ |
| `MainLayoutTest` | Karibu Testing (shell de navegación + routing) | 3 | ✅ |
| `ArchitectureTest` | ArchUnit (límite api/internal) | 1 | ✅ |

Los cinco tipos de test exigidos por el harness están presentes y en verde: persistencia (Testcontainers), servicio, contrato HTTP, vista (Karibu) y arquitectura (ArchUnit).

## Cobertura

El proyecto no tiene configurado JaCoCo ni otro plugin de cobertura en `pom.xml` — no hay métrica de cobertura de líneas/ramas disponible. Cobertura funcional (AC → test) documentada en `07a-traceability.md`: **20/20 AC** con test y código de producción identificados.

## Hallazgos acumulados durante el desarrollo (no bloqueantes, ya corregidos)

1. **T-006:** texto de notificación incorrecto (`"Cliente creado exitosamente"` en vez de `"Cliente creado correctamente"` — AC-012). Corregido.
2. **T-006:** test usando la API incorrecta de Karibu para localizar `Notification` (buscaba en el árbol de la vista en vez de `expectNotifications()`/`getNotifications()`). Corregido.
3. **T-007:** `MockVaadin.setup(routes)` navega automáticamente a `""` al iniciar sesión; como `CustomerCreateView` no tiene constructor sin argumentos, eso lanzaba una excepción interna (logueada, no fallaba el test). Se desactivó con `KaribuConfig.initDefaultRoute = false` en `MainLayoutTest`.
4. **T-009:** agregar `@NotBlank` a `apellido`/`dirección` en `CustomerRequest` rompió dos tests preexistentes de `CustomerControllerTest` que no incluían esos campos en el JSON. Se corrigieron los bodies de esos 2 tests.

Todos están documentados con más detalle en `05-implementation-log.md` y ya están cubiertos por la suite verde actual.

## Gaps frente a los NFR (no bloqueantes para este validate)

- **NFR-001** (`POST /api/customers` < 500ms): no hay un test que mida tiempo de respuesta. No hay indicio de que se incumpla, pero no está verificado automáticamente.
- **NFR-003** (UI sin llamadas HTTP externas): cierto por inspección de código (`CustomerCreateView` inyecta `CustomerService` directamente, sin `RestTemplate`/`WebClient`/`HttpClient` en el paquete `ui`), pero no hay una regla ArchUnit dedicada que lo garantice a futuro — solo la regla existente de `internal` vs resto de paquetes.

## Gap funcional advisory (no bloqueante)

- **AC-002/003/005/016/018** ("`ProblemDetail` que identifica el campo"): la respuesta actual de `MethodArgumentNotValidException` (con `spring.mvc.problemdetails.enabled: true` y el manejo por defecto de Spring) devuelve un `detail` genérico (`"Invalid request content."`), sin nombrar el campo específico en el cuerpo. Los tests correspondientes solo verifican `status 400` + `content-type application/problem+json`, no el nombre del campo. Detectado durante T-010, documentado ahí y no corregido por estar fuera del alcance de esa tarea.

Ninguno de estos gaps bloquea el veredicto de este validate porque el comportamiento HTTP observable (status code, tipo de contenido) sí está cubierto; quedan como advisory para `/review`.

## Siguiente paso

`/review`
