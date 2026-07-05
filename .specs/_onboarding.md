# Onboarding — sdd-kotlin-vaadin

## Clasificación

**GREENFIELD** — andamio puro generado por Spring Initializr.
Solo existe la clase `SddKotlinVaadinApplication.kt` y un test de humo `contextLoads()`.
No hay dominio, vistas Vaadin, repositorios ni migraciones Flyway.

---

## Estado base verificado

| Componente | Estado |
|---|---|
| Spring Boot 4.1.0 | ✅ pom.xml |
| Kotlin 2.3.21 | ✅ pom.xml |
| Java 25 | ✅ pom.xml |
| Vaadin 25.2.0 | ✅ pom.xml + vaadin-bom |
| Maven Wrapper | ✅ mvnw / mvnw.cmd |
| Flyway (dependencia) | ✅ flyway-database-postgresql |
| PostgreSQL driver | ✅ runtime scope |
| kotlin-spring plugin | ✅ kotlin-maven-plugin |
| kotlin-jpa plugin (all-open) | ✅ configurado |
| jackson-module-kotlin | ✅ |

---

## Huecos a resolver antes de construir

### BLOQUEANTE

#### 1. `application.yaml` sin datasource
El archivo solo declara `spring.application.name` y `vaadin.launch-browser`.
Sin la URL de conexión a PostgreSQL el test `contextLoads()` falla al levantar el contexto.

**Acción:** configurar datasource en `application.yaml` (o `application-test.yaml`) apuntando
a un PostgreSQL real. Con Testcontainers esto se resuelve automáticamente vía `@ServiceConnection`.

#### 2. Directorio de migraciones Flyway ausente
Flyway está declarado en el POM pero no existe `src/main/resources/db/migration/`.
Al arrancar Flyway buscará ese directorio y fallará si está vacío o inexistente.

**Acción:** crear el directorio y añadir al menos `V1__init.sql` (aunque sea vacío con un comentario)
antes de levantar la aplicación por primera vez.

---

### CALIDAD / TESTING

#### 3. Testcontainers ausente
No hay ninguna dependencia de Testcontainers en el POM.
Los tests que necesiten base de datos real (JPA, Flyway) no tienen infraestructura de contenedores.

**Acción (wire-harness):**
```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-testcontainers</artifactId>
  <scope>test</scope>
</dependency>
<dependency>
  <groupId>org.testcontainers</groupId>
  <artifactId>postgresql</artifactId>
  <scope>test</scope>
</dependency>
```
Añadir una clase `TestcontainersConfiguration` con `@ServiceConnection` para PostgreSQL.

#### 4. Karibu Testing ausente
No hay soporte para testear vistas Vaadin sin navegador.
Imprescindible para el flujo TDD en la capa UI.

**Acción (wire-harness):**
```xml
<dependency>
  <groupId>com.github.mvysny.kaributesting</groupId>
  <artifactId>karibu-testing-v24</artifactId>
  <version>2.2.2</version>  <!-- verificar última compatible con Vaadin 25 -->
  <scope>test</scope>
</dependency>
```

#### 5. ArchUnit ausente
No hay guardrail que fuerce el límite entre paquetes `api/` e `internal/`.
Sin este guardrail cualquier clase de implementación puede ser referenciada desde fuera del módulo.

**Acción (wire-harness):**
```xml
<dependency>
  <groupId>com.tngtech.archunit</groupId>
  <artifactId>archunit-junit5</artifactId>
  <version>1.4.0</version>
  <scope>test</scope>
</dependency>
```
Añadir un test `ArchitectureTest.kt` con regla: clases en `*.internal.*` no deben ser
accedidas desde fuera de su módulo raíz.

---

### OBSERVACIONES MENORES

- `vaadin-dev` declarado como `<optional>true</optional>` — correcto, solo para desarrollo.
- Los starters de test `spring-boot-starter-*-test` son nuevos en Spring Boot 4.1 (slices dedicados).
  Verificar compatibilidad real al correr `./mvnw test` por primera vez.
- `kotlin-test-junit5` presente — el test runner es JUnit 5, alineado con las convenciones del proyecto.
- No existe `.claude/CLAUDE.md` con convenciones específicas del proyecto. Se recomienda crearlo
  después de `/wire-harness` para fijar el patrón de paquetes elegido.

---

## Resumen de huecos

| Hueco | Tipo | Bloqueante |
|---|---|---|
| Datasource sin configurar | Config | Sí — contextLoads falla |
| db/migration/ inexistente | Config | Sí — Flyway falla al arrancar |
| Testcontainers | Testing | No — pero sin él no hay tests de integración |
| Karibu Testing | Testing | No — pero sin él no hay TDD en UI Vaadin |
| ArchUnit | Calidad | No — pero sin él los límites de módulo no se fuerzan |

---

## Siguiente paso recomendado

```
/wire-harness
```

El harness debe instalar: Testcontainers + PostgreSQL, Karibu Testing, ArchUnit,
la clase `TestcontainersConfiguration`, el directorio `db/migration/` con `V1__init.sql`,
y el `application.yaml` de test con `@ServiceConnection`.

Solo después de que `./mvnw test` pase en verde se inicia el primer `/spec`.
