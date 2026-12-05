# Implementation Plan: Devolver el consolidado desde la revisión con observación

**Branch**: `068-devolver-revision` | **Date**: 2026-12-05 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/068-devolver-revision/spec.md` (issue #265, F11-H02)

## Summary

En EN_REVISION_VRA, el Vicerrector devuelve el distributivo a EN_CONSOLIDACION con una observación de 10 a 500 caracteres. El Responsable de consolidación la recibe en una notificación y la ve en la tarjeta del flujo de «Consolidado del periodo» hasta que el distributivo vuelve a la revisión.

- **Dónde** (research §1): solo Validación OCS. Generación no cambia, porque ya pregunta la etapa en el momento (D-99, D-127): con el distributivo en EN_CONSOLIDACION, ajustar y aprobar se rechazan, y consolidar, justificar y el informe vuelven a estar permitidos.
- **El modelo** (§2):
  - un tipo de transición propio, `DEVOLUCION_DE_REVISION`, sin carrera;
  - la observación, en la tabla de solo inserción `devolucion_de_revision` (V11), como la reforma (D-113) y el rechazo en firma.
- **Las reglas** (§3): `validarDevolucionDeRevision` y `devolverDeRevision` en `ProcesoAprobacion`. En orden: el rol, la etapa, la configuración (que la etapa la admita y EN_CONSOLIDACION esté activa) y sin rechazo pendiente.
- **El caso de uso** (§4): una transacción con el proceso bloqueado (D-83). Sin orden a Generación: ni versión nueva ni parciales que marcar.
- **La notificación** (§5): al rol de EN_CONSOLIDACION, con la observación y el enlace al consolidado (D-108).
- **La bitácora** (§6): una entrada `DISTRIBUTIVO_DEVUELTO` con la observación.
- **El flujo** (§7): la acción `DEVOLVER_CONSOLIDADO`, el campo `devolucionDeRevision` y la observación en el historial.
- **La API** (§8): `POST …/devolucion-de-revision`. Dos códigos nuevos; dos amplían su «Cuándo».
- **La SPA** (§9): el diálogo, como el de la reforma, y el aviso en la tarjeta del flujo, que «Consolidado del periodo» ya muestra.
- **El script** (§10): `probar_devolucion_revision.sh` y su paso en el flujo de CI.
- **D-129** (§11), con la aprobación del autor antes del código. El glosario no cambia.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript 5.9 (React 19) · Bash

**Primary Dependencies**: ninguna nueva.

**Storage**: `V11__devolucion_de_revision.sql` en `validacionocs`:
- `DEVOLUCION_DE_REVISION` en `transicion_tipo_check`;
- la tabla `devolucion_de_revision` (`transicion_id` PK con `on delete cascade`, `observacion` de 10 a 500 recortada).

Generación no cambia su esquema.

**Testing**:
- **Dominio** (TDD, principio VIII):
  - `ProcesoAprobacionTest`: `validarDevolucionDeRevision` y `devolverDeRevision` en cada etapa, con y sin el rol, con `admite_devolucion: false`, con EN_CONSOLIDACION desactivada y con un rechazo pendiente; los parciales no cambian; `devolucionDeRevisionVigente` antes y después de volver a la revisión, también tras una devolución de parciales; `acciones` con y sin `DEVOLVER_CONSOLIDADO`; `destinoDe`; `llegadaALaEtapa` reinicia el plazo;
  - `TransicionTest`: la invariante de `observacionDeRevision`;
  - `MensajesDeTransicionTest`: el título, el cuerpo y el enlace.
- **Aplicación (Mockito):** `FlujoDelDistributivoServicioTest.devolverDesdeLaRevision`: el periodo cerrado; un intento rechazado no guarda, ni notifica, ni anota; la devolución guarda, notifica y anota una entrada con la observación; Generación no recibe ninguna orden.
- **Adaptadores:**
  - `DevolucionDeRevisionIntegrationTest` (Testcontainers): V11; la transición y su observación se guardan y se leen; dos devoluciones simultáneas, y una devolución con una aprobación, dejan una sola salida de EN_REVISION_VRA (SC-005);
  - `FlujoContratoTest`: 200, 400, 403 con tokens con reclamos reales (Responsable de consolidación, Coordinador y Rector), 409 de cada tipo y la acción en el estado;
  - `ErroresValidacionocsTest` con los dos códigos.
- **SPA:**
  - Vitest: `EstadoDelFlujo.test.tsx` y `DialogoDeDevolucionDeRevision.test.tsx`;
  - Playwright con axe: `consolidado.spec.ts`.
- **Punta a punta:** `probar_devolucion_revision.sh` y la corrida de los demás scripts en el perfil consolidado.

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web: un módulo del proceso `distributivo` (Validación OCS), el contrato, la SPA y los scripts.

**Performance Goals**: la devolución, en una transacción sin copia de datos: un instante. SC-001 (menos de 1 minuto) depende de la pantalla, no del servidor.

**Constraints**:
- una transacción con la fila del proceso bloqueada (D-83);
- `devolucion_de_revision` es de solo inserción (principio VII);
- un intento rechazado no deja transición, entrada ni notificación (FR-010);
- 60 % de líneas por módulo (principio VIII).

**Scale/Scope**:
- 1 operación HTTP nueva, y `consultarFlujo` suma un campo, una acción y un tipo de transición;
- 1 migración y 1 tabla;
- 2 códigos de error nuevos y 2 que amplían su «Cuándo»;
- 1 acción del flujo y 1 tipo de transición;
- 1 diálogo nuevo y la tarjeta del flujo;
- 1 script nuevo;
- 1 decisión (D-129).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | Las reglas viven en `ProcesoAprobacion`; el caso de uso orquesta; el token solo lo lee el adaptador de entrada, que arma la `Observacion` y el `Solicitante`. | ✅ |
| II. DDD según el subdominio | La etapa, su rol y las transiciones son de Aprobación (MD-04). La versión sigue siendo de Generación y no se toca (MD-01). | ✅ |
| III. Lenguaje ubicuo | «Devolución», `Observacion` y `ProcesoAprobacion` ya están en el glosario con estas reglas. El tipo `DEVOLUCION_DE_REVISION` se registra en D-129. | ✅ |
| IV. API primero | El contrato ([contracts/](contracts/)) va antes del código. | ✅ |
| V. Límites | Sin dependencias nuevas entre procesos: Generación sigue preguntando la etapa por su puerto, y Aprobación no le ordena nada. | ✅ |
| VI. Las reglas son datos | Si se admite la devolución lo dice la copia de la configuración del distributivo (`admite_devolucion`, `activa`). | ✅ |
| VII. Inmutabilidad y trazabilidad | La transición y su observación son de solo inserción; una entrada en la bitácora con quién, cuándo, desde, hacia, versión, hash y observación. | ✅ |
| VIII. Pruebas | Primero el dominio. La concurrencia, con Testcontainers. | ✅ |
| IX. Seguridad y datos personales | Mínimo privilegio: «Distributivo: aprobación» y, además, el rol de la etapa; los demás reciben el 403 común. La notificación y la bitácora no llevan datos personales. | ✅ |
| X. Simplicidad | Reusa `Observacion`, el patrón de `DialogoDeReforma`, la acción `DISTRIBUTIVO_DEVUELTO`, el mecanismo de D-108 y el cálculo del plazo. Sin cambios en Generación. | ✅ |
| XI y XII | Sin módulos nuevos. JavaDoc en español. | ✅ |
| XIII. Errores | 2 códigos nuevos con sus 8 columnas, en «tú»; 2 amplían su «Cuándo». | ✅ |
| XIV. Validación de las entradas | La observación en el contrato (10 a 500) y en el dominio (recortada); el periodo con el patrón de siempre. | ✅ |
| §6.4 Decisiones | D-129 se escribe antes del código, con la aprobación del autor. Precisa a D-98 y a D-108. | ⏳ pendiente de aprobación |

**Resultado del gate antes de la fase 0:** pasa con una condición: D-129 debe estar aprobada antes del código. No hay violaciones que justificar.

**Revisión después de la fase 1:** pasa. El diseño no agregó dependencias ni tablas fuera de Validación OCS. Al implementar hay que revisar que la limpieza de los scripts borre las transiciones con el `on delete cascade` activo (research §10).

## Project Structure

### Documentation (this feature)

```text
specs/068-devolver-revision/
├── spec.md
├── plan.md                  # este archivo
├── research.md              # fase 0
├── data-model.md            # fase 1
├── quickstart.md            # fase 1
├── contracts/
│   ├── validacionocs.md
│   ├── spa.md
│   └── demostracion.md
├── checklists/
│   └── requirements.md
├── evidencia.md             # se crea al implementar
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
backend/servicios/validacionocs/   # TipoDeTransicion, Transicion, ProcesoAprobacion (validar, devolver, vigente,
                                   # acciones, destinoDe), DevolucionFueraDeLaRevision, RevisionSinDevolucion,
                                   # AccionDelProceso, MensajesDeTransicion, el puerto DevolverDesdeLaRevision,
                                   # FlujoDelDistributivoServicio (caso de uso, vista, bitácora),
                                   # RepositorioProcesoJdbc, FlujoControlador, ErroresValidacionocs, V11
