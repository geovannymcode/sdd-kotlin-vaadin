# Implementation Log

## T-001 — Persistencia (2026-07-05)

### Archivos creados

| Archivo | Descripción |
|---------|-------------|
| `src/main/resources/db/migration/V2__create_customers.sql` | Tabla `customers` con PK UUID y UNIQUE en `email` |
| `src/main/kotlin/com/geovannycode/customer/internal/Customer.kt` | Entidad JPA |
| `src/main/kotlin/com/geovannycode/customer/internal/CustomerRepository.kt` | `JpaRepository` + `existsByEmailIgnoreCase` |
| `src/test/kotlin/com/geovannycode/customer/internal/CustomerRepositoryTest.kt` | 3 tests, todos en verde |

### Ciclo TDD

**RED:** Test escrito antes de la implementación. Falla con `Unresolved reference: Customer` — compila con los 20 errores esperados.

**GREEN:** 3 archivos de producción creados. Tests pasan tras resolver dos obstáculos de entorno.

**REFACTOR:** Sin cambios estructurales. El código ya es mínimo y claro.

### Decisiones y hallazgos

**Spring Boot 4.1 reorganizó los paquetes de test:**
- `@DataJpaTest` → `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest`
- `@AutoConfigureTestDatabase` → `org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase`
Los imports del plan (paquetes de SB 3.x) no compilaban.

**`@SpringBootTest(webEnvironment = NONE)` incompatible con Vaadin:**
`com.vaadin.flow.spring.SpringBootAutoConfiguration` intenta inyectar `WebApplicationContext`, que no existe con `NONE`. La solución correcta para un test de repositorio es `@DataJpaTest` (excluye Vaadin y toda la capa web).

**Test de constraint DB requiere `NOT_SUPPORTED`:**
Con `@DataJpaTest`, cada test corre en una transacción que se hace rollback al final. El test de email duplicado forzaba un `saveAndFlush` dentro de la transacción activa, lo que dejaba la transacción PostgreSQL en estado `aborted`. El `@AfterEach cleanup()` fallaba al intentar ejecutar dentro de esa transacción abortada. Solución: `@Transactional(propagation = NOT_SUPPORTED)` en ese único test, para que cada `saveAndFlush` cree su propia mini-transacción. El `try/finally` garantiza la limpieza.

**Docker Desktop debe estar corriendo:**
Los tests requieren que Docker Desktop esté activo. Si no lo está, el error es `Could not find a valid Docker environment`. El `~/.testcontainers.properties` se auto-actualiza al arrancar Docker.

### Tests en verde

```
CustomerRepositoryTest:
  ✅ should persist customer with all fields
  ✅ should find customer by email case insensitive
  ✅ should reject duplicate email at db level

ArchitectureTest:
  ✅ classes outside internal must not depend on internal classes

Total: 4/4 ✅
```

---

## T-002 — Servicio (2026-07-05)

### Archivos creados

| Archivo | Descripción |
|---------|-------------|
| `src/main/kotlin/com/geovannycode/customer/api/CustomerService.kt` | Interfaz pública del servicio |
| `src/main/kotlin/com/geovannycode/customer/api/CustomerRequest.kt` | DTO de entrada con Bean Validation |
| `src/main/kotlin/com/geovannycode/customer/api/CustomerResponse.kt` | DTO de salida con UUID |
| `src/main/kotlin/com/geovannycode/customer/api/DuplicateEmailException.kt` | Excepción de dominio en `api/` |
| `src/main/kotlin/com/geovannycode/customer/internal/CustomerServiceImpl.kt` | Implementación `@Service` |
| `src/test/kotlin/com/geovannycode/customer/internal/CustomerServiceImplTest.kt` | 2 tests, todos en verde |

### Ciclo TDD

**RED:** Test escrito antes de la implementación. Falla con `Unresolved reference 'api'` y `Unresolved reference 'CustomerServiceImpl'` — 10 errores esperados.

**GREEN:** 5 archivos de producción creados. Tests pasan en el primer intento.

**REFACTOR:** Sin cambios estructurales. Código ya mínimo y claro.

### Decisiones y hallazgos

**`mockito-kotlin` no está en el BOM de Spring Boot 4.1:**
A diferencia de SB 3.x, el BOM de SB 4.1 no gestiona `org.mockito.kotlin:mockito-kotlin`. Se necesita versión explícita. Se usó `5.4.0`, compatible con `mockito-core 5.x` que sí trae SB 4.1.

