package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Prueba de navegador de UC-006. A5 no se recorre acá: el conflicto de
 * concurrencia no se puede provocar desde una sola pantalla, porque la lectura y
 * la escritura ocurren en la misma petición. Ese flujo queda en
 * {@code UC006TallerCambiadoTest} y en {@code UC006ConcurrenciaTest}.
 */
class UC006EditarUnTallerIT extends BaseNavegadorIT {

    private static final String MENSAJE_CUPO_MENOR_QUE_VIGENTES =
            "El cupo no puede ser menor que la cantidad de inscriptos vigentes.";

    private static final String MENSAJE_TALLER_INVALIDO = "El taller elegido no es válido.";

    private static final String NOMBRE_CORREGIDO = "Taller de Java Avanzado";

    @Autowired
    private JdbcTemplate jdbc;

    /** Elige el taller en la pantalla y abre el formulario con sus datos actuales. */
    private void elegirTaller(Taller taller) {
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Elegir taller")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Datos del taller"))).isVisible();
    }

    private void guardarCambios() {
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Guardar cambios")).click();
    }

    private void assertSinCambios(Taller original) {
        Taller guardado = talleres.findById(original.getId()).orElseThrow();
        assertEquals(original.getNombre(), guardado.getNombre());
        assertEquals(original.getFecha(), guardado.getFecha());
        assertEquals(original.getFechaLimite(), guardado.getFechaLimite());
        assertEquals(original.getCupo(), guardado.getCupo());
    }

    /** Taller cuya fecha de inicio ya pasó: no se puede editar (BR-003). */
    private Taller tallerComenzado(String nombre) {
        return new Taller(nombre, DatosPrueba.HOY.minusDays(1), DatosPrueba.HOY.minusDays(5), 3,
                DatosPrueba.HOY.minusDays(30));
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-001", "BR-002", "BR-003", "BR-004", "BR-005" })
    void editaUnTallerDesdeLaPantalla() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        Taller otro = talleres.save(DatosPrueba.taller("Taller de Base de Datos", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        LocalDate nuevaFecha = DatosPrueba.HOY.plusDays(45);
        LocalDate nuevaFechaLimite = DatosPrueba.HOY.plusDays(25);

        // Steps 1 y 2: el bedel pide editar y el sistema muestra los talleres editables.
        irA("/talleres/editar");
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Editar un taller"))).isVisible();
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Java");
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Base de Datos");
        assertEquals(0, pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Datos del taller")).count());

        // Steps 3 y 4: elige el taller y ve el nombre, las fechas y el cupo actuales.
        elegirTaller(taller);
        assertThat(pagina.getByLabel("Nombre")).hasValue("Taller de Java");
        assertThat(pagina.getByLabel("Fecha de inicio")).hasValue(DatosPrueba.fechaInicio());
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).hasValue(DatosPrueba.fechaLimite());
        assertThat(pagina.getByLabel("Cupo")).hasValue("3");

        // Steps 5 a 7: corrige los cuatro datos y confirma la edición.
        pagina.getByLabel("Nombre").fill(NOMBRE_CORREGIDO);
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fecha(nuevaFecha));
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fecha(nuevaFechaLimite));
        pagina.getByLabel("Cupo").fill("5");
        guardarCambios();

        // Step 8: el sistema guarda los cambios y confirma que la edición se realizó.
        assertThat(pagina.getByText("Taller editado.")).isVisible();
        assertTrue(pagina.url().contains("/talleres/editar"));
        assertThat(pagina.getByLabel("Taller")).containsText(NOMBRE_CORREGIDO);

        // Postcondiciones: el taller conserva su identidad y queda con los datos corregidos.
        assertEquals(2, talleres.count());
        assertEquals(NOMBRE_CORREGIDO, jdbc.queryForObject("select nombre from taller where id = ?", String.class,
                taller.getId()));
        assertEquals(nuevaFecha, jdbc.queryForObject("select fecha from taller where id = ?", LocalDate.class,
                taller.getId()));
        assertEquals(nuevaFechaLimite, jdbc.queryForObject("select fecha_limite from taller where id = ?",
                LocalDate.class, taller.getId()));
        assertEquals(5, jdbc.queryForObject("select cupo from taller where id = ?", Integer.class,
                taller.getId()));

        // BR-005: la edición conserva las inscripciones y el estado de la inscripción.
        assertEquals(2, inscripciones.count());
        assertEquals(2, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
        assertFalse(jdbc.queryForObject("select inscripcion_cerrada from taller where id = ?", Boolean.class,
                taller.getId()));

        // Postcondiciones: ningún otro taller se modifica.
        assertSinCambios(otro);
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-003" })
    void soloOfreceLosTalleresQueSiguenSiendoEditables() {
        talleres.save(DatosPrueba.taller("Taller de Java", 3));
        Taller vencido = talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));
        Taller comenzado = talleres.save(tallerComenzado("Taller comenzado"));

        // Step 2: la lista solo muestra los talleres que todavía admiten la edición.
        irA("/talleres/editar");
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Java");
        assertThat(pagina.getByLabel("Taller")).not().containsText("Taller vencido");
        assertThat(pagina.getByLabel("Taller")).not().containsText("Taller comenzado");

        // BR-003: un taller que ya no admite la edición no abre el formulario.
        for (Taller taller : List.of(vencido, comenzado)) {
            irA("/talleres/editar?tallerId=" + taller.getId());
            assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                    .setName("Editar un taller"))).isVisible();
            assertEquals(0, pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                    .setName("Datos del taller")).count());
        }
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A1: No hay talleres para editar", businessRules = { "BR-003" })
    void avisaCuandoNoHayTalleresParaEditar() {
        talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));
        talleres.save(tallerComenzado("Taller comenzado"));

        irA("/talleres/editar");

        assertThat(pagina.getByText("No hay talleres para editar.")).isVisible();
        assertEquals(0, pagina.getByLabel("Taller").count());
        assertEquals(0, pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void muestraElErrorSinPerderLosDatos() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        LocalDate nuevaFecha = DatosPrueba.HOY.plusDays(45);
        LocalDate nuevaFechaLimite = DatosPrueba.HOY.plusDays(25);

        irA("/talleres/editar");
        elegirTaller(taller);

        // Step 5: el bedel deja el nombre vacío y corrige el resto de los datos.
        pagina.getByLabel("Nombre").fill("");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fecha(nuevaFecha));
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fecha(nuevaFechaLimite));
        pagina.getByLabel("Cupo").fill("10");
        guardarCambios();

        // A2: el sistema informa el dato faltante sin perder los datos ingresados.
        assertThat(pagina.getByText("El nombre es obligatorio.")).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("");
        assertThat(pagina.getByLabel("Fecha de inicio")).hasValue(DatosPrueba.fecha(nuevaFecha));
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).hasValue(DatosPrueba.fecha(nuevaFechaLimite));
        assertThat(pagina.getByLabel("Cupo")).hasValue("10");

        // Failure postcondition: el taller conserva los datos que tenía antes de la edición.
        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A3: El cupo queda por debajo de los inscriptos vigentes",
            businessRules = { "BR-004" })
    void avisaCuandoElCupoQuedaPorDebajoDeLosInscriptosVigentes() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Pedro", "33333333"));

        irA("/talleres/editar");
        elegirTaller(taller);

        pagina.getByLabel("Nombre").fill(NOMBRE_CORREGIDO);
        pagina.getByLabel("Cupo").fill("1");
        guardarCambios();

        // A3: el sistema avisa y conserva los datos ingresados.
        assertThat(pagina.getByText(MENSAJE_CUPO_MENOR_QUE_VIGENTES)).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue(NOMBRE_CORREGIDO);
        assertThat(pagina.getByLabel("Cupo")).hasValue("1");

        // Las inscripciones y el cupo no cambian.
        assertSinCambios(taller);
        assertEquals(3, inscripciones.count());
        assertEquals(2, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A4: El taller dejó de ser editable", businessRules = { "BR-003" })
    void avisaCuandoElTallerDejoDeSerEditable() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        talleres.save(DatosPrueba.taller("Taller de Base de Datos", 3));

        irA("/talleres/editar");
        elegirTaller(taller);

        // La fecha límite del taller vence después de que la pantalla mostró sus datos.
        LocalDate fechaLimiteVencida = DatosPrueba.HOY.minusDays(1);
        jdbc.update("update taller set fecha_limite = ? where id = ?", fechaLimiteVencida, taller.getId());

        pagina.getByLabel("Nombre").fill(NOMBRE_CORREGIDO);
        pagina.getByLabel("Cupo").fill("4");
        guardarCambios();

        // A4: la edición no se guarda y se vuelve a la selección del taller.
        assertThat(pagina.getByText(MENSAJE_TALLER_INVALIDO)).isVisible();
        assertEquals(0, pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Datos del taller")).count());
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Base de Datos");
        assertThat(pagina.getByLabel("Taller")).not().containsText("Taller de Java");

        // Failure postcondition: la edición no guarda ninguno de los datos ingresados.
        Taller guardado = talleres.findById(taller.getId()).orElseThrow();
        assertEquals("Taller de Java", guardado.getNombre());
        assertEquals(DatosPrueba.FECHA_INICIO, guardado.getFecha());
        assertEquals(3, guardado.getCupo());
        assertEquals(fechaLimiteVencida, guardado.getFechaLimite());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A6: El bedel abandona la edición")
    void abandonaLaEdicionYSeDescartanLosCambios() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 37));

        irA("/talleres/editar");
        elegirTaller(taller);

        // Step 5: el bedel ingresa cambios y después abandona la edición.
        pagina.getByLabel("Nombre").fill("Taller abandonado");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fecha(DatosPrueba.HOY.plusDays(45)));
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fecha(DatosPrueba.HOY.plusDays(25)));
        pagina.getByLabel("Cupo").fill("10");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions()
                .setName("Descartar cambios")).click();

        // A6: el sistema descarta los cambios ingresados y no guarda nada.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Editar un taller"))).isVisible();
        assertEquals(0, pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Datos del taller")).count());
        assertEquals(0, pagina.getByText("Taller abandonado").count());
        assertEquals(1, talleres.count());
        assertSinCambios(taller);

        // Al volver a elegir el taller, el formulario muestra los datos originales.
        elegirTaller(taller);
        assertThat(pagina.getByLabel("Nombre")).hasValue("Taller de Java");
        assertThat(pagina.getByLabel("Cupo")).hasValue("37");
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-005" })
    void editaUnTallerConLaInscripcionCerradaSinReabrirla() {
        Taller cerrado = talleres.save(DatosPrueba.tallerConInscripcionCerrada("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(cerrado, "Ana", "11111111"));

        irA("/talleres/editar");
        elegirTaller(cerrado);

        pagina.getByLabel("Nombre").fill(NOMBRE_CORREGIDO);
        pagina.getByLabel("Cupo").fill("3");
        guardarCambios();

        assertThat(pagina.getByText("Taller editado.")).isVisible();

        // BR-005: la edición no reabre la inscripción cerrada ni toca las inscripciones.
        Taller guardado = talleres.findById(cerrado.getId()).orElseThrow();
        assertEquals(NOMBRE_CORREGIDO, guardado.getNombre());
        assertEquals(3, guardado.getCupo());
        assertFalse(guardado.inscripcionAbierta(DatosPrueba.HOY));
        assertTrue(jdbc.queryForObject("select inscripcion_cerrada from taller where id = ?", Boolean.class,
                cerrado.getId()));
        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(cerrado, EstadoInscripcion.VIGENTE));
    }
}
