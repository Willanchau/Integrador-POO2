# Requirements — Talleres

Fuente: `docs/vision.md`. Un solo actor (bedel), sin inicio de sesión.
Convención del proyecto: historias de usuario en español como
`Como [rol], quiero [objetivo] para que [beneficio].`

## Functional Requirements

| ID | Title | User Story | Priority | Status |
|----|-------|------------|----------|--------|
| FR-001 | Dar de alta un taller | Como bedel, quiero dar de alta un taller con nombre, fecha de inicio, fecha límite de inscripción y cupo para que los participantes puedan inscribirse. | High | Open |
| FR-002 | Inscribir un participante | Como bedel, quiero inscribir a un participante con nombre y documento en un taller con la inscripción abierta y con lugar para que quede como inscripto vigente. | High | Open |
| FR-003 | Cancelar una inscripción | Como bedel, quiero cancelar una inscripción vigente para que el lugar vuelva al cupo y se conserve constancia de que existió. | High | Open |
| FR-004 | Consultar inscriptos | Como bedel, quiero consultar los inscriptos vigentes de un taller para que sepa quién sigue inscripto. | High | Open |
| FR-005 | Cerrar la inscripción de un taller | Como bedel, quiero cerrar la inscripción de un taller antes de su fecha límite para que deje de aceptar inscriptos sin perder los que ya están vigentes. | High | Open |
| FR-006 | Editar un taller | Como bedel, quiero editar el nombre, las fechas o el cupo de un taller para que quede corregido sin romper las reglas del alta ni dejar el cupo por debajo de los inscriptos vigentes. | High | Open |

## Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Tiempo de respuesta | Cada página de la aplicación debe responder en menos de 2 segundos en la máquina de bedelía. | Performance | High | Open |
| NFR-002 | Mensajes comprensibles | Todo rechazo de una regla de negocio debe mostrar un mensaje en español en la misma pantalla, sin perder los datos ingresados. | Usability | High | Open |

## Constraints

| ID | Title | Constraint | Category | Source | Priority | Status |
|----|-------|------------|----------|--------|----------|--------|
| C-001 | Plataforma de ejecución | El backend debe ejecutarse en Java 21 con Spring Boot en un único módulo Maven. | Technical | | High | Open |
| C-002 | Persistencia | La persistencia debe usar Spring Data JPA con H2 y migraciones Flyway, con `ddl-auto=validate` y `open-in-view=false`. | Technical | | High | Open |
| C-003 | Presentación | La interfaz debe implementarse con Spring MVC y plantillas JTE con Bootstrap 5.3.3 dentro del marco `layout/marco.jte`. | Technical | | High | Open |
| C-004 | Sin seguridad | La aplicación no debe tener inicio de sesión, contraseñas, roles ni Spring Security. | Technical | | High | Open |
