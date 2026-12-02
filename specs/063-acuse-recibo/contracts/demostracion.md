# Contrato: la demostración del acuse

F21-H02 (#271). Lo que `deploy/probar_documento_firmable.sh` comprueba de punta a punta, sobre el perfil consolidado.

## R1 (ampliado): sin publicación

| Qué | Esperado |
|---|---|
| `docente.demo` registra el acuse de 2026-I en EN_OCS | 409 `REPORTING_SIN_PUBLICACION`; ninguna fila en `reporting.acuse` ni entrada `ACUSE_REGISTRADO` |

## R13 (nuevo, después de R12): el acuse y el seguimiento de la versión 1

| Qué | Esperado |
|---|---|
| El estado de `docente.demo` | 200, versión 1, sin `acuse` ni `anterior` |
| `docente.demo` registra el acuse con dos pedidos a la vez | Uno responde 201 (versión 1, `identificacion` `0109990341`) y el otro 409 `REPORTING_ACUSE_YA_REGISTRADO` con la misma `registradoEn`; una sola fila |
| Un pedido más, después | 409 `REPORTING_ACUSE_YA_REGISTRADO`, con la misma `registradoEn` |
| La bitácora | Una sola entrada `ACUSE_REGISTRADO` de `docente.demo`, con la versión y la identificación |
| `update` y `delete` de la fila | Rechazados por el disparador |
| `docente.coordinador.demo` registra | 409 `REPORTING_CUENTA_SIN_DOCENTE` |
| El Rector registra | 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` |
| El seguimiento de 2026-I por `vicerrectorado.demo` y por `datos.demo` | 200; los mismos docentes que el reporte general, una vez cada uno; `0109990341` con su acuse; `acusados + pendientes = total`, con 1 acusado |
| El seguimiento por el Rector y por `docente.demo` | 403 |
| Las consultas del seguimiento y del estado | Ninguna entrada nueva en la bitácora |

## R5 (ampliado): durante la reforma

| Qué | Esperado |
|---|---|
| El estado de `docente.demo` | La versión 1, con su acuse |
| `docente.demo` registra otra vez | 409 ya registrado, de la versión 1 |
| El seguimiento | El de la versión 1, igual que en R13 |

## R6 (ampliado): con la versión 2 publicada

| Qué | Esperado |
|---|---|
| El estado de `docente.demo` | La versión 2, sin `acuse`, con `anterior` de la versión 1 y su fecha |
| El seguimiento | El de la versión 2: `0109990341` pendiente, con la versión 1 como anterior |
| `docente.demo` registra | 201, versión 2 |
| La base | Dos acuses de `0109990341`: el de la versión 1, sin cambios, y el de la 2 |
| La bitácora | Dos entradas `ACUSE_REGISTRADO` de `docente.demo` en la corrida |

La línea `verificar` de R13 y el comentario del encabezado del script citan F21-H02 y D-123.
