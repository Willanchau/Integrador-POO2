package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.ConflictoConcurrenciaException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.servicio.EdicionTallerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Prueba de la pantalla para el flujo A5 de UC-006. El mock lanza la excepción
 * de dominio que produce el aspecto (ADR-008); la traducción real se prueba en
 * {@code UC006ConcurrenciaTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UC006TallerCambiadoTest extends LimpiezaBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EdicionTallerService servicio;

    @Test
    @UseCase(id = "UC-006", scenario = "A5: El taller cambió durante la confirmación")
    void muestraElMensajeCuandoElTallerCambio() throws Exception {
        when(servicio.editables()).thenReturn(List.of(new TallerOpcion(1L, "Taller de Java")));
        doThrow(new ConflictoConcurrenciaException("El taller cambió y la edición no se guardó.",
                new ObjectOptimisticLockingFailureException(Taller.class, 1L)))
                .when(servicio).editar(anyLong(), anyString(), any(), any(), anyInt());

        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", "1")
                        .param("nombre", "Taller de Java Avanzado")
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "4"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(
                        "El taller cambió y la edición no se guardó.")))
                .andExpect(content().string(containsString(
                        "<option value=\"1\">Taller de Java</option>")));
    }
}
