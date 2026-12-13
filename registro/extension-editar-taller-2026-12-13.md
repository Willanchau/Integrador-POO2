# Extensión «Editar un taller» (UC-006)

**Fecha:** 2026-12-13
**Base:** `main` = `947f30e` (`docs: corrige los hallazgos menores de la auditoria`),
árbol limpio al comenzar.
**Tipo:** implementación manual de una extensión, de la documentación al código
y las pruebas. No es una corrida de `ejecutar.sh`: por eso no hay `.export.json`
ni archivos numerados nuevos en `registro/`.

## Alcance

Segunda extensión del integrador: **Editar un taller** (chica, UC-006). Permite
corregir el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo
de un taller cuyas fechas todavía permiten cumplir las reglas del alta. No hay
cambio de esquema: `nombre`, `fecha`, `fecha_limite` y `cupo` ya existen, así que
no hay migración nueva ni cambios en `docs/entity_model.md` (`ddl-auto=validate`
sigue pasando).

Decisiones registradas en **ADR-012**:

- Las validaciones del alta se extraen a `Taller.validarDatos(...)` y las
  reutiliza `Taller.editar(...)` contra la fecha del día de la confirmación.
- Solo se ofrecen y se guardan talleres con la fecha de inicio y la fecha límite
  posteriores a hoy (`Taller.sePuedeEditar(hoy)`), incluso si el POST llega por
  fuera de la pantalla.
- El cupo no puede quedar por debajo de los inscriptos vigentes; un cupo igual
  es válido.
- La edición conserva las inscripciones y el estado de cierre: no reabre un
  taller cerrado.
- La escritura usa el bloqueo optimista de ADR-003 y el aspecto de ADR-008
  (`@TraducirConflicto`), con el mensaje
  «El taller cambió y la edición no se guardó.».
- La pantalla vive en `/talleres/editar` y suma «Editar un taller» a la barra
  lateral de ADR-004 con `activo = "editar"`.

La regla de fechas del proyecto sigue siendo **≤** (la fecha límite no posterior
a la de inicio). El «=» del enunciado se interpretó como error de tipeo, según lo
confirmado por el equipo.

## Archivos

### Documentación

| Archivo | Cambio |
|---|---|
| `docs/vision.md` | La visión y el rol del bedel incluyen editar un taller; se describe el alcance de la edición. |
| `docs/requirements.md` | FR-006 con historia en español (`Como bedel, quiero ... para que ...`). |
| `docs/use_cases.puml` | UC-006 «Editar un taller» y su asociación con el bedel. |
| `docs/use_cases/UC-006-editar-un-taller.md` | Especificación completa (`Status: Approved`): flujo principal, A1..A6, poscondiciones y BR-001..BR-005. |
| `docs/adr/ADR-012.md` | Decisión de reutilizar las reglas del alta, alcance de la edición, concurrencia y barra lateral. |
| `docs/adr/ADR-004.md` | Nota cruzada: la barra lateral suma «Editar un taller». |
| `README.md` | Funcionalidad, reglas centrales, extensión elegida y ADR-012. |

### Código de producción

| Archivo | Cambio |
|---|---|
| `modelo/Taller.java` | `validarDatos(...)` compartido, `sePuedeEditar(...)`, `editar(...)` y getters de fecha/fecha límite/cupo. |
| `servicio/EdicionTallerService.java` | Lista y búsqueda de talleres editables; edición transaccional con bloqueo optimista y `@TraducirConflicto`. |
| `controlador/EdicionTallerController.java` | Pantalla `/talleres/editar`: selección (GET) y confirmación (POST) con mensajes en español. |
| `controlador/Fechas.java` | Lectura de fechas, cupo y taller compartida con `TallerController`. |
| `controlador/TallerController.java` | Usa `Fechas` en lugar de sus métodos privados duplicados. |
| `dto/TallerEditable.java` | Datos actuales del taller para precargar el formulario. |
| `dto/FormularioEdicionTaller.java` | Estado del formulario de edición (lista, selección, datos, error, mensaje). |
| `jte/editar/formulario.jte` | Pantalla de selección y edición. |
| `jte/layout/marco.jte` | Entrada «Editar un taller» (`activo = "editar"`). |

### Pruebas

| Archivo | Cobertura |
|---|---|
| `modelo/TallerTest.java` | 5 pruebas unitarias nuevas: `sePuedeEditar`, datos, reglas del alta, cupo vs. vigentes y cierre conservado. |
| `controlador/UC006EditarUnTallerTest.java` | Flujo principal, A1, A2, A3, A4 y A6 con MockMvc; BR-005. |
| `controlador/UC006TallerCambiadoTest.java` | A5 en la pantalla, con la excepción de dominio del aspecto. |
| `servicio/UC006ConcurrenciaTest.java` | A5 real: 8 ediciones simultáneas, exactamente una termina bien. |
| `controlador/UC006EditarUnTallerIT.java` | Las pantallas con Playwright: flujo principal, A1, A2, A3, A4, A6 y BR-005. |
| `DatosPrueba.java` | Helper `tallerComenzado(...)` para A1/BR-003. |

## Verificación

```powershell
.\mvnw.cmd verify
```

Resultado final:

```text
[INFO] Tests run: 105, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 30, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Prueba manual de humo con el jar empaquetado en un puerto alternativo:

- `GET /talleres/editar` sin datos muestra «No hay talleres para editar.».
- El alta por `/talleres` deja el taller en la lista de edición.
- El formulario precarga nombre, fechas y cupo.
- La edición por POST muestra «Taller actualizado.» y los datos quedan
  persistidos.
- La barra lateral contiene el enlace `/talleres/editar`.

## Estado de este cambio

- Aplicado en el árbol de trabajo, **sin commit** (a pedido).
- **El remoto no fue tocado:** no se hizo `git add`, `git commit` ni
  `git push`.
- Para publicarlo falta un commit (por ejemplo,
  `feat: agrega la edición de un taller (UC-006)`) y el `push`.
