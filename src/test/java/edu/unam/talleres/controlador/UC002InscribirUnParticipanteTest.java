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

import java.util.List;

import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.RelojFijo;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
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
class UC002InscribirUnParticipanteTest extends LimpiezaBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-001", "BR-004" })
    void inscribeUnParticipanteEnUnTallerAbierto() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("id=\"tallerId\" name=\"tallerId\"")))
                .andExpect(content().string(containsString("Taller de Java")));

        MvcResult inscripcion = mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."))
                .andReturn();

        // Step 6: el sistema muestra la confirmación de la inscripción.
        mockMvc.perform(get("/inscripciones/nueva").flashAttrs(inscripcion.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Participante inscripto.")));

        assertEquals(1, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
        List<Inscripcion> vigentes = inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE);
        assertEquals(1, vigentes.size());
        assertEquals("Ana", vigentes.get(0).getNombre());
        assertEquals("12345678", vigentes.get(0).getDocumento());
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-004", "BR-006" })
    void aceptaElNombreDeCienCaracteresYElDocumentoDeNueve() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        String nombre = "a".repeat(100);

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", nombre)
                        .param("documento", "123456789"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        List<Inscripcion> vigentes = inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE);
        assertEquals(1, vigentes.size());
        assertEquals(nombre, vigentes.get(0).getNombre());
        assertEquals("123456789", vigentes.get(0).getDocumento());
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-004", "BR-006" })
    void registraElNombreYElDocumentoSinEspaciosAlInicioYAlFinal() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "  Ana  ")
                        .param("documento", " 12345678 "))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        List<Inscripcion> vigentes = inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE);
        assertEquals(1, vigentes.size());
        assertEquals("Ana", vigentes.get(0).getNombre());
        assertEquals("12345678", vigentes.get(0).getDocumento());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void conservaLosDatosIngresadosCuandoElMensajeEsDeError() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", " "))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("El documento es obligatorio.")))
                .andExpect(content().string(containsString(
                        "id=\"nombre\" name=\"nombre\" type=\"text\" value=\"Ana\"")))
                .andExpect(content().string(containsString(
                        "<option value=\"" + taller.getId() + "\" selected>Taller de Java</option>")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaLaInscripcionSinTaller() throws Exception {
        mockMvc.perform(post("/inscripciones")
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("El taller es obligatorio.")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaUnTallerInexistente() throws Exception {
        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", "999")
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("El taller elegido no es válido.")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElNombreVacio() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "")
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("El nombre es obligatorio.")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaElDocumentoVacio() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("El documento es obligatorio.")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-006" })
    void rechazaElNombreDeMasDeCienCaracteres() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        String nombre = "a".repeat(101);

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", nombre)
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(
                        "El nombre del participante admite hasta cien caracteres.")))
                .andExpect(content().string(containsString(
                        "id=\"nombre\" name=\"nombre\" type=\"text\" value=\"" + nombre + "\"")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-006" })
    void rechazaElDocumentoDeMasDeNueveCaracteres() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", "1234567890"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(
                        "El documento del participante admite hasta nueve caracteres.")))
                .andExpect(content().string(containsString(
                        "id=\"documento\" name=\"documento\" type=\"text\" value=\"1234567890\"")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = { "BR-002" })
    void rechazaLaInscripcionSiElCupoEstaCompleto() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 1));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Luis")
                        .param("documento", "22222222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("El taller ya no tiene lugar.")));

        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = { "BR-002" })
    void unaInscripcionCanceladaNoOcupaUnLugarDelCupo() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 1));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Ana", "11111111"));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Luis")
                        .param("documento", "22222222"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        assertEquals(2, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-002", "BR-004" })
    void inscribeEnElUltimoLugarDelCupo() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "11111111"));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Luis")
                        .param("documento", "22222222"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        assertEquals(2, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = { "BR-003" })
    void rechazaElDocumentoDuplicado() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("La persona ya está inscripta en el taller.")));

        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto",
            businessRules = { "BR-003", "BR-006" })
    void reconoceElDuplicadoAunqueElDocumentoTengaEspacios() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));

        // BR-006: el documento se compara sin los espacios al inicio y al final.
        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", " 12345678 "))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("La persona ya está inscripta en el taller.")));

        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = { "BR-003" })
    void unaInscripcionCanceladaNoBloqueaElMismoDocumento() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        inscripciones.save(DatosPrueba.inscripcionCancelada(taller, "Ana", "12345678"));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        assertEquals(2, inscripciones.count());
        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-003" })
    void permiteElMismoDocumentoEnOtroTaller() throws Exception {
        Taller primero = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Taller segundo = talleres.save(DatosPrueba.taller("Taller de Base de Datos", 2));

        for (Taller taller : List.of(primero, segundo)) {
            mockMvc.perform(post("/inscripciones")
                            .param("tallerId", taller.getId().toString())
                            .param("nombre", "Ana")
                            .param("documento", "12345678"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/inscripciones/nueva"));
        }

        // BR-003: el documento solo impide duplicados dentro del mismo taller.
        assertEquals(1, inscripciones.countByTallerAndEstado(primero, EstadoInscripcion.VIGENTE));
        assertEquals(1, inscripciones.countByTallerAndEstado(segundo, EstadoInscripcion.VIGENTE));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: El bedel abandona la inscripción")
    void elFormularioDeInscripcionSeMuestraYNoPersisteNada() throws Exception {
        talleres.save(DatosPrueba.taller("Taller de Java", 2));

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("Inscribir un participante")))
                .andExpect(content().string(containsString(
                        "id=\"nombre\" name=\"nombre\" type=\"text\" value=\"\"")))
                .andExpect(content().string(containsString(
                        "id=\"documento\" name=\"documento\" type=\"text\" value=\"\"")))
                .andExpect(content().string(not(containsString("selected"))));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: No hay talleres con la inscripción abierta",
            businessRules = { "BR-005" })
    void soloOfreceLosTalleresConLaInscripcionAbierta() throws Exception {
        talleres.save(DatosPrueba.taller("Taller abierto", 2));
        talleres.save(DatosPrueba.tallerCerrado("Taller cerrado", 2));
        talleres.save(DatosPrueba.tallerConInscripcionCerrada("Taller cerrado por el bedel", 2));

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Taller abierto")))
                .andExpect(content().string(not(containsString("Taller cerrado"))))
                .andExpect(content().string(not(containsString("Taller cerrado por el bedel"))))
                .andExpect(content().string(not(containsString("No hay talleres con la inscripción abierta."))));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: No hay talleres con la inscripción abierta",
            businessRules = { "BR-005" })
    void avisaCuandoNingunTallerTieneLaInscripcionAbierta() throws Exception {
        talleres.save(DatosPrueba.tallerCerrado("Taller cerrado", 2));

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("No hay talleres con la inscripción abierta.")))
                .andExpect(content().string(not(containsString("Taller cerrado"))));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A7: La inscripción al taller está cerrada",
            businessRules = { "BR-005" })
    void rechazaLaInscripcionEnUnTallerCerrado() throws Exception {
        Taller cerrado = talleres.save(DatosPrueba.tallerCerrado("Taller cerrado", 2));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", cerrado.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("La inscripción al taller está cerrada.")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A7: La inscripción al taller está cerrada",
            businessRules = { "BR-005" })
    void rechazaLaInscripcionCuandoElBedelCerroLaInscripcionAntes() throws Exception {
        Taller cerrado = talleres.save(
                DatosPrueba.tallerConInscripcionCerrada("Taller cerrado por el bedel", 2));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", cerrado.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString("La inscripción al taller está cerrada.")));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-005" })
    void aceptaLaInscripcionElUltimoDiaDeLaFecha() throws Exception {
        // BR-005: la inscripción se acepta hasta la fecha límite inclusive.
        Taller taller = talleres.save(new Taller("Taller de Java", DatosPrueba.FECHA_INICIO,
                DatosPrueba.HOY, 2, DatosPrueba.HOY.minusDays(30)));

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana")
                        .param("documento", "12345678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        assertEquals(1, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }
}