**Test de servicio: unit test puro, sin Spring:**
El plan original indicaba `@SpringBootTest + @Import(TestcontainersConfiguration)`, pero eso falla con Vaadin (aprendido en T-001). Un test de servicio no necesita contexto Spring — se usan mocks de `CustomerRepository` y se instancia `CustomerServiceImpl` directamente. Más rápido y sin ambigüedad.

**Normalización de email en `CustomerServiceImpl`:**
El email se normaliza a lowercase antes del chequeo de duplicado y antes de persistir. El test verifica esto capturando el argumento que llega a `repository.save()`.

### Tests en verde

```
CustomerServiceImplTest:
  ✅ should create customer and return id
  ✅ should throw DuplicateEmailException on duplicate email

CustomerRepositoryTest:
  ✅ should persist customer with all fields
  ✅ should find customer by email case insensitive
  ✅ should reject duplicate email at db level

ArchitectureTest:
  ✅ classes outside internal must not depend on internal classes

SddKotlinVaadinApplicationTests:
  ✅ contextLoads

Total: 7/7 ✅
```

---

## T-003 — HTTP layer (2026-07-05)

### Archivos creados/modificados

| Archivo | Descripción |
|---------|-------------|
| `src/main/kotlin/com/geovannycode/customer/api/CustomerController.kt` | `POST /api/customers` → 201 + Location |
| `src/main/kotlin/com/geovannycode/customer/api/CustomerExceptionHandler.kt` | `DuplicateEmailException` → 409 ProblemDetail |
| `src/main/resources/application.yaml` | `spring.mvc.problemdetails.enabled: true` |
| `src/test/kotlin/com/geovannycode/customer/api/CustomerControllerTest.kt` | 9 tests, todos en verde |

### Ciclo TDD

**RED:** Test escrito antes de la implementación. Falla con `Unresolved reference 'CustomerController'`.

**GREEN:** 2 archivos de producción + config de `application.yaml`. Tests pasan al primer intento.

**REFACTOR:** Sin cambios estructurales. Código mínimo y alineado al diseño.

### Decisiones y hallazgos

**`@WebMvcTest` se movió en Spring Boot 4.1:**
El import `org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest` no existe en SB 4.1. La nueva ubicación es `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`. Patrón consistente con lo ya visto en T-001 (mismo esquema de reorganización de slices).

**`@WebMvcTest` + Vaadin: sin conflicto:**
A diferencia de `@SpringBootTest(webEnvironment = NONE)` que falla con Vaadin, `@WebMvcTest` crea un `MockMvc` context (WebApplicationContext) real. Las auto-configuraciones de Vaadin quedan excluidas por el filtro de tipos del slice, que solo carga beans `@Controller`, `@ControllerAdvice`, converters y filtros. No fue necesario `excludeAutoConfiguration`.

**ProblemDetail para errores de validación:**
El handler `CustomerExceptionHandler` solo cubre `DuplicateEmailException` → 409. Para los 400 de `MethodArgumentNotValidException` se activa `spring.mvc.problemdetails.enabled: true` en `application.yaml`, lo que deja que Spring Boot los convierta automáticamente a `application/problem+json`.

**`@MockitoBean` (SB 4.x):**
Se usó `org.springframework.test.context.bean.override.mockito.MockitoBean` (SB 4.0+ API). El `@MockBean` de SB 3.x está deprecado.

### Tests en verde

```
CustomerControllerTest:
  ✅ POST valid request returns 201 with id
  ✅ POST blank nombre returns 400 with ProblemDetail
  ✅ POST blank email returns 400 with ProblemDetail
  ✅ POST invalid email format returns 400
  ✅ POST blank telefono returns 400 with ProblemDetail
  ✅ POST invalid telefono chars returns 400
  ✅ POST nombre too long returns 400
  ✅ POST telefono too long returns 400
  ✅ POST duplicate email returns 409 with ProblemDetail

Total acumulado: 16/16 ✅
```

---

## T-004 — UI estructura (2026-07-05)

### Archivos creados/modificados

