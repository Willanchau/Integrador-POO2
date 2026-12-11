package edu.unam.talleres.servicio;

import edu.unam.talleres.modelo.ConflictoConcurrenciaException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Component;

// ADR-008: se ejecuta por fuera de la transacción, para ver la falla del commit.
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 100)
public class TraducirConflictoAspect {

    @Around("@annotation(traducir)")
    public Object traducir(ProceedingJoinPoint punto, TraducirConflicto traducir) throws Throwable {
        try {
            return punto.proceed();
        } catch (ConcurrencyFailureException ex) {
            throw new ConflictoConcurrenciaException(traducir.value(), ex);
        }
    }
}
