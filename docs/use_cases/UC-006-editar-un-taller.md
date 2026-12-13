# Use Case: Editar un taller

## Overview

**Use Case ID:** UC-006  
**Use Case Name:** Editar un taller  
**Primary Actor:** Bedel  
**Goal:** Corregir el nombre, las fechas o el cupo de un taller para que quede actualizado sin romper las reglas del alta  
**Trigger:** El bedel detecta un dato equivocado en un taller que todavía puede editar  
**Status:** Approved  

**Requirements:** [FR-006, NFR-001, NFR-002, NFR-003, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

_Ninguna — el bedel puede editar cualquier taller que todavía admita correcciones; cuando no hay ninguno, el sistema lo informa en A1._

## Main Success Scenario

1. El bedel solicita editar un taller.
2. El sistema muestra los talleres que se pueden editar.
3. El bedel elige el taller.
4. El sistema muestra los datos actuales del taller.
5. El bedel corrige el nombre, la fecha de inicio, la fecha límite de inscripción o el cupo y confirma.
6. El sistema verifica que los datos cumplan las reglas del alta y que el cupo no quede por debajo de los inscriptos vigentes.
7. El sistema guarda los cambios y confirma que la edición se realizó.

## Alternative Flows

### A1: No hay talleres para editar

**Trigger:** Ningún taller admite correcciones cuando el bedel solicita editar (step 2)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres para editar.
2. Use case ends.

### A2: Datos faltantes o inválidos

**Trigger:** Falta un dato obligatorio o algún dato no cumple las reglas del alta (step 6)  
**Flow:**

1. El sistema muestra un mensaje en español que indica qué dato falta o qué regla no se cumple, sin perder los datos ingresados.
2. Use case continues at step 5.

### A3: El cupo queda por debajo de los inscriptos vigentes

**Trigger:** El cupo ingresado es menor que la cantidad de inscriptos vigentes del taller (step 6)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el cupo no puede ser menor que la cantidad de inscriptos vigentes, sin perder los datos ingresados.
2. Use case continues at step 5.

### A4: El taller elegido ya no está disponible

**Trigger:** El taller indicado ya no existe o dejó de cumplir las condiciones para editar cuando el bedel confirma la edición (step 6)  
**Flow:**

1. El sistema muestra el mensaje «El taller elegido no es válido.»
2. Use case ends.

### A5: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la lectura de sus datos y la confirmación de la edición (step 7)  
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
- El taller queda con el nombre, las fechas y el cupo corregidos.
- El estado de la inscripción del taller no cambia: si estaba cerrada, sigue cerrada.

### Failure Postconditions

- El taller conserva los datos que tenía antes de la edición.
- Las inscripciones del taller no se modifican.
- No se guarda una edición parcial.

## Business Rules

### BR-001: Datos obligatorios

El taller, el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo son obligatorios para editar un taller.

### BR-002: Reglas del alta

Al guardar la edición se aplican las reglas de UC-001 BR-002, UC-001 BR-004 y UC-001 BR-005: el nombre admite hasta cien caracteres, el cupo es un entero entre uno y cien, y las fechas deben ser posteriores a la fecha actual y la límite no posterior a la de inicio. Las comparaciones se hacen contra la fecha del día en que el bedel confirma la edición y las fechas se ingresan con formato dd/mm/aaaa.

### BR-003: Solo se ofrecen los talleres editables

Se ofrecen para editar los talleres cuya fecha de inicio y cuya fecha límite de inscripción son posteriores a la fecha actual, porque son los únicos que pueden guardarse sin romper las reglas del alta. Un taller que ya comenzó o cuya fecha límite venció no se ofrece y tampoco se guarda si deja de cumplir esas condiciones al confirmar.

### BR-004: El cupo no queda por debajo de los inscriptos vigentes

El cupo ingresado no puede ser menor que la cantidad de inscriptos vigentes del taller. Un cupo igual a la cantidad de inscriptos vigentes es válido.

### BR-005: La edición conserva las inscripciones y el cierre

Editar el nombre, las fechas o el cupo no modifica las inscripciones del taller ni reabre una inscripción cerrada por el bedel. Un taller con la inscripción cerrada sigue cerrado después de la edición.
