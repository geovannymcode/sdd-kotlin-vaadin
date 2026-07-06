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
