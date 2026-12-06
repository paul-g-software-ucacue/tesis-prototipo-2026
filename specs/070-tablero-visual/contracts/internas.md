# Contratos internos (solo con el token de proceso, rol `PROCESO`; el gateway no los enruta)

## Validación OCS: `GET /interno/validacionocs/periodos/{periodo}/recorrido` (nueva)

- **operationId:** `consultarRecorridoDelProceso` · tag `Interno`.
- **Usa** el `ProcesoAprobacion` del periodo y `RecorridoDelProceso` (data-model). No usa el caso de uso de la pantalla, porque no hay solicitante: lee el proceso con el repositorio, como la ruta del flujo de D-130 lee con `ConsultarFlujo`.
- **200** `RecorridoDelProceso`: `periodo`, `etapas` (las activas del periodo, en orden: `etapa`, `nombre` y `plazoDias`, ausente en PUBLICADO), `tramos` y `eventos` (los campos de data-model; `plazo` con `dias`, `fechaLimite`, `estado` y `diasVencidos`).
- **404** `VALIDACIONOCS_SIN_DISTRIBUTIVO` si el periodo no tiene proceso. Sin códigos nuevos.
- **Prueba de contrato** (`InternoValidacionocsContratoTest`): solo con `ROLE_PROCESO` (con un usuario, 403); los tramos de un proceso con una devolución desde la revisión (dos tramos de EN_CONSOLIDACION); el plazo de un tramo cerrado a tiempo, uno vencido y el actual; el rol de cada tipo de evento; el 404.

## Usuarios: `GET /interno/usuarios/nombres?usuario=…` (nueva)

- **operationId:** `consultarNombresDeUsuarios` · tag `Interno`.
- **Parámetro** `usuario`, repetido de 1 a 200 veces, cada uno con el patrón de las cuentas. Sin ninguno, con más de 200 o con uno inválido: 400 `COMUN_SOLICITUD_INVALIDA`.
- **200:** array de `{ usuario, nombre }`, solo las cuentas que existen, en el orden pedido. Sin identificación, correo ni roles (principio IX).
- **Prueba de contrato** (`InternoUsuariosContratoTest`): solo con `ROLE_PROCESO`; una cuenta que no existe no viene; los 400.

## Firma: `GET /interno/firma/periodos/{periodo}/versiones/{numero}/firmas` (ampliada)

- `PasoDeLaVersion` suma `rotulo`, `firmante` y `firmadoEn`, opcionales. `firmadoEn` solo con FIRMADO; `firmante`, si el documento guarda los nombres (D-110).
- Reporting (D-120) no los lee: su prueba no cambia.
- **Prueba de contrato** (`InternoFirmaContratoTest`, +2): los campos nuevos de un paso firmado y de uno pendiente; una versión anulada con sus firmas.

## Académico: `GET /interno/academico/carreras` (ampliada)

- `NombreDeCarrera` suma `sede` y `nombreDeSede`, opcionales. El Dashboard (D-130) y Reporting no cambian.
- **Prueba de contrato** (+1): la sede y su nombre.

## Generación: `GET /interno/generacion/periodos/{periodo}/inconsistencias/por-carrera` (nueva, D-133)

Solo `ROLE_PROCESO`. Evalúa como el panel y reparte cada inconsistencia según la regla de data-model.md. Respuesta `InconsistenciasPorCarrera`: `periodo`, `creado`; con `creado`, `version` y `carreras[]` (`carrera?`, `duras`, `blandas`, `justificadas`). Sin distributivo, 200 con `creado: false`. 404 `GENERACION_PERIODO_NO_ENCONTRADO`, 409 sin normativa. El Dashboard trata el 404, el 409 y una respuesta fuera de su esquema como `FuenteNoDisponible`.
