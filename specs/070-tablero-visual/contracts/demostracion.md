# Contrato de la demostración: los pasos nuevos de `deploy/probar_estado_periodo.sh`

Sobre el mismo escenario del script (CONGELADO_EN_FIRMA con F1 firmada), después del paso 8 actual:

| Paso | Qué hace | Qué espera |
|---|---|---|
| 9 | `GET /api/dashboard/periodos/{otro}/recorrido` sin distributivo, como Vicerrector | 200, `creado: false` |
| 10 | El recorrido de 2026-I como Vicerrector | Los tramos BORRADOR_CARRERA, BORRADOR_UNIDADES, EN_CONSOLIDACION, EN_REVISION_VRA y CONGELADO_EN_FIRMA, en orden, solo el último sin salida; `seccionesSinCargar: []` |
| 11 | Los eventos contra `GET /api/validacionocs/periodos/{p}/flujo` | Los mismos `[tipo, quién, momento]` distintos que `transiciones` (una devolución del flujo es un evento por carrera, así que el número puede ser mayor); un envío por carrera con el rol COORDINADOR_CARRERA; el nombre de `vicerrectorado.demo`, no la cuenta |
| 12 | Las firmas de la versión 1 | F1 FIRMADO con firmante y fecha, F2 EN_TURNO, F3 PENDIENTE |
| 13 | El Coordinador y sin token | 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` y 401 |
| 14 | La bitácora | Sin entradas nuevas por las consultas (FR-013) |
| 15 | `GET /api/dashboard/periodos/{otro}/avance` sin distributivo | 200, `creado: false`, sin parciales ni inconsistencias |
| 16 | El avance de 2026-I contra el flujo | `seccionesSinCargar: []`; los `[carrera, enviado]` iguales a los parciales del flujo |
| 17 | Las inconsistencias por carrera contra el panel; el Coordinador y sin token | La versión y la suma de duras y blandas iguales a las abiertas del panel; 403 y 401 |
| 18 | La bitácora | Tampoco hay entradas por el avance |

**Demostración (solo lectura):** sin token, `GET /api/dashboard/periodos/2026-I/recorrido` por Caddy responde 401, y el paquete de la SPA trae «Tablero».
