package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(RelojFijo.class)
class UC001DarDeAltaUnTallerTest extends LimpiezaBase {

    private static final String MENSAJE_FECHA_LIMITE_INVALIDA =
            "La fecha límite de inscripción debe ser posterior a la fecha actual y no posterior a la fecha de inicio.";

    private static final String MENSAJE_CUPO_INVALIDO =
            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private ResultActions altaCon(String nombre, String fecha, String fechaLimite,
            String cupo) throws Exception {
        return mockMvc.perform(post("/talleres")
                .param("nombre", nombre)
                .param("fecha", fecha)
                .param("fechaLimite", fechaLimite)
                .param("cupo", cupo));
    }

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-001", "BR-002", "BR-003" })
    void daDeAltaUnTallerValido() throws Exception {
        LocalDate fecha = DatosPrueba.FECHA_INICIO;
        LocalDate fechaLimite = DatosPrueba.FECHA_LIMITE;

        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("Dar de alta un taller")))
                .andExpect(content().string(containsString("id=\"nombre\" name=\"nombre\"")))
                .andExpect(content().string(containsString("id=\"fecha\" name=\"fecha\"")))
                .andExpect(content().string(containsString("id=\"fechaLimite\" name=\"fechaLimite\"")))
                .andExpect(content().string(containsString("id=\"cupo\" name=\"cupo\"")));

        MvcResult alta = altaCon("Taller de Java", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "10")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."))
                .andReturn();

        mockMvc.perform(get("/talleres/nuevo").flashAttrs(alta.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("Taller dado de alta.")))
                .andExpect(content().string(containsString("value=\"\"")));

        assertEquals(1, talleres.count());
        assertEquals("Taller de Java", jdbc.queryForObject("select nombre from taller", String.class));
        assertEquals(10, jdbc.queryForObject("select cupo from taller", Integer.class));
        assertEquals(fecha, jdbc.queryForObject("select fecha from taller", LocalDate.class));
        assertEquals(fechaLimite, jdbc.queryForObject("select fecha_limite from taller", LocalDate.class));
        assertFalse(jdbc.queryForObject("select inscripcion_cerrada from taller", Boolean.class));
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElNombreVacio() throws Exception {
        altaCon("", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "10")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("El nombre es obligatorio.")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaInicio() + "\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaLimite() + "\"")))
                .andExpect(content().string(containsString("value=\"10\"")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaLaFechaVacia() throws Exception {
        altaCon("Taller", "", DatosPrueba.fechaLimite(), "10")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("La fecha de inicio es obligatoria.")))
                .andExpect(content().string(containsString("value=\"Taller\"")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaLaFechaLimiteVacia() throws Exception {
        altaCon("Taller", DatosPrueba.fechaInicio(), "", "10")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("La fecha límite de inscripción es obligatoria.")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaInicio() + "\"")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElCupoVacio() throws Exception {
        altaCon("Taller", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("El cupo es obligatorio.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-004" })
    void rechazaElNombreDeMasDeCienCaracteres() throws Exception {
        String nombreLargo = "a".repeat(101);

        altaCon(nombreLargo, DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "10")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("El nombre del taller admite hasta cien caracteres.")))
                .andExpect(content().string(containsString("value=\"" + nombreLargo + "\"")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-004" })
    void aceptaElNombreDeCienCaracteres() throws Exception {
        String nombreDeCien = "a".repeat(100);

        altaCon(nombreDeCien, DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "10")
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."));

        assertEquals(1, talleres.count());
        assertEquals(nombreDeCien, jdbc.queryForObject("select nombre from taller", String.class));
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-005" })
    void rechazaLaFechaConFormatoInvalido() throws Exception {
        altaCon("Taller", "31/02/2030", DatosPrueba.fechaLimite(), "10")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString("La fecha de inicio se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("value=\"31/02/2030\"")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-005" })
    void rechazaLaFechaLimiteConFormatoInvalido() throws Exception {
        altaCon("Taller", DatosPrueba.fechaInicio(), "10/13/2030", "10")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString(
                        "La fecha límite de inscripción se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("value=\"10/13/2030\"")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-005" })
    void rechazaLaFechaDeInicioDeHoyOAnterior() throws Exception {
        for (LocalDate inicio : new LocalDate[] { DatosPrueba.HOY, DatosPrueba.HOY.minusDays(1) }) {
            altaCon("Taller", DatosPrueba.fecha(inicio), DatosPrueba.fechaLimite(), "10")
                    .andExpect(status().isOk())
                    .andExpect(view().name("alta/formulario"))
                    .andExpect(content().string(containsString(
                            "La fecha de inicio debe ser posterior a la fecha actual.")))
                    .andExpect(content().string(containsString("value=\"" + DatosPrueba.fecha(inicio) + "\"")));
        }

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-005" })
    void rechazaLaFechaLimiteDeHoyOAnterior() throws Exception {
        for (LocalDate limite : new LocalDate[] { DatosPrueba.HOY, DatosPrueba.HOY.minusDays(1) }) {
            altaCon("Taller", DatosPrueba.fechaInicio(), DatosPrueba.fecha(limite), "10")
                    .andExpect(status().isOk())
                    .andExpect(view().name("alta/formulario"))
                    .andExpect(content().string(containsString(MENSAJE_FECHA_LIMITE_INVALIDA)));
        }

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-005" })
    void rechazaLaFechaLimitePosteriorALaDeInicio() throws Exception {
        altaCon("Taller", DatosPrueba.fechaInicio(),
                DatosPrueba.fecha(DatosPrueba.FECHA_INICIO.plusDays(1)), "10")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(containsString(MENSAJE_FECHA_LIMITE_INVALIDA)));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-005" })
    void aceptaLaFechaLimiteIgualALaFechaDeInicio() throws Exception {
        altaCon("Taller", DatosPrueba.fechaInicio(), DatosPrueba.fechaInicio(), "10")
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."));

        assertEquals(1, talleres.count());
        assertEquals(DatosPrueba.FECHA_INICIO,
                jdbc.queryForObject("select fecha_limite from taller", LocalDate.class));
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaElCupoFueraDelRango() throws Exception {
        for (String cupo : new String[] { "0", "101", "abc" }) {
            altaCon("Taller", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), cupo)
                    .andExpect(status().isOk())
                    .andExpect(view().name("alta/formulario"))
                    .andExpect(content().string(containsString(MENSAJE_CUPO_INVALIDO)))
                    .andExpect(content().string(containsString("value=\"" + cupo + "\"")));
        }

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-002" })
    void aceptaElCupoEnLosLimitesDelRango() throws Exception {
        for (String cupo : new String[] { "1", "100" }) {
            altaCon("Taller " + cupo, DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), cupo)
                    .andExpect(status().is3xxRedirection())
                    .andExpect(flash().attribute("mensaje", "Taller dado de alta."));
        }

        assertEquals(2, talleres.count());
        assertEquals(1, jdbc.queryForObject("select count(*) from taller where cupo = 1", Integer.class));
        assertEquals(1, jdbc.queryForObject("select count(*) from taller where cupo = 100", Integer.class));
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

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta")
    void alAbandonarSeDescartanLosDatosIngresados() throws Exception {
        altaCon("Taller abandonado", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "abc")
                .andExpect(content().string(containsString("value=\"Taller abandonado\"")));

        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(content().string(not(containsString("Taller abandonado"))))
                .andExpect(content().string(containsString("value=\"\"")));

        assertEquals(0, talleres.count());
    }
}
