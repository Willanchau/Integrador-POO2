package edu.unam.talleres.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.RelojFijo;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.ConflictoConcurrenciaException;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * A4 de UC-002 sin mocks: muchas inscripciones simultáneas sobre el mismo
 * taller. Lo que llega al llamador es el éxito, una regla de dominio (cupo) o
 * {@link ConflictoConcurrenciaException}; nunca una excepción de Spring (ADR-008).
 */
@SpringBootTest
@Import(RelojFijo.class)
class UC002ConcurrenciaTest extends LimpiezaBase {

    private static final int HILOS = 20;
    private static final int CUPO = 10;
    private static final int RONDAS_MAXIMAS = 5;

    @Autowired
    private InscripcionService servicio;

    @Test
    @UseCase(id = "UC-002", scenario = "A4: El taller cambió durante la confirmación",
            businessRules = { "BR-002" })
    void elConflictoLlegaComoExcepcionDeDominioYLasVigentesNoSuperanElCupo() throws Exception {
        int conflictos = 0;
        for (int ronda = 0; ronda < RONDAS_MAXIMAS && conflictos == 0; ronda++) {
            conflictos = correrRonda(ronda);
        }
        assertTrue(conflictos >= 1,
                "La prueba debe provocar al menos un ConflictoConcurrenciaException");
    }

    /** Lanza HILOS inscripciones a la vez y devuelve cuántas terminaron en conflicto. */
    private int correrRonda(int ronda) throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java " + ronda, CUPO));
        CyclicBarrier salida = new CyclicBarrier(HILOS);
        ExecutorService pool = Executors.newFixedThreadPool(HILOS);
        List<Future<Throwable>> resultados = new ArrayList<>();
        try {
            for (int i = 0; i < HILOS; i++) {
                String documento = "2" + ronda + String.format("%06d", i);
                Callable<Throwable> tarea = () -> {
                    salida.await();
                    try {
                        servicio.inscribir(taller.getId(), "Persona " + documento, documento);
                        return null;
                    } catch (Throwable ex) {
                        return ex;
                    }
                };
                resultados.add(pool.submit(tarea));
            }
            int conflictos = 0;
            for (Future<Throwable> resultado : resultados) {
                Throwable ex = resultado.get();
                if (ex == null) {
                    continue;
                }
                assertTrue(ex instanceof InscripcionException,
                        "Llegó una excepción que no es de dominio: " + ex);
                if (ex instanceof ConflictoConcurrenciaException) {
                    conflictos++;
                    assertEquals("El taller cambió y la inscripción no quedó hecha.", ex.getMessage());
                }
            }
            long vigentes = inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE);
            assertTrue(vigentes <= CUPO, "Las vigentes (" + vigentes + ") superan el cupo " + CUPO);
            return conflictos;
        } finally {
            pool.shutdownNow();
        }
    }
}
