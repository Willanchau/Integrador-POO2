# Use Case: Dar de alta un taller

## Overview

**Use Case ID:** UC-001  
**Use Case Name:** Dar de alta un taller  
**Primary Actor:** Bedel  
**Goal:** Dar de alta un taller abierto, con su ventana de inscripción, para que los participantes puedan inscribirse  
**Trigger:** El bedel decide ofrecer un nuevo taller de extensión  
**Status:** Approved  

**Requirements:** [FR-001, NFR-001, NFR-002, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

_Ninguna — el bedel puede dar de alta un taller en cualquier momento._

## Main Success Scenario

1. El bedel solicita dar de alta un taller.
2. El sistema muestra el formulario de alta con el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo.
3. El bedel ingresa el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo del taller.
4. El bedel confirma el alta.
5. El sistema verifica que los datos cumplan las reglas del alta.
6. El sistema da de alta el taller abierto y confirma que el alta se realizó.

## Alternative Flows

### A1: Datos faltantes o inválidos

**Trigger:** Falta un dato obligatorio o algún dato no cumple las reglas del alta (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica qué dato falta o qué regla no se cumple, sin perder los datos ingresados.
2. Use case continues at step 3.

### A2: El bedel abandona el alta

**Trigger:** El bedel decide no dar de alta el taller (step 3)  
**Flow:**

1. El sistema descarta los datos ingresados.
2. Use case ends.

## Postconditions

### Success Postconditions

- El taller queda dado de alta con su nombre, fecha de inicio, fecha límite de inscripción y cupo.
- El taller nace abierto y recibe inscripciones desde el alta y hasta su fecha límite de inscripción inclusive.

### Failure Postconditions

- No se crea ningún taller.
- Los talleres ya existentes no se modifican.

## Business Rules

### BR-001: Datos obligatorios

El nombre, la fecha de inicio, la fecha límite de inscripción y el cupo son obligatorios para dar de alta un taller.

### BR-002: Cupo

El cupo es un número entero mayor que cero y menor o igual a cien.

### BR-003: El taller nace abierto

Todo taller dado de alta nace abierto: recibe inscripciones desde el alta y hasta su fecha límite de inscripción inclusive.

### BR-004: Nombre del taller

El nombre del taller admite hasta cien caracteres.

### BR-005: Fechas del taller

La fecha de inicio debe ser posterior a la fecha actual. La fecha límite de inscripción debe ser posterior a la fecha actual y no posterior a la fecha de inicio. Las comparaciones se hacen contra la fecha del día en que el bedel confirma el alta. Las fechas se ingresan con formato dd/mm/aaaa.
