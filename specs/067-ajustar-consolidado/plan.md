# Implementation Plan: Ajustar el consolidado en la revisión del Vicerrectorado

**Branch**: `067-ajustar-consolidado` | **Date**: 2026-12-04 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/067-ajustar-consolidado/spec.md` (issue #264, F11-H01)

## Summary

En EN_REVISION_VRA, el Vicerrector ajusta propuestas y actividades de cualquier carrera o unidad, y justifica blandas, cada cambio con un motivo. El primer ajuste de la revisión crea una versión nueva, y aprobar exige 0 inconsistencias abiertas (MD-07).

- **Quién y dónde** (research §1):
  - Generación guarda el ajuste en una transacción: la versión, el cambio, el registro y la bitácora;
  - Aprobación dice si se puede, por el puerto `EtapaDelConsolidado`, que suma `revisionParaAjustar`: la etapa, el rol de la etapa entre los roles del token y el inicio de la revisión.
- **Una versión por revisión** (§2):
  - el primer ajuste llama a `crearVersionNueva` con el motivo nuevo `AJUSTE`;
  - la versión anterior queda como estaba;
  - los demás ajustes de la revisión van a la misma versión.
- **Las mismas reglas** (§3): los servicios de las carreras (`ProponerDocenteServicio`, `AsignarActividadServicio`, `ConfirmarHorasDeUnidadServicio` y `JustificarInconsistenciaServicio`) separan la validación de la exigencia del modo. El modo del ajuste exige la revisión en lugar del parcial editable.
- **El registro** (§4): la tabla de solo inserción `generacion.ajuste`, y una entrada `DISTRIBUTIVO_AJUSTADO` por ajuste en la bitácora.
- **Las blandas** (§5): el Vicerrector las justifica como un ajuste más. El Responsable de consolidación sigue sin poder hacerlo en la revisión (D-99).
- **Aprobar** (§6): `aprobarContenido` pide las condiciones a Generación y responde 409 `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS` antes de congelar.
- **El consolidado** (§7):
  - suma la versión y la lista de ajustes;
  - no se marca «desactualizado» en una versión de ajuste;
  - el flujo suma la acción `AJUSTAR`.
- **La API** (§8): el recurso `/api/generacion/periodos/{periodo}/ajustes`, con siete operaciones de escritura (quitar es un `POST …/retiro` con el motivo) y una de lectura. Dos códigos de error nuevos.
- **La SPA** (§9):
  - el modo de ajuste en «Oferta», «Actividades» (con una sección nueva de las unidades) y el panel;
  - la versión y los ajustes en el consolidado;
  - el error de aprobación en la tarjeta del flujo.
- **El script** (§11): `probar_ajuste_revision.sh`. Los demás scripts no cambian.
- **D-127 y el glosario** (§10), con la aprobación del autor antes del código.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript 5.9 (React 19) · Bash

**Primary Dependencies**: ninguna nueva.

**Storage**:
- `V13__ajuste_del_vicerrector.sql` en `generacion`:
  - el motivo `AJUSTE` en `version_distributivo`;
  - la tabla `ajuste`;
  - `DISTRIBUTIVO_AJUSTADO` en el check de `registro_cambio`.
- Validación OCS no cambia su esquema: el inicio de la revisión sale de `transicion`.

**Testing**:
- **Dominio de Generación** (TDD, principio VIII):
  - `MotivoDelAjusteTest`: el largo y el recorte;
  - `AjusteTest`: la carrera o la unidad según el tipo;
  - `RevisionEnCursoTest`: misma revisión, otra revisión y después de un rechazo en firma;
  - `VersionDistributivoTest.exigirAjustable`.
- **Aplicación (Mockito):** `AjustarDistributivoServicioTest`:
  - el primer ajuste crea la versión, y el segundo no;
  - el no-op (D-94) no crea versión;
  - la violación dura no crea versión ni ajuste;
  - la advertencia de RN-19;
  - la unidad;
  - fuera de la revisión y el rol de otra etapa.
  Las pruebas de `ProponerDocenteServicio`, `AsignarActividadServicio`, `ConfirmarHorasDeUnidadServicio` y `JustificarInconsistenciaServicio` siguen pasando sin cambios en el modo de la carrera. `ConsultarConsolidadoServicioTest` suma la versión, los ajustes y «desactualizado» en una versión de ajuste.
- **Adaptadores de Generación:**
  - `RepositorioDistributivosJdbcIntegrationTest` (Testcontainers): V13, el ajuste de solo inserción, la versión nueva con `AJUSTE` y la anterior sin tocar, y dos ajustes simultáneos que dejan una sola versión;
  - `AjustesContratoTest`: con tokens con reclamos reales (Vicerrector, Responsable de consolidación y Coordinador), el motivo inválido y las respuestas del contrato;
  - `ErroresGeneracionTest` con los dos códigos;
  - `VerificadorDePermisos`.
- **Validación OCS:**
  - `EtapaDelConsolidadoServicioTest`: `revisionParaAjustar` en cada etapa, con y sin el rol, y el inicio después de un rechazo en firma;
  - `ProcesoAprobacionTest.validarAprobacion` con condiciones;
  - `FlujoDelDistributivoServicioTest.aprobarContenido`: 409 sin congelar;
  - la acción `AJUSTAR` en `FlujoContratoTest`.
- **SPA:**
  - Vitest: `Oferta.test.tsx`, `Actividades.test.tsx`, el panel, `Consolidado.test.tsx` y `EstadoDelFlujo.test.tsx`;
  - Playwright con axe: `oferta.spec.ts`, `actividades.spec.ts`, `consolidado.spec.ts` e `inconsistencias.spec.ts`.
- **Punta a punta:** `probar_ajuste_revision.sh`, y la corrida completa de los demás en el perfil consolidado.

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web. Dos módulos del proceso `distributivo` (Generación y Validación OCS), los contratos, la SPA y los scripts.

**Performance Goals**:
- el primer ajuste copia la versión, como un rechazo en firma: un instante con los datos de prueba;
- la validación y los totales, en menos de 2 s después de guardar (SC-006).

**Constraints**:
- una transacción de Generación por ajuste, con la versión bloqueada (D-83). La pregunta a Aprobación va dentro, con su bloqueo compartido;
- `generacion.ajuste` es de solo inserción (principio VII);
- el motor de reglas es el mismo de las carreras: ningún ajuste salta una regla (FR-004);
- 60 % de líneas por módulo (principio VIII).

**Scale/Scope**:
- 8 operaciones HTTP nuevas en Generación, y 3 operaciones que cambian (`consultarConsolidado`, `aprobarContenido` y `consultarFlujo`);
- 1 método nuevo en un puerto requerido;
- 1 migración y 1 tabla;
- 2 códigos de error nuevos y 1 que amplía su «Cuándo»;
- 1 acción de bitácora y 1 acción del flujo;
- 4 pantallas que cambian;
- 1 script nuevo;
- 1 decisión (D-127), y en el glosario 1 término y 1 operación precisados.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | El motivo, el ajuste, la revisión en curso y `exigirAjustable` viven en el dominio de Generación. Aprobación se consulta por un puerto requerido. El token solo lo lee el adaptador de entrada, que pasa los roles. | ✅ |
| II. DDD según el subdominio | La versión y su contenido siguen siendo de Generación (MD-01), y la etapa y su rol, de Aprobación (MD-04). La creación de la versión por un ajuste se precisa en D-127. | ✅ |
| III. Lenguaje ubicuo | «Ajuste del Vicerrector» y `crearVersionNueva()` se precisan en el glosario antes del código, con la aprobación del autor (research §10). | ⏳ pendiente de aprobación |
| IV. API primero | Los contratos ([contracts/](contracts/)) van antes del código. | ✅ |
| V. Límites | Generación no lee tablas de Validación OCS: pregunta por el puerto que ya usa para D-99. Sin ciclos nuevos: Generación → Aprobación (puerto requerido) y Aprobación → Generación (condiciones), como hoy. | ✅ |
| VI. Las reglas son datos | Sin reglas nuevas: el ajuste usa el motor y la normativa del periodo. | ✅ |
| VII. Inmutabilidad y trazabilidad | `ajuste` es de solo inserción. La versión anterior no se toca. Cada ajuste va a la bitácora con el motivo, lo anterior y lo nuevo. Aprobar congela la versión vigente (D-100). | ✅ |
| VIII. Pruebas | Primero el dominio y el servicio del ajuste. La concurrencia, con Testcontainers. Las pruebas del modo de la carrera no cambian. | ✅ |
| IX. Seguridad y datos personales | Mínimo privilegio: «Distributivo: escritura» y, además, el rol de la etapa. Los demás reciben el 403 común. La bitácora no lleva contacto ni contrato. | ✅ |
| X. Simplicidad | Reutiliza `crearVersionNueva`, los servicios de las carreras y el código `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS`. Sin estado de versión nuevo. | ✅ |
| XI y XII | Sin módulos nuevos. JavaDoc en español. | ✅ |
| XIII. Errores | 2 códigos nuevos con sus 8 columnas, en «tú». `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS` amplía su «Cuándo». | ✅ |
| XIV. Validación de las entradas | El motivo, en el contrato (10 a 500) y en el dominio (recortado). Los demás parámetros, con los patrones de las operaciones de las carreras. | ✅ |
| §6.4 Decisiones | D-127 se escribe antes del código, con la aprobación del autor. Precisa a D-99 y a D-100. | ⏳ pendiente de aprobación |

**Resultado del gate antes de la fase 0:** pasa con dos condiciones: D-127 y el glosario deben estar aprobados antes del código. No hay violaciones que justificar.

**Revisión después de la fase 1:** pasa. Al revisar los scripts, la limpieza de los otros 18 no cambia: solo el nuevo crea ajustes.

## Project Structure

### Documentation (this feature)

```text
specs/067-ajustar-consolidado/
├── spec.md
├── plan.md                  # este archivo
├── research.md              # fase 0
├── data-model.md            # fase 1
├── quickstart.md            # fase 1
├── contracts/
│   ├── generacion.md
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
backend/servicios/generacion/       # MotivoDelAjuste, Ajuste, RevisionEnCurso, exigirAjustable,
                                    # AjustarDistributivo y su servicio, los servicios de las carreras con
                                    # su modo, el repositorio, AjustesControlador, ConsultarConsolidado, V13
