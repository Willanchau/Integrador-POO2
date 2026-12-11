package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UC004ConsultarInscriptosTest extends LimpiezaBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-001", "BR-002" })
    void muestraSoloLosInscriptosVigentesDelTaller() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        Taller otroTaller = talleres.save(DatosPrueba.taller("Taller de Base de Datos", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Pedro", "33333333"));
        inscripciones.save(DatosPrueba.inscripcion(otroTaller, "Sofía", "44444444"));

        // Steps 1 y 2: el bedel pide consultar y el sistema muestra los talleres.
        mockMvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(content().string(containsString("Consultar inscriptos")))
                .andExpect(content().string(containsString("Taller de Java")))
                .andExpect(content().string(containsString("Taller de Base de Datos")))
                .andExpect(content().string(not(containsString("Inscriptos de"))));

        // Steps 3 y 4: elige un taller y ve sus inscriptos vigentes con nombre y documento.
        mockMvc.perform(get("/talleres").param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(content().string(containsString("Inscriptos de Taller de Java")))
                .andExpect(content().string(containsString("Ana")))
                .andExpect(content().string(containsString("11111111")))
                .andExpect(content().string(containsString("Luis")))
                .andExpect(content().string(containsString("22222222")))
                // BR-001: las inscripciones canceladas no aparecen.
                .andExpect(content().string(not(containsString("Pedro"))))
                .andExpect(content().string(not(containsString("33333333"))))
                // Solo se muestran los inscriptos del taller elegido.
                .andExpect(content().string(not(containsString("Sofía"))))
                .andExpect(content().string(not(containsString("44444444"))));

        // Postcondición: la consulta no crea, modifica ni elimina datos.
        assertEquals(2, talleres.count());
        assertEquals(4, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = { "BR-001" })
    void avisaCuandoElTallerNoTieneInscriptosVigentes() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        // Hay una inscripción, pero está cancelada: no cuenta como vigente.
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Pedro", "33333333"));

        mockMvc.perform(get("/talleres").param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(content().string(containsString("Inscriptos de Taller de Java")))
                .andExpect(content().string(containsString("El taller no tiene inscriptos vigentes.")))
                .andExpect(content().string(not(containsString("Pedro"))))
                .andExpect(content().string(not(containsString("33333333"))));

        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta")
    void elFormularioDeConsultaNoModificaDatos() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));

        // Steps 1 y 2: la pantalla ofrece los talleres y el bedel no elige ninguno.
        mockMvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(content().string(containsString("Consultar inscriptos")))
                .andExpect(content().string(containsString("Taller de Java")))
                .andExpect(content().string(not(containsString("Inscriptos de Taller de Java"))))
                .andExpect(content().string(not(containsString("Ana"))));

        // La consulta se descarta sin crear, modificar ni eliminar ningún dato.
        assertEquals(1, talleres.count());
        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-004")
    void redirigeSiElTallerNoExiste() throws Exception {
        // Guarda del controlador ante un tallerId inválido; no es un flujo de la especificación.
        mockMvc.perform(get("/talleres").param("tallerId", "999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres"));
    }
}