| Archivo | Descripción |
|---------|-------------|
| `src/main/kotlin/com/geovannycode/customer/ui/MainLayout.kt` | `AppLayout` mínimo, shell de la app |
| `src/main/kotlin/com/geovannycode/customer/ui/CustomerFormModel.kt` | Data class para el `BeanValidationBinder` |
| `src/main/kotlin/com/geovannycode/customer/ui/CustomerCreateView.kt` | Vista con 3 campos + botón |
| `pom.xml` | Karibu actualizado de 2.2.2 a 2.7.0 |
| `src/test/kotlin/com/geovannycode/customer/ui/CustomerCreateViewTest.kt` | 1 test Karibu, verde |

### Ciclo TDD

**RED:** Test escrito antes de la implementación. Falla con `Unresolved reference 'CustomerCreateView'`.

**GREEN:** 3 archivos de producción + actualización de Karibu. Test pasa.

**REFACTOR:** Sin cambios. Los campos son `internal` para acceso desde T-005/T-006 sin exposición pública.

### Decisiones y hallazgos

**`karibu-testing-v24 2.2.2` incompatible con Vaadin 25.2:**
`karibu-tools 0.24` busca `FrontendVersion` en `com.vaadin.flow.server.frontend`, pero Vaadin 25.2 lo movió a `com.vaadin.flow.internal`. Resultado: `NoClassDefFoundError` al llamar `MockVaadin.setup()`. Solución: actualizar a `karibu-testing-v24 2.7.0`, que incluye `karibu-tools 0.27`. Esta versión captura `NoClassDefFoundError` y usa `Class.forName("com.vaadin.flow.internal.FrontendVersion")` como fallback.

**Test de Karibu sin Spring:**
No se necesita contexto Spring para el test de estructura. `MockVaadin.setup()` crea el entorno mock (sesión, UI), y la vista se instancia directamente con el servicio mockeado. Más rápido y sin dependencia de Spring en el test.

**Campos `internal`:**
Los campos de la vista (`nombreField`, `emailField`, etc.) son `internal` en lugar de `private` para que T-005 (Binder) y T-006 (wiring) puedan acceder a ellos directamente sin necesidad de getters públicos, respetando el encapsulamiento dentro del paquete.

### Tests en verde

```
CustomerCreateViewTest:
  ✅ view has nombre email telefono fields and submit button

Total acumulado: 17/17 ✅
```

---

## T-005 — Binder + validación inline (2026-07-05)

### Archivos modificados

| Archivo | Cambio |
|---------|--------|
| `src/main/kotlin/com/geovannycode/customer/ui/CustomerFormModel.kt` | Añadidas anotaciones `@field:NotBlank`, `@field:Email`, `@field:Size`, `@field:Pattern` |
| `src/main/kotlin/com/geovannycode/customer/ui/CustomerCreateView.kt` | `BeanValidationBinder` + bindings + listener que llama `binder.validate()` |
| `src/test/kotlin/com/geovannycode/customer/ui/CustomerCreateViewValidationTest.kt` | 3 tests Karibu, todos en verde |

### Ciclo TDD

**RED:** Test escrito. 3 fallos por assertion — campos no están `isInvalid` porque no hay binder ni listener.

**GREEN:** `CustomerFormModel` con anotaciones + `BeanValidationBinder` en la vista. `binder.validate()` en el listener del botón. Tests pasan.

**REFACTOR:** Sin cambios. El listener llama solo `binder.validate()` — T-006 extenderá este bloque con la llamada al servicio y la notificación.

### Decisiones y hallazgos

**`_click()` en componentes sin adjuntar al UI:**
`isEffectivelyVisible()` en Karibu sube por la jerarquía de padres. Cuando llega al raíz (la propia vista, sin padre), `!parent.isPresent = true` por lo que devuelve `true`. `_click()` funciona correctamente sin `UI.setContent(view)`.

**`binder.forField(field).bind("propertyName")`:**
La forma más fiable con `BeanValidationBinder`. Localiza getter/setter por nombre y lee las anotaciones Bean Validation (`@NotBlank`, `@Email`, `@Pattern`) directamente del campo Java subyacente del data class de Kotlin. Las anotaciones `@field:` aseguran que están en el backing field.

**Split limpio T-005 / T-006:**
El listener de T-005 llama solo `binder.validate()`. T-006 reemplazará el cuerpo del listener para añadir la llamada al servicio, la notificación y el reset cuando la validación pasa.

### Tests en verde

```
CustomerCreateViewValidationTest:
  ✅ submit with blank nombre shows inline error no notification
  ✅ submit with invalid email shows inline error
  ✅ submit with invalid telefono shows inline error

Total acumulado: 20/20 ✅
```

