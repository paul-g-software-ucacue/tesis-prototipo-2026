---

description: "Tareas de F11-H02: devolver el consolidado desde la revisión con observación"
---

# Tasks: Devolver el consolidado desde la revisión con observación

**Input**: documentos de diseño en `specs/068-devolver-revision/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/) y [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas: la prueba del dominio va antes y tiene que fallar primero.

**Decisiones**:
- las aclaraciones del autor del 2026-12-05 (en la spec);
- D-129, por escribir en T001 con la aprobación del autor;
- D-16, D-83, D-95, D-98, D-99, D-105, D-106, D-108, D-113, D-114, D-127;
- MD-01 y MD-04 del modelo de dominio. El glosario no cambia (research §11).

**Organization**:
- **Fundacional:** el contrato, el catálogo, la migración y el tipo de transición. Bloquea las historias.
- **US1:** devolver con una observación.
- **US2:** quien consolida ve la observación y recibe la notificación.
- **US3:** sin observación no hay devolución.
- **US4:** solo el rol de la etapa, y solo si la configuración lo admite.
- **Cierre.**

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede hacerse en cualquier orden respecto de las otras [P] de su fase.
- **Rutas:** relativas a la raíz. Abreviaturas:
  - `OCS` = `backend/servicios/validacionocs/src`;
  - `OCSD` = `OCS/main/java/ec/mdd/validacionocs`;
  - `OCST` = `OCS/test/java/ec/mdd/validacionocs`;
  - `SPA` = `frontend/src`.

## Convenciones

- **El orden de las comprobaciones** (research §3): periodo cerrado (en el caso de uso) → rol de EN_REVISION_VRA (`RolDeOtraEtapa`, 403 común) → estado EN_REVISION_VRA (`DevolucionFueraDeLaRevision`, 409) → EN_REVISION_VRA con `admiteDevolucion` y EN_CONSOLIDACION activa (`RevisionSinDevolucion`, 409) → sin rechazo pendiente (`RequiereVersionNueva`, 409).
- **La observación:** «de 10 a 500 caracteres, sin los espacios de los extremos». En el contrato, `minLength: 10` y `maxLength: 500`; en el dominio, `Observacion`. La arma el adaptador de entrada: un texto inválido es 400 antes del dominio, como en `devolverParciales`.
- **Una transacción** con el proceso bloqueado (D-83). Sin órdenes a Generación.
- **Un intento rechazado** no guarda transición, ni notifica, ni anota en la bitácora (FR-010).
- **Mensajes:** en «tú» (D-74). Los errores, del catálogo con sus 8 columnas.
- **Pruebas:** Mockito solo en la aplicación. En el contrato, tokens con reclamos reales (`AutoridadesDelToken`).

---

## Phase 1: Setup

- [X] T001 Con la aprobación del autor, escribir D-129 en `docs/decisiones.md`, con su fila en el índice, según research §11: la devolución desde EN_REVISION_VRA va solo a EN_CONSOLIDACION, con una observación sobre el consolidado; el tipo `DEVOLUCION_DE_REVISION` con su tabla; se rechaza si EN_REVISION_VRA no admite devolución o EN_CONSOLIDACION está desactivada; la observación se ve hasta que vuelve a la revisión; sin versión nueva y con los parciales enviados; notifica al rol de EN_CONSOLIDACION. Anotar en D-98 y D-108 que D-129 los precisa. Pasar «Siguiente número libre» a D-130.

---

## Phase 2: Foundational (Blocking Prerequisites)

- [X] T002 Contrato en `contratos/validacionocs/openapi.yaml`, según [contracts/validacionocs.md](contracts/validacionocs.md):
  - la operación `POST /api/validacionocs/periodos/{periodo}/devolucion-de-revision` (`devolverDesdeLaRevision`, tag Aprobacion, `x-mdd-permiso: DISTRIBUTIVO:APROBACION`) con sus respuestas 200, 400, 401, 403, 404, 409, 500, 502 y 504;
  - `SolicitudDeDevolucionDeRevision` (`additionalProperties: false`, `required: [observacion]`, `observacion` con `minLength: 10` y `maxLength: 500`);
  - `DevolucionDeRevisionDelFlujo` (`required: [por, en, observacion]`, `en` `date-time`, `observacion` `maxLength: 500`) y `EstadoDelFlujo.devolucionDeRevision` opcional;
  - `TransicionDelFlujo.tipo` suma `DEVOLUCION_DE_REVISION` y `TransicionDelFlujo.observacion` opcional (`maxLength: 500`);
  - `AccionDelFlujo` suma `DEVOLVER_CONSOLIDADO`.
  Regenerar `SPA/api/generado/validacionocs.d.ts` y la interfaz del controlador.
- [X] T003 [P] Catálogo en `contratos/comun/errores.md`: las filas de `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION` y `VALIDACIONOCS_REVISION_SIN_DEVOLUCION` con las 8 columnas de [contracts/validacionocs.md](contracts/validacionocs.md); ampliar el «Cuándo» de `VALIDACIONOCS_OBSERVACION_INVALIDA` (y su mensaje a «La observación de una devolución tiene de 10 a 500 caracteres.») y de `VALIDACIONOCS_REQUIERE_VERSION_NUEVA`.
- [X] T004 [P] Migración `OCS/main/resources/db/migration/validacionocs/V11__devolucion_de_revision.sql`: `transicion_tipo_check` (el nombre de V4) suma `'DEVOLUCION_DE_REVISION'`; la tabla de solo inserción `devolucion_de_revision (transicion_id uuid primary key references transicion (id) on delete cascade, observacion varchar(500) not null check (length(btrim(observacion)) between 10 and 500))`, con el comentario del principio VII; `transicion.tipo` pasa a `varchar(30)` (el tipo nuevo tiene 22 caracteres, lo encontró T010). Sumar el caso a `OCS/integrationTest/java/ec/mdd/validacionocs/ValidacionocsEsquemaIntegrationTest.java`.
- [X] T005 [P] Prueba primero en `OCST/dominio/TransicionTest.java`: `observacionDeRevision` presente si y solo si el tipo es `DEVOLUCION_DE_REVISION`; con ese tipo, `desde` EN_REVISION_VRA, `hacia` EN_CONSOLIDACION, sin carrera y sin `observaciones`. Debe fallar.
- [X] T006 Hacer pasar T005: `DEVOLUCION_DE_REVISION` en `OCSD/dominio/TipoDeTransicion.java`; el componente `Optional<Observacion> observacionDeRevision` en `OCSD/dominio/Transicion.java`, con su invariante y su JavaDoc, y vacío en los constructores de los demás tipos. Los `switch` sobre el tipo (`ProcesoAprobacion.destinoDe`, `MensajesDeTransicion`) dejan de compilar hasta US1 y US2: lanzar `IllegalStateException("F11-H02")` provisional y quitarlo en T011. (Hecho: los dos casos se escribieron de una vez, sin el provisional.)
- [X] T007 Persistencia en `OCSD/adaptadores/salida/RepositorioProcesoJdbc.java`: escribir la fila de `devolucion_de_revision` al guardar la transición y leerla al cargar el proceso, como `rechazo_en_firma` y `reforma`. Prueba en `OCS/integrationTest/java/ec/mdd/validacionocs/RepositorioProcesoIntegrationTest.java`: se guarda y se lee la observación.

**Checkpoint**: el contrato, la migración y la transición están; las historias pueden empezar.

---

## Phase 3: User Story 1 - Devolver el consolidado con una observación (Priority: P1) 🎯 MVP

**Goal**: el Vicerrector devuelve el distributivo de EN_REVISION_VRA a EN_CONSOLIDACION con una observación; la versión y sus ajustes se conservan.

**Independent Test**: con el distributivo en EN_REVISION_VRA, devolverlo desde «Consolidado del periodo»: queda en EN_CONSOLIDACION en la misma respuesta, con una transición y una entrada en la bitácora con la observación.

### Tests for User Story 1

- [X] T008 [P] [US1] En `OCST/dominio/ProcesoAprobacionTest.java`: `devolverDeRevision` en EN_REVISION_VRA con el rol pasa a EN_CONSOLIDACION, agrega una sola transición `DEVOLUCION_DE_REVISION` con quién, cuándo, versión, hash y observación, y no cambia los parciales; después `admiteAjusteDe` es falso, `validarAprobacion` lanza `EtapaNoAdmiteAprobacion` y `validarRevision` vuelve a aplicar; `llegadaALaEtapa()` es el momento de la devolución (D-114); la segunda devolución lanza `DevolucionFueraDeLaRevision`; después de un rechazo en firma con su `VERSION_NUEVA` se puede devolver, y con el rechazo pendiente lanza `RequiereVersionNueva`. Debe fallar.
- [X] T009 [P] [US1] En `OCST/aplicacion/FlujoDelDistributivoServicioTest.java`: `devolverDesdeLaRevision` con el periodo cerrado lanza `PeriodoCerrado` sin leer el proceso; la devolución guarda una transición, notifica una vez y registra una entrada `DISTRIBUTIVO_DEVUELTO` con el detalle `{version, hash, observacion}`, antes `{estado: EN_REVISION_VRA}` y después `{estado: EN_CONSOLIDACION}`; Generación no recibe `marcarDevueltos` ni ninguna orden; un intento rechazado no guarda, ni notifica, ni registra. Debe fallar.
- [X] T010 [P] [US1] Integración nueva `OCS/integrationTest/java/ec/mdd/validacionocs/DevolucionDeRevisionIntegrationTest.java` (Testcontainers), como `DevolucionIntegrationTest`: la devolución deja la fila en `transicion` y en `devolucion_de_revision`; dos devoluciones simultáneas, y una devolución con una aprobación, dejan una sola salida de EN_REVISION_VRA y la segunda recibe 409 (SC-005). Además, una devolución simultánea con la pregunta de un ajuste (`revisionParaAjustar` con el bloqueo compartido, D-127): o el ajuste ve EN_REVISION_VRA y la devolución espera, o ve EN_CONSOLIDACION y se rechaza (caso límite «ajuste en curso»).

### Implementation for User Story 1

- [X] T011 [US1] En `OCSD/dominio/ProcesoAprobacion.java`: `validarDevolucionDeRevision(Solicitante)` con el orden de las convenciones y `devolverDeRevision(quien, observacion, version, hash, ahora)`; las excepciones `OCSD/dominio/DevolucionFueraDeLaRevision.java` y `OCSD/dominio/RevisionSinDevolucion.java`; `destinoDe` → el rol de EN_CONSOLIDACION sin carrera; el caso `DEVOLUCION_DE_REVISION` en `OCSD/dominio/MensajesDeTransicion.java` con el título, el cuerpo y el enlace de data-model.md (sin el provisional de T006). JavaDoc en español con D-129. Hace pasar T008.
- [X] T012 [US1] Puerto de entrada `OCSD/puertos/entrada/DevolverDesdeLaRevision.java` e implementación en `OCSD/aplicacion/FlujoDelDistributivoServicio.java`: `exigirAbierto`, `actual(periodo)` y el hash sin bloqueo; validar sin bloqueo; en una transacción con el proceso bloqueado, `devolverDeRevision`, `procesos.guardar`, `notificacion.notificar` y `registro.registrar`; el caso `DEVOLUCION_DE_REVISION` en `cambio(...)` con la acción `DISTRIBUTIVO_DEVUELTO`. Hace pasar T009.
- [X] T013 [US1] Controlador `OCSD/adaptadores/entrada/FlujoControlador.java`: `devolverDesdeLaRevision` con `@PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:APROBACION')")`; arma la `Observacion` (inválida → `ObservacionInvalida` sin carrera: sumar un constructor sin carrera a `OCSD/dominio/ObservacionInvalida.java` y que el detalle use el campo `observacion`); traduce `RolDeOtraEtapa` a 403 como en `aprobarContenido`. Las dos excepciones en `OCSD/adaptadores/entrada/ErroresValidacionocs.java`, el mensaje nuevo de `VALIDACIONOCS_OBSERVACION_INVALIDA`, y sus casos en `OCST/adaptadores/entrada/ErroresValidacionocsTest.java`. Sumar la ruta a `PermisosValidacionocsTest.java`, que la comprueba contra toda la matriz D-16 (SC-004). T010 pasa con T012.
- [X] T014 [US1] En `OCST/adaptadores/entrada/FlujoContratoTest.java` (y `FlujoEnMemoria.java` si hace falta): con un token real del Vicerrector, 200 con `etapa` EN_CONSOLIDACION y la respuesta del contrato.
- [X] T015 [US1] SPA: `SPA/pantallas/comun/DialogoDeDevolucionDeRevision.tsx`, con el patrón de `DialogoDeReforma.tsx`: título «Devolver a consolidación», el texto de qué pasa, el campo «Observación» con la ayuda, el contador «N de 500 caracteres» y el error junto al campo, «Cancelar» enfocado al abrir y «Confirmar» deshabilitado mientras el texto recortado tenga menos de 10; con 200 cierra y actualiza el flujo; el 400 va junto al campo y el 409 queda en el diálogo, como al aprobar. En `SPA/pantallas/comun/EstadoDelFlujo.tsx`, el botón «Devolver a consolidación» con `DEVOLVER_CONSOLIDADO`, y la llamada en `SPA/pantallas/comun/flujo.ts`. Pruebas en `SPA/pantallas/comun/DialogoDeDevolucionDeRevision.test.tsx` (el largo, el envío, el 400 y el 409) y en `EstadoDelFlujo.test.tsx`.

