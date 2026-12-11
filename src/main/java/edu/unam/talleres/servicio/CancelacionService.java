package edu.unam.talleres.servicio;

import java.util.List;

import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelacionService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    public CancelacionService(TallerRepository talleres, InscripcionRepository inscripciones) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
    }

    @Transactional(readOnly = true)
    public List<InscripcionOpcion> vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).stream()
                .map(inscripcion -> new InscripcionOpcion(inscripcion.getId(),
                        inscripcion.getTaller().getNombre(), inscripcion.getNombre(),
                        inscripcion.getDocumento()))
                .toList();
    }

    // UC-003 A1: si al confirmar la inscripción ya no está vigente por un conflicto (ADR-008).
    @TraducirConflicto("La inscripción ya no está vigente.")
    @Transactional
    public void cancelar(Long inscripcionId) {
        // ADR-009: primero se bloquea el taller (ADR-003) y recién después se lee la
        // inscripción, para que una cancelación concurrente no pase inadvertida.
        Long tallerId = inscripcionId == null ? null
                : inscripciones.buscarTallerId(inscripcionId).orElse(null);
        if (tallerId == null) {
            throw new InscripcionException("La inscripción ya no está vigente.");
        }
        talleres.buscarParaInscribir(tallerId);
        Inscripcion inscripcion = inscripciones.findById(inscripcionId)
                .orElseThrow(() -> new InscripcionException("La inscripción ya no está vigente."));
        inscripcion.cancelar();
        inscripciones.save(inscripcion);
        // UC-003 BR-003: el lugar vuelve al cupo; la disponibilidad sale de contar
        // las vigentes, sin contador almacenado.
    }
}
