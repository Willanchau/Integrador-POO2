package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;

class UC002InscribirUnParticipanteIT extends BaseNavegadorIT {

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-001", "BR-004" })
    void inscribeUnParticipanteDesdeLaPantalla() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 2));

        // Step 1: el bedel solicita inscribir un participante.
        irA("/inscripciones/nueva");

        // Step 2: el sistema muestra el formulario con los talleres que tienen la inscripción abierta.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscribir un participante"))).isVisible();
        assertThat(pagina.getByLabel("Taller")).isVisible();
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Java");
        assertThat(pagina.getByLabel("Taller")).not().containsText("Taller vencido");
        assertThat(pagina.getByLabel("Nombre")).isVisible();
        assertThat(pagina.getByLabel("Documento")).isVisible();

        // Step 3: el bedel elige el taller e ingresa el nombre y el documento.
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByLabel("Nombre").fill("Ana");
        pagina.getByLabel("Documento").fill("12345678");

        // Step 4: el bedel confirma la inscripción.
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        // Steps 5, 6 y 7: el sistema valida, crea la inscripción vigente y confirma.
        assertThat(pagina.getByText("Participante inscripto.")).isVisible();
        assertTrue(pagina.url().contains("/inscripciones/nueva"));
        assertThat(pagina.getByLabel("Nombre")).hasValue("");

        List<Inscripcion> vigentes = inscripciones.findByTallerAndEstadoOrderByIdAsc(taller, EstadoInscripcion.VIGENTE);
        assertEquals(1, vigentes.size());
        assertEquals("Ana", vigentes.get(0).getNombre());
        assertEquals("12345678", vigentes.get(0).getDocumento());
        // El taller sigue abierto y le queda un lugar menos.
        assertTrue(talleres.findById(taller.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void muestraElErrorDeDocumentoVacioSinPerderLosDatos() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        irA("/inscripciones/nueva");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByLabel("Nombre").fill("Ana");
        pagina.getByLabel("Documento").fill("");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.getByText("El documento es obligatorio.")).isVisible();
        assertThat(pagina.getByLabel("Taller")).hasValue(taller.getId().toString());
        assertThat(pagina.getByLabel("Nombre")).hasValue("Ana");
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void muestraElErrorDeNombreVacioSinPerderLosDatos() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        irA("/inscripciones/nueva");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByLabel("Nombre").fill("");
        pagina.getByLabel("Documento").fill("12345678");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.getByText("El nombre es obligatorio.")).isVisible();
        assertThat(pagina.getByLabel("Taller")).hasValue(taller.getId().toString());
        assertThat(pagina.getByLabel("Documento")).hasValue("12345678");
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
        // A2: el mensaje no pierde los datos ingresados.
        assertThat(pagina.getByLabel("Taller")).hasValue(taller.getId().toString());
        assertThat(pagina.getByLabel("Nombre")).hasValue("Luis");
        assertThat(pagina.getByLabel("Documento")).hasValue("22222222");
        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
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
        // A3: el mensaje no pierde los datos ingresados.
        assertThat(pagina.getByLabel("Taller")).hasValue(taller.getId().toString());
        assertThat(pagina.getByLabel("Nombre")).hasValue("Ana");
        assertThat(pagina.getByLabel("Documento")).hasValue("12345678");
        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: El bedel abandona la inscripción")
    void abandonaLaInscripcionSinPersistirNada() {
        talleres.save(DatosPrueba.taller("Taller de Java", 2));
        irA("/inscripciones/nueva");

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscribir un participante"))).isVisible();
        pagina.getByLabel("Nombre").fill("Ana");
        pagina.getByLabel("Documento").fill("12345678");

        // A5: el bedel abandona la inscripción.
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscripción a talleres"))).isVisible();
        assertEquals(0, inscripciones.count());

        // A5: los datos ingresados se descartan.
        irA("/inscripciones/nueva");
        assertThat(pagina.getByLabel("Nombre")).hasValue("");
        assertThat(pagina.getByLabel("Documento")).hasValue("");
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: No hay talleres con la inscripción abierta",
            businessRules = { "BR-005" })
    void avisaCuandoNingunTallerTieneLaInscripcionAbierta() {
        talleres.save(DatosPrueba.tallerCerrado("Taller cerrado", 2));
        irA("/inscripciones/nueva");

        assertThat(pagina.getByText("No hay talleres con la inscripción abierta.")).isVisible();
        assertThat(pagina.getByRole(AriaRole.OPTION)).hasCount(0);
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A7: La inscripción al taller está cerrada", businessRules = { "BR-005" })
    void avisaCuandoLaInscripcionSeCierraAntesDeConfirmar() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Taller otro = talleres.save(DatosPrueba.taller("Taller de Base de Datos", 2));
        irA("/inscripciones/nueva");

        // Step 3: la pantalla ofreció el taller abierto y el bedel ingresó los datos.
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByLabel("Nombre").fill("Ana");
        pagina.getByLabel("Documento").fill("12345678");

        // El bedel cierra la inscripción (UC-005) después de que se mostró el formulario.
        Taller actualizado = talleres.findById(taller.getId()).orElseThrow();
        actualizado.cerrarInscripcion(DatosPrueba.HOY);
        talleres.save(actualizado);

        // Step 4: el bedel confirma; step 6 detecta que la inscripción ya está cerrada.
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.getByText("La inscripción al taller está cerrada.")).isVisible();
        // A7: el mensaje no pierde el nombre ni el documento ingresados, y el taller
        // que se cerró deja de ofrecerse (BR-005).
        assertThat(pagina.getByLabel("Nombre")).hasValue("Ana");
        assertThat(pagina.getByLabel("Documento")).hasValue("12345678");
        assertThat(pagina.getByLabel("Taller")).not().containsText("Taller de Java");
        assertThat(pagina.getByLabel("Taller")).containsText(otro.getNombre());
        assertEquals(0, inscripciones.count());
        assertFalse(talleres.findById(taller.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));
    }
}
