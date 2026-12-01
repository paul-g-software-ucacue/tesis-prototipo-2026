# Evidencia: Consultar mi distributivo publicado

F21-H01 (#270). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-01, sobre la rama `062-mi-distributivo`, antes del pull request.

## Pruebas y comprobaciones (T020)

| Comprobación | Resultado | Cómo |
|---|---|---|
| Build completo del backend | 4152 pruebas unitarias y de integración (4 omitidas), 0 fallas. La primera corrida falló en `:servicios:usuarios:spotlessJavaCheck` (el formato de `CargaUsuariosDemoTest`); con `spotlessApply`, en verde | `./gradlew build integrationTest jacocoTestReport --continue` |
| Cobertura (60 %, D-32) | Reporting 92,4 % de líneas; Aprobación (validacionocs) 84,2 %; Usuarios 84,8 % | `jacocoTestReport` |
| Spotless, SpotBugs y arquitectura | En verde. `ArquitecturaTest` y `ApplicationModules.verify()`: Reporting no usa clases de Usuarios | `build` |
| `BitacoraSinBorradoContratoTest` (Usuarios) | En verde con `--rerun-tasks` | `:servicios:usuarios:test --rerun-tasks` |
| Usuarios | `CargaUsuariosDemoTest` (+1): sobre el archivo real, `docente.demo` tiene `0109990341` y `docente.coordinador.demo`, ninguna | `:servicios:usuarios:check` |
| Aprobación (dominio central, TDD) | `MensajesDeTransicionTest`: la publicación lleva DOCENTE a `/mi-distributivo`, COORDINADOR_CARRERA a `/oferta` y OPERADOR_DATOS a `/`; la reforma, DOCENTE a `/mi-distributivo` y el resto sin cambio. Las dos pruebas se vieron fallar antes del cambio | `:servicios:validacionocs:test` |
| Reporting | <br>• `ConsultarMiDistributivoServicioTest` (6): la identificación de la cuenta llega al reporte y a la descarga; sin identificación, `CuentaSinDocente` sin leer nada más; Usuarios sin respuesta; `SinPublicacion` y `DocenteSinDistributivo` se propagan; las publicaciones. <br>• `ClientesDeReportingTest` (+3): Usuarios 200, 404 y en blanco como vacío, y 500 como `ProcesoConError`. <br>• `MiDistributivoContratoTest` (4, nueva): las cuatro operaciones con `MI_DISTRIBUTIVO:LECTURA`, el usuario del token, las descargas con sus cabeceras, el 404, los dos 409, el 400, el 502, el 504 y el 403 con solo `REPORTES:LECTURA`. <br>• `ErroresReportingTest`: el código nuevo | `:servicios:reporting:test` |
| SPA: tipos, ESLint y Prettier | En verde | `node:24-bookworm-slim` |
| SPA: Vitest | 716 pruebas en 49 archivos. `MiDistributivo.test.tsx` (8, nueva): el contenido y la versión, la reforma, sin publicaciones, sin carga, la cuenta sin docente, el cambio de periodo, el periodo del enlace y las descargas con su aviso. `Marco.test.tsx` (+5): el menú solo para DOCENTE, y con los dos permisos, las dos entradas. `Reportes.test.tsx` sin cambios | `vitest run` |
| SPA: Playwright | `mi-distributivo.spec.ts` (6, nueva) y `reportes.spec.ts`: 12 de 12 en Chromium. El docente ve y descarga; la campana lleva a la pantalla; sin sesión, vuelve a ella al iniciarla; sin publicaciones y sin carga; el Rector sin la opción; axe-core sin fallas | `mcr.microsoft.com/playwright:v1.64.0-noble` |
| Gitleaks | Sin hallazgos en los archivos de la rama. Los 17 que reporta el modo `dir` están en `backend/servicios/firma/build/`, copias de la CA de prueba que hace el build y que git ignora | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

## El script

Sobre un perfil construido desde la rama (`docker compose build identidad distributivo salida frontend`). Con la aprobación del autor, `docker compose down -v` antes de correrlo, porque el paso 0 no toca una base con datos.

### `probar_documento_firmable.sh`: 40 de 40, del 0 al 27 y de R1 a R12

La primera corrida pasó 39 y falló en R5 por dos comprobaciones del script, no del código:
- **El reporte durante la reforma:** es el mismo, pero `publicacion.enReforma` pasa a `true`. La comparación ahora lo excluye y lo comprueba aparte.
- **El enlace de la reforma:** `docente.demo` es también el Responsable de consolidación designado. La reforma vuelve a su etapa, y su notificación lo lleva, con razón, a «Consolidado»; un docente sin otro rol (`docente.coordinador.demo`) sí llega a `/mi-distributivo`. Se anotó como caso límite en la spec y en el contrato.

Con eso, la segunda corrida pasó **40 de 40**, incluidos todos los pasos de firma: la identificación nueva de `docente.demo` no cambió nada en Firma.

| Paso | Resultado |
|---|---|
| R1 | En EN_OCS, `docente.demo` no tiene 2026-I en sus publicaciones, y su distributivo responde 409 `REPORTING_SIN_PUBLICACION` |
| R12 | `docente.demo` ve el reporte de AGUIRRE TAPIA ANDREA VERONICA (5 asignaturas, 19 h), igual al que pide el Rector para `0109990341` (SC-001). Su CSV es idéntico al del Rector, y su PDF empieza con `%PDF`; quedan 2 entradas `REPORTE_INDIVIDUAL_DESCARGADO` de `docente.demo` con su identificación (SC-005). `docente.demo` recibe 403 en el reporte de otro por «Reportes» (SC-002); el Rector, 403 en «Mi distributivo» (SC-003); `docente.coordinador.demo`, 409 `REPORTING_CUENTA_SIN_DOCENTE`. La notificación de la publicación de `docente.demo` lleva a `/mi-distributivo` |
| R5 | Durante la reforma, el mismo reporte (con `enReforma` en `true`); la notificación de la reforma lleva a `docente.coordinador.demo` a `/mi-distributivo` y a `docente.demo` a `/consolidado` |
| Los demás pasos | Sin cambios: OK |

Una tercera corrida con `MDD_CONSERVAR=PUBLICADO` dejó la versión 1 de 2026-I publicada, para las mediciones y el recorrido.

## Las mediciones (T022)

| Qué | Resultado |
|---|---|
| SC-006: «Mi distributivo» por el API Gateway, `docente.demo`, cinco pedidos (`curl -w '%{time_total}'`), con la llamada a Usuarios, la publicación y el contenido congelado | 27 a 30 ms (meta: menos de 2 s) |
| SC-004: de la notificación de la campana al distributivo en pantalla, en el perfil real | 150 ms, con un solo Enter |

## El recorrido (T023)

Lo hizo Claude, a pedido del autor, el 2026-12-01, sobre el perfil local con la versión 1 de 2026-I publicada, **sin API simulada**: Playwright (`mcr.microsoft.com/playwright:v1.64.0-noble`, Chromium, 1366 px) contra la SPA del perfil (`localhost:8081`). La clave de demostración pasó solo por una variable de entorno. El archivo de Playwright fue temporal y no se versiona.

| Qué | Resultado |
|---|---|
| Con el teclado | `docente.demo` entra con Enter, abre la campana con Enter, y la notificación «El distributivo de 2026-I fue publicado», con Enter, lo lleva a `/mi-distributivo?periodo=2026-I` |
| La pantalla | «Mi distributivo», «Versión 1, publicada el…», AGUIRRE TAPIA ANDREA VERONICA con sus asignaturas y horas; nada del acuse (FR-014a) |
| La descarga | `reporte-individual-2026-I-0109990341.csv`, y el aviso de la cédula |
| La cuenta sin docente | `docente.coordinador.demo` ve «Cuenta sin docente» en un `role="alert"` |
| El Rector | Ve «Reportes» y no «Mi distributivo» |
| axe-core (WCAG 2.1 AA) con los datos reales | Sin fallas con el distributivo y con la cuenta sin docente (SC-007) |
| El lector de pantalla | **No se hizo:** necesita a una persona. Queda para el autor, junto con el de «Exportación a SIGA» (F19-H01 y F19-H02) |

## Las desviaciones

- **El periodo del enlace:** la campana agrega `?periodo=` al enlace. «Mi distributivo» lo usa para proponer ese periodo, si está publicado. No estaba en `contracts/spa.md`; tiene su prueba en Vitest y en el recorrido.
- **Las descargas de `Reporte`:** el componente de «Reportes» ya traía sus descargas con las rutas del reporte individual, que darían 403 al docente. Recibe ahora de dónde descargar (`descargas`, por defecto el individual), y `DeQueReporte` suma el tipo `mio`; «Reportes» no cambió (`Reportes.test.tsx` y su Playwright, iguales).
- **El mapeo del reporte:** `RespuestasDeReporting` ya era paquete-privado y se reutilizó sin extraer nada; `DescargasControlador.respuesta` pasó a paquete-privado.
- **La precedencia en la reforma:** un docente que además es el rol de la etapa de llegada recibe una sola notificación, con el enlace de su etapa (ver el script).
- **Pruebas escritas juntas:** la prueba de la descarga del caso de uso (T014) se escribió junto con las de T009, y la del contrato de las descargas (T015) junto con las de T010; se vieron fallar igual, con el esqueleto.
- **FR-016** se cumple por diseño: el enlace se guarda en Notificaciones al enviar, y las notificaciones ya enviadas no se tocan.
- **El glosario (T003):** el `.md` y el `.docx` están actualizados con «Mi distributivo»; los originales quedan como `modelo_dominio.md.antes-F21-H01` y `modelo_dominio.docx.antes-F21-H01`.

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-001 a SC-005 y SC-007 | Cumplidos: pruebas automáticas, R1, R5, R12 y el recorrido |
| SC-006 | Cumplido: 27 a 30 ms |
| El recorrido (`quickstart.md` §1 a §4) | Hecho por Claude en el perfil real. El lector de pantalla queda para el autor |
| El equipo de demostración | Pendiente: después de fusionar, incluido que `docente.demo` tomó su identificación |
