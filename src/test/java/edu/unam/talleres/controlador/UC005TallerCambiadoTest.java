package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.ConflictoConcurrenciaException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.servicio.CierreInscripcionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Prueba de la pantalla para el flujo A3 de UC-005. El mock lanza la excepción
 * de dominio que produce el aspecto (ADR-008); la traducción real se prueba en
 * {@code UC005ConcurrenciaTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UC005TallerCambiadoTest extends LimpiezaBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CierreInscripcionService servicio;

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller cambió durante la confirmación")
    void muestraElMensajeCuandoElTallerCambio() throws Exception {
        when(servicio.abiertos()).thenReturn(List.of());
        doThrow(new ConflictoConcurrenciaException("El taller cambió y la inscripción no se cerró.",
                new ObjectOptimisticLockingFailureException(Taller.class, 1L)))
                .when(servicio).cerrar(anyLong());

        mockMvc.perform(post("/inscripciones/cerrar").param("tallerId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString(
                        "El taller cambió y la inscripción no se cerró.")));
    }
}
