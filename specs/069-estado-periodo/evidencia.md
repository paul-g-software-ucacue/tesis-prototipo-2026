# Evidencia: Ver el estado del periodo

F02-H03 (#34, D-17, D-130). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-05, sobre la rama `069-estado-periodo`, antes del pull request. Lo que no se vio en pantalla está marcado como **deducido**.

## Pruebas y comprobaciones (T045 a T048)

| Comprobación | Resultado | Cómo |
|---|---|---|
| Backend completo | 4604 pruebas unitarias y de integración (4 omitidas), 0 fallas | `./gradlew --no-parallel spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest --rerun-tasks` |
| Cobertura de líneas (60 %, D-32) | `jacocoTestCoverageVerification` en verde. Dashboard 96,4 % | `jacocoTestReport` |
| Dominio del Dashboard | 14 pruebas (nuevas):<br>• los parciales se ordenan por el nombre de la carrera;<br>• el plazo falta solo en PUBLICADO;<br>• la cadena va solo con el documento GENERADO y sin anular;<br>• `pendientes` cuenta los pasos en turno y los pendientes;<br>• una sección está sin cargar o tiene datos, nunca las dos;<br>• sin distributivo, no hay más secciones | `:servicios:dashboard:test` |
| Aplicación | `ConsultarEstadoDelPeriodoServicioTest` (8, nueva):<br>• las dos tandas en paralelo: un doble lento no suma su espera a la de los demás;<br>• el flujo en 404 da `creado: false` sin preguntar a Firma ni a Generación;<br>• si falla el flujo, la sección FLUJO queda sin cargar y Firma y Generación se consultan igual;<br>• si fallan Firma o Generación, solo su sección;<br>• si fallan los nombres, el código de la carrera hace de nombre, sin sección sin cargar;<br>• Generación sin distributivo y el flujo con él: la sección vacía, sin marcar | `:servicios:dashboard:test` |
| Adaptadores | `ClientesDelDashboardTest` (13, nueva): cada cliente lee su ruta interna con el token de proceso. Las fallas del otro proceso (error, sin respuesta, cuerpo inválido) se traducen en `FuenteNoDisponible`. El documento en 404 queda sin cargar, y las inconsistencias en 404 o 409 también | `:servicios:dashboard:test` |
| Contrato y permisos | `EstadoDelPeriodoContratoTest` (15, nueva), con tokens que lee de la matriz D-16 (`V2__matriz_d16.sql`):<br>• 200 para los seis roles con «Distributivo: lectura» sobre todo;<br>• 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` para el Coordinador de carrera (permiso solo sobre lo propio), el Gestor de unidad, el Operador de datos y el Docente;<br>• 400 con un periodo inválido;<br>• 401 sin token.<br>`AlcanceDeCarreraTest` (+3): `sobreTodo` exige el permiso y no el alcance propio | `:servicios:dashboard:test`, `:plataforma:errores-nucleo:test` |
| Rutas internas | +12 pruebas entre `InternoValidacionocsContratoTest`, `InternoGeneracionContratoTest` e `InternoFirmaContratoTest`:<br>• el flujo, el documento y las inconsistencias abiertas, solo con el token de proceso;<br>• lo mínimo para la vista: sin acciones, transiciones, observaciones ni el motivo de la reforma;<br>• el estado de cada parcial: enviado, devuelto o en elaboración;<br>• los 404 y el 409 de cada dueño | `test` de cada servicio |
| SPA: tipos, ESLint y Prettier | En verde | `node:24-bookworm-slim` |
| SPA: Vitest | 833 de 833 (55 archivos).<br>`EstadoDelPeriodo.test.tsx` (22, nueva):<br>• el periodo por omisión, `?periodo=` y sin periodos;<br>• la hora de la consulta y «Actualizar» con su anuncio;<br>• sin distributivo, la etapa con el plazo en texto, los parciales por estado, publicado y en reforma, y el periodo Cerrado;<br>• el escenario del issue («Faltan 2 firmas»), el rechazo en firma y la vuelta a firma con el documento nuevo;<br>• las inconsistencias, con el enlace al panel solo para quien lo lee;<br>• cada sección sin cargar;<br>• sin acciones.<br>`permisos.test.ts` y `Marco.test.tsx` (+4): `sobreTodo` y la entrada del menú solo para quien lee todo | `vitest run` |
| SPA: Playwright | 177 de 177, toda la suite. `estado-del-periodo.spec.ts` (2, nueva): el Vicerrector recorre la vista con el teclado, con axe-core sin fallas (SC-006); el Coordinador no tiene la entrada y, por la ruta, ve el aviso de permiso | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| Shellcheck | Sin hallazgos en `probar_estado_periodo.sh` | `koalaman/shellcheck:stable` |
| Gitleaks | Sin hallazgos en los 77 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

### Lo que encontraron las pruebas

- **El código del 403.** El plan esperaba `COMUN_ACCESO_NO_AUTORIZADO`. El permiso sobre todo se comprueba con `AccessDeniedException`, como en los demás servicios, y el `ControladorDeErrores` común lo responde como `SEGURIDAD_ACCESO_NO_AUTORIZADO`. `contracts/demostracion.md` y `tasks.md` quedaron al día.
- **`SesionContratoTest`** usaba `@WebMvcTest` sin controlador y empezó a cargar también el nuevo, sin sus dependencias. Ahora se limita a `SesionControlador`.
- **El script comparaba JSON como patrón.** En `[[ … == $(jq …) ]]`, el lado derecho sin comillas es un patrón glob, y los corchetes del JSON se leen como clases de caracteres. Los pasos 4 y 5 fallaban con los datos iguales. Una corrida de depuración mostró la vista, el panel, el flujo y el documento con los mismos valores. Con el lado derecho entre comillas, pasan. Shellcheck no lo marca.
- **Una prueba intermitente ajena a la rama.** `ClienteDeEventosLocalTest` (`plataforma:eventos`, sin cambios) falló en dos corridas paralelas por un `HttpTimeoutException` al pedir el token, con plazo de 2 s, mientras la máquina tenía carga alta (la demo levantada y Testcontainers). Sola, pasó tres veces seguidas. La corrida completa en serie pasó entera.

## El script de punta a punta (T046 y T049)

Todo corrió sobre un perfil construido desde la rama, en un proyecto de Compose aparte (`COMPOSE_PROJECT_NAME=mdd069prueba`) con volúmenes nuevos. Al terminar se bajó con `down -v` y no quedó ningún volumen. Tu perfil local no estaba levantado y no se tocó; la demo (`/opt/mdd`) tampoco.

`deploy/probar_estado_periodo.sh`:

```text
OK     0. La base no tiene estructura, distributivos ni procesos de aprobación
OK     1. 2026-II, sin distributivo: 200 con creado en false y sin secciones
       0 paralelos sin propuesta; el panel: 0 duras y 92 blandas
       generado unos 2 s después de aprobar
OK     2. 2026-I en CONGELADO_EN_FIRMA y docente.demo firma F1; F2, de vicerrectorado.demo, en turno
OK     3. La vista de vicerrectorado.demo: CONGELADO_EN_FIRMA, F1 firmada, F2 en turno, F3 pendiente y faltan 2
OK     4. La etapa, la versión, los pasos y las inconsistencias abiertas, iguales al flujo, el documento y el panel
OK     5. rectorado.demo ve los mismos totales
OK     6. coordinacion.demo, que lee solo su carrera: 403
OK     7. Sin token: 401
OK     8. Las consultas no dejan entradas en la bitácora
El estado del periodo de punta a punta: todos los pasos pasan.
```

- **Lo que vio la depuración.** Con el issue en CONGELADO_EN_FIRMA, versión 1, la vista mostró la cadena «Elaborado por» FIRMADO, «Revisado por» EN_TURNO y «Aprobado por» PENDIENTE, con 2 pendientes. Las inconsistencias: versión 1, 0 duras y 0 blandas. El panel, el flujo y el documento firmable dieron lo mismo, y el Rector, los mismos totales.
- **Las inconsistencias en cero.** Para llegar a firma, el script justifica las 92 blandas, así que las abiertas son 0 en la vista y en el panel. Que la cuenta coincida con números distintos de cero lo cubren `ClientesDelDashboardTest` y `InternoGeneracionContratoTest`, que leen la cuenta del panel.
- **La bitácora (FR-010).** Antes de la vista, el script espera a que la bitácora deje de cambiar: la firma de F1 llega por eventos. Después de las consultas de los pasos 3 a 7, la cuenta es la misma y no hay entradas del servicio `dashboard`.
- **El workflow:** `perfil-consolidado.yml` suma «Estado del periodo» después de «Devolución desde la revisión».

### Un proceso detenido (SC-005)

En el mismo perfil, con `distributivo` detenido (Validación OCS, Firma y Generación), `GET /api/dashboard/periodos/2026-I/estado` como Vicerrector respondió 200 en 10,0 s. Traía `creado: true` y `seccionesSinCargar: ["FLUJO","FIRMAS","INCONSISTENCIAS"]`. Son los 10 s del peor caso del plan: dos tandas de 5 s. El proceso `salida` dejó un aviso por sección («flujo sin cargar: Aprobación no respondió…»). Con `distributivo` levantado otra vez, la vista volvió a responder `creado: false` y sin secciones sin cargar.

### Los otros scripts

**El perfil consolidado entero:** los 43 scripts del workflow pasaron a la primera, en su orden, con el paso nuevo después de «Devolución desde la revisión», y sin avisos de limpieza. Quedaron fuera la medición de R-19 y `probar_equipo.sh`, que va después de bajar el perfil.

## Los casos límite

| Caso | Por qué queda cubierto |
|---|---|
| Un proceso que no responde | `ConsultarEstadoDelPeriodoServicioTest`: solo la sección del que falla queda sin cargar. `EstadoDelPeriodo.test.tsx`: el aviso «No se pudo cargar esta sección. Intenta actualizar.», sin ceros. En vivo, con `distributivo` detenido (arriba) |
| El periodo cerrado | `EstadoDelPeriodo.test.tsx`: se abre igual, con el estado académico «Cerrado» |
| Una reforma en curso (D-113) | `EstadoDelPeriodo.test.tsx` y `InternoValidacionocsContratoTest`: la etapa y la versión de la reforma, y cuál sigue publicada |
| La versión nueva tras un rechazo en firma (D-106) | Dominio y `EstadoDelPeriodo.test.tsx`: con las firmas anuladas, la cadena va vacía y dice quién rechazó, en qué paso y cuándo. De vuelta en firma, la cadena es la del documento nuevo, sin el rechazo |
| El firmante sin certificado (H-06) | El paso en turno, sin fecha, cuenta como pendiente: el paso 3 del script y el escenario del issue en Vitest |
| Sin firmantes configurados | `EstadoDelPeriodo.test.tsx`: con el documento generado y la cadena vacía, lo dice |
| Datos que cambian mientras se mira | La hora de la consulta y «Actualizar», que vuelve a pedir la vista y lo anuncia (`aria-live`) |
| Sin periodos | `EstadoDelPeriodo.test.tsx`: lo dice y no muestra el selector |

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-002 y SC-003 | Cumplidos: los pasos 3 a 5 del script y las pruebas de los adaptadores y de las rutas internas |
| SC-004 | Cumplido: `EstadoDelPeriodoContratoTest`, con los diez roles de la matriz D-16 (seis con 200 y cuatro con 403); `Marco.test.tsx` y Playwright (el Coordinador sin la entrada) |
| SC-005 | Cumplido: las pruebas y la corrida con `distributivo` detenido |
| SC-006 | Cumplido: axe-core sin fallas en la vista |
| SC-001 | La API responde en una fracción de segundo. Los 30 s desde que se abre la vista los mide el autor en la demo (quickstart) |
| D-130 | Escrita con la aprobación del autor |

## El equipo de demostración

Verificado el 2026-12-05 en solo lectura, después de fusionar el #311 (`36a8388d`). Todo el CI del #311 pasó, también `perfil-consolidado`, que corre `probar_estado_periodo.sh` en GitHub. `test-integracion` falló la primera vez al bajar Spotless, porque Maven Central respondió 429 (demasiadas solicitudes), y pasó al repetirlo.

| Comprobación | Resultado |
|---|---|
| El despliegue | `mdd-actualizar` desplegó `36a8388d` a las 20:51 UTC: «Sano en 57 s» en GitHub Deployments (`demostracion`). Los ocho contenedores, en `*-36a8388d2e6c` y sanos |
| La ruta pública | Por Caddy (`mdd.localhost`) y sin token, `GET /api/dashboard/periodos/2026-I/estado` responde 401 `SEGURIDAD_NO_AUTENTICADO`: llega al gateway, como las demás rutas del Dashboard |
| Las rutas internas | Por Caddy y sin token, `/interno/validacionocs/periodos/2026-I/flujo` responde 401: el gateway no la deja pasar |
| La SPA | El paquete desplegado trae «Estado del periodo», la ruta `estado-del-periodo`, la consulta a `/api/dashboard/periodos/`, «Consultado a las», «Estado actualizado» y «No se pudo cargar esta sección. Intenta actualizar.» |
| 2026-I en la demo | Está en EN_CONSOLIDACION y no tiene documento firmable. Con una sesión, la vista mostraría esa etapa, los parciales enviados y «todavía no hay documento para firmar». Esto se **deduce** de la base y de las pruebas; verlo exige una sesión |
| La bitácora | No hay entradas del servicio `dashboard` |
| SC-001 y el quickstart | **Pendientes.** Exigen una sesión de la demo, cuyas claves están solo en el equipo. Con `vicerrectorado.demo`, abrir «Estado del periodo» y medir que la etapa, las firmas que faltan y las inconsistencias abiertas se leen en menos de 30 s. Con `coordinacion.demo`, ver que no tiene la entrada |
