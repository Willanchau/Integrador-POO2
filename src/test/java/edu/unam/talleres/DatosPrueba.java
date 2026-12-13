package edu.unam.talleres;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;

/**
 * Datos comunes de las pruebas. La fecha actual es fija (ADR-010): las reglas
 * del alta y de la ventana de inscripción se prueban contra {@link #HOY} con un
 * reloj fijo, nunca contra el día real de la máquina.
 */
public final class DatosPrueba {

    public static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    public static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    /** Fecha actual de las pruebas. */
    public static final LocalDate HOY = LocalDate.of(2026, 12, 11);

    /** Último día en que el taller acepta inscripciones. */
    public static final LocalDate FECHA_LIMITE = HOY.plusDays(10);

    /** Fecha de inicio del taller. */
    public static final LocalDate FECHA_INICIO = HOY.plusDays(30);

    private DatosPrueba() {
    }

    public static String fecha(LocalDate fecha) {
        return FORMATO_FECHA.format(fecha);
    }

    public static String hoy() {
        return fecha(HOY);
    }

    public static String fechaInicio() {
        return fecha(FECHA_INICIO);
    }

    public static String fechaLimite() {
        return fecha(FECHA_LIMITE);
    }

    /** Taller con la inscripción abierta. */
    public static Taller taller(String nombre, int cupo) {
        return new Taller(nombre, FECHA_INICIO, FECHA_LIMITE, cupo, HOY);
    }

    /** Taller cuya fecha límite de inscripción ya pasó. */
    public static Taller tallerCerrado(String nombre, int cupo) {
        return new Taller(nombre, FECHA_INICIO, HOY.minusDays(1), cupo, HOY.minusDays(30));
    }

    /** Taller cuya fecha de inicio ya pasó. */
    public static Taller tallerComenzado(String nombre, int cupo) {
        return new Taller(nombre, HOY.minusDays(1), HOY.minusDays(5), cupo, HOY.minusDays(30));
    }

    /** Taller con la inscripción cerrada por el bedel antes de la fecha límite. */
    public static Taller tallerConInscripcionCerrada(String nombre, int cupo) {
        Taller taller = taller(nombre, cupo);
        taller.cerrarInscripcion(HOY);
        return taller;
    }

    public static Inscripcion inscripcion(Taller taller, String nombre, String documento) {
        return new Inscripcion(taller, nombre, documento);
    }

    public static Inscripcion inscripcionCancelada(Taller taller, String nombre, String documento) {
        Inscripcion inscripcion = new Inscripcion(taller, nombre, documento);
        inscripcion.cancelar();
        return inscripcion;
    }
}
