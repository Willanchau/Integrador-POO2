package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.ConflictoConcurrenciaException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.servicio.InscripcionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Prueba de la pantalla para el flujo A4 de UC-002. El mock lanza la excepción
 * de dominio que produce el aspecto (ADR-008); la traducción real se prueba en
 * {@code UC002ConcurrenciaTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UC002TallerCambiadoTest extends LimpiezaBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InscripcionService servicio;

    @Test
    @UseCase(id = "UC-002", scenario = "A4: El taller cambió durante la confirmación")
    void muestraElMensajeCuandoElTallerCambio() throws Exception {
        when(servicio.talleres()).thenReturn(List.of(new TallerOpcion(1L, "Taller de Java")));
        doThrow(new ConflictoConcurrenciaException("El taller cambió y la inscripción no quedó hecha.",
                new ObjectOptimisticLockingFailureException(Taller.class, 1L)))
                .when(servicio).inscribir(anyLong(), anyString(), anyString());

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", "1")
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(
                        "El taller cambió y la inscripción no quedó hecha.")))
                .andExpect(content().string(containsString(
                        "<option value=\"1\" selected>Taller de Java</option>")))
                .andExpect(content().string(containsString(
                        "id=\"nombre\" name=\"nombre\" type=\"text\" value=\"Ana\"")))
                .andExpect(content().string(containsString(
                        "id=\"documento\" name=\"documento\" type=\"text\" value=\"12345678\"")));
    }
}
