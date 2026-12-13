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

import java.util.List;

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
class UC005CerrarInscripcionTest extends LimpiezaBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-001", "BR-002", "BR-003" })
    void cierraLaInscripcionDeUnTallerAbierto() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        Taller otro = talleres.save(DatosPrueba.taller("Taller de Base de Datos", 3));

        // Steps 1 y 2: el bedel pide cerrar y el sistema muestra los talleres abiertos.
        mockMvc.perform(get("/inscripciones/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString("Cerrar la inscripción de un taller")))
                .andExpect(content().string(containsString("Taller de Java")))
                .andExpect(content().string(containsString("Taller de Base de Datos")))
                .andExpect(content().string(containsString("id=\"tallerId\" name=\"tallerId\"")));

        // Steps 3 y 4: elige el taller y confirma el cierre.
        MvcResult cierre = mockMvc.perform(post("/inscripciones/cerrar")
                        .param("tallerId", taller.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/cerrar"))
                .andExpect(flash().attribute("mensaje", "Inscripción cerrada."))
                .andReturn();

        // Step 6: el sistema confirma el cierre y el taller deja de ofrecerse.
        mockMvc.perform(get("/inscripciones/cerrar").flashAttrs(cierre.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString("Inscripción cerrada.")))
                .andExpect(content().string(containsString("Taller de Base de Datos")))
                .andExpect(content().string(not(containsString("Taller de Java"))));

        assertFalse(talleres.findById(taller.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));
        assertTrue(talleres.findById(otro.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));

        // BR-003: el taller cerrado ya no se ofrece ni acepta inscripciones (UC-002 BR-005).
        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("Taller de Base de Datos")))
                .andExpect(content().string(not(containsString("Taller de Java"))));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", "11111111"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("La inscripción al taller está cerrada.")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A1: No hay talleres con la inscripción abierta")
    void avisaCuandoNoHayTalleresConLaInscripcionAbierta() throws Exception {
        talleres.save(DatosPrueba.tallerConInscripcionCerrada("Taller cerrado", 3));
        talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));

        mockMvc.perform(get("/inscripciones/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString("No hay talleres con la inscripción abierta.")))
                .andExpect(content().string(not(containsString("action=\"/inscripciones/cerrar\""))));

        assertEquals(2, talleres.count());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A2: El taller ya no acepta inscripciones", businessRules = { "BR-002" })
    void noSePuedeCerrarUnTallerQueYaNoAceptaInscripciones() throws Exception {
        Taller cerradoPorElBedel = talleres.save(DatosPrueba.tallerConInscripcionCerrada("Taller de Java", 3));
        Taller conFechaLimiteVencida = talleres.save(DatosPrueba.tallerCerrado("Taller de Base de Datos", 3));

        for (Taller taller : List.of(cerradoPorElBedel, conFechaLimiteVencida)) {
            mockMvc.perform(post("/inscripciones/cerrar")
                            .param("tallerId", taller.getId().toString()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("cerrar/formulario"))
                    .andExpect(content().string(containsString("La inscripción al taller ya está cerrada.")));
        }

        assertEquals(2, talleres.count());
        assertFalse(talleres.findById(cerradoPorElBedel.getId()).orElseThrow()
                .inscripcionAbierta(DatosPrueba.HOY));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A4: El bedel abandona el cierre")
    void elFormularioDeCierreNoModificaDatos() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        mockMvc.perform(get("/inscripciones/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString("Taller de Java")))
                .andExpect(content().string(containsString("Cerrar inscripción")));

        assertTrue(talleres.findById(taller.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));
        assertEquals(1, talleres.count());
    }

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-004" })
    void elCierreConservaLasInscripcionesVigentesDelTaller() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Pedro", "33333333"));

        mockMvc.perform(post("/inscripciones/cerrar")
                        .param("tallerId", taller.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Inscripción cerrada."));

        // BR-004: el cierre no cancela las inscripciones vigentes: se conservan
        // como constancia y siguen contando para el cupo.
        assertEquals(3, inscripciones.count());
        assertEquals(2, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.CANCELADA));
        assertFalse(talleres.findById(taller.getId()).orElseThrow().inscripcionAbierta(DatosPrueba.HOY));

        // La consulta del taller (UC-004 BR-001) sigue mostrando las vigentes.
        mockMvc.perform(get("/talleres").param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inscriptos de Taller de Java")))
                .andExpect(content().string(containsString("Ana")))
                .andExpect(content().string(containsString("11111111")))
                .andExpect(content().string(containsString("Luis")))
                .andExpect(content().string(containsString("22222222")))
                .andExpect(content().string(not(containsString("Pedro"))));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A5: Falta elegir el taller", businessRules = { "BR-001" })
    void rechazaElTallerFaltante() throws Exception {
        mockMvc.perform(post("/inscripciones/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString("El taller es obligatorio.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-005")
    void rechazaElTallerInexistente() throws Exception {
        mockMvc.perform(post("/inscripciones/cerrar").param("tallerId", "999"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString("El taller elegido no es válido.")));

        assertEquals(0, talleres.count());
    }
}
