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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(RelojFijo.class)
class UC006EditarUnTallerTest extends LimpiezaBase {

    private static final String MENSAJE_FECHA_LIMITE_INVALIDA =
            "La fecha límite de inscripción debe ser posterior a la fecha actual y no posterior a la fecha de inicio.";

    private static final String MENSAJE_CUPO_INVALIDO =
            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.";

    private static final String MENSAJE_CUPO_MENOR_QUE_VIGENTES =
            "El cupo no puede ser menor que la cantidad de inscriptos vigentes.";

    private static final String MENSAJE_TALLER_INVALIDO = "El taller elegido no es válido.";

    private static final String NOMBRE_CORREGIDO = "Taller de Java Avanzado";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private ResultActions editarCon(Taller taller, String nombre, String fecha, String fechaLimite, String cupo)
            throws Exception {
        return mockMvc.perform(post("/talleres/editar")
                .param("tallerId", taller.getId().toString())
                .param("nombre", nombre)
                .param("fecha", fecha)
                .param("fechaLimite", fechaLimite)
                .param("cupo", cupo));
    }

    private void assertSinCambios(Taller original) {
        Taller guardado = talleres.findById(original.getId()).orElseThrow();
        assertEquals(original.getNombre(), guardado.getNombre());
        assertEquals(original.getFecha(), guardado.getFecha());
        assertEquals(original.getFechaLimite(), guardado.getFechaLimite());
        assertEquals(original.getCupo(), guardado.getCupo());
    }

