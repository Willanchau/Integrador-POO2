package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class InscripcionTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 11);

    private static final LocalDate LIMITE = HOY.plusDays(10);

    private static final LocalDate INICIO = HOY.plusDays(30);

    private Taller taller() {
        return new Taller("Taller", INICIO, LIMITE, 10, HOY);
    }

    @Test
    void noSePuedeCrearSinTaller() {
        assertThrows(InscripcionException.class,
                () -> new Inscripcion(null, "Ana", "12345678"));
    }

    @Test
    void noSePuedeCrearSinNombre() {
        assertThrows(InscripcionException.class,
                () -> new Inscripcion(taller(), null, "12345678"));
        assertThrows(InscripcionException.class,
                () -> new Inscripcion(taller(), "   ", "12345678"));
    }

    @Test
    void noSePuedeCrearSinDocumento() {
        assertThrows(InscripcionException.class,
                () -> new Inscripcion(taller(), "Ana", null));
        assertThrows(InscripcionException.class,
                () -> new Inscripcion(taller(), "Ana", "   "));
    }

    @Test
    void guardaNombreYDocumentoSinEspaciosExtremos() {
        Inscripcion inscripcion = new Inscripcion(taller(), "  Ana  ", "  12345678  ");

        assertEquals("Ana", inscripcion.getNombre());
        assertEquals("12345678", inscripcion.getDocumento());
    }

    @Test
    void conservaElTallerAlQuePertenece() {
        Taller taller = taller();

        Inscripcion inscripcion = new Inscripcion(taller, "Ana", "12345678");

        assertSame(taller, inscripcion.getTaller());
    }

    @Test
    void unaInscripcionNuevaSePuedeCancelar() {
        Inscripcion inscripcion = new Inscripcion(taller(), "Ana", "12345678");

        assertDoesNotThrow(inscripcion::cancelar);
    }

    @Test
    void unaInscripcionCanceladaNoSePuedeCancelarDeNuevo() {
        Inscripcion inscripcion = new Inscripcion(taller(), "Ana", "12345678");
        inscripcion.cancelar();

        assertThrows(InscripcionException.class, inscripcion::cancelar);
    }
}