**Checkpoint**: el Vicerrector devuelve por la API y en la tarjeta del flujo.

---

## Phase 4: User Story 2 - Quien consolida ve la observación y recibe una notificación (Priority: P1)

**Goal**: el Responsable recibe la notificación con la observación y la ve en la tarjeta del flujo hasta que el distributivo vuelve a la revisión.

**Independent Test**: después de una devolución, con `consolidacion.demo`, la campana muestra la notificación con la observación, y «Consolidado del periodo» la muestra con quién y cuándo; al enviar otra vez a revisión, el aviso desaparece y la transición sigue en el historial.

### Tests for User Story 2

- [X] T016 [P] [US2] En `OCST/dominio/MensajesDeTransicionTest.java`: `DEVOLUCION_DE_REVISION` → título «El consolidado de {periodo} volvió a {nombre de EN_CONSOLIDACION}», cuerpo «Observación: «{texto}»» y el enlace de EN_CONSOLIDACION. En `OCST/adaptadores/salida/PublicadorDeNotificacionesTest.java`: un mensaje, al rol de EN_CONSOLIDACION, sin pedir nombres de carreras. En `ProcesoAprobacionTest.java`: `devolucionDeRevisionVigente()` presente tras la devolución, también tras una devolución de parciales posterior, y vacío después de volver a EN_REVISION_VRA. Debe fallar.