    /** Taller cuya fecha de inicio ya pasó: no se puede editar (BR-003). */
    private Taller tallerComenzado(String nombre) {
        return new Taller(nombre, DatosPrueba.HOY.minusDays(1), DatosPrueba.HOY.minusDays(5), 3,
                DatosPrueba.HOY.minusDays(30));
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-001", "BR-002", "BR-003", "BR-004", "BR-005" })
    void editaUnTallerValido() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        Taller otro = talleres.save(DatosPrueba.taller("Taller de Base de Datos", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        String id = taller.getId().toString();
        LocalDate nuevaFecha = DatosPrueba.HOY.plusDays(45);
        LocalDate nuevaFechaLimite = DatosPrueba.HOY.plusDays(25);

        // Steps 1 y 2: el bedel pide editar y el sistema muestra los talleres editables.
        mockMvc.perform(get("/talleres/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("Editar un taller")))
                .andExpect(content().string(containsString("Taller de Java")))
                .andExpect(content().string(containsString("Taller de Base de Datos")))
                .andExpect(content().string(containsString("id=\"tallerId\" name=\"tallerId\"")))
                .andExpect(content().string(not(containsString("Datos del taller"))));

        // Steps 3 y 4: elige el taller y el sistema muestra el nombre, las fechas y el cupo actuales.
        mockMvc.perform(get("/talleres/editar").param("tallerId", id))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("Datos del taller")))
                .andExpect(content().string(containsString(
                        "id=\"nombre\" name=\"nombre\" type=\"text\" value=\"Taller de Java\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaInicio() + "\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaLimite() + "\"")))
                .andExpect(content().string(containsString("value=\"3\"")));

        // Steps 5 a 8: corrige los cuatro datos y confirma la edición.
        MvcResult edicion = editarCon(taller, NOMBRE_CORREGIDO, DatosPrueba.fecha(nuevaFecha),
                DatosPrueba.fecha(nuevaFechaLimite), "5")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/editar"))
                .andExpect(flash().attribute("mensaje", "Taller editado."))
                .andReturn();

        mockMvc.perform(get("/talleres/editar").flashAttrs(edicion.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("Taller editado.")))
                .andExpect(content().string(containsString(NOMBRE_CORREGIDO)));

        // Postconditions: el taller conserva su identidad y queda con los datos corregidos.
        assertEquals(2, talleres.count());
        assertEquals(NOMBRE_CORREGIDO, jdbc.queryForObject("select nombre from taller where id = ?", String.class,
                taller.getId()));
        assertEquals(nuevaFecha, jdbc.queryForObject("select fecha from taller where id = ?", LocalDate.class,
                taller.getId()));
        assertEquals(nuevaFechaLimite, jdbc.queryForObject("select fecha_limite from taller where id = ?",
                LocalDate.class, taller.getId()));
        assertEquals(5, jdbc.queryForObject("select cupo from taller where id = ?", Integer.class,
                taller.getId()));

        // BR-005: la edición conserva las inscripciones y el estado del cierre.
        assertEquals(2, inscripciones.count());
        assertEquals(2, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
        assertFalse(jdbc.queryForObject("select inscripcion_cerrada from taller where id = ?", Boolean.class,
                taller.getId()));

        // Postconditions: ningún otro taller se modifica.
        Taller sinCambios = talleres.findById(otro.getId()).orElseThrow();
        assertEquals("Taller de Base de Datos", sinCambios.getNombre());
        assertEquals(3, sinCambios.getCupo());
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-003" })
    void soloOfreceLosTalleresQueSiguenSiendoEditables() throws Exception {
        talleres.save(DatosPrueba.taller("Taller de Java", 3));
        Taller vencido = talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));
        Taller comenzado = talleres.save(tallerComenzado("Taller comenzado"));

        mockMvc.perform(get("/talleres/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("Taller de Java")))
                .andExpect(content().string(not(containsString("Taller vencido"))))
                .andExpect(content().string(not(containsString("Taller comenzado"))));

        // BR-003: un taller que ya no admite la edición no abre el formulario.
        for (Taller taller : List.of(vencido, comenzado)) {
            mockMvc.perform(get("/talleres/editar").param("tallerId", taller.getId().toString()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/talleres/editar"));
        }
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A1: No hay talleres para editar", businessRules = { "BR-003" })
    void avisaCuandoNoHayTalleresParaEditar() throws Exception {
        talleres.save(DatosPrueba.tallerCerrado("Taller vencido", 3));
        talleres.save(tallerComenzado("Taller comenzado"));

        mockMvc.perform(get("/talleres/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("No hay talleres para editar.")))
                .andExpect(content().string(not(containsString("Taller vencido"))))
                .andExpect(content().string(not(containsString("Taller comenzado"))))
                .andExpect(content().string(not(containsString("action=\"/talleres/editar\""))));

        assertEquals(2, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElNombreVacio() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        editarCon(taller, "", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "47")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El nombre es obligatorio.")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaInicio() + "\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaLimite() + "\"")))
                .andExpect(content().string(containsString("value=\"47\"")));

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaLaFechaDeInicioVacia() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        editarCon(taller, NOMBRE_CORREGIDO, "", DatosPrueba.fechaLimite(), "47")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("La fecha de inicio es obligatoria.")))
                .andExpect(content().string(containsString("value=\"" + NOMBRE_CORREGIDO + "\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaLimite() + "\"")))
                .andExpect(content().string(containsString("value=\"47\"")));

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaLaFechaLimiteVacia() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        editarCon(taller, NOMBRE_CORREGIDO, DatosPrueba.fechaInicio(), "", "47")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("La fecha límite de inscripción es obligatoria.")))
                .andExpect(content().string(containsString("value=\"" + NOMBRE_CORREGIDO + "\"")))
                .andExpect(content().string(containsString("value=\"" + DatosPrueba.fechaInicio() + "\"")));

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElCupoVacio() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        editarCon(taller, NOMBRE_CORREGIDO, DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El cupo es obligatorio.")))
                .andExpect(content().string(containsString("value=\"" + NOMBRE_CORREGIDO + "\"")));

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaElNombreDeMasDeCienCaracteres() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        String nombreLargo = "a".repeat(101);

        editarCon(taller, nombreLargo, DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "4")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El nombre del taller admite hasta cien caracteres.")))
                .andExpect(content().string(containsString("value=\"" + nombreLargo + "\"")));

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaLaFechaDeInicioConFormatoInvalido() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        editarCon(taller, NOMBRE_CORREGIDO, "31/02/2030", DatosPrueba.fechaLimite(), "4")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(
                        "La fecha de inicio se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("value=\"31/02/2030\"")))
                .andExpect(content().string(containsString("value=\"" + NOMBRE_CORREGIDO + "\"")));

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaLaFechaLimiteConFormatoInvalido() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        editarCon(taller, NOMBRE_CORREGIDO, DatosPrueba.fechaInicio(), "10/13/2030", "4")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(
                        "La fecha límite de inscripción se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("value=\"10/13/2030\"")));

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaLaFechaDeInicioDeHoyOAnterior() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        for (LocalDate inicio : new LocalDate[] { DatosPrueba.HOY, DatosPrueba.HOY.minusDays(1) }) {
            editarCon(taller, NOMBRE_CORREGIDO, DatosPrueba.fecha(inicio), DatosPrueba.fechaLimite(), "4")
                    .andExpect(status().isOk())
                    .andExpect(view().name("editar/formulario"))
                    .andExpect(content().string(containsString(
                            "La fecha de inicio debe ser posterior a la fecha actual.")))
                    .andExpect(content().string(containsString("value=\"" + DatosPrueba.fecha(inicio) + "\"")));
        }

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaLaFechaLimiteDeHoyOAnteriorOPosteriorALaDeInicio() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        for (LocalDate limite : new LocalDate[] { DatosPrueba.HOY, DatosPrueba.HOY.minusDays(1),
                DatosPrueba.FECHA_INICIO.plusDays(1) }) {
            editarCon(taller, NOMBRE_CORREGIDO, DatosPrueba.fechaInicio(), DatosPrueba.fecha(limite), "4")
                    .andExpect(status().isOk())
                    .andExpect(view().name("editar/formulario"))
                    .andExpect(content().string(containsString(MENSAJE_FECHA_LIMITE_INVALIDA)))
                    .andExpect(content().string(containsString("value=\"" + DatosPrueba.fecha(limite) + "\"")));
        }

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void rechazaElCupoFueraDelRango() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));

        for (String cupo : new String[] { "0", "101", "abc" }) {
            editarCon(taller, NOMBRE_CORREGIDO, DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), cupo)
                    .andExpect(status().isOk())
                    .andExpect(view().name("editar/formulario"))
                    .andExpect(content().string(containsString(MENSAJE_CUPO_INVALIDO)))
                    .andExpect(content().string(containsString("value=\"" + cupo + "\"")));
        }

        assertSinCambios(taller);
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-002" })
    void aceptaLosLimitesDeLasReglasDelAlta() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        String nombreDeCien = "a".repeat(100);

        editarCon(taller, nombreDeCien, DatosPrueba.fechaInicio(), DatosPrueba.fechaInicio(), "100")
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Taller editado."));

        assertEquals(nombreDeCien, jdbc.queryForObject("select nombre from taller", String.class));
        assertEquals(DatosPrueba.FECHA_INICIO,
                jdbc.queryForObject("select fecha_limite from taller", LocalDate.class));
        assertEquals(100, jdbc.queryForObject("select cupo from taller", Integer.class));
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A3: El cupo queda por debajo de los inscriptos vigentes",
            businessRules = { "BR-004" })
    void rechazaUnCupoMenorQueLosInscriptosVigentes() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Pedro", "33333333"));

        editarCon(taller, NOMBRE_CORREGIDO, DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "1")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(MENSAJE_CUPO_MENOR_QUE_VIGENTES)))
                .andExpect(content().string(containsString("value=\"" + NOMBRE_CORREGIDO + "\"")))
                .andExpect(content().string(containsString("value=\"1\"")));

        assertSinCambios(taller);
        assertEquals(3, inscripciones.count());
        assertEquals(2, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-004" })
    void aceptaUnCupoIgualALosInscriptosVigentes() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Luis", "22222222"));

        editarCon(taller, "Taller de Java", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "2")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/editar"))
                .andExpect(flash().attribute("mensaje", "Taller editado."));

        assertEquals(2, jdbc.queryForObject("select cupo from taller", Integer.class));
        assertEquals(2, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-006", businessRules = { "BR-005" })
    void laEdicionNoReabreLaInscripcionCerrada() throws Exception {
        Taller cerrado = talleres.save(DatosPrueba.tallerConInscripcionCerrada("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(cerrado, "Ana", "11111111"));

        editarCon(cerrado, "Taller de Java", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "3")
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Taller editado."));

        Taller guardado = talleres.findById(cerrado.getId()).orElseThrow();
        assertFalse(guardado.inscripcionAbierta(DatosPrueba.HOY));
        assertTrue(jdbc.queryForObject("select inscripcion_cerrada from taller", Boolean.class));
        assertEquals(3, guardado.getCupo());
        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(cerrado, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A4: El taller dejó de ser editable", businessRules = { "BR-003" })
    void noGuardaLaEdicionDeUnTallerQueDejoDeSerEditable() throws Exception {
        Taller vencido = talleres.save(DatosPrueba.tallerCerrado("Taller de Java", 3));

        editarCon(vencido, NOMBRE_CORREGIDO, DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "4")
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(MENSAJE_TALLER_INVALIDO)))
                .andExpect(content().string(not(containsString("value=\"" + NOMBRE_CORREGIDO + "\""))));

        assertSinCambios(vencido);
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A4: El taller dejó de ser editable", businessRules = { "BR-003" })
    void rechazaElTallerInexistente() throws Exception {
        mockMvc.perform(post("/talleres/editar")
                        .param("tallerId", "999")
                        .param("nombre", NOMBRE_CORREGIDO)
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "4"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString(MENSAJE_TALLER_INVALIDO)));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A2: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElTallerFaltante() throws Exception {
        mockMvc.perform(post("/talleres/editar")
                        .param("nombre", NOMBRE_CORREGIDO)
                        .param("fecha", DatosPrueba.fechaInicio())
                        .param("fechaLimite", DatosPrueba.fechaLimite())
                        .param("cupo", "4"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("El taller es obligatorio.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-006", scenario = "A6: El bedel abandona la edición")
    void alAbandonarSeDescartanLosCambiosIngresados() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 37));

        // El formulario muestra los datos actuales del taller y no los modifica.
        mockMvc.perform(get("/talleres/editar").param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(containsString("value=\"Taller de Java\"")))
                .andExpect(content().string(containsString("value=\"37\"")));

        // El bedel ingresa un cambio inválido y después abandona la edición.
        editarCon(taller, "Taller abandonado", DatosPrueba.fechaInicio(), DatosPrueba.fechaLimite(), "")
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Taller abandonado\"")));

        mockMvc.perform(get("/talleres/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("editar/formulario"))
                .andExpect(content().string(not(containsString("value=\"Taller abandonado\""))))
                .andExpect(content().string(not(containsString("Datos del taller"))));

        assertSinCambios(taller);
    }
}
