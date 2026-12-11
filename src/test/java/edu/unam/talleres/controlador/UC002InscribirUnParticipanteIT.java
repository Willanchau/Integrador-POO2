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

class UC002InscribirUnParticipanteIT extends BaseNavegadorIT {

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-001", "BR-004" })
    void inscribeUnParticipanteDesdeLaPantalla() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        irA("/inscripciones/nueva");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByLabel("Nombre").fill("Ana");
        pagina.getByLabel("Documento").fill("12345678");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.getByText("Participante inscripto.")).isVisible();
        assertTrue(pagina.url().contains("/inscripciones/nueva"));
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(Inscripcion.VIGENTE).size());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void muestraElErrorDeDocumentoVacio() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        irA("/inscripciones/nueva");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByLabel("Nombre").fill("Ana");
        pagina.getByLabel("Documento").fill("");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.getByText("El documento es obligatorio.")).isVisible();
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = { "BR-002" })
    void avisaCuandoElTallerNoTieneLugar() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 1));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        irA("/inscripciones/nueva");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByLabel("Nombre").fill("Luis");
        pagina.getByLabel("Documento").fill("22222222");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.getByText("El taller ya no tiene lugar.")).isVisible();
        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = { "BR-003" })
    void avisaCuandoLaPersonaYaEstaInscripta() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));
        irA("/inscripciones/nueva");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByLabel("Nombre").fill("Ana");
        pagina.getByLabel("Documento").fill("12345678");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.getByText("La persona ya está inscripta en el taller.")).isVisible();
        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: El bedel abandona la inscripción")
    void abandonaLaInscripcionSinPersistirNada() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        irA("/inscripciones/nueva");

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscribir un participante"))).isVisible();
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());

        irA("/");

        assertEquals(0, inscripciones.count());
    }
}
