# Data Model: Generar el PDF del parcial al enviarlo

## Esquema `firma` (`V8__pdf_del_parcial.sql`)

### `generacion_pdf_parcial` (tabla nueva)

El estado de la generación del PDF de un envío. Una fila por envío; cambia de estado (no es de solo inserción, como `generacion_documento`).

| Columna | Tipo | Regla |
|---|---|---|
| `envio` | `uuid` | Llave primaria: el `id` de la transición `ENVIO_PARCIAL` de Validación OCS. Sin llave foránea: es de otro módulo (principio V). |
| `periodo` | `varchar(20)` | Con el patrón de los periodos. |
| `carrera` | `varchar(20)` | Con el patrón `^[0-9A-Z_-]{1,20}$`. |
| `version` | `integer` | `>= 1`. |
| `hash_parcial` | `char(64)` | El de la transición, en hexadecimal en minúsculas. |
| `enviado_por` | `varchar(64)` | El usuario que envió. |
| `enviado_en` | `timestamptz` | El momento de la transición. |
| `estado` | `varchar(20)` | `EN_CURSO`, `FALLIDA` o `GENERADA`. |
| `motivo` | `varchar(200)` | Solo con `FALLIDA`: `(estado = 'FALLIDA') = (motivo is not null)`. |
| `pedida_por` | `varchar(64)` | Quien la pidió por última vez: el que envió o el que reintenta. |
| `actualizada_en` | `timestamptz` | El último cambio de estado. |

Índice: `(periodo, carrera, enviado_en)`, para la lista del periodo.

### `pdf_parcial` (tabla nueva, solo de inserción)

El PDF registrado. El archivo está fuera de la base, en `documentos/` del volumen (D-88), nombrado por su SHA-256.

| Columna | Tipo | Regla |
|---|---|---|
| `envio` | `uuid` | Llave primaria y llave foránea a `generacion_pdf_parcial`: a lo sumo un PDF por envío (FR-008). |
| `periodo`, `carrera`, `version`, `hash_parcial` | | Los del envío, copiados para que el registro se lea solo (FR-007). |
| `sha256` | `char(64)` | La huella del archivo. |
| `archivo` | `varchar(80)` | `<sha256>.pdf`. |
| `tamano` | `integer` | `> 0`. |
| `paginas` | `integer` | `> 0`. |
| `generado_en` | `timestamptz` | |

Sin `update` ni `delete` en el código (principio VII). Los scripts de prueba borran las filas que crean.

## Esquema `validacionocs` (`V10__pdf_del_parcial.sql`)

### `transicion` (cambia)

- Suma `con_pdf boolean not null default false`. Las transiciones que ya existen quedan en `false`: sus envíos no tienen PDF (aclaración 4).
- Suma la restricción `not con_pdf or tipo = 'ENVIO_PARCIAL'`.
- Desde esta historia, cada `ENVIO_PARCIAL` se inserta con `con_pdf = true`.

La tabla sigue siendo de solo inserción: la columna se suma una vez y no se actualiza.

## Firma, dominio

- **`EnvioDelParcial`** (record, nuevo, del dominio): `envio` (UUID), `periodo`, `carrera`, `version`, `hashParcial`, `enviadoPor` y `enviadoEn`. Exige todo; el hash con 64 caracteres hexadecimales.
- **`GeneracionDelPdfDelParcial`** (nuevo): el envío, el estado, el motivo, quién la pidió y cuándo cambió.
  - **Estados:** `EN_CURSO`, `FALLIDA` y `GENERADA`, con las transiciones de abajo.
  - `puedeEmpezar()`: si no existe, o si está `EN_CURSO` o `FALLIDA`; no con `GENERADA`. Así, un aviso que el registro de publicaciones repite después de una caída retoma una generación que quedó `EN_CURSO` (ADR-018), como en `DocumentoFirmableServicio`.
  - `puedeReintentar()`: solo con `FALLIDA`. «Generar el PDF» con `EN_CURSO` no compite con la generación automática.
- **`PdfDelParcial`** (record, nuevo): el envío, el SHA-256, el archivo, el tamaño, las páginas y el momento.
- **`ParcialCambiado`** (excepción, nueva): el contenido actual del parcial no tiene la versión o el hash del envío. Código `FIRMA_PARCIAL_CAMBIADO`.

### Transiciones de `GeneracionDelPdfDelParcial`

```text
(no existe) ──preparar──────────────────────▶ EN_CURSO
EN_CURSO    ──PDF registrado─────────────────▶ GENERADA   (final)
EN_CURSO    ──falla──────────────────────────▶ FALLIDA
EN_CURSO    ──preparar repetido──────────────▶ EN_CURSO   (vuelve a generar)
FALLIDA     ──preparar o «Generar el PDF»────▶ EN_CURSO
```

- `preparar` con `GENERADA`: no cambia nada (FR-008). Con `EN_CURSO` (una caída a mitad de camino) o `FALLIDA`: vuelve a generar.
- «Generar el PDF» con `GENERADA` o `EN_CURSO`: no cambia nada y devuelve el estado. Con `FALLIDA`: vuelve a generar.
- Si dos generaciones del mismo envío corren a la vez, las dos pueden llegar al paso 3. Ahí, con la fila bloqueada, la segunda ve `GENERADA` y no registra nada: ni otra fila ni otra entrada en la bitácora. Su archivo, si quedó en el almacén, no lo referencia nadie.
- La falla guarda el motivo y no se relanza en el oyente. En el reintento, la falla responde 409.

