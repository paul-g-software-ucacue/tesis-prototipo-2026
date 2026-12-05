# Data Model: Devolver el consolidado desde la revisión con observación

Solo cambia Validación OCS. Generación no cambia su esquema ni su modelo (research §1).

## Dominio (Validación OCS)

### `TipoDeTransicion` (enum)

- Suma `DEVOLUCION_DE_REVISION`: de EN_REVISION_VRA a EN_CONSOLIDACION, sin carrera, con una observación.

### `Transicion` (record)

- Suma el componente `observacionDeRevision: Optional<Observacion>`.
- **Invariante:** presente si y solo si `tipo == DEVOLUCION_DE_REVISION`. Con ese tipo, además: `desde == EN_REVISION_VRA`, `hacia == EN_CONSOLIDACION`, sin carrera y `observaciones` vacío.
- Los constructores de los demás tipos lo dejan vacío.

### `Observacion` (sin cambios)

- Texto de 10 a 500 caracteres sin los espacios de los extremos (FR-006). La misma de D-98 y D-105.

### `ProcesoAprobacion` (agregado)

| Miembro | Qué hace |
|---|---|
| `validarDevolucionDeRevision(Solicitante quien)` | Sin cambiar nada. Exige, en orden: el rol de EN_REVISION_VRA; el estado EN_REVISION_VRA; que EN_REVISION_VRA admita devolución y EN_CONSOLIDACION esté activa; sin rechazo pendiente (research §3). |
| `devolverDeRevision(quien, observacion, version, hash, ahora)` | Vuelve a validar, pasa `estado` a EN_CONSOLIDACION y agrega una `Transicion` `DEVOLUCION_DE_REVISION`. Los parciales no cambian. Devuelve la transición. |
| `devolucionDeRevisionVigente()` | La última `DEVOLUCION_DE_REVISION`, si después ninguna transición llegó a EN_REVISION_VRA. |
| `acciones(quien)` | En EN_REVISION_VRA, con el rol y sin rechazo pendiente, suma `DEVOLVER_CONSOLIDADO` si la devolución se admite. |
| `destinoDe(transicion)` | `DEVOLUCION_DE_REVISION` → el rol de EN_CONSOLIDACION, sin carrera. |

**Excepciones nuevas** (las traduce `ErroresValidacionocs`):

| Excepción | Código | HTTP |
|---|---|---|
| `DevolucionFueraDeLaRevision` | `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION` | 409 |
| `RevisionSinDevolucion` | `VALIDACIONOCS_REVISION_SIN_DEVOLUCION` | 409 |

Se reusan `RolDeOtraEtapa` (403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`), `RequiereVersionNueva` (409) y la de la observación inválida (400 `VALIDACIONOCS_OBSERVACION_INVALIDA`).

### `AccionDelProceso` (enum)

- Suma `DEVOLVER_CONSOLIDADO`.

### `MensajesDeTransicion`

- `DEVOLUCION_DE_REVISION` → título «El consolidado de {periodo} volvió a {nombre de EN_CONSOLIDACION}», cuerpo «Observación: «{texto}»», enlace de EN_CONSOLIDACION.

### Transiciones de estado

```text
EN_REVISION_VRA ──devolverDeRevision (rol de EN_REVISION_VRA, observación)──▶ EN_CONSOLIDACION
EN_CONSOLIDACION ──enviarARevision (D-97, MD-07)──▶ EN_REVISION_VRA   (la observación deja de estar vigente)
```

## Persistencia (Validación OCS)

### `V11__devolucion_de_revision.sql`

- `transicion.tipo` pasa de `varchar(20)` a `varchar(30)`: `'DEVOLUCION_DE_REVISION'` tiene 22 caracteres (como en V5).
- `transicion_tipo_check` suma `'DEVOLUCION_DE_REVISION'`, con el nombre que le dio V4.
- La tabla nueva, solo de inserción (principio VII):

| Columna | Tipo | Regla |
|---|---|---|
| `transicion_id` | `uuid` | PK, `references transicion (id) on delete cascade` |
| `observacion` | `varchar(500)` | `not null`, `check (length(btrim(observacion)) between 10 and 500)` |

- `RepositorioProcesoJdbc` la escribe al guardar la transición y la lee al cargar el proceso, como `rechazo_en_firma` y `reforma`.

## Bitácora

- Una entrada `DISTRIBUTIVO_DEVUELTO` por devolución (D-95): el detalle `{version, hash, observacion}`, antes `{estado: EN_REVISION_VRA}` y después `{estado: EN_CONSOLIDACION}`.

## Vista (contrato)

- `EstadoDelFlujo.devolucionDeRevision` (opcional) `{por, en, observacion}`, de `devolucionDeRevisionVigente()`.
- `TransicionDelFlujo.observacion` (opcional), en `DEVOLUCION_DE_REVISION`; `tipo` suma el valor.
- `AccionDelFlujo` suma `DEVOLVER_CONSOLIDADO`.
