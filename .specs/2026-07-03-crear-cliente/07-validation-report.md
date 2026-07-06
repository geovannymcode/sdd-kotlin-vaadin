# Validation Report — Crear cliente

- **Feature:** `2026-07-03-crear-cliente`
- **Fecha:** 2026-07-06
- **Entorno:** Postgres vía `docker compose up -d` (contenedor ya activo), JDK 25 (Corretto `25.0.3-amzn`), Maven wrapper

## Nota sobre el entorno

El `pom.xml` declara `<java.version>25</java.version>`, pero `sdkman` tenía activo JDK 21 (`current` → `21.0.11-amzn`). Con JDK 21 activo, Surefire fallaba al cargar clases de test compiladas con Java 25 (`class file version 69.0 ... only recognizes up to 65.0`). Se resolvió exportando `JAVA_HOME=~/.sdkman/candidates/java/25.0.3-amzn` antes de compilar y testear. Si esto se repite, hay que fijar el JDK activo del proyecto (`sdk use java 25.0.3-amzn` u homólogo) antes de correr `./mvnw`.

## Comando ejecutado

```
docker compose up -d
JAVA_HOME=~/.sdkman/candidates/java/25.0.3-amzn ./mvnw test
```

## Resultado

```
BUILD SUCCESS
Tests run: 25, Failures: 0, Errors: 0, Skipped: 0
```

| Clase de test | Tipo | Tests | Resultado |
|---|---|---|---|
| `SddKotlinVaadinApplicationTests` | Contexto Spring completo | 1 | ✅ |
| `CustomerRepositoryTest` | `@DataJpaTest` + Testcontainers (Postgres real) | 3 | ✅ |
| `CustomerServiceImplTest` | Unit test (mock de `CustomerRepository`) | 2 | ✅ |
| `CustomerControllerTest` | `@WebMvcTest` + `@MockitoBean` | 9 | ✅ |
| `CustomerCreateViewTest` | Karibu Testing (estructura UI) | 1 | ✅ |
| `CustomerCreateViewValidationTest` | Karibu Testing (validación inline) | 3 | ✅ |
| `CustomerCreateViewSuccessTest` | Karibu Testing (flujo de éxito) | 5 | ✅ |
| `ArchitectureTest` | ArchUnit (límite api/internal) | 1 | ✅ |

Los cinco tipos de test exigidos por el harness están presentes y en verde: persistencia (Testcontainers), servicio, contrato HTTP, vista (Karibu) y arquitectura (ArchUnit).

## Cobertura

El proyecto no tiene configurado JaCoCo ni otro plugin de cobertura en `pom.xml` — no hay métrica de cobertura de líneas/ramas disponible. Cobertura funcional (AC → test) documentada en `07a-traceability.md`.

## Hallazgos durante la validación

Antes de este `/validate`, en la sesión de `/build T-006` se detectaron y corrigieron dos bugs reales (documentados en `05-implementation-log.md`):
1. Texto de notificación incorrecto (`"Cliente creado exitosamente"` en vez de `"Cliente creado correctamente"` — AC-012).
2. Test usando la API incorrecta de Karibu para localizar `Notification` (buscaba en el árbol de la vista en vez de usar `expectNotifications()`/`getNotifications()`).

Ambos ya están corregidos y cubiertos por la suite verde actual.

## Gaps frente a los NFR (no bloqueantes para este validate)

- **NFR-001** (`POST /api/customers` < 500ms): no hay un test que mida tiempo de respuesta. No hay indicio de que se incumpla, pero no está verificado automáticamente.
- **NFR-003** (UI sin llamadas HTTP externas): cierto por inspección de código (`CustomerCreateView` inyecta `CustomerService` directamente, sin `RestTemplate`/`WebClient`/`HttpClient` en el paquete `ui`), pero no hay una regla ArchUnit que lo garantice a futuro — solo la regla existente de `internal` vs resto de paquetes.

Ninguno de los dos bloquea el veredicto de este validate porque los AC correspondientes (funcionales) sí están cubiertos; se dejan como advisory para `/review`.

## Siguiente paso

`/review`
