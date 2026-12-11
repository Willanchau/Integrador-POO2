package edu.unam.talleres.modelo;

public class ConflictoConcurrenciaException extends InscripcionException {

    public ConflictoConcurrenciaException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }
}
