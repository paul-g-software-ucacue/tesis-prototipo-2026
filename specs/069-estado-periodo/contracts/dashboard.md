# Contrato: Dashboard · estado del periodo

Cambios en `contratos/dashboard/openapi.yaml`. La sesión (`/api/dashboard/sesion`) se queda.

## `GET /api/dashboard/periodos/{periodo}/estado`

- **operationId:** `consultarEstadoDelPeriodo`
- **Tag:** `EstadoDelPeriodo`
- **x-mdd-permiso:** `DISTRIBUTIVO:LECTURA`. Además, sobre toda la institución: con alcance PROPIO responde 403 (research §3).
- **Parámetro `periodo`:** `^[A-Za-z0-9._-]{1,20}$`, como en los demás contratos.
- **Sin bitácora** (FR-010).

| Respuesta | Cuándo |
|---|---|
| 200 `EstadoDelPeriodo` | Siempre que el usuario pueda abrirla, aunque fallen procesos (FR-008). |
| 400 `SolicitudInvalida` | El periodo no cumple el patrón. |
| 401 `NoAutenticado` | Sin token o con uno inválido. |
| 403 `AccesoNoAutorizado` | Sin `DISTRIBUTIVO:LECTURA`, o solo sobre lo propio. |
| 500 `ErrorInterno` | Un error no previsto del propio Dashboard. |

No hay 404: un periodo sin distributivo, o que no existe, responde `creado: false`. La SPA solo ofrece los periodos que lista Académico.

No hay 502 ni 504: una falla de otro proceso va en `seccionesSinCargar`.

## Esquemas

```yaml
EstadoDelPeriodo:
  type: object
  additionalProperties: false
  required: [periodo, consultadoEn, creado, seccionesSinCargar]
  properties:
    periodo: { type: string, pattern: '^[A-Za-z0-9._-]{1,20}$' }
    consultadoEn: { type: string, format: date-time }
    creado:
      type: boolean
      description: Falso si el periodo no tiene distributivo; entonces no hay más secciones.
    distributivo: { $ref: DistributivoDelPeriodo }
    firmas: { $ref: FirmasDelPeriodo }
    inconsistencias: { $ref: InconsistenciasAbiertas }
    seccionesSinCargar:
      type: array
      uniqueItems: true
      items: { type: string, enum: [FLUJO, FIRMAS, INCONSISTENCIAS] }

DistributivoDelPeriodo:
  required: [etapa, nombreDeEtapa, version, parciales]
  properties:
    etapa: { type: string }            # el TipoDeEtapa de Aprobación
    nombreDeEtapa: { type: string }
    version: { type: integer, minimum: 1 }
    plazo:                             # falta en PUBLICADO
      required: [fechaLimite, estado]
      properties:
        fechaLimite: { type: string, format: date }
        estado: { type: string, enum: [A_TIEMPO, VENCE_HOY, VENCIDO] }
    parciales:
      type: array
      items:
        required: [carrera, nombre, estado]
        properties:
          carrera: { type: string }
          nombre: { type: string }      # el código si no se pudo leer el nombre
          estado: { type: string, enum: [EN_ELABORACION, ENVIADO, DEVUELTO] }
    rechazoEnFirma:
      required: [orden, rol, por, en, versionAnulada]
      properties:
        orden: { type: integer, minimum: 1 }
        rol: { type: string }
        por: { type: string }
        en: { type: string, format: date-time }
        versionAnulada: { type: integer, minimum: 1 }
        versionNueva: { type: integer, minimum: 2 }
    publicacion:
      required: [version, en]
      properties:
        version: { type: integer, minimum: 1 }
        en: { type: string, format: date-time }
    reforma:                           # la reforma en curso (D-113)
      required: [versionPublicada, version, iniciadaEn]
      properties:
        versionPublicada: { type: integer, minimum: 1 }
        version: { type: integer, minimum: 1 }
        iniciadaEn: { type: string, format: date-time }

FirmasDelPeriodo:
  required: [documento, anulado, cadena, pendientes]
  properties:
    documento: { type: string, enum: [SIN_GENERAR, EN_CURSO, FALLIDA, GENERADO] }
    version: { type: integer, minimum: 1 }
    anulado: { type: boolean }
    pendientes: { type: integer, minimum: 0, description: En turno más pendientes. }
    cadena:
      type: array
      maxItems: 10
      items:
        required: [orden, rotulo, estado]
        properties:
          orden: { type: integer, minimum: 1 }
          rotulo: { type: string, maxLength: 60 }
          firmante: { type: string, maxLength: 200 }
          estado: { type: string, enum: [FIRMADO, EN_TURNO, PENDIENTE, RECHAZADO] }
          firmadoEn: { type: string, format: date-time }

InconsistenciasAbiertas:
  required: [version, duras, blandas, total]
  properties:
    version: { type: integer, minimum: 1 }
    duras: { type: integer, minimum: 0 }
    blandas: { type: integer, minimum: 0, description: Blandas sin justificar. }
    total: { type: integer, minimum: 0 }
```

Todos los objetos llevan `additionalProperties: false`, como el resto de los contratos. El YAML de arriba los abrevia.

## Pruebas del contrato (`EstadoDelPeriodoContratoTest`)

Con `swagger-request-validator` y tokens con reclamos reales (`TokensDePrueba`):

- **200 por rol:** con el Vicerrector, el Rector, Secretaría general, un miembro del OCS, el Responsable de consolidación y el Administrador.
- **403:** con el Coordinador de carrera (`DISTRIBUTIVO:LECTURA:PROPIO`), el Gestor de unidad, Talento Humano y el Docente.
- **401** sin token, y **400** con un periodo inválido.
- **Las secciones:** sin distributivo, `creado: false` y nada más; con cada proceso fallando, su sección en `seccionesSinCargar` y las demás presentes.