## Firma, puertos

- **`PrepararPdfDelParcial`** (entrada, API publicada para Validación OCS): `preparar(SolicitudDePdfDelParcial)`. Es idempotente por el envío.
- **`SolicitudDePdfDelParcial`** (record de `puertos.entrada`, nuevo): los mismos datos que `EnvioDelParcial`. Validación OCS solo conoce este tipo y no importa el dominio de Firma (principio V), como con `SolicitudDeDocumento`. El servicio lo traduce a `EnvioDelParcial`.
- **`PdfsDeLosParciales`** (entrada, para el controlador):
  - `consultar(periodo, alcance)`: la lista de `EstadoDelPdfDelParcial`. Con el alcance de carrera, solo la suya;
  - `archivo(periodo, envio, alcance)`: los bytes y el nombre;
  - `generar(periodo, envio, alcance, quien)`.
- **`EstadoDelPdfDelParcial`** (record): los datos del envío, el estado, el motivo, y con `GENERADA` el SHA-256, el tamaño y las páginas.
- **`ContenidoDelParcialParaPdf`** (salida): `contenido(periodo, carrera)`. Lo implementa `ContenidoDeParcialDesdeGeneracion`, que llama a la interfaz publicada de Generación.
- **`RepositorioPdfsDelParcial`** (salida):
  - `crearSiNoExiste(envio)` (`insert … on conflict (envio) do nothing`), antes de bloquear: `select … for update` no bloquea una fila que todavía no existe;
  - `bloquear(envio)` (`select … for update`);
  - `guardarGeneracion`;
  - `registrar(PdfDelParcial)`;
  - `delPeriodo(periodo, carrera?)`;
  - `pdf(envio)`.
- **Sin cambios, reutilizados:**
  - `AlmacenDeDocumentos`;
  - `GeneradorDePdf`, que suma `generarParcial(ContenidoDelPdfDelParcial)`;
  - `RegistroDeCambios`, con la acción `PDF_DEL_PARCIAL_GENERADO`;
  - `Transaccion`.

## Firma, aplicación

- **`PdfDelParcialServicio`** (nuevo), en los tres pasos de `DocumentoFirmableServicio`:
  1. **En una transacción:** crea la generación si no existe y la bloquea. Con `GENERADA`, termina. Si no, la deja `EN_CURSO`.
  2. **Fuera de la transacción** (D-83):
     - lee el contenido de Generación;
     - comprueba la versión y el hash contra el envío (si no coinciden, `ParcialCambiado`);
     - genera el PDF y lo guarda en el almacén.
  3. **En otra transacción, con la generación bloqueada otra vez:** si ya está `GENERADA` porque otra generación llegó antes, no registra nada. Si no, registra `pdf_parcial`, escribe la bitácora y marca `GENERADA`.
  - Cualquier falla del paso 2 deja `FALLIDA` con un motivo de hasta 200 caracteres, sin datos personales.

## Generación, interfaz publicada

- **`ContenidoDeParcial`** (puerto de entrada, nuevo): `contenido(periodo, carrera)`. Solo lee y llama a Datos: no se usa dentro de una transacción.
  - Lanza `DistributivoNoEncontrado` si el periodo no tiene distributivo.
- **`ParcialParaElPdf`** (record, nuevo):
  - `periodo`, `carrera`, `nombreCarrera` y `version`;
  - `hash`: el de `ContenidoDelParcial.de` para la versión vigente;
  - `paralelos` y `horas` (por componente);
  - `docentes[]`: `identificacion`, `nombre`, `asignaturas[]` (código, nombre, paralelo, horas y la justificación con su tipo y su texto, si la propuesta la tiene), `actividades[]` (nombre, componente, proyecto y horas) y `horas`.
  - Los datos de los docentes son los mismos que ya publica `ContenidoDeLaVersion`, sin contacto ni contrato (principio IX).
- **`ContenidoDeParcialServicio`** (nuevo): arma el record con la versión vigente, la oferta, los nombres de Datos y `CargaHoraria.calcular` sobre las asignaciones de la carrera.

## Validación OCS

- **`AvisoDeParcialEnviado`** (puerto de salida, nuevo): `avisar(ParcialEnviado)`, con el `id` de la transición, el periodo, la carrera, la versión, el hash, quién y cuándo.
  - Lo implementa `AvisoDeParcialEnviadoSpring` (`ApplicationEventPublisher`), dentro de la transacción del envío.
- **`PreparacionDelPdfDelParcial`** (oyente, nuevo, `@ApplicationModuleListener`): llama a `PrepararPdfDelParcial.preparar`.
- **`FlujoDelDistributivoServicio.enviar`** (cambia): registra la transición con `con_pdf = true` y avisa. Lo mismo al completar un envío `pendienteDeConfirmar`.
- **`ParcialDelFlujo`** (cambia): suma `ultimoEnvio` (esquema `UltimoEnvio`): el `id` del último envío y `conPdf`.
