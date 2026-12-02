---
description: "Tareas de F21-H02: registrar el acuse de recibo"
---

# Tasks: Registrar el acuse de recibo

**Input**: documentos de diseño en `specs/063-acuse-recibo/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas: en cada tarea, la prueba compila y se ve fallar antes del código que la hace pasar. Si no compila, primero va un esqueleto. El dominio del acuse y del seguimiento, con pruebas unitarias antes del código.

**Rutas**:
- `REP/` es `backend/servicios/reporting/src/`;
- `ROL/` es `backend/servicios/roles/src/`;
- `SPA/` es `frontend/src/`;
- `.../` es el paquete `ec/mdd/reporting/` o `ec/mdd/roles/`.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede hacer en paralelo (otro archivo, sin depender de una tarea pendiente).
- **[Story]**:
  - **US1:** el docente acusa recibo de su distributivo;
  - **US2:** el seguimiento de los acuses;
  - **US3:** el acuse de la versión nueva tras una reforma.

---

## Phase 1: Setup

- [X] T001 Escribir **D-123** en `docs/decisiones.md`, en la fila del índice (después de D-122, sin caer en la matriz del anexo A) y en su sección, con research §1 a §10: la tabla con su restricción única y su disparador; el caso de uso con la transacción; la reforma; las operaciones de `MiDistributivo` y del tag `Acuses`; `V10__acuses_lectura.sql`; `REPORTING_ACUSE_YA_REGISTRADO`; R13. Relacionar con RF-44, RF-51, C-06, D-16, D-63, D-107, D-113, D-115, D-117, D-120 y D-122. *(Hecha en `/speckit-plan`.)*
- [X] T002 Confirmar tres cosas y, si algo falta, pedírselo al autor antes de seguir:
  - que la rama es `063-acuse-recibo`, desde `main` actualizado (con F21-H01 fusionada, `e3aedcb`);
  - que `.specify/feature.json` apunta a `specs/063-acuse-recibo`;
  - que las ~10 h de F21-H02 que dejó D-122 son las que quiere el autor.
- [X] T003 Principio III: los términos nuevos entran al glosario antes del código. En `~/Downloads/MDD_artefactos_desarrollo/requerimientos_mdd/sdd/modelo_dominio.md` y en su `modelo_dominio.docx` (copiar antes los originales como `*.antes-F21-H02`), en §7, después de «Mi distributivo»:
  - «Seguimiento de los acuses»: «Para la versión publicada vigente de un periodo, cada docente con carga, si acusó recibo y cuándo, y cuántos faltan. Se calcula; no se guarda.» (`SeguimientoDeAcuses`; Publicación y consulta; RF-51, D-123);
  - «Acuses» (la funcionalidad de la matriz; su permiso se lee «Acuses: lectura»): «La consulta del seguimiento de los acuses: Vicerrector, Talento Humano y Administrador.» (`ACUSES`; Identidad y acceso; D-16, D-123).

  «Acuse» y `AcuseRegistrado` ya están.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Propósito:** el contrato, el catálogo, la tabla, el permiso y el dominio del acuse, que usan las tres historias.

- [X] T004 [P] Ampliar `contratos/reporting/openapi.yaml` según `contracts/reporting.md`:
  - en `MiDistributivo`: `consultarMiAcuse` (`GET /api/reporting/periodos/{periodo}/mi-distributivo/acuse`, `MI_DISTRIBUTIVO:LECTURA`) y `registrarMiAcuse` (`POST`, sin cuerpo, `MI_DISTRIBUTIVO:ESCRITURA`, 201);
  - el tag `Acuses` con `listarPublicacionesDeAcuses` (`GET /api/reporting/acuses/publicaciones`) y `consultarAcuses` (`GET /api/reporting/periodos/{periodo}/acuses`), con `x-mdd-permiso: [ACUSES:LECTURA]`, 401 y 403;
  - los esquemas `Acuse`, `AcuseDelDocente`, `EstadoDelAcuse` y `SeguimientoDeAcuses` (`resumen` con `acusados`, `pendientes` y `total`, enteros ≥ 0), sin el hash de la versión;
  - la respuesta `components/responses/AcuseOSinDocenteOSinPublicacion` (409, con `REPORTING_ACUSE_YA_REGISTRADO`, `REPORTING_SIN_PUBLICACION` o `REPORTING_CUENTA_SIN_DOCENTE`).
- [X] T005 [P] En `contratos/comun/errores.md`, según research §7:
  - **el código nuevo** `REPORTING_ACUSE_YA_REGISTRADO` (409, Negocio), título «Acuse ya registrado», descripción fija «Ya acusaste recibo de esta versión del distributivo; el acuse no se registra dos veces.», con su causa, su acción y su descripción técnica (detalles `version` y `registradoEn`);
  - **las causas ampliadas:** `REPORTING_SIN_PUBLICACION`, `REPORTING_DOCENTE_SIN_DISTRIBUTIVO` y `REPORTING_CUENTA_SIN_DOCENTE` suman el acuse y el seguimiento (F21-H02).
- [X] T006 Regenerar las interfaces y los tipos de la SPA (`npm run generar:api` en `frontend/`, en `node:24-bookworm-slim` con `--security-opt label=disable`) y confirmar que todo compila, salvo `AcusesApi` y las operaciones nuevas de `MiDistributivoApi`, que todavía no se implementan (esqueletos que respondan 501 si hace falta para compilar).
- [X] T007 [P] Primero, en `MatrizD16IntegrationTest` (`ROL/integrationTest/java/.../`): la funcionalidad `ACUSES` con `LECTURA`, y `ACUSES:LECTURA` en `VICERRECTOR`, `OPERADOR_DATOS` y `ADMINISTRADOR` (con el comentario «D-123: el seguimiento de los acuses (F21-H02)»); ningún otro rol. Y en `RepositoriosJdbcIntegrationTest` (`ROL/integrationTest/java/.../`, línea ~103), `hasSize(16)` pasa a `hasSize(17)`. Verlo fallar. Después, `ROL/main/resources/db/migration/roles/V10__acuses_lectura.sql`, según `contracts/roles.md`: `('ACUSES', 'Acuses', 17)`, `('ACUSES', 'LECTURA')` y los tres `rol_permiso` con alcance `TODO`, con el comentario que cita D-123 y D-63. Y `ACUSES` en `SPA/sesion/funcionalidades.ts` (el comentario pasa a «Las 17 funcionalidades…»).
- [X] T008 [P] Primero, `AcuseTest` (`REP/test/java/.../dominio/`): `Acuse.de(publicacion, identificacion, usuario, momento)` toma el periodo, la versión y el hash de la publicación; exige la identificación y el usuario no vacíos. Verlo fallar. Después, en `REP/main/java/.../dominio/`:
  - `Acuse` (record): `id` (UUID nuevo), `periodo`, `version` (≥ 1), `hashVersion` (`^[0-9a-f]{64}$`), `identificacion`, `usuario`, `registradoEn`, sin métodos que lo cambien;
  - `AcuseYaRegistrado` (RuntimeException), con el acuse existente.
- [X] T009 Primero, `AcusesJdbcIntegrationTest` (`REP/integrationTest/java/ec/mdd/reporting/`, junto a `ExportacionesSigaJdbcIntegrationTest`, Testcontainers, con `ReportingFlywayConfig`); y, si `ReportingEsquemaIntegrationTest` enumera las tablas del esquema, sumar `acuse`:
  - `guardarSiNoExiste` guarda y devuelve vacío; el segundo, con otro id, devuelve el existente sin guardar;
  - dos hilos a la vez con el mismo docente y versión: una sola fila, y uno de los dos recibe el existente;
  - otra versión del mismo docente se guarda;
  - `update` y `delete` de la fila fallan por el disparador;
  - `delPeriodo` y `delDocente` devuelven lo guardado.

  Verlo fallar. Después:
  - `REP/main/resources/db/migration/reporting/V4__acuse.sql` según `data-model.md`: `id uuid primary key`, `periodo varchar(20)` con `check (periodo ~ '^[A-Za-z0-9._-]{1,20}$')`, `version integer check (version >= 1)`, `hash_version char(64)` con `check (hash_version ~ '^[0-9a-f]{64}$')`, `identificacion varchar(20) check (length > 0)`, `usuario varchar(64) check (length > 0)`, `registrado_en timestamptz`, todos `not null`; `unique (periodo, version, identificacion)`; el índice `(periodo, identificacion, version desc)`; el disparador `acuse_sin_cambios` como `exportacion_siga_sin_cambios`;
  - el puerto `Acuses` (`REP/main/java/.../puertos/salida/`), con su JavaDoc: por qué la restricción única y no una lectura previa;
  - `AcusesJdbc` (`REP/main/java/.../adaptadores/salida/`) con `insert … on conflict (periodo, version, identificacion) do nothing` y la lectura del existente;
  - el bean en `ConfiguracionReporting`.
- [X] T010 [P] Primero, en `RegistroEnBitacoraEventosTest` (`REP/test/java/.../adaptadores/salida/`): la entrada de un acuse tiene la acción `ACUSE_REGISTRADO`, el usuario y el momento del acuse, el periodo, el objeto `{periodo, version, identificacion}` y lo nuevo `{acuse}`; sin nombre ni hash. Verlo fallar. Después, `registrar(Acuse)` en `RegistroEnBitacora` y en `RegistroEnBitacoraEventos`.

**Checkpoint**: el contrato, el catálogo, el permiso, la tabla y la entrada de la bitácora están listos.

---

## Phase 3: User Story 1 - El docente acusa recibo de su distributivo (Priority: P1) 🎯 MVP

**Goal**: desde «Mi distributivo», el docente registra el acuse de la versión vigente, una sola vez, con su entrada en la bitácora.

**Independent Test**: `RegistrarAcuseServicioTest`, `MiDistributivoContratoTest` y R13 del script (201, 409, una fila, una entrada, el disparador, los 403 y el 409 de la cuenta sin docente).

- [X] T011 [US1] Primero, `RegistrarAcuseServicioTest` (`REP/test/java/.../aplicacion/`, Mockito en los puertos):
  - el acuse lleva la identificación de la cuenta, la versión y el hash de la publicación vigente, el usuario y el momento del reloj;
  - sin identificación, `CuentaSinDocente`, sin leer la publicación;
  - sin publicación, `SinPublicacion`; sin carga en la versión (`ContenidoDeLaVersion.contenido` vacío), `DocenteSinDistributivo`; en los dos, nada guardado ni registrado;
  - en la transacción: `guardarSiNoExiste` y, solo si guardó, `registrar(acuse)`;
  - ya existente, `AcuseYaRegistrado` con el existente, sin entrada en la bitácora;
  - la publicación en reforma (`enReforma`) acusa su versión, sin bloquearse (FR-012);
  - si Usuarios, Aprobación o Generación no responden o responden mal (`ProcesoSinRespuesta`, `ProcesoConError`), el error se propaga y no se guarda nada ni se registra en la bitácora (caso límite).

  La carga se comprueba con `ContenidoDeLaVersion.contenido`, sin verificar el hash del contenido como hace el reporte individual: si el contenido no coincidiera, «Mi distributivo» ya muestra el error y no ofrece el acuse; se anota como desviación en la evidencia (T028).

  Verlo fallar. Después, el puerto `RegistrarAcuse` (`REP/main/java/.../puertos/entrada/`), `RegistrarAcuseServicio` (`REP/main/java/.../aplicacion/`; su JavaDoc dice por qué la versión no viene del pedido) y su bean.
- [X] T012 [US1] Primero, `EstadoDelAcuse` en `ConsultarAcusesServicioTest` (`REP/test/java/.../aplicacion/`): `mio(periodo, usuario)` da la versión vigente, el acuse de esa versión o, si no lo hay, el último de una versión anterior; sin identificación, `CuentaSinDocente`; sin publicación, `SinPublicacion`; sin carga, `DocenteSinDistributivo`. Verlo fallar. Después, `EstadoDelAcuse` (dominio), el puerto `ConsultarAcuses` con `mio`, `ConsultarAcusesServicio` y su bean.
- [X] T013 [US1] Primero, en `MiDistributivoContratoTest` (`REP/test/java/.../adaptadores/entrada/`):
  - `consultarMiAcuse`: pendiente, registrado y con anterior, con `no-store`;
  - `registrarMiAcuse`: 201 con el `Acuse`; 409 `REPORTING_ACUSE_YA_REGISTRADO` con `version` y `registradoEn` en los detalles; los 404 y 409 de siempre; el 502 y el 504;
  - SC-003: un `POST` con un cuerpo `{"identificacion": "0109990010", "version": 2}` y con `?identificacion=` y `?version=` en la URL registra igual el acuse del docente de la cuenta, de la versión vigente (el doble lo comprueba);
  - el 403 al registrar con solo `MI_DISTRIBUTIVO:LECTURA`, y al consultar sin permisos;
  - el doble recibe el usuario del token, nunca un dato del pedido.

  Y `REPORTING_ACUSE_YA_REGISTRADO` en `ErroresReportingTest`. Verlo fallar. Después, las dos operaciones en `MiDistributivoControlador` (`@PreAuthorize` con `PERMISO_MI_DISTRIBUTIVO:LECTURA` y `PERMISO_MI_DISTRIBUTIVO:ESCRITURA`) y la entrada en `ErroresReporting` con `EntradaCatalogo.conDetalles`.
- [X] T014 [US1] En `SPA/pantallas/mi-distributivo/`, primero los casos en `MiDistributivo.test.tsx` y después la sección «Acuse de recibo» en `MiDistributivo.tsx` (o un componente `AcuseDeRecibo.tsx` en la misma carpeta) y su consulta en `consultas.ts` (`['mi-distributivo', periodo, 'acuse']`), según `contracts/spa.md`:
  - pendiente, con el botón; registrado, con la fecha y sin botón;
  - el diálogo con el texto de FR-002: «Cancelar» no pide nada y devuelve el foco; «Acusar recibo» hace el `POST`;
  - «Acuse registrado.» en `role="status"`; el 409 ya registrado vuelve a pedir el estado y anuncia «Ya habías acusado recibo de esta versión.»; otro error, `AvisoDeError` en el diálogo;
  - sin `MI_DISTRIBUTIVO:ESCRITURA`, sin botón;
  - sin carga, sin publicación o sin docente, sin sección;
  - la prueba de F21-H01 que decía «nada del acuse» se reemplaza por estas.
- [X] T015 [US1] En `frontend/e2e/mi-distributivo.spec.ts` (Playwright, API simulada): el acuse con el teclado (botón, diálogo, confirmación, la fecha y el anuncio) y axe-core sin fallas con la sección pendiente, con el diálogo abierto y registrada.

**Checkpoint**: el docente acusa recibo; un segundo intento no crea otro.

---

## Phase 4: User Story 2 - El seguimiento de los acuses (Priority: P1)

**Goal**: el Vicerrector, Talento Humano y el Administrador ven, por periodo, qué docentes con carga en la versión vigente acusaron, cuándo, y cuántos faltan.

**Independent Test**: `SeguimientoDeAcusesTest`, `AcusesContratoTest` y R13 (los mismos docentes que el reporte general, el resumen, los 403).

- [X] T016 [P] [US2] Primero, `SeguimientoDeAcusesTest` (`REP/test/java/.../dominio/`):
  - una fila por docente de la versión, ordenada por nombre y, a igual nombre, por identificación;
  - `acusados + pendientes = total`;
  - el acuse de la versión; el último anterior solo si no hay el de la versión y su versión es menor;
  - un acuse de alguien que no está en la versión no cuenta;
  - sin acuses, todos pendientes.

  Verlo fallar. Después, `SeguimientoDeAcuses.de(publicacion, docentesDeLaVersion, acusesDelPeriodo)` en `REP/main/java/.../dominio/`.
- [X] T017 [US2] Primero, en `ConsultarAcusesServicioTest`: `publicaciones()` da las vigentes; `seguimiento(periodo)` lee la publicación vigente, los docentes de su versión (`ContenidoDeLaVersion.docentes`) y los acuses del periodo; sin publicación, `SinPublicacion`; sin contenido de la versión, `ContenidoInconsistente`; no registra nada en la bitácora. Verlo fallar. Después, `publicaciones` y `seguimiento` en el puerto y en el servicio.
- [X] T018 [US2] Primero, `AcusesContratoTest` (`REP/test/java/.../adaptadores/entrada/`, `@WebMvcTest` con `ValidadorDeContrato`): las dos operaciones con `ACUSES:LECTURA` y `no-store`; el 409 sin publicación; el 400 con un periodo inválido; el 502 y el 504; el 403 con `REPORTES:LECTURA`, con `MI_DISTRIBUTIVO:LECTURA` y sin permisos. Verlo fallar. Después, `AcusesControlador` (`REP/main/java/.../adaptadores/entrada/`), que implementa `AcusesApi` con `@PreAuthorize("hasAuthority('PERMISO_ACUSES:LECTURA')")`.
- [X] T019 [US2] En `SPA/pantallas/acuses/`, primero `Acuses.test.tsx` y después `Acuses.tsx` y `consultas.ts` (`['acuses', 'publicaciones']` y `['acuses', periodo]`), según `contracts/spa.md`:
  - el periodo propuesto y el cambio de periodo; sin publicaciones;
  - `DeLaPublicacion` y el resumen «N de T docentes acusaron recibo; faltan P.»;
  - el filtro «Todos», «Pendientes» y «Acusados», que no cambia el resumen;
  - la tabla con Identificación, Docente, Estado y Fecha, y «Pendiente · acusó la versión M»;
  - el error con `AvisoDeError`.
- [X] T020 [US2] Primero, en `SPA/navegacion/Marco.test.tsx` y `enlaces.test.ts`: «Acuses» solo con `ACUSES:LECTURA`, después de «Reportes». Después, la entrada en `Marco.tsx` y la ruta `/acuses` en `SPA/rutas.tsx` con `RutaConPermiso funcionalidad="ACUSES" tipo="LECTURA"`.
- [X] T021 [US2] En `frontend/e2e/acuses.spec.ts` (Playwright, API simulada): el Vicerrector ve el seguimiento y filtra los pendientes con el teclado; Talento Humano también; el Rector no ve la opción; axe-core sin fallas con datos y sin publicaciones.

**Checkpoint**: el seguimiento dice quién acusó y quién falta.

---

## Phase 5: User Story 3 - El acuse de la versión nueva tras una reforma (Priority: P2)

**Goal**: publicada una reforma, el docente acusa la versión nueva y los acuses anteriores no cambian; durante la reforma, el acuse es de la vigente.

**Independent Test**: las pruebas de T011, T012 y T016 con versiones anteriores, y R5 y R6 del script.

- [X] T022 [US3] Comprobar y, si falta, sumar los casos de la reforma: en `RegistrarAcuseServicioTest`, con el acuse de la versión 1 y la publicación de la 2, se guarda el de la 2; en `ConsultarAcusesServicioTest`, el estado con la 2 vigente da `anterior` de la 1; en `MiDistributivo.test.tsx`, «Todavía no acusaste recibo de la versión 2.» con «Acusaste la versión 1 el …»; en `Acuses.test.tsx`, el pendiente con la versión anterior.
- [X] T023 [US3] En `deploy/probar_documento_firmable.sh`, según `contracts/demostracion.md`:
  - **R1:** el acuse de `docente.demo` en EN_OCS, 409 `REPORTING_SIN_PUBLICACION`, sin fila ni entrada;
  - **R13** (`acuse_de_recibo`, después de R12): el estado pendiente; dos pedidos a la vez (uno 201 y el otro 409 con la misma fecha) y una sola fila; un pedido más, 409; una entrada `ACUSE_REGISTRADO`; `update` y `delete` rechazados (`consultar_base`); el 409 de `docente.coordinador.demo` y el 403 del Rector; el seguimiento por `vicerrectorado.demo` y `datos.demo` con los mismos docentes que el reporte general, una vez cada uno, `0109990341` acusado y el resumen que suma el total; el 403 del Rector y de `docente.demo`; ninguna entrada por consultar;
  - **R5:** durante la reforma, el estado y el 409 son de la versión 1, y el seguimiento es el de R13;
  - **R6:** con la versión 2 publicada, el estado con `anterior` de la 1; el seguimiento con `0109990341` pendiente; el acuse de la 2 (201); dos acuses en la base, el de la 1 sin cambios; dos entradas;
  - la línea `verificar` de R13 y el comentario de la cabecera, con F21-H02 y D-123.

**Checkpoint**: la reforma deja los acuses anteriores y abre el de la versión nueva.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T024 Correr el build completo (`./gradlew build integrationTest jacocoTestReport --continue`), la SPA (`tipos`, `lint`, `formato:verificar` y Vitest completo) y Playwright. Comprobar:
  - la cobertura de Reporting y Roles (mínimo 60 %, D-32);
  - Spotless, SpotBugs, ArchUnit y Spring Modulith en verde;
  - `BitacoraSinBorradoContratoTest` con `--rerun-tasks`;
  - Gitleaks sobre los archivos de la rama;
  - el script completo contra el perfil recreado (`docker compose build identidad salida frontend`; con la aprobación del autor para `down -v`), con R1 a R13 y todos los pasos de firma.
- [X] T025 [P] Revisar el JavaDoc (principio XII) en `Acuse`, `AcuseYaRegistrado`, `EstadoDelAcuse`, `SeguimientoDeAcuses`, `Acuses`, `AcusesJdbc`, `RegistrarAcuse`, `RegistrarAcuseServicio`, `ConsultarAcuses`, `ConsultarAcusesServicio`, `AcusesControlador` y las operaciones nuevas de `MiDistributivoControlador`.
- [X] T026 [P] Medir y anotar en la evidencia: SC-007 (el seguimiento de 2026-I por el API Gateway, `curl -w '%{time_total}'`, cinco pedidos) y SC-001 (del botón a la fecha en pantalla, en el recorrido).
- [X] T027 El recorrido de `quickstart.md` §1 a §4 en el perfil real, con el teclado (Playwright sin API simulada, archivo temporal fuera del repositorio): el acuse de un docente, el seguimiento como Vicerrector y Talento Humano, el Rector sin la opción, y axe-core. El lector de pantalla queda para el autor.
- [X] T028 Crear `specs/063-acuse-recibo/evidencia.md`, como la de 062: las pruebas, el script, las mediciones, el recorrido, las desviaciones y los criterios de terminado. Entre las desviaciones: FR-021 se cumple por diseño (Reporting no escribe en otros servicios; ArchUnit y Spring Modulith lo verifican), y el acuse comprueba la carga sin verificar el hash del contenido (T011).
- [ ] T029 Fusionar solo con la aprobación del autor y todas las comprobaciones en verde. El PR lleva `Closes #271`; con eso, F21 (#260) queda con sus dos historias cerradas y se cierra aparte, con la aprobación del autor.

