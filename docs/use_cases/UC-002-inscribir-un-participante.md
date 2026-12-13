# Use Case: Inscribir un participante

## Overview

**Use Case ID:** UC-002  
**Use Case Name:** Inscribir un participante  
**Primary Actor:** Bedel  
**Goal:** Inscribir a un participante en un taller con la inscripción abierta y con lugar para que quede como inscripto vigente  
**Trigger:** Un participante pide inscribirse en un taller de extensión  
**Status:** Approved  

**Requirements:** [FR-002, FR-007, NFR-001, NFR-002, NFR-003, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

_Ninguna — las condiciones para inscribir (inscripción abierta, lugar en el cupo y documento sin otra inscripción vigente) se evalúan dentro del caso de uso, en los pasos 5 y 6._

## Main Success Scenario

1. El bedel solicita inscribir un participante.
2. El sistema muestra el formulario de inscripción con los talleres que tienen la inscripción abierta.
3. El bedel elige el taller e ingresa el nombre y el documento del participante.
4. El bedel confirma la inscripción.
5. El sistema verifica que el taller, el nombre y el documento estén completos y dentro de la longitud admitida.
6. El sistema verifica que el taller siga con la inscripción abierta, que quede lugar en el cupo y que el documento no tenga otra inscripción vigente en el taller.
7. El sistema crea la inscripción en estado vigente y muestra la confirmación de que el participante quedó inscripto.

## Alternative Flows

### A1: Datos faltantes o inválidos

**Trigger:** Falta el taller, el nombre o el documento, el taller elegido no existe, o el nombre o el documento superan la longitud admitida (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica qué dato falta o es inválido, sin perder los datos ingresados.
2. Use case continues at step 3.

### A2: Cupo completo

**Trigger:** Las inscripciones vigentes ya cubren el cupo del taller (step 6)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller ya no tiene lugar, sin perder los datos ingresados.
2. Use case ends.

### A3: Documento ya inscripto

**Trigger:** El documento ya tiene una inscripción vigente en el taller (step 6)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la persona ya está inscripta en el taller, sin perder los datos ingresados.
2. Use case ends.

### A4: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la elección y la confirmación y la inscripción no puede decidirse sobre datos actualizados (step 7)  
**Flow:**

1. El sistema muestra el mensaje «El taller cambió y la inscripción no quedó hecha.» sin perder los datos ingresados.
2. Use case ends.

### A5: El bedel abandona la inscripción

**Trigger:** El bedel decide no inscribir al participante (step 3)  
**Flow:**

1. El sistema descarta los datos ingresados.
2. Use case ends.

### A6: No hay talleres con la inscripción abierta

**Trigger:** Ningún taller tiene la inscripción abierta cuando el bedel solicita inscribir (step 2)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres con la inscripción abierta.
2. Use case ends.

### A7: La inscripción al taller está cerrada

**Trigger:** La fecha límite de inscripción del taller elegido ya pasó o el bedel cerró la inscripción antes al confirmar (step 6)  
**Flow:**

1. El sistema muestra el mensaje «La inscripción al taller está cerrada.» sin perder los datos ingresados.
2. Use case ends.

## Postconditions

### Success Postconditions

- El participante queda como inscripto vigente en el taller elegido, con su nombre y documento.
- El taller cuenta con una inscripción vigente más y sus inscripciones vigentes no superan el cupo.

### Failure Postconditions

- No se crea ninguna inscripción.
- Ninguna inscripción existente cambia de estado.
- El cupo disponible del taller no cambia.
- El taller no se modifica.

## Business Rules

### BR-001: Datos obligatorios

El taller, el nombre y el documento son obligatorios para inscribir un participante. El taller debe existir y figurar entre los talleres ofrecidos para inscribir.

### BR-002: Cupo

No se inscribe si las inscripciones vigentes ya cubren el cupo del taller. El cupo cuenta solo las inscripciones vigentes: una inscripción cancelada no ocupa lugar.

### BR-003: Sin duplicados

La misma persona no queda dos veces vigente en el mismo taller. La persona se reconoce por el documento. El mismo documento puede quedar vigente en talleres distintos y puede volver a inscribirse en un taller donde su inscripción anterior está cancelada.

### BR-004: La inscripción nace vigente

Toda inscripción creada queda en estado vigente.

### BR-005: Inscripción abierta

Solo se ofrece y se acepta la inscripción en un taller con la inscripción abierta: desde el alta del taller y hasta su fecha límite de inscripción inclusive, salvo que el bedel la haya cerrado antes (UC-005). Un taller con la inscripción cerrada no se ofrece y, si se cierra después de mostrarse, la inscripción se rechaza.

### BR-006: Nombre y documento del participante

El nombre del participante admite hasta cien caracteres y el documento hasta nueve. Ambos se registran sin los espacios al inicio y al final, y así se comparan para detectar duplicados.
