---

description: "Tareas de la historia 1 del tablero visual (D-131, D-132)"
---

# Tasks: Tablero visual del distributivo (historia 1)

**Input**: documentos de diseño en `specs/070-tablero-visual/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/) y [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas del dominio y del caso de uso, y que fallen primero.

**Decisiones**: las aclaraciones del autor del 2026-12-05 (en la spec); D-131 y D-132, aprobadas y registradas; D-16, D-81, D-106, D-110, D-114, D-120, D-125, D-129, D-130 y ADR-023.

**Alcance**: solo la historia 1 de D-131, que cubre las User Stories 1 (etapas y aprobaciones) y 5 (filtros y lectura) de la spec. Las User Stories 2 a 4 tienen su propio plan y sus propias tareas.

**Organization**:
- **Fundacional:** D-131 y D-132 (ya registradas), los contratos, los tipos generados y las dependencias de la SPA.
- **US1 (MVP):** el recorrido: las rutas internas, el Dashboard, el gráfico y el árbol.
- **US5:** las pestañas, los filtros en la dirección, la tabla de cada gráfico, «Actualizar» y la accesibilidad.
- **Cierre.**

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede hacerse en cualquier orden respecto de las otras [P] de su fase.
- **Rutas:** relativas a la raíz. Abreviaturas:
  - `DSHD` = `backend/servicios/dashboard/src/main/java/ec/mdd/dashboard`, `DSHT` = su `src/test/java/ec/mdd/dashboard`;
  - `OCSD` = `backend/servicios/validacionocs/src/main/java/ec/mdd/validacionocs`, `OCST` = su prueba;
  - `USU` = `backend/servicios/usuarios/src`, `FIR` = `backend/servicios/firma/src`, `ACA` = `backend/servicios/academico/src`;
  - `SPA` = `frontend/src`.

## Convenciones

- Los adaptadores del Dashboard traducen `ProcesoConError`, `ProcesoSinRespuesta`, `IllegalArgumentException`, `NullPointerException` e `IllegalStateException` en `FuenteNoDisponible` con `Lectura.de` (D-130).
- Los JSON de las pruebas de contrato van con los campos obligatorios primero y los opcionales después, en el orden del generador.
- Después de `tsc`: `git checkout -- frontend/*.tsbuildinfo`.

---

## Phase 1: Setup

- [X] T001 Verificar que D-131 y D-132 están en `docs/decisiones.md` (índice y sección) y que la rama `070-tablero-visual` sale de `main` con el #311 fusionado.
- [X] T002 [P] Agregar a `frontend/package.json` `@mui/x-charts` **9.18.1** y `@mui/x-tree-view` **9.18.0**, versiones exactas (D-81: dos semanas o más), y actualizar `frontend/package-lock.json` con `npm install` en `node:24-bookworm-slim`. Comprobar que `npm ls @mui/material` no duplica MUI.

---

## Phase 2: Foundational (bloquea las historias)

- [X] T003 [P] Escribir en `contratos/validacionocs/openapi.yaml` `GET /interno/validacionocs/periodos/{periodo}/recorrido` (`consultarRecorridoDelProceso`, tag `Interno`), con `RecorridoDelProceso`, `TramoDelProceso` y `EventoDelProceso` según contracts/internas.md y data-model.md: `plazo` con `dias` (≥ 1), `fechaLimite` (date), `estado` (A_TIEMPO | VENCE_HOY | VENCIDO) y `diasVencidos` (≥ 0); `observacion` hasta 500; 404 con `VALIDACIONOCS_SIN_DISTRIBUTIVO`.
- [X] T004 [P] Escribir en `contratos/usuarios/openapi.yaml` `GET /interno/usuarios/nombres` (`consultarNombresDeUsuarios`), parámetro `usuario` repetido de 1 a 200, con el patrón de las cuentas; 200 con `[{usuario, nombre}]`; 400 `COMUN_SOLICITUD_INVALIDA`.
- [X] T005 [P] Ampliar `PasoDeLaVersion` en `contratos/firma/openapi.yaml` con `rotulo` (1 a 60), `firmante` (hasta 200) y `firmadoEn` (date-time), opcionales; y `NombreDeCarrera` en `contratos/academico/openapi.yaml` con `sede` y `nombreDeSede`, opcionales.
- [X] T006 [P] Escribir en `contratos/dashboard/openapi.yaml` `GET /api/dashboard/periodos/{periodo}/recorrido` (`consultarRecorridoDelPeriodo`, `x-mdd-permiso: DISTRIBUTIVO:LECTURA`) con los esquemas de contracts/dashboard.md, todos con `additionalProperties: false`; `SeccionDelRecorrido` = `RECORRIDO`, `FIRMAS`.
- [X] T007 Regenerar las interfaces del backend (`./gradlew compileJava`) y los tipos de la SPA con `npm run generar:api` en `node:24-bookworm-slim` (el Dashboard ya está en el script).

**Checkpoint:** compilan los cinco servicios y la SPA, aunque los controladores todavía no implementen las operaciones nuevas (las implementan T010, T012 a T014 y T020).

---

## Phase 3: User Story 1 — El recorrido de un periodo por sus etapas (P1) 🎯 MVP

**Goal:** el Vicerrector ve los tramos de cada etapa con su plazo y, al abrir una, el árbol con quién envió, devolvió, aprobó o firmó y cuándo.

**Independent Test:** con 2026-I en CONGELADO_EN_FIRMA y F1 firmada, `GET /api/dashboard/periodos/2026-I/recorrido` como Vicerrector da los tramos en orden, los eventos iguales a las transiciones del flujo y F1 firmada; en la SPA, el árbol lo muestra.

### Validación OCS: los tramos y sus plazos

- [X] T008 [P] [US1] Escribir `OCST/dominio/RecorridoDelProcesoTest.java` (debe fallar): tramos en orden de llegada y solo el último sin salida; dos tramos de EN_CONSOLIDACION tras una devolución desde la revisión (D-129); EN_REVISION_VRA otra vez con la versión 2 tras un rechazo en firma (D-106); el plazo de un tramo cerrado con `Plazo.en(día de salida)` (a tiempo, el último día y vencido por N días) y del actual con `Plazo.en(hoy)`; PUBLICADO sin plazo; el rol de cada tipo de evento según research §2 (sistema sin rol); la observación de DEVOLUCION, DEVOLUCION_DE_REVISION y RECHAZO_EN_FIRMA.
- [X] T009 [US1] Implementar `OCSD/dominio/RecorridoDelProceso.java`, `TramoDeEtapa.java` y `EventoDelRecorrido.java` (records con invariantes y JavaDoc), con `RecorridoDelProceso.de(ProcesoAprobacion, LocalDate hoy)` que reusa `Plazo.de` y `Plazo.en`, hasta que T008 pase.
- [X] T010 [US1] Agregar `consultarRecorridoDelProceso` a `OCSD/adaptadores/entrada/InternoValidacionocsControlador.java` con un puerto de entrada `ConsultarRecorrido` (en `OCSD/puertos/entrada/`) y su implementación en la aplicación, que lee el proceso con el repositorio y el `Clock`; sin proceso, `SinDistributivo` (404).
- [X] T011 [US1] Ampliar `OCST/adaptadores/entrada/InternoValidacionocsContratoTest.java`: solo con `ROLE_PROCESO` (con un usuario, 403); un recorrido con devolución desde la revisión; los plazos; el rol de cada evento; el 404.

### Usuarios, Firma y Académico

- [X] T012 [P] [US1] Implementar `GET /interno/usuarios/nombres` en un controlador interno de `USU/main/java/ec/mdd/usuarios/adaptadores/entrada/` (`InternoUsuariosControlador.java`, o en `IdentificacionControlador.java` si ya implementa la interfaz interna), con un caso de uso de lectura que devuelve solo las cuentas que existen, en el orden pedido; y su prueba de contrato en `USU/test/…/adaptadores/entrada/` (solo `PROCESO`, una cuenta que no existe, 0 y 201 cuentas, una inválida → 400).
- [X] T013 [P] [US1] Llenar `rotulo`, `firmante` y `firmadoEn` en `FIR/main/java/ec/mdd/firma/adaptadores/entrada/InternoFirmaControlador.java` (desde `ConsultarFirmasDeLaVersion`; si el puerto no los trae, ampliarlo en `puertos/entrada/` y en `DocumentoFirmableServicio`), y ampliar `InternoFirmaContratoTest.java` (+2: un paso firmado y uno pendiente; una versión anulada). Reporting no cambia.
- [X] T014 [P] [US1] Llenar `sede` y `nombreDeSede` en `ACA/main/java/ec/mdd/academico/adaptadores/entrada/InternoAcademicoControlador.java` y probarlo en su prueba de contrato (+1).

### Dashboard: el dominio, el caso de uso y la operación

- [X] T015 [P] [US1] Escribir `DSHT/dominio/RecorridoDelPeriodoTest.java` (debe fallar): sin distributivo, todo vacío y sin secciones; con RECORRIDO sin cargar, sin tramos, eventos ni firmas; los tramos en orden y como mucho uno sin salida; las firmas solo de versiones que llegaron a CONGELADO_EN_FIRMA; una sección está en `seccionesSinCargar` o tiene datos, nunca las dos.
- [X] T016 [US1] Implementar en `DSHD/dominio/` `RecorridoDelPeriodo`, `Tramo`, `PlazoDelTramo`, `Evento`, `FirmasDeVersion`, `PasoDeVersion`, `CarreraDelRecorrido` y `SeccionDelRecorrido`, hasta que T015 pase.
- [X] T017 [P] [US1] Escribir `DSHT/aplicacion/ConsultarRecorridoDelPeriodoServicioTest.java` (debe fallar), con dobles de los puertos: sin distributivo (404 del recorrido) no hay segunda tanda; las dos tandas en paralelo (un doble lento no suma su espera); el recorrido que falla → RECORRIDO; las firmas que fallan → FIRMAS con los tramos; los nombres que fallan → la cuenta como nombre, sin sección; «sistema» → «Sistema» sin pedirlo; las carreras que fallan → el código como nombre; una versión de firma con 404 se omite; una excepción que no es `FuenteNoDisponible` se propaga.
- [X] T018 [US1] Crear los puertos de salida en `DSHD/puertos/salida/` (`RecorridoDelProceso`, `FirmasDeVersiones`, `NombresDeUsuarios`; ampliar `NombresDeCarreras` con la sede) y el de entrada `DSHD/puertos/entrada/ConsultarRecorridoDelPeriodo.java`; implementar `DSHD/aplicacion/ConsultarRecorridoDelPeriodoServicio.java` con `Executors.newVirtualThreadPerTaskExecutor()` y el `Clock`, hasta que T017 pase.
- [X] T019 [US1] Implementar los adaptadores en `DSHD/adaptadores/salida/` (`RecorridoDesdeAprobacion`, `FirmasDesdeFirma`, `NombresDesdeUsuarios`; ampliar `NombresDesdeAcademico`) con `Lectura.de`, y ampliar `DSHT/adaptadores/salida/ClientesDelDashboardTest.java`: respuestas válidas, campos faltantes, enums desconocidos, 404 y 409.
- [X] T020 [US1] Implementar `DSHD/adaptadores/entrada/RecorridoDelPeriodoControlador.java` (`AlcanceDeCarrera.sobreTodo`, como `EstadoDelPeriodoControlador`) y el bean en `DSHD/infraestructura/ConfiguracionDashboard.java` con `mdd.procesos.identidad`.
- [X] T021 [US1] Escribir `DSHT/adaptadores/entrada/RecorridoDelPeriodoContratoTest.java` con `@WebMvcTest(RecorridoDelPeriodoControlador.class)`, swagger-request-validator y la matriz D-16 leída de `V2__matriz_d16.sql`: 200 para los seis roles, 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` para COORDINADOR_CARRERA, GESTOR_UNIDAD, OPERADOR_DATOS y DOCENTE, 400 y 401. Restringir a su controlador los `@WebMvcTest` del Dashboard que no lo estén.

### SPA: el bloque «Etapas y aprobaciones»

- [X] T022 [P] [US1] Escribir `SPA/pantallas/tablero/consultas.ts` (`consultarRecorrido(periodo)` con `apiDashboard`) y `SPA/pantallas/tablero/datosDePrueba.ts` con el escenario del issue (cinco tramos, envíos de dos carreras, una devolución con observación, F1 firmada), una versión anulada y cada sección sin cargar.
- [X] T023 [US1] Escribir `SPA/pantallas/tablero/EtapasYAprobaciones.test.tsx` (debe fallar): «Días en cada etapa» con una barra por tramo y su plazo; el árbol con `aria-label="Recorrido del distributivo"`, un tramo por raíz con su texto («… · A tiempo», «Vencida por 2 días», «en curso · Vence el …»); en el borrador, una rama por carrera con «Enviado por Nombre (Coordinador de carrera) el …» y la devolución con su observación; en firma, «F1 · Elaborado por · Nombre · Firmado el …», «F2 · … · En turno», «F3 · … · Pendiente»; la versión anulada; «Sistema»; RECORRIDO y FIRMAS sin cargar con «No se pudo cargar esta sección. Intenta actualizar.»; sin distributivo.
- [X] T024 [US1] Implementar `SPA/pantallas/tablero/EtapasYAprobaciones.tsx` con `BarChart` horizontal de `@mui/x-charts` y `SimpleTreeView`/`TreeItem` de `@mui/x-tree-view`, con los textos de contracts/spa.md, hasta que T023 pase.

**Checkpoint:** US1 se prueba sola con Vitest y con la operación del Dashboard.

---

## Phase 4: User Story 5 — Filtrar y leer el tablero con cualquier medio (P1)

**Goal:** la pestaña «Tablero» con sus filtros en la dirección, la tabla de cada gráfico, la hora y «Actualizar», usable con el teclado y un lector de pantalla.

**Independent Test:** desde «Estado del periodo», pasar a «Tablero», elegir una unidad y una carrera (las ramas se reducen y la dirección cambia), abrir la tabla del gráfico y recorrer el árbol con el teclado; axe sin fallas.

- [X] T025 [P] [US5] Escribir `SPA/pantallas/estado-del-periodo/PestanasDelDashboard.test.tsx` (debe fallar) e implementar `PestanasDelDashboard.tsx`: `Tabs` con «Estado del periodo» y «Tablero» como enlaces que conservan `?periodo=`, la activa según la ruta; agregarla arriba de `EstadoDelPeriodo.tsx`.
- [X] T026 [US5] Agregar `/tablero` en `SPA/rutas.tsx` con `React.lazy` y `Suspense`, y `RutaConPermiso cualquieraDe={ESTADO_DEL_PERIODO}`. El menú de `SPA/navegacion/Marco.tsx` no cambia.
- [X] T027 [US5] Escribir `SPA/pantallas/tablero/Tablero.test.tsx` (debe fallar): título «Tablero»; filtros «Periodo», «Unidad» y «Carrera» con «Todas»; la carrera limitada a la unidad; los `Chip` de los filtros con su botón para quitarlos; la dirección `?periodo=&unidad=&carrera=` al cambiar y al abrir; una unidad o carrera que no existe se quita; la unidad y la carrera no vuelven a consultar y el periodo sí; «No hay carreras con estos filtros.» con «Quitar los filtros»; «Consultado a las HH:MM», «Actualizar» y el `aria-live` «Tablero actualizado»; «Ver como tabla» con los mismos valores que el gráfico, con `caption` y encabezados; un error de la consulta entera con el aviso de siempre.
- [X] T028 [US5] Implementar `SPA/pantallas/tablero/Tablero.tsx` (filtros con `usePeriodoElegido` y `useSearchParams`, la barra de la consulta y el bloque de T024 con las carreras filtradas) y la tabla de cada gráfico en `SPA/pantallas/tablero/TablaDelGrafico.tsx`, hasta que T027 pase.
- [X] T029 [US5] Escribir `frontend/e2e/tablero.spec.ts`: el Vicerrector pasa de pestaña, filtra por unidad, recorre el árbol con el teclado (flechas, Intro) y abre la tabla, con axe-core sin fallas con el árbol abierto y con la tabla (SC-006); el Coordinador no ve las pestañas y por `/tablero` ve el aviso de permiso. La navegación directa con `history.pushState` y `popstate`, como `estado-del-periodo.spec.ts`.

**Checkpoint:** la historia 1 completa, con las pruebas de la SPA en verde.

---

## Phase 4b: User Story 2 — El avance de cada carrera, y el rediseño (D-133)

**Goal:** que el filtro de carrera cambie las métricas: los parciales por estado, las inconsistencias por carrera, los envíos en el tiempo, la puntualidad y las devoluciones; con el estilo macOS.

**Independent Test:** con 2026-I en firma, abrir el tablero: la dona de parciales coincide con el flujo, la suma de las barras de inconsistencias es el total del panel, y al elegir una carrera cambian los indicadores y los gráficos.

- [X] T036 [US2] Registrar D-133 y poner al día spec (FR-005a), plan, data-model y contratos.
- [X] T037 [P] [US2] Generación: contrato de `…/inconsistencias/por-carrera`, `InconsistenciasPorCarrera` en el dominio con su prueba (paralelo, carrera, docente de una carrera y de varias, periodo; la suma igual al panel), el puerto, el servicio y el controlador con su prueba de contrato (solo `ROLE_PROCESO`).
- [X] T038 [US2] Dashboard: contrato de `/avance`, dominio `AvanceDelPeriodo` con sus invariantes, el adaptador de Generación, el caso de uso en paralelo, el controlador y sus pruebas (contrato, roles de D-16, cada fuente que falla).
- [X] T039 [US2] SPA: `useAvance`, los indicadores por carrera visible, el bloque «Avance por carrera» con sus cinco gráficos y sus tablas, y el estilo macOS; Vitest y Playwright con axe.
- [X] T040 [US2] Pasos 15 a 18 en `deploy/probar_estado_periodo.sh`, shellcheck, y correr todo de nuevo en el perfil aislado.

---

## Phase 5: Polish y cierre

- [X] T030 Agregar a `deploy/probar_estado_periodo.sh` los pasos 9 a 14 de contracts/demostracion.md (el recorrido sin distributivo; los cinco tramos en orden; los eventos contra `transiciones` del flujo, con comparaciones JSON entre comillas; las firmas de la versión 1; 403 y 401; sin bitácora), sin romper los pasos 0 a 8; shellcheck sin hallazgos.
- [X] T031 Correr las comprobaciones del backend en serie: `./gradlew -q spotlessApply` y `./gradlew --no-parallel spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest`, con 60 % o más de líneas en Validación OCS, Usuarios, Firma, Académico y Dashboard.
- [X] T032 Correr las de la SPA en `node:24-bookworm-slim` (prettier, `tsc -b`, eslint, vitest) y Playwright entero; comprobar con `vite build` que los gráficos quedan en el pedazo de `/tablero` y no en el inicial. `git checkout -- frontend/*.tsbuildinfo`.
- [X] T033 Correr todos los `deploy/probar_*.sh` del workflow en el perfil aislado `COMPOSE_PROJECT_NAME=mdd070prueba` y bajarlo con `down -v`. Nunca sobre el perfil local del autor ni sobre `/opt/mdd`.
- [X] T034 Correr Gitleaks sobre los cambios y escribir `specs/070-tablero-visual/evidencia.md` con los resultados, las horas reales frente a las 18 h + 12 h de D-131 y D-133, y marcar las tareas.
- [X] T035 Abrir el PR «Tablero · Etapas y aprobaciones y avance por carrera» (sin `Closes`); fusionar **solo con la aprobación del autor**; después del despliegue y con su aprobación, el PR de evidencia.

---

## Dependencies & Execution Order

- **Setup (T001–T002)** → **Fundacional (T003–T007)** → **US1 (T008–T024)** → **US5 (T025–T029)** → **Cierre (T030–T035)**.
- **Dentro de US1:** T008 → T009 → T010 → T011; T012, T013 y T014 en paralelo entre sí y con Validación OCS; T015 → T016; T017 → T018 → T019 → T020 → T021 (T019 necesita T010, T012, T013 y T014 para sus contratos); T022 → T023 → T024.
- **US5** necesita T024 (el bloque) y T026 antes de T029.

### Parallel Opportunities

- T003, T004, T005 y T006 (contratos distintos).
- T008, T012, T013, T014, T015 y T022 (servicios y capas distintos).
- T025 con T027 (archivos distintos).

## Implementation Strategy

- **MVP:** Fundacional + US1 deja la operación del Dashboard y el bloque probados; US5 lo hace visible en la SPA con los filtros. Las dos van en el mismo PR, porque la historia 1 de D-131 es una entrega.
- **Después:** la historia 2 («Avance por carrera») parte de esta pestaña y sus filtros, con su propio `/speckit-specify` o `/speckit-plan` sobre esta spec.
