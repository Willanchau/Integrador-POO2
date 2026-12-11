package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.UseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class UC001DarDeAltaUnTallerTest extends LimpiezaBase {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-001", "BR-002", "BR-003" })
    void daDeAltaUnTallerValido() throws Exception {
        LocalDate fecha = LocalDate.now().plusDays(30);

        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("Dar de alta un taller")))
                .andExpect(content().string(containsString("id=\"nombre\" name=\"nombre\"")))
                .andExpect(content().string(containsString("id=\"fecha\" name=\"fecha\"")))
                .andExpect(content().string(containsString("id=\"cupo\" name=\"cupo\"")));

        MvcResult alta = mockMvc.perform(post("/talleres")
                        .param("nombre", "Taller de Java")
                        .param("fecha", FORMATO.format(fecha))
                        .param("cupo", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."))
                .andReturn();

        mockMvc.perform(get("/talleres/nuevo").flashAttrs(alta.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("Taller dado de alta.")));

        assertEquals(1, talleres.count());
        assertEquals("Taller de Java", jdbc.queryForObject("select nombre from taller", String.class));
        assertEquals(10, jdbc.queryForObject("select cupo from taller", Integer.class));
        assertEquals(fecha, jdbc.queryForObject("select fecha from taller", LocalDate.class));
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElNombreVacio() throws Exception {
        String fecha = DatosPrueba.fechaFutura();

        mockMvc.perform(post("/talleres")
                        .param("nombre", "")
                        .param("fecha", fecha)
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("El nombre es obligatorio.")))
                .andExpect(content().string(containsString("value=\"" + fecha + "\"")))
                .andExpect(content().string(containsString("value=\"10\"")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaLaFechaVacia() throws Exception {
        mockMvc.perform(post("/talleres")
                        .param("nombre", "Taller")
                        .param("fecha", "")
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("La fecha se carga con formato dd/mm/aaaa.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaLaFechaConFormatoInvalido() throws Exception {
        mockMvc.perform(post("/talleres")
                        .param("nombre", "Taller")
                        .param("fecha", "31/02/2030")
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("La fecha se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("value=\"31/02/2030\"")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaLaFechaDeHoyOAnterior() throws Exception {
        mockMvc.perform(post("/talleres")
                        .param("nombre", "Taller")
                        .param("fecha", FORMATO.format(LocalDate.now()))
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("La fecha debe ser posterior a la fecha actual.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaElCupoFueraDelRango() throws Exception {
        for (String cupo : new String[] { "0", "101", "abc" }) {
            mockMvc.perform(post("/talleres")
                            .param("nombre", "Taller")
                            .param("fecha", DatosPrueba.fechaFutura())
                            .param("cupo", cupo))
                    .andExpect(status().isOk())
                    .andExpect(view().name("alta/formulario"))
                    .andExpect(content().string(containsString(
                            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")))
                    .andExpect(content().string(containsString("value=\"" + cupo + "\"")));
        }

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElCupoVacio() throws Exception {
        mockMvc.perform(post("/talleres")
                        .param("nombre", "Taller")
                        .param("fecha", DatosPrueba.fechaFutura())
                        .param("cupo", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString(
                        "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta")
    void elFormularioDeAltaSeMuestraVacioYNoPersisteNada() throws Exception {
        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("Dar de alta un taller")))
                .andExpect(content().string(containsString("value=\"\"")));

        assertEquals(0, talleres.count());
    }
}