### Implementation for User Story 2

- [X] T017 [US2] `devolucionDeRevisionVigente()` en `ProcesoAprobacion.java`, como `rechazoVigente`, y lo que falte del mensaje de T011 para que pase T016.
- [X] T018 [US2] La vista en `OCSD/aplicacion/FlujoDelDistributivoServicio.java` y `OCSD/puertos/entrada/FlujoDelDistributivo.java`: `devolucionDeRevision {por, en, observacion}` y `observacion` en la transición del historial; su traducción en `FlujoControlador.java`. Caso en `FlujoContratoTest.java`: el campo con la observación tras devolver y ausente tras enviar a revisión.
- [X] T019 [US2] SPA: en `SPA/pantallas/comun/EstadoDelFlujo.tsx`, el aviso (`role="note"`) «Devuelto desde la revisión por {por} el {en}» con la observación. (La tarjeta no tiene vista de historial: FR-016 lo cubren `transiciones` en la API y la bitácora; ver contracts/spa.md.) Casos en `EstadoDelFlujo.test.tsx` y `SPA/pantallas/consolidado/Consolidado.test.tsx` (el aviso se ve sin abrir la bitácora, SC-007).

**Checkpoint**: la devolución sirve a quien debe corregir.

---

## Phase 5: User Story 3 - Sin observación, no hay devolución (Priority: P1)