contratos/validacionocs/openapi.yaml, contratos/comun/errores.md
frontend/src/api/generado/validacionocs.d.ts
frontend/src/pantallas/comun/       # DialogoDeDevolucionDeRevision, EstadoDelFlujo (botón y aviso)
frontend/e2e/consolidado.spec.ts
deploy/probar_devolucion_revision.sh
.github/workflows/perfil-consolidado.yml
docs/decisiones.md                  # D-129
```

**Structure Decision**: Aprobación es la dueña de la etapa, su rol y las transiciones (MD-04), así que la devolución vive ahí. Generación no participa: no hay versión nueva ni parciales que marcar, y ya pregunta la etapa en el momento.

## Fases de implementación (guía para /speckit-tasks)

1. **Base:**
   - D-129, con la aprobación del autor;
   - el contrato, los códigos de error y los tipos generados de la SPA.
2. **Dominio (TDD):** `TipoDeTransicion`, `Transicion`, las dos excepciones, `validarDevolucionDeRevision`, `devolverDeRevision`, `devolucionDeRevisionVigente`, `acciones`, `destinoDe` y `MensajesDeTransicion`.
3. **Aplicación y adaptadores:** V11 y el repositorio; el caso de uso, la vista y la bitácora; el controlador y el catálogo; la integración con la concurrencia.
4. **SPA:** el diálogo, la tarjeta del flujo, Vitest y Playwright con axe.
5. **Script y cierre:**
   - `probar_devolucion_revision.sh` y su paso en CI; la revisión de la limpieza de los demás scripts;
   - la evidencia, el PR, la fusión con tu aprobación, el despliegue, tu comprobación y el PR de evidencia con `Closes #265`.

## Complexity Tracking

| Pieza | Por qué hace falta | Alternativa más simple descartada porque |
|---|---|---|
| Un tipo de transición propio | La devolución de D-98 lleva una observación por carrera, y sus usos leen la carrera. | Reusar `DEVOLUCION` obliga a distinguir por `hacia` en cada uso, sin aviso del compilador. |
| Una tabla para la observación | La tabla `transicion` es común a todos los tipos; los datos de un tipo van aparte desde V4. | Una columna en `transicion` rompe ese patrón; la tabla de D-98 tiene la carrera en la clave. |
| Dos códigos de error nuevos | Los de D-98 dicen «desde la consolidación». | Reusarlos le daría al Vicerrector un mensaje que no corresponde. |
