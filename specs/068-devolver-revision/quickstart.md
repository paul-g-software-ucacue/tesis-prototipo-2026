# Quickstart: comprobar la devolución desde la revisión

**Requisitos:**
- el perfil consolidado levantado, con las cargas 01 a 09 de prueba confirmadas;
- un periodo con el distributivo en EN_REVISION_VRA: los parciales enviados, el avance de las unidades, la consolidación, el informe y el envío a revisión (el arranque de `deploy/probar_ajuste_revision.sh` lo deja así);
- `vicerrectorado.demo` (rol de EN_REVISION_VRA), `consolidacion.demo` (rol de EN_CONSOLIDACION), `coordinacion.demo` y `rectorado.demo`.

Los contratos están en [contracts/](contracts/), y el modelo en [data-model.md](data-model.md). El recorrido automático es `deploy/probar_devolucion_revision.sh` ([contracts/demostracion.md](contracts/demostracion.md)).

## 1. Devolver con una observación (US1)

- Con `vicerrectorado.demo`, en «Consolidado del periodo», la tarjeta del flujo ofrece «Aprobar el contenido» y «Devolver a consolidación».
- Hacer un ajuste antes, para que la versión tenga ajustes.
- «Devolver a consolidación», escribir una observación de al menos 10 caracteres y confirmar. Medir el tiempo desde que se abre el consolidado (SC-001: menos de 1 minuto).
- La tarjeta muestra EN_CONSOLIDACION en la misma respuesta. La versión y la tabla «Ajustes de la revisión» siguen iguales (FR-003).
- El historial del flujo (`transiciones` en `GET …/flujo`) tiene la transición `DEVOLUCION_DE_REVISION` con la observación; la bitácora, una entrada `DISTRIBUTIVO_DEVUELTO` con ella (SC-003).
- Ajustar o aprobar ya no se ofrece, y por la API responde 409.

## 2. Quien consolida la ve (US2)

- Con `consolidacion.demo`, la campana muestra en menos de 1 minuto, sin recargar, «El consolidado de … volvió a …» con la observación; el enlace lleva a «Consolidado del periodo» (SC-006).
- La tarjeta del flujo muestra el aviso con la observación, quién y cuándo, sin abrir la bitácora (SC-007). El plazo de EN_CONSOLIDACION corre desde la devolución.
- Consolidar otra vez, si hace falta, y «Enviar a revisión» con las reglas de siempre. El aviso desaparece y la devolución sigue en el historial.

## 3. Sin observación no hay devolución (US3)

- En el diálogo, con 9 caracteres o solo espacios, «Confirmar» está deshabilitado y el error está junto al campo.
- Por la API, sin `observacion` o con 9 caracteres: 400 `VALIDACIONOCS_OBSERVACION_INVALIDA`, y el distributivo sigue en EN_REVISION_VRA sin transición nueva (SC-002).

## 4. Solo el rol de la etapa, y solo si se admite (US4)

- Con `consolidacion.demo`, `coordinacion.demo` y `rectorado.demo`: la tarjeta no ofrece devolver, y la API responde 403 (SC-004).
- Con una configuración del flujo cargada antes de crear el distributivo, con `admite_devolucion: false` en EN_REVISION_VRA, o con EN_CONSOLIDACION desactivada: la acción no aparece y la API responde 409 `VALIDACIONOCS_REVISION_SIN_DEVOLUCION`.
- Con el distributivo en otra etapa: 409 `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION`.

## 5. Las pruebas

```bash
cd backend && ./gradlew -q spotlessApply && ./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest
# Frontend (sin Node en el equipo): prettier, tsc, eslint y vitest en node:24-bookworm-slim; Playwright en mcr.microsoft.com/playwright:v1.65.1-noble
COMPOSE_PROJECT_NAME=mdd068prueba deploy/probar_devolucion_revision.sh   # y después: down -v
```

## 6. En la demostración (el autor)

- 2026-I está en EN_CONSOLIDACION: enviarlo a revisión, devolverlo con `vicerrectorado.demo` y comprobar los pasos 1 y 2. Anotar SC-001 en `evidencia.md`.
