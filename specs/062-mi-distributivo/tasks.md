---
description: "Tareas de F21-H01: consultar mi distributivo publicado"
---

# Tasks: Consultar mi distributivo publicado

**Input**: documentos de diseño en `specs/062-mi-distributivo/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas: en cada tarea, la prueba compila y se ve fallar antes del código que la hace pasar. Si no compila, primero va un esqueleto. Aprobación es dominio central: TDD estricto.

**Rutas**:
- `REP/` es `backend/servicios/reporting/src/`;
- `APR/` es `backend/servicios/validacionocs/src/`;
- `USU/` es `backend/servicios/usuarios/src/`;
- `SPA/` es `frontend/src/`;
- `.../` es el paquete `ec/mdd/reporting/`, `ec/mdd/validacionocs/` o `ec/mdd/usuarios/`.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede hacer en paralelo (otro archivo, sin depender de una tarea pendiente).
- **[Story]**:
  - **US1:** el docente ve su propio distributivo publicado;
  - **US2:** el docente descarga su reporte individual;
  - **US3:** la notificación lleva a «Mi distributivo».

---

## Phase 1: Setup

- [X] T001 Escribir **D-122** en `docs/decisiones.md`, en la fila del índice (después de D-121, sin caer en la matriz del anexo A) y en su sección, con research §1 a §10:
  - la identificación de la cuenta, por `consultarIdentificacion` de Usuarios, con un adaptador propio de Reporting, nunca del pedido ni del token;
  - `ConsultarMiDistributivoServicio`, que delega en `ConsultarReportes` y `DescargarReporte`;
  - las cuatro operaciones con `MI_DISTRIBUTIVO:LECTURA`;
  - `REPORTING_CUENTA_SIN_DOCENTE` (409);
  - los enlaces del rol Docente a `/mi-distributivo` en la publicación y en la reforma;
  - la identificación `0109990341` de `docente.demo`, como ajuste fuera de la spec;
  - la pantalla, que reutiliza las piezas de «Reportes»;
  - R12.

  **Alternativas:** las de research. **Estimación:** unas 16 h de las 26 h de F21 (research §10). Relacionar con RF-41, RF-45, RF-51, C-06, D-16, D-102, D-108, D-111, D-113 y D-115.
- [X] T002 Confirmar tres cosas y, si algo falta, pedírselo al autor antes de seguir:
  - que la rama es `062-mi-distributivo`, desde `main` actualizado;
  - que `.specify/feature.json` apunta a `specs/062-mi-distributivo`;
  - que el reparto de las 26 h de F21 (unas 16 para esta historia y unas 10 para F21-H02) es el que quiere el autor.

- [X] T003 Principio III: el término nuevo entra al glosario antes del código. «Mi distributivo» está en la matriz D-16 de la ERS, pero no en el glosario. En `~/Downloads/MDD_artefactos_desarrollo/requerimientos_mdd/sdd/modelo_dominio.md` y en su `modelo_dominio.docx` (copiar antes los originales como `*.antes-F21-H01`), en §7, junto a «Acuse», agregar la fila «Mi distributivo»: «La consulta, por el docente, de su propio distributivo publicado y su estado. Ver no es acusar recibo.» (`MiDistributivo`; Publicación y consulta; RF-51, D-16). «Reporte individual» ya está.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Propósito:** el contrato, el catálogo y la cuenta de la demo.

- [X] T004 [P] Ampliar `contratos/reporting/openapi.yaml` según `contracts/reporting.md`:
  - el tag `MiDistributivo` con su descripción;
  - `listarMisPublicaciones` (`GET /api/reporting/mi-distributivo/publicaciones`);
  - `consultarMiDistributivo` (`GET /api/reporting/periodos/{periodo}/mi-distributivo`);
  - `descargarMiDistributivoPdf` y `descargarMiDistributivoCsv` (`…/mi-distributivo.pdf` y `.csv`);
  - todas con `x-mdd-permiso: [MI_DISTRIBUTIVO:LECTURA]`, 401 y 403, y los esquemas, encabezados y respuestas que ya existen;
  - la respuesta nueva `components/responses/SinDocenteOSinPublicacion` (409, con `REPORTING_SIN_PUBLICACION` o `REPORTING_CUENTA_SIN_DOCENTE`).
- [X] T005 [P] En `contratos/comun/errores.md`, según research §4:
  - **el código nuevo** `REPORTING_CUENTA_SIN_DOCENTE` (409, Negocio), con su título, su descripción fija, su causa, su acción y su descripción técnica;
  - **las causas ampliadas:** `REPORTING_SIN_PUBLICACION` y `REPORTING_DOCENTE_SIN_DISTRIBUTIVO` suman «Mi distributivo» (F21-H01); `COMUN_PROCESO_CON_ERROR` y `COMUN_PROCESO_SIN_RESPUESTA` suman Usuarios.
- [X] T006 Regenerar las interfaces y los tipos de la SPA (`npm run generar:api` en `frontend/`, en `node:24-bookworm-slim` con `--security-opt label=disable`) y confirmar que todo compila, salvo la interfaz nueva `MiDistributivoApi`, que todavía no se implementa.
- [X] T007 [P] Primero, en `CargaUsuariosDemoTest` (`USU/test/java/.../infraestructura/`), sobre el archivo real: `docente.demo` tiene la identificación `0109990341` y `docente.coordinador.demo` no tiene. Verlo fallar. Después, en `USU/main/resources/usuarios-demo.yaml`:
  - sumar `identificacion: '0109990341'` a `docente.demo`;
  - cambiar el comentario: la identificación es la del docente que representa la cuenta, sea por un cargo (D-102) o para «Mi distributivo» (D-122).

---

## Phase 3: User Story 1 - El docente ve su propio distributivo publicado (Priority: P1) 🎯 MVP

**Goal**: «Mi distributivo» muestra al docente de la sesión su contenido de la versión publicada vigente, con el estado de la versión. Nunca el de otro.

**Independent Test**: `MiDistributivoContratoTest` y `ConsultarMiDistributivoServicioTest`, y R12 del script (igual al reporte del Rector, 403 del Rector y 409 de la cuenta sin docente).

- [X] T008 [US1] Primero, en `ClientesDeReportingTest` (`REP/test/java/.../adaptadores/salida/`), con `ReceptorSimulado`, para `/interno/usuarios/docente.demo/identificacion`:
  - el 200 da `0109990341`;
  - el 404 da vacío;
  - una identificación en blanco da vacío;
  - el 500 da `ProcesoConError`.

  Verlo fallar. Después:
  - el puerto `IdentificacionDeCuentas` (`REP/main/java/.../puertos/salida/`), con su JavaDoc: por qué la identificación sale de la cuenta y no del pedido;
  - el adaptador `IdentificacionDesdeUsuarios` (`REP/main/java/.../adaptadores/salida/`), propio de Reporting, con `ConsultasEntreProcesos`; su JavaDoc dice por qué no se comparte con Firma (principio V);
  - el bean en `ConfiguracionReporting`, con `mdd.procesos.identidad`.
- [X] T009 [US1] Primero, `ConsultarMiDistributivoServicioTest` (`REP/test/java/.../aplicacion/`, Mockito en los puertos):
  - `miDistributivo` llama a `ConsultarReportes.reporte` con la identificación de la cuenta y el usuario como `quien`;
  - sin identificación, `CuentaSinDocente`, sin llamar a `ConsultarReportes`;
  - Usuarios sin respuesta, `ProcesoSinRespuesta`;
  - `SinPublicacion` y `DocenteSinDistributivo` se propagan;
  - `publicaciones()` devuelve las de `ConsultarReportes`.

  Verlo fallar. Después:
  - `CuentaSinDocente` en `REP/main/java/.../dominio/`;
  - el puerto `ConsultarMiDistributivo` (`publicaciones()` y `miDistributivo(periodo, usuario)`; `descargar` lo suma T014);
  - `ConsultarMiDistributivoServicio`;
  - el bean.
- [X] T010 [US1] Primero, `MiDistributivoContratoTest` (`REP/test/java/.../adaptadores/entrada/`, `@WebMvcTest` con `ValidadorDeContrato`):
  - `listarMisPublicaciones` y `consultarMiDistributivo` con `MI_DISTRIBUTIVO:LECTURA`;
  - el 403 con solo `REPORTES:LECTURA` y sin permisos;
  - el 404 `REPORTING_DOCENTE_SIN_DISTRIBUTIVO`;
  - los dos 409;
  - el 400 con un periodo inválido;
  - el 502 y el 504;
  - el doble recibe el usuario del token, no otro dato.

  Y en `ErroresReportingTest`, el código nuevo. Verlo fallar. Después:
  - `MiDistributivoControlador` (`REP/main/java/.../adaptadores/entrada/`), que implementa `MiDistributivoApi` con `@PreAuthorize("hasAuthority('PERMISO_MI_DISTRIBUTIVO:LECTURA')")` y el usuario de `ReportesControlador.quien()`, reutilizando el mapeo del reporte de `ReportesControlador`: si es privado, se extrae a un método estático paquete-privado en `adaptadores/entrada` (por ejemplo, `RespuestasDeReporting`, que ya existe), sin cambiar las respuestas de «Reportes»;
  - `REPORTING_CUENTA_SIN_DOCENTE` en `ErroresReporting`.
- [X] T011 [P] [US1] En `SPA/pantallas/reportes/Reportes.tsx`, exportar `Reporte`, `DeLaPublicacion` y `AVISO_DEL_CSV`, sin cambiar lo que muestran. `Reportes.test.tsx` sigue en verde sin cambios.
- [X] T012 [US1] En `SPA/pantallas/mi-distributivo/`, primero `MiDistributivo.test.tsx` y después `MiDistributivo.tsx` y `consultas.ts`, según `contracts/spa.md`:
  - cada estado: cargando, sin publicaciones, el 404 sin carga, el 409 de la cuenta sin docente y el error;
  - el contenido, con `DeLaPublicacion` y `Reporte`, y la reforma;
  - el periodo propuesto y el cambio de periodo;
  - que ninguna petición lleve una identificación;
  - nada del acuse (FR-014a).
- [X] T013 [US1] Primero, en `SPA/navegacion/Marco.test.tsx` y `enlaces.test.ts`, la entrada «Mi distributivo» solo con `MI_DISTRIBUTIVO:LECTURA`, y un usuario con `MI_DISTRIBUTIVO:LECTURA` y `REPORTES:LECTURA` ve las dos entradas (caso límite). Después, el enlace en `Marco.tsx` y la ruta `/mi-distributivo` en el router, dentro de `RutaProtegida`.

**Checkpoint**: el docente ve su distributivo; nadie ve el de otro.

---

## Phase 4: User Story 2 - El docente descarga su reporte individual (Priority: P1)

**Goal**: desde «Mi distributivo», el PDF y el CSV de su reporte, iguales a los del Rector y en la bitácora.

**Independent Test**: R12 (el CSV idéntico al del Rector y 2 entradas `REPORTE_INDIVIDUAL_DESCARGADO` de `docente.demo`) y el contrato.

- [X] T014 [US2] Primero, en `ConsultarMiDistributivoServicioTest`:
  - `descargar(periodo, formato, usuario)` llama a `DescargarReporte.descargar` con la identificación de la cuenta y el usuario;
  - sin identificación, `CuentaSinDocente`, sin descargar.

  Verlo fallar. Después, `descargar` en el puerto y en el servicio.
- [X] T015 [US2] Primero, en `MiDistributivoContratoTest`:
  - `descargarMiDistributivoPdf` (`application/pdf`) y `descargarMiDistributivoCsv` (`text/csv`), con `Content-Disposition` y `no-store`;
  - sus 403 y 409.

  Después, las dos operaciones en `MiDistributivoControlador`, con las cabeceras de `DescargasControlador` (extraer lo común si hace falta, sin cambiar sus respuestas).
- [X] T016 [US2] En `SPA/pantallas/reportes/Reportes.tsx`, hacer que `Descargas` reciba de dónde descargar, y exportarla, sin cambiar «Reportes». Después, en `MiDistributivo.tsx`:
  - las dos descargas, con las operaciones `descargarMiDistributivo…`;
  - el aviso `AVISO_DEL_CSV` antes del CSV.

  Primero los casos en `MiDistributivo.test.tsx`: los nombres de los archivos y el aviso.

**Checkpoint**: el docente descarga su reporte, y queda en la bitácora.

---

## Phase 5: User Story 3 - La notificación lleva a «Mi distributivo» (Priority: P2)

**Goal**: la publicación y el inicio de la reforma llevan al rol Docente a `/mi-distributivo`.

**Independent Test**: `MensajesDeTransicionTest` y R12 y R5 del script (el enlace en la bandeja de `docente.demo`).

- [X] T017 [US3] TDD. Primero, en `MensajesDeTransicionTest` (`APR/test/java/.../dominio/`), según `contracts/aprobacion.md`:
  - la publicación: DOCENTE a `/mi-distributivo`, COORDINADOR_CARRERA a `/oferta` y OPERADOR_DATOS a `/`;
  - la reforma: DOCENTE a `/mi-distributivo`, OPERADOR_DATOS a `/`, COORDINADOR_CARRERA a `/oferta` y el rol de la etapa a la de su etapa.

  Verlo fallar. Después, en `MensajesDeTransicion` (`APR/main/java/.../dominio/`), el enlace del docente en `de` y en `enlaceDeLaReforma`, y el comentario que decía que los docentes «no pueden abrir otra pantalla del distributivo hasta F19».
- [X] T018 [US3] En `frontend/e2e/mi-distributivo.spec.ts` (Playwright, API simulada):
  - el docente ve su distributivo y descarga el CSV;
  - desde la campana, la notificación con el enlace `/mi-distributivo` lleva a la pantalla;
  - el Rector no ve la opción;
  - con la sesión vencida, abrir `/mi-distributivo` lleva a iniciar sesión y vuelve a la pantalla (caso límite);
  - axe-core sin fallas con datos, sin publicaciones y sin carga.
- [X] T019 [US3] En `deploy/probar_documento_firmable.sh`, según `contracts/demostracion.md`:
  - **R1:** `docente.demo` en EN_OCS, el 409;
  - **R12** (`mi_distributivo`, después de R11): igual al reporte del Rector con `jq -S`; el CSV idéntico; el PDF con `%PDF`; las 2 entradas de la bitácora; los 403 y el 409 de `docente.coordinador.demo`; el enlace de la notificación de la publicación;
  - **R5:** igual a R12 y el enlace de la reforma;
  - la línea `verificar` y el comentario de la cabecera.

**Checkpoint**: la notificación lleva al docente a su distributivo.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T020 Correr el build completo (`./gradlew build integrationTest jacocoTestReport --continue`), la SPA (`tipos`, `lint`, `formato:verificar` y Vitest completo) y Playwright. Comprobar:
  - la cobertura de Reporting, Aprobación y Usuarios (mínimo 60 %, D-32);
  - Spotless, SpotBugs, ArchUnit y Spring Modulith en verde, y que Reporting no usa clases de Usuarios;
  - `BitacoraSinBorradoContratoTest` con `--rerun-tasks`;
  - Gitleaks sobre `main..HEAD`;
  - el script completo contra el perfil recreado (con la aprobación del autor para `down -v`), con R1 a R12 y todos los pasos de firma: que la identificación nueva de `docente.demo` no cambie nada de Firma.
- [X] T021 [P] Revisar el JavaDoc (principio XII) en `IdentificacionDeCuentas`, `IdentificacionDesdeUsuarios`, `ConsultarMiDistributivo`, `ConsultarMiDistributivoServicio`, `CuentaSinDocente`, `MiDistributivoControlador` y `MensajesDeTransicion`.
- [X] T022 [P] Medir SC-006 y SC-004 y anotarlos en la evidencia:
  - «Mi distributivo» por el API Gateway (`curl -w '%{time_total}'`, cinco pedidos);
  - de la campana a la pantalla, en el recorrido.
- [X] T023 El recorrido de `quickstart.md` §1 a §4 en el perfil real, con el teclado (Playwright sin API simulada). El lector de pantalla queda para el autor.
- [X] T024 Crear `specs/062-mi-distributivo/evidencia.md`, como la de 061: las pruebas, el script, las mediciones, el recorrido, las desviaciones (con FR-016, que se cumple por diseño: el enlace se guarda en Notificaciones al enviar) y los criterios de terminado. La sección del equipo de demostración, después de fusionar, comprueba también que `docente.demo` tomó su identificación.
- [ ] T025 Fusionar solo con la aprobación del autor y todas las comprobaciones en verde. El PR lleva `Closes #270`. F21 (#260) sigue abierta hasta F21-H02 (#271).