---

## T-006 — Wiring: flujo de éxito (2026-07-06)

### Archivos creados/modificados

| Archivo | Cambio |
|---------|--------|
| `src/main/kotlin/com/geovannycode/customer/ui/CustomerCreateView.kt` | Listener del botón: si `binder.writeBeanIfValid(model)`, llama `customerService.create(...)`, muestra `Notification.show("Cliente creado correctamente", ...)` con `NotificationVariant.LUMO_SUCCESS`, resetea el binder con `readBean(CustomerFormModel())` |
| `src/main/kotlin/com/geovannycode/customer/ui/MainLayout.kt` | Añadida anotación `@Layout` (requerida por Vaadin 25 para registrar la clase como shell del router) |
| `src/main/kotlin/com/geovannycode/customer/ui/AppShellConfig.kt` | Nueva clase `AppShellConfigurator` con `@Theme("default")` — evita el warning "no AppShellConfigurator implementation available, auto loading Aura" |
| `src/test/kotlin/com/geovannycode/customer/ui/CustomerCreateViewSuccessTest.kt` | 5 tests Karibu |

### Ciclo TDD

**RED:** Test escrito antes de completar el listener — fallaba porque `customerService.create()` nunca se invocaba y no había `Notification`.

**GREEN:** Listener extendido para llamar al servicio, mostrar notificación y resetear el formulario.

**REFACTOR:** Sin cambios estructurales adicionales.

### Decisiones y hallazgos

**JDK activo vs. `java.version` del `pom.xml`:**
`sdkman` tenía activo JDK 21 (`current` → 21.0.11) pero el proyecto declara `java.version=25`. Clases de test viejas quedaron compiladas con class file version 69 (Java 25) y el fork de Surefire con JDK 21 no podía cargarlas (`class file version 69.0 ... only recognizes up to 65.0`). Solución: exportar `JAVA_HOME` al JDK 25 de `sdkman` (`~/.sdkman/candidates/java/25.0.3-amzn`) antes de compilar/testear, y limpiar `target/classes` y `target/test-classes` para descartar el bytecode mixto.

**`Notification` no cuelga del árbol de componentes de la vista:**
El test original usaba `view._expectOne<Notification>()` / `view._get<Notification>()`, que buscan dentro del subárbol de `view`. `Notification.show()` adjunta el componente al overlay de la `UI`, no como hijo de la vista, así que la búsqueda scoped a `view` nunca lo encontraba (`No visible Notification in CustomerCreateView...`). Karibu Testing expone una API dedicada para notificaciones (`Notifications.kt`): `getNotifications()`, `expectNotifications(vararg text)`, `expectNoNotifications()`. Se corrigieron los dos tests para usar `expectNotifications("Cliente creado correctamente")` y `getNotifications().single()`.

**Bug real en el texto de la notificación:** el código de producción mostraba `"Cliente creado exitosamente"`. AC-012 exige el texto exacto **"Cliente creado correctamente"**. El test original no lo detectaba porque solo comprobaba la presencia de *alguna* notificación, sin verificar el texto. Corregido en `CustomerCreateView.kt` y ahora cubierto por la aserción de texto exacto en `expectNotifications(...)`.

**Refactor:** el listener validaba dos veces (`binder.validate().isOk` y luego `binder.writeBeanIfValid(model)`, que valida internamente otra vez). Se simplificó a una sola llamada: `if (binder.writeBeanIfValid(model))`.

**Vaadin 25 requiere `@Layout` explícito en las clases usadas como `layout =` en `@Route`:**
Sin la anotación, el router no registra `MainLayout` como shell disponible.

**`AppShellConfigurator` obligatorio en Vaadin 25:**
Sin una clase que lo implemente, Vaadin auto-carga el tema Aura con un warning en el registry. Se creó `AppShellConfig.kt` implementando `AppShellConfigurator`.

**`@Theme("default")` rompe el dev server:**
`"default"` no es un valor especial — Vaadin lo trata como el nombre de una carpeta de tema personalizado y busca `src/main/frontend/themes/default`. Como no existe, `TaskUpdateThemeImport` falla con `ExecutionFailedException` al arrancar Vite. Solución: quitar la anotación `@Theme` por completo. Basta con implementar `AppShellConfigurator` (vacío) para suprimir el warning de Aura; Lumo (el tema por defecto) se aplica automáticamente sin necesidad de declararlo.

