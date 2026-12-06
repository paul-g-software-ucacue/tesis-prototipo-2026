# Evidencia: El pico de inicio de periodo con el equipo de despliegue

D-136 corrige D-135: el escenario de carga mide con las 4 CPU del equipo de despliegue (D-36), y no con 2. Además, `datos` y `distributivo` suben a 768 MiB con el heap al 40 %, como `identidad` (D-109).

La spec, el plan y el escenario son los de [`specs/072-escenario-k6`](../072-escenario-k6/). Aquí queda solo la medición válida.

## La corrida en el equipo del autor

- **Fecha:** 2026-12-06.
- **Perfil:** construido desde la rama `073-memoria-pico`, en un proyecto de Compose aparte (`mdd073pico`), con volúmenes nuevos.
- **Comando:** `pruebas/k6/medir.sh`, con los valores por defecto.
- **Máquina:** 12 CPU, 31 GiB y Linux 7.3.6.
- **Límites:**
  - el sistema, en las CPU 0 a 3 (4 CPU para los 7 contenedores), con los límites de memoria de `compose.yaml` (3 776 MiB en total);
  - k6, en las CPU 4 a 11;
  - la base, con 1.047 docentes: 47 de prueba y 1.000 ficticios.
- **Usuarios:** 35 Coordinadores, 10 autoridades y 5 de Talento Humano. 1 min de subida, 5 min sostenidos y 30 s de bajada.

### Las metas

| Meta | Umbral | Medido | Resultado |
|---|---|---|---|
| Validación en línea, p95 (RNF-REN-01) | < 1000 ms | 307 ms | cumplida |
| Importación de 1.000 docentes (RNF-REN-01) | < 60000 ms | 1440 ms | cumplida |
| Usuarios simultáneos (RNF-REN-02) | ≥ 50 | 50 | cumplida |
| Errores: 5xx o tiempo agotado | < 1 % | 0,00 % de 7.604 | cumplida |
| Checks: el escenario hace lo que debe | > 99 % | 100 % | cumplida |

### Por acción

| Acción | Peticiones | Mediana | p95 | Máximo |
|---|---|---|---|---|
| inicio_sesion | 50 | 51 ms | 142 ms | 223 ms |
| parciales | 1551 | 43 ms | 135 ms | 597 ms |
| sugerencia | 1551 | 89 ms | 290 ms | 839 ms |
| validacion | 1551 | 97 ms | 307 ms | 1216 ms |
| totales_docente | 1551 | 45 ms | 159 ms | 608 ms |
| estado | 224 | 95 ms | 356 ms | 667 ms |
| avance | 224 | 91 ms | 313 ms | 643 ms |
| carga | 224 | 68 ms | 210 ms | 562 ms |
| inconsistencias | 224 | 94 ms | 268 ms | 697 ms |
| consolidado | 224 | 89 ms | 285 ms | 783 ms |
| estado_cargas | 115 | 7 ms | 24 ms | 44 ms |
| docentes | 115 | 29 ms | 99 ms | 166 ms |

### La memoria al terminar el pico

Todos los contenedores terminaron en marcha, sin OOM y sin reinicios.

| Contenedor | Antes (512 MiB, runner con 2 CPU) | Ahora | Tope |
|---|---|---|---|
| datos | 490 MiB (96 %) | 541 MiB (70 %) | 768 MiB |
| distributivo | 501 MiB (98 %) | 559 MiB (73 %) | 768 MiB |
| identidad | 530 MiB | 533 MiB (69 %) | 768 MiB |
| salida | 262 MiB | 263 MiB (51 %) | 512 MiB |
| gateway | 230 MiB | 242 MiB (63 %) | 384 MiB |
| postgres | 168 MiB | 165 MiB (32 %) | 512 MiB |

## Frente a las mediciones con 2 CPU

| | 2 CPU y 512 MiB (D-135) | 4 CPU y 768 MiB (D-136) |
|---|---|---|
| Validación: mediana / p95 | 434 / 1.574 ms | 97 / 307 ms |
| Metas cumplidas | 4 de 5 | 5 de 5 |
| Margen de memoria de datos / distributivo | 22 / 11 MiB | 227 / 209 MiB |

El detalle con 2 CPU, el diagnóstico y los dos cierres en el runner están en [`specs/072-escenario-k6/evidencia.md`](../072-escenario-k6/evidencia.md).

## El cierre en el runner

[Run 47677889310](https://github.com/paul-g-software-ucacue/tesis-prototipo-2026/actions/runs/47677889310), con `gh workflow run cierre-ola.yml --ref 073-memoria-pico`. El job terminó en verde en 20,5 min:

| Tramo | Duración |
|---|---|
| El perfil | 3,9 min |
| k6, con la población | 7,1 min |
| ZAP de la SPA | 2,5 min |
| ZAP de la API | 7 min |

- **Máquina:** `ubuntu-latest`, con 4 CPU, 15,6 GiB y Linux 7.0 en Azure.
- **Límites:** el sistema en las 4 CPU. **k6 comparte esas mismas CPU**, porque el runner no tiene más (D-136), así que la medición es algo pesimista.

| Meta | Runner, 4 CPU compartidas con k6 | Equipo del autor, 4 CPU y k6 aparte |
|---|---|---|
| Validación en línea, p95 < 1000 ms | 436 ms, cumplida | 307 ms, cumplida |
| Importación de 1.000 docentes < 60000 ms | 1751 ms, cumplida | 1440 ms, cumplida |
| Usuarios simultáneos ≥ 50 | 50, cumplida | 50, cumplida |
| Errores < 1 % | 0,00 % de 7.420, cumplida | 0,00 % de 7.604, cumplida |
| Checks > 99 % | 100 %, cumplida | 100 %, cumplida |

En el runner, la mediana de la validación es de 150 ms y la de la sugerencia, de 138 ms. Ninguna acción pasa de 450 ms en el p95.

**La memoria al terminar** (sin OOM ni reinicios):

| Contenedor | Memoria | Tope |
|---|---|---|
| datos | 537 MiB (70 %) | 768 MiB |
| distributivo | 531 MiB (69 %) | 768 MiB |
| identidad | 525 MiB (68 %) | 768 MiB |
| salida | 256 MiB (50 %) | 512 MiB |
| gateway | 225 MiB (59 %) | 384 MiB |
| postgres | 161 MiB (31 %) | 512 MiB |

**Conclusión (D-15):** con el equipo de despliegue (4 núcleos, D-36) y la memoria de D-136, el sistema cumple RNF-REN-01 y RNF-REN-02 en las dos máquinas, con margen. En el peor caso, el del runner, el p95 de la validación es de 436 ms, menos de la mitad de la meta. Las metas de D-135 se mantienen.

## Pendiente

- **La demo:** toma la memoria nueva en el primer despliegue después de fusionar.

## Las horas

El escenario de carga completo, con 072 y 073, tomó **12 h** según el autor. Se estimaron 8 h, y la planificación tiene 15 h para «Medición con k6 de un solo escenario (D-19)». El tiempo de 073 está incluido en esas 12 h.
