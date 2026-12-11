package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;

class UC003CancelarUnaInscripcionIT extends BaseNavegadorIT {

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-001", "BR-002", "BR-003" })
    void cancelaUnaInscripcionDesdeLaPantalla() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));
        irA("/inscripciones/cancelar");

        pagina.getByLabel("Inscripción").selectOption(inscripcion.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();

        assertThat(pagina.getByText("Inscripción cancelada.")).isVisible();
        assertTrue(pagina.url().contains("/inscripciones/cancelar"));
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(Inscripcion.CANCELADA).size());
        assertEquals(0, inscripciones.findByEstadoOrderByIdAsc(Inscripcion.VIGENTE).size());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = { "BR-001" })
    void avisaCuandoLaInscripcionYaNoEstaVigente() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));
        irA("/inscripciones/cancelar");
        pagina.getByLabel("Inscripción").selectOption(inscripcion.getId().toString());

        // Otra operación canceló la inscripción después de que se mostró el formulario.
        Inscripcion actual = inscripciones.findById(inscripcion.getId()).orElseThrow();
        actual.cancelar();
        inscripciones.save(actual);

        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();

        assertThat(pagina.getByText("La inscripción ya no está vigente.")).isVisible();
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(Inscripcion.CANCELADA).size());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación")
    void abandonaLaCancelacionSinCambiarElEstado() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));
        irA("/inscripciones/cancelar");

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Cancelar una inscripción"))).isVisible();

        irA("/");

        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(Inscripcion.VIGENTE).size());
    }
}
