# Contratos internos (solo con el token de proceso, rol `PROCESO`; el gateway no los enruta)

## Generación: `GET /interno/generacion/periodos/{periodo}/carga-docente` (nueva)

- **operationId:** `consultarCargaDocente` · tag `Interno`.
- **Parámetro:** `periodo`, con el patrón común.
- **200** `CargaDocenteDelPeriodo`: `creado` (boolean, obligatorio) y, solo con él, `version` y `docentes` (array de `CargaDeDocente`, con los campos de data-model; las horas como `number` con hasta dos decimales; `clase` como array de `{ carrera, horas }`). Sin número de identificación (principio IX). Un periodo sin distributivo responde 200 con `creado: false`, como las inconsistencias por carrera (D-133).
- **404** `GENERACION_PERIODO_NO_ENCONTRADO` si el periodo no existe; **409** `GENERACION_PERIODO_SIN_ABRIR` si no tiene reglas de normativa. Sin códigos nuevos.
- **Prueba de contrato** (`InternoGeneracionContratoTest`, +4): solo con `ROLE_PROCESO` (con un usuario, 403); un docente con clases en dos carreras y actividades; uno que ya no está activo; sin distributivo; el 404.

## Docentes: `GET /interno/docentes/activos` (ampliada)

- `DocenteActivo` suma `carreraBase` (string, obligatoria). Generación es el único que la lee.
- **Prueba de contrato** (`InternoDocentesContratoTest`, +1): la carrera base de cada docente.
