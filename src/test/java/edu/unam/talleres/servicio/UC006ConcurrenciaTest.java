package edu.unam.talleres.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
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
 * UC-006 A5 sin mocks: varias ediciones simultáneas del mismo taller. Lo que
 * llega al llamador es el éxito o {@link edu.unam.talleres.modelo.ConflictoConcurrenciaException},
 * nunca una excepción de Spring (ADR-003 y ADR-008), y el taller nunca queda
 * con una edición a medias.
 */
@SpringBootTest
@Import(RelojFijo.class)
class UC006ConcurrenciaTest extends LimpiezaBase {

    private static final int HILOS = 8;

    private static final int RONDAS_MAXIMAS = 5;

    private static final int CUPO_BASE = 10;

    private static final String MENSAJE_CONFLICTO = "El taller cambió y la edición no se guardó.";

    private static final LocalDate NUEVA_FECHA = DatosPrueba.HOY.plusDays(45);

    private static final LocalDate NUEVA_FECHA_LIMITE = DatosPrueba.HOY.plusDays(25);

    @Autowired
    private EdicionTallerService servicio;

    @Test
    @UseCase(id = "UC-006", scenario = "A5: El taller cambió durante la confirmación",
            businessRules = { "BR-001", "BR-002" })
    void elConflictoLlegaComoExcepcionDeDominioYNoSeGuardaUnaEdicionParcial() throws Exception {
        int conflictos = 0;
        for (int ronda = 0; ronda < RONDAS_MAXIMAS && conflictos == 0; ronda++) {
            conflictos = correrRonda(ronda);
        }
        assertTrue(conflictos >= 1,
                "La prueba debe provocar al menos un ConflictoConcurrenciaException");
    }

    /** Lanza HILOS ediciones a la vez y devuelve cuántas terminaron en conflicto. */
    private int correrRonda(int ronda) throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller simultáneo " + ronda, CUPO_BASE));
        CyclicBarrier salida = new CyclicBarrier(HILOS);
        ExecutorService pool = Executors.newFixedThreadPool(HILOS);
        List<Future<Throwable>> resultados = new ArrayList<>();
        try {
            for (int i = 0; i < HILOS; i++) {
                String nombre = "Taller " + ronda + " " + i;
                int cupo = CUPO_BASE + i;
                Callable<Throwable> tarea = () -> {
                    salida.await();
                    try {
                        servicio.editar(taller.getId(), nombre, NUEVA_FECHA, NUEVA_FECHA_LIMITE, cupo);
                        return null;
                    } catch (Throwable ex) {
                        return ex;
                    }
                };
                resultados.add(pool.submit(tarea));
            }
            int conflictos = 0;
            long exitos = 0;
            for (Future<Throwable> resultado : resultados) {
                Throwable ex = resultado.get();
                if (ex == null) {
                    exitos++;
                    continue;
                }
                assertTrue(ex instanceof InscripcionException,
                        "Llegó una excepción que no es de dominio: " + ex);
                assertEquals(MENSAJE_CONFLICTO, ex.getMessage());
                conflictos++;
            }
            assertTrue(exitos >= 1, "Al menos una edición debe concretarse");
            // Ninguna edición crea talleres: solo están los de las rondas anteriores y este.
            assertEquals(ronda + 1, talleres.count());

            // No se guarda una edición parcial: el taller coincide con una de las ediciones completas.
            Taller guardado = talleres.findById(taller.getId()).orElseThrow();
            int indice = guardado.getCupo() - CUPO_BASE;
            assertTrue(indice >= 0 && indice < HILOS, "Cupo inesperado: " + guardado.getCupo());
            assertEquals("Taller " + ronda + " " + indice, guardado.getNombre());
            assertEquals(NUEVA_FECHA, guardado.getFecha());
            assertEquals(NUEVA_FECHA_LIMITE, guardado.getFechaLimite());
            return conflictos;
        } finally {
            pool.shutdownNow();
        }
    }
}
