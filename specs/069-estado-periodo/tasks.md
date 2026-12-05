---

description: "Tareas de F02-H03: ver el estado del periodo"
---

# Tasks: Ver el estado del periodo

**Input**: documentos de diseño en `specs/069-estado-periodo/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/) y [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas: las del dominio y del caso de uso van antes y tienen que fallar primero.

**Decisiones**:
- las aclaraciones del autor del 2026-12-05 (en la spec);
- D-130, aprobada y registrada en `docs/decisiones.md`;
- D-16, D-17, D-64, D-106, D-110, D-114, D-124 y ADR-023;
- MD-01, MD-04, MD-05 y MD-07 del modelo de dominio. El glosario no cambia.

**Organization**:
- **Fundacional:** los contratos, los tipos generados, el esqueleto del dominio del Dashboard y la tanda del flujo. Bloquea las historias.
- **US1:** el distributivo (etapa, versión, plazo, parciales, publicación). Es el MVP.
- **US2:** las firmas (la ruta interna de Firma y su sección).
- **US3:** las inconsistencias (la ruta interna de Generación y su sección).
- **US4:** quién abre la vista (`sobreTodo`).
- **Cierre.**

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede hacerse en cualquier orden respecto de las otras [P] de su fase.
- **Rutas:** relativas a la raíz. Abreviaturas:
  - `DSH` = `backend/servicios/dashboard/src`;
  - `DSHD` = `DSH/main/java/ec/mdd/dashboard`;
  - `DSHT` = `DSH/test/java/ec/mdd/dashboard`;
  - `OCS` = `backend/servicios/validacionocs/src`;
  - `FIR` = `backend/servicios/firma/src`;
  - `GEN` = `backend/servicios/generacion/src`;
  - `SPA` = `frontend/src`.

## Convenciones

- **Siempre un 200** a quien puede abrir la vista. Una falla de otro proceso (`ProcesoConError` o `ProcesoSinRespuesta`, de `plataforma:eventos`) deja su sección en `seccionesSinCargar`, con los valores `FLUJO`, `FIRMAS` e `INCONSISTENCIAS`. Una sección está ahí o tiene datos, nunca las dos (data-model).
- **`creado` es falso solo cuando el flujo respondió 404.** Entonces no se consulta a Firma ni a Generación, y no hay secciones. Si el flujo falla, `creado` es verdadero, `FLUJO` queda sin cargar, y Firma y Generación se muestran con lo que respondan.
- **Las dos tandas** (research §5), con `Executors.newVirtualThreadPerTaskExecutor()` en el caso de uso, cada consulta con el plazo de `ConsultasEntreProcesos` (5 s):
  1. el flujo y los nombres de las carreras, en paralelo;
  2. si no hubo 404, Firma y Generación, en paralelo.
- **Las respuestas internas se leen con su esquema** (principio XIV): un campo obligatorio ausente o un valor fuera del enum es una falla, como en `FirmasDesdeFirma` de Reporting. Los adaptadores traducen esa falla, `ProcesoConError` y `ProcesoSinRespuesta` a `FuenteNoDisponible`, del puerto de salida, para que el caso de uso no dependa de la plataforma de eventos.
- **Los textos de la SPA** están en [contracts/spa.md](contracts/spa.md). El estado se dice con texto, no solo con color (FR-011).
- **Sin bitácora** (FR-010) y **sin códigos de error nuevos**.

---

## Phase 1: Setup

- [X] T001 Agregar `implementation project(':plataforma:eventos')` (para `ConsultasEntreProcesos` y el token de proceso, como Reporting) en `backend/servicios/dashboard/build.gradle`, y `mdd.procesos.datos: ${MDD_URI_DATOS:http://datos:8080}` en `backend/apps/salida/src/main/resources/application.yaml`, junto a `mdd.procesos.distributivo` y con su comentario (ADR-023, F02-H03)
- [X] T002 Confirmar que D-130 está en el índice y en el cuerpo de `docs/decisiones.md` con «Siguiente número libre: D-131»; no hay que escribir nada si ya está

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: los contratos, los tipos generados y el esqueleto del Dashboard que comparten las cuatro historias.

- [X] T003 [P] Escribir en `contratos/dashboard/openapi.yaml` la operación `GET /api/dashboard/periodos/{periodo}/estado`, como dice [contracts/dashboard.md](contracts/dashboard.md):
  - `operationId: consultarEstadoDelPeriodo`, tag `EstadoDelPeriodo`, `x-mdd-permiso: DISTRIBUTIVO:LECTURA`;
  - el parámetro `periodo` con `pattern: '^[A-Za-z0-9._-]{1,20}$'`;
  - respuestas 200, 400, 401, 403 y 500, sin 404, 502 ni 504;
  - los esquemas `EstadoDelPeriodo` (`required: [periodo, consultadoEn, creado, seccionesSinCargar]`), `DistributivoDelPeriodo`, `FirmasDelPeriodo` e `InconsistenciasAbiertas`, todos con `additionalProperties: false`;
  - `seccionesSinCargar` con `uniqueItems: true` y `enum: [FLUJO, FIRMAS, INCONSISTENCIAS]`.

  Actualizar el comentario de cabecera: deja de ser solo la sesión.
- [X] T004 [P] Escribir en `contratos/validacionocs/openapi.yaml` la ruta `GET /interno/validacionocs/periodos/{periodo}/flujo`, como dice [contracts/internas.md](contracts/internas.md):
  - `operationId: consultarFlujoParaElEstadoDelPeriodo`, tag `Interno`;
  - 200 `FlujoParaElEstadoDelPeriodo`, 404 con `VALIDACIONOCS_SIN_DISTRIBUTIVO`, y 400, 401, 403 y 500 comunes;
  - el esquema `FlujoParaElEstadoDelPeriodo`, que reusa `TipoDeEtapa` y `PlazoDeLaEtapa`. Los parciales llevan `estado: [EN_ELABORACION, ENVIADO, DEVUELTO]`; el rechazo en firma va sin observación; la publicación lleva `version` y `en`.
- [X] T005 [P] Escribir en `contratos/firma/openapi.yaml` la ruta `GET /interno/firma/periodos/{periodo}/documento`:
  - `operationId: consultarDocumentoParaElEstadoDelPeriodo`;
  - el esquema `DocumentoParaElEstadoDelPeriodo` (`required: [periodo, estado, anulado, cadena]`, `cadena` con `maxItems: 10` de `PasoConEstado`), sin el motivo del fallo;
  - sin 404.
- [X] T006 [P] Escribir en `contratos/generacion/openapi.yaml` la ruta `GET /interno/generacion/periodos/{periodo}/inconsistencias/abiertas`:
  - `operationId: consultarInconsistenciasAbiertas`;
  - el esquema `InconsistenciasAbiertasDelPeriodo` (`required: [periodo, creado]`, con `version` y `abiertas` (`TotalesDelPanel`) solo si `creado`);
  - 404 `GENERACION_PERIODO_NO_ENCONTRADO` y 409 `GENERACION_PERIODO_SIN_ABRIR`.
- [X] T007 Regenerar los tipos de la SPA de los cuatro contratos en `SPA/api/generado/` (`dashboard.d.ts`, `validacionocs.d.ts`, `firma.d.ts`, `generacion.d.ts`) con el comando de siempre de `frontend/package.json`, y comprobar que el backend compila los nuevos `…Api` generados (`./gradlew compileJava`). Depende de T003–T006.
- [X] T008 [P] Escribir primero `DSHT/dominio/EstadoDelPeriodoTest.java`, que tiene que fallar:
  - `creado` falso ⇒ sin `distributivo`, `firmas` ni `inconsistencias`, y `seccionesSinCargar` vacío;
  - una sección no puede estar a la vez con datos y en `seccionesSinCargar` (`IllegalArgumentException`);
  - `consultadoEn` y `periodo` obligatorios.
- [X] T009 Crear el dominio base del Dashboard en `DSHD/dominio/`: `EstadoDelPeriodo` (record con sus invariantes), `Seccion` (enum `FLUJO`, `FIRMAS`, `INCONSISTENCIAS`) y los records vacíos de las partes (`DistributivoDelPeriodo`, `FirmasDelPeriodo`, `InconsistenciasAbiertas`). Los completan las historias. Sin Spring. Pasa T008.
- [X] T010 Crear el puerto de entrada `DSHD/puertos/entrada/ConsultarEstadoDelPeriodo.java` (`EstadoDelPeriodo estado(String periodo)`) y los cuatro puertos de salida en `DSHD/puertos/salida/`, con JavaDoc en español y las excepciones de data-model:
  - `FlujoDelPeriodo`: `Optional<DistributivoLeido> flujo(String periodo)`, vacío con el 404;
  - `DocumentoDelPeriodo`: `FirmasDelPeriodo documento(String periodo)`;
  - `InconsistenciasDelPeriodo`: `Optional<InconsistenciasAbiertas> abiertas(String periodo)`, vacío sin distributivo;
  - `NombresDeCarreras`: `Map<String, String> nombres()`.

**Checkpoint**: contratos escritos, tipos generados y el dominio base en verde.

---

## Phase 3: User Story 1 - Ver de un vistazo en qué va el distributivo del periodo (Priority: P1) 🎯 MVP

**Goal**: la vista muestra la etapa, la versión, el plazo, la publicación y el estado de cada parcial con el nombre de la carrera; un periodo sin distributivo lo dice.

**Independent Test**: con el distributivo en EN_CONSOLIDACION, una carrera enviada y otra devuelta, `vicerrectorado.demo` abre «Estado del periodo» y ve la etapa, la versión, el plazo y cuántas carreras hay en cada estado, con sus nombres.

### Tests for User Story 1

- [X] T011 [P] [US1] Ampliar `OCS/test/java/ec/mdd/validacionocs/adaptadores/entrada/InternoValidacionocsContratoTest.java` con la ruta del flujo:
  - 200 con el token de proceso: un parcial enviado → ENVIADO, uno devuelto → DEVUELTO, uno sin enviar → EN_ELABORACION, y uno con `pendienteDeConfirmar` → EN_ELABORACION;
  - el rechazo en firma sin observación, la publicación y la reforma en curso sin motivo;
  - 404 `VALIDACIONOCS_SIN_DISTRIBUTIVO`;
  - 403 con un token de usuario, también el del Vicerrector.
- [X] T012 [P] [US1] Escribir primero `DSHT/dominio/DistributivoDelPeriodoTest.java`: `parcialesPor(estado)` cuenta bien; los parciales van ordenados por nombre; `version >= 1`; `plazo` vacío solo se admite en PUBLICADO.
- [X] T013 [P] [US1] Escribir primero `DSHT/aplicacion/ConsultarEstadoDelPeriodoServicioTest.java` (dobles de los cuatro puertos y un `Clock` fijo):
  - el flujo con 404 ⇒ `creado: false`, sin llamadas a Firma ni Generación;
  - el flujo que falla ⇒ `FLUJO` sin cargar, Firma y Generación consultadas igual;
  - los nombres que fallan ⇒ los parciales con el código como nombre y ninguna sección sin cargar;
  - `consultadoEn` del reloj;
  - un doble lento de 1 s en Firma y otro en Generación no suman 2 s (las tandas en paralelo).
- [X] T014 [P] [US1] Escribir primero en `DSH/test/java/ec/mdd/dashboard/adaptadores/salida/ClientesDelDashboardTest.java` las pruebas de `FlujoDesdeAprobacion` y `NombresDesdeAcademico`, con un `ConsultasEntreProcesos` simulado, como `ClientesDeReportingTest`: respuesta válida; 404 ⇒ vacío; campo obligatorio ausente o estado desconocido ⇒ `ProcesoConError`; la URL `/interno/validacionocs/periodos/{periodo}/flujo` codificada.

### Implementation for User Story 1

- [X] T015 [US1] Implementar la ruta en `OCS/main/java/ec/mdd/validacionocs/adaptadores/entrada/InternoValidacionocsControlador.java`:
  - llama a `ConsultarFlujo.flujo(periodo, solicitante sin roles)`;
  - traduce a `FlujoParaElEstadoDelPeriodo` con la regla del parcial (research §2: `enviado` → ENVIADO; con `devolucion` → DEVUELTO; si no, EN_ELABORACION);
  - con la reforma en curso (`versionPublicada`, `version`, `iniciadaEn`);
  - sin acciones, transiciones, observaciones ni el motivo de la reforma;
  - `SinDistributivo` da el 404 que ya existe.

  Pasa T011.
- [X] T016 [US1] Completar `DSHD/dominio/DistributivoDelPeriodo.java` con `Plazo` (`fechaLimite`, `estado`: A_TIEMPO, VENCE_HOY o VENCIDO), `ParcialDeCarrera` (`carrera`, `nombre`, `estado`: EN_ELABORACION, ENVIADO o DEVUELTO), `RechazoEnFirma` (`orden`, `rol`, `por`, `en`, `versionAnulada` y `versionNueva` opcional), `Publicacion` (`version`, `en`), `Reforma` (`versionPublicada`, `version`, `iniciadaEn`) y `parcialesPor(estado)`. Pasa T012.
- [X] T017 [US1] Implementar `DSHD/adaptadores/salida/FlujoDesdeAprobacion.java` y `DSHD/adaptadores/salida/NombresDesdeAcademico.java`, sobre `ConsultasEntreProcesos`, con la dirección `mdd.procesos.distributivo` y `mdd.procesos.datos`. Pasa T014.
- [X] T018 [US1] Implementar `DSHD/aplicacion/ConsultarEstadoDelPeriodoServicio.java` con las dos tandas y las reglas de las Convenciones. En esta historia, Firma e Inconsistencias pueden ser dobles; sus adaptadores llegan en US2 y US3. Pasa T013.
- [X] T019 [US1] Escribir `DSHD/adaptadores/entrada/EstadoDelPeriodoControlador.java`, que implementa el `EstadoDelPeriodoApi` generado:
  - `@PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:LECTURA')")`; la regla de lo propio llega en US4;
  - traduce el dominio a los DTO;
  - el `consultadoEn` va con `atOffset(ZoneOffset.UTC)`.

  Escribir también `DSHD/infraestructura/ConfiguracionDashboard.java`, con los beans del caso de uso y de los adaptadores, como `ConfiguracionReporting`.
- [X] T020 [US1] Escribir `DSHT/adaptadores/entrada/EstadoDelPeriodoContratoTest.java` con swagger-request-validator y `TokensDePrueba`:
  - 200 con el Vicerrector: la etapa, el plazo y los parciales;
  - 200 `creado: false` sin distributivo;
  - 200 con `FLUJO` en `seccionesSinCargar` si el puerto falla;
  - 400 con `periodo` inválido y 401 sin token.

  Correr `ArquitecturaTest` del Dashboard y la verificación de módulos del proceso `salida` (`backend/apps/salida`).
- [X] T021 [P] [US1] Ampliar `SPA/sesion/funcionalidades.ts` con la constante `ESTADO_DEL_PERIODO = [{ funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA' }]` (US4 le agrega `sobreTodo`). Agregar la ruta `estado-del-periodo` en `SPA/rutas.tsx`, con `RutaConPermiso cualquieraDe={ESTADO_DEL_PERIODO}`, y la entrada «Estado del periodo» en `SPA/navegacion/Marco.tsx`, después de «Periodos».
- [X] T022 [US1] Escribir primero `SPA/pantallas/estado-del-periodo/EstadoDelPeriodo.test.tsx` para US1:
  - el periodo por omisión con `usePeriodoElegido` y `?periodo=`;
  - sin periodos: «Todavía no hay periodos académicos.»;
  - sin distributivo: «Este periodo todavía no tiene distributivo.»;
  - la etapa con versión, el plazo con texto («A tiempo», «Vence hoy», «Vencido») y el estado académico de la lista;
  - «Publicado el … · versión n»;
  - con una reforma en curso: «En reforma desde el …: la versión n sigue publicada mientras se prepara la versión m.»;
  - el resumen de parciales y la lista por estado con los nombres;
  - un periodo Cerrado: la vista se abre igual, con «Cerrado» como estado académico;
  - `FLUJO` sin cargar: «No se pudo cargar esta sección. Intenta actualizar.»;
  - «Actualizar» vuelve a pedir y anuncia «Estado actualizado» en `aria-live`.
- [X] T023 [US1] Implementar `SPA/pantallas/estado-del-periodo/EstadoDelPeriodo.tsx` y su consulta (TanStack Query, con el cliente de `SPA/api/`), con todo lo de [contracts/spa.md](contracts/spa.md) para esta historia:
  - el `h1`, el selector «Periodo» con `listarPeriodos` y `usePeriodoElegido`;
  - «Consultado a las HH:MM» y el botón «Actualizar», deshabilitado mientras pide;
  - la sección «Distributivo».

  Pasa T022.

**Checkpoint**: la vista muestra el distributivo y sus parciales de punta a punta; las firmas y las inconsistencias todavía no.

---

## Phase 4: User Story 2 - Ver qué firmas faltan y quién las tiene en su turno (Priority: P1)

**Goal**: la sección «Firmas»: la cadena con su estado y «Faltan N firmas»; sin documento, generación fallida, rechazo en firma.

**Independent Test**: con el distributivo en CONGELADO_EN_FIRMA y F1 firmada, la vista muestra F1 firmada con quién y cuándo, F2 en turno, F3 pendiente y «Faltan 2 firmas».

### Tests for User Story 2

- [X] T024 [P] [US2] Ampliar `FIR/test/java/ec/mdd/firma/adaptadores/entrada/InternoFirmaContratoTest.java` con la ruta del documento: 200 en GENERADO con F1 firmada (F1 FIRMADO con `firmadoEn`, F2 EN_TURNO, F3 PENDIENTE); 200 en SIN_GENERAR sin versión; 200 en FALLIDA sin motivo; 200 con `anulado: true` y cadena vacía; 403 con un token de usuario.
- [X] T025 [P] [US2] Escribir primero `DSHT/dominio/FirmasDelPeriodoTest.java`: `pendientes()` cuenta EN_TURNO más PENDIENTE; la cadena vacía salvo con GENERADO sin anulación; `firmadoEn` solo con FIRMADO.
- [X] T026 [P] [US2] Ampliar `ClientesDelDashboardTest.java` con `DocumentoDesdeFirma`: respuesta válida, estado desconocido ⇒ `ProcesoConError`, y paso sin `orden` o sin `estado` ⇒ `ProcesoConError`.
- [X] T027 [P] [US2] Ampliar `ConsultarEstadoDelPeriodoServicioTest.java`: Firma falla ⇒ `FIRMAS` sin cargar y las demás secciones presentes.

### Implementation for User Story 2

- [X] T028 [US2] Implementar la ruta en `FIR/main/java/ec/mdd/firma/adaptadores/entrada/InternoFirmaControlador.java`: llama a `ConsultarDocumentoFirmable.estado(periodo, solicitante sin roles)` y traduce a `DocumentoParaElEstadoDelPeriodo` (`anulado` = hay anulación; sin motivo ni huella). Pasa T024.
- [X] T029 [US2] Completar `DSHD/dominio/FirmasDelPeriodo.java` (`documento`, `version` opcional, `anulado`, `cadena` de `PasoDeFirma` y `pendientes()`) e implementar `DSHD/adaptadores/salida/DocumentoDesdeFirma.java`. Conectarlos en `ConfiguracionDashboard`. Pasa T025, T026 y T027.
- [X] T030 [US2] Ampliar `EstadoDelPeriodoContratoTest.java` con el escenario del issue (`pendientes: 2`) y con `FIRMAS` sin cargar.
- [X] T031 [US2] Ampliar `EstadoDelPeriodo.test.tsx` y luego `EstadoDelPeriodo.tsx` con la sección «Firmas», según la tabla de data-model:
  - el escenario del issue: «Faltan 2 firmas» antes de la lista, y «F1 · {rótulo} · {firmante} · Firmado el …»;
  - antes de la firma: «Todavía no hay documento para firmar»; en curso: «Se está generando»;
  - FALLIDA: «El documento no se pudo generar»;
  - con `rechazoEnFirma` presente, sin otra condición: «Rechazado en el paso {orden} ({rol}) por {por} el {fecha}. El distributivo volvió a la revisión.»;
  - de vuelta en CONGELADO_EN_FIRMA con GENERADO: la cadena nueva, sin el rechazo;
  - GENERADO con cadena vacía: «La cadena todavía no tiene firmantes»;
  - `FIRMAS` sin cargar: el aviso.

**Checkpoint**: el escenario del issue se ve completo, salvo la cuenta de inconsistencias.

---

## Phase 5: User Story 3 - Ver cuántas inconsistencias quedan abiertas (Priority: P1)

**Goal**: la sección «Inconsistencias abiertas»: duras, blandas sin justificar y total, iguales a las del panel, con el enlace solo para quien puede abrirlo.

**Independent Test**: con 2 duras y 3 blandas sin justificar, la vista dice «5 abiertas: 2 duras y 3 blandas sin justificar»; el Vicerrector ve el enlace al panel y el Rector no.

### Tests for User Story 3

- [X] T032 [P] [US3] Ampliar `GEN/test/java/ec/mdd/generacion/adaptadores/entrada/InternoGeneracionContratoTest.java` con la ruta de las inconsistencias abiertas:
  - 200 con las cuentas iguales a las de `consultarPanelDeInconsistencias` para el mismo periodo, también en BORRADOR_CARRERA;
  - 200 `creado: false` sin `version` ni `abiertas`;
  - 404 `GENERACION_PERIODO_NO_ENCONTRADO`;
  - 403 con un token de usuario.
- [X] T033 [P] [US3] Ampliar `ClientesDelDashboardTest.java` con `InconsistenciasDesdeGeneracion`: válido; `creado: false` ⇒ vacío; `creado: true` sin `abiertas` ⇒ `ProcesoConError`; 404 o 409 ⇒ `ProcesoConError`, porque no deberían ocurrir con un distributivo creado (contracts/internas.md).
- [X] T034 [P] [US3] Ampliar `ConsultarEstadoDelPeriodoServicioTest.java`: Generación falla ⇒ `INCONSISTENCIAS` sin cargar; Generación responde sin distributivo con el flujo cargado ⇒ sección vacía y no marcada.

### Implementation for User Story 3

- [X] T035 [US3] Implementar la ruta en `GEN/main/java/ec/mdd/generacion/adaptadores/entrada/InternoGeneracionControlador.java`: llama a `ConsultarPanel.panel(periodo)` y devuelve solo `creado`, `version` y `abiertas` (`duras` y `blandas`). `PeriodoNoEncontrado` da 404 y `PeriodoSinAbrir` da 409, con sus códigos de siempre. Pasa T032.
- [X] T036 [US3] Completar `DSHD/dominio/InconsistenciasAbiertas.java` (`version >= 1`, `duras >= 0`, `blandas >= 0`, `total()`) e implementar `DSHD/adaptadores/salida/InconsistenciasDesdeGeneracion.java`. Conectarlos en `ConfiguracionDashboard`. Pasa T033 y T034.
- [X] T037 [US3] Ampliar `EstadoDelPeriodoContratoTest.java`: `total` = `duras` + `blandas`; `INCONSISTENCIAS` sin cargar.
- [X] T038 [US3] Ampliar `EstadoDelPeriodo.test.tsx` y luego `EstadoDelPeriodo.tsx` con la sección «Inconsistencias abiertas»:
  - «5 abiertas: 2 duras y 3 blandas sin justificar», o «No hay inconsistencias abiertas»;
  - el enlace «Ver el panel de inconsistencias» a `/inconsistencias?periodo=…`, solo con `tieneAlguno(permisos, LECTURA_DEL_PANEL)`, probado con la sesión del Vicerrector (con enlace) y la del Rector (sin enlace);
  - `INCONSISTENCIAS` sin cargar: el aviso.

**Checkpoint**: la vista completa para los seis roles, todavía sin cerrar el paso al Coordinador.

---

## Phase 6: User Story 4 - Solo quien lee el distributivo de toda la institución (Priority: P2)

**Goal**: el Coordinador de carrera (`DISTRIBUTIVO:LECTURA:PROPIO`) no ve la entrada y recibe el 403; los seis roles de FR-007 entran.

**Independent Test**: `coordinacion.demo` no ve la entrada y `/estado-del-periodo` dice que no tiene permiso; `vicerrectorado.demo`, `rectorado.demo` y `consolidacion.demo` abren la vista.

### Tests for User Story 4

- [X] T039 [P] [US4] Ampliar `backend/plataforma/errores-nucleo/src/test/java/ec/mdd/plataforma/errores/nucleo/AlcanceDeCarreraTest.java` con `sobreTodo(autoridades, "DISTRIBUTIVO:LECTURA")`: verdadero con el permiso sin `ALCANCE_PROPIO_`; falso con `ALCANCE_PROPIO_DISTRIBUTIVO:LECTURA`; falso sin el permiso.
- [X] T040 [P] [US4] Ampliar `SPA/sesion/permisos.test.ts`: con `sobreTodo: true`, `DISTRIBUTIVO:LECTURA` pasa y `DISTRIBUTIVO:LECTURA:PROPIO` no; sin `sobreTodo`, los dos pasan, como hasta ahora.
- [X] T041 [P] [US4] Ampliar `EstadoDelPeriodoContratoTest.java`: 200 con el Rector, Secretaría general, un miembro del OCS, el Responsable de consolidación y el Administrador; 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` con el Coordinador de carrera, el Gestor de unidad, el Operador de datos y el Docente.

### Implementation for User Story 4

- [X] T042 [US4] Agregar `public static boolean sobreTodo(Collection<String> autoridades, String permiso)` en `backend/plataforma/errores-nucleo/src/main/java/ec/mdd/plataforma/errores/nucleo/AlcanceDeCarrera.java`, con JavaDoc (D-64, D-124, D-130). Usarlo en `EstadoDelPeriodoControlador`: sin lectura sobre todo, `AccessDeniedException`, que da el 403 común. Pasa T039 y T041.
- [X] T043 [US4] Agregar `sobreTodo?: boolean` a `PermisoRequerido` en `SPA/sesion/permisos.ts` y respetarlo en `tienePermiso` y `tieneAlguno` (con `sobreTodo`, un permiso `:PROPIO` no cuenta). Dejar `ESTADO_DEL_PERIODO` con `sobreTodo: true`. Pasa T040.
- [X] T044 [US4] Ampliar `SPA/navegacion/Marco.test.tsx`: la entrada «Estado del periodo» con `DISTRIBUTIVO:LECTURA` y sin ella con `DISTRIBUTIVO:LECTURA:PROPIO`. La ruta directa muestra el aviso de permiso.

**Checkpoint**: las cuatro historias, de punta a punta en la SPA y en la API.

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T045 [P] Escribir `frontend/e2e/estado-del-periodo.spec.ts` con las rutas simuladas de `frontend/e2e/simulacion.ts`:
  - el escenario del issue, recorrido con teclado (el selector, «Actualizar» y el enlace al panel);
  - axe sin fallas WCAG 2.1 AA (SC-006);
  - el Coordinador sin la entrada.

  Correrlo con `mcr.microsoft.com/playwright:v1.65.1-noble`, `--ipc=host -e HOME=/tmp`.
- [X] T046 [P] Escribir `deploy/probar_estado_periodo.sh` como dice [contracts/demostracion.md](contracts/demostracion.md):
  - el arranque y la limpieza de `probar_documento_firmable.sh`;
  - los pasos 0 a 8: sin distributivo; CONGELADO_EN_FIRMA con F1 firmada; las cuentas, la etapa, la versión y los pasos iguales a los del panel, el flujo y el documento firmable (SC-003); el Rector; el 403 del Coordinador; el 401; sin entradas nuevas en la bitácora.

  Debe quedar limpio en `shellcheck`. Agregar el paso «Estado del periodo» en `.github/workflows/perfil-consolidado.yml`, después de «Devolución desde la revisión».
- [X] T047 Correr las comprobaciones del backend: `./gradlew -q spotlessApply` y luego `./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest`. Todo en verde, con el Dashboard en 60 % o más de líneas.
- [X] T048 Correr las comprobaciones de la SPA en `node:24-bookworm-slim`: prettier, `tsc -b`, eslint y vitest. Luego `git checkout -- frontend/*.tsbuildinfo`.
- [X] T049 Correr `deploy/probar_estado_periodo.sh` y todos los `deploy/probar_*.sh` en el perfil consolidado aislado (`COMPOSE_PROJECT_NAME=mdd069prueba`); después, `down -v`. Nunca sobre el perfil local del autor ni sobre `/opt/mdd`.
- [X] T050 Correr Gitleaks sobre los cambios. Escribir `specs/069-estado-periodo/evidencia.md` con los resultados de T045–T049 y marcar las tareas.
- [ ] T051 Abrir el PR con «F02-H03 · Ver el estado del periodo», sin `Closes` (lo lleva el PR de evidencia). Esperar los checks y fusionar **solo con la aprobación del autor**.
- [ ] T052 Con la aprobación del autor y después del despliegue:
  - comprobar la demostración en solo lectura: el 401 por Caddy y los textos en el bundle;
  - el autor hace el quickstart §3 (SC-001);
  - abrir el PR de evidencia con `Closes #34`.

  Al cerrarse #34 se pueden cerrar F02 (#4) y el hito «Ola 4 · Publicado», con la aprobación del autor.

---

## Dependencies & Execution Order

- **Setup (T001–T002)** → **Foundational (T003–T010)** → historias.
- **US1 (T011–T023)** es el MVP. Deja armados el caso de uso, el controlador, la configuración y la pantalla, que extienden las demás historias.
- **US2 (T024–T031)** y **US3 (T032–T038)** dependen de US1 (el caso de uso, `ConfiguracionDashboard`, `EstadoDelPeriodo.tsx`). Entre sí son independientes, salvo que las dos tocan `ConfiguracionDashboard.java`, `ClientesDelDashboardTest.java`, `EstadoDelPeriodo.tsx` y su prueba, así que esos archivos van en serie.
- **US4 (T039–T044)** solo necesita el controlador de T019 y la ruta de T021. Puede ir en paralelo con US2 y US3.
- **Cierre (T045–T052)** después de las cuatro historias.
- **Dentro de cada historia:** las pruebas primero; deben fallar antes de implementar.

## Parallel Example

```text
# Fase 2, los cuatro contratos a la vez:
T003 contratos/dashboard · T004 contratos/validacionocs · T005 contratos/firma · T006 contratos/generacion

# US1, las pruebas a la vez:
T011 InternoValidacionocsContratoTest · T012 DistributivoDelPeriodoTest
T013 ConsultarEstadoDelPeriodoServicioTest · T014 ClientesDelDashboardTest

# Después de US1: US4 en paralelo con US2 (o US3):
T039 AlcanceDeCarreraTest · T040 permisos.test.ts · T024 InternoFirmaContratoTest · T025 FirmasDelPeriodoTest
```

## Implementation Strategy

1. **MVP (US1):** Setup, Fundacional y US1. La vista ya sirve para seguir la etapa y las carreras, y valida de punta a punta la cadena Dashboard → ruta interna → caso de uso del dueño, con las fallas parciales.
2. **El escenario del issue:** US2 y US3 completan las firmas y las inconsistencias.
3. **US4** cierra el acceso del Coordinador antes de fusionar: no se fusiona sin ella.
4. **Cierre:** e2e, script, comprobaciones completas, evidencia, el PR y su fusión con tu aprobación, el despliegue y tu SC-001.
