---

description: "Tareas de F08-H02: confirmar las horas de los participantes de los proyectos de la unidad"
---

# Tasks: Confirmar las horas de los participantes de los proyectos de la unidad

**Input**: documentos de diseño en `specs/065-confirmar-horas-proyectos/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/cambios.md](contracts/cambios.md) y [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas, y Generación es dominio central: la prueba del dominio va antes y tiene que fallar primero.

**Decisiones**:
- las 3 aclaraciones del autor del 2026-12-02 (en la spec);
- los dos cambios del plan, en research §10;
- D-125, por escribir en T001 con la aprobación del autor;
- D-01, D-16, D-62, D-64, D-77, D-78, D-82, D-83, D-85, D-89, D-94, D-99, D-108, D-113, D-115, D-119 y D-124;
- el glosario §7: «Planificación de la unidad» y «Actividad no lectiva», en T002, con la aprobación del autor.

**Organization**:
- **Fundacional:** el dominio de Generación (el dueño de la actividad, la planificación, el tope y el hash) y la etapa en Aprobación. Bloquea las historias.
- **US1:** confirmar.
- **US2:** el tope.
- **US3:** las reglas.
- **US4:** la etapa, con la configuración por defecto y los siete scripts.
- **US5:** ver la planificación.
- **Cierre.**

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede hacerse en cualquier orden respecto de las otras [P] de su fase.
- **Rutas:** relativas a la raíz. Abreviaturas:
  - `GEN` = `backend/servicios/generacion/src`;
  - `OCS` = `backend/servicios/validacionocs/src`;
  - `DOC` = `backend/servicios/docentes/src`;
  - `REP` = `backend/servicios/reporting/src`;
  - `SPA` = `frontend/src`.

## Convenciones

- **El dueño de una actividad:** exactamente uno de `carrera` y `unidad`. Quien filtra por carrera compara con `Objects.equals`.
- **Una transacción por servicio:** Generación consulta a Docentes antes de abrir la suya. La etapa se pregunta dentro de la transacción, con el bloqueo compartido (D-99).
- **El hash:** una versión sin planificaciones conserva el suyo exacto.
- **Lo congelado:** no se modifica (D-115).
- **El alcance:** `AlcanceDeUnidad`, con «Proyectos» de escritura o de lectura según la operación. Una unidad que no es la del Gestor da el 403 común.
- **Mensajes:** en «tú» (D-74). Los errores, del catálogo con sus 8 columnas.
- **Pruebas:** Mockito solo en la aplicación. En el contrato, tokens con reclamos reales (`AutoridadesDelToken`).

---

## Phase 1: Setup

- [X] T001 Escribir D-125 en `docs/decisiones.md`, con su fila en el índice, según research §1 a §9. Pasar «Siguiente número libre» a D-126.
- [X] T002 Con la aprobación del autor, poner al día el glosario §7 de `~/Downloads/MDD_artefactos_desarrollo/requerimientos_mdd/sdd/modelo_dominio.md` y su `.docx`, según research §11. Antes, guardar las copias `*.antes-F08-H02`.

---

## Phase 2: Foundational

**Purpose**: los contratos, el dominio de Generación y la etapa en Aprobación. Bloquea las historias.

- [X] T003 Contratos, según [contracts/cambios.md](contracts/cambios.md):
  - `contratos/generacion/openapi.yaml`:
    - `confirmarHorasDeUnidad`, `quitarHorasDeUnidad` y `consultarPlanificacionDeUnidad`;
    - el patrón de `unidad`, `^[A-Z0-9_-]{1,20}$`;
    - `ProyectoPosible` con `horasAprobadas` y `unidad`;
    - `carrera` opcional y `unidad` en `ActividadAsignada`, `ActividadGuardada` y `ActividadCongelada`;
    - el 409 nuevo en `asignarActividad`;
    - `PROYECTOS:ESCRITURA` en `consultarActividadesPosibles`;
  - `contratos/docentes/openapi.yaml`: `horas` y `unidad` en los proyectos de `consultarProyectosYCargosDelDocente`;
  - `contratos/comun/errores.md`: los 2 códigos.

  Regenerar las interfaces con Gradle y los tipos de la SPA con `generar:api`.
- [X] T004 [P] Pruebas del dominio en `GEN/test/java/ec/mdd/generacion/dominio/`, sin dobles:
  - **`ActividadNoLectivaTest`:**
    - una con `carrera` o con `unidad` vale;
    - con las dos o con ninguna, error;
    - con `unidad` y sin proyecto, error.
  - **`VersionDistributivoTest`:**
    - `planificacionDe`;
    - `conActividad` de una unidad;
    - `actividadDeUnidad`;
    - `horasContraProyecto`, que suma carreras y unidades;
    - `exigirTopeDelProyecto` pasa justo en lo aprobado y falla por 0,01 con `HorasDelProyectoExcedidas`, que trae las aprobadas y las asignadas.
  - **`ContenidoDelParcialTest`:**
    - el hash de una versión sin planificaciones es el mismo de antes, comparado con un valor fijo;
    - con una planificación, cambia;
    - `deLaUnidad` usa la misma forma canónica.
  - **`HorasDelPeriodoTest` y `ConsolidadoDelPeriodoTest`:** una actividad de la unidad cuenta como de otra en la vista de una carrera y no entra en el consolidado de ninguna carrera.
  - **`ContenidoCongeladoTest`:** `ActividadCongelada` con `unidad`.
- [X] T005 Implementar el dominio, en `GEN/main/java/ec/mdd/generacion/dominio/`. Hace pasar T004.
  - Nuevos: `PlanificacionDeUnidad` y `HorasDelProyectoExcedidas`.
  - Cambian: `ActividadNoLectiva`, `VersionDistributivo`, `ProyectoDelDocente` (con `horasAprobadas` y `unidad`), `HorasDelPeriodo`, `ConsolidadoDelPeriodo`, `ContenidoDelParcial`, `ContenidoCongelado` y `ActividadCongelada`.
- [X] T006 [P] Sumar a `OCS/test/java/ec/mdd/validacionocs/aplicacion/EtapaDelConsolidadoServicioTest.java`: `enPlanificacionDeUnidades` es verdadero solo en `BORRADOR_UNIDADES` con el mismo distributivo; sin proceso o con el de otro distributivo, falso. Implementarlo en `ConsultarEtapaDelConsolidado`, `EtapaDelConsolidadoServicio` y `EtapaParaGeneracion`, y el método nuevo en `GEN/main/java/ec/mdd/generacion/puertos/requeridos/EtapaDelConsolidado.java`.

**Checkpoint**: `./gradlew :servicios:generacion:test :servicios:validacionocs:test` en verde.

---

## Phase 3: User Story 1 - Confirmar las horas de un participante (Priority: P1) 🎯 MVP

**Goal**: el Gestor confirma, corrige y quita horas en su unidad. Cuentan en los totales y quedan en la bitácora.

**Independent Test**: con el distributivo en `BORRADOR_UNIDADES`, `gestion.demo` (`G-INV`) confirma 10 h en `INV-2026-02`. La planificación, la carga horaria y la bitácora lo muestran.

- [X] T007 [US1] Crear `GEN/main/resources/db/migration/generacion/V12__planificacion_de_unidad.sql` según [data-model.md](data-model.md):
  - la tabla `planificacion_unidad (version_id uuid, unidad varchar(20), primary key (version_id, unidad))`, con la llave foránea a `version_distributivo`;
  - en `actividad_no_lectiva`:
    - `carrera` opcional;
    - `unidad varchar(20)`, con la llave foránea `(version_id, unidad)`;
    - `check ((carrera is null) <> (unidad is null))`;
    - `check (unidad is null or proyecto is not null)`;
    - el índice único sobre `(version_id, coalesce(carrera, ''), coalesce(unidad, ''), docente, actividad, coalesce(proyecto, ''))`.
- [X] T008 [US1] Pruebas en `GEN/integrationTest/java/ec/mdd/generacion/RepositorioDistributivosIntegrationTest.java`, con Testcontainers:
  - leer y guardar una planificación y una actividad de la unidad;
  - una de carrera y una de unidad con el mismo docente, actividad y proyecto conviven;
  - la restricción del dueño rechaza las dos vacías.

  Implementarlo en `RepositorioDistributivosJdbc`, con `agregarPlanificacion`.
- [X] T009 [US1] Sumar a `DOC/test/java/ec/mdd/docentes/aplicacion/ConsultarProyectosYCargosServicioTest.java`: cada proyecto trae las horas del participante y la unidad, que es la activa de la gestión del tipo (nula si no hay una sola). Implementarlo en el servicio, en `InternoDocentesControlador` y en su prueba de contrato.
- [X] T010 [US1] Sumar a `GEN/test/java/ec/mdd/generacion/adaptadores/salida/DatosDesdeProcesoDatosTest.java`: `ProyectoDelDocente` con `horasAprobadas` y `unidad`, leídos de `consultarProyectosYCargosDelDocente`. Implementarlo en `DatosDesdeProcesoDatos`.
- [X] T011 [US1] Pruebas en `GEN/test/java/ec/mdd/generacion/aplicacion/ConfirmarHorasDeUnidadServicioTest.java`, con Mockito:
  - confirma: crea la planificación, guarda y registra `ACTIVIDAD_GUARDADA` con `unidad`;
  - corrige: reemplaza las horas y registra las anteriores;
  - la misma no registra (D-94);
  - quita;
  - una actividad que no es del tipo del proyecto: `ProyectoNoValido`;
  - un proyecto de otra unidad o en el que no participa: `ProyectoNoValido`;
  - un periodo cerrado o sin distributivo;
  - sin horas suficientes, el aviso (D-78);
  - el docente y sus proyectos se consultan antes de abrir la transacción;
  - si el proceso de Docentes no responde, no se guarda ni se registra nada.
- [X] T012 [US1] Implementar el puerto `GEN/main/java/ec/mdd/generacion/puertos/entrada/ConfirmarHorasDeUnidad.java`, con `SolicitudDeConfirmacion` y `ConfirmacionQuitada`, y `GEN/main/java/ec/mdd/generacion/aplicacion/ConfirmarHorasDeUnidadServicio.java`, con su bean. Hace pasar T011.
- [X] T013 [US1] Pruebas de contrato en `GEN/test/java/ec/mdd/generacion/adaptadores/entrada/PlanificacionDeUnidadContratoTest.java`, con tokens reales:
  - el Gestor de `G-INV` confirma: 200;
  - en `G-VIN`: el 403 común;
  - sin unidad: `COMUN_UNIDAD_SIN_INDICAR`;
  - sin `proyecto`: 400;
  - horas inválidas en los límites (0, -1, 2,555, 40,01): 400; 40 y 0,01: 200;
  - quitar: 204;
  - un Coordinador: 403.

  Actualizar `PermisosGeneracionTest` y `ErroresGeneracionTest`.
- [X] T014 [US1] Implementar `confirmarHorasDeUnidad` y `quitarHorasDeUnidad` en un controlador nuevo, `GEN/main/java/ec/mdd/generacion/adaptadores/entrada/PlanificacionDeUnidadControlador.java`, con `AlcanceDeUnidad`. Agregar los códigos a `ErroresGeneracion`. Hace pasar T013.
- [X] T015 [US1] Sumar a `GEN/test/java/ec/mdd/generacion/aplicacion/ConsultarCargaHorariaServicioTest.java` y a `GEN/test/java/ec/mdd/generacion/dominio/ContenidoCongeladoTest.java`: la actividad de la unidad suma en los totales (FR-012) y queda en lo congelado con su `unidad`.

**Checkpoint**: el primer escenario del issue pasa por la API.

---

## Phase 4: User Story 2 - No pasar de las horas aprobadas (Priority: P1)

**Goal**: el tope común, en las dos vías.

**Independent Test**: con 10 h aprobadas, confirmar 12 h da 409 con 10 aprobadas. Con 4 h de una carrera, confirmar 8 h da 409 y 6 h da 200.

- [X] T016 [US2] Sumar a `ConfirmarHorasDeUnidadServicioTest`, `AsignarActividadServicioTest` y `PlanificacionDeUnidadContratoTest`:
  - el tope con lo de una carrera;
  - el Coordinador también choca con lo confirmado por el Gestor;
  - 409 `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS`, con `aprobadas` y `asignadas` en los detalles.

  Implementarlo en los dos servicios, con `exigirTopeDelProyecto` dentro de la transacción, y en `ActividadesControlador`.

---

## Phase 5: User Story 3 - Las reglas de cualquier asignación (Priority: P1)

**Goal**: las reglas duras, como en la actividad del Coordinador.

**Independent Test**: un docente de tiempo completo con su dedicación llena da 409 `GENERACION_HORAS_EXCEDIDAS`.

- [X] T017 [US3] Sumar a `ConfirmarHorasDeUnidadServicioTest` y `PlanificacionDeUnidadContratoTest`:
  - `GENERACION_HORAS_EXCEDIDAS` y `GENERACION_TOPE_DE_CLASE` (RN-13), con las horas en los detalles, sin guardar;
  - una blanda no impide guardar (research §8).

  Usar `ReglasDeLaAsignacion` en `ConfirmarHorasDeUnidadServicio`.

---

## Phase 6: User Story 4 - Solo en la etapa de unidades (Priority: P1)

**Goal**: la etapa activa por defecto, el rechazo fuera de ella y los scripts al día.

**Independent Test**: enviar todos los parciales deja `BORRADOR_UNIDADES`. En `BORRADOR_CARRERA` y en `EN_CONSOLIDACION`, confirmar da 409.

- [X] T018 [US4] Sumar a `ConfirmarHorasDeUnidadServicioTest` y `PlanificacionDeUnidadContratoTest`: fuera de la etapa, 409 `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES` con la etapa, sin guardar ni quitar. Implementarlo con `enPlanificacionDeUnidades`, dentro de la transacción.
- [X] T019 [US4] Cambiar `OCS/main/resources/flujo-por-defecto.yaml`: `BORRADOR_UNIDADES` con `activa: true`, y su comentario (research §4). Poner al día `ProcesoAprobacionTest`, `MensajesDeTransicionTest` y `ConfiguracionContratoTest`, y sumar:
  - el último parcial lleva a `BORRADOR_UNIDADES`, con la notificación a `GESTOR_UNIDAD`;
  - el Gestor avanza a `EN_CONSOLIDACION`;
  - la reforma sigue volviendo a `EN_CONSOLIDACION` (D-113);
  - con una configuración cargada que desactiva `BORRADOR_UNIDADES`, el último parcial lleva a `EN_CONSOLIDACION` y confirmar responde 409 (FR-001);
  - la notificación de `BORRADOR_UNIDADES` lleva al Gestor a «Proyectos» (US4, escenario 2). Hoy lleva a `/`: cambiar el enlace a `/proyectos` en `MensajesDeTransicion.ENLACES` (`OCS/main/java/ec/mdd/validacionocs/dominio/MensajesDeTransicion.java`), en la tabla de `SPA/navegacion/enlaces.test.ts` y en la tabla de enlaces del contrato de eventos de F16-H01.
- [X] T020 [US4] Sumar a `ParcialesDelDistributivoServicioTest`: la versión nueva de una reforma copia las planificaciones y sus actividades. Implementarlo en `ParcialesDelDistributivoServicio`.
- [X] T021 [US4] Ajustar los siete scripts que esperan `EN_CONSOLIDACION` después del último parcial. Cada uno suma un paso en que `gestion.demo` avanza `BORRADOR_UNIDADES`, con su verificación:
  - `deploy/probar_avance.sh`;
  - `deploy/probar_aprobacion.sh`;
  - `deploy/probar_consolidado_en_revision.sh`;
  - `deploy/probar_devolucion.sh`;
  - `deploy/probar_documento_firmable.sh`;
  - `deploy/probar_rechazo_en_firma.sh`;
  - `deploy/probar_revision.sh`.

  Correr shellcheck.

---

## Phase 7: User Story 5 - Ver la planificación de la unidad (Priority: P2)

**Goal**: el Gestor ve, por participante, lo aprobado, lo confirmado, lo de las carreras y lo que queda.

**Independent Test**: dos participantes confirmados y uno pendiente, con lo de una carrera.

- [X] T022 [US5] Sumar a `PlanificacionDeUnidadContratoTest`:
  - `consultarPlanificacionDeUnidad` devuelve `etapaAbierta`, las confirmaciones y `deLasCarreras` (código, docente, proyecto y horas);
  - sin distributivo, `creado` es falso;
  - otra unidad, el 403 común.

  Implementar `ConsultarPlanificacionDeUnidad` y su servicio, y la operación en el controlador.
- [X] T023 [US5] Sumar a `ActividadesContratoTest`: las actividades del periodo muestran las de la unidad con `unidad` (FR-014). Implementarlo en `ActividadesControlador`.
- [X] T024 [P] [US5] Sumar a `REP/test/java/ec/mdd/reporting/dominio/FilasParaSigaTest.java` y a `REP/test/java/ec/mdd/reporting/adaptadores/salida/ClientesDeReportingTest.java`, que prueba `ContenidoDesdeGeneracion`:
  - una actividad de la unidad sale en el CSV con el código de la unidad como carrera (D-125);
  - en el reporte, con su proyecto.

  Implementarlo en `REP/main/java/ec/mdd/reporting/adaptadores/salida/ContenidoDesdeGeneracion.java`.
- [X] T025 [US5] Pruebas en `SPA/pantallas/proyectos/Proyectos.test.tsx` y `SPA/pantallas/proyectos/DialogoDeConfirmacion.test.tsx`:
  - **Por participante:** aprobadas, confirmadas, las de las carreras con su carrera, y lo que queda.
  - **Con la etapa abierta:**
    - «Confirmar horas», con la actividad filtrada por el tipo; en prácticas, elegida sola;
    - las horas, validadas en la pantalla (principio XIV);
    - corregir y quitar;
    - el 409 del tope y el de las reglas, con su aviso;
    - el resultado, anunciado.
  - **Fuera de la etapa:** sin acciones y con el motivo.
- [X] T026 [US5] Implementar las consultas en `SPA/pantallas/proyectos/consultas.ts`, las columnas en `DetalleDelProyecto.tsx` y el diálogo en `SPA/pantallas/proyectos/DialogoDeConfirmacion.tsx`. Hace pasar T025.
- [X] T027 [US5] `frontend/e2e/proyectos-unidad.spec.ts`: confirmar con el teclado, con `simularApi` y axe sobre el diálogo, ya en opacidad 1.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [X] T028 `deploy/probar_horas_unidad.sh`, según [quickstart.md](quickstart.md) y research §12, con su paso en `.github/workflows/perfil-consolidado.yml`. Debe:
  - cargar las cargas 01 a 09 y crear el distributivo;
  - enviar todos los parciales, que llevan a `BORRADOR_UNIDADES`;
  - confirmar, comprobar el tope (solo y con una carrera), una regla dura y otra unidad;
  - comprobar los totales y la bitácora;
  - avanzar y comprobar el rechazo fuera de la etapa;
  - medir SC-007;
  - limpiar lo creado.

  Correr shellcheck y pasar todo en un perfil aislado.
- [ ] T029 Crear `specs/065-confirmar-horas-proyectos/evidencia.md`, con los casos límite que cubre la lógica existente sin prueba propia (dos Gestores con la misma unidad, D-83; el docente que pasa a inactivo, el panel de F10-H01), y verificar:
  - el backend completo con su cobertura (80 % en el motor de reglas);
  - la SPA: tipos, ESLint, Prettier, Vitest y Playwright con las versiones del lockfile;
  - los ocho scripts y el perfil consolidado entero en un perfil aislado;
  - shellcheck y Gitleaks.

  Commit, push y PR en borrador con `Refs #262`; marcarlo listo cuando el CI pase.
