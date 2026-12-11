package edu.unam.talleres;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca una prueba con el caso de uso, el escenario y las reglas de negocio
 * que verifica. Vive en el paquete raíz para no mezclarse con las capas.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface UseCase {

    String id();

    String scenario() default "Main Success Scenario";

    String[] businessRules() default {};
}
