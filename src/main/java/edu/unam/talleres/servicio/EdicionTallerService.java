package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import edu.unam.talleres.dto.TallerEditable;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdicionTallerService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    private final Clock reloj;

    public EdicionTallerService(TallerRepository talleres, InscripcionRepository inscripciones, Clock reloj) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> editables() {
        LocalDate hoy = LocalDate.now(reloj);
        // UC-006 BR-003: solo se ofrecen los talleres que pueden guardarse sin romper las reglas del alta.
        return talleres.findAllByOrderByIdAsc().stream()
                .filter(taller -> taller.sePuedeEditar(hoy))
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<TallerEditable> buscarParaEditar(Long tallerId) {
        if (tallerId == null) {
            return Optional.empty();
        }
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.findById(tallerId)
                .filter(taller -> taller.sePuedeEditar(hoy))
                .map(taller -> new TallerEditable(taller.getId(), taller.getNombre(), taller.getFecha(),
                        taller.getFechaLimite(), taller.getCupo()));
    }

    @TraducirConflicto("El taller cambió y la edición no se guardó.")
    @Transactional
    public void editar(Long tallerId, String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo) {
        // UC-006 BR-001: el taller es obligatorio.
        if (tallerId == null) {
            throw new TallerException("El taller es obligatorio.");
        }
        // ADR-003: toda escritura bloquea el taller con la versión antes de decidir.
        LocalDate hoy = LocalDate.now(reloj);
        // UC-006 BR-003: solo se guarda un taller que sigue cumpliendo las condiciones para editar.
        Taller taller = talleres.buscarParaInscribir(tallerId)
                .filter(editables -> editables.sePuedeEditar(hoy))
                .orElseThrow(() -> new TallerException("El taller elegido no es válido."));
        long vigentes = inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE);
        taller.editar(nombre, fecha, fechaLimite, cupo, hoy, vigentes);
        talleres.save(taller);
    }
}
