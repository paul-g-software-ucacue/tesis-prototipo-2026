# Contrato: el PDF del parcial en `contratos/firma/openapi.yaml`

## API publicada en el proceso: `PrepararPdfDelParcial` (`puertos.entrada`, interfaz nombrada `api`)

```java
/**
 * Aprobación avisa un envío del parcial y pide su PDF (F09-H01, D-126). Registra la generación y
 * genera; es idempotente por el envío. Un fallo queda registrado con su motivo y no se relanza.
 */
void preparar(SolicitudDePdfDelParcial solicitud);
```

`SolicitudDePdfDelParcial` es un record de `puertos.entrada`: el envío (UUID), el periodo, la carrera, la versión, el hash del parcial, quién envió y cuándo. Validación OCS no importa el dominio de Firma (principio V).

- Con `GENERADA`, no hace nada.
- Con `EN_CURSO` o `FALLIDA`, vuelve a generar: así un aviso repetido por el registro de publicaciones retoma una generación interrumpida por una caída (ADR-018).
- Si dos generaciones llegan a la vez, solo la primera registra el PDF y la entrada de la bitácora.

## HTTP

Tres operaciones nuevas, con el estilo de las del documento firmable. Todas tienen las respuestas comunes 401, 500, 502, 503 y 504.

## `consultarPdfsDeLosParciales` · `GET /api/firma/periodos/{periodo}/parciales/pdf`

- **Permiso**: `x-mdd-permiso: [OFERTA:LECTURA, DISTRIBUTIVO:LECTURA]`.
- **Alcance** (D-64, `AlcanceDeCarrera.propia`):
  - con lectura solo de lo propio, la lista trae solo su carrera;
  - sin carrera indicada: 403 `COMUN_CARRERA_SIN_INDICAR`.
- **200**: `PdfsDeLosParciales`:
  - `periodo`;
  - `envios[]`: `PdfDelParcial`, ordenados por carrera y, dentro de cada una, del más reciente al más viejo.
- **400**: `COMUN_SOLICITUD_INVALIDA`, si el periodo no cumple el patrón.
- **403**: `SEGURIDAD_ACCESO_NO_AUTORIZADO` sin el permiso.
- Un periodo sin envíos con PDF responde 200 con la lista vacía.
- No deja entrada en la bitácora (FR-018).

### `PdfDelParcial` (esquema nuevo, `additionalProperties: false`)

| Campo | Tipo | Obligatorio | Nota |
|---|---|---|---|
| `envio` | `string` (`uuid`) | sí | El `id` de la transición. |
| `carrera` | `string` | sí | `^[0-9A-Z_-]{1,20}$`. |
| `version` | `integer` | sí | `>= 1`. |
| `hashParcial` | `string` | sí | `^[0-9a-f]{64}$`. |
| `enviadoPor` | `string` | sí | |
| `enviadoEn` | `string` (`date-time`) | sí | |
| `estado` | `EstadoDelPdfDelParcial` | sí | `EN_CURSO`, `FALLIDA` o `GENERADA`. |
| `motivo` | `string` | con `FALLIDA` | Hasta 200 caracteres. |
| `sha256` | `string` | con `GENERADA` | `^[0-9a-f]{64}$`. |
| `tamano` | `integer` | con `GENERADA` | Bytes. |
| `paginas` | `integer` | con `GENERADA` | |
| `acciones` | `array` de `AccionDelPdfDelParcial` | sí | `[GENERAR]` solo con `FALLIDA` y si quien consulta tiene `OFERTA:APROBACION` sobre esa carrera; si no, vacío. |

## `descargarPdfDelParcial` · `GET /api/firma/periodos/{periodo}/parciales/pdf/{envio}/archivo`

- **Permiso y alcance**: los de la consulta. El PDF de otra carrera, con lectura solo de lo propio, responde 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` (FR-016).
- **200**: `application/pdf`, binario.
  - `Content-Disposition: attachment; filename="parcial-<periodo>-<carrera>-v<version>-<aaaammddThhmmssZ>.pdf"`. El momento del envío distingue los envíos de la misma versión.
  - `ETag`: el SHA-256, entre comillas.
  - `Cache-Control: no-store`.
- **404**: `COMUN_RECURSO_NO_ENCONTRADO`, si el envío no es de ese periodo o no tiene el PDF `GENERADA`.
- **500**: `FIRMA_ARCHIVO_NO_DISPONIBLE`, si falta el archivo o su SHA-256 no es el registrado (FR-017).
- No deja entrada en la bitácora (FR-018).

## `generarPdfDelParcial` · `POST /api/firma/periodos/{periodo}/parciales/pdf/{envio}/generacion`

- **Permiso**: `x-mdd-permiso: OFERTA:APROBACION`. Con alcance propio, solo de su carrera; si no, 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`.
- **Sin cuerpo.**
- **200**: `PdfDelParcial`.
  - Con el PDF `GENERADA` o `EN_CURSO`, lo devuelve sin cambiar nada (FR-008).
  - Con `FALLIDA`, lo genera en la misma petición y lo devuelve `GENERADA`.
- **404**: `COMUN_RECURSO_NO_ENCONTRADO`, si el envío no es de ese periodo o no tiene generación. Los envíos anteriores a la historia no la tienen (aclaración 4).
- **409**:
  - `FIRMA_GENERACION_FALLIDA` (ya existe): volvió a fallar. El motivo va en `detalles.motivo`, y el estado queda `FALLIDA`;
  - `FIRMA_PARCIAL_CAMBIADO` (nuevo): el parcial ya no tiene la versión o el hash del envío.

## `contratos/comun/errores.md`

Un código nuevo, con las 8 columnas de la tabla:

| Código | Estado | Título | Descripción | Causa | Clasificación | Acción | Descripción técnica |
|---|---|---|---|---|---|---|---|
| `FIRMA_PARCIAL_CAMBIADO` | 409 | El parcial cambió | El parcial cambió después de este envío y ya no se puede generar su PDF. Envía el parcial otra vez para tener el PDF de lo que tiene ahora. | «Generar el PDF» de un envío cuyo parcial fue devuelto y modificado después: la versión o el hash actuales no son los del envío (F09-H01, FR-013). | Negocio | Enviar el parcial otra vez; el envío nuevo genera su PDF. | `ParcialCambiado`, de `PdfDelParcialServicio`; lo traduce `ErroresFirma`. El mismo motivo queda en la generación del envío. |

`FIRMA_GENERACION_FALLIDA` cambia su descripción a «El PDF no se pudo generar. Corrige lo que dice el detalle y vuelve a intentarlo.», y su causa suma el PDF del parcial: ahora vale para los dos documentos.

## La bitácora

- **Acción nueva:** `PDF_DEL_PARCIAL_GENERADO` (cumple `^[A-Z][A-Z_]{2,39}$`).
  - **Entidad:** `pdf_parcial`, con el envío como identificador.
  - **Detalle:** `periodo`, `carrera`, `version`, `hashParcial` y `sha256`.
- **Quien:** el usuario que envió (generación automática) o el que pidió «Generar el PDF».
