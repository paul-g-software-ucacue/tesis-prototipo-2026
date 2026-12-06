# Contrato de la demostración: los pasos nuevos de `deploy/probar_estado_periodo.sh`

Sobre el mismo escenario del script (2026-I en CONGELADO_EN_FIRMA), después del paso 18:

| Paso | Qué hace | Qué espera |
|---|---|---|
| 19 | `GET /api/dashboard/periodos/{otro}/carga` sin distributivo, como Vicerrector | 200, `creado: false`, sin `carga` |
| 20 | La carga de 2026-I contra los totales del docente | `seccionesSinCargar: []`; el docente de `docente.demo` con las mismas horas asignadas y el mismo límite que `GET /api/generacion/periodos/2026-I/docentes/{docente}/carga-horaria`, y `faltan` o `sobran` iguales a la diferencia |
| 21 | La suma y los permisos | la suma de `clase` y `noLectivas` de todos los docentes es la suma de sus `asignadas`; `coordinacion.demo`, 403; sin token, 401 |
| 22 | La bitácora | Sin entradas por la carga |

**Demostración (solo lectura):** sin token, `GET /api/dashboard/periodos/2026-I/carga` por Caddy responde 401, y el paquete de la SPA trae «Carga docente».
