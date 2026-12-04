# Implementation Plan: Confirmar las horas de los participantes de los proyectos de la unidad

**Branch**: `065-confirmar-horas-proyectos` | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/065-confirmar-horas-proyectos/spec.md` (issue #262, F08-H02)

## Summary

Es la última historia de F08. El Gestor confirma las horas de los participantes de los proyectos de su unidad, en una etapa del flujo que hasta hoy estaba apagada.

- **La planificación de la unidad** (research §1 y §2): `VersionDistributivo` suma una planificación por unidad, creada con la primera confirmación. Una confirmación es una `ActividadNoLectiva` cuyo dueño es la unidad en lugar de una carrera. Así, las reglas, los totales, el consolidado y lo congelado la cuentan sin otro camino.
- **La etapa** (§3 y §4):
  - `BORRADOR_UNIDADES` queda activa en la configuración por defecto.
  - Aprobación le responde a Generación si el distributivo está en esa etapa, con el bloqueo compartido de D-99.
  - Fuera de ella: `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES`.
- **El tope común** (§5): Docentes suma, en los proyectos del docente, las horas aprobadas del participante y la unidad del proyecto. El agregado no deja que lo confirmado más lo asignado por las carreras contra un proyecto pase lo aprobado: `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS`. Vale también para el Coordinador.
- **La reforma, el hash y lo congelado** (§6): la reforma copia las planificaciones. El hash de la versión suma las planificaciones solo si existen, así que las versiones ya congeladas conservan el suyo. En el CSV para SIGA, la carrera de una actividad de la unidad es el código de la unidad.
- **La API** (§7): confirmar, quitar y consultar la planificación de la unidad, con «Proyectos» de escritura y de lectura y `AlcanceDeUnidad`.
- **La SPA** (§9): en el detalle de cada proyecto, por participante, lo aprobado, lo confirmado, lo de las carreras y lo que queda, con el diálogo de confirmar.
- **Scripts** (§4 y §12): siete scripts suman el avance de `gestion.demo`, y hay uno nuevo, `probar_horas_unidad.sh`.
- **D-125 y el glosario** (§11).
- **Cambios a la spec** (§10): la reforma no pasa por la etapa de unidades (D-113), y las actividades no piden justificación al guardar.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript 5.9 (React 19) · Bash

**Primary Dependencies**: ninguna nueva.

**Storage**: `V12__planificacion_de_unidad.sql` en `generacion`: la tabla `planificacion_unidad`, y `actividad_no_lectiva` con el dueño «unidad». Validación OCS y Docentes no cambian su esquema.

**Testing**:
- **Dominio de Generación** (dominio central, TDD; principio VIII, 80 % en el motor de reglas):
  - `VersionDistributivoTest` (planificaciones, tope del proyecto);
  - `ActividadNoLectivaTest` (un dueño);
  - `ContenidoDelParcialTest` (el hash con y sin planificaciones; el de una versión sin ellas no cambia);
  - `HorasDelPeriodoTest`, `ConsolidadoDelPeriodoTest` y `ContenidoCongeladoTest`.
- **Aplicación (Mockito):**
  - `ConfirmarHorasDeUnidadServicioTest`;
  - `AsignarActividadServicioTest` (el tope común);
  - `ParcialesDelDistributivoServicioTest` (la reforma copia las planificaciones).
- **Adaptadores:**
  - `RepositorioDistributivosJdbcIntegrationTest` (V12, el índice y la restricción del dueño);
  - `EtapaParaGeneracion`, en Validación OCS.
- **Contrato y permisos:**
  - `PlanificacionDeUnidadContratoTest` (nuevo), con tokens con reclamos reales;
  - `ActividadesContratoTest`;
  - `InternoDocentesContratoTest`;
  - `ErroresGeneracionTest`;
  - `VerificadorDePermisos`.
- **Validación OCS:** `ProcesoAprobacionTest`, `MensajesDeTransicionTest` y `ConfiguracionContratoTest`, con la etapa activa.
- **Reporting:** `ContenidoDesdeGeneracionTest` y `FilasParaSigaTest`, con una actividad de unidad.
- **SPA:** Vitest (`Proyectos.test.tsx` y `DialogoDeConfirmacion.test.tsx`) y Playwright con axe.
- **Punta a punta:** `probar_horas_unidad.sh` y los siete scripts ajustados.

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web. Cuatro servicios (Generación, Validación OCS, Docentes y Reporting), plataforma sin cambios, los contratos, la SPA y los scripts.

**Performance Goals**: confirmar, con las reglas, en menos de 2 s (SC-007). Es el mismo camino que la actividad del Coordinador.

**Constraints**:
- el tope y la etapa se deciden en el servidor;
- una transacción por servicio (principio V): Generación consulta a Docentes antes de abrir la suya;
- el hash de las versiones ya congeladas no cambia;
- lo congelado no se modifica (D-115);
- 60 % de líneas por módulo, y 80 % en el motor de reglas (principio VIII).

**Scale/Scope**:
- 3 operaciones nuevas y 2 que cambian en Generación;
- 1 operación interna que cambia en Docentes;
- 1 migración;
- 2 códigos de error;
- 1 cambio en la configuración por defecto;
- 1 pantalla con un diálogo nuevo;
- 1 script nuevo y 7 ajustados;
- 1 decisión (D-125) y 2 términos del glosario.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | El tope y el dueño de la actividad viven en el dominio de Generación. La etapa se pregunta por un puerto requerido, y el token solo lo lee `AlcanceDeUnidad` en el adaptador. | ✅ |
| II. DDD según el subdominio | Generación es dominio central. La planificación es parte del agregado de la versión (MD-01), y el tope es una invariante del agregado. | ✅ |
| III. Lenguaje ubicuo | «Planificación de la unidad», ya en el glosario, se precisa, y «Actividad no lectiva» se amplía, antes del código, con la aprobación del autor (research §11). | ⏳ pendiente de aprobación |
| IV. API primero | Los contratos ([contracts/cambios.md](contracts/cambios.md)) van antes del código. | ✅ |
| V. Límites | Docentes calcula la unidad del proyecto y Generación la compara, sin importar sus tipos. Aprobación sigue siendo la dueña de la etapa. Una transacción por servicio. | ✅ |
| VI. Las reglas son datos | Sin reglas nuevas en Normativa. El tope es un dato del proyecto (carga 9). | ✅ |
| VII. Inmutabilidad y trazabilidad | Cada confirmación va al registro y a la bitácora. Lo congelado no cambia, y el hash de las versiones viejas tampoco. | ✅ |
| VIII. Pruebas | Primero el dominio: `VersionDistributivo`, `ActividadNoLectiva` y `ContenidoDelParcial`. | ✅ |
| IX. Seguridad y datos personales | Mínimo privilegio: «Proyectos» de escritura, solo en su unidad. De las carreras, la planificación solo devuelve códigos y horas (D-82). | ✅ |
| X. Simplicidad | Una actividad con otro dueño, en lugar de un tipo nuevo. Un método más en un puerto que ya existe. | ✅ |
| XI y XII | Sin módulos nuevos. JavaDoc en español. | ✅ |
| XIII. Errores | 2 códigos nuevos, con sus 8 columnas, en «tú». | ✅ |
| XIV. Validación de las entradas | El código de la unidad y las horas, en el contrato, el servidor y la pantalla. | ✅ |
| §6.4 Decisiones | D-125 se escribe antes del código, con la aprobación del autor. | ⏳ pendiente de aprobación |

**Resultado del gate antes de la fase 0:** pasa con dos condiciones: D-125 y el glosario deben estar aprobados antes del código. No hay violaciones que justificar.

**Revisión después de la fase 1:** pasa. El diseño solo agrega lo listado.

## Project Structure

### Documentation (this feature)

```text
specs/065-confirmar-horas-proyectos/
├── spec.md
├── plan.md                  # este archivo
├── research.md              # fase 0
├── data-model.md            # fase 1
├── quickstart.md            # fase 1
├── contracts/
│   └── cambios.md
├── checklists/
│   └── requirements.md
├── evidencia.md             # se crea al implementar
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
backend/servicios/generacion/       # dominio (planificación, dueño, tope, hash), aplicación, adaptadores, V12
backend/servicios/validacionocs/    # enPlanificacionDeUnidades; flujo-por-defecto.yaml
backend/servicios/docentes/         # horas del participante y unidad del proyecto en la operación interna
backend/servicios/reporting/        # la actividad de la unidad en los reportes y en el CSV para SIGA
contratos/{generacion,docentes}/openapi.yaml, contratos/comun/errores.md
frontend/src/pantallas/proyectos/   # el detalle por participante y el diálogo de confirmar
deploy/probar_horas_unidad.sh y siete probar_*.sh
.github/workflows/perfil-consolidado.yml
docs/decisiones.md                  # D-125
```

**Structure Decision**: Generación es la dueña de las asignaciones y del agregado (MD-01), Aprobación de la etapa (MD-04) y Docentes de los proyectos. Cada uno cambia lo suyo.

## Fases de implementación (guía para /speckit-tasks)

1. **Base:**
   - D-125 y el glosario, con la aprobación del autor;
   - los contratos y los 2 códigos.
2. **Dominio de Generación (TDD):**
   - el dueño de la actividad;
   - la planificación;
   - el tope común;
   - el hash, el contenido del parcial y lo congelado.
3. **Etapa y datos:**
   - `enPlanificacionDeUnidades` en Validación OCS;
   - la configuración por defecto y sus pruebas;
   - Docentes con las horas y la unidad del proyecto.
4. **Generación, aplicación y adaptadores:**
   - V12 y el repositorio;
   - `ConfirmarHorasDeUnidadServicio`;
   - el tope en `AsignarActividadServicio`;
   - la reforma;
   - los controladores.
5. **Reporting:** la actividad de la unidad en los reportes y en el CSV para SIGA.
6. **SPA:** el detalle, el diálogo, Vitest y Playwright con axe.
7. **Scripts y cierre:**
   - los siete scripts;
   - `probar_horas_unidad.sh`;
   - `poblar_demo.sh`, si hace falta;
   - la evidencia, el PR, la fusión con tu aprobación, el despliegue, tu comprobación y el PR de evidencia con `Closes #262`.

## Complexity Tracking

| Pieza | Por qué hace falta | Alternativa más simple descartada porque |
|---|---|---|
| Un dueño «unidad» en `ActividadNoLectiva` | Las confirmaciones tienen que contar en las reglas, los totales y lo congelado igual que las demás actividades. | Un tipo aparte: más de una docena de lugares leen las actividades, con el riesgo de olvidar uno. |
| Activar la etapa por defecto y ajustar siete scripts | Lo pidió la aclaración 3: sin la etapa activa, la historia no funciona en un periodo nuevo. | Dejarla apagada: la historia solo funcionaría si el Administrador carga otra configuración. |
| El hash solo con planificaciones existentes | Las versiones ya congeladas o publicadas tienen que conservar su hash (D-115, F20-H01). | Sumar siempre una entrada vacía por unidad cambiaría el hash de todas las versiones. |
