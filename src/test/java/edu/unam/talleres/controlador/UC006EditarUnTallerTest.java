package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;

import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.RelojFijo;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(RelojFijo.class)
class UC006EditarUnTallerTest extends LimpiezaBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-001", "BR-002" })
    void editaElNombreLasFechasYElCupoDeUnTaller() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        talleres.save(DatosPrueba.taller("Taller de Base de Datos", 3));
        LocalDate nuevaFecha = DatosPrueba.FECHA_INICIO.plusDays(1);
        LocalDate nuevaLimite = DatosPrueba.FECHA_LIMITE.plusDays(1);

        // Steps 1 a 3: el bedel pide editar y el sistema muestra los talleres editables.
        mockMvc.perform(get("/talleres/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("Editar un taller")))
                .andExpect(content().string(containsString("Taller de Java")))
                .andExpect(content().string(containsString("Taller de Base de Datos")))
                .andExpect(content().string(containsString("id=\"tallerId\" name=\"tallerId\"")));

        // Step 4: el sistema muestra los datos actuales del taller elegido.
        mockMvc.perform(get("/talleres/editar").param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(
                        "id=\"nombre\" name=\"nombre\" type=\"text\" value=\"Taller de Java\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaInicio() + "\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaLimite() + "\"")))
                .andExpect(content().string(containsString(
                        "id=\"cupo\" name=\"cupo\" type=\"text\" value=\"3\"")));

        // Steps 5 a 7: corrige los datos y confirma la edición.
        MvcResult edicion = mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Taller de Java avanzado")
                        .param("fecha", DatosPrueba.fecha(nuevaFecha))
                        .param("fechaLimite", DatosPrueba.fecha(nuevaLimite))
                        .param("cupo", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/editar?tallerId=" + taller.getId()))
                .andExpect(flash().attribute("mensaje", "Taller actualizado."))
                .andReturn();

        mockMvc.perform(get("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .flashAttrs(edicion.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Taller actualizado.")))
                .andExpect(content().string(containsString(
                        "id=\"nombre\" name=\"nombre\" type=\"text\" value=\"Taller de Java avanzado\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fecha(nuevaFecha) + "\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fecha(nuevaLimite) + "\"")));

        Taller guardado = talleres.findById(taller.getId()).orElseThrow();
        assertEquals("Taller de Java avanzado", guardado.getNombre());
        assertEquals(nuevaFecha, guardado.getFecha());
        assertEquals(nuevaLimite, guardado.getFechaLimite());
        assertEquals(5, guardado.getCupo());
        assertEquals(2, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A1: No hay talleres para editar", businessRules = { "BR-003" })
    void avisaCuandoNoHayTalleresParaEditar() throws Exception {
        talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));
        talleres.save(DatosPrueba.tallerComenzado("Taller comenzado", 3));

        mockMvc.perform(get("/talleres/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("No hay talleres para editar.")))
                .andExpect(content().string(not(containsString("Elegir taller"))));

        assertEquals(2, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaLosDatosInvalidosSinPerderLosIngresados() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El nombre es obligatorio.")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaInicio() + "\"")));

        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Taller de Java")
                        .param("fecha", "31/02/2027")
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "3"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La fecha de inicio se carga con formato dd/mm/aaaa.")));

        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Taller de Java")
                        .param("fecha", DatosPrueba.hoy())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "3"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La fecha de inicio debe ser posterior a la fecha actual.")));

        // BR-002: la fecha límite no es posterior a la de inicio.
        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Taller de Java")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fecha(DatosPrueba.FECHA_INICIO.plusDays(5)))
                        .param("cupo", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(
                        "La fecha límite de inscripción debe ser posterior a la fecha actual y no posterior a la fecha de inicio.")));

        // BR-002: el cupo admite hasta cien.
        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Taller de Java")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "101"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(
                        "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        // BR-002: el nombre admite hasta cien caracteres, y el dato ingresado no se pierde.
        String nombreLargo = "a".repeat(101);
        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", nombreLargo)
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El nombre del taller admite hasta cien caracteres.")))
                .andExpect(content().string(containsString("value=\"" + nombreLargo + "\"")));

        Taller guardado = talleres.findById(taller.getId()).orElseThrow();
        assertEquals("Taller de Java", guardado.getNombre());
        assertEquals(DatosPrueba.FECHA_INICIO, guardado.getFecha());
        assertEquals(3, guardado.getCupo());
        assertEquals(1, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A3: El cupo queda por debajo de los inscriptos vigentes",
            businessRules = { "BR-004" })
    void rechazaElCupoMenorQueLosInscriptosVigentesYAceptaElIgual() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 5));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Pedro", "33333333"));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Sofía", "44444444"));

        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Taller de Java")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(
                        "El cupo no puede ser menor que la cantidad de inscriptos vigentes.")));

        assertEquals(5, talleres.findById(taller.getId()).orElseThrow().getCupo());

        // BR-004: un cupo igual a la cantidad de inscriptos vigentes es válido.
        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Taller de Java")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Taller actualizado."));

        assertEquals(3, talleres.findById(taller.getId()).orElseThrow().getCupo());
        assertEquals(3, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.CANCELADA));
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A4: El taller elegido ya no está disponible", businessRules = { "BR-001", "BR-003" })
    void rechazaElTallerInexistenteElFaltanteYElQueYaNoSePuedeEditar() throws Exception {
        Taller vencido = talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));

        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", "999")
                        .param("nombre", "Taller de Java")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El taller elegido no es válido.")));

        mockMvc.perform(post("/talleres/editar")
                        .param("nombre", "Taller de Java")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El taller es obligatorio.")));

        // BR-003: un taller que ya no se puede editar tampoco se guarda por un POST directo.
        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", vencido.getId().toString())
                        .param("nombre", "Taller de Java")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El taller elegido no es válido.")));

        assertEquals("Taller vencido", talleres.findById(vencido.getId()).orElseThrow().getNombre());
        assertEquals(1, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A6: El bedel abandona la edición")
    void elFormularioDeEdicionNoModificaDatos() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        mockMvc.perform(get("/talleres/editar").param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("Guardar cambios")))
                .andExpect(content().string(containsString("value=\"Taller de Java\"")));

        Taller guardado = talleres.findById(taller.getId()).orElseThrow();
        assertEquals("Taller de Java", guardado.getNombre());
        assertEquals(DatosPrueba.FECHA_INICIO, guardado.getFecha());
        assertEquals(DatosPrueba.FECHA_LIMITE, guardado.getFechaLimite());
        assertEquals(3, guardado.getCupo());
        assertEquals(1, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-005" })
    void laEdicionConservaLasInscripcionesYElCierre() throws Exception {
        Taller taller = talleres.save(DatosPrueba.tallerConInscripcionCerrada("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Luis", "22222222"));

        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Taller de Java avanzado")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Taller actualizado."));

        Taller guardado = talleres.findById(taller.getId()).orElseThrow();
        assertEquals("Taller de Java avanzado", guardado.getNombre());
        assertFalse(guardado.inscripcionAbierta(DatosPrueba.HOY));

        assertEquals(2, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(guardado, EstadoInscripcion.VIGENTE));
        assertEquals(1, inscripciones.countByTallerAndEstado(guardado, EstadoInscripcion.CANCELADA));
        assertTrue(inscripciones.findByTallerAndEstadoOrderByIdAsc(guardado, EstadoInscripcion.VIGENTE)
                .stream().anyMatch(inscripcion -> "Ana".equals(inscripcion.getNombre())));
    }
}
