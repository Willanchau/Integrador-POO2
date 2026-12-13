package edu.unam.talleres.dto;

import java.util.List;

public record FormularioEdicionTaller(List<TallerOpcion> talleres, String tallerId, String nombre, String fecha,
        String fechaLimite, String cupo, boolean editando, String error, String mensaje) {

    public static FormularioEdicionTaller sinSeleccion(List<TallerOpcion> talleres, String mensaje) {
        return new FormularioEdicionTaller(talleres, "", "", "", "", "", false, null, mensaje);
    }

    public static FormularioEdicionTaller conError(List<TallerOpcion> talleres, String tallerId, String nombre,
            String fecha, String fechaLimite, String cupo, String error) {
        String id = texto(tallerId);
        return new FormularioEdicionTaller(talleres, id, texto(nombre), texto(fecha), texto(fechaLimite),
                texto(cupo), !id.isBlank(), error, null);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }
}