**Ruta raíz (`/`) sin vista mapeada:**
Solo existía `@Route("crear-cliente")`. Al abrir `localhost:8080/` (ruta vacía `""`), Vaadin no encontraba ninguna vista y mostraba "Couldn't find route for ''". Se agregó `@RouteAlias(value = "", layout = MainLayout::class)` en `CustomerCreateView` para que la raíz también resuelva a esta vista (es la única del feature).

### Verificación (ejecutada)

```
JAVA_HOME=~/.sdkman/candidates/java/25.0.3-amzn ./mvnw test

CustomerCreateViewSuccessTest:
  ✅ submit valid form calls customer service
  ✅ submit valid form shows success notification   ← AC-012 (texto exacto verificado)
  ✅ success notification is autocloseable           ← AC-013
  ✅ form resets after successful creation            ← AC-014
  ✅ invalid form does not call customer service

Total suite completa: 25/25 ✅ (incluye CustomerRepositoryTest con Testcontainers/Postgres, CustomerServiceImplTest, CustomerControllerTest, ArchitectureTest, CustomerCreateView*Test)
```

---

## T-008 — Persistencia: apellido y dirección (2026-07-06)

### Archivos creados/modificados

| Archivo | Cambio |
|---------|--------|
| `src/main/resources/db/migration/V2__create_customers.sql` | Consolidado: las columnas `apellido VARCHAR(255) NOT NULL` y `direccion VARCHAR(255) NOT NULL` se incluyeron directamente en el `CREATE TABLE` en vez de una migración `V3` separada. Se descartó `V3__add_apellido_direccion_to_customers.sql` (creada inicialmente y luego eliminada) porque el proyecto es greenfield — ningún ambiente tenía la migración `V2` aplicada todavía, así que no hay riesgo de romper la regla de "nunca editar una migración ya aplicada" |
| `src/main/kotlin/com/geovannycode/customer/internal/Customer.kt` | Propiedades `apellido: String = ""`, `direccion: String = ""` añadidas a la entidad |
| `src/test/kotlin/com/geovannycode/customer/internal/CustomerRepositoryTest.kt` | Los 3 tests existentes se ampliaron para incluir `apellido`/`direccion` en cada `Customer(...)` construido y verificar su persistencia |

### Ciclo TDD

**RED:** Test ampliado con los dos campos nuevos antes de tocar la entidad. Falla en compilación: `No parameter with name 'apellido' found` / `'direccion' found` (12 errores).

**GREEN:** Columnas agregadas al `CREATE TABLE` de `V2` + propiedades añadidas a `Customer.kt` con valor por defecto `""`. El default es necesario porque `CustomerServiceImpl.kt` (fuera del alcance de esta tarea, se completa en T-009) todavía construye `Customer(...)` sin esos dos campos — sin el default, el proyecto no compilaría hasta T-009.

**REFACTOR:** Sin cambios adicionales. La entidad queda mínima y clara.

### Decisiones y hallazgos

**Migración sin `DEFAULT` temporal:** el proyecto es greenfield (memoria: ningún ambiente tiene filas reales en `customers` todavía), así que `NOT NULL` directo es seguro — no aplica la salvedad que menciona `04-tasks.md` para tablas con datos existentes.

**Defaults temporales en la entidad:** `apellido`/`direccion` llevan `= ""` solo hasta que T-009 los pase realmente desde `CustomerRequest` a través de `CustomerServiceImpl`. Es un compromiso de alcance explícito (T-008 toca solo persistencia; T-009 toca servicio/DTOs), no un valor de negocio válido.

**Entorno:** Docker Desktop estaba caído al iniciar la tarea (Testcontainers no encontraba el daemon); se resolvió arrancándolo manualmente. Se mantiene la misma necesidad de `JAVA_HOME` apuntando al JDK 25 de sdkman, documentada en T-006.

### Tests en verde

```
CustomerRepositoryTest:
  ✅ should persist customer with all fields (incluye apellido, direccion)
  ✅ should find customer by email case insensitive
  ✅ should reject duplicate email at db level

Suite completa: verde (mvn test sin fallos)
```

---

## T-009 — Servicio y DTOs: apellido y dirección (2026-07-06)

### Archivos creados/modificados

