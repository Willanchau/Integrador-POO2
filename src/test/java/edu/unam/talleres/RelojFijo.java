package edu.unam.talleres;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Reemplaza el reloj de producción por uno fijo (ADR-010). Las reglas de fecha
 * se prueban siempre contra {@link DatosPrueba#HOY}, sin depender del día ni de
 * la zona de la máquina.
 */
@TestConfiguration
public class RelojFijo {

    @Bean
    @Primary
    public Clock relojDePrueba() {
        return Clock.fixed(DatosPrueba.HOY.atTime(12, 0).atZone(DatosPrueba.ZONA).toInstant(),
                DatosPrueba.ZONA);
    }
}
