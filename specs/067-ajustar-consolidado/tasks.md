---

description: "Tareas de F11-H01: ajustar el consolidado en la revisión del Vicerrectorado"
---

# Tasks: Ajustar el consolidado en la revisión del Vicerrectorado

**Input**: documentos de diseño en `specs/067-ajustar-consolidado/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/) y [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas: la prueba del dominio va antes y tiene que fallar primero.

**Decisiones**:
- las aclaraciones del autor del 2026-12-05 (en la spec);
- D-127, por escribir en T001 con la aprobación del autor;
- D-16, D-64, D-83, D-94, D-99, D-100, D-105, D-106, D-113, D-125;
- MD-01, MD-04 y MD-07 del modelo de dominio;
- el glosario §7: «Ajuste del Vicerrector» y la operación `crearVersionNueva()`, en T002, con la aprobación del autor.

**Organization**:
- **Fundacional:** los contratos, la migración, el dominio del ajuste y la pregunta a Aprobación. Bloquea las historias.
- **US1:** ajustar una propuesta o una actividad, y la versión nueva.
- **US2:** las reglas, el panel y la lista de ajustes en el consolidado.
- **US3:** no aprobar con inconsistencias abiertas.
- **US4:** solo el rol de la etapa.
- **Cierre.**

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede hacerse en cualquier orden respecto de las otras [P] de su fase.
- **Rutas:** relativas a la raíz. Abreviaturas:
  - `GEN` = `backend/servicios/generacion/src`;
  - `OCS` = `backend/servicios/validacionocs/src`;
  - `SPA` = `frontend/src`.

## Convenciones

- **Una transacción de Generación por ajuste:** `bloquearVigente` (D-83), luego `revisionParaAjustar` (con el bloqueo compartido de Aprobación), luego la validación, la versión nueva si hace falta, el cambio, el `ajuste` y la bitácora.
- **El orden del «Cuándo»** ([contracts/generacion.md](contracts/generacion.md)): periodo cerrado, sin distributivo, fuera de la revisión (409 con la etapa), rol de otra etapa (403 común), versión congelada.
- **El motivo:** «De 10 a 500 caracteres, sin los espacios de los extremos». En el contrato, `minLength: 10` y `maxLength: 500`; en el dominio, `MotivoDelAjuste`.
- **D-94:** un ajuste que no cambia nada no crea versión ni ajuste, y responde 200 sin `ajuste`. Se compara antes de crear la versión.
- **El modo de la carrera no cambia:** sus pruebas de hoy pasan sin tocarlas.
- **Mensajes:** en «tú» (D-74). Los errores, del catálogo con sus 8 columnas.
- **Pruebas:** Mockito solo en la aplicación. En el contrato, tokens con reclamos reales (`AutoridadesDelToken`).

---

## Phase 1: Setup

- [X] T001 Con la aprobación del autor, escribir D-127 en `docs/decisiones.md`, con su fila en el índice, según research §10. Anotar en D-99 y D-100 que D-127 los precisa. Pasar «Siguiente número libre» a D-128.
- [X] T002 Con la aprobación del autor, poner al día el glosario de `~/Downloads/MDD_artefactos_desarrollo/requerimientos_mdd/sdd/modelo_dominio.md` y su `.docx`, según research §10:
  - la fila «Ajuste del Vicerrector» (línea 358): «Cambio que el rol de EN_REVISION_VRA hace con un motivo: una propuesta, una actividad o la justificación de una blanda. El primer ajuste de cada revisión crea una versión nueva, que recibe los demás.», con D-127;
  - las operaciones de `VersionDistributivo` (línea 137): `crearVersionNueva()` la ordena Aprobación, salvo en un ajuste (D-127).

  Antes, guardar las copias `*.antes-F11-H01`.

---

## Phase 2: Foundational

- [X] T003 Contratos, según [contracts/generacion.md](contracts/generacion.md) y [contracts/validacionocs.md](contracts/validacionocs.md):
  - en `contratos/generacion/openapi.yaml`:
    - la etiqueta `Ajustes` y las 8 operaciones de `…/ajustes`, con sus esquemas `AjusteDePropuesta`, `RetiroEnAjuste`, `AjusteDeActividad`, `AjusteRegistrado`, `ResultadoDelAjusteDePropuesta` y `AjustesDeLaVersion`;
    - `motivo`: `type: string`, `minLength: 10`, `maxLength: 500`, obligatorio;
    - `x-mdd-permiso: DISTRIBUTIVO:ESCRITURA` en las de escritura y `[CONSOLIDACION:LECTURA, DISTRIBUTIVO:LECTURA]` en `consultarAjustes`;
    - `version {numero, motivo?}` en la respuesta de `consultarConsolidado`, con el enum `RECHAZO_EN_FIRMA`, `REFORMA`, `AJUSTE`;
  - en `contratos/validacionocs/openapi.yaml`: el 409 de `aprobarContenido` suma `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS`, y `AccionDelFlujo` suma `AJUSTAR`;
  - en `contratos/comun/errores.md`: `GENERACION_FUERA_DE_LA_REVISION` (409) y `GENERACION_MOTIVO_INVALIDO` (400) con sus 8 columnas, y el «Cuándo» de `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS` suma aprobar el contenido;
  - la acción `DISTRIBUTIVO_AJUSTADO` en el catálogo de acciones de la bitácora de Usuarios.

  Regenerar los clientes de la SPA y comprobar que compilan los dos módulos.
- [X] T004 [P] `GEN/main/resources/db/migration/generacion/V13__ajuste_del_vicerrector.sql`, según [data-model.md](data-model.md):
  - recrear `version_distributivo_motivo_check` con `motivo in ('RECHAZO_EN_FIRMA', 'REFORMA', 'AJUSTE')`;
  - la tabla `ajuste`: `id uuid` llave primaria; `version_id uuid not null` con llave foránea a `version_distributivo`; `tipo varchar(30) not null` con `check (tipo in ('PROPUESTA_GUARDADA', 'PROPUESTA_QUITADA', 'ACTIVIDAD_GUARDADA', 'ACTIVIDAD_QUITADA', 'INCONSISTENCIA_JUSTIFICADA'))`; `carrera varchar(20)` y `unidad varchar(20)` con «a lo sumo una de las dos»; `docente varchar(13)`; `objeto jsonb not null`; `anterior jsonb` y `nuevo jsonb`; `motivo varchar(500) not null` con `check (char_length(motivo) between 10 and 500 and motivo = btrim(motivo))`; `ajustado_por varchar(64) not null`; `ajustado_en timestamptz not null`;
  - el índice `(version_id, ajustado_en)`;
  - `revoke update, delete, truncate on ajuste from current_user`;
  - recrear `registro_cambio_accion_check`: buscar con `grep -l registro_cambio_accion_check GEN/main/resources/db/migration/generacion/*.sql` la última migración que lo recrea, copiar su lista exacta y sumar `DISTRIBUTIVO_AJUSTADO`.

  Con el comentario de cabecera de las demás migraciones.
- [X] T005 [P] Pruebas del dominio de Generación en `GEN/test/java/ec/mdd/generacion/dominio/`, sin dobles:
  - `MotivoDelAjusteTest`: recorta los extremos; 9 caracteres o solo espacios lanzan `MotivoInvalido`; 10 y 500 pasan; 501 falla;
  - `AjusteTest`: `PROPUESTA_*` exigen carrera y no unidad; `ACTIVIDAD_*` exigen una de las dos; `INCONSISTENCIA_JUSTIFICADA` admite ninguna;
  - `RevisionEnCursoTest`: la vigente `AJUSTE` creada después del inicio está incluida; creada antes (otra revisión) no; una vigente `RECHAZO_EN_FIRMA` o sin motivo no;
  - en `VersionDistributivoTest`: `exigirAjustable()` pasa con EDITABLE aunque los parciales estén enviados, lanza `VersionCongelada` con CONGELADA y `ParcialNoEditable` con ANULADA.
- [X] T006 Implementar el dominio en `GEN/main/java/ec/mdd/generacion/dominio/`: `MotivoDelAjuste`, `MotivoInvalido` (código `GENERACION_MOTIVO_INVALIDO`), `TipoDeAjuste`, `Ajuste`, `RevisionEnCurso`, `FueraDeLaRevision` (código `GENERACION_FUERA_DE_LA_REVISION`, con la etapa) y `VersionDistributivo.exigirAjustable()`. Sumar `AJUSTE` a `GEN/main/java/ec/mdd/generacion/puertos/entrada/MotivoDeVersion.java`. Hace pasar T005.
- [X] T007 [P] Pruebas de Validación OCS para la pregunta:
  - `OCS/test/java/ec/mdd/validacionocs/aplicacion/EtapaDelConsolidadoServicioTest.java`: `revisionParaAjustar` responde `Permitida(inicio)` en EN_REVISION_VRA con el rol de la etapa; `RolDeOtraEtapa` sin él; `FueraDeLaRevision` con la etapa en las demás; `FueraDeLaRevision("BORRADOR_CARRERA")` sin proceso o con otro distributivo; el inicio es el de la última transición a EN_REVISION_VRA, también después de un rechazo en firma (D-105); con una configuración del flujo que desactiva EN_REVISION_VRA, nunca responde `Permitida` (US4 escenario 4);
  - una prueba de integración de `RepositorioProceso.inicioDeLaEtapa` en `OCS/integrationTest/` (Testcontainers), con el estilo de las existentes.
- [X] T008 Implementar, según [contracts/validacionocs.md](contracts/validacionocs.md):
  - en Generación, el tipo sellado `RevisionParaAjustar` (`Permitida`, `FueraDeLaRevision`, `RolDeOtraEtapa`) y el método `revisionParaAjustar(periodo, distributivoCreadoEn, roles)` en `GEN/main/java/ec/mdd/generacion/puertos/requeridos/EtapaDelConsolidado.java`;
  - en Validación OCS, `RepositorioProceso.inicioDeLaEtapa` y su adaptador JDBC, `EtapaDelConsolidadoServicio.revisionParaAjustar` (con el bloqueo compartido de `admiteCambios` y el rol de la etapa de la copia de la configuración), y `OCS/main/java/ec/mdd/validacionocs/adaptadores/entrada/EtapaParaGeneracion.java`.

  Los dobles de `EtapaDelConsolidado` en las pruebas de Generación implementan el método nuevo. Hace pasar T007.

  > Hecho de otra forma: el inicio de la revisión lo calcula `ProcesoAprobacion.inicioDeLaRevision()` con las transiciones que ya carga `RepositorioProceso.de`, dentro del bloqueo compartido; no hizo falta `RepositorioProceso.inicioDeLaEtapa`. Aprobación responde `PermisoDeAjuste` y `EtapaParaGeneracion` lo traduce a `RevisionParaAjustar`. La prueba de integración está en `EtapaDelConsolidadoIntegrationTest`.

**Checkpoint**: el dominio y la pregunta están listos; nada visible cambia todavía.

---

## Phase 3: User Story 1 - Ajustar una asignación o una actividad (Priority: P1) 🎯 MVP

**Goal**: el Vicerrector, en la revisión, cambia el docente de un paralelo o una actividad de una carrera o una unidad, con un motivo; el primer ajuste crea la versión nueva y los demás van a ella.

**Independent Test**: [quickstart.md](quickstart.md) §1 y §2, o los pasos 1, 2, 3 y 5 de `probar_ajuste_revision.sh`.

### Tests for User Story 1

- [X] T009 [P] [US1] `GEN/test/java/ec/mdd/generacion/aplicacion/AjustarDistributivoServicioTest.java` (Mockito):
  - el primer ajuste de la revisión llama a `crearVersionNueva(vigente, AJUSTE, quien, momento)` y aplica el cambio en la nueva; el segundo (vigente `AJUSTE` creada después del inicio) no la llama;
  - un ajuste después de una revisión anterior (vigente `AJUSTE` creada antes del inicio) crea otra;
  - el ajuste se guarda con el tipo, el objeto, lo anterior, lo nuevo y el motivo, y la bitácora recibe una sola entrada `DISTRIBUTIVO_AJUSTADO` con `versionCreada`;
  - D-94: el mismo docente o las mismas horas no crean versión, ni ajuste, ni entrada;
  - las cinco operaciones: propuesta (guardar y quitar), actividad de carrera, actividad de unidad y justificación;
  - `ajustes(periodo)` devuelve el número, el motivo y la lista del más reciente al más viejo.
- [X] T010 [P] [US1] Sumar a `GEN/integrationTest/java/ec/mdd/generacion/RepositorioDistributivosIntegrationTest.java`: V13; `crearVersionNueva` con `AJUSTE` deja la anterior EDITABLE y sin tocar; `guardarAjuste` y `ajustesDe` en orden; `update` y `delete` sobre `ajuste` fallan; dos ajustes simultáneos (dos hilos con `bloquearVigente`) dejan una sola versión nueva y dos ajustes.
- [X] T011 [P] [US1] `GEN/test/java/ec/mdd/generacion/adaptadores/entrada/AjustesContratoTest.java`, con el estilo de `PropuestaContratoTest` y tokens del Vicerrector: las 8 operaciones responden según el contrato; el motivo ausente o fuera del largo da 400 `COMUN_SOLICITUD_INVALIDA`; recortado corto da 400 `GENERACION_MOTIVO_INVALIDO`; la respuesta trae `ajuste {version, versionCreada, id}`. Sumar los dos códigos a `ErroresGeneracionTest`.

### Implementation for User Story 1

- [X] T012 [US1] Separar en `ProponerDocenteServicio`, `AsignarActividadServicio`, `ConfirmarHorasDeUnidadServicio` y `JustificarInconsistenciaServicio` (en `GEN/main/java/ec/mdd/generacion/aplicacion/`) la validación, que se comparte, de la exigencia del modo de la carrera (`exigirEditable(carrera)`, la etapa de unidades, lo propio, D-99). Exponer la validación y la aplicación para `AjustarDistributivoServicio`, sin cambiar su comportamiento. Las pruebas existentes siguen pasando sin cambios.

  > Hecho con un «modo de edición» (`ModoDeEdicion`): `ModoDeLaCarrera` exige lo de hoy y `ModoDelAjuste` exige la versión no congelada, pregunta a Aprobación, elige la versión de destino solo cuando el cambio cambia algo (D-94) y registra el ajuste. Las operaciones de las carreras reciben el modo; sus pruebas pasan sin cambios. Además, el detalle de `PROPUESTA_GUARDADA` y `PROPUESTA_QUITADA` en la bitácora suma la carrera.
- [X] T013 [US1] Sumar a `RepositorioDistributivos` y a `RepositorioDistributivosJdbc` `creadaEn(periodo, numero)`, `guardarAjuste(Ajuste)` y `ajustesDe(versionId)`. `COPIAS` no suma `ajuste`. Hace pasar T010.
- [X] T014 [US1] El puerto de entrada `GEN/main/java/ec/mdd/generacion/puertos/entrada/AjustarDistributivo.java`, con sus solicitudes (usuario, roles, motivo) y resultados, y `GEN/main/java/ec/mdd/generacion/aplicacion/AjustarDistributivoServicio.java`, con la transacción de las convenciones. Registrar el bean. Hace pasar T009.
- [X] T015 [US1] `GEN/main/java/ec/mdd/generacion/adaptadores/entrada/AjustesControlador.java`: las 8 operaciones, con `hasAuthority('PERMISO_DISTRIBUTIVO:ESCRITURA')` en las de escritura y la lectura del contrato en `consultarAjustes`; los roles del token, como `FlujoControlador.solicitante`. En `ErroresGeneracion`, `MotivoInvalido` (400) y `FueraDeLaRevision` (409 con `detalles.etapa`). Sumar las operaciones a `VerificadorDePermisos`. Hace pasar T011.
- [X] T016 [US1] Validación OCS: `AccionDelProceso.AJUSTAR` en `OCS/main/java/ec/mdd/validacionocs/dominio/AccionDelProceso.java`, ofrecida en `ProcesoAprobacion` junto a `APROBAR_CONTENIDO` (rol de EN_REVISION_VRA, en esa etapa, con el periodo abierto), y su traducción a `AccionDelFlujo`. Pruebas en `ProcesoAprobacionTest` y en `FlujoContratoTest`, también que sin EN_REVISION_VRA en la configuración no se ofrece `AJUSTAR`.
- [X] T017 [US1] SPA, el campo del motivo: `SPA/pantallas/comun/CampoDeMotivo.tsx`, con la etiqueta «Motivo del ajuste», la ayuda «De 10 a 500 caracteres. Queda en el consolidado y en la bitácora.» (`aria-describedby`), la validación al escribir con el recorte y el error del servidor (`aria-invalid`). `SPA/pantallas/comun/ajustes.ts` con las llamadas a `…/ajustes` y el hook que lee `AJUSTAR` de las acciones del flujo. Prueba en `CampoDeMotivo.test.tsx`. Sumar los dos códigos a `SPA/errores/mensajes.ts`.
- [X] T018 [US1] SPA, «Oferta y propuesta de docentes» (`SPA/pantallas/oferta/`): con `AJUSTAR`, el aviso arriba, «Ajustar docente» y «Quitar» en todas las carreras; los diálogos de `DialogosDeOferta.tsx` suman el motivo y llaman a `ajustarPropuesta` y `quitarPropuestaEnAjuste`; el anuncio `role="status"` «Ajuste guardado en la versión N». Pruebas en `Oferta.test.tsx`.
- [X] T019 [US1] SPA, «Actividades no lectivas» (`SPA/pantallas/actividades/`): con `AJUSTAR`, «Asignar» y «Quitar» con el motivo en todas las carreras (`DialogoAsignar.tsx`); la sección «Planificación de las unidades» con `ActividadesDelPeriodo.unidades`, de solo lectura fuera del ajuste y con sus acciones dentro. Pruebas en `Actividades.test.tsx`.
- [X] T020 [US1] Playwright con axe: `frontend/e2e/oferta.spec.ts` (ajustar el docente con el motivo y el error del motivo corto) y `frontend/e2e/actividades.spec.ts` (una actividad de carrera y otra de unidad), con las respuestas en `frontend/e2e/simulacion.ts`. El foco vuelve al botón que abrió el diálogo.

**Checkpoint**: el Vicerrector ajusta y la versión nueva queda con los ajustes.

---

## Phase 4: User Story 2 - La validación y el panel se recalculan (Priority: P1)

**Goal**: el ajuste cumple las mismas reglas; el panel, los totales y el consolidado muestran el resultado, la versión y la lista de ajustes; el Vicerrector justifica blandas.

**Independent Test**: [quickstart.md](quickstart.md) §3 y §4.

### Tests for User Story 2

- [X] T021 [P] [US2] Sumar a `AjustarDistributivoServicioTest`: horas excedidas, tope de clase y RN-19 dura no guardan nada ni crean versión; RN-19 blanda sin texto devuelve la advertencia sin `ajuste`, y con texto guarda; el tope del proyecto y la actividad fuera del catálogo en la unidad; la justificación de una dura da `GENERACION_INCONSISTENCIA_DURA`; un docente inactivo da `GENERACION_DOCENTE_NO_ACTIVO`, y un proyecto que dejó de ser asignable, el código de hoy de la asignación de la carrera; con el periodo cerrado, `GENERACION_PERIODO_CERRADO`.
- [X] T022 [P] [US2] Sumar a `GEN/test/java/ec/mdd/generacion/aplicacion/ConsultarConsolidadoServicioTest.java`: el consolidado trae `version {numero, motivo}`; con el motivo `AJUSTE`, `desactualizado` es `false` aunque el contenido cambió; con otro motivo se calcula como hoy. Sumar el caso a `ConsolidadoContratoTest`. Sumar a `PanelContratoTest` (o a la prueba del servicio del panel) y a la de la carga horaria que, después de un ajuste que crea la versión N+1, el panel y los totales del docente se calculan sobre la N+1 (FR-005).

### Implementation for User Story 2

- [X] T023 [US2] Completar lo que T021 encuentre en `AjustarDistributivoServicio`: la validación compartida (T012) va antes de crear la versión. Hace pasar T021.
- [X] T024 [US2] `ConsultarConsolidadoServicio` y su controlador: la versión y la regla de «desactualizado» (research §7). Hace pasar T022.
- [X] T025 [US2] SPA, «Consolidado del periodo» (`SPA/pantallas/consolidado/`): «Versión N · ajuste del Vicerrector»; la tabla «Ajustes de la revisión» con su `caption` (cuándo, quién, carrera o unidad, docente, anterior → nuevo, motivo), oculta sin ajustes; con `AJUSTAR`, los enlaces «Ajustar propuestas», «Ajustar actividades» y «Justificar inconsistencias». Pruebas en `Consolidado.test.tsx`.
- [X] T026 [US2] (FR-016) SPA, «Panel de inconsistencias» (`SPA/pantallas/inconsistencias/`): con `AJUSTAR`, «Justificar» llama a `justificarEnAjuste` y el diálogo dice que queda como un ajuste de la revisión. Pruebas en `Inconsistencias.test.tsx`.
- [X] T027 [US2] Playwright con axe: `frontend/e2e/consolidado.spec.ts` (la versión y la tabla de ajustes) e `frontend/e2e/inconsistencias.spec.ts` (justificar en la revisión).

**Checkpoint**: el consolidado muestra qué cambió y por qué.

---

## Phase 5: User Story 3 - No aprobar con inconsistencias abiertas (Priority: P1)

**Goal**: aprobar exige 0 duras y 0 blandas sin justificar, y no congela si no.

**Independent Test**: [quickstart.md](quickstart.md) §5, o los pasos 8 y 9 del script.

- [X] T028 [P] [US3] Pruebas: en `OCS/test/java/ec/mdd/validacionocs/dominio/ProcesoAprobacionTest.java`, `validarAprobacion(quien, condiciones)` lanza `InconsistenciasAbiertas` con duras o blandas mayores que 0 y pasa con 0; en `FlujoDelDistributivoServicioTest`, `aprobarContenido` con inconsistencias no llama a congelar, no registra transición ni bitácora; en `FlujoContratoTest`, el 409 con el detalle `inconsistencias`.
- [X] T029 [US3] Implementar la sobrecarga `validarAprobacion(quien, CondicionesDeRevision)` en `ProcesoAprobacion` y usarla en `FlujoDelDistributivoServicio.aprobarContenido`, pidiendo las condiciones a Generación como `enviarARevision`, antes de congelar. Hace pasar T028.
- [X] T030 [US3] SPA: en `SPA/pantallas/comun/DialogoDeAprobacion.tsx`, el error `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS` al aprobar muestra las cuentas y el enlace al panel, como en el envío a revisión. Pruebas en `DialogoDeAprobacion.test.tsx`, y un caso en `frontend/e2e/flujo.spec.ts`.

**Checkpoint**: no se puede aprobar un distributivo con inconsistencias abiertas.

---

## Phase 6: User Story 4 - Solo el rol de la etapa (Priority: P1)

**Goal**: nadie más ajusta, y fuera de EN_REVISION_VRA nadie ajusta.

**Independent Test**: [quickstart.md](quickstart.md) §6, o los pasos 6 y 10 del script.

- [X] T031 [P] [US4] Sumar a `AjustesContratoTest`, con tokens reales: el Responsable de consolidación y el Coordinador reciben 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`; un token con `DISTRIBUTIVO:ESCRITURA` sin el rol de la etapa recibe el mismo 403 (`RolDeOtraEtapa`); fuera de la revisión, 409 `GENERACION_FUERA_DE_LA_REVISION` con la etapa; congelada, 409 `GENERACION_VERSION_CONGELADA`; periodo cerrado, 409 `GENERACION_PERIODO_CERRADO`, en el orden de las convenciones. Sumar a `AjustarDistributivoServicioTest` que ninguno de esos casos crea versión.
- [X] T032 [US4] Hacer pasar T031: el orden del «Cuándo» en `AjustarDistributivoServicio` y la traducción de `RolDeOtraEtapa` a `AccessDeniedException` en `AjustesControlador`. Comprobar que `justificarInconsistencia` sigue dando 409 `GENERACION_CONSOLIDADO_EN_REVISION` en la revisión, también al Vicerrector.
- [X] T033 [US4] SPA: sin `AJUSTAR`, ninguna pantalla ofrece ajustar ni muestra el aviso. Casos en `Oferta.test.tsx`, `Actividades.test.tsx` y `Consolidado.test.tsx`.

**Checkpoint**: las cuatro historias funcionan por separado.

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T034 `deploy/probar_ajuste_revision.sh`, según [contracts/demostracion.md](contracts/demostracion.md), con su paso en `.github/workflows/perfil-consolidado.yml`. Pasos 0 a 11; en el paso 1, además, comprueba que el panel y la carga horaria del docente reflejan la versión N+1 (FR-005). Mide SC-001 y SC-006. La limpieza borra `generacion.ajuste` antes que las versiones, con el superusuario y `session_replication_role = replica`. Correr shellcheck y pasar el script y todos los `probar_*.sh` en un perfil aislado (`COMPOSE_PROJECT_NAME=mdd067prueba`), y después `down -v`.
- [X] T035 Correr en `backend/` `./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest`, y en la SPA (con Docker) lint, tipos, Vitest y Playwright con axe. Corregir lo que falle.
- [X] T036 Crear `specs/067-ajustar-consolidado/evidencia.md`, con las pruebas, el script, los casos límite, los criterios SC-001 a SC-007 y el quickstart; marcar como deducido lo que no se vio en pantalla.
- [X] T037 Abrir el PR y fusionar solo con la aprobación del autor (fusionado el #306; antes, el #307 de las imágenes, D-128). Después:
  - [X] comprobar el despliegue en la demo, en solo lectura (`c92f751b`, V13, las rutas y los textos);
  - [ ] la comprobación del autor del quickstart, con SC-001 (exige llevar un periodo a EN_REVISION_VRA);
  - [X] el PR de evidencia con `Closes #264`.

---

## Dependencies & Execution Order

- **T001 y T002:** antes de todo el código.
- **Fundacional:** T003 antes del código. T004, T005 y T007 en paralelo. T005 antes de T006; T007 antes de T008.
- **US1:**
  - T009 a T011 en paralelo, después de T006 y T008;
  - T012 y T013 antes de T014; T014 antes de T015;
  - T016 independiente de T012 a T015;
  - T017 depende de T003 y T016; T018 y T019 dependen de T017; T020 de T018 y T019.
- **US2:** depende de T014. T024 y T025 pueden ir a la par de T021 a T023.
- **US3:** solo depende de la fase 2 (T029 no necesita el ajuste). Puede ir en paralelo con US1.
- **US4:** depende de T015.
- **Cierre:** al final.

## Parallel Example

```text
Después de T003: T004 (migración), T005 (dominio) y T007 (pregunta a Aprobación) a la vez.
En US1: T009, T010 y T011 (las pruebas) a la vez; T016 (AJUSTAR) a la par de T012 a T015.
US3 completa (T028 a T030) a la par de US1.
```

## Implementation Strategy

- **MVP:** las fases 1 a 3. El Vicerrector ajusta por la API y en «Oferta» y «Actividades», y la versión nueva queda.
- **Después:** US2 (las reglas, el consolidado y el panel) y US3 (la aprobación): con ellas el ajuste es seguro.
- **Luego:** US4, que endurece lo que ya funciona.
- **Al final:** el script, la verificación completa y el cierre.
- Cada fase deja el sistema en verde.
