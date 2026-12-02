# Contrato: el acuse y el seguimiento en la API pública de Reporting

F21-H02 (#271). Los cambios en `contratos/reporting/openapi.yaml` (OpenAPI 3.0.3), antes del código (principio IV). El API Gateway ya enruta `/api/reporting/**`.

## En el tag `MiDistributivo` (existente)

### `consultarMiAcuse` (nueva)

`GET /api/reporting/periodos/{periodo}/mi-distributivo/acuse` · `x-mdd-permiso: [MI_DISTRIBUTIVO:LECTURA]`

- **La descripción:** «El estado del acuse del docente de la sesión para la versión publicada vigente del periodo. Consultarlo no deja entrada en la bitácora.»
- **200:** `EstadoDelAcuse` (nuevo), con `Cache-Control: no-store`:
  - `version` (entero): la publicada vigente;
  - `acuse` (`Acuse`, opcional): el de esa versión;
  - `anterior` (`Acuse`, opcional): el último de una versión anterior del periodo, solo si no hay `acuse`.
- **404, 409 (`SinDocenteOSinPublicacion`), 400, 502 y 504:** como `consultarMiDistributivo`.

### `registrarMiAcuse` (nueva)

`POST /api/reporting/periodos/{periodo}/mi-distributivo/acuse` · sin cuerpo · `x-mdd-permiso: [MI_DISTRIBUTIVO:ESCRITURA]`

- **La descripción:** «Registra el acuse de recibo del docente de la sesión para la versión publicada vigente del periodo: uno por versión, que no se modifica ni se borra. El docente y la versión salen de la cuenta y de la publicación, nunca del pedido. Deja la entrada ACUSE_REGISTRADO en la misma transacción. No es una aprobación (C-06).»
- **201:** el `Acuse` registrado.
- **409:** `components/responses/AcuseOSinDocenteOSinPublicacion` (nueva), con `REPORTING_ACUSE_YA_REGISTRADO` (detalles `version` y `registradoEn`), `REPORTING_SIN_PUBLICACION` o `REPORTING_CUENTA_SIN_DOCENTE`.
- **404:** `DocenteSinDistributivo`.
- **400, 502 y 504:** como `consultarMiDistributivo`.

## El tag nuevo `Acuses`

Descripción: «El seguimiento de los acuses de recibo de la versión publicada vigente (F21-H02, RF-51).» Sus operaciones llevan `x-mdd-permiso: [ACUSES:LECTURA]`, 401 y 403.

### `listarPublicacionesDeAcuses` (nueva)

`GET /api/reporting/acuses/publicaciones`

- **200:** el arreglo de `Publicacion` que ya existe, del más reciente al más antiguo, con `Cache-Control: no-store`.

### `consultarAcuses` (nueva)

`GET /api/reporting/periodos/{periodo}/acuses`

- **La descripción:** «Cada docente con carga en la versión publicada vigente, con su acuse de esa versión y, si no lo tiene, el último de una versión anterior. Consultarlo no deja entrada en la bitácora.»
- **200:** `SeguimientoDeAcuses` (nuevo), con `Cache-Control: no-store`:
  - `publicacion` (`Publicacion`);
  - `resumen`: `acusados`, `pendientes` y `total` (enteros ≥ 0);
  - `docentes`: arreglo de `{identificacion, nombre, acuse?: AcuseDelDocente, anterior?: AcuseDelDocente}`, por nombre.
- **409:** `SinPublicacion`.
- **400, 500 (`ErrorDelReporte`), 502 y 504:** como `consultarReporteGeneral`.

## Los esquemas nuevos

| Esquema | Campos |
|---|---|
| `Acuse` | `periodo`, `version`, `identificacion`, `registradoEn` (date-time), `registradoPor` (el usuario) |
| `AcuseDelDocente` | `version`, `registradoEn` |
| `EstadoDelAcuse` | `version`, `acuse?`, `anterior?` |
| `SeguimientoDeAcuses` | `publicacion`, `resumen`, `docentes` |

Ningún esquema tiene el hash de la versión: queda en la base, como evidencia.

## El catálogo (`contratos/comun/errores.md` y `ErroresReporting`)

| Código | Estado | Clasificación | Lo nuevo |
|---|---|---|---|
| `REPORTING_ACUSE_YA_REGISTRADO` | 409 | Negocio | Código nuevo (research §7) |
| `REPORTING_SIN_PUBLICACION`, `REPORTING_DOCENTE_SIN_DISTRIBUTIVO` y `REPORTING_CUENTA_SIN_DOCENTE` | 409, 404 y 409 | Negocio | Amplían la causa: el acuse y el seguimiento |

## La bitácora

`ACUSE_REGISTRADO`: `usuario`, `momento`, `periodo`; `objeto` `{periodo, version, identificacion}`; `nuevo` `{acuse}`. Ninguna otra operación de esta historia registra.

## Las pruebas de contrato

- `MiDistributivoContratoTest`: el estado (pendiente, registrado, con anterior); el registro 201; el 409 ya registrado con sus detalles; los 404 y 409 de siempre; el 403 sin `MI_DISTRIBUTIVO:ESCRITURA` (con solo lectura) al registrar.
- `AcusesContratoTest`: las dos operaciones con `ACUSES:LECTURA`; el 409 sin publicación; el 403 con `REPORTES:LECTURA` o `MI_DISTRIBUTIVO:LECTURA`.
