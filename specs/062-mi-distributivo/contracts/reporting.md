# Contrato: «Mi distributivo» en la API pública de Reporting

F21-H01 (#270). Los cambios en `contratos/reporting/openapi.yaml` (OpenAPI 3.0.3), antes del código (principio IV). El API Gateway ya enruta `/api/reporting/**`.

**El tag nuevo:** `MiDistributivo`, con la descripción «El distributivo publicado del docente de la sesión (F21-H01, RF-51). Nunca recibe una identificación: sale de la cuenta.». Todas sus operaciones llevan `x-mdd-permiso: [MI_DISTRIBUTIVO:LECTURA]`, 401 y 403.

## `listarMisPublicaciones` (nueva)

`GET /api/reporting/mi-distributivo/publicaciones`

- **El resumen:** «Los periodos con distributivo publicado, del más reciente al más antiguo.»
- **200:** el arreglo de `Publicacion` que ya existe, el mismo de `listarPublicaciones`, con `Cache-Control: no-store`. Vacío si ninguno se publicó.
- **500:** el común.

## `consultarMiDistributivo` (nueva)

`GET /api/reporting/periodos/{periodo}/mi-distributivo` (parámetro `Periodo`, que ya existe)

- **La descripción:** «El reporte individual del docente de la sesión en la versión publicada vigente del periodo, el mismo de consultarReporteIndividual. Ver no deja entrada en la bitácora.»
- **200:** el `ReporteIndividual` que ya existe.
- **404:** `DocenteSinDistributivo` (`REPORTING_DOCENTE_SIN_DISTRIBUTIVO`).
- **409:** `components/responses/SinDocenteOSinPublicacion`, nueva, con `REPORTING_SIN_PUBLICACION` o `REPORTING_CUENTA_SIN_DOCENTE`.
- **400, 500 (`ErrorDelReporte`), 502 y 504:** como `consultarReporteIndividual`.

## `descargarMiDistributivoPdf` y `descargarMiDistributivoCsv` (nuevas)

`GET /api/reporting/periodos/{periodo}/mi-distributivo.pdf` y `.csv`

- **Las mismas respuestas** que `descargarReporteIndividualPdf` y `descargarReporteIndividualCsv`: `application/pdf` o `text/csv`, con `ContentDisposition` y `CacheControl`. Más el 409 de `SinDocenteOSinPublicacion`.
- **La descripción:** «Cada descarga deja la entrada REPORTE_INDIVIDUAL_DESCARGADO antes de responder, como las del reporte individual.»

## El catálogo (`contratos/comun/errores.md` y `ErroresReporting`)

| Código | Estado | Clasificación | Lo nuevo |
|---|---|---|---|
| `REPORTING_CUENTA_SIN_DOCENTE` | 409 | Negocio | Código nuevo, con todos los campos de research §4 |
| `REPORTING_SIN_PUBLICACION` y `REPORTING_DOCENTE_SIN_DISTRIBUTIVO` | 409 y 404 | Negocio | Amplían la causa: «Mi distributivo» (F21-H01) |
| `COMUN_PROCESO_CON_ERROR` y `COMUN_PROCESO_SIN_RESPUESTA` | 502 y 504 | Sistema | Amplían la causa: Usuarios, al resolver la cuenta del docente |

## Las pruebas de contrato

`MiDistributivoContratoTest`:
- las cuatro operaciones con `MI_DISTRIBUTIVO:LECTURA`;
- el 403 con solo `REPORTES:LECTURA` y sin permiso;
- el 404 y los dos 409;
- el 400 con un periodo inválido;
- el 502 y el 504;
- que ninguna operación acepte una identificación: no hay parámetro.

`ErroresReportingTest` y la prueba del catálogo suman el código nuevo.
