# Contrato del Dashboard: la carga docente del tablero

Va en `contratos/dashboard/openapi.yaml`, en el tag `Tablero`, junto a `consultarRecorridoDelPeriodo` y `consultarAvanceDelPeriodo`.

## `GET /api/dashboard/periodos/{periodo}/carga`

- **operationId:** `consultarCargaDocente` · **tag:** `Tablero` (la implementa `RecorridoDelPeriodoControlador`, porque `useTags` pide que un controlador implemente todo el tag).
- **Permiso:** `x-mdd-permiso: DISTRIBUTIVO:LECTURA`, sobre toda la institución (D-130). Con el permiso solo sobre lo propio: 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`.
- **Parámetro:** `periodo`, con el patrón común; si no lo cumple, 400 `COMUN_SOLICITUD_INVALIDA`.
- **Respuestas:** 200 `CargaDocenteDelTablero`, 400, 401, 403 y 500. Nunca 404 ni 502: sin distributivo es `creado: false`, y Generación que falla va en `seccionesSinCargar`.
- **Sin bitácora.**

## Esquemas (todos con `additionalProperties: false`)

**CargaDocenteDelTablero**
- obligatorios: `periodo`, `consultadoEn` (date-time), `creado` (boolean), `seccionesSinCargar` (array único de `SeccionDeLaCarga`);
- opcional, solo con `creado` y sin `CARGA` sin cargar: `carga` (`CargaDocente`).

**SeccionDeLaCarga:** enum `CARGA`.

**CargaDocente:** `version` (int ≥ 1), `docentes` (array de `CargaDeDocenteDelTablero`).

**CargaDeDocenteDelTablero**
- obligatorios: `nombre`, `asignadas` (number ≥ 0), `clase` (array de `{ carrera, horas }`), `noLectivas` (number ≥ 0);
- opcionales: `dedicacion` (TC | MT | TP), `horasContratadas` (int), `limite`, `faltan`, `sobran` (number ≥ 0), `carreraBase`.

## Ejemplo

```json
{
  "periodo": "2026-I", "consultadoEn": "2026-12-06T15:00:00Z", "creado": true, "seccionesSinCargar": [],
  "carga": { "version": 1, "docentes": [
    { "nombre": "PÉREZ LÓPEZ ANA", "dedicacion": "TC", "horasContratadas": 40, "limite": 40,
      "asignadas": 36, "faltan": 4, "sobran": 0, "carreraBase": "550613A01-P-0301",
      "clase": [{ "carrera": "550613A01-P-0301", "horas": 16 }, { "carrera": "550613A01-P-0302", "horas": 4 }],
      "noLectivas": 16 }
  ] }
}
```

## Pruebas

- `CargaDocenteContratoTest`: swagger-request-validator; 200 para los seis roles con el permiso sobre todo y 403 para los demás, con tokens de la matriz D-16; 400; 401.
- `ConsultarCargaDocenteServicioTest`: con distributivo; sin distributivo (`creado: false`); Generación que falla (`CARGA` sin cargar).
- `ClientesDelTableroTest` (+3): la ruta interna con el token de proceso; `creado: false`; las fallas en `FuenteNoDisponible`.
