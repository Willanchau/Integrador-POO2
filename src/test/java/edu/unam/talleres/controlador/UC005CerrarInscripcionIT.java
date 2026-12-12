package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;

class UC005CerrarInscripcionIT extends BaseNavegadorIT {

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-001", "BR-002", "BR-003", "BR-004" })
    void cierraLaInscripcionDeUnTallerAntesDeLaFechaLimite() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        Taller otro = talleres.save(DatosPrueba.taller("Taller de Base de datos", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));

        // Steps 1 y 2: el bedel pide cerrar y el sistema muestra los talleres abiertos.
        irA("/inscripciones/cerrar");
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Cerrar la inscripción de un taller"))).isVisible();
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Java");
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Base de datos");

        // Steps 3 y 4: elige el taller y confirma el cierre.
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Cerrar inscripción")).click();

        // Step 6: el sistema confirma el cierre y el taller deja de ofrecerse.
        assertThat(pagina.getByText("Inscripción cerrada.")).isVisible();
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Base de datos");
        assertEquals(0, pagina.getByText("Taller de Java").count());
        assertFalse(talleres.findById(taller.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));
        assertTrue(talleres.findById(otro.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));

        // BR-003: el taller cerrado tampoco se ofrece para inscribir (UC-002 BR-005).
        irA("/inscripciones/nueva");
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Base de datos");
        assertEquals(0, pagina.getByText("Taller de Java").count());

        // BR-004: el cierre no cancela las inscripciones vigentes del taller.
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A1: No hay talleres con la inscripción abierta")
    void avisaCuandoNoHayTalleresConLaInscripcionAbierta() {
        talleres.save(DatosPrueba.tallerConInscripcionCerrada("Taller cerrado", 3));
        talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));

        irA("/inscripciones/cerrar");

        assertThat(pagina.getByText("No hay talleres con la inscripción abierta.")).isVisible();
        assertEquals(0, pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Cerrar inscripción")).count());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A2: El taller ya no acepta inscripciones", businessRules = { "BR-002" })
    void avisaSiElTallerSeCerroAntesDeConfirmar() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        irA("/inscripciones/cerrar");

        // Otro cierre ocurre después de que la pantalla mostró el taller abierto.
        Taller actualizado = talleres.findById(taller.getId()).orElseThrow();
        actualizado.cerrarInscripcion(DatosPrueba.HOY);
        talleres.save(actualizado);

        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Cerrar inscripción")).click();

        assertThat(pagina.getByText("La inscripción al taller ya está cerrada.")).isVisible();
        assertFalse(talleres.findById(taller.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));
        assertEquals(1, talleres.count());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A4: El bedel abandona el cierre")
    void abandonaElCierreSinModificarDatos() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        irA("/inscripciones/cerrar");

        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Java");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscripción a talleres"))).isVisible();
        assertTrue(talleres.findById(taller.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));
        assertEquals(1, talleres.count());
    }
}
