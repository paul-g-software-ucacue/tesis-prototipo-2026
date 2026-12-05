# Data Model: Ver el estado del periodo

**Feature**: `069-estado-periodo` · **Fecha**: 2026-12-05

Ninguna tabla nueva: el Dashboard no guarda nada (research §1) y su esquema sigue vacío. Los servicios dueños tampoco cambian su esquema; solo agregan una ruta de lectura cada uno.

## Dashboard (dominio, `ec.mdd.dashboard.dominio`)

Records inmutables, sin Spring. Todos se arman en el momento de la consulta.

### `EstadoDelPeriodo`

| Campo | Tipo | Regla |
|---|---|---|
| `periodo` | String | El código consultado. |
| `consultadoEn` | Instant | La hora del servidor (FR-009). |
| `creado` | boolean | Falso si el flujo respondió 404 (sin distributivo). Si es falso, no hay `distributivo`, `firmas` ni `inconsistencias`. |
| `distributivo` | `Optional<DistributivoDelPeriodo>` | Vacío sin distributivo o con `FLUJO` sin cargar. |
| `firmas` | `Optional<FirmasDelPeriodo>` | Vacío sin distributivo o con `FIRMAS` sin cargar. |
| `inconsistencias` | `Optional<InconsistenciasAbiertas>` | Vacío sin distributivo o con `INCONSISTENCIAS` sin cargar. |
| `seccionesSinCargar` | `Set<Seccion>` | `FLUJO`, `FIRMAS`, `INCONSISTENCIAS`. Una sección está aquí o tiene datos, nunca las dos. |

**Invariantes**:
- `!creado` ⇒ los tres opcionales están vacíos y `seccionesSinCargar` también.
- Si `creado` es falso por el 404 del flujo, Firma y Generación no se consultan.
- `creado` es falso solo cuando el flujo respondió 404. Si el flujo falló, `creado` es verdadero (no se sabe lo contrario), `FLUJO` va en `seccionesSinCargar`, y Firma y Generación se muestran con lo que respondan.

### `DistributivoDelPeriodo`

| Campo | Tipo | Regla |
|---|---|---|
| `etapa` | String | El tipo de etapa (TipoDeEtapa de Aprobación). |
| `nombreDeEtapa` | String | El nombre en la configuración del distributivo. |
| `version` | int ≥ 1 | La versión vigente. |
| `plazo` | `Optional<Plazo>` | Vacío en PUBLICADO. |
| `parciales` | `List<ParcialDeCarrera>` | Por nombre de carrera. |
| `rechazoEnFirma` | `Optional<RechazoEnFirma>` | Como lo da Aprobación: desde el rechazo hasta la congelación siguiente. |
| `publicacion` | `Optional<Publicacion>` | Versión y fecha, desde que se publica. |
| `reforma` | `Optional<Reforma>` | La reforma en curso (D-113): desde que se inicia hasta que se publica su versión. |

- **`Plazo`:** `fechaLimite` (LocalDate) y `estado` (A_TIEMPO, VENCE_HOY, VENCIDO). Se copia de `PlazoDeLaEtapa` de Aprobación (D-114), sin recalcular.
- **`ParcialDeCarrera`:** `carrera` (código), `nombre` (el de Académico o, si no se pudo leer, el código) y `estado` (EN_ELABORACION, ENVIADO, DEVUELTO; research §2).
- **`RechazoEnFirma`:** `orden`, `rol`, `por`, `en`, `versionAnulada` y `versionNueva` (opcional).
- **`Publicacion`:** `version` y `en`.
- **`Reforma`:** `versionPublicada` (la que sigue vigente), `version` (la de la reforma, igual a la `version` del distributivo) y `iniciadaEn`.

Métodos derivados, para la SPA: los conteos por estado de los parciales (`parcialesPor(estado)`).

### `FirmasDelPeriodo`

| Campo | Tipo | Regla |
|---|---|---|
| `documento` | EstadoDelDocumento | SIN_GENERAR, EN_CURSO, FALLIDA, GENERADO. |
| `version` | `Optional<Integer>` | La versión del documento; vacía con SIN_GENERAR sin pedido. |
| `anulado` | boolean | Las firmas se anularon (D-106). |
| `cadena` | `List<PasoDeFirma>` | Solo con GENERADO y sin anulación; vacía si no. |

- **`PasoDeFirma`:** `orden`, `rotulo`, `firmante` (opcional), `estado` (FIRMADO, EN_TURNO, PENDIENTE, RECHAZADO) y `firmadoEn` (solo con FIRMADO).
- **`pendientes()`:** cuenta los pasos EN_TURNO más los PENDIENTE (FR-004).

**Qué muestra la sección** (la SPA, con estos datos y el `rechazoEnFirma` del distributivo):

| Condición | Se muestra |
|---|---|
| `rechazoEnFirma` presente (Aprobación lo informa desde el rechazo hasta la congelación siguiente) | El rechazo: paso, rol, quién y cuándo (FR-005, clarificación) |
| GENERADO sin anulación | La cadena y «faltan N firmas» |
| FALLIDA | «El documento no se pudo generar» |
| SIN_GENERAR o EN_CURSO | «Todavía no hay documento para firmar» o «Se está generando» |
| GENERADO con cadena vacía | «La cadena todavía no tiene firmantes» |

### `InconsistenciasAbiertas`

| Campo | Tipo | Regla |
|---|---|---|
| `version` | int ≥ 1 | La versión evaluada. |
| `duras` | int ≥ 0 | |
| `blandas` | int ≥ 0 | Blandas sin justificar. |
| `total()` | int | duras + blandas. |

Si Generación responde `creado: false` con el flujo cargado (una carrera entre las dos lecturas), la sección no se muestra, igual que sin distributivo.

## Puertos de salida del Dashboard (`ec.mdd.dashboard.puertos.salida`)

| Puerto | Método | Excepciones |
|---|---|---|
| `FlujoDelPeriodo` | `Optional<DistributivoLeido> flujo(String periodo)` (vacío = 404) | `ProcesoConError`, `ProcesoSinRespuesta` |
| `DocumentoDelPeriodo` | `FirmasDelPeriodo documento(String periodo)` | ídem |
| `InconsistenciasDelPeriodo` | `Optional<InconsistenciasAbiertas> abiertas(String periodo)` (vacío = sin distributivo) | ídem |
| `NombresDeCarreras` | `Map<String, String> nombres()` | ídem |

Los adaptadores (`…Desde…`) leen cada respuesta con su esquema (principio XIV): un campo obligatorio ausente o un valor fuera del enum es un `ProcesoConError`, como en `FirmasDesdeFirma` de Reporting.

## Rutas internas nuevas en los dueños

Sin tablas ni migraciones. Cada una traduce el resultado del caso de uso existente a su esquema interno (contracts/internas.md):

| Servicio | Caso de uso | Solicitante |
|---|---|---|
| Validación OCS | `ConsultarFlujo.flujo(periodo, quien)` | Sin roles: `acciones` vacías. |
| Firma | `ConsultarDocumentoFirmable.estado(periodo, quien)` | Sin roles. |
| Generación | `ConsultarPanel.panel(periodo)` | No aplica. |

Validación OCS deriva el estado de cada parcial (research §2). Generación devuelve solo `creado`, `version`, `duras` y `blandas` (los `abiertas` del panel).
