# ADR-001 — Split api/internal dentro del paquete customer

**Fecha:** 2026-07-05
**Estado:** Aceptado

## Contexto

Kotlin no tiene visibilidad `package-private`. Sin una convención explícita, cualquier clase de la implementación (`CustomerRepository`, `Customer`) puede ser importada directamente desde la UI o desde otro feature, creando acoplamiento accidental.

## Decisión

Dividir `com.geovannycode.customer` en dos sub-paquetes:

- **`api/`**: contrato público. Cualquier código fuera de `customer/` puede importar de aquí.
- **`internal/`**: detalles de implementación. Solo código dentro de `customer/internal/` puede importar de aquí.
- **`ui/`**: vistas Vaadin. Depende de `api/`, nunca de `internal/`.

El límite se refuerza con la regla ArchUnit existente en `ArchitectureTest.kt`:

```kotlin
noClasses()
    .that().resideOutsideOfPackages("com.geovannycode..internal..")
    .should().dependOnClassesThat()
    .resideInAPackage("com.geovannycode..internal..")
    .allowEmptyShould(true)
```

Cuando `internal/` tenga clases reales, la regla empezará a verificar el límite.

## Consecuencias

- La UI (`ui/`) inyecta `CustomerService` (api/), no `CustomerServiceImpl` (internal/).
- El controlador REST (`CustomerController`) inyecta `CustomerService`, no la impl.
- Si se necesita exponer algo de `internal/` hacia afuera, la decisión correcta es moverlo a `api/`, no relajar la regla de ArchUnit.
- El precio es que `CustomerController` vive en `api/`, lo que puede parecer contradictorio (los controladores son infraestructura, no contrato), pero simplifica el número de sub-paquetes para este feature de tamaño pequeño.
