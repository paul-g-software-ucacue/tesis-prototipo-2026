---

description: "Tareas de la historia 3 del tablero: Carga docente (D-131, D-134)"
---

# Tasks: Tablero · Carga docente

**Input**: documentos de diseño en `specs/071-carga-docente/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/) y [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas del dominio y del caso de uso, y que fallen primero.

**Decisiones**: las aclaraciones del autor (en la spec); D-134 (aprobada y registrada); D-01, D-16, D-75, D-82, D-125, D-130, D-131, D-132 y D-133.

**Organization**: una sola historia (US1). El plan no se implementa hasta que D-134 esté aprobada y registrada (T001).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede ir en paralelo (archivos distintos, sin dependencias pendientes).

---

## Phase 1: Fundacional (bloquea todo)

- [X] T001 Registrar D-134 en `docs/decisiones.md` (la tabla del índice y la sección), con la aprobación del autor y el texto de research §6.
- [X] T002 [P] Contrato de Docentes: `carreraBase` (string, obligatoria) en el esquema `DocenteActivo` de `contratos/docentes/openapi.yaml`.
- [X] T003 [P] Contrato de Generación: `GET /interno/generacion/periodos/{periodo}/carga-docente` (`consultarCargaDocente`, tag `Interno`) y los esquemas `CargaDocenteDelPeriodo`, `CargaDeDocente` y `HorasEnCarrera` en `contratos/generacion/openapi.yaml`, según contracts/internas.md.
- [X] T004 [P] Contrato del Dashboard: `GET /api/dashboard/periodos/{periodo}/carga` (`consultarCargaDocente`, tag `Tablero`, `x-mdd-permiso: DISTRIBUTIVO:LECTURA`) y los esquemas de contracts/dashboard.md, con `additionalProperties: false`, en `contratos/dashboard/openapi.yaml`.
- [X] T005 Regenerar los tipos de la SPA con `npm run generar:api` (en `node:24-bookworm-slim`), que escribe `frontend/src/api/generado/`.

---

## Phase 2: User Story 1 - Ver cómo está repartida la carga docente (Priority: P1)

**Goal**: la pestaña «Carga docente», con las cifras de los totales del docente.

**Independent Test**: el de la spec: dos docentes, uno por debajo y otro por encima de su límite, en la lista con las cifras de sus totales.

### Docentes

- [X] T006 [US1] `InternoDocentesControlador`: `carreraBase` en la respuesta de `/interno/docentes/activos`; `InternoDocentesContratoTest` (+1).

### Generación (pruebas primero)

- [X] T007 [US1] `DocenteActivo` con `carreraBase` (obligatoria) en `backend/servicios/generacion/src/main/java/ec/mdd/generacion/dominio/DocenteActivo.java`; leerla en `adaptadores/salida/DatosDesdeProcesoDatos.java`; poner al día los archivos que construyen `DocenteActivo` (14).
- [X] T008 [P] [US1] `CargaDocenteDelPeriodoTest` en `backend/servicios/generacion/src/test/java/ec/mdd/generacion/dominio/`: la clase en la carrera de cada propuesta; un paralelo retirado no cuenta; las no lectivas (de carrera y de unidad) a la carrera base; un docente que ya no está activo, sin dedicación ni límite; uno activo sin asignaciones, con `faltan` igual a su límite; `faltan` y `sobran`; para cada docente, `asignadas` igual a `CargaHoraria.calcular(…).asignadas()`. Deben fallar.
- [X] T009 [US1] `CargaDocenteDelPeriodo`, `CargaDeDocente` y `HorasEnCarrera` en `…/generacion/dominio/`, según data-model.md, hasta que T008 pase.
- [X] T010 [US1] Puerto `ConsultarCargaDocente` (`Optional<CargaDocenteDelPeriodo> carga(String periodo)`, vacío sin distributivo) y `ConsultarCargaDocenteServicio` (docentes activos, versión vigente, oferta y reglas, como `ConsultarCargaHorariaServicio`; sin reglas, `PeriodoSinAbrir`), con su bean en `infraestructura/ConfiguracionGeneracion.java`.
- [X] T011 [US1] `InternoGeneracionControlador.consultarCargaDocente` y su traducción; `InternoGeneracionContratoTest` (+4) según contracts/internas.md.

### Dashboard (pruebas primero)

- [X] T012 [P] [US1] `CargaDocenteDelTableroTest` (las invariantes) y `ConsultarCargaDocenteServicioTest` (con distributivo; `creado: false`; Generación que falla, `CARGA` sin cargar) en `backend/servicios/dashboard/src/test/java/ec/mdd/dashboard/`. Deben fallar.
- [X] T013 [US1] `SeccionDeLaCarga`, `CargaDocenteDelTablero` y sus records en `…/dashboard/dominio/`; el puerto de salida `CargaDocenteDeGeneracion` y el de entrada `ConsultarCargaDocente`; `ConsultarCargaDocenteServicio`; el bean en `ConfiguracionDashboard`, hasta que T012 pase.
- [X] T014 [US1] `CargaDocenteDesdeGeneracion` en `…/dashboard/adaptadores/salida/` (con `Lectura.de`); `ClientesDelTableroTest` (+3).
- [X] T015 [US1] `RecorridoDelPeriodoControlador.consultarCargaDocente` (tercer puerto en el constructor); `CargaDocenteContratoTest` con los tokens de la matriz D-16; poner al día `RecorridoDelPeriodoContratoTest` y `AvanceDelPeriodoContratoTest` con el bean nuevo.

### SPA

- [X] T016 [P] [US1] `carga.test.ts` y `carga.ts` en `frontend/src/pantallas/tablero/`: `docentesVisibles`, `horasPorCarrera`, `horasPorDedicacion`, `fueraDeLaPolitica`, `indicadoresDeCarga` (data-model.md).
- [X] T017 [US1] `useCarga` en `consultas.ts`, `CARGA` y `CARGA_SIN_ASIGNAR` en `datosDePrueba.ts`, y `CargaDocente.tsx` (los indicadores, las dos tarjetas con «Ver como tabla» y la lista), según contracts/spa.md.
- [X] T018 [US1] La tercera pestaña en `Tablero.tsx` (`?vista=carga`, entre las otras dos; «Actualizar» pide también la carga) y `Tablero.test.tsx` (+8, contracts/spa.md).
- [X] T019 [US1] `frontend/e2e/tablero.spec.ts`: el Vicerrector abre «Carga docente», filtra por carrera y abre una tabla, con axe.

### Punta a punta

- [X] T020 [US1] Pasos 19 a 22 en `deploy/probar_estado_periodo.sh` (contracts/demostracion.md), sin romper los pasos 0 a 18; shellcheck sin hallazgos.

---

## Phase 3: Polish

- [X] T021 Backend en serie: `./gradlew -q spotlessApply` y `./gradlew --no-parallel spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest`, con 60 % o más de líneas.
- [X] T022 SPA en `node:24-bookworm-slim` (prettier, `tsc -b`, eslint, vitest) y Playwright entero. `git checkout -- frontend/*.tsbuildinfo`.
- [X] T023 Todos los `deploy/probar_*.sh` del workflow en un perfil aislado `COMPOSE_PROJECT_NAME=mdd071prueba`, bajado con `down -v` solo con el visto bueno del autor. Nunca sobre el perfil local del autor ni sobre `/opt/mdd`.
- [X] T024 Gitleaks sobre los cambios y `specs/071-carga-docente/evidencia.md`, con las horas reales frente a las 12 h de D-134.
- [X] T025 El PR «Tablero · Carga docente» (sin `Closes`), cuando el autor lo pida; fusionar **solo con su aprobación**; después del despliegue y con su aprobación, el PR de evidencia.

---

## Dependencies & Execution Order

- T001 bloquea todo. T002 a T004 van en paralelo; T005 después de T004.
- Docentes (T006) y T007 antes de T010. T008 antes de T009; T009 antes de T010 y T011.
- El Dashboard (T012 a T015) después de T003 y T004; puede ir en paralelo con Generación usando el contrato.
- La SPA (T016 a T019) después de T005; T016 en paralelo con el backend.
- T020 después de T011 y T015. La fase 3 al final.

## Implementation Strategy

Una sola historia y un solo PR: el contrato primero, Generación y el Dashboard con sus pruebas, la SPA, el script y la verificación entera.
