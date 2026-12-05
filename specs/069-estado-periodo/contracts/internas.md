# Contratos: rutas internas nuevas (ADR-023)

Las tres rutas siguen las mismas reglas:
- solo con el token de proceso (rol `PROCESO`), por `/interno/**`; el API Gateway no las enruta;
- tag `Interno`, sin `x-mdd-permiso`;
- el periodo con el patrón de siempre, `^[A-Za-z0-9._-]{1,20}$`;
- 400, 401, 403 y 500 con las respuestas comunes;
- todas son de solo lectura, sin bitácora, y todos sus objetos llevan `additionalProperties: false`.

## Validación OCS · `GET /interno/validacionocs/periodos/{periodo}/flujo`

- **operationId:** `consultarFlujoParaElEstadoDelPeriodo`
- **Qué hace:** usa `ConsultarFlujo.flujo` con un solicitante sin roles. Lo usa el Dashboard (F02-H03, D-130).
- **200** `FlujoParaElEstadoDelPeriodo`.
- **404** si el periodo no tiene distributivo (`VALIDACIONOCS_SIN_DISTRIBUTIVO`, el código que ya existe).

```yaml
FlujoParaElEstadoDelPeriodo:
  required: [periodo, etapa, nombreDeEtapa, version, parciales]
  properties:
    periodo, etapa ($ref TipoDeEtapa), nombreDeEtapa, version
    plazo: { $ref: PlazoDeLaEtapa }                 # el mismo esquema público, sin cambios
    parciales:
      items:
        required: [carrera, estado]
        properties:
          carrera: { pattern: '^[0-9A-Z_-]{1,20}$' }
          estado: { enum: [EN_ELABORACION, ENVIADO, DEVUELTO] }
    rechazoEnFirma:
      required: [orden, rol, por, en, versionAnulada]   # sin la observación
      properties: orden, rol, por, en, versionAnulada, versionNueva
    publicacion:
      required: [version, en]
      properties: version, en
    reforma:                                        # sin el motivo ni quién la inició
      required: [versionPublicada, version, iniciadaEn]
      properties: versionPublicada, version, iniciadaEn
```

**Regla del estado del parcial** (research §2): `enviado` → ENVIADO; con `devolucion` → DEVUELTO; si no, EN_ELABORACION.

**Pruebas:** en `FlujoContratoTest` o en un `InternoValidacionocsContratoTest`:
- 200 con el token de proceso, en cada estado de parcial;
- 404 sin distributivo;
- 403 con un token de usuario, también el del Vicerrector.

## Firma · `GET /interno/firma/periodos/{periodo}/documento`

- **operationId:** `consultarDocumentoParaElEstadoDelPeriodo`
- **Qué hace:** usa `ConsultarDocumentoFirmable.estado` con un solicitante sin roles.
- **200** `DocumentoParaElEstadoDelPeriodo`. No hay 404: un periodo sin pedido responde SIN_GENERAR sin versión, como la ruta pública.

```yaml
DocumentoParaElEstadoDelPeriodo:
  required: [periodo, estado, anulado, cadena]
  properties:
    periodo
    version: { minimum: 1 }                           # falta si Aprobación no lo pidió
    estado: { enum: [SIN_GENERAR, EN_CURSO, FALLIDA, GENERADO] }
    anulado: { type: boolean }                        # hay `anulacion` en la respuesta pública
    cadena: { maxItems: 10, items: { $ref: PasoConEstado } }   # el esquema público, sin cambios
```

Sin el motivo del fallo: es técnico y es para quien puede regenerar el documento.

**Pruebas:** en `InternoFirmaContratoTest`:
- 200 con el token de proceso en GENERADO, con F1 firmada: F1 FIRMADO, F2 EN_TURNO y F3 PENDIENTE;
- 200 en SIN_GENERAR y FALLIDA;
- 403 con un token de usuario.

## Generación · `GET /interno/generacion/periodos/{periodo}/inconsistencias/abiertas`

- **operationId:** `consultarInconsistenciasAbiertas`
- **Qué hace:** usa `ConsultarPanel.panel` y devuelve solo la cuenta.
- **200** `InconsistenciasAbiertasDelPeriodo`.
- **404** si el periodo no existe (`GENERACION_PERIODO_NO_ENCONTRADO`).
- **409** sin versión de normativa (`GENERACION_PERIODO_SIN_ABRIR`).

```yaml
InconsistenciasAbiertasDelPeriodo:
  required: [periodo, creado]
  properties:
    periodo
    creado: { type: boolean }
    version: { minimum: 1 }                           # solo si creado
    abiertas: { $ref: TotalesDelPanel }               # solo si creado; el esquema público
```

Para el Dashboard, el 404 y el 409 son fallas: la sección va en `seccionesSinCargar`. No deberían ocurrir con un distributivo creado.

**Pruebas:** en `InternoGeneracionContratoTest`:
- 200 con las cuentas iguales a las del panel, también en BORRADOR_CARRERA;
- 200 con `creado: false`;
- 403 con un token de usuario.
