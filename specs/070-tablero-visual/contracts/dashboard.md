# Contrato del Dashboard: el recorrido del periodo

Va en `contratos/dashboard/openapi.yaml`, junto a `consultarEstadoDelPeriodo`.

## `GET /api/dashboard/periodos/{periodo}/recorrido`

- **operationId:** `consultarRecorridoDelPeriodo` · **tag:** `EstadoDelPeriodo`
- **Permiso:** `x-mdd-permiso: DISTRIBUTIVO:LECTURA`, sobre toda la institución (`AlcanceDeCarrera.sobreTodo`, D-130). Con el permiso solo sobre lo propio: 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`.
- **Parámetro:** `periodo`, con el patrón común `^[A-Za-z0-9._-]{1,20}$`; si no lo cumple, 400 `COMUN_SOLICITUD_INVALIDA`.
- **Respuestas:** 200 `RecorridoDelPeriodo`, 400, 401, 403 y 500. Nunca 404 ni 502: un periodo sin distributivo es `creado: false`, y un proceso que falla va en `seccionesSinCargar`.
- **Sin bitácora.**

## Esquemas (todos con `additionalProperties: false`)

**RecorridoDelPeriodo**
- obligatorios: `periodo`, `consultadoEn` (date-time), `creado` (boolean), `seccionesSinCargar` (array único de `SeccionDelRecorrido`);
- opcionales, solo con `creado`: `carreras` (array de `CarreraDelRecorrido`), `etapas` (array de `EtapaDelTablero`: `etapa`, `nombre` y `plazoDias` opcional; las activas del periodo, en orden), `tramos` (array de `TramoDelRecorrido`), `eventos` (array de `EventoDelRecorrido`), `firmas` (array de `FirmasDeVersion`).

**SeccionDelRecorrido:** enum `RECORRIDO`, `FIRMAS`.

**CarreraDelRecorrido:** `codigo`, `nombre` (obligatorios); `sede`, `nombreDeSede` (opcionales).

**TramoDelRecorrido**
- obligatorios: `etapa` (string), `nombreDeEtapa`, `version` (int ≥ 1), `llegada` (date-time);
- opcionales: `salida` (date-time; falta en el actual) y `plazo`: `{ dias (int ≥ 1), fechaLimite (date), estado: A_TIEMPO | VENCE_HOY | VENCIDO, diasVencidos (int ≥ 0) }`. Falta en PUBLICADO.

**EventoDelRecorrido**
- obligatorios: `tipo` (enum de `TipoDeTransicion`), `desde`, `hacia`, `version`, `quien`, `nombre`, `momento`;
- opcionales: `carrera`, `rol`, `observacion` (hasta 500).

**FirmasDeVersion:** `version`, `anulada`, `rechazada`, `pasos` (obligatorios). Cada paso: `orden`, `estado` (FIRMADO | EN_TURNO | PENDIENTE | RECHAZADO) obligatorios; `rotulo`, `firmante`, `firmadoEn` opcionales.

## Ejemplo (el escenario de la demostración)

```json
{
  "periodo": "2026-I", "consultadoEn": "2026-12-05T21:00:00Z", "creado": true, "seccionesSinCargar": [],
  "carreras": [{ "codigo": "550613A01-P-0301", "nombre": "Desarrollo de Software", "sede": "S01", "nombreDeSede": "Matriz" }],
  "tramos": [
    { "etapa": "BORRADOR_CARRERA", "nombreDeEtapa": "Borrador de las carreras", "version": 1,
      "llegada": "2026-12-01T14:00:00Z", "salida": "2026-12-03T15:00:00Z",
      "plazo": { "dias": 10, "fechaLimite": "2026-12-11", "estado": "A_TIEMPO", "diasVencidos": 0 } },
    { "etapa": "CONGELADO_EN_FIRMA", "nombreDeEtapa": "En firma", "version": 1, "llegada": "2026-12-05T16:00:00Z",
      "plazo": { "dias": 5, "fechaLimite": "2026-12-10", "estado": "A_TIEMPO", "diasVencidos": 0 } }
  ],
  "eventos": [
    { "tipo": "ENVIO_PARCIAL", "desde": "BORRADOR_CARRERA", "hacia": "BORRADOR_CARRERA", "carrera": "550613A01-P-0301",
      "version": 1, "quien": "coordinacion.demo", "nombre": "Coordinación de carrera (demo)",
      "rol": "COORDINADOR_CARRERA", "momento": "2026-12-02T10:00:00Z" }
  ],
  "firmas": [
    { "version": 1, "anulada": false, "rechazada": false, "pasos": [
      { "orden": 1, "rotulo": "Elaborado por", "estado": "FIRMADO", "firmante": "Nombre de prueba", "firmadoEn": "2026-12-05T16:10:00Z" },
      { "orden": 2, "rotulo": "Revisado por", "estado": "EN_TURNO" },
      { "orden": 3, "rotulo": "Aprobado por", "estado": "PENDIENTE" } ] }
  ]
}
```

## `GET /api/dashboard/periodos/{periodo}/avance` (D-133)

Tag `Tablero`, `x-mdd-permiso: DISTRIBUTIVO:LECTURA` sobre toda la institución (los seis roles de D-16; los demás, 403). Pide en paralelo el flujo a Aprobación y las inconsistencias por carrera a Generación. Respuesta `AvanceDelPeriodo`: `periodo`, `consultadoEn`, `creado`, `seccionesSinCargar` (`PARCIALES`, `INCONSISTENCIAS`); con `creado`, `parciales[]` (`ParcialDeCarrera`) e `inconsistencias` (`version`, `carreras[]` como en Generación). Sin bitácora.