**Goal**: una devolución sin una observación válida se rechaza sin dejar nada.

**Independent Test**: devolver con la observación vacía, solo de espacios o de 9 caracteres: 400 `VALIDACIONOCS_OBSERVACION_INVALIDA`, el distributivo sigue en EN_REVISION_VRA y no hay transición.

- [X] T020 [P] [US3] En `FlujoContratoTest.java`: sin `observacion`, `""`, solo espacios, 9 caracteres y 501 caracteres → 400 `VALIDACIONOCS_OBSERVACION_INVALIDA` (o `COMUN_SOLICITUD_INVALIDA` si el cuerpo falta), y el caso de uso no se llama. 10 caracteres después de recortar → 200.
- [X] T021 [US3] Hacer pasar T020 en `FlujoControlador.java`, sin cambiar la validación de `devolverParciales`; comprobar que sus pruebas siguen pasando con el mensaje nuevo.

**Checkpoint**: RF-36 se cumple.

---

## Phase 6: User Story 4 - Solo el rol de la etapa, y solo si la etapa admite devolución (Priority: P1)

**Goal**: solo el rol de EN_REVISION_VRA devuelve, y solo si la copia de la configuración lo admite.

**Independent Test**: con otro rol, 403; con `admite_devolucion: false` en EN_REVISION_VRA o EN_CONSOLIDACION desactivada, 409 y sin la acción.

