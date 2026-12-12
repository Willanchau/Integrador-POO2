package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class UC001DarDeAltaUnTallerIT extends BaseNavegadorIT {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-001", "BR-002", "BR-003" })
    void daDeAltaUnTallerDesdeLaPantalla() {
        // Steps 1 y 2: el bedel pide dar de alta y el sistema muestra el formulario.
        irA("/talleres/nuevo");

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Dar de alta un taller"))).isVisible();
        assertThat(pagina.getByLabel("Nombre")).isVisible();
        assertThat(pagina.getByLabel("Fecha de inicio")).isVisible();
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).isVisible();
        assertThat(pagina.getByLabel("Cupo")).isVisible();

        // Steps 3 y 4: el bedel ingresa los datos y confirma el alta.
        pagina.getByLabel("Nombre").fill("Taller de Java");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fechaInicio());
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fechaLimite());
        pagina.getByLabel("Cupo").fill("10");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta")).click();

        // Steps 5 y 6: el sistema valida, da de alta el taller y confirma.
        assertThat(pagina.getByText("Taller dado de alta.")).isVisible();
        assertTrue(pagina.url().contains("/talleres/nuevo"));
        assertThat(pagina.getByLabel("Nombre")).hasValue("");
        assertEquals(1, talleres.count());

        // Postcondición de éxito: el taller queda con sus datos y nace abierto (BR-003).
        assertEquals("Taller de Java", jdbc.queryForObject("select nombre from taller", String.class));
        assertEquals(DatosPrueba.FECHA_INICIO,
                jdbc.queryForObject("select fecha from taller", LocalDate.class));
        assertEquals(DatosPrueba.FECHA_LIMITE,
                jdbc.queryForObject("select fecha_limite from taller", LocalDate.class));
        assertEquals(10, jdbc.queryForObject("select cupo from taller", Integer.class));
        assertTrue(talleres.findAll().get(0).inscripcionAbierta(DatosPrueba.HOY));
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

        // A2: al volver al alta, los datos ingresados se descartaron.
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByLabel("Nombre")).hasValue("");
        assertThat(pagina.getByLabel("Fecha de inicio")).hasValue("");
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).hasValue("");
        assertThat(pagina.getByLabel("Cupo")).hasValue("");
        assertEquals(0, talleres.count());
    }
}
