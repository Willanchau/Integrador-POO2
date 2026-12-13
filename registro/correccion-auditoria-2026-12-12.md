# Corrección de los hallazgos menores de la auditoría

**Fecha:** 2026-12-12
**Base:** `main` = `origin/main` = `86e179f` (árbol limpio al comenzar)
**Tipo:** corrección manual de documentación y de una etiqueta de prueba.
No es una corrida de skill: por eso no tiene `.export.json` y no se tocó
ningún archivo numerado de `registro/`.

## Contexto

Se auditó el proyecto contra `proyecto.pdf` (funcionalidad, reglas, esquema,
pruebas, ADR, registro de corridas y proceso). El informe no encontró fallas
funcionales: `verify` ya daba 114 pruebas verdes. Quedaron cuatro detalles
menores de coherencia documental y de trazabilidad, que se corrigen en este
cambio.

## Cambios aplicados

| # | Archivo | Cambio | Motivo |
|---|---------|--------|--------|
| 1 | `docs/adr/ADR-004.md` | Nota cruzada después de la tabla de la barra lateral: «Ver ADR-011: la barra lateral suma «Cerrar la inscripción» (`/inscripciones/cerrar`, `activo = "cerrar"`).» | ADR-011 afirmaba que agregaba esa entrada a ADR-004, pero la tabla de ADR-004 no la mostraba. La nota no modifica la decisión: la entrada nueva sigue documentada en ADR-011. |
| 2 | `docs/entity_model.md` | La restricción de TALLER ahora dice: «La fecha de inicio debe ser posterior a la fecha de alta (hoy), y la fecha límite de inscripción debe ser posterior a la fecha de alta y no posterior a la fecha de inicio.» | El texto anterior hablaba de una «fecha de alta» que no es atributo de la tabla y no expresaba la regla real de UC-001 BR-005 ni de `Taller`. |
| 3 | `docs/vision.md` | Se agregó el cierre anticipado de la inscripción a la visión general y a la viñeta del Bedel. | El alcance ya incluye UC-005 y la sección «Los talleres» lo mencionaba, pero la visión y el actor lo omitían. |
| 4 | `src/test/java/edu/unam/talleres/controlador/UC005CerrarInscripcionTest.java` | La prueba `rechazaElTallerFaltante()` ahora declara `scenario = "A5: Falta elegir el taller"`. | La prueba ya cubría ese escenario, pero solo estaba etiquetada con BR-001; faltaba la trazabilidad por escenario. |

### Detalle antes / después

1. `docs/adr/ADR-004.md`, después de la fila `| Consultar inscriptos | ... |`:

   ```text
   > **Ver ADR-011:** la barra lateral suma «Cerrar la inscripción»
   > (`/inscripciones/cerrar`, `activo = "cerrar"`). La entrada nueva está
   > documentada en ADR-011.
   ```

2. `docs/entity_model.md`, línea de **Constraints** de TALLER:

   - Antes: «La fecha de alta del taller debe ser anterior a la fecha límite
     de inscripción, y la fecha límite no puede ser posterior a la fecha de
     inicio.»
   - Después: «La fecha de inicio debe ser posterior a la fecha de alta (hoy),
     y la fecha límite de inscripción debe ser posterior a la fecha de alta y
     no posterior a la fecha de inicio.»

3. `docs/vision.md`:

   - «Dar de alta un taller, inscribir, cancelar, consultar la lista y cerrar
     anticipadamente la inscripción debe poder hacerse desde la bedelía, sin
     planillas.»
   - «**Bedel**: da de alta un taller, inscribe a un participante, cancela una
     inscripción vigente, consulta los inscriptos de un taller y cierra
     anticipadamente la inscripción de un taller.»

4. `UC005CerrarInscripcionTest.java`:

   ```java
   @UseCase(id = "UC-005", scenario = "A5: Falta elegir el taller", businessRules = { "BR-001" })
   void rechazaElTallerFaltante() throws Exception {
   ```

## Lo que no se cambió

- **Código de producción:** no se tocó. Las correcciones son de documentación
  y de una anotación de prueba.
- **`rechazaElTallerInexistente()`:** se dejó como está. Valida un caso
  defensivo («El taller elegido no es válido.») que la especificación de
  UC-005 no describe; no contradice ninguna regla.
- **Estados `Open` de `requirements.md`:** se mantienen. El skill
  `requirements` deriva ese estado del `Status` de los casos de uso
  (`Approved` → `Open`) y el skill `implement` prohíbe editarlo.
- **Archivos de `registro/` ya existentes:** ninguno fue editado ni borrado.

## Verificación

Desde la raíz del proyecto:

```powershell
.\mvnw.cmd verify
```

Resultado:

```text
[INFO] Tests run: 91, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 23, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  01:33 min
```

El diff se limita a los cuatro archivos de la tabla: 6 líneas agregadas y
4 modificadas.

## Estado de este cambio

- Aplicado en el árbol de trabajo, **sin commit** (a pedido).
- **El remoto no fue tocado:** no se hizo `git add`, `git commit` ni
  `git push`.
- Para publicarlo falta un commit (por ejemplo,
  `docs: corrige los hallazgos menores de la auditoría`) y el `push`.
