package edu.unam.talleres.dto;

import java.time.LocalDate;

public record TallerEditable(Long id, String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo) {
}
