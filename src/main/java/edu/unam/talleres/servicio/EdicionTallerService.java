package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import edu.unam.talleres.dto.TallerEdicion;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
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
        // UC-006 BR-003: solo se ofrecen los talleres que todavía admiten la edición.
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.findAllByOrderByIdAsc().stream()
                .filter(taller -> taller.sePuedeEditar(hoy))
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<TallerEdicion> taller(Long tallerId) {
        // UC-006 paso 4: se muestran el nombre, las fechas y el cupo actuales del taller elegido.
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.findById(tallerId)
                .filter(taller -> taller.sePuedeEditar(hoy))
                .map(taller -> new TallerEdicion(taller.getNombre(), taller.getFecha(), taller.getFechaLimite(),
                        taller.getCupo()));
    }

    // UC-006 A5: si el taller cambió entre la lectura y la confirmación (ADR-008).
    @TraducirConflicto("El taller cambió y la edición no se guardó.")
    @Transactional
    public void editar(Long tallerId, String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo) {
        // UC-006 BR-001: el taller es obligatorio.
        if (tallerId == null) {
            throw new InscripcionException("El taller es obligatorio.");
        }
        // ADR-003: toda escritura bloquea el taller con la versión antes de decidir.
        Taller taller = talleres.buscarParaInscribir(tallerId)
                .orElseThrow(() -> new InscripcionException("El taller elegido no es válido."));
        // UC-006 BR-004: el cupo se compara contra las inscripciones vigentes del taller.
        long vigentes = inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE);
        taller.editar(nombre, fecha, fechaLimite, cupo, vigentes, LocalDate.now(reloj));
        talleres.save(taller);
    }
}
