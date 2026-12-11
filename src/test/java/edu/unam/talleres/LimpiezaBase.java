package edu.unam.talleres;

import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Limpia la base compartida antes de cada prueba. El orden importa: primero
 * las inscripciones y después los talleres, porque la clave foránea apunta al
 * taller.
 */
public abstract class LimpiezaBase {

    @Autowired
    protected InscripcionRepository inscripciones;

    @Autowired
    protected TallerRepository talleres;

    @BeforeEach
    void limpiarDatos() {
        inscripciones.deleteAll();
        talleres.deleteAll();
    }
}
