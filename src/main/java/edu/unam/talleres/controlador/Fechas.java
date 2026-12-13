package edu.unam.talleres.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import edu.unam.talleres.modelo.TallerException;

/** Lectura y escritura de los datos de los formularios de taller. */
final class Fechas {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Fechas() {
    }

    static LocalDate leer(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            throw new TallerException(campo + " es obligatoria.");
        }
        try {
            return LocalDate.parse(texto.strip(), FORMATO);
        } catch (DateTimeParseException ex) {
            throw new TallerException(campo + " se carga con formato dd/mm/aaaa.");
        }
    }

    static String texto(LocalDate fecha) {
        return FORMATO.format(fecha);
    }

    static int leerCupo(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new TallerException("El cupo es obligatorio.");
        }
        try {
            return Integer.parseInt(texto.strip());
        } catch (NumberFormatException ex) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
    }

    static Long leerTaller(String texto) {
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException | NullPointerException ex) {
            throw new TallerException("El taller es obligatorio.");
        }
    }
}
