# Contrato: Validación OCS

## Evento interno `ParcialEnviado` (en el proceso)

```java
/**
 * Se registró un envío del parcial de una carrera (F09-H01, D-126). Se publica en la transacción
 * que registra la transición; lo guarda el registro de Spring Modulith (ADR-018).
 */
record ParcialEnviado(
        UUID envio, String periodo, String carrera, int version, String hash,
        String quien, Instant momento) {}
```

- `envio` es el `id` de la transición `ENVIO_PARCIAL`; `hash` es el del parcial, el mismo de la transición (D-95).
- Lo escucha el propio módulo (`PreparacionDelPdfDelParcial`) después de confirmar, y llama a `PrepararPdfDelParcial.preparar` de Firma con una `SolicitudDePdfDelParcial`.
- **Se publica en cada transición `ENVIO_PARCIAL`:**
  - el envío normal;
  - el que completa un parcial `pendienteDeConfirmar`;
  - el último parcial, que además mueve la etapa: ese camino sigue publicando también `DistributivoEnFirma` si llega a firma.
- Un envío repetido que no registra otra transición no publica nada.

## `contratos/validacionocs/openapi.yaml`

### `ParcialDelFlujo` (cambia)

Suma `ultimoEnvio`, opcional: presente si el parcial tiene al menos una transición `ENVIO_PARCIAL`.

### `UltimoEnvio` (esquema nuevo, `additionalProperties: false`)

| Campo | Tipo | Obligatorio | Nota |
|---|---|---|---|
| `id` | `string` (`uuid`) | sí | El `id` del último envío: el mismo `envio` de Firma. El nombre no es `EnvioDelParcial` para no confundirlo con el record del dominio de Firma. |
| `conPdf` | `boolean` | sí | `false` en los envíos anteriores a F09-H01 (aclaración 4). |

Las operaciones que devuelven el flujo no cambian su firma; solo suman el campo. Un cliente viejo lo ignora.
