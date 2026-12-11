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
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.ConflictoConcurrenciaException;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * A4 de UC-002 sin mocks: varias inscripciones simultáneas sobre el mismo
 * taller. Lo que llega al llamador es el éxito o {@link ConflictoConcurrenciaException};
 * nunca una excepción de Spring (ADR-008).
 */
@SpringBootTest
class UC002ConcurrenciaTest extends LimpiezaBase {

    private static final int HILOS = 8;

    @Autowired
    private InscripcionService servicio;

    @Test
    @UseCase(id = "UC-002", scenario = "A4: El taller cambió durante la confirmación",
            businessRules = { "BR-002" })
    void elConflictoLlegaComoExcepcionDeDominioYNoSeCreaInscripcionDeMas() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", HILOS));
        CyclicBarrier salida = new CyclicBarrier(HILOS);
        ExecutorService pool = Executors.newFixedThreadPool(HILOS);
        List<Future<Throwable>> resultados = new ArrayList<>();
        try {
            for (int i = 0; i < HILOS; i++) {
                String documento = "1000000" + i;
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
            long exitos = 0;
            for (Future<Throwable> resultado : resultados) {
                Throwable ex = resultado.get();
                if (ex == null) {
                    exitos++;
                } else {
                    assertTrue(ex instanceof ConflictoConcurrenciaException,
                            "Llegó una excepción que no es de dominio: " + ex);
                    assertEquals("El taller cambió y la inscripción no quedó hecha.", ex.getMessage());
                }
            }
            assertTrue(exitos >= 1, "Al menos una inscripción debe concretarse");
            assertEquals(exitos, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
            assertEquals(exitos, inscripciones.count());
        } finally {
            pool.shutdownNow();
        }
    }
}