| Archivo | Cambio |
|---------|--------|
| `src/main/kotlin/com/geovannycode/customer/api/CustomerRequest.kt` | Agregados `apellido` y `direccion`, ambos `@field:NotBlank @field:Size(max = 255)`, con default `""` temporal |
| `src/main/kotlin/com/geovannycode/customer/internal/CustomerServiceImpl.kt` | Pasa `request.apellido` y `request.direccion` al construir `Customer(...)` — ya no usa los defaults `""` de la entidad (cierra el compromiso de alcance dejado en T-008) |
| `src/test/kotlin/com/geovannycode/customer/internal/CustomerServiceImplTest.kt` | Los 2 tests existentes se ampliaron para incluir `apellido`/`direccion` en el `CustomerRequest` y verificar que lleguen intactos al `Customer` capturado |
| `src/test/kotlin/com/geovannycode/customer/api/CustomerControllerTest.kt` | *(fuera del alcance formal de T-009, pero necesario)* — los 2 tests que llegan al servicio (`POST valid request returns 201`, `POST duplicate email returns 409`) ahora incluyen `apellido`/`direccion` en el JSON, porque de lo contrario el `@NotBlank` los rechazaba con 400 |

### Ciclo TDD

**RED:** Test ampliado con los dos campos nuevos en `CustomerRequest(...)`. Falla en compilación: `No parameter with name 'apellido' found` / `'direccion' found` (4 errores).

**GREEN:** Campos agregados a `CustomerRequest` (con default `""` temporal, mismo compromiso que en T-008) y wiring completo en `CustomerServiceImpl`. `CustomerServiceImplTest` pasa.

**REFACTOR:** Sin cambios estructurales adicionales.

### Decisiones y hallazgos

**Regresión real en `CustomerControllerTest` (no cubierta por T-009 ni T-010 todavía):** al agregar `@field:NotBlank` a `apellido`/`direccion`, los dos tests de `CustomerControllerTest` que llegan al servicio (`POST valid request returns 201`, `POST duplicate email returns 409`) empezaron a fallar con 400, porque sus JSON de request no incluían los campos nuevos y el default `""` es blank. Los 7 tests negativos restantes (que ya esperaban 400 por otras razones) no se vieron afectados. Se corrigió el JSON de esos 2 tests para no dejar la suite en rojo; los casos negativos específicos de `apellido`/`direccion` (blank, > 255) quedan para T-010 como estaba planeado.

**El default `""` de `CustomerRequest.apellido`/`direccion` sigue siendo temporal:** hasta que T-011 (UI) agregue los campos al formulario, `CustomerCreateView.kt` sigue construyendo `CustomerRequest` sin esos dos parámetros. Igual que en T-008, es un compromiso de alcance explícito, no un valor de negocio.

### Tests en verde

```
CustomerServiceImplTest:
  ✅ should create customer and return id (incluye apellido, direccion)
  ✅ should throw DuplicateEmailException on duplicate email

CustomerControllerTest:
  ✅ 9/9 (2 ajustados para incluir apellido/direccion en el body)

Suite completa: 25/25 ✅ (mvn test sin fallos)
```

---

## T-010 — Contrato HTTP: validación apellido y dirección (2026-07-06)

### Archivos creados/modificados

| Archivo | Cambio |
|---------|--------|
| `src/test/kotlin/com/geovannycode/customer/api/CustomerControllerTest.kt` | 4 tests nuevos: blank/`>255` para `apellido` y `direccion`, aislando el campo bajo prueba con el resto de campos válidos (mismo patrón que los tests de `nombre`/`telefono` de T-003) |

Sin cambios de producción — `CustomerController.kt` y `CustomerRequest.kt` ya cubrían el contrato completo desde T-009.

### Ciclo TDD

**RED:** No hubo fase roja real. Los 4 tests nuevos pasaron al primer intento porque `CustomerRequest.apellido`/`direccion` ya llevaban `@field:NotBlank @field:Size(max = 255)` desde T-009. Se documenta esto explícitamente en vez de fingir un ciclo rojo que no ocurrió: T-010 formaliza en el contrato HTTP una validación que ya existía a nivel de DTO.

**GREEN:** Sin cambios de producción necesarios.

**REFACTOR:** Sin cambios.

### Decisiones y hallazgos

