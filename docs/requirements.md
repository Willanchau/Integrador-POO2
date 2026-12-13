# Requirements — Talleres

Fuente: `docs/vision.md`. Un solo actor, el bedel, sin inicio de sesión (C-004).
Convención del proyecto: historias de usuario en español como
`Como [rol], quiero [objetivo] para que [beneficio].`
Los términos del catálogo son los del glosario (`docs/glossary.md`).
Los estados de progreso siguen a los casos de uso que enlazan cada requisito: los seis casos de uso están en `Approved`, así que todos los requisitos quedan en `Open`.

## Functional Requirements

| ID | Title | User Story | Priority | Status |
|----|-------|------------|----------|--------|
| FR-001 | Dar de alta un taller | Como bedel, quiero dar de alta un taller con nombre, fecha de inicio, fecha límite de inscripción y cupo para que los participantes puedan inscribirse. | High | Open |
| FR-002 | Inscribir un participante | Como bedel, quiero inscribir a un participante con nombre y documento en un taller con la inscripción abierta y con lugar para que quede como inscripto vigente. | High | Open |
| FR-003 | Cancelar una inscripción | Como bedel, quiero cancelar una inscripción vigente para que el lugar vuelva al cupo y quede constancia de que existió. | High | Open |
| FR-004 | Consultar inscriptos | Como bedel, quiero consultar los inscriptos vigentes de un taller para que sepa quién sigue inscripto. | High | Open |
| FR-005 | Cerrar la inscripción de un taller | Como bedel, quiero cerrar la inscripción de un taller antes de su fecha límite para que deje de aceptar inscriptos sin perder los que ya están vigentes. | High | Open |
| FR-006 | Editar un taller | Como bedel, quiero editar el nombre, las fechas o el cupo de un taller para que quede corregido sin romper las reglas del alta ni dejar el cupo por debajo de los inscriptos vigentes. | High | Open |
| FR-007 | Impedir el doble inscripto | Como bedel, quiero que el sistema rechace inscribir a una persona cuyo documento ya tiene una inscripción vigente en el mismo taller para que nadie quede dos veces inscripto. | High | Open |

## Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Tiempo de respuesta | Cada página de la aplicación debe responder en menos de 2 segundos en la máquina de bedelía. | Performance | High | Open |
| NFR-002 | Mensajes comprensibles | En el 100 % de los flujos alternativos que rechazan una operación, el sistema debe mostrar un mensaje en español en la misma pantalla y conservar los datos ingresados. | Usability | High | Open |
| NFR-003 | Integridad bajo concurrencia | Si dos operaciones sobre el mismo taller se ejecutan a la vez, el sistema debe rechazar el conflicto en el 100 % de las ejecuciones, de modo que nunca queden inscripciones vigentes por encima del cupo ni dos inscripciones vigentes con el mismo documento. | Scalability | High | Open |

## Constraints

| ID | Title | Constraint | Category | Source | Priority | Status |
|----|-------|------------|----------|--------|----------|--------|
| C-001 | Plataforma de ejecución | El backend debe ejecutarse en Java 21 con Spring Boot en un único módulo Maven. | Technical | | High | Open |
| C-002 | Persistencia | La persistencia debe usar Spring Data JPA con H2 y migraciones Flyway, con `ddl-auto=validate` y `open-in-view=false`. | Technical | | High | Open |
| C-003 | Presentación | La interfaz debe implementarse con Spring MVC y plantillas JTE con Bootstrap 5.3.3 dentro del marco `layout/marco.jte`. | Technical | | High | Open |
| C-004 | Sin seguridad | La aplicación no debe tener inicio de sesión, contraseñas, roles ni Spring Security. | Technical | | High | Open |
| C-005 | Organización por capa | El código debe organizarse en paquetes por capa (`controlador`, `servicio`, `modelo`, `repositorio`, `dto`) bajo `edu.unam.talleres`, sin subpaquetes por caso de uso. | Technical | | High | Open |
| C-006 | Migraciones inmutables | Las migraciones deben vivir en `src/main/resources/db/migration`, con una tabla por archivo (`VNNN__descripcion_snake.sql`), y una migración ya aplicada no se edita. | Technical | | High | Open |
