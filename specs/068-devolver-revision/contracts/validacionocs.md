# Contrato: Validación OCS

Cambios en `contratos/validacionocs/openapi.yaml` y `contratos/comun/errores.md`, antes del código (principio IV).

## Operación nueva

### `POST /api/validacionocs/periodos/{periodo}/devolucion-de-revision` · `devolverDesdeLaRevision`

- **Tag:** Aprobacion · **`x-mdd-permiso`:** `DISTRIBUTIVO:APROBACION` (D-16). En el dominio, además, el rol de EN_REVISION_VRA en la configuración del distributivo, por defecto el Vicerrector académico.
- **Descripción:** devuelve el distributivo de EN_REVISION_VRA a EN_CONSOLIDACION con una observación (RF-34, RF-36, D-129). No crea una versión nueva y los parciales siguen enviados. Notifica al rol de EN_CONSOLIDACION.
- **Cuerpo** `SolicitudDeDevolucionDeRevision` (`additionalProperties: false`, `required: [observacion]`):
  - `observacion`: `string`, `minLength: 10`, `maxLength: 500`. El servidor la recorta antes de medirla.

| Respuesta | Cuándo |
|---|---|
| `200` `EstadoDelFlujo` | Devuelto: `etapa` es EN_CONSOLIDACION y `devolucionDeRevision` trae la observación. |
| `400` | `VALIDACIONOCS_OBSERVACION_INVALIDA` (falta, o sin los espacios de los extremos tiene menos de 10 o más de 500 caracteres) o `COMUN_SOLICITUD_INVALIDA`. |
| `401` | Sin sesión. |
| `403` | `SEGURIDAD_ACCESO_NO_AUTORIZADO`: sin el permiso o sin el rol de la etapa. |
| `404` | `VALIDACIONOCS_PERIODO_NO_ENCONTRADO` o `VALIDACIONOCS_SIN_DISTRIBUTIVO`. |
| `409` | `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION`, `VALIDACIONOCS_REVISION_SIN_DEVOLUCION`, `VALIDACIONOCS_REQUIERE_VERSION_NUEVA` o `VALIDACIONOCS_PERIODO_CERRADO`. |
| `500`, `502`, `504` | Las comunes. |

## Esquemas que cambian

- `EstadoDelFlujo.devolucionDeRevision` (opcional), esquema nuevo `DevolucionDeRevisionDelFlujo` (`additionalProperties: false`, `required: [por, en, observacion]`):
  - `por`: `string`, quién devolvió.
  - `en`: `string`, `date-time`.
  - `observacion`: `string`, `maxLength: 500`.
  - Descripción: la última devolución desde la revisión, desde que se hace hasta que el distributivo vuelve a EN_REVISION_VRA. La ve todo el que lee el estado del flujo.
- `TransicionDelFlujo.tipo`: suma `DEVOLUCION_DE_REVISION`.
- `TransicionDelFlujo.observacion` (opcional): `string`, `maxLength: 500`; solo en `DEVOLUCION_DE_REVISION`.
- `AccionDelFlujo`: suma `DEVOLVER_CONSOLIDADO`.

## Catálogo de errores (`contratos/comun/errores.md`)

Las 8 columnas (principio XIII), con mensajes en «tú»:

| Código | HTTP | Título | Mensaje | Cuándo | Tipo | Campo | Origen |
|---|---|---|---|---|---|---|---|
| `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION` | 409 | Fuera de la revisión | El distributivo no está en revisión del Vicerrectorado: no se puede devolver desde ahí. | Devolver desde la revisión con el distributivo fuera de EN_REVISION_VRA, también la segunda de dos operaciones simultáneas (F11-H02, D-129). | Negocio | — | `DevolucionFueraDeLaRevision`, de `ProcesoAprobacion`; lo traduce `ErroresValidacionocs`. |
| `VALIDACIONOCS_REVISION_SIN_DEVOLUCION` | 409 | Devolución desactivada | La configuración del flujo de este distributivo no admite devolver desde la revisión a la consolidación. | Devolver desde la revisión cuando EN_REVISION_VRA tiene `admite_devolucion: false` o EN_CONSOLIDACION está desactivada en la copia de la configuración (F11-H02, RF-34, D-129). | Negocio | — | `RevisionSinDevolucion`, de `ProcesoAprobacion`; lo traduce `ErroresValidacionocs`. |

Amplían su «Cuándo»:

- `VALIDACIONOCS_OBSERVACION_INVALIDA`: suma «o devolver desde la revisión con una observación así (F11-H02)». Su mensaje pasa a «La observación de una devolución tiene de 10 a 500 caracteres.».
- `VALIDACIONOCS_REQUIERE_VERSION_NUEVA`: suma «o devolver desde la revisión con un rechazo en firma pendiente (F11-H02)».

## Notificación (evento `validacionocs.NotificacionesSolicitadas`)

- Sin cambios en el esquema del evento. Una devolución desde la revisión produce un mensaje con destino `{rol de EN_CONSOLIDACION, sin carrera}`, el título y el cuerpo de [data-model.md](../data-model.md) y el enlace de «Consolidado del periodo».
