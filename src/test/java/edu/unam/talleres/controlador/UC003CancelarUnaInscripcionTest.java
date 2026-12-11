package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UC003CancelarUnaInscripcionTest extends LimpiezaBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-001", "BR-002", "BR-003" })
    void cancelaUnaInscripcionVigente() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));

        // Steps 1 y 2: el formulario ofrece las inscripciones vigentes con taller, nombre y documento.
        mockMvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(content().string(containsString("Taller de Java - Ana - 12345678")));

        // Steps 3 y 4: el bedel elige, confirma y el sistema muestra la confirmación.
        mockMvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", inscripcion.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/cancelar"))
                .andExpect(flash().attribute("mensaje", "Inscripción cancelada."));

        // BR-002: la inscripción cancelada ya no se ofrece y no se borra.
        mockMvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No hay inscripciones vigentes.")))
                .andExpect(content().string(not(containsString("Taller de Java - Ana - 12345678"))));

        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
        assertEquals(0, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = { "BR-001" })
    void rechazaUnaInscripcionYaCancelada() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(
                DatosPrueba.inscripcionCancelada(taller, "Ana", "12345678"));

        mockMvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", inscripcion.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(content().string(containsString("La inscripción ya no está vigente.")));

        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = { "BR-001" })
    void rechazaUnaInscripcionInexistente() throws Exception {
        mockMvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", "999"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(content().string(containsString("La inscripción ya no está vigente.")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-003" })
    void alCancelarElLugarVuelveAlCupo() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 1));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));

        mockMvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", inscripcion.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/cancelar"));

        // Con el cupo completo, la única forma de que otra persona entre es que el lugar haya vuelto.
        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Luis")
                        .param("documento", "22222222"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación")
    void elFormularioDeCancelacionMuestraLasVigentes() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));

        mockMvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(content().string(containsString("Taller de Java - Ana - 12345678")))
                .andExpect(content().string(not(containsString("Inscripción cancelada."))));

        assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size());
        assertEquals(0, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
    }
}
