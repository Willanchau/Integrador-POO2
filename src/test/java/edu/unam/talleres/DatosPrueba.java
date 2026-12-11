package edu.unam.talleres;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;

/**
 * Datos comunes de las pruebas. Las fechas son relativas a hoy para que las
 * reglas del alta (fecha posterior a la actual) sigan siendo válidas.
 */
public final class DatosPrueba {

    public static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    public static final LocalDate FECHA_FUTURA = LocalDate.now().plusDays(30);

    private DatosPrueba() {
    }

    public static String fecha(LocalDate fecha) {
        return FORMATO_FECHA.format(fecha);
    }

    public static String fechaFutura() {
        return fecha(FECHA_FUTURA);
    }

    public static Taller taller(String nombre, int cupo) {
        return new Taller(nombre, FECHA_FUTURA, cupo);
    }

    public static Taller taller(String nombre, LocalDate fecha, int cupo) {
        return new Taller(nombre, fecha, cupo);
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
