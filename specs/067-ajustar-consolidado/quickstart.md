# Quickstart: comprobar el ajuste del Vicerrector

**Requisitos:**
- el perfil consolidado levantado, con las cargas 01 a 09 de prueba confirmadas;
- un periodo con el distributivo en EN_REVISION_VRA: los parciales enviados, el avance de las unidades, la consolidación, el informe y el envío a revisión;
- `vicerrectorado.demo` (Vicerrector, el rol de EN_REVISION_VRA), `consolidacion.demo` y `coordinacion.demo`.

Los contratos están en [contracts/](contracts/), y el modelo en [data-model.md](data-model.md). El recorrido automático es `deploy/probar_ajuste_revision.sh` ([contracts/demostracion.md](contracts/demostracion.md)).

## 1. El primer ajuste crea la versión (US1)

- Con `vicerrectorado.demo`, en «Consolidado del periodo», aparecen «Versión N» y los enlaces de ajuste.
- En «Oferta y propuesta de docentes», el aviso del modo de ajuste está arriba, y todas las carreras ofrecen «Ajustar docente».
- Cambiar el docente de un paralelo, con un motivo de al menos 10 caracteres. El anuncio dice «Ajuste guardado en la versión N+1». Medir el tiempo desde el consolidado (SC-001: menos de 2 minutos).
- En la base, la versión N sigue EDITABLE con el docente anterior, y la N+1 tiene el motivo `AJUSTE`.

## 2. Los demás ajustes van a la misma versión (US1)

- Asignar una actividad a un docente de otra carrera, y otra a un docente de una unidad, en «Planificación de las unidades». Las dos quedan en la versión N+1, y no aparece otra.
- Un motivo de 9 caracteres, o solo espacios, no deja guardar.
- Guardar el mismo docente que ya tiene el paralelo no deja un ajuste (D-94).

## 3. Las reglas (US2)

- Unas horas que pasan la dedicación del docente: se rechaza con el mensaje de siempre, y no se guarda (SC-003).
- Un docente con afinidad insuficiente (RN-19 blanda): pide la justificación, y con ella se guarda.
- Después de cada ajuste, los totales del docente y el panel se actualizan en menos de 2 s (SC-006).

## 4. La lista de ajustes (FR-008)

- «Consolidado del periodo» muestra «Versión N+1 · ajuste del Vicerrector» y la tabla «Ajustes de la revisión», del más reciente al más viejo, con quién, cuándo, qué cambió y el motivo (SC-002).
- El consolidado no aparece «desactualizado».
- La bitácora tiene una entrada `DISTRIBUTIVO_AJUSTADO` por ajuste.

## 5. No aprobar con inconsistencias (US3)

- Quitar el docente de un paralelo, con su motivo. El panel muestra el paralelo sin docente.
- «Aprobar» responde con las inconsistencias abiertas y el enlace al panel; el distributivo sigue en EN_REVISION_VRA (SC-004).
- Volver a poner el docente. «Aprobar» pasa a CONGELADO_EN_FIRMA, y el documento firmable sale de la versión N+1.

## 6. Solo el rol de la etapa (US4)

- Con `consolidacion.demo` y `coordinacion.demo`, las pantallas no ofrecen ajustar, y las operaciones de ajuste responden 403 (SC-005).
- Con el distributivo en CONGELADO_EN_FIRMA, un ajuste responde 409 `GENERACION_VERSION_CONGELADA`. En otra etapa sin congelar, 409 `GENERACION_FUERA_DE_LA_REVISION`.

## 7. Accesibilidad (SC-007)

- Los diálogos con el motivo, la sección de unidades y el consolidado con ajustes pasan axe en Playwright.
- Con el teclado: abrir «Ajustar docente», escribir el motivo, guardar y volver al botón.
