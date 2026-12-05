# Evidencia: Devolver el consolidado desde la revisión con observación

F11-H02 (#265). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-05, sobre la rama `068-devolver-revision`, antes del pull request. Lo que no se vio en pantalla está marcado como **deducido**.

## Pruebas y comprobaciones (T026)

| Comprobación | Resultado | Cómo |
|---|---|---|
| Backend completo | 4538 pruebas unitarias y de integración (4 omitidas), 0 fallas | `./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest` |
| Cobertura de líneas (60 %, D-32) | `jacocoTestCoverageVerification` en verde. Validación OCS 84,4 % | `jacocoTestReport` |
| Dominio | `TransicionTest` (+4): `observacionDeRevision` presente si y solo si el tipo es `DEVOLUCION_DE_REVISION`, que va de EN_REVISION_VRA a EN_CONSOLIDACION sin carrera.<br>`ProcesoAprobacionTest` (sección F11-H02):<br>• la devolución pasa a EN_CONSOLIDACION con una sola transición y sin tocar los parciales;<br>• después, sin ajuste ni aprobación, con el envío a revisión otra vez y la llegada a la etapa en el momento de la devolución (D-114);<br>• la segunda devolución, cada otra etapa, otro rol, la configuración sin devolución y el rechazo pendiente (`RequiereVersionNueva`) se rechazan; con la versión nueva de D-106 se puede;<br>• las acciones, el destino de la notificación y la devolución vigente hasta volver a la revisión, también con una devolución de parciales en medio.<br>`MensajesDeTransicionTest` (+1): el título, «Observación: «…»» y el enlace `/consolidado` | `:servicios:validacionocs:test` |
| Aplicación | `FlujoDelDistributivoServicioTest` (+5): la devolución guarda, notifica una vez y registra `DISTRIBUTIVO_DEVUELTO` con `{periodo, version, hash, observacion}`, de EN_REVISION_VRA a EN_CONSOLIDACION, sin órdenes a Generación; al enviar otra vez a revisión, la observación sale de la vista y la transición queda; fuera de la revisión, otro rol y el periodo cerrado no guardan, ni notifican, ni registran | `:servicios:validacionocs:test` |
| Contrato y permisos | `FlujoContratoTest` (+7, con tokens reales de la matriz D-16): 200 con `devolucionDeRevision` y la transición con su observación; el Responsable la ve y puede enviar a revisión; al volver a la revisión el campo desaparece; sin observación, `""`, de espacios, 9 y 501 caracteres → 400, y 10 tras recortar → 200; fuera de la revisión y con `admite_devolucion: false` → 409 y sin la acción; sin distributivo 404, cerrado 409; los 9 roles que no son el Vicerrector (también el Rector, que tiene el permiso) → 403.<br>`PermisosValidacionocsTest`: la ruta exige `DISTRIBUTIVO:APROBACION`. `ErroresValidacionocsTest`: los dos códigos nuevos y el detalle `observacion`. `PublicadorDeNotificacionesTest` (+1): un mensaje al rol de EN_CONSOLIDACION, sin carrera ni consulta a Académico | `:servicios:validacionocs:test` |
| Base (Testcontainers) | `DevolucionDeRevisionIntegrationTest` (4, nueva):<br>• la devolución deja la transición y su fila en `devolucion_de_revision`;<br>• **dos devoluciones a la vez**, y **una devolución y una aprobación a la vez**, dejan una sola salida de EN_REVISION_VRA y la otra se rechaza (SC-005, D-83);<br>• **un ajuste en curso** (la pregunta de Generación con el bloqueo compartido, D-127) hace esperar a la devolución, que queda después; luego el ajuste ve EN_CONSOLIDACION.<br>`RepositorioProcesoIntegrationTest` (+1) y `ValidacionocsEsquemaIntegrationTest` (+1): la observación se guarda y se lee, y el esquema la exige | `:servicios:validacionocs:integrationTest` |
| SPA: tipos, ESLint y Prettier | En verde | `node:24-bookworm-slim` |
| SPA: Vitest | 802 de 802 (54 archivos).<br>`DialogoDeDevolucionDeRevision.test.tsx` (6, nueva): qué pasa, «Cancelar» enfocado, el largo con el error junto al campo, el envío recortado una vez, el 400 junto al campo y el 409 en el diálogo.<br>`EstadoDelFlujo.test.tsx` (+4): el botón con y sin la acción, la devolución que recarga, el aviso (`role="note"`) con quién y cuándo, y sin él.<br>`Consolidado.test.tsx` (+1): el aviso junto al estado, sin abrir la bitácora (SC-007) | `vitest run` |
| SPA: Playwright | 175 de 175, toda la suite. `consolidado.spec.ts` (+1): con el teclado, abrir el diálogo, el error de una observación corta, devolver y ver el aviso. axe-core sin fallas con el diálogo abierto, con el error y con el aviso (SC-008) | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| Shellcheck | Sin hallazgos en `probar_devolucion_revision.sh` | `koalaman/shellcheck:stable` |
| Gitleaks | Sin hallazgos en los 51 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

### Lo que encontraron las pruebas

- **`transicion.tipo` era `varchar(20)`** y `DEVOLUCION_DE_REVISION` tiene 22 caracteres. Las pruebas unitarias no lo veían; lo encontraron las de integración (`ERROR: value too long for type character varying(20)`). V11 amplía la columna a `varchar(30)`, como hizo V5. `data-model.md` y T004 quedaron al día.
- **`devolver` ya era un método del servicio** (devolver parciales), y un segundo `devolver` con tres parámetros hacía ambigua la llamada en los dobles de Mockito. El puerto nuevo se llama `devolverDesdeLaRevision`, igual que su `operationId`.

## El script de punta a punta (T025)

Todo corrió sobre un perfil construido desde la rama, en un proyecto de Compose aparte (`COMPOSE_PROJECT_NAME=mdd068prueba`) con volúmenes nuevos, que se bajó con `down -v` al terminar. Tu perfil local no estaba levantado y no se tocó; la demo (`/opt/mdd`) tampoco.

`deploy/probar_devolucion_revision.sh`:

```text
OK     0. La base no tiene estructura, distributivos ni procesos de aprobación
       0 paralelos sin propuesta; el panel: 0 duras y 92 blandas
OK     0. El consolidado enviado a revisión: EN_REVISION_VRA, y vicerrectorado.demo tiene DEVOLVER_CONSOLIDADO
OK     1. Sin observación o con 9 caracteres sin los espacios: 400, sin transición nueva
OK     2. consolidacion.demo, coordinacion.demo y rectorado.demo: 403, sin transición nueva
OK     3. Un ajuste del Vicerrector crea la versión N+1
       SC-001: la devolución tardó 61 ms por la API
OK     4. La devolución: EN_CONSOLIDACION con la observación, la versión N+1 y su ajuste
OK     5. La transición DEVOLUCION_DE_REVISION con la observación y la entrada DISTRIBUTIVO_DEVUELTO
OK     6. La notificación a consolidacion.demo, con la observación y el enlace al consolidado
OK     7. En EN_CONSOLIDACION: ajustar, aprobar y devolver otra vez responden 409
OK     8. El Responsable envía otra vez a revisión: sin el aviso, con la devolución en el historial
       (9. La limpieza, al salir, borra lo creado y comprueba que no queda nada.)
Devolver desde la revisión de punta a punta: todos los pasos pasan.
```

- **La limpieza.** Ningún `probar_*.sh` borra `validacionocs.transicion` con `session_replication_role = replica`: todos borran `proceso_aprobacion`, y el `on delete cascade` llega a `transicion` y de ahí a `devolucion_de_revision`. La corrida no dejó avisos de limpieza.
- **El workflow** `perfil-consolidado.yml` suma «Devolución desde la revisión» después de «Ajuste en la revisión».

### Los otros scripts

- **`probar_aprobacion.sh` y `probar_rechazo_en_firma.sh`** esperaban que el Vicerrector tuviera en la revisión exactamente `["APROBAR_CONTENIDO","AJUSTAR"]`, y fallaron en la primera corrida. Ahora es `["APROBAR_CONTENIDO","AJUSTAR","DEVOLVER_CONSOLIDADO"]`; corridos otra vez en el mismo perfil, pasan.
- **El perfil consolidado entero:** los 42 scripts del workflow, en su orden, en el perfil aislado, con el paso nuevo después de «Ajuste en la revisión». Salvo esos dos, todos pasaron a la primera, sin avisos de limpieza; con el arreglo, pasan los 42. `probar_equipo.sh` no se corrió: va después de bajar el perfil.

## Los casos límite

| Caso | Por qué queda cubierto |
|---|---|
| Dos devoluciones, o una devolución y una aprobación, a la vez | `DevolucionDeRevisionIntegrationTest`: sale una sola vez de EN_REVISION_VRA; la otra recibe `DevolucionFueraDeLaRevision` o `EtapaNoAdmiteAprobacion` (409) |
| Un ajuste en curso | `DevolucionDeRevisionIntegrationTest`: la devolución espera al ajuste que preguntó con el bloqueo compartido y queda después; el siguiente ajuste ve EN_CONSOLIDACION. Paso 7 del script: el ajuste responde 409 `GENERACION_FUERA_DE_LA_REVISION` |
| Los ajustes y la versión | Paso 4 del script: después de la devolución, la versión sigue siendo la N+1 y el ajuste sigue guardado. La SPA no cambia de versión |
| El rechazo en firma (D-106) | `ProcesoAprobacionTest`: con el rechazo pendiente, 409 `VALIDACIONOCS_REQUIERE_VERSION_NUEVA`; con la versión nueva, se devuelve. **Deducido** para la demo: no se recorrió en pantalla |
| Devolver parciales mientras está devuelto | `ProcesoAprobacionTest`: la observación sigue vigente hasta volver a EN_REVISION_VRA |
| La configuración sin devolución | `ProcesoAprobacionTest` y `FlujoContratoTest`: con `admite_devolucion: false` en EN_REVISION_VRA, o EN_CONSOLIDACION inactiva, 409 `VALIDACIONOCS_REVISION_SIN_DEVOLUCION` y sin la acción |
| El periodo cerrado | `FlujoDelDistributivoServicioTest` y `FlujoContratoTest`: 409 `VALIDACIONOCS_PERIODO_CERRADO`, sin leer el proceso |

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-002 a SC-005 | Cumplidos: pruebas automáticas y los pasos 1, 2, 4 y 5 del script |
| SC-006 | Cumplido en la base: una notificación a `consolidacion.demo` con la observación y el enlace (paso 6). La campana sin recargar es la de F16-H01; **deducido** para esta notificación |
| SC-007 | Cumplido: `Consolidado.test.tsx` y Playwright muestran el aviso en la tarjeta del flujo |
| SC-008 | Cumplido: axe-core sin fallas con el diálogo, el error y el aviso |
| SC-001 | La API devuelve en 61 ms. El minuto desde el consolidado lo mide el autor en la demo (quickstart) |
| D-129 | Escrita con la aprobación del autor. D-98 y D-108 dicen que D-129 los precisa |

## Lo que cambió respecto del plan

- **El historial en la SPA.** El contrato de la SPA nombraba un historial de transiciones en la tarjeta, que la SPA no tiene. FR-016 lo cumplen `transiciones` en la respuesta del flujo (con la observación) y la entrada `DISTRIBUTIVO_DEVUELTO` de la bitácora. No se agregó una vista nueva; `contracts/spa.md`, `plan.md`, `quickstart.md` y T019 quedaron al día.
- **El 409 del diálogo** queda en el diálogo, que sigue abierto, como al aprobar, y no en la tarjeta.
- **T006 sin el provisional.** Los casos de `destinoDe` y `MensajesDeTransicion` se escribieron de una vez, sin el `IllegalStateException` temporal.

## El equipo de demostración

Verificado el 2026-12-05 en solo lectura, después de fusionar el #309 (`b65bb0c3`). Todo el CI del #309 pasó, también `perfil-consolidado`, que corre `probar_devolucion_revision.sh` en GitHub.

| Comprobación | Resultado |
|---|---|
| El despliegue | `mdd-actualizar` desplegó `b65bb0c3` a las 16:14 UTC: «Sano en 61 s» en GitHub Deployments (`demostracion`). Los ocho contenedores, en `*-b65bb0c32372` y sanos |
| La migración | Validación OCS aplicó V11 («devolucion de revision») con éxito. `transicion.tipo` es `varchar(30)` y su check admite `DEVOLUCION_DE_REVISION`. `validacionocs.devolucion_de_revision` existe y está vacía; no hay transiciones de ese tipo |
| 2026-I en la demo | Está en EN_CONSOLIDACION. Por eso nadie tiene `DEVOLVER_CONSOLIDADO`, y una devolución con sesión respondería 409 `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION`. Se deduce de la base y de las pruebas (`FlujoContratoTest`, paso 7 del script); verlo en pantalla exige una sesión |
| La ruta pública | Por Caddy (`mdd.localhost`) y sin token, `POST /api/validacionocs/periodos/2026-I/devolucion-de-revision` responde 401 `SEGURIDAD_NO_AUTENTICADO`: llega al gateway, como las demás rutas de Validación OCS |
| La SPA | El paquete desplegado trae «Devolver a consolidación», «Devuelto desde la revisión por», «Escribe qué hay que corregir, de 10 a 500 caracteres.», la ruta `devolucion-de-revision` y la acción `DEVOLVER_CONSOLIDADO` |
| SC-001 y el quickstart | **Pendientes.** Exigen una sesión de la demo, cuyas claves están solo en el equipo, y llevar 2026-I a EN_REVISION_VRA: el avance de las unidades, la consolidación, el informe y el envío a revisión. Después, con `vicerrectorado.demo`, recorrer el quickstart midiendo el tiempo de la devolución desde el consolidado, y con `consolidacion.demo` ver el aviso y la notificación |
