# Talleres — Integrador de POO II

Aplicación web para que la bedelía de la facultad administre los talleres de
extensión sin planillas: da de alta y edita talleres, inscribe participantes,
cancela inscripciones, consulta los inscriptos y cierra la inscripción de un
taller antes de su fecha límite.

El proyecto corresponde al integrador de **Programación Orientada a Objetos II**
y usa un único módulo Maven con Spring Boot.

## Funcionalidad

| Caso de uso | Pantalla |
|---|---|
| UC-001 Dar de alta un taller | `/talleres/nuevo` |
| UC-002 Inscribir un participante | `/inscripciones/nueva` |
| UC-003 Cancelar una inscripción | `/inscripciones/cancelar` |
| UC-004 Consultar inscriptos | `/talleres` |
| UC-005 Cerrar la inscripción de un taller | `/inscripciones/cerrar` |
| UC-006 Editar un taller | `/talleres/editar` |

Reglas centrales:

- El cupo es un entero entre 1 y 100 y no se supera con inscripciones vigentes.
- Una misma persona (por documento) no queda dos veces vigente en un taller.
- La inscripción se acepta hasta la fecha límite inclusive, salvo que el bedel
  la cierre antes.
- Cancelar no borra la inscripción: la deja como constancia sin vigencia.
- Cerrar la inscripción no cancela a los inscriptos vigentes.
- La edición solo se ofrece para talleres con la fecha de inicio y la fecha
  límite posteriores a hoy, aplica las reglas del alta y no deja el cupo por
  debajo de los inscriptos vigentes. No reabre una inscripción cerrada.

## Extensiones elegidas

- **Cerrar la inscripción de un taller (chica, UC-005).** El bedel puede cerrar
  anticipadamente la inscripción de un taller antes de su fecha límite. Un taller
  cerrado deja de ofrecerse para inscribir y no recibe nuevas inscripciones, pero
  conserva las inscripciones vigentes y su fecha límite no cambia. El cierre es
  definitivo: no hay operación para reabrirlo.
- **Editar un taller (chica, UC-006).** El bedel puede corregir el nombre, la
  fecha de inicio, la fecha límite de inscripción o el cupo de un taller cuyas
  fechas todavía permiten cumplir las reglas del alta. La edición conserva las
  inscripciones, no reabre una inscripción cerrada y no permite un cupo menor
  que la cantidad de inscriptos vigentes.

## Stack

- Java 21
- Spring Boot 4.1.1 (Spring MVC, Spring Data JPA, Flyway)
- Vistas JTE con Bootstrap 5.3.3
- H2 en memoria y `ddl-auto=validate`
- Pruebas: JUnit 5, MockMvc, Playwright y ArchUnit
- Sin usuarios, contraseñas, roles, sesión ni Spring Security (por consigna)

## Requisitos

- JDK 21
- Conexión a internet la primera vez que se ejecutan las pruebas de navegador
  (Playwright descarga Chromium)

No hace falta instalar Maven ni una base de datos: se usa el wrapper incluido y
H2 en memoria.

## Cómo ejecutar

En Linux, macOS o Git Bash:

```bash
./mvnw spring-boot:run
```

En Windows (PowerShell o CMD):

```powershell
.\mvnw.cmd spring-boot:run
```

La aplicación queda en <http://localhost:8080>. La base se crea al arrancar con
las migraciones de Flyway y se pierde al detener la aplicación.

## Cómo probar

```bash
./mvnw verify
```

En Windows:

```powershell
.\mvnw.cmd verify
```

`verify` ejecuta:

- Pruebas unitarias de las entidades y del dominio (`*Test`).
- Pruebas de controlador con MockMvc por caso de uso y por flujo alternativo.
- Pruebas de concurrencia reales sobre la base compartida.
- Pruebas de navegador con Playwright (`*IT`), con el servidor en un puerto
  aleatorio y un contexto de navegador nuevo por prueba.

Si no se quieren correr las pruebas de navegador:

```bash
./mvnw test
```

## Estructura

```text
src/main/java/edu/unam/talleres/
  controlador/   controladores MVC
  servicio/      casos de uso y transacciones
  modelo/        entidades y reglas del dominio
  repositorio/   repositorios Spring Data JPA
  dto/           formularios y datos de las vistas
src/main/jte/             vistas JTE
src/main/resources/db/migration/   migraciones Flyway V001..V004
src/test/java/            pruebas unitarias, MockMvc, Playwright y ArchUnit
docs/                     fuente de verdad del proyecto
registro/                 registro de las corridas de los skills AIUP
```

Los paquetes siguen la organización por capas de ADR-005 y `ArquitecturaTest`
verifica que no haya ciclos ni dependencias prohibidas entre capas.

## Decisiones de diseño

Las decisiones están registradas en `docs/adr/`:

- ADR-003 y ADR-009: el taller es el punto de control de concurrencia y se
  bloquea con versión optimista antes de operar sobre una inscripción.
- ADR-005: paquetes por capa, sin módulos ni subpaquetes por caso de uso.
- ADR-006: la consulta devuelve `Optional` cuando el taller no existe.
- ADR-007: el estado de la inscripción es un enum persistido como texto.
- ADR-008: el conflicto de concurrencia se traduce a una excepción de dominio
  con un aspecto, fuera de la transacción.
- ADR-010: la fecha actual sale de un `Clock` inyectado con la zona
  `America/Argentina/Buenos_Aires`; las pruebas usan un reloj fijo.
- ADR-011: el cierre anticipado de la inscripción es un estado del taller
  (`inscripcion_cerrada`), definitivo y sin cancelar inscripciones.
- ADR-012: la edición reutiliza las reglas del alta, solo se ofrece para
  talleres con fechas futuras y conserva las inscripciones y el cierre.

## Documentación

- `docs/vision.md`: problema, actores y alcance.
- `docs/requirements.md`: requisitos funcionales, no funcionales y restricciones.
- `docs/use_cases.puml`: diagrama de casos de uso.
- `docs/use_cases/UC-00*.md`: especificación de cada caso de uso.
- `docs/entity_model.md`: diagrama entidad-relación y reglas del esquema.
- `docs/glossary.md`: glosario del dominio.
- `docs/adr/`: decisiones de arquitectura vigentes.

Los documentos de `docs/` son la fuente de verdad: el código y las migraciones
se derivan de ellos.

## Proceso de trabajo

El proyecto se desarrolla con los skills AIUP de `.opencode/skills/`. Cada
corrida se registra con `./ejecutar.sh` en `registro/` y se confirma con un
commit cuyo mensaje es el comando del skill, por ejemplo `/implement UC-005`.
