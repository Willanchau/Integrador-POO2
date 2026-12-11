package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class TallerTest {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    @Test
    void noSePuedeCrearSinNombre() {
        assertThrows(TallerException.class, () -> new Taller(null, MANANA, 10));
        assertThrows(TallerException.class, () -> new Taller("   ", MANANA, 10));
    }

    @Test
    void noSePuedeCrearSinFecha() {
        assertThrows(TallerException.class, () -> new Taller("Taller", null, 10));
    }

    @Test
    void laFechaDebeSerPosteriorALaFechaActual() {
        assertThrows(TallerException.class, () -> new Taller("Taller", LocalDate.now(), 10));
        assertThrows(TallerException.class, () -> new Taller("Taller", LocalDate.now().minusDays(1), 10));
    }

    @Test
    void aceptaUnaFechaFutura() {
        Taller taller = new Taller("Taller", MANANA, 10);
        assertEquals("Taller", taller.getNombre());
    }

    @Test
    void elCupoDebeEstarEntreUnoYCien() {
        assertThrows(TallerException.class, () -> new Taller("Taller", MANANA, 0));
        assertThrows(TallerException.class, () -> new Taller("Taller", MANANA, -1));
        assertThrows(TallerException.class, () -> new Taller("Taller", MANANA, 101));

        assertEquals("Taller", new Taller("Taller", MANANA, 1).getNombre());
        assertEquals("Taller", new Taller("Taller", MANANA, 100).getNombre());
    }

    @Test
    void elNombreSeGuardaSinEspaciosExtremos() {
        Taller taller = new Taller("  Taller de Java  ", MANANA, 10);
        assertEquals("Taller de Java", taller.getNombre());
    }

    @Test
    void inscribirDevuelveUnaInscripcionDelTaller() {
        Taller taller = new Taller("Taller", MANANA, 2);

        Inscripcion inscripcion = taller.inscribir("Ana", "12345678", 0, false);

        assertEquals("Ana", inscripcion.getNombre());
        assertEquals("12345678", inscripcion.getDocumento());
        assertSame(taller, inscripcion.getTaller());
    }

    @Test
    void noSeInscribeSiElCupoEstaCompleto() {
        Taller taller = new Taller("Taller", MANANA, 1);

        assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 1, false));
    }

    @Test
    void seInscribeEnElUltimoLugarDisponible() {
        Taller taller = new Taller("Taller", MANANA, 2);

        Inscripcion inscripcion = taller.inscribir("Ana", "12345678", 1, false);

        assertEquals("Ana", inscripcion.getNombre());
    }

    @Test
    void noSeInscribeSiLaPersonaYaEstaVigente() {
        Taller taller = new Taller("Taller", MANANA, 10);

        assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 0, true));
    }
}
