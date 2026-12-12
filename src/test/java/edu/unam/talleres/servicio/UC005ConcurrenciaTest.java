package edu.unam.talleres.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * UC-005 A3 sin mocks: varios cierres simultáneos del mismo taller. Exactamente
 * uno termina bien y los demás reciben una excepción de dominio (ADR-003 y
 * ADR-008), nunca una de Spring.
 */
@SpringBootTest
@Import(RelojFijo.class)
class UC005ConcurrenciaTest extends LimpiezaBase {

    private static final int HILOS = 8;

    private static final String MENSAJE_YA_CERRADA = "La inscripción al taller ya está cerrada.";

    private static final String MENSAJE_CONFLICTO = "El taller cambió y la inscripción no se cerró.";

    @Autowired
    private CierreInscripcionService servicio;

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller cambió durante la confirmación",
            businessRules = { "BR-002", "BR-003" })
    void soloUnoDeVariosCierresSimultaneosTerminaBien() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        CyclicBarrier salida = new CyclicBarrier(HILOS);
        ExecutorService pool = Executors.newFixedThreadPool(HILOS);
        List<Future<Throwable>> resultados = new ArrayList<>();
        try {
            for (int i = 0; i < HILOS; i++) {
                Callable<Throwable> tarea = () -> {
                    salida.await();
                    try {
                        servicio.cerrar(taller.getId());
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
                    assertTrue(ex instanceof InscripcionException,
                            "Llegó una excepción que no es de dominio: " + ex);
                    assertTrue(MENSAJE_YA_CERRADA.equals(ex.getMessage())
                                    || MENSAJE_CONFLICTO.equals(ex.getMessage()),
                            "Mensaje inesperado: " + ex.getMessage());
                }
            }
            assertEquals(1, exitos, "Exactamente un cierre debe concretarse");
            assertFalse(talleres.findById(taller.getId()).orElseThrow()
                    .inscripcionAbierta(DatosPrueba.HOY));
            assertEquals(1, talleres.count());
        } finally {
            pool.shutdownNow();
        }
    }
}