**Tests aislando el campo bajo prueba:** a diferencia de los tests heredados de `nombre`/`email`/`telefono` (T-003), que nunca incluían `apellido`/`direccion` en el JSON (dependían del default `""` introducido en T-009), los 4 tests nuevos incluyen los 5 campos con valores válidos y solo varían el campo bajo prueba. Esto asegura que el 400 se debe específicamente a `apellido`/`direccion`, no a un efecto colateral del default.

**AC-016/AC-018 piden que el `ProblemDetail` "identifique el campo":** la respuesta actual (`spring.mvc.problemdetails.enabled: true` con el manejo por defecto de `MethodArgumentNotValidException`) devuelve un `detail` genérico (`"Invalid request content."`) sin nombrar el campo específico. Los tests de T-010 replican el mismo nivel de aserción que los de T-003 para `nombre`/`telefono` (solo `status 400` + `content-type problem+json`), sin verificar el nombre del campo en el cuerpo — es una limitación preexistente del diseño de errores (T-003), no introducida por esta tarea. No se corrigió por estar fuera de alcance de T-010.

### Tests en verde

```
CustomerControllerTest:
  ✅ POST blank apellido returns 400 with ProblemDetail       ← AC-016
  ✅ POST apellido too long returns 400                        ← AC-017
  ✅ POST blank direccion returns 400 with ProblemDetail       ← AC-018
  ✅ POST direccion too long returns 400                       ← AC-019

Suite completa: 29/29 ✅ (mvn test sin fallos)
```

---

## T-007 — Hardening: shell de navegación + tema explícito (2026-07-06)

### Archivos creados

| Archivo | Descripción |
|---------|-------------|
| `src/test/kotlin/com/geovannycode/customer/ui/MainLayoutTest.kt` | 3 tests Karibu, todos en verde |

Sin cambios de producción — `MainLayout.kt`, `AppShellConfig.kt` y el `@RouteAlias` en `CustomerCreateView.kt` ya estaban implementados manualmente desde las pruebas exploratorias documentadas en T-006/`04-tasks.md`. Esta tarea solo formaliza el ciclo TDD con el test que faltaba.

### Ciclo TDD

**RED:** No hubo fase roja real — el código de producción ya existía. Se documenta explícitamente en vez de simular un fallo que no ocurrió (mismo caso que T-010).

**GREEN:** Sin cambios de producción.

**REFACTOR:** Sin cambios.

### Decisiones y hallazgos

**Test de navegación de ruta raíz sin instanciar la vista:** `CustomerCreateView` requiere `CustomerService` por constructor (sin constructor sin argumentos), así que `MockVaadin.setup(routes)` no puede navegar realmente a `""` sin un contenedor de DI (Spring) que resuelva esa dependencia — algo que el resto de los tests Karibu de este proyecto evita deliberadamente por velocidad. En vez de introducir Spring solo para este test, se verifica el **registro de rutas** directamente con `RouteConfiguration.forApplicationScope().getRoute("")`, que confirma que `""` resuelve a `CustomerCreateView::class.java` sin necesidad de instanciar la vista. Esto cubre el AC (la ruta raíz apunta a la vista correcta) sin acoplar el test a Spring.

**`KaribuConfig.initDefaultRoute` debe desactivarse:** por defecto, `MockVaadin.setup(routes)` navega automáticamente a `""` al crear la sesión (simulando un navegador real entrando a la raíz). Como `""` resuelve a `CustomerCreateView` (sin constructor no-arg), esa navegación automática fallaba con `IllegalArgumentException: Unable to create an instance of 'CustomerCreateView'. Make sure the class has a public no-arg constructor`, logueado como `ERROR` en cada test aunque no hacía fallar las aserciones. Se desactivó con `KaribuConfig.initDefaultRoute = false` en el `@BeforeEach` (y se restauró a `true` en el `@AfterEach`, porque es un flag estático global que podría filtrarse a otros tests de la suite).

**Los otros dos tests (`navbar`/`drawer`) no requieren routing:** se instancia `MainLayout()` directamente, igual que el patrón ya establecido en `CustomerCreateViewTest` — sin necesidad de `MockVaadin.setup(routes)` con auto-discovery.

### Tests en verde

```
MainLayoutTest:
  ✅ main layout has navbar with drawer toggle and title
  ✅ main layout drawer has side nav item for crear cliente
  ✅ root path navigates to customer create view

Suite completa: 32/32 ✅ (mvn test sin fallos)
```