---

## Dependencies & Execution Order

- **Setup:** T002 y T003 antes de todo (T003 antes de cualquier código: principio III). T001 ya está.
- **Fundacional:** T004 y T005 antes de T006. T007, T008 y T010 en paralelo después de T006; T009 después de T008.
- **US1** (T011 a T015) depende de la fase 2. T011 → T012 → T013 → T014 → T015.
- **US2** (T016 a T021) depende de la fase 2 y de T012 (el puerto `ConsultarAcuses`). T016 puede ir en paralelo con US1.
- **US3** (T022 y T023) depende de US1 y US2.
- **Polish** (T024 a T029) al final; T029 solo con la aprobación del autor.

### Parallel Opportunities

- Fase 2: T004 ∥ T005; después T007 ∥ T008 ∥ T010.
- US2: T016 (dominio del seguimiento) mientras se hace US1.
- Polish: T025 ∥ T026.

### Parallel Example: fase 2

```text
T007 la migración de Roles y su prueba de la matriz
T008 el dominio del acuse
T010 la entrada de la bitácora
```

## Implementation Strategy

### MVP (US1)

Fases 1 y 2, y US1: el docente acusa recibo, una vez por versión, con la bitácora. Se valida con `RegistrarAcuseServicioTest`, el contrato y el primer tramo de R13.

### Incremental

1. US1: el acuse.
2. US2: el seguimiento, que cierra el segundo escenario del issue.
3. US3: la reforma, con R5 y R6.
4. Polish: build, script, mediciones, recorrido y evidencia.
