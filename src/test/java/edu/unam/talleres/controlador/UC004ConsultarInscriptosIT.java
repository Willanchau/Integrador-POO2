package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;

class UC004ConsultarInscriptosIT extends BaseNavegadorIT {

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-001", "BR-002" })
    void consultaLosInscriptosVigentesDeUnTaller() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Pedro", "33333333"));
        irA("/talleres");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Consultar")).click();

        assertThat(pagina.getByText("Inscriptos de Taller de Java")).isVisible();
        assertThat(pagina.getByText("Ana")).isVisible();
        assertThat(pagina.getByText("11111111")).isVisible();
        assertThat(pagina.getByText("Luis")).isVisible();
        assertThat(pagina.getByText("22222222")).isVisible();
        assertEquals(0, pagina.getByText("Pedro").count());
        assertEquals(0, pagina.getByText("33333333").count());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes")
    void avisaCuandoElTallerNoTieneInscriptosVigentes() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        irA("/talleres");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Consultar")).click();

        assertThat(pagina.getByText("El taller no tiene inscriptos vigentes.")).isVisible();
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta")
    void abandonaLaConsultaSinModificarDatos() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        irA("/talleres");

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Consultar inscriptos"))).isVisible();

        irA("/");

        assertEquals(1, inscripciones.count());
    }
}
