# Contrato de la demostración: `deploy/probar_estado_periodo.sh`

Arranca y limpia como `probar_documento_firmable.sh`, en el perfil consolidado, y no deja datos.

| Paso | Qué hace | Qué espera |
|---|---|---|
| 0 | Entra con las cuentas de demostración y crea un periodo de prueba con su distributivo. | — |
| 1 | `GET /api/dashboard/periodos/{otro}/estado` con un periodo sin distributivo, como Vicerrector. | 200, `creado: false` y sin secciones |
| 2 | Lleva el distributivo hasta CONGELADO_EN_FIRMA, genera el documento y sube la firma F1. | — |
| 3 | La vista como Vicerrector. | 200, la etapa CONGELADO_EN_FIRMA, F1 FIRMADO, F2 EN_TURNO, F3 PENDIENTE, `pendientes: 2` y `seccionesSinCargar: []` |
| 4 | Las pantallas de origen como Vicerrector: el panel de inconsistencias, `GET /api/validacionocs/periodos/{p}/flujo` y `GET /api/firma/periodos/{p}/documento`. | Las duras y las blandas abiertas, la etapa, la versión y el estado de cada paso, iguales a las del paso 3 (SC-002, SC-003) |
| 5 | La vista como Rector. | 200 con los mismos totales |
| 6 | La vista como Coordinador. | 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` |
| 7 | La vista sin token. | 401 |
| 8 | Comprueba que la bitácora no tiene entradas nuevas por las consultas. | Las mismas que antes del paso 1 (FR-010) |
| — | Limpieza, como los demás scripts. | — |

**CI:** un paso «Estado del periodo» en `.github/workflows/perfil-consolidado.yml`, después de «Devolución desde la revisión».

**Demostración (solo lectura):** `curl -sk --resolve mdd.localhost:443:127.0.0.1 https://mdd.localhost/api/dashboard/periodos/2026-I/estado` responde 401 sin token, y el bundle de la SPA contiene «Estado del periodo».
