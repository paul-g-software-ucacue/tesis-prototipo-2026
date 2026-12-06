# Evidencia: Tablero · Carga docente

RF-49 (D-131, D-134). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-06, sobre la rama `071-carga-docente`, antes del pull request. Lo que no se vio en pantalla está marcado como **deducido**.

## Pruebas y comprobaciones

| Comprobación | Resultado | Cómo |
|---|---|---|
| Backend completo | 4735 pruebas unitarias y de integración (4 omitidas, las de siempre), 0 fallas. `BUILD SUCCESSFUL` en 16 min | `./gradlew --no-parallel spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest` |
| Cobertura de líneas (60 %, D-32) | `jacocoTestCoverageVerification` en verde. Dashboard 96,8 %, Generación 85,8 % | `jacocoTestReport` |
| Dominio de Generación | `CargaDocenteDelPeriodoTest` (5, nueva): la clase va a la carrera de cada asignatura; un paralelo retirado no cuenta; las no lectivas, de carrera y de unidad, van a la carrera base; un docente que ya no está activo cuenta sin contrato; uno activo sin asignaciones tiene «faltan» igual a su límite; el límite es el tope de RN-02 si es menor que el contrato; y, para cada docente, sus horas, faltan y sobran son las de `CargaHoraria.calcular` (RF-27, D-75) | `:servicios:generacion:test` |
| Docentes y su lectura | `InternoDocentesContratoTest`: `carreraBase` en `/interno/docentes/activos`. `DatosDesdeProcesoDatosTest` (+1): un activo sin carrera base es una falla | `test` de cada servicio |
| Ruta interna | `InternoGeneracionContratoTest` (+4): la carga sin identificación; sin distributivo, `creado: false`; 404 y 409; un token de usuario recibe 403 | `:servicios:generacion:test` |
| Dashboard | `CargaDocenteDelTableroTest` (3) y `ConsultarCargaDocenteServicioTest` (3), nuevas: la carga o su aviso, nunca las dos; Generación que falla deja `CARGA` sin cargar. `ClientesDelTableroTest` (+3): el contrato va entero o no va; un esquema incompleto, un 404 o un 500 son `FuenteNoDisponible` | `:servicios:dashboard:test` |
| Contrato y permisos | `CargaDocenteContratoTest` (14, nueva), con los tokens de la matriz D-16: 200 para los seis roles con «Distributivo: lectura» sobre todo; 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` para el Coordinador de carrera y los demás; 400 con un periodo inválido; 401 sin token; sin `identificacion` en la respuesta | `:servicios:dashboard:test` |
| SPA: tipos, ESLint y Prettier | En verde | `node:24-bookworm-slim` |
| SPA: Vitest | 894 de 894.<br>`carga.test.ts` (7, nueva): las horas con coma decimal y hasta dos decimales; sin filtros, la suma de las barras es la de las horas asignadas (SC-002), con «Sin carrera» al final; con una carrera, los docentes con clase en ella o con ella de base, y solo sus horas; el orden de «Fuera de la política»; los indicadores; sin carga asignada.<br>`Tablero.test.tsx` (+8): la pestaña entre las otras dos y en la dirección; los indicadores; las dos tablas; la lista y su orden; la carrera que cambia todo sin consultar (SC-003); sin carga asignada; la carga sin cargar y «Actualizar» | `vitest run` |
| SPA: Playwright | 181 de 181, toda la suite. `tablero.spec.ts` (+1): el Vicerrector abre «Carga docente», filtra por carrera y abre la tabla, con axe-core sin fallas antes y después de filtrar (SC-004) | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| Dependencias nuevas (D-81) | Ninguna | |
| Shellcheck | Sin hallazgos en `probar_estado_periodo.sh` | `koalaman/shellcheck:stable` |
| Gitleaks | Sin hallazgos en los 67 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

### Lo que encontraron las pruebas

- **Los argumentos del paralelo de prueba.** En `CargaDocenteDelPeriodoTest`, el paralelo retirado se armaba con los dos booleanos al revés (`troncoComun` en lugar de `retirada`), y el caso pasaba por la razón equivocada. Se corrigió antes de escribir el dominio.
- **Tres pruebas de otras pantallas, por tiempo.** Con el gradle corriendo a la vez, Vitest agotó el tiempo en tres pruebas que no son del tablero. Con el equipo libre pasaron las 894.
- **Un selector ambiguo en Playwright.** «Carrera» también es parte del nombre de «Horas por carrera». La prueba busca la etiqueta exacta.

## El script de punta a punta (T023)

Todo corrió sobre un perfil construido desde la rama, en un proyecto de Compose aparte (`COMPOSE_PROJECT_NAME=mdd071prueba`), con volúmenes nuevos. Al terminar se bajó con `down -v` y no quedó ningún volumen.

`deploy/probar_estado_periodo.sh`, pasos 0 a 22:

```text
OK     0. La base no tiene estructura, distributivos ni procesos de aprobación
OK     1. 2026-II, sin distributivo: 200 con creado en false y sin secciones
OK     2. 2026-I en CONGELADO_EN_FIRMA y docente.demo firma F1; F2, de vicerrectorado.demo, en turno
OK     3. La vista de vicerrectorado.demo: CONGELADO_EN_FIRMA, F1 firmada, F2 en turno, F3 pendiente y faltan 2
OK     4. La etapa, la versión, los pasos y las inconsistencias abiertas, iguales al flujo, el documento y el panel
OK     5. rectorado.demo ve los mismos totales
OK     6. coordinacion.demo, que lee solo su carrera: 403
OK     7. Sin token: 401
OK     8. Las consultas no dejan entradas en la bitácora
OK     9. El recorrido de 2026-II, sin distributivo: 200 con creado en false
OK     10. El recorrido de 2026-I: los cinco tramos en orden, solo el último sin salida
OK     11. Los eventos, iguales a las transiciones del flujo, con el rol y el nombre de quien actuó
OK     12. Las firmas de la versión 1: F1 firmada, F2 en turno, F3 pendiente
OK     13. El recorrido: coordinacion.demo, 403, y sin token, 401
OK     14. El recorrido no deja entradas en la bitácora
OK     15. El avance de 2026-II, sin distributivo: 200 con creado en false
OK     16. El avance de 2026-I: los parciales, iguales a los del flujo
OK     17. Las inconsistencias por carrera suman las del panel; coordinacion.demo, 403, y sin token, 401
OK     18. El avance tampoco deja entradas en la bitácora
OK     19. La carga de 2026-II, sin distributivo: 200 con creado en false
OK     20. La carga de 2026-I: un docente con las mismas horas, faltan y sobran que sus totales
OK     21. La carga por carrera suma las horas asignadas; coordinacion.demo, 403, y sin token, 401
OK     22. La carga tampoco deja entradas en la bitácora
El estado del periodo de punta a punta: todos los pasos pasan.
```

**El perfil consolidado entero:** los 44 scripts del workflow pasaron a la primera, en su orden, en 27 min, con `probar_equipo.sh` al final.

### Un incidente con el equipo de demostración

Para liberar los puertos se bajó, sin `-v`, un proyecto de Compose llamado `mdd` que se creyó el perfil local del autor. Era la demo de `/opt/mdd`, que corre en el mismo equipo con ese nombre. Al terminar, un `up` desde el repositorio levantó las imágenes de la rama sobre los volúmenes de la demo. Sus procesos no pudieron conectarse a la base (la clave de la demo es otra), así que no corrió ninguna migración. Se quitaron esos contenedores y el autor volvió a desplegar la misma versión con `actualizar.sh --forzar`.

Verificado después, en solo lectura: los ocho contenedores en `69210fbe81dd` y sanos; los cuatro volúmenes, los mismos; 2026-I en EN_CONSOLIDACION con sus 11 transiciones; ninguna entrada nueva en la bitácora. La demo estuvo abajo unos 40 minutos y no perdió datos. Desde entonces, antes de bajar un proyecto se revisa de dónde vienen sus contenedores.

## Lo que cambió respecto del plan

- **Los indicadores con filtros.** «Horas asignadas» suma la carga total de cada docente visible frente a sus límites, como la lista, y no solo las horas en las carreras elegidas. Sin filtros, es la suma de las barras por carrera (SC-002). Está anotado en `data-model.md`.
- **Las rutas.** La de Generación es `/interno/generacion/periodos/{periodo}/carga-docente`, servida por `ConsultarCargaHorariaServicio`, que ya tenía las mismas dependencias.

## Las horas

| | Estimado | Real |
|---|---|---|
| Historia 3: «Carga docente» (D-134) | 12 h | unas 10 h, según el autor |

Vuelven 2 h a la holgura del principio X. «Comparación entre periodos» (8 h) sigue condicionada a esa holgura y al visto bueno del autor (D-131).

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-001: las cifras de cada docente, iguales a sus totales | Cumplido: `CargaDocenteDelPeriodoTest` contra `CargaHoraria.calcular`, y el paso 20 contra `…/carga-horaria` |
| SC-002: sin filtros, las barras suman las horas asignadas | Cumplido: `carga.test.ts` y el paso 21 |
| SC-003: los filtros no consultan | Cumplido: `Tablero.test.tsx` cuenta las consultas |
| SC-004: axe-core sin fallas | Cumplido: Playwright, antes y después de filtrar |
| SC-005: 403 y 401 | Cumplido: `CargaDocenteContratoTest` y el paso 21 |
| Sin escrituras ni bitácora (FR-007) | Cumplido: paso 22 |
| Sin números de identificación (FR-008) | Cumplido: los contratos lo verifican, y el paso 20 también |

## El equipo de demostración

Verificado el 2026-12-06 en solo lectura, después de fusionar el #316 (`dce89bfc`, a las 12:44 UTC). Los 12 checks del CI del #316 pasaron, también `perfil-consolidado`, que corre en GitHub `probar_estado_periodo.sh` con los pasos 0 a 22. El `cd` de `main` también pasó.

| Comprobación | Resultado |
|---|---|
| El despliegue | `mdd-actualizar` desplegó `dce89bfc` a las 12:50 UTC: «Sano en 56 s». Los ocho contenedores, en `*-dce89bfcccfb` y sanos |
| Las rutas públicas | Por Caddy (`mdd.localhost`) y sin token, `GET /api/dashboard/periodos/2026-I/carga` responde 401 `SEGURIDAD_NO_AUTENTICADO`, como `…/avance`: llega al gateway |
| Las rutas internas | Por Caddy y sin token, `/interno/generacion/periodos/2026-I/carga-docente` y `/interno/docentes/activos` responden 401: el gateway no las deja pasar |
| La SPA | `Tablero-*.js` trae «Carga docente», «Fuera de la política», «Horas por dedicación», «Sin dedicación vigente» y la consulta a `/carga`. Se revisó dentro del contenedor del frontend, porque la raíz del sitio pide la clave de Caddy |
| 2026-I en la demo | Sigue en EN_CONSOLIDACION, con sus 11 transiciones y una versión del distributivo con una propuesta de un docente. La pestaña mostraría a ese docente con su carga y a los demás activos con «Faltan» todo su límite. Esto se **deduce** de la base (consultas de solo lectura) y de las pruebas; verlo exige una sesión |
| La bitácora | Las mismas 648 entradas que antes del despliegue, ninguna del servicio `dashboard` |
| El quickstart | **Pendiente.** Exige una sesión de la demo, cuyas claves están solo en el equipo. Con `vicerrectorado.demo`, abrir «Carga docente» en 2026-I, filtrar por carrera y abrir las tablas; con `coordinacion.demo`, ver que no tiene el tablero |