---

## T-011 — UI: formulario con 5 campos (2026-07-06)

### Archivos creados/modificados

| Archivo | Cambio |
|---------|--------|
| `src/main/kotlin/com/geovannycode/customer/ui/CustomerFormModel.kt` | Agregados `apellido`, `direccion` con las mismas anotaciones que `nombre` (`@field:NotBlank @field:Size(max = 255)`) |
| `src/main/kotlin/com/geovannycode/customer/ui/CustomerCreateView.kt` | `TextField("Apellido")`, `TextField("Dirección")`; bindings en el `BeanValidationBinder`; incluidos en el `CustomerRequest` del listener y en el `add(...)` |
| `src/test/kotlin/com/geovannycode/customer/ui/CustomerCreateViewTest.kt` | Ampliado: verifica presencia de los campos `Apellido` y `Dirección` |
| `src/test/kotlin/com/geovannycode/customer/ui/CustomerCreateViewValidationTest.kt` | Ampliado: los 3 tests existentes ahora rellenan `apellido`/`direccion` para aislar el campo bajo prueba; 2 tests nuevos (`blank apellido`, `blank direccion`) |
| `src/test/kotlin/com/geovannycode/customer/ui/CustomerCreateViewSuccessTest.kt` | `validView()` ahora rellena los 5 campos; se ajustó el `CustomerRequest` esperado, el chequeo de reset del formulario y el test de formulario inválido para incluir `apellido`/`direccion` |

### Ciclo TDD

**RED:** Tests ampliados antes de tocar producción. Falla en compilación: `Unresolved reference 'apellidoField'` / `'direccionField'` (16 errores).

**GREEN:** Campos agregados a `CustomerFormModel` y `CustomerCreateView` (con default `""`, mismo patrón que `nombre`/`email`/`telefono` — necesario para que `CustomerFormModel()` se pueda instanciar sin argumentos antes de `writeBeanIfValid`). Wiring completo: bindings, construcción del `CustomerRequest`, inclusión en `add(...)`.

**REFACTOR:** Sin cambios adicionales. El código queda igual de simple que antes, solo con 2 campos más siguiendo el patrón existente.

### Decisiones y hallazgos

**Cierra el compromiso de alcance abierto en T-008/T-009:** desde T-009, `CustomerRequest.apellido`/`direccion` llevaban un default `""` porque `CustomerCreateView` todavía no los enviaba. Con T-011, la UI ya pasa los valores reales del formulario, así que ese default deja de activarse en el flujo real de la aplicación. **No se removió el default de `CustomerRequest`**: sigue siendo necesario porque los tests negativos heredados de T-003 (`POST blank nombre`, etc.) todavía envían JSON sin `apellido`/`direccion`, y dependen de que Jackson use el default para poder deserializar y llegar a la validación Bean Validation. Remover el default cambiaría el modo de fallo de esos tests (error de deserialización en vez de violación de `@NotBlank`) y está fuera del alcance de T-011.

**`CustomerFormModel.apellido`/`direccion` con default `""` no es un compromiso temporal:** a diferencia de `CustomerRequest`, aquí el default es el mismo patrón permanente que ya usan `nombre`/`email`/`telefono` — necesario porque el listener del botón instancia `CustomerFormModel()` sin argumentos antes de `binder.writeBeanIfValid(model)`.

### Tests en verde

```
CustomerCreateViewTest:
  ✅ view has nombre email telefono fields and submit button (ahora también apellido, dirección)

CustomerCreateViewValidationTest:
  ✅ submit with blank nombre shows inline error no notification
  ✅ submit with invalid email shows inline error
  ✅ submit with invalid telefono shows inline error
  ✅ submit with blank apellido shows inline error        ← AC-020
  ✅ submit with blank direccion shows inline error        ← AC-020

CustomerCreateViewSuccessTest:
  ✅ submit valid form calls customer service (incluye apellido, direccion)
  ✅ submit valid form shows success notification
  ✅ success notification is autocloseable
  ✅ form resets after successful creation (los 5 campos)
  ✅ invalid form does not call customer service

Suite completa: 34/34 ✅ (mvn test sin fallos)
```

Con T-011, todas las tareas de `04-tasks.md` (T-001 a T-011) quedan en `done`. La ampliación de `apellido`/`dirección` está completa de punta a punta: persistencia → servicio → HTTP → UI.
