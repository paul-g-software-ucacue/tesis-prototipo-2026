# Evidencia: Tablero · Etapas y aprobaciones y avance por carrera

RF-49 (D-131, D-132, D-133). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-05, sobre la rama `070-tablero-visual`, antes del pull request. Lo que no se vio en pantalla está marcado como **deducido**.

## Pruebas y comprobaciones

| Comprobación | Resultado | Cómo |
|---|---|---|
| Backend completo | 4702 pruebas unitarias y de integración (4 omitidas, las de siempre), 0 fallas. `BUILD SUCCESSFUL` en 41 min | `./gradlew --no-parallel spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest --rerun-tasks` |
| Cobertura de líneas (60 %, D-32) | `jacocoTestCoverageVerification` en verde. Dashboard 96,6 %, Generación 85,7 % | `jacocoTestReport` |
| Dominio | `RecorridoDelProcesoTest` (16, nueva, Validación OCS): los tramos de cada etapa, en orden, con su llegada, su salida y su plazo; los eventos con el rol de quien actuó.<br>`RecorridoDelPeriodoTest` (9) y `AvanceDelPeriodoTest` (4), nuevas, del Dashboard: una sección sin cargar o con datos, nunca las dos; sin distributivo, sin más secciones.<br>`InconsistenciasPorCarreraTest` (2, nueva, Generación): la regla de atribución de D-133 (paralelo, carrera, docente de una sola carrera; el resto, «Sin carrera»), y la suma igual al panel | `test` de cada servicio |
| Aplicación | `ConsultarRecorridoDelPeriodoServicioTest` (9) y `ConsultarAvanceDelPeriodoServicioTest` (6), nuevas: las consultas en paralelo; el flujo en 404 da `creado: false` sin preguntar a nadie más; la falla de un dueño deja sin cargar solo su sección | `:servicios:dashboard:test` |
| Adaptadores | `ClientesDelTableroTest` (14, nueva): cada cliente lee su ruta interna con el token de proceso, y las fallas del otro proceso se traducen en `FuenteNoDisponible` | `:servicios:dashboard:test` |
| Contrato y permisos | `RecorridoDelPeriodoContratoTest` (9) y `AvanceDelPeriodoContratoTest` (8), nuevas, con los tokens de la matriz D-16: 200 para los seis roles con «Distributivo: lectura» sobre todo; 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` para el Coordinador de carrera y los demás; 400 con un periodo inválido; 401 sin token | `:servicios:dashboard:test` |
| Rutas internas | `InternoValidacionocsContratoTest` (+3), `InternoGeneracionContratoTest` (+3) y `NombresContratoTest` (5, nueva, Usuarios): el recorrido, las inconsistencias por carrera y los nombres, solo con el token de proceso, con sus 404 | `test` de cada servicio |
| SPA: tipos, ESLint y Prettier | En verde | `node:24-bookworm-slim` |
| SPA: Vitest | 879 de 879.<br>`Tablero.test.tsx` (36, nueva): los filtros en la dirección; el árbol con el teclado; cada gráfico con «Ver como tabla»; los indicadores, la dona, los envíos en el tiempo, la puntualidad, las devoluciones y las inconsistencias por carrera, que cambian con la unidad y la carrera; «Sin carrera» solo sin filtros; cada sección sin cargar; las dos pestañas de métricas con la elegida en la dirección; el periodo de omisión.<br>`Inicio.test.tsx` (+2): el tablero es el inicio de quien lee todo, y el Coordinador sigue viendo su saludo.<br>`PestanasDelDashboard.test.tsx` (2, nueva), `periodoElegido.test.tsx` (+2) y `EstadoDelPeriodo.test.tsx` (+2): el periodo más reciente con distributivo y el de la dirección | `vitest run` |
| SPA: Playwright | 180 de 180, toda la suite. `tablero.spec.ts` (3, nueva): el Vicerrector filtra, cambia de pestaña, recorre el árbol con el teclado y abre las tablas, con axe-core sin fallas en las dos pestañas; el inicio del Vicerrector es el tablero; el Coordinador no ve las pestañas del Dashboard y, por la ruta, ve el aviso de permiso | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| Dependencias nuevas (D-81) | `@mui/x-charts` 9.18.1 y `@mui/x-tree-view` 9.18.0, de MUI y MIT, con más de dos semanas, en una ruta con carga diferida | `research.md` |
| Shellcheck | Sin hallazgos en `probar_estado_periodo.sh` | `koalaman/shellcheck:stable` |
| Gitleaks | Sin hallazgos en los 117 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

### Lo que encontraron las pruebas

- **El contraste de los colores.** Algunos tonos del estilo macOS no llegan a 4,5:1 sobre blanco. Cada color va con su texto, y las marcas con texto blanco usan el tono oscuro de su etiqueta. axe-core no encontró fallas en ninguna pestaña.
- **Un gráfico de un solo día.** Con todos los envíos el mismo día, la línea escalonada llenaba el área entera. Ahora empieza en un punto «Inicio» en 0 y la línea es recta.
- **Sin inconsistencias abiertas, el gráfico quedaba vacío.** En el perfil, las 92 blandas estaban justificadas. Ahora el gráfico muestra también las justificadas, y el subtítulo dice qué parte de las blandas lo está.
- **SC2015 en el script.** Shellcheck marcó `a && b || c` en `firmas_de_la_version`. Ahora es un `if`.

## El script de punta a punta (T040)

Todo corrió sobre un perfil construido desde la rama, en un proyecto de Compose aparte (`COMPOSE_PROJECT_NAME=mdd070prueba`), con volúmenes nuevos. Al terminar se bajó con `down -v` y no quedó ningún volumen. Tu perfil local no se tocó; la demo (`/opt/mdd`) tampoco.

`deploy/probar_estado_periodo.sh`, pasos 0 a 18:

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
El estado del periodo de punta a punta: todos los pasos pasan.
```

