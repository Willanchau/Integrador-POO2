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
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * UC-006 A5 sin mocks: varias ediciones simultáneas del mismo taller.
 * Exactamente una termina bien y las demás reciben una excepción de dominio
 * (ADR-003 y ADR-008), nunca una de Spring.
 */
@SpringBootTest
@Import(RelojFijo.class)
class UC006ConcurrenciaTest extends LimpiezaBase {

    private static final int HILOS = 8;

    private static final String MENSAJE_CONFLICTO = "El taller cambió y la edición no se guardó.";

    @Autowired
    private EdicionTallerService servicio;

    @Test
    @UseCase(id = "UC-006", scenario = "A5: El taller cambió durante la confirmación",
            businessRules = { "BR-002", "BR-004" })
    void soloUnaDeVariasEdicionesSimultaneasTerminaBien() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 3));
        CyclicBarrier salida = new CyclicBarrier(HILOS);
        ExecutorService pool = Executors.newFixedThreadPool(HILOS);
        List<Future<Throwable>> resultados = new ArrayList<>();
        try {
            for (int i = 0; i < HILOS; i++) {
                String nombre = "Taller de Java " + i;
                Callable<Throwable> tarea = () -> {
                    salida.await();
                    try {
                        servicio.editar(taller.getId(), nombre, DatosPrueba.FECHA_INICIO,
                                DatosPrueba.FECHA_LIMITE, 3);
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
                    assertEquals(MENSAJE_CONFLICTO, ex.getMessage());
                }
            }
            assertEquals(1, exitos, "Exactamente una edición debe concretarse");
            assertEquals(1, talleres.count());
        } finally {
            pool.shutdownNow();
        }
    }
}
