package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDate;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.BaseNavegadorIT;
import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;

class UC006EditarUnTallerIT extends BaseNavegadorIT {

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-001", "BR-002" })
    void editaElNombreLasFechasYElCupoDeUnTaller() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        LocalDate nuevaFecha = DatosPrueba.FECHA_INICIO.plusDays(1);
        LocalDate nuevaLimite = DatosPrueba.FECHA_LIMITE.plusDays(1);

        // Steps 1 a 3: el bedel pide editar y el sistema muestra los talleres editables.
        irA("/talleres/editar");
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Editar un taller"))).isVisible();
        assertThat(pagina.getByLabel("Taller")).containsText("Taller de Java");

        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).click();

        // Step 4: el sistema muestra los datos actuales del taller elegido.
        assertEquals("Taller de Java", pagina.getByLabel("Nombre").inputValue());
        assertEquals(DatosPrueba.fechaInicio(), pagina.getByLabel("Fecha de inicio").inputValue());
        assertEquals(DatosPrueba.fechaLimite(),
                pagina.getByLabel("Fecha límite de inscripción").inputValue());
        assertEquals("3", pagina.getByLabel("Cupo").inputValue());

        // Steps 5 a 7: corrige los datos y confirma la edición.
        pagina.getByLabel("Nombre").fill("Taller de Java avanzado");
        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.fecha(nuevaFecha));
        pagina.getByLabel("Fecha límite de inscripción").fill(DatosPrueba.fecha(nuevaLimite));
        pagina.getByLabel("Cupo").fill("5");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Guardar cambios")).click();

        assertThat(pagina.getByText("Taller actualizado.")).isVisible();
        assertEquals("Taller de Java avanzado", pagina.getByLabel("Nombre").inputValue());
        assertEquals("5", pagina.getByLabel("Cupo").inputValue());

        Taller guardado = talleres.findById(taller.getId()).orElseThrow();
        assertEquals("Taller de Java avanzado", guardado.getNombre());
        assertEquals(nuevaFecha, guardado.getFecha());
        assertEquals(nuevaLimite, guardado.getFechaLimite());
        assertEquals(5, guardado.getCupo());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A1: No hay talleres para editar", businessRules = { "BR-003" })
    void avisaCuandoNoHayTalleresParaEditar() {
        talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));
        talleres.save(DatosPrueba.tallerComenzado("Taller comenzado", 3));

        irA("/talleres/editar");

        assertThat(pagina.getByText("No hay talleres para editar.")).isVisible();
        assertEquals(0, pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaLosDatosInvalidosSinPerderLosIngresados() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        irA("/talleres/editar");
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).click();

        pagina.getByLabel("Fecha de inicio").fill(DatosPrueba.hoy());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Guardar cambios")).click();

        assertThat(pagina.getByText("La fecha de inicio debe ser posterior a la fecha actual."))
                .isVisible();
        assertEquals("Taller de Java", pagina.getByLabel("Nombre").inputValue());
        assertEquals(DatosPrueba.hoy(), pagina.getByLabel("Fecha de inicio").inputValue());
        assertEquals(3, talleres.findById(taller.getId()).orElseThrow().getCupo());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElNombreFaltanteSinPerderLosDatos() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        irA("/talleres/editar");
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).click();

        pagina.getByLabel("Nombre").fill("");
        pagina.getByLabel("Cupo").fill("7");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Guardar cambios")).click();

        assertThat(pagina.getByText("El nombre es obligatorio.")).isVisible();
        assertEquals("", pagina.getByLabel("Nombre").inputValue());
        assertEquals("7", pagina.getByLabel("Cupo").inputValue());
        assertEquals(DatosPrueba.fechaInicio(), pagina.getByLabel("Fecha de inicio").inputValue());
        Taller guardado = talleres.findById(taller.getId()).orElseThrow();
        assertEquals("Taller de Java", guardado.getNombre());
        assertEquals(3, guardado.getCupo());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A3: El cupo queda por debajo de los inscriptos vigentes",
            businessRules = { "BR-004" })
    void rechazaElCupoMenorQueLosInscriptosVigentesYAceptaElIgual() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 5));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Pedro", "33333333"));

        irA("/talleres/editar");
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).click();

        pagina.getByLabel("Cupo").fill("2");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Guardar cambios")).click();

        assertThat(pagina.getByText("El cupo no puede ser menor que la cantidad de inscriptos vigentes."))
                .isVisible();
        assertEquals(5, talleres.findById(taller.getId()).orElseThrow().getCupo());

        // BR-004: un cupo igual a la cantidad de inscriptos vigentes es válido.
        pagina.getByLabel("Cupo").fill("3");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Guardar cambios")).click();

        assertThat(pagina.getByText("Taller actualizado.")).isVisible();
        assertEquals(3, talleres.findById(taller.getId()).orElseThrow().getCupo());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A4: El taller elegido ya no está disponible")
    void avisaSiElTallerSeEliminoAntesDeConfirmar() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        irA("/talleres/editar");
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).click();

        talleres.deleteAll();
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Guardar cambios")).click();

        assertThat(pagina.getByText("El taller elegido no es válido.")).isVisible();
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A6: El bedel abandona la edición")
    void abandonaLaEdicionSinModificarDatos() {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        irA("/talleres/editar");
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).click();

        pagina.getByLabel("Nombre").fill("Taller de Java avanzado");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions()
                .setName("Inscripción a talleres"))).isVisible();
        assertEquals("Taller de Java", talleres.findById(taller.getId()).orElseThrow().getNombre());
        assertEquals(1, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-005" })
    void laEdicionConservaLasInscripcionesYElCierre() {
        Taller taller = talleres.save(DatosPrueba.tallerConInscripcionCerrada("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Luis", "22222222"));

        irA("/talleres/editar");
        pagina.getByLabel("Taller").selectOption(taller.getId().toString());
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Elegir taller")).click();

        pagina.getByLabel("Nombre").fill("Taller de Java avanzado");
        pagina.getByLabel("Cupo").fill("2");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                .setName("Guardar cambios")).click();

        assertThat(pagina.getByText("Taller actualizado.")).isVisible();
        Taller guardado = talleres.findById(taller.getId()).orElseThrow();
        assertEquals("Taller de Java avanzado", guardado.getNombre());
        assertFalse(guardado.inscripcionAbierta(DatosPrueba.HOY));
        assertEquals(1, inscripciones.countByTallerAndEstado(guardado, EstadoInscripcion.VIGENTE));
        assertEquals(1, inscripciones.countByTallerAndEstado(guardado, EstadoInscripcion.CANCELADA));
    }
}
