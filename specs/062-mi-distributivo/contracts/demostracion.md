# Contrato: la demostración en `deploy/probar_documento_firmable.sh`

F21-H01 (#270). El script ya tiene R1 a R11. Esta historia:
- suma **R12**, después de R11, con la versión 1 publicada;
- amplía **R1** y **R5**.

`docente.demo` tiene ahora la identificación `0109990341` (research §6).

## R1 · Sin publicación (amplía)

| Qué suma | Pasa si |
|---|---|
| En EN_OCS, `docente.demo` pide sus publicaciones y su distributivo de 2026-I | Las publicaciones no tienen 2026-I, y el distributivo responde 409 `REPORTING_SIN_PUBLICACION` |

## R12 · «Mi distributivo» de la versión 1 (nuevo)

| Qué hace | Pasa si |
|---|---|
| `docente.demo` pide su distributivo de 2026-I | 200, igual (con `jq -S`) al reporte individual de `0109990341` que pide `rectorado.demo` |
| `docente.demo` descarga su PDF y su CSV | El CSV es idéntico al del Rector, y el PDF empieza con `%PDF`. Quedan 2 entradas `REPORTE_INDIVIDUAL_DESCARGADO` de `docente.demo` con `objeto.identificacion = 0109990341` |
| `docente.demo` pide el reporte de otro docente por «Reportes» | 403 |
| `rectorado.demo` pide «Mi distributivo» | 403 |
| `docente.coordinador.demo`, sin identificación, pide su distributivo | 409 `REPORTING_CUENTA_SIN_DOCENTE` |
| La bandeja de `docente.demo` | La notificación «El distributivo de 2026-I fue publicado» tiene el enlace `/mi-distributivo` |

## R5 · Durante la reforma (amplía)

| Qué suma | Pasa si |
|---|---|
| `docente.demo` pide su distributivo durante la reforma | Igual al de R12, salvo `publicacion.enReforma`, que es `true` |
| Las bandejas | La notificación de la reforma lleva a `docente.coordinador.demo` a `/mi-distributivo`, y a `docente.demo`, que también es el Responsable de consolidación designado, a `/consolidado` (ajuste al implementar: el rol de la etapa de llegada tiene precedencia) |

## La línea `verificar`

```bash
verificar R12 "docente.demo ve solo su distributivo de la versión 1, igual a su reporte individual; descarga su PDF y su CSV con su bitácora; el Rector y una cuenta sin docente no lo ven; la notificación lleva a «Mi distributivo»" mi_distributivo
```
