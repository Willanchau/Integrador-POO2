# Use Case: Cerrar la inscripción de un taller

## Overview

**Use Case ID:** UC-005  
**Use Case Name:** Cerrar la inscripción de un taller  
**Primary Actor:** Bedel  
**Goal:** Cerrar anticipadamente la inscripción de un taller para que deje de aceptar inscriptos sin perder los que ya están vigentes  
**Trigger:** El bedel decide que un taller no reciba más inscripciones antes de su fecha límite de inscripción  
**Status:** Approved  

**Requirements:** [FR-005, NFR-001, NFR-002, NFR-003, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

_Ninguna — el bedel puede cerrar la inscripción de cualquier taller que la tenga abierta; cuando no hay ninguno, el sistema lo informa en A1._

## Main Success Scenario

1. El bedel solicita cerrar la inscripción de un taller.
2. El sistema muestra los talleres con la inscripción abierta.
3. El bedel elige el taller.
4. El bedel confirma el cierre.
5. El sistema verifica que el taller siga con la inscripción abierta.
6. El sistema cierra la inscripción del taller y confirma el cierre.

## Alternative Flows

### A1: No hay talleres con la inscripción abierta

**Trigger:** Ningún taller tiene la inscripción abierta cuando el bedel solicita el cierre (step 2)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres con la inscripción abierta.
2. Use case ends.

### A2: El taller ya no acepta inscripciones

**Trigger:** Al confirmar, el taller ya tiene la inscripción cerrada por el bedel o venció su fecha límite de inscripción (step 5)  
**Flow:**

1. El sistema muestra el mensaje «La inscripción al taller ya está cerrada.»
2. Use case ends.

### A3: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la elección y la confirmación y el cierre no puede decidirse sobre datos actualizados (step 6)  
**Flow:**

1. El sistema muestra el mensaje «El taller cambió y la inscripción no se cerró.»
2. Use case ends.

### A4: El bedel abandona el cierre

**Trigger:** El bedel decide no cerrar la inscripción (step 3)  
**Flow:**

1. El sistema descarta la elección.
2. Use case ends.

### A5: Falta elegir el taller

**Trigger:** El bedel confirma el cierre sin haber elegido un taller (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que hay que elegir un taller, sin perder los datos ingresados.
2. Use case continues at step 3.

## Postconditions

### Success Postconditions

- El taller queda con la inscripción cerrada.
- El taller deja de ofrecerse para inscribir y de aceptar inscripciones.
- Las inscripciones vigentes del taller se conservan sin cambios y siguen contando para el cupo.
- La fecha límite de inscripción del taller no cambia.

### Failure Postconditions

- La inscripción del taller sigue abierta.
- Las inscripciones vigentes del taller no se modifican.

## Business Rules

### BR-001: Datos obligatorios

El taller es obligatorio para cerrar la inscripción.

### BR-002: Solo se ofrece y se cierra un taller abierto

Solo se ofrecen para cerrar y solo se cierra la inscripción de un taller que todavía la tiene abierta. Un taller con la inscripción ya cerrada por el bedel o con la fecha límite de inscripción vencida no se puede cerrar de nuevo.

### BR-003: El cierre es inmediato y definitivo

Al cerrar la inscripción, el taller deja de ofrecerse para inscribir y de aceptar inscripciones en el acto. El cierre no se revierte y la fecha límite de inscripción no cambia.

### BR-004: El cierre no cancela inscripciones

Cerrar la inscripción no cancela las inscripciones vigentes del taller: se conservan como constancia y siguen contando para el cupo.
