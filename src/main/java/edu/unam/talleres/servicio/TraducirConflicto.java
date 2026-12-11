package edu.unam.talleres.servicio;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Traduce un conflicto de concurrencia a ConflictoConcurrenciaException con este mensaje (ADR-008). */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TraducirConflicto {

    String value();
}