---

## Dependencies & Execution Order

- **Setup:** T001, T002 y T003 antes de todo (T003 antes de cualquier código: principio III).
- **Fundacional:**
  - T004, T005 y T007 en paralelo;
  - T006 después de T004.
- **US1:**
  - T008 después de T006;
  - T009 después de T008;
  - T010 después de T005 y T009;
  - T011 en cualquier momento;
  - T012 después de T006 y T011;
  - T013 después de T012.
- **US2:**
  - T014 después de T009;
  - T015 después de T010 y T014;
  - T016 después de T012.
- **US3:**
  - T017 en cualquier momento después de T002 (otro servicio);
  - T018 después de T013, T016 y T017;
  - T019 después de T007, T015 y T017.
- **Cierre:**
  - T020 después de las tres historias;
  - T021 y T022 en paralelo con T020;
  - T023 después de T020;
  - T024 después de T020, T022 y T023;
  - T025 al final.

**Entre las historias:** US2 depende de US1 (el mismo caso de uso y el mismo controlador). US3 es independiente en el backend (Aprobación) y solo necesita la pantalla de US1 para su prueba de punta a punta.

### Parallel Opportunities

```text
T004, T005 y T007 (el contrato, el catálogo y la cuenta de la demo).
T011 (extraer las piezas de «Reportes») y T017 (Aprobación) en paralelo con T008 → T010.
T016 (SPA, US2) en paralelo con T014 → T015.
T021 y T022 en paralelo con T020.
```

---

## Implementation Strategy

### MVP First (User Story 1)

1. Setup y fundación, T001 a T007.
2. US1, T008 a T013: el docente ya ve su distributivo, y solo el suyo.
3. Validar con `MiDistributivoContratoTest` y el recorrido de `quickstart.md` §1.

### Incremental Delivery

1. La fundación.
2. US1: la consulta.
3. US2: las descargas, con la bitácora.
4. US3: el enlace de la notificación y la prueba de punta a punta.
5. El cierre: el build, el script, las mediciones, el recorrido, la evidencia y la fusión.

Una sola rama (`062-mi-distributivo`) y un solo PR. El primer commit lleva la spec, el plan, las tareas y D-122.
