package edu.unam.talleres.repositorio;

import java.util.List;
import java.util.Optional;

import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

    long countByTallerAndEstado(Taller taller, EstadoInscripcion estado);

    boolean existsByTallerAndDocumentoAndEstado(Taller taller, String documento, EstadoInscripcion estado);

    List<Inscripcion> findByTallerAndEstadoOrderByIdAsc(Taller taller, EstadoInscripcion estado);

    List<Inscripcion> findByEstadoOrderByIdAsc(EstadoInscripcion estado);

    // ADR-009: el id del taller se obtiene sin cargar la inscripción, para bloquear el taller antes de leerla.
    @Query("select i.taller.id from Inscripcion i where i.id = :id")
    Optional<Long> buscarTallerId(@Param("id") Long id);
}
