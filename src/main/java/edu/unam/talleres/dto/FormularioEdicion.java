package edu.unam.talleres.dto;

import java.util.List;

public record FormularioEdicion(List<TallerOpcion> talleres, String tallerId, String nombre, String fecha,
        String fechaLimite, String cupo, boolean editando, String error, String mensaje) {

    public static FormularioEdicion seleccion(List<TallerOpcion> talleres, String error, String mensaje) {
        return new FormularioEdicion(talleres, "", "", "", "", "", false, error, mensaje);
    }

    public static FormularioEdicion conError(List<TallerOpcion> talleres, String tallerId, String nombre,
            String fecha, String fechaLimite, String cupo, String error) {
        return new FormularioEdicion(talleres, tallerId == null ? "" : tallerId, nombre, fecha, fechaLimite, cupo,
                true, error, null);
    }
}
