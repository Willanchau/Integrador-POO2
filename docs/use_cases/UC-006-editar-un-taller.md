# Use Case: Editar un taller

## Overview

**Use Case ID:** UC-006  
**Use Case Name:** Editar un taller  
**Primary Actor:** Bedel  
**Goal:** Corregir el nombre, las fechas o el cupo de un taller para que quede actualizado sin romper las reglas del alta ni dejar el cupo por debajo de los inscriptos vigentes  
**Trigger:** El bedel advierte un dato equivocado en un taller de extensión  
**Status:** Approved  

**Requirements:** [FR-006, NFR-001, NFR-002, NFR-003, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

_Ninguna — el bedel puede corregir cualquier taller que todavía admita la edición; las condiciones se evalúan dentro del caso de uso, en los pasos 2 y 7._

## Main Success Scenario

1. El bedel solicita editar un taller.
2. El sistema muestra los talleres que se pueden editar.
3. El bedel elige el taller.
4. El sistema muestra el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo actuales del taller.
5. El bedel corrige el nombre, la fecha de inicio, la fecha límite de inscripción o el cupo.
6. El bedel confirma la edición.
7. El sistema verifica que el taller siga siendo editable, que los datos cumplan las reglas del alta y que el cupo no quede por debajo de los inscriptos vigentes.
8. El sistema guarda los cambios y confirma que la edición se realizó.

## Alternative Flows

### A1: No hay talleres para editar

**Trigger:** Ningún taller admite correcciones cuando el bedel solicita editar (step 2)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres para editar.
2. Use case ends.

### A2: Datos faltantes o inválidos

**Trigger:** Falta un dato obligatorio o algún dato no cumple las reglas del alta (step 7)  
**Flow:**

1. El sistema muestra un mensaje en español que indica qué dato falta o qué regla no se cumple, sin perder los datos ingresados.
2. Use case continues at step 5.

### A3: El cupo queda por debajo de los inscriptos vigentes

**Trigger:** El cupo ingresado es menor que la cantidad de inscriptos vigentes del taller (step 7)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el cupo no puede ser menor que la cantidad de inscriptos vigentes, sin perder los datos ingresados.
2. Use case continues at step 5.

### A4: El taller dejó de ser editable

**Trigger:** Al confirmar, la fecha de inicio o la fecha límite de inscripción del taller ya no son posteriores a la fecha actual (step 7)  
**Flow:**

1. El sistema muestra el mensaje «El taller elegido no es válido.»
2. Use case ends.

### A5: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la lectura de sus datos y la confirmación de la edición (step 8)  
**Flow:**

1. El sistema muestra el mensaje «El taller cambió y la edición no se guardó.»
2. Use case ends.

### A6: El bedel abandona la edición

**Trigger:** El bedel decide no guardar los cambios (step 5)  
**Flow:**

1. El sistema descarta los cambios ingresados.
2. Use case ends.

## Postconditions

### Success Postconditions

- El taller conserva su identidad y sus inscripciones.
- El taller queda con el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo corregidos.
- El cupo del taller no queda por debajo de la cantidad de inscriptos vigentes.
- El estado de la inscripción del taller no cambia: si estaba cerrada, sigue cerrada, y si estaba abierta, sigue abierta.

### Failure Postconditions

- El taller conserva los datos que tenía antes de la edición.
- Las inscripciones del taller no se modifican.
- Ningún otro taller se modifica.
- No se guarda una edición parcial.

## Business Rules

### BR-001: Datos obligatorios

El taller, el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo son obligatorios para editar un taller.

### BR-002: Reglas del alta

Al guardar la edición se aplican las reglas de UC-001 BR-004, UC-001 BR-002 y UC-001 BR-005: el nombre del taller admite hasta cien caracteres, el cupo es un entero mayor que cero y menor o igual que cien, y la fecha de inicio y la fecha límite de inscripción deben ser posteriores a la fecha actual, con la límite no posterior a la de inicio. Las comparaciones se hacen contra la fecha del día en que el bedel confirma la edición y las fechas se ingresan con formato dd/mm/aaaa.

### BR-003: Solo se ofrecen los talleres editables

Se ofrecen para editar los talleres cuya fecha de inicio y cuya fecha límite de inscripción son posteriores a la fecha actual, porque son los únicos que pueden guardarse sin romper las reglas del alta. Un taller que ya comenzó o cuya fecha límite de inscripción venció no se ofrece y tampoco se guarda si deja de cumplir esas condiciones al confirmar.

### BR-004: El cupo no queda por debajo de los inscriptos vigentes

El cupo ingresado no puede ser menor que la cantidad de inscriptos vigentes del taller. Un cupo igual a la cantidad de inscriptos vigentes es válido.

### BR-005: La edición conserva las inscripciones y el cierre

Editar el nombre, las fechas o el cupo no modifica las inscripciones del taller ni reabre una inscripción cerrada por el bedel. La edición no depende del estado de la inscripción: un taller con la inscripción cerrada por el bedel se puede editar y sigue cerrado después de guardar, y un taller con la inscripción abierta sigue abierto.
