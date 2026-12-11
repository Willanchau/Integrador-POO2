package edu.unam.talleres.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import edu.unam.talleres.DatosPrueba;
import edu.unam.talleres.LimpiezaBase;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.ConflictoConcurrenciaException;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PostLoadEvent;
import org.hibernate.event.spi.PostLoadEventListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * UC-003 BR-001 sin mocks (ADR-009). Dos escenarios:
 * <ul>
 * <li>determinista: B se frena justo después de leer la inscripción, A cancela
 * y confirma, y recién entonces se libera B;</li>
 * <li>varias cancelaciones simultáneas de la misma inscripción.</li>
 * </ul>
 * En ambos exactamente una termina bien y el resto recibe una excepción de
 * dominio, nunca una de Spring.
 */
@SpringBootTest
class UC003ConcurrenciaTest extends LimpiezaBase {

    private static final int HILOS = 8;

    private static final String MENSAJE_A1 = "La inscripción ya no está vigente.";

    /** Control del hilo marcado; los demás hilos ven {@code null} y no se frenan. */
    private static final ThreadLocal<Freno> FRENO = new ThreadLocal<>();

    /** Fábricas que ya tienen el listener (el registro de Hibernate no permite quitarlo). */
    private static final Set<EntityManagerFactory> REGISTRADAS =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private static final long ESPERA_SEGUNDOS = 20;

    @Autowired
    private CancelacionService servicio;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void registrarListener() {
        synchronized (REGISTRADAS) {
            if (REGISTRADAS.add(entityManagerFactory)) {
                EventListenerRegistry registro = entityManagerFactory.unwrap(SessionFactoryImplementor.class)
                        .getServiceRegistry().getService(EventListenerRegistry.class);
                registro.appendListeners(EventType.POST_LOAD, (PostLoadEventListener) FrenoPostLoad::alCargar);
            }
        }
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente",
            businessRules = { "BR-001" })
    void laCancelacionFrenadaTrasLeerLaInscripcionRecibeElConflicto() throws Exception {
        Taller taller = talleres.save(DatosPrueba.taller("Taller de Java", 2));
        Inscripcion inscripcion = inscripciones.save(DatosPrueba.inscripcion(taller, "Ana", "12345678"));
        Freno freno = new Freno();
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            // B: hilo marcado; se frena después de cargar la inscripción.
            Future<Throwable> b = pool.submit(() -> {
                FRENO.set(freno);
                try {
                    servicio.cancelar(inscripcion.getId());
                    return null;
                } catch (Throwable ex) {
                    return ex;
                } finally {
                    FRENO.remove();
                }
            });
            assertTrue(freno.cargada.await(ESPERA_SEGUNDOS, TimeUnit.SECONDS),
                    "B no llegó a cargar la inscripción");

            // A: cancela la misma inscripción y confirma mientras B está frenada.
            Throwable errorA = null;
            try {
                servicio.cancelar(inscripcion.getId());
            } catch (Throwable ex) {
                errorA = ex;
            }
            freno.liberar.countDown();
            Throwable errorB = b.get(ESPERA_SEGUNDOS, TimeUnit.SECONDS);

            assertNull(errorA, "A debía terminar bien: " + errorA);
            assertInstanceOf(ConflictoConcurrenciaException.class, errorB,
                    "B debía recibir el conflicto de dominio: " + errorB);
            assertEquals(MENSAJE_A1, errorB.getMessage());
            assertEquals(1, inscripciones.count());
            assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
        } finally {
            freno.liberar.countDown();
            pool.shutdownNow();
        }
    }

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
                    assertEquals(MENSAJE_A1, ex.getMessage());
                }
            }
            assertEquals(1, exitos, "Exactamente una cancelación debe concretarse");
            assertEquals(1, inscripciones.count());
            assertEquals(1, inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size());
        } finally {
            pool.shutdownNow();
        }
    }

    /** Las dos señales de la operación B: «ya cargué la inscripción» y «seguí». */
    private static final class Freno {

        final CountDownLatch cargada = new CountDownLatch(1);

        final CountDownLatch liberar = new CountDownLatch(1);

        private boolean usado;
    }

    private static final class FrenoPostLoad {

        static void alCargar(PostLoadEvent evento) {
            Freno freno = FRENO.get();
            if (freno == null || freno.usado || !(evento.getEntity() instanceof Inscripcion)) {
                return;
            }
            freno.usado = true;
            freno.cargada.countDown();
            try {
                if (!freno.liberar.await(ESPERA_SEGUNDOS, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Nadie liberó a B");
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(ex);
            }
        }
    }
}
