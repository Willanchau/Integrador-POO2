package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CierreInscripcionService {

    private final TallerRepository talleres;

    private final Clock reloj;

    public CierreInscripcionService(TallerRepository talleres, Clock reloj) {
        this.talleres = talleres;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> abiertos() {
        // UC-005 BR-003: solo se ofrecen los talleres que todavía aceptan inscripciones.
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.findAllByOrderByIdAsc().stream()
                .filter(taller -> taller.inscripcionAbierta(hoy))
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    @TraducirConflicto("El taller cambió y la inscripción no se cerró.")
    @Transactional
    public void cerrar(Long tallerId) {
        // UC-005 BR-001: el taller es obligatorio.
        if (tallerId == null) {
            throw new InscripcionException("El taller es obligatorio.");
        }
        // ADR-003: toda escritura bloquea el taller con la versión antes de decidir.
        Taller taller = talleres.buscarParaInscribir(tallerId)
                .orElseThrow(() -> new InscripcionException("El taller elegido no es válido."));
        taller.cerrarInscripcion(LocalDate.now(reloj));
        // UC-005 BR-004: el cierre no toca las inscripciones vigentes.
        talleres.save(taller);
    }
}
