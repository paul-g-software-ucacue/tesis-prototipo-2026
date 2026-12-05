# Evidencia: Ajustar el consolidado en la revisión del Vicerrectorado

F11-H01 (#264). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-05, sobre la rama `067-ajustar-consolidado`, antes del pull request. Lo que no se vio en pantalla está marcado como **deducido**.

## Pruebas y comprobaciones (T035)

| Comprobación | Resultado | Cómo |
|---|---|---|
| Backend completo | 4496 pruebas unitarias y de integración (4 omitidas), 0 fallas. Incluye la verificación de los módulos de Spring Modulith | `./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest` |
| Cobertura de líneas (60 %, D-32) | `jacocoTestCoverageVerification` en verde. Generación 85,6 %; Validación OCS 84,3 % | `jacocoTestReport` |
| Generación, dominio | `AjusteTest` (6), `MotivoDelAjusteTest` (4: de 10 a 500 caracteres sin contar los espacios de los extremos), `RevisionEnCursoTest` (4: qué versión es de la revisión en curso) y `VersionDistributivoTest` (+ el motivo `AJUSTE` y crear la versión del ajuste) | `:servicios:generacion:test` |
| Generación, aplicación | `AjustarDistributivoServicioTest` (16):<br>• el primer ajuste crea la versión y guarda en ella; el siguiente va a la vigente; uno de una revisión anterior, o sobre la versión de un rechazo en firma, crea otra;<br>• las mismas horas no crean, no guardan ni registran (D-94);<br>• horas no válidas, horas que no caben, una actividad fuera del catálogo o un docente inactivo no crean versión;<br>• quitar en el ajuste deja lo anterior en la bitácora;<br>• fuera de la revisión, otro rol, la versión congelada, el periodo cerrado y un motivo corto se rechazan sin cambiar nada.<br>`ProponerDocenteServicioTest` (+5 `enAjuste_*`): sin horas, el tope de clase, RN-19 dura, RN-19 blanda sin y con el texto.<br>`JustificarInconsistenciaServicioTest` (+1): una dura no se justifica en el ajuste.<br>`ModoDelAjusteTest` (3) y `ConsultarConsolidadoServicioTest` (+ el motivo de la versión) | `:servicios:generacion:test` |
| Generación, contrato y permisos | `AjustesContratoTest` (17): las operaciones de propuesta, retiro, actividad de carrera y de unidad, justificación y la lista de ajustes; 400 `GENERACION_MOTIVO_INVALIDO`, 403 y 409.<br>`ConsolidadoContratoTest` (`motivoDeVersion`), `PermisosGeneracionTest` y `ErroresGeneracionTest` (`GENERACION_FUERA_DE_LA_REVISION`, `GENERACION_MOTIVO_INVALIDO`) | `:servicios:generacion:test` |
| Generación, base (Testcontainers) | `AjusteIntegrationTest` (5):<br>• crear la versión del ajuste deja la anterior EDITABLE y como estaba, y la vigente es la N+1 (FR-005);<br>• dos ajustes se leen del más reciente sin copiarse;<br>• un ajuste guardado no se cambia ni se borra (V13);<br>• el esquema rechaza un motivo sin recortar y una propuesta sin carrera;<br>• **dos ajustes a la vez crean una sola versión nueva con los dos** (D-83).<br>`GeneracionEsquemaIntegrationTest` y `RepositorioConsolidacionIntegrationTest` con la tabla y el motivo nuevos | `:servicios:generacion:integrationTest` |
| Validación OCS | `ProcesoAprobacionTest` y `FlujoDelDistributivoServicioTest`: `AJUSTAR` es una acción del rol de EN_REVISION_VRA y de ninguna otra etapa. `EtapaDelConsolidadoServicioTest`, `EtapaParaGeneracionTest` (3) y `EtapaDelConsolidadoIntegrationTest`: el permiso de ajuste que consulta Generación. `FlujoContratoTest`: las acciones del flujo | `:servicios:validacionocs:test`, `integrationTest` |
| SPA: tipos, ESLint y Prettier | En verde | `node:24-bookworm-slim` |
| SPA: Vitest | 791 de 791 (53 archivos).<br>`CampoDeMotivo.test.tsx` (4, nueva).<br>`Oferta.test.tsx` (+6): el aviso del modo, «Ajustar docente» en todas las carreras, el motivo exigido, el anuncio con la versión, el retiro con motivo y la advertencia de RN-19 sin ajuste.<br>`Actividades.test.tsx` (+3): «Planificación de las unidades» de solo lectura fuera del ajuste y con acciones dentro.<br>`Consolidado.test.tsx` (+3): «Versión N · ajuste del Vicerrector», los enlaces y la tabla de ajustes.<br>`Inconsistencias.test.tsx` (+2) y `DialogoDeAprobacion.test.tsx` (+1: el enlace al panel) | `vitest run` |
| SPA: Playwright | 174 de 174, toda la suite.<br>`oferta.spec.ts`, `actividades.spec.ts`, `consolidado.spec.ts` e `inconsistencias.spec.ts` (+1 cada uno): el Vicerrector ajusta con motivo, ve la versión, la tabla de ajustes, el 409 al aprobar con el enlace, y justifica como un ajuste. axe-core en los cuatro, y el foco vuelve al botón | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| Shellcheck | Sin hallazgos en `probar_ajuste_revision.sh` ni nuevos en los 19 scripts tocados; quedan los tres avisos `SC2015` (info) que ya tenía `probar_documento_firmable.sh` | `koalaman/shellcheck:stable` |
| Gitleaks | Sin hallazgos en los 122 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

## El script de punta a punta (T034)

Todo corrió sobre un perfil construido desde la rama, en un proyecto de Compose aparte (`COMPOSE_PROJECT_NAME=mdd067prueba`) con volúmenes nuevos, que se bajó con `down -v` al terminar. Tu perfil local no estaba levantado y no se tocó; la demo (`/opt/mdd`) tampoco.

`deploy/probar_ajuste_revision.sh`, en la corrida completa del perfil:

```text
OK     0. La base no tiene estructura, distributivos ni procesos de aprobación
       0 paralelos sin propuesta; el panel: 0 duras y 92 blandas
OK     0. El consolidado enviado a revisión: EN_REVISION_VRA, y vicerrectorado.demo tiene AJUSTAR
       SC-001: el primer ajuste tardó 94 ms por la API
       SC-006: el panel tardó 49 ms
       SC-006: la carga horaria tardó 48 ms; clase de 13.00 h a 16.00 h
OK     1. El primer ajuste crea la versión N+1, la N queda EDITABLE, y el panel y los totales usan la N+1
OK     2. El segundo ajuste, una actividad, queda en la misma versión
OK     3. Un motivo de 9 caracteres o de espacios: 400, sin guardar nada
OK     4. Las horas que no caben: 409; RN-19 blanda advierte sin guardar y con el texto guarda
OK     5. Una actividad de la unidad G-INV se ajusta con su proyecto y queda con su unidad
OK     6. Los demás usuarios: 403 con el mismo cuerpo; el coordinador, el 409 de siempre
OK     7. El consolidado: la N+1 con su motivo, los cuatro ajustes del más reciente, sin desactualizar
OK     8. Aprobar con una dura: 409 VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS, y no se congela
OK     9. Corregido, aprobar congela la N+1 con su hash, y el documento firmable es de esa versión
OK     10. Congelada, un ajuste: 409 GENERACION_VERSION_CONGELADA; en EN_CONSOLIDACION, fuera de la revisión
       (11. La limpieza, al salir, borra también los ajustes y comprueba que no queda nada.)
Ajustar el consolidado de punta a punta: todos los pasos pasan.
```

- **El paso 1 comprueba también la bitácora:** una entrada `DISTRIBUTIVO_AJUSTADO` con el motivo, el docente anterior, el nuevo y `versionCreada`.
- **El paso 10** junta dos comprobaciones: la de la versión congelada y la de EN_CONSOLIDACION, que el script hace antes del envío a revisión (entre la consolidación y el envío) y reporta aquí.
- **El paso 9 designa al Responsable de consolidación** antes de aprobar. Sin él, el documento firmable sale con la versión N+1 pero queda `FALLIDA` («Falta el nombre del Responsable de consolidación.»), como en `probar_rechazo_en_firma.sh`. El contrato no lo decía; `contracts/demostracion.md` quedó al día.
- **Las primeras corridas fallaron por el script, no por la aplicación:**
  - `verificar` declara `local numero`, que tapaba la versión N del script: los pasos comparaban con el número del paso. La variable se llama ahora `enviada`.
  - El paso 6 usaba `coordinador.demo`, que no existe; el usuario es `docente.coordinador.demo`.
  - La limpieza borraba `planificacion_unidad` antes que sus actividades (`actividad_de_planificacion`).

### Los otros scripts

- **`probar_aprobacion.sh` y `probar_rechazo_en_firma.sh`** esperaban que el Vicerrector tuviera en la revisión exactamente `["APROBAR_CONTENIDO"]`. Ahora es `["APROBAR_CONTENIDO","AJUSTAR"]`.
- **La limpieza de los 19 scripts que borran versiones del distributivo.** El rol del proceso no puede cambiar `generacion.ajuste` (V13), así que tampoco pasa la verificación de la clave foránea al borrar una versión, aunque la versión no tenga ajustes. Se reprodujo aparte en un Postgres 17: «permission denied for table ajuste». Esto dejaba datos y hacía fallar en el paso 0 a todos los scripts siguientes.
  - Ahora la versión se borra con `session_replication_role = replica`, como ya se hacía con las tablas de Firma de solo inserción.
  - Sin los disparadores tampoco corre el `on delete cascade`. Por eso, antes de la versión se borran `carga_congelada`, `contenido_congelado`, `informe_sustentado`, `consolidacion` y `justificacion_inconsistencia`. Después de la corrida, esas tablas, `ajuste`, `planificacion_unidad` y `version_distributivo` quedaron en 0 filas.
  - La aplicación nunca borra versiones; el cambio es solo de los scripts.
- **El perfil consolidado entero:** los 41 scripts del workflow, en su orden, en un perfil nuevo, con el paso nuevo después de «Rechazo en firma». Pasan todos, sin avisos de limpieza. `probar_equipo.sh` no se corrió: va después de bajar el perfil.

## Los casos límite

| Caso | Por qué queda cubierto |
|---|---|
| Dos ajustes al mismo tiempo sobre la misma versión | `AjusteIntegrationTest`: dos ajustes a la vez crean una sola versión nueva con los dos (el bloqueo del distributivo, D-83) |
| Un ajuste en un periodo cerrado | `AjustarDistributivoServicioTest`: `PeriodoCerrado` antes que cualquier otra comprobación, sin cambiar nada |
| El rechazo en firma (D-106) | `AjustarDistributivoServicioTest`: sobre una vigente de rechazo, el primer ajuste crea otra versión; uno de una revisión anterior también (`RevisionEnCursoTest`). En la base, `probar_rechazo_en_firma.sh` sigue pasando. **Deducido** para la demo: no se recorrió un rechazo seguido de un ajuste en pantalla |
| El informe sustentado y el consolidado | La versión del ajuste se crea con `crearVersionNueva`, la misma del rechazo en firma (D-106), que los copia; lo prueba `VersionNuevaIntegrationTest`, que ya existía. En el script, el consolidado de la N+1 no queda desactualizado (paso 7) y se aprueba (paso 9) |
| Un docente inactivo o un proyecto que dejó de ser asignable | `AjustarDistributivoServicioTest` (docente inactivo); el proyecto pasa por la misma validación que una carrera (`ProponerDocenteServicio` y las actividades, sin cambio) |
| Una actividad de la planificación de la unidad (D-125) | Paso 5 del script: queda con `unidad = G-INV` y sin carrera; `actividades.spec.ts` |
| Un ajuste que devuelve una asignación a como estaba | Paso 9 del script: el docente vuelve al paralelo como un ajuste más, con su motivo |
| Las versiones anteriores | Paso 1 del script: la N sigue EDITABLE con el docente anterior; la vigente es la N+1 |
| Las notificaciones | No hay aviso al Coordinador (fuera de alcance); lo ve en el consolidado y en la bitácora (paso 1) |

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-002 a SC-006 | Cumplidos: pruebas automáticas y los pasos 1 a 10 del script. SC-006: el panel en 49 ms y la carga horaria en 48 ms |
| SC-007 | Cumplido: axe-core sin fallas en la oferta con el diálogo del motivo, en actividades con la sección de unidades, en el consolidado con la tabla de ajustes y en el panel con la justificación como ajuste |
| SC-001 | La API guarda el primer ajuste en 94 ms. Los 2 minutos desde el consolidado los mide el autor en la demo (quickstart §1) |
| D-127 y el glosario (T001, T002) | Escritos con la aprobación del autor. D-99 y D-100 dicen que D-127 los precisa |

## El equipo de demostración

Verificado el 2026-12-05 en solo lectura, después de fusionar el #306 (`c92f751b`). Todo el CI del #306 pasó, también `perfil-consolidado`, que corre `probar_ajuste_revision.sh` en GitHub. Antes se fusionó el #307 (D-128), que destrabó «5 · imágenes» para todos los PR.

| Comprobación | Resultado |
|---|---|
| El despliegue | `mdd-actualizar` desplegó `c92f751b` a las 13:00 UTC: «Sano en 61 s» en GitHub Deployments (`demostracion`). Los ocho contenedores, en `*-c92f751bc717` y sanos |
| La migración | Generación aplicó V13 («ajuste del vicerrector») con éxito. `generacion.ajuste` existe y está vacía |
| 2026-I en la demo | Está en EN_CONSOLIDACION, con la versión 1 EDITABLE. Por eso nadie tiene `AJUSTAR`: el modo de ajuste no aparece y una operación `/ajustes` con sesión respondería 409 `GENERACION_FUERA_DE_LA_REVISION`. Se deduce de la base y de las pruebas (`AjustarDistributivoServicioTest`, paso 10 del script); verlo en pantalla exige una sesión |
| Las rutas públicas | Por Caddy y sin token, las cinco formas de `/ajustes` (la lista, la propuesta, su retiro, la actividad de la unidad y la justificación) responden 401 `SEGURIDAD_NO_AUTENTICADO`: llegan al gateway, como las demás rutas de Generación |
| La SPA | El paquete desplegado trae «Estás ajustando el distributivo en la revisión», «Motivo del ajuste», «Ajuste guardado en la versión», «Ajustes de la revisión», «Ajustar el distributivo», «ajuste del Vicerrector» y «Planificación de las unidades» |
| SC-001 y el quickstart | **Pendientes.** Exigen una sesión de la demo, cuyas claves están solo en el equipo, y llevar 2026-I a EN_REVISION_VRA: el avance de las unidades, la consolidación, el informe y el envío a revisión, o hacerlo en otro periodo. Después, con `vicerrectorado.demo`, recorrer el quickstart midiendo el tiempo del primer ajuste desde el consolidado |
