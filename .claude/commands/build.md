---
description: Construye una tarea con TDD (red, green, refactor)
argument-hint: <id-de-tarea, ej T-001>
allowed-tools: Read, Write, Edit, Bash(./mvnw:*), Bash(docker compose:*)
---

# /build $ARGUMENTS

Construye la tarea `$ARGUMENTS` con TDD. Lee `.specs/.../04-tasks.md` y `.tdd-state.json` para saber qué archivos y qué AC cubre.

Ciclo:

1. **Red**: escribe primero el test que falla, cubriendo los AC de la tarea. Pon `active_task` y `phase: "red"` en `.tdd-state.json`. Corre el test y confirma que falla.
2. **Green**: escribe el mínimo código Kotlin para que pase. Respeta el split api/internal. Marca `phase: "green"`.
3. **Refactor**: limpia sin cambiar comportamiento. Los tests siguen verdes. Marca `phase: "done"`.

Reglas del stack (síguelas al generar código):

- **Kotlin**, no Java. Las anotaciones de validación van con `@field:`.
- **Entidad JPA simple** en `internal`. Sin value objects.
- **Servicio**: interfaz en `api`, `@Service` impl en `internal`. Chequeo de email con `existsByEmailIgnoreCase`, normalizado a minúsculas.
- **Controller** en `api`, devuelve `ResponseEntity` con 201 + Location. Errores con **ProblemDetail** (RFC 9457) en un `@RestControllerAdvice` acotado con `assignableTypes`.
- **UI Vaadin** en `ui`, llama al `CustomerService` directo (misma JVM). `BeanValidationBinder` para la validación inline. El email duplicado se marca en el campo.
- **Tests**: `@DataJpaTest` + Testcontainers para el repo; mockito-kotlin para el servicio; `@WebMvcTest` + `@MockitoBean` para el controller; Karibu (`MockVaadin`) para la vista.

Actualiza `05-implementation-log.md` con lo que hiciste. Al final, lista los archivos tocados, confirma que los tests pasan, y sugiere la siguiente tarea.
