package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import org.junit.jupiter.api.Test;

class UC001DarDeAltaUnTallerIT extends BaseNavegadorIT {

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-001", "BR-002", "BR-003" })
    void daDeAltaUnTallerDesdeLaPantalla() {
        irA("/talleres/nuevo");

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Dar de alta un taller"))).isVisible();
        assertThat(pagina.getByLabel("Nombre")).isVisible();
        assertThat(pagina.getByLabel("Fecha de inicio")).isVisible();
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).isVisible();
        assertThat(pagina.getByLabel("Cupo")).isVisible();

        pagina.getByLabel("Nombre").fill("Taller de Java");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fechaInicio());
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fechaLimite());
        pagina.getByLabel("Cupo").fill("10");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta")).click();

        assertThat(pagina.getByText("Taller dado de alta.")).isVisible();
        assertTrue(pagina.url().contains("/talleres/nuevo"));
        assertThat(pagina.getByLabel("Nombre")).hasValue("");
        assertEquals(1, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void muestraElErrorSinPerderLosDatos() {
        irA("/talleres/nuevo");

        pagina.getByLabel("Nombre").fill("");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fechaInicio());
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fechaLimite());
        pagina.getByLabel("Cupo").fill("10");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta")).click();

        assertThat(pagina.getByText("El nombre es obligatorio.")).isVisible();
        assertThat(pagina.getByLabel("Fecha de inicio")).hasValue(DatosPrueba.fechaInicio());
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).hasValue(DatosPrueba.fechaLimite());
        assertThat(pagina.getByLabel("Cupo")).hasValue("10");
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-005" })
    void muestraElErrorDeFechaLimiteInvalida() {
        irA("/talleres/nuevo");

        pagina.getByLabel("Nombre").fill("Taller de Java");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fechaInicio());
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.hoy());
        pagina.getByLabel("Cupo").fill("10");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta")).click();

        assertThat(pagina.getByText(
                "La fecha límite de inscripción debe ser posterior a la fecha actual y no posterior a la fecha de inicio."))
                .isVisible();
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void muestraElErrorDeCupoInvalido() {
        irA("/talleres/nuevo");

        pagina.getByLabel("Nombre").fill("Taller de Java");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fechaInicio());
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fechaLimite());
        pagina.getByLabel("Cupo").fill("101");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta")).click();

        assertThat(pagina.getByText(
                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")).isVisible();
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta")
    void abandonaElAltaSinPersistirNada() {
        irA("/talleres/nuevo");
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Dar de alta un taller"))).isVisible();

        pagina.getByLabel("Nombre").fill("Taller de Java");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fechaInicio());
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fechaLimite());
        pagina.getByLabel("Cupo").fill("10");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscripción a talleres"))).isVisible();
        assertEquals(0, talleres.count());
    }
}