- [ ] T030 Fusionar solo con la aprobación del autor. Después:
  - verificar el despliegue en el equipo de demostración;
  - la comprobación del autor (enviar los parciales de 2026-I, confirmar con `gestion.demo` y medir SC-001);
  - el PR de evidencia con `Closes #262`.

---

## Dependencies & Execution Order

- **T001 y T002:** antes de todo el código.
- **Fundacional:** T003 antes del código. T004 antes de T005. T006 puede ir en paralelo con T004 y T005.
- **US1:**
  - T007 antes de T008;
  - T009 y T010 en orden;
  - T011 y T012 dependen de T005, T008 y T010;
  - T013 y T014 dependen de T012;
  - T015 al final.
- **US2, US3 y US4:** dependen de US1. Las tres tocan `ConfirmarHorasDeUnidadServicio`, así que van en orden. T019 a T021 pueden ir en paralelo con US2 y US3.
- **US5:** depende de US1. T024 es [P].
- **Cierre:** al final.

## Parallel Example

```text
Después de T003: T004 (dominio de Generación) y T006 (la etapa en Aprobación) a la vez.
Después de T014: T019 a T021 (la configuración y los scripts) a la par de T016 a T018.
T024 (Reporting) en cualquier momento después de T005.
```

## Implementation Strategy

- **MVP:** las fases 1 a 3. Confirmar por la API, con la etapa ya consultada pero con la configuración vieja.
- **Después:** el tope, las reglas y la etapa activa (fases 4 a 6). Ahí la historia queda completa por la API.
- **Al final:** la pantalla y el cierre.
- Cada fase deja el sistema en verde. T021 va junto con T019: sin él, el perfil consolidado falla.