backend/servicios/validacionocs/    # revisionParaAjustar (EtapaParaGeneracion, EtapaDelConsolidadoServicio),
                                    # inicio de la etapa, validarAprobacion con condiciones, AJUSTAR
contratos/{generacion,validacionocs}/openapi.yaml, contratos/comun/errores.md
frontend/src/pantallas/oferta/          # el modo de ajuste y el motivo
frontend/src/pantallas/actividades/     # el modo de ajuste y la sección de las unidades
frontend/src/pantallas/inconsistencias/ # justificar en la revisión
frontend/src/pantallas/consolidado/     # la versión y los ajustes
frontend/src/pantallas/comun/           # el campo del motivo, la tarjeta del flujo
deploy/probar_ajuste_revision.sh
.github/workflows/perfil-consolidado.yml
docs/decisiones.md                  # D-127
```

**Structure Decision**: Generación es la dueña de la versión y sus asignaciones (MD-01), así que el ajuste vive ahí. Aprobación, dueña de la etapa y su rol (MD-04), solo responde si se puede ajustar y exige MD-07 al aprobar.

## Fases de implementación (guía para /speckit-tasks)

1. **Base:**
   - D-127 y el glosario, con la aprobación del autor;
   - los contratos, los códigos de error y la acción de bitácora.
2. **Dominio de Generación (TDD):** `MotivoDelAjuste`, `TipoDeAjuste`, `Ajuste`, `RevisionEnCurso`, `exigirAjustable` y `FueraDeLaRevision`.
3. **Validación OCS:**
   - `revisionParaAjustar` y el inicio de la etapa;
   - `validarAprobacion` con condiciones y `aprobarContenido`;
   - la acción `AJUSTAR`.
4. **Generación, aplicación y adaptadores:**
   - V13 y el repositorio;
   - el modo en los cuatro servicios;
   - `AjustarDistributivoServicio`;
   - `AjustesControlador`;
   - el consolidado con la versión y los ajustes.
5. **SPA:** el campo del motivo, el modo de ajuste en «Oferta», «Actividades» (con las unidades) y el panel, el consolidado, la tarjeta, Vitest y Playwright con axe.
6. **Script y cierre:**
   - `probar_ajuste_revision.sh` y su paso en el flujo de CI;
   - la evidencia, el PR, la fusión con tu aprobación, el despliegue, tu comprobación y el PR de evidencia con `Closes #264`.

## Complexity Tracking

| Pieza | Por qué hace falta | Alternativa más simple descartada porque |
|---|---|---|
| Un modo de edición en los cuatro servicios | El ajuste debe cumplir las mismas reglas que una carrera (FR-004), pero exige la revisión y no el parcial editable. | Un servicio de ajuste con su propia validación duplica el motor, y la próxima regla lo desincroniza. |
| Una tabla `ajuste` además de la bitácora | El consolidado lista los ajustes con el motivo, y la bitácora es de otro proceso. | Leer la bitácora desde Generación rompe el principio V. |
| Un recurso de API aparte | El permiso, el motivo obligatorio y el «Cuándo» son otros. | Un `motivo` opcional en las operaciones de las carreras mezcla dos permisos y dos reglas, y `DELETE` no lleva cuerpo en OpenAPI 3.0.3. |
| La pregunta a Aprobación dentro de la transacción de Generación | Un paso de etapa simultáneo debe esperar al ajuste, y el ajuste debe ver la etapa vigente. | Ya es el patrón de D-99 y D-125 (`admiteCambios`). |
