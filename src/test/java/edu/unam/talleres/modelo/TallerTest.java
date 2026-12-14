package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class TallerTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 11);

    private static final LocalDate LIMITE = HOY.plusDays(10);

    private static final LocalDate INICIO = HOY.plusDays(30);

    private Taller taller(String nombre, LocalDate inicio, LocalDate limite, int cupo) {
        return new Taller(nombre, inicio, limite, cupo, HOY);
    }

    @Test
    void noSePuedeCrearSinNombre() {
        assertThrows(TallerException.class, () -> taller(null, INICIO, LIMITE, 10));
        assertThrows(TallerException.class, () -> taller("   ", INICIO, LIMITE, 10));
    }

    @Test
    void noSePuedeCrearSinFechaDeInicio() {
        assertThrows(TallerException.class, () -> taller("Taller", null, LIMITE, 10));
    }

    @Test
    void noSePuedeCrearSinFechaLimite() {
        assertThrows(TallerException.class, () -> taller("Taller", INICIO, null, 10));
    }

    @Test
    void elNombreAdmiteHastaCienCaracteres() {
        String nombreDeCien = "a".repeat(100);
        String nombreDeCientoUno = "a".repeat(101);

        assertEquals(100, taller(nombreDeCien, INICIO, LIMITE, 10).getNombre().length());
        assertThrows(TallerException.class, () -> taller(nombreDeCientoUno, INICIO, LIMITE, 10));
    }

    @Test
    void laFechaDeInicioDebeSerPosteriorAlAlta() {
        LocalDate ayer = HOY.minusDays(1);

        assertThrows(TallerException.class, () -> taller("Taller", HOY, LIMITE, 10));
        assertThrows(TallerException.class, () -> taller("Taller", ayer, LIMITE, 10));
    }

    @Test
    void laFechaLimiteDebeSerPosteriorAlAlta() {
        LocalDate ayer = HOY.minusDays(1);

        assertThrows(TallerException.class, () -> taller("Taller", INICIO, HOY, 10));
        assertThrows(TallerException.class, () -> taller("Taller", INICIO, ayer, 10));
    }

    @Test
    void laFechaLimiteNoPuedeSerPosteriorALaDeInicio() {
        LocalDate diaSiguiente = INICIO.plusDays(1);

        assertThrows(TallerException.class, () -> taller("Taller", INICIO, diaSiguiente, 10));
    }

    @Test
    void aceptaLaFechaLimiteIgualALaDeInicio() {
        Taller taller = taller("Taller", INICIO, INICIO, 10);

        assertEquals("Taller", taller.getNombre());
    }

    @Test
    void elCupoDebeEstarEntreUnoYCien() {
        assertThrows(TallerException.class, () -> taller("Taller", INICIO, LIMITE, 0));
        assertThrows(TallerException.class, () -> taller("Taller", INICIO, LIMITE, -1));
        assertThrows(TallerException.class, () -> taller("Taller", INICIO, LIMITE, 101));

        assertEquals("Taller", taller("Taller", INICIO, LIMITE, 1).getNombre());
        assertEquals("Taller", taller("Taller", INICIO, LIMITE, 100).getNombre());
    }

    @Test
    void elNombreSeGuardaSinEspaciosExtremos() {
        Taller taller = taller("  Taller de Java  ", INICIO, LIMITE, 10);

        assertEquals("Taller de Java", taller.getNombre());
    }

    @Test
    void laInscripcionEstaAbiertaHastaLaFechaLimiteInclusive() {
        Taller taller = taller("Taller", INICIO, LIMITE, 10);

        assertTrue(taller.inscripcionAbierta(HOY));
        assertTrue(taller.inscripcionAbierta(LIMITE));
        assertFalse(taller.inscripcionAbierta(LIMITE.plusDays(1)));
    }

    @Test
    void cerrarLaInscripcionLaCierraAntesDeLaFechaLimite() {
        Taller taller = taller("Taller", INICIO, LIMITE, 10);

        assertTrue(taller.inscripcionAbierta(HOY));
        taller.cerrarInscripcion(HOY);

        assertFalse(taller.inscripcionAbierta(HOY));
        assertFalse(taller.inscripcionAbierta(HOY.minusDays(1)));
        assertFalse(taller.inscripcionAbierta(LIMITE));
    }

    @Test
    void noSePuedeCerrarDosVecesLaInscripcion() {
        Taller taller = taller("Taller", INICIO, LIMITE, 10);
        taller.cerrarInscripcion(HOY);

        assertThrows(InscripcionException.class, () -> taller.cerrarInscripcion(HOY));
    }

    @Test
    void noSePuedeCerrarLaInscripcionConLaFechaLimiteVencida() {
        Taller taller = new Taller("Taller", INICIO, HOY.minusDays(1), 10, HOY.minusDays(30));

        assertThrows(InscripcionException.class, () -> taller.cerrarInscripcion(HOY));
    }

    @Test
    void inscribirDevuelveUnaInscripcionDelTaller() {
        Taller taller = taller("Taller", INICIO, LIMITE, 2);

        Inscripcion inscripcion = taller.inscribir("Ana", "12345678", 0, false);

        assertEquals("Ana", inscripcion.getNombre());
        assertEquals("12345678", inscripcion.getDocumento());
        assertSame(taller, inscripcion.getTaller());
    }

    @Test
    void noSeInscribeSiElCupoEstaCompleto() {
        Taller taller = taller("Taller", INICIO, LIMITE, 1);

        assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 1, false));
    }

    @Test
    void seInscribeEnElUltimoLugarDisponible() {
        Taller taller = taller("Taller", INICIO, LIMITE, 2);

        Inscripcion inscripcion = taller.inscribir("Ana", "12345678", 1, false);

        assertEquals("Ana", inscripcion.getNombre());
    }

    @Test
    void noSeInscribeSiLaPersonaYaEstaVigente() {
        Taller taller = taller("Taller", INICIO, LIMITE, 10);

        assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 0, true));
    }

    @Test
    void sePuedeEditarSoloConLasDosFechasFuturas() {
        assertTrue(taller("Taller", INICIO, LIMITE, 10).sePuedeEditar(HOY));
        assertFalse(new Taller("Taller", INICIO, HOY.minusDays(1), 10, HOY.minusDays(30))
                .sePuedeEditar(HOY));
        assertFalse(new Taller("Taller", HOY.minusDays(1), HOY.minusDays(5), 10, HOY.minusDays(30))
                .sePuedeEditar(HOY));
    }

    @Test
    void editarCambiaElNombreLasFechasYElCupo() {
        Taller taller = taller("Taller", INICIO, LIMITE, 10);
        LocalDate nuevoInicio = INICIO.plusDays(1);
        LocalDate nuevoLimite = LIMITE.plusDays(1);

        taller.editar("  Taller de Java  ", nuevoInicio, nuevoLimite, 5, 0, HOY);

        assertEquals("Taller de Java", taller.getNombre());
        assertEquals(nuevoInicio, taller.getFecha());
        assertEquals(nuevoLimite, taller.getFechaLimite());
        assertEquals(5, taller.getCupo());
    }

    @Test
    void editarAplicaLasReglasDelAlta() {
        Taller taller = taller("Taller", INICIO, LIMITE, 10);

        assertThrows(TallerException.class, () -> taller.editar("", INICIO, LIMITE, 10, 0, HOY));
        assertThrows(TallerException.class, () -> taller.editar("Taller", HOY, LIMITE, 10, 0, HOY));
        assertThrows(TallerException.class,
                () -> taller.editar("Taller", INICIO, INICIO.plusDays(1), 10, 0, HOY));
        assertThrows(TallerException.class, () -> taller.editar("Taller", INICIO, LIMITE, 0, 0, HOY));
        assertThrows(TallerException.class, () -> taller.editar("Taller", INICIO, LIMITE, 101, 0, HOY));
        assertThrows(TallerException.class,
                () -> taller.editar("a".repeat(101), INICIO, LIMITE, 10, 0, HOY));
    }

    @Test
    void noSeEditaUnTallerQueDejoDeSerEditable() {
        Taller taller = new Taller("Taller", HOY.minusDays(1), HOY.minusDays(5), 10,
                HOY.minusDays(30));

        assertThrows(InscripcionException.class,
                () -> taller.editar("Taller de Java", INICIO, LIMITE, 5, 0, HOY));
    }

    @Test
    void editarNoDejaElCupoPorDebajoDeLosVigentes() {
        Taller taller = taller("Taller", INICIO, LIMITE, 10);

        assertThrows(TallerException.class, () -> taller.editar("Taller", INICIO, LIMITE, 1, 2, HOY));

        taller.editar("Taller", INICIO, LIMITE, 2, 2, HOY);
        assertEquals(2, taller.getCupo());
    }

    @Test
    void editarNoReabreLaInscripcionCerrada() {
        Taller taller = taller("Taller", INICIO, LIMITE, 10);
        taller.cerrarInscripcion(HOY);

        taller.editar("Taller de Java", INICIO, LIMITE, 5, 0, HOY);

        assertFalse(taller.inscripcionAbierta(HOY));
    }
}
