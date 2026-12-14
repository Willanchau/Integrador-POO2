package edu.unam.talleres.dto;

import java.time.LocalDate;

/** Datos actuales de un taller que se puede editar (UC-006 paso 4). */
public record TallerEdicion(String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo) {
}
