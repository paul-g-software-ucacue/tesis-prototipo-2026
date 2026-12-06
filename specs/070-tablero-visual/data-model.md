# Data Model: Tablero visual del distributivo (historia 1)

Nada se guarda: no hay tablas ni migraciones nuevas. Son modelos de lectura.

## Validación OCS (dueño de los tramos y los eventos)

### RecorridoDelProceso (dominio, nuevo)

Se arma con el `ProcesoAprobacion` del periodo: sus transiciones, las etapas de su configuración y la hora de la consulta.

| Campo | Tipo | Regla |
|---|---|---|
| `periodo` | texto | el del proceso |
| `etapas` | lista de `EtapaDelRecorrido` (`etapa`, `nombre`, `plazoDias` opcional) | las activas de la copia de la configuración del proceso, en orden; PUBLICADO sin plazo. Para mostrar las etapas que faltan (ajuste del 2026-12-05, a pedido del autor) |
| `tramos` | lista de `TramoDeEtapa` | en orden de llegada; solo el último puede estar en curso |
| `eventos` | lista de `EventoDelRecorrido` | en orden de `momento`; el mismo número que las transiciones del proceso |

### TramoDeEtapa

| Campo | Tipo | Regla |
|---|---|---|
| `etapa` | `TipoDeEtapa` | — |
| `nombreDeEtapa` | texto | el de la configuración |
| `version` | entero ≥ 1 | la versión con la que llegó |
| `llegada` | instante | la transición que llevó a esta etapa; la primera, la creación del distributivo |
| `salida` | instante, opcional | la transición siguiente; falta en el tramo actual |
| `plazo` | `Plazo`, opcional | falta en PUBLICADO |
| `situacion` | `EstadoDelPlazo` + días | `Plazo.en(día de salida)` si está cerrado, `Plazo.en(hoy)` si está en curso |

Una etapa puede tener más de un tramo: una devolución desde la revisión (D-129) vuelve a EN_CONSOLIDACION, y un rechazo en firma (D-106) vuelve a EN_REVISION_VRA con la versión nueva.

### EventoDelRecorrido

| Campo | Tipo | Regla |
|---|---|---|
| `tipo` | `TipoDeTransicion` | ENVIO_PARCIAL, PASO_DE_ETAPA, DEVOLUCION, RECHAZO_EN_FIRMA, VERSION_NUEVA, REFORMA o DEVOLUCION_DE_REVISION |
| `desde`, `hacia` | `TipoDeEtapa` | — |
| `carrera` | texto, opcional | en los envíos y devoluciones de parciales |
| `version` | entero ≥ 1 | — |
| `quien` | texto | la cuenta, o «sistema» |
| `rol` | texto, opcional | el rol con el que actuó, según la configuración del proceso (research §2); falta si fue el sistema |
| `momento` | instante | — |
| `observacion` | texto, opcional | la de una devolución, una devolución desde la revisión o un rechazo en firma |

## Usuarios

### NombreDeUsuario (respuesta interna, nueva)

| Campo | Tipo | Regla |
|---|---|---|
| `usuario` | texto | la cuenta pedida |
| `nombre` | texto | el nombre que guarda Usuarios |

## Firma (ampliación)

`PasoDeLaVersion` suma tres campos opcionales: `rotulo` (de 1 a 60), `firmante` (hasta 200, el nombre impreso en el PDF) y `firmadoEn` (solo con FIRMADO).

## Académico (ampliación)

`NombreDeCarrera` suma dos campos opcionales: `sede` (el código de la unidad orgánica) y `nombreDeSede`.

## Dashboard

### RecorridoDelPeriodo (dominio, nuevo)

| Campo | Tipo | Regla |
|---|---|---|
| `periodo` | texto | — |
| `consultadoEn` | instante | — |
| `creado` | booleano | falso: sin tramos, eventos, firmas ni secciones |
| `carreras` | lista de `CarreraDelRecorrido` | código, nombre (o el código si no se pudo leer) y sede opcional |
| `etapas` | lista de `EtapaDelRecorrido` | copia de las de Validación OCS; vacía sin distributivo y con RECORRIDO sin cargar |
| `tramos` | lista de `Tramo` | copia de los de Validación OCS |
| `eventos` | lista de `Evento` | con `quien` como cuenta y `nombre` (o la cuenta si no se pudo leer; «Sistema» para el sistema) |
| `firmas` | lista de `FirmasDeVersion` | una por versión que llegó a firma: `version`, `anulada`, `rechazada` y sus pasos (orden, rótulo, estado, firmante, firmadoEn) |
| `seccionesSinCargar` | conjunto de `SeccionDelRecorrido` | RECORRIDO o FIRMAS. Una sección está aquí o tiene datos, nunca las dos; con RECORRIDO no hay tramos, eventos ni firmas |

**Invariantes** (probadas en `RecorridoDelPeriodoTest`):
- con `creado` en falso, todo vacío y sin secciones;
- los tramos en orden de llegada y como mucho uno sin salida, el último;
- las versiones de las firmas son las de algún evento que llegó a CONGELADO_EN_FIRMA.

## SPA

- **Filtros** (`/tablero?periodo=&unidad=&carrera=`): el periodo con el criterio de las demás pantallas; la unidad y la carrera, opcionales, deben existir en las carreras de la respuesta.
- **Estado de la lectura:** cargando, con datos, sin distributivo, una sección sin cargar o un error de la consulta entera.

## Historia 2: el avance por carrera (D-133)

### Generación: `InconsistenciasPorCarrera` (dominio, nuevo)

- `numero` (int): la versión evaluada.
- `carreras` (lista de `DeCarrera`): de la que tiene más abiertas a la que tiene menos; «Sin carrera» al final.
- `DeCarrera`: `carrera` (opcional; vacío es «Sin carrera»), `duras`, `blandas` (abiertas) y `justificadas` (blandas justificadas), todas ≥ 0.
- **Regla de reparto (D-133):** paralelo → la carrera del paralelo (por la oferta); carrera → esa carrera; docente → su carrera si sus clases propuestas son de una sola, si no «Sin carrera»; periodo → «Sin carrera». Cada inconsistencia va a una sola fila, así que la suma de duras y blandas es la del panel.
- Se calcula con la misma evaluación del panel (`ConsultarPanelServicio`), sin guardar nada.

### Dashboard: `AvanceDelPeriodo` (dominio, nuevo)

- `periodo`, `consultadoEn`, `creado`.
- `parciales` (lista de `ParcialDeCarrera`, con el código como nombre), de Aprobación.
- `inconsistencias` (opcional `InconsistenciasPorCarrera`: `version` ≥ 1 y sus `DeCarrera`), de Generación.
- `seccionesSinCargar` (`PARCIALES`, `INCONSISTENCIAS`).
- **Invariantes:** sin distributivo, nada más; una sección sin cargar no tiene datos; con distributivo, las inconsistencias o su aviso (si Generación dice que no hay distributivo cuando el flujo dice que sí, se marca sin cargar para no dibujar ceros que no son).

### SPA (`pantallas/tablero/avance.ts`)

Con las carreras que dejan ver los filtros: los parciales por estado; los envíos por día (con los reenvíos) desde la llegada al primer borrador; la puntualidad del primer envío de cada carrera frente a la fecha límite del primer borrador, en seis rangos («3 días o más antes» … «Sin enviar»); las devoluciones por carrera con su observación; las inconsistencias de cada carrera, con «Sin carrera» solo sin filtros.
