package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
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
        Taller otro = talleres.save(DatosPrueba.taller("Taller de Base de datos", 3));
        inscripciones.save(DatosPrueba.inscripcion(otro, "Marta", "44444444"));

        // Step 1: el bedel solicita consultar los inscriptos.
        irA("/talleres");

        // Step 2: el sistema muestra los talleres.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Consultar inscriptos"))).isVisible();
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Java");
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Base de datos");

        // Step 3: el bedel elige el taller y pide la consulta.
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Consultar")).click();

        // Step 4: el sistema muestra los inscriptos vigentes del taller elegido.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscriptos de Taller de Java"))).isVisible();
        assertThat(pagina.getByLabel("Taller")).hasValue(taller.getId().toString());

        // BR-002: de cada inscripto se muestran el nombre y el documento.
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("Nombre"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("Documento"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("Ana"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("11111111"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("Luis"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("22222222"))).isVisible();

        // BR-001: la inscripción cancelada no aparece en la consulta.
        assertEquals(3, pagina.getByRole(AriaRole.ROW).count());
        assertEquals(0, pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("Pedro")).count());
        assertEquals(0, pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("33333333")).count());

        // Step 3: el taller que no se eligió no aporta inscriptos a la consulta.
        assertEquals(0, pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("Marta")).count());
        assertEquals(0, pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions()
                .setName("44444444")).count());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = { "BR-001" })
    void avisaCuandoElTallerNoTieneInscriptosVigentes() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Pedro", "33333333"));
        irA("/talleres");

        // Step 3: el bedel elige el taller que no tiene inscripciones vigentes.
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Consultar")).click();

        // A1: el sistema avisa en español que no hay inscriptos vigentes.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscriptos de Taller de Java"))).isVisible();
        assertThat(pagina.getByText("El taller no tiene inscriptos vigentes.")).isVisible();
        assertEquals(0, pagina.getByRole(AriaRole.TABLE).count());
        assertEquals(0, pagina.getByText("Pedro").count());

        // La consulta no modifica datos: la inscripción cancelada sigue cancelada.
        assertEquals(1, inscripciones.count());
        assertEquals(0, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta")
    void abandonaLaConsultaSinModificarDatos() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        irA("/talleres");

        // Step 2: el sistema muestra los talleres y el bedel todavía no consultó ninguno.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Consultar inscriptos"))).isVisible();
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Java");
        assertEquals(0, pagina.getByRole(AriaRole.TABLE).count());

        // A2: el bedel abandona la consulta sin elegir un taller.
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscripción a talleres"))).isVisible();

        // A2: el sistema descarta la consulta y no se crea, modifica ni elimina ningún dato.
        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
        assertEquals(1, talleres.count());
    }
}
