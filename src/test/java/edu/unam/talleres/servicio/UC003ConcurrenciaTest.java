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
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * UC-003 BR-001 sin mocks (ADR-009): varias cancelaciones simultáneas de la
 * misma inscripción. Exactamente una termina bien; el resto recibe la
 * excepción de dominio, nunca una de Spring.
 */
@SpringBootTest
class UC003ConcurrenciaTest extends LimpiezaBase {

    private static final int HILOS = 8;

    @Autowired
    private CancelacionService servicio;

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente",
            businessRules = { "BR-001" })
    void soloUnaDeVariasCancelacionesSimultaneasTerminaBien() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));
        CyclicBarrier salida = new CyclicBarrier(HILOS);
        ExecutorService pool = Executors.newFixedThreadPool(HILOS);
        List<Future<Throwable>> resultados = new ArrayList<>();
        try {
            for (int i = 0; i < HILOS; i++) {
                Callable<Throwable> tarea = () -> {
                    salida.await();
                    try {
                        servicio.cancelar(inscripcion.getId());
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
                    assertTrue(ex instanceof InscripcionException || ex instanceof ConflictoConcurrenciaException,
                            "Llegó una excepción que no es de dominio: " + ex);
                    assertEquals("La inscripción ya no está vigente.", ex.getMessage());
                }
            }
            assertEquals(1, exitos, "Exactamente una cancelación debe concretarse");
            assertEquals(1, inscripciones.count());
            assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
        } finally {
            pool.shutdownNow();
        }
    }
}
