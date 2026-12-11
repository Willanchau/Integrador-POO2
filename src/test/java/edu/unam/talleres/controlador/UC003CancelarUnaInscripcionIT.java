package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;

class UC003CancelarUnaInscripcionIT extends BaseNavegadorIT {

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-001", "BR-002", "BR-003" })
    void cancelaUnaInscripcionDesdeLaPantalla() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));

        // Step 1: el bedel solicita cancelar una inscripción.
        irA("/inscripciones/cancelar");

        // Step 2: el sistema muestra las inscripciones vigentes con su taller, nombre y documento.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Cancelar una inscripción"))).isVisible();
        assertThat(pagina.getByLabel("Inscripción")).containsText("Taller de Java - Ana - 12345678");

        // Step 3: el bedel elige la inscripción y confirma la cancelación.
        pagina.getByLabel("Inscripción").selectOption(inscripcion.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();

        // Step 4: la inscripción queda cancelada y el sistema muestra la confirmación.
        assertThat(pagina.getByText("Inscripción cancelada.")).isVisible();
        assertTrue(pagina.url().contains("/inscripciones/cancelar"));
        assertThat(pagina.getByText("No hay inscripciones vigentes.")).isVisible();

        // BR-002: se conserva como constancia; BR-003: el lugar vuelve al cupo.
        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
        assertEquals(0, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = { "BR-001" })
    void avisaCuandoLaInscripcionYaNoEstaVigente() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));
        irA("/inscripciones/cancelar");

        // Step 3: el formulario mostró la inscripción y el bedel la elige.
        pagina.getByLabel("Inscripción").selectOption(inscripcion.getId().toString());

        // Otra operación cancela la inscripción después de que se mostró el formulario.
        Inscripcion actual = inscripciones.findById(inscripcion.getId()).orElseThrow();
        actual.cancelar();
        inscripciones.save(actual);

        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();

        // A1: el sistema avisa que ya no está vigente sin cambiarla de nuevo.
        assertThat(pagina.getByText("La inscripción ya no está vigente.")).isVisible();
        assertTrue(pagina.url().contains("/inscripciones/cancelar"));
        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
        assertEquals(0, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación")
    void abandonaLaCancelacionSinCambiarElEstado() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));
        irA("/inscripciones/cancelar");

        // Step 2: el sistema muestra la inscripción vigente y el bedel la elige.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Cancelar una inscripción"))).isVisible();
        pagina.getByLabel("Inscripción").selectOption(inscripcion.getId().toString());

        // A2: el bedel abandona sin confirmar.
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscripción a talleres"))).isVisible();
        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size());
        assertEquals(0, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
    }
}