**El perfil consolidado entero:** los 44 scripts del workflow pasaron a la primera, en su orden, en 31 min, con `probar_equipo.sh` al final.

**En pantalla**, en el mismo perfil antes de bajarlo, con `vicerrectorado.demo` sobre 2026-I: 7 de 7 parciales enviados, igual que el flujo; 0 duras y 0 blandas abiertas, igual que el panel, y 92 justificadas (62 de «Sin carrera»). El filtro de unidad cambia los indicadores y quita «Sin carrera». El inicio abre el tablero en 2026-I, el periodo más reciente con distributivo, y «Estado del periodo» también.

## Lo que cambió respecto del plan

A pedido del autor, el mismo día, y anotado en D-133 y en `contracts/spa.md`:

- **El tablero es el inicio** de quien lee todo el distributivo. Los demás siguen viendo su inicio de siempre.
- **Dos pestañas de métricas:** «Avance por carrera», por omisión, y «Etapas y aprobaciones», con la elegida en la dirección (`?vista=etapas`).
- **El periodo de omisión del Dashboard:** sin periodo en la dirección, «Estado del periodo» y «Tablero» abren el más reciente con distributivo. El de la dirección sigue ganando. Las demás pantallas con selector no cambian.
- **Un encabezado más compacto:** menos espacio entre el título y los filtros.

## Las horas

| | Estimado | Real |
|---|---|---|
| Historia 1: la pestaña, los filtros, las tablas y «Etapas y aprobaciones» (D-131) | 18 h | 20 h en total, según el autor |
| Historia 2: «Avance por carrera» (D-131) y lo que sumó D-133 | 8 h + 4 h | (incluidas arriba) |
| **Total** | **30 h** | **unas 20 h** |

Las dos historias tomaron unas 10 h menos que lo estimado, que vuelven a la holgura del principio X. «Carga docente» (12 h) y «Comparación entre periodos» (8 h) siguen condicionadas a esa holgura y al visto bueno del autor (D-131).

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| La API del recorrido y del avance, iguales a los dueños | Cumplido: pasos 10 a 12, 16 y 17 del script, y las pruebas de los adaptadores y de las rutas internas |
| Los permisos (D-130) | Cumplido: los contratos con los roles de la matriz D-16, los pasos 13 y 17, y Playwright con el Coordinador |
| Un dueño que no responde | Cumplido: las pruebas de la aplicación y el aviso por sección en Vitest |
| La lectura sin color y con teclado | Cumplido: cada gráfico con su tabla, el árbol con el teclado y axe-core sin fallas |
| Sin escrituras ni bitácora | Cumplido: pasos 14 y 18 |

## El equipo de demostración

Verificado el 2026-12-06 en solo lectura, después de fusionar el #314 (`8a02e535`). Todo el CI del #314 pasó, también `perfil-consolidado`, que corre `probar_estado_periodo.sh` en GitHub, con los pasos 0 a 18. «Imágenes» falló la primera vez al bajar dependencias, porque el repositorio respondió 429 (demasiadas solicitudes), y pasó al repetirlo. Como `main` había avanzado con el #313, la rama se puso al día y el CI volvió a pasar entero antes de fusionar.

| Comprobación | Resultado |
|---|---|
| El despliegue | `mdd-actualizar` desplegó `8a02e535` a las 09:55 UTC: «Sano en 54 s» en GitHub Deployments (`demostracion`). Los ocho contenedores, en `*-8a02e5350bf6` y sanos |
| Las rutas públicas | Por Caddy (`mdd.localhost`) y sin token, `GET /api/dashboard/periodos/2026-I/recorrido` y `…/avance` responden 401 `SEGURIDAD_NO_AUTENTICADO`: llegan al gateway, como las demás rutas del Dashboard |
| Las rutas internas | Por Caddy y sin token, `/interno/validacionocs/periodos/2026-I/recorrido`, `/interno/generacion/periodos/2026-I/inconsistencias/por-carrera` y `/interno/usuarios/nombres` responden 401: el gateway no las deja pasar |
| La SPA | El paquete desplegado trae «Tablero», «Avance por carrera», «Etapas y aprobaciones», «Métricas del tablero», «Parciales por estado», «Inconsistencias por carrera», «Recorrido del distributivo», las consultas a `/recorrido` y `/avance`, y la búsqueda del periodo con distributivo. Se revisó dentro del contenedor del frontend, porque la raíz del sitio pide la clave de Caddy |
| La carga diferida | Los gráficos y el árbol (`MuiPieChart`, `MuiRichTreeView`) están solo en `Tablero-*.js` (444 KB), no en el paquete inicial |
| 2026-I en la demo | Es el único periodo con distributivo: EN_CONSOLIDACION, con 8 envíos de parcial de 7 carreras, 1 devolución y 2 pasos de etapa. Con una sesión, el inicio del Vicerrector abriría el tablero en 2026-I, con esos envíos, la devolución y las etapas. Esto se **deduce** de la base (consultas de solo lectura) y de las pruebas; verlo exige una sesión |
| La bitácora | No hay entradas del servicio `dashboard` |
| El quickstart | **Pendiente.** Exige una sesión de la demo, cuyas claves están solo en el equipo. Con `vicerrectorado.demo`, entrar y ver que el inicio es el tablero en 2026-I, con las dos pestañas; con `coordinacion.demo`, ver que su inicio es el de siempre |