- [X] T022 [P] [US4] En `ProcesoAprobacionTest.java`: `validarDevolucionDeRevision` sin el rol → `RolDeOtraEtapa`; en cada otra etapa → `DevolucionFueraDeLaRevision`; con `admiteDevolucion` falso en EN_REVISION_VRA o EN_CONSOLIDACION inactiva → `RevisionSinDevolucion`; `acciones(quien)` en EN_REVISION_VRA lleva `DEVOLVER_CONSOLIDADO` solo con el rol, sin rechazo pendiente y con la devolución admitida, y nunca a otro rol. En `FlujoContratoTest.java`, con tokens reales: el Responsable de consolidación, el Coordinador y el Rector (tiene el permiso, no el rol) → 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`; fuera de la revisión → 409 `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION`; periodo cerrado → 409 `VALIDACIONOCS_PERIODO_CERRADO`. Debe fallar en lo que falte.
- [X] T023 [US4] Hacer pasar T022: `DEVOLVER_CONSOLIDADO` en `OCSD/dominio/AccionDelProceso.java` y en `acciones()` de `ProcesoAprobacion.java`, junto a `APROBAR_CONTENIDO` y `AJUSTAR`; su traducción en `FlujoControlador.java`.
- [X] T024 [US4] SPA: sin `DEVOLVER_CONSOLIDADO`, la tarjeta no ofrece el botón. Caso en `EstadoDelFlujo.test.tsx`. Playwright con axe en `frontend/e2e/consolidado.spec.ts`: el diálogo abierto, con el error, y el aviso de la observación, sin fallas (SC-008).

**Checkpoint**: las cuatro historias funcionan por separado.

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T025 `deploy/probar_devolucion_revision.sh`, según [contracts/demostracion.md](contracts/demostracion.md) (pasos 1 a 9), sobre el arranque de `probar_ajuste_revision.sh`, con su paso «Devolución desde la revisión» en `.github/workflows/perfil-consolidado.yml` después de «Ajuste en la revisión». Revisar que la limpieza de los `probar_*.sh` que borran transiciones de `validacionocs` deje correr el `on delete cascade` hacia `devolucion_de_revision` (sin `session_replication_role = replica` en esas sentencias). Correr shellcheck y pasar el script y todos los `probar_*.sh` en un perfil aislado (`COMPOSE_PROJECT_NAME=mdd068prueba`), y después `down -v`.
- [X] T026 Correr en `backend/` `./gradlew -q spotlessApply` y `./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest`, y en la SPA (con Docker, `node:24-bookworm-slim` y `mcr.microsoft.com/playwright:v1.65.1-noble`) prettier, tipos, eslint, Vitest y Playwright con axe. Corregir lo que falle.
- [X] T027 Crear `specs/068-devolver-revision/evidencia.md`, con las pruebas, el script, los casos límite, los criterios SC-001 a SC-008 y el quickstart; marcar como deducido lo que no se vio en pantalla.
- [X] T028 Abrir el PR y fusionar solo con la aprobación del autor (fusionado el #309). Después:
  - [X] comprobar el despliegue en la demo, en solo lectura (`b65bb0c3`, V11, la ruta y los textos);
  - [ ] la comprobación del autor del quickstart, con SC-001 (exige llevar 2026-I a EN_REVISION_VRA);
  - [X] el PR de evidencia con `Closes #265`.

---

## Dependencies & Execution Order

- **T001:** antes de todo el código.
- **Fundacional:** T002 antes del código. T003, T004 y T005 en paralelo. T005 antes de T006; T004 y T006 antes de T007.
- **US1:** T008 a T010 en paralelo, después de T007. T011 antes de T012; T012 antes de T013 y T014; T015 después de T013.
- **US2:** depende de T012. T016 antes de T017; T017 antes de T018; T018 antes de T019.
- **US3:** depende de T013. Puede ir a la par de US2.
- **US4:** depende de T011 (dominio) y T015 (SPA). T023 puede ir a la par de US2.
- **Cierre:** al final.

## Parallel Example

```text
Después de T002: T003 (catálogo), T004 (migración) y T005 (prueba de Transicion) a la vez.
En US1: T008, T009 y T010 (las pruebas) a la vez.
US3 (T020-T021) y US4 backend (T022-T023) a la par de US2.
```

## Implementation Strategy

- **MVP:** las fases 1 a 3. El Vicerrector devuelve por la API y en la tarjeta del flujo, con la transición y la bitácora.
- **Después:** US2 (la notificación y la observación a la vista): sin ella la devolución no le sirve al Responsable.
- **Luego:** US3 y US4, que endurecen lo que ya funciona.
- **Al final:** el script, la verificación completa y el cierre.
- Cada fase deja el sistema en verde.
