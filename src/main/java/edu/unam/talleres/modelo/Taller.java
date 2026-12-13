package edu.unam.talleres.modelo;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Version;

@Entity
public class Taller {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "taller_seq")
    @SequenceGenerator(name = "taller_seq", sequenceName = "taller_seq", allocationSize = 1)
    private Long id;

    @Column(length = 100, nullable = false)
    private String nombre;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "fecha_limite", nullable = false)
    private LocalDate fechaLimite;

    @Column(nullable = false)
    private int cupo;

    @Column(name = "inscripcion_cerrada", nullable = false)
    private boolean inscripcionCerrada;

    @Version
    private long version;

    protected Taller() {
    }

    // UC-001 BR-003: el taller nace abierto; no existe otro estado.
    public Taller(String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo, LocalDate fechaAlta) {
        validarDatos(nombre, fecha, fechaLimite, cupo, fechaAlta);
        this.nombre = nombre.strip();
        this.fecha = fecha;
        this.fechaLimite = fechaLimite;
        this.cupo = cupo;
    }

    // UC-001 BR-001, BR-002, BR-004 y BR-005: reglas del alta, reutilizadas por UC-006 BR-002.
    private static void validarDatos(String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo,
            LocalDate fechaAlta) {
        // UC-001 BR-001: el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo son obligatorios.
        if (nombre == null || nombre.isBlank()) {
            throw new TallerException("El nombre es obligatorio.");
        }
        if (fecha == null) {
            throw new TallerException("La fecha de inicio es obligatoria.");
        }
        if (fechaLimite == null) {
            throw new TallerException("La fecha límite de inscripción es obligatoria.");
        }
        // UC-001 BR-004: el nombre del taller admite hasta cien caracteres.
        if (nombre.strip().length() > 100) {
            throw new TallerException("El nombre del taller admite hasta cien caracteres.");
        }
        // UC-001 BR-005: la fecha de inicio y la fecha límite son posteriores al alta, y la límite no es posterior a la de inicio.
        if (!fecha.isAfter(fechaAlta)) {
            throw new TallerException("La fecha de inicio debe ser posterior a la fecha actual.");
        }
        if (!fechaLimite.isAfter(fechaAlta) || fechaLimite.isAfter(fecha)) {
            throw new TallerException(
                    "La fecha límite de inscripción debe ser posterior a la fecha actual y no posterior a la fecha de inicio.");
        }
        // UC-001 BR-002: el cupo es un entero mayor que cero y menor o igual a cien.
        if (cupo < 1 || cupo > 100) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public int getCupo() {
        return cupo;
    }

    // UC-002 BR-005 y UC-005 BR-002: se acepta hasta la fecha límite inclusive y
    // mientras el bedel no haya cerrado la inscripción.
    public boolean inscripcionAbierta(LocalDate hoy) {
        return !inscripcionCerrada && !hoy.isAfter(fechaLimite);
    }

    // UC-006 BR-003: solo se ofrece un taller cuyas fechas todavía permiten cumplir las reglas del alta.
    public boolean sePuedeEditar(LocalDate hoy) {
        return fecha.isAfter(hoy) && fechaLimite.isAfter(hoy);
    }

    // UC-006 BR-002: la edición aplica las mismas reglas del alta contra la fecha del día.
    public void editar(String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo, LocalDate fechaEdicion,
            long vigentes) {
        validarDatos(nombre, fecha, fechaLimite, cupo, fechaEdicion);
        // UC-006 BR-004: el cupo no puede quedar por debajo de los inscriptos vigentes.
        if (cupo < vigentes) {
            throw new TallerException("El cupo no puede ser menor que la cantidad de inscriptos vigentes.");
        }
        // UC-006 BR-005: la edición no reabre la inscripción ni toca las inscripciones.
        this.nombre = nombre.strip();
        this.fecha = fecha;
        this.fechaLimite = fechaLimite;
        this.cupo = cupo;
    }

    // UC-005 BR-002: solo se cierra un taller que todavía tiene la inscripción abierta.
    public void cerrarInscripcion(LocalDate hoy) {
        if (!inscripcionAbierta(hoy)) {
            throw new InscripcionException("La inscripción al taller ya está cerrada.");
        }
        // UC-005 BR-003: el cierre es inmediato y definitivo.
        this.inscripcionCerrada = true;
    }

    public Inscripcion inscribir(String nombre, String documento, long vigentes, boolean duplicado) {
        // UC-002 BR-002: no se inscribe si las inscripciones vigentes ya cubren el cupo.
        if (vigentes >= this.cupo) {
            throw new InscripcionException("El taller ya no tiene lugar.");
        }
        // UC-002 BR-003: la misma persona no queda dos veces vigente en el mismo taller.
        if (duplicado) {
            throw new InscripcionException("La persona ya está inscripta en el taller.");
        }
        return new Inscripcion(this, nombre, documento);
    }
}
