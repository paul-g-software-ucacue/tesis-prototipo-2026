# Evidencia: El escenario de carga del cierre de ola

> **Corregido por D-136:** el equipo de despliegue es de 4 núcleos y 8 GiB (D-36), así que la medición usa 4 CPU; con 2 CPU queda como historia en evidencia.md. La memoria de datos y distributivo también cambió. La medición válida está en [`specs/073-memoria-pico/evidencia.md`](../073-memoria-pico/evidencia.md).

RNF-REN-01 y RNF-REN-02 (D-15, D-19, D-135). Las comprobaciones son del 2026-12-06, sobre la rama `072-escenario-k6`, antes del pull request.

## Comprobaciones

| Comprobación | Resultado | Cómo |
|---|---|---|
| El generador (T004) | 1.001 líneas con el encabezado; 1.000 identificaciones y 1.000 correos únicos; el mismo SHA-256 en dos corridas; una entrada sin las 26 columnas termina con 1 y su mensaje | `python3 -I pruebas/k6/generar_docentes.py` sobre `06_docentes.csv` |
| El script en k6 | Carga los tres escenarios, los 27 umbrales y `setupTimeout` de 10 min | `k6 inspect` en `grafana/k6:2.4.0` |
| Shellcheck | Sin hallazgos en `medir.sh` | `koalaman/shellcheck:stable` |
| actionlint | Sin hallazgos en `cierre-ola.yml` | `rhysd/actionlint` |
| Gitleaks | Sin hallazgos en los 15 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |
| Dependencias nuevas (D-81) | Solo la imagen `grafana/k6:2.4.0`, del 2026-11-12, fijada por *digest*. Se quitan dos acciones de Grafana | |

## La corrida completa (T015)

Sobre un perfil construido desde la rama, en un proyecto de Compose aparte (`mdd072completa`), con volúmenes nuevos. Comando: `pruebas/k6/medir.sh`, con los valores por defecto.

```text
Paso 0. El sistema está vacío.
Paso 1. Las 10 cargas de prueba, subidas y confirmadas.
Paso 2. 1000 docentes ficticios importados en 1.7 s.
Paso 3. La política SENESCYT-2024-03 rige 2026-I.
Paso 4. Coordinan 550411C02-P-0301 (40 paralelos) y 550713B01-P-0301 (35).
Paso 5. El distributivo de 2026-I. Población lista en 14 s.
::warning::Metas no cumplidas: Validación en línea, p95 (RNF-REN-01) (1574 ms).
```

- **Máquina:** el equipo del autor, con 12 CPU, 31 GiB y Linux 7.3.6.
- **Límites:**
  - los 7 contenedores del sistema, en las CPU 0 y 1 (2 CPU en total), con los límites de memoria de `compose.yaml` (R-19);
  - k6, en las CPU 2 a 11;
  - la base, con 1.047 docentes: 47 de prueba y 1.000 ficticios.
- **Usuarios:** 35 Coordinadores, 10 autoridades y 5 de Talento Humano. 1 min de subida, 5 min sostenidos y 30 s de bajada.

### Las metas

| Meta | Umbral | Medido | Resultado |
|---|---|---|---|
| Validación en línea, p95 (RNF-REN-01) | < 1000 ms | 1574 ms | **no cumplida** |
| Importación de 1.000 docentes (RNF-REN-01) | < 60000 ms | 1717 ms | cumplida |
| Usuarios simultáneos (RNF-REN-02) | ≥ 50 | 50 | cumplida |
| Errores: 5xx o tiempo agotado | < 1 % | 0,00 % | cumplida |
| Checks: el escenario hace lo que debe | > 99 % | 100,00 % | cumplida |

### Por acción

| Acción | Peticiones | Mediana | p95 | Máximo |
|---|---|---|---|---|
| inicio_sesion | 50 | 180 ms | 514 ms | 709 ms |
| parciales | 1320 | 193 ms | 593 ms | 1116 ms |
| sugerencia | 1320 | 425 ms | 1533 ms | 2247 ms |
| **validacion** | 1320 | 434 ms | **1574 ms** | 2844 ms |
| totales_docente | 1320 | 205 ms | 772 ms | 1379 ms |
| estado | 202 | 436 ms | 1403 ms | 1901 ms |
| avance | 202 | 384 ms | 1223 ms | 1654 ms |
| carga | 202 | 296 ms | 937 ms | 1454 ms |
| inconsistencias | 202 | 427 ms | 1421 ms | 2416 ms |
| consolidado | 202 | 449 ms | 1541 ms | 2478 ms |
| estado_cargas | 113 | 18 ms | 209 ms | 329 ms |
| docentes | 113 | 109 ms | 382 ms | 608 ms |

En total hubo 6.566 peticiones en el pico y 1.635 iteraciones, sin ningún error.

### Lo que dice la medición (D-15)

- **RNF-REN-02 se cumple:** 50 usuarios sostenidos durante 5 min con 2 CPU, sin errores. Las 1.320 propuestas se guardaron.
- **La importación cumple con mucho margen:** 1,7 s frente a 60 s, y 2,9 s en la corrida corta.
- **La validación en línea no cumple con 2 CPU:**
  - La mediana es de 434 ms, pero el p95 llega a 1.574 ms.
  - La sugerencia, que recorre los 1.047 docentes, tiene casi la misma curva (p95 de 1.533 ms).
  - Las consultas de las autoridades también pasan de 1 s en el p95.
  - Esto apunta a la CPU compartida entre los 7 contenedores, no a una operación lenta en sí. Es una lectura **deducida** de la forma de las curvas; no se perfiló.
- **Para fijar la meta con lo medido (D-15), la decisión es del autor.** Hay tres caminos:
  1. Aceptar la marca de 1,6 s en el p95 con 2 CPU y 50 usuarios activos, y dejar la meta de 1 s para el p50.
  2. Reducir el costo de la validación o de la sugerencia, lo que sería una feature nueva.
  3. Repetir la medición en el runner (T020) antes de decidir. El runner también deja el sistema en 2 CPU, así que confirma que el número se repite en otro hardware, no la capacidad. Para la capacidad está el diagnóstico con 4 CPU, más abajo.

## El diagnóstico con 4 CPU

Para saber si el p95 de la validación es un problema de CPU o de código, se repitió la corrida completa con 4 CPU para el sistema (`CPUS_SISTEMA=4`). Se hizo en un perfil limpio (`mdd072cpu4`), con todo lo demás igual. **No es evidencia de RNF-REN-02**, porque la VM objetivo tiene 2 vCPU; el informe la marca como corrida de prueba.

| | 2 CPU (la VM objetivo) | 4 CPU (diagnóstico) |
|---|---|---|
| Validación en línea: mediana / p95 | 434 / **1.574 ms** | 91 / **236 ms** |
| Sugerencia: mediana / p95 | 425 / 1.533 ms | 86 / 221 ms |
| Estado del periodo: p95 | 1.403 ms | 237 ms |
| Importación de 1.000 docentes | 1,7 s | 1,3 s |
| Peticiones del pico | 6.566 | 7.665 |
| Errores | 0 % | 0 % |
| Metas | 4 de 5 | 5 de 5 |

- **El cuello de botella es la CPU, no una operación lenta.** Con el doble de CPU, el p95 cae a una séptima parte, no a la mitad. Con 2 CPU, los 7 contenedores están saturados y las peticiones hacen cola. Con 4, no hay cola, y todas las acciones quedan por debajo de 300 ms en el p95.
- **Para la meta (D-15):**
  - con 2 vCPU y 50 usuarios activos, la validación cumple 1 s en la mediana, pero no en el p95;
  - con 4 vCPU cumple holgada en el p95.
  
  La decisión es del autor: fijar la meta con 2 vCPU en el p50, o recomendar 4 vCPU para el pico de inicio de periodo.

## El cierre en el runner (T020)

Se lanzó `gh workflow run cierre-ola.yml --ref 072-escenario-k6` dos veces, en el runner `ubuntu-latest` (4 CPU, 15,3 GiB, Linux 7.0 en AWS). El sistema queda en las CPU 0 y 1 y k6 en las CPU 2 y 3. En la rama, el job `evidencia` se omite: solo publica la release con un tag.

### Primer cierre ([run 47670473239](https://github.com/paul-g-software-ucacue/tesis-prototipo-2026/actions/runs/47670473239)): medición inválida

- El job terminó en verde, con la población completa: 1.000 docentes en 1,1 s.
- Pero el **79 % de las peticiones del pico dieron 5xx o tiempo agotado**. Fallaron todas las acciones de `datos` y `distributivo` (parciales, sugerencia, inconsistencias, consolidado, estado de las cargas y docentes), el 96 % de las veces y con una mediana de 8 ms. Las del Dashboard dieron 200 porque marca `seccionesSinCargar` en lugar de fallar.
- Fallas tan rápidas son de un proceso que no acepta conexiones, no de uno lento. `compose.yaml` no tiene política de reinicio, así que un proceso que muere se queda caído.
- El run no guardaba el estado de los contenedores. Por eso `medir.sh` ahora lo agrega al informe, y si un contenedor cayó guarda su registro y deja un aviso.
- **Deducido**, no comprobado: `datos` o `distributivo` se quedaron sin memoria al principio del pico. El segundo cierre lo hace muy probable, porque los dos terminan casi en su tope.

### Segundo cierre ([run 47673427050](https://github.com/paul-g-software-ucacue/tesis-prototipo-2026/actions/runs/47673427050)): la medición del runner

| Meta | Runner | Equipo del autor |
|---|---|---|
| Validación en línea, p95 < 1000 ms | 1633 ms, **no cumplida** | 1574 ms, **no cumplida** |
| Importación de 1.000 docentes < 60000 ms | 2655 ms, cumplida | 1717 ms, cumplida |
| Usuarios simultáneos ≥ 50 | 50, cumplida | 50, cumplida |
| Errores < 1 % | 0,00 % de 6.572, cumplida | 0,00 % de 6.566, cumplida |
| Checks > 99 % | 100 %, cumplida | 100 %, cumplida |

La mediana de la validación es de 432 ms. El número se repite en otro hardware: el p95 de 1,6 s es del sistema con 2 CPU, no del equipo.

**Los contenedores al terminar**, todos en marcha, sin OOM y sin reinicios:

| Contenedor | Memoria al terminar | Tope (R-19) |
|---|---|---|
| datos | 490 MiB | 512 MiB (**96 %**) |
| distributivo | 501 MiB | 512 MiB (**98 %**) |
| identidad | 530 MiB | 768 MiB |
| salida | 262 MiB | 512 MiB |
| gateway | 230 MiB | 384 MiB |
| postgres | 168 MiB | 512 MiB |
| frontend | 5 MiB | 64 MiB |

**Lo que dice para la tesis (D-15, R-19):** `datos` y `distributivo` llegan al pico con menos de 25 MiB libres de 512. Así se explica el primer cierre, y es un riesgo para el pico de inicio de periodo en la VM objetivo. Darles más memoria toca el reparto de R-19 (3 264 MiB en total, en una VM de 4 GB) y es una decisión del autor.

**Los tiempos (SC-006):**
- todo el job, 20 min;
- el perfil, 3,4 min;
- k6, 7,3 min, con la población y la descarga de la imagen;
- ZAP de la SPA, 2,6 min;
- ZAP de la API, 6,5 min.

Frente a los 150 min del job, sobra margen.

## Los casos de quickstart §2 (T016)

| Caso | Resultado |
|---|---|
| Sistema no vacío | La segunda corrida sobre el mismo perfil aborta con «Paso 0: el sistema no está vacío: ya tiene periodos académicos (200).». `medir.sh` termina con 1 y el motivo queda en `k6/salida.txt` |
| Meta no cumplida | No hizo falta un umbral imposible. La corrida corta y la completa no cumplieron la validación: el informe dice «no cumplida», `medir.sh` deja el `::warning::` con la meta y su valor, y termina con 0 |
| CPU devueltas | Después de las tres corridas (corta, abortada y completa), los 7 contenedores quedaron en `0-11`, todas las CPU |
| Sin secretos | La clave no aparece en `k6/` ni en la salida; tampoco hay tokens (`eyJ…`) |
| Demo protegida | `COMPOSE_PROJECT_NAME=mdd pruebas/k6/medir.sh` termina con 1: «el proyecto «mdd» es el equipo de demostración: no se toca». Los 8 contenedores de la demo siguen sin `cpuset` |

**La corrida corta** (`SOSTENIDO=30s`, `mdd072prueba`) fue la primera del escenario y pasó la población a la primera. Dio un p95 de 2.167 ms en la validación, con los procesos recién arrancados.

## Lo que cambió respecto del plan

- **Montajes de k6:** se monta la raíz del repositorio como solo lectura en `/repo`, porque el escenario lee los CSV de `backend/…` (hallazgo L1 del análisis).
- **`--include-system-env-vars`:** k6 2.x no pasa el entorno a `__ENV` sin esta opción. Así la clave sigue entrando sin aparecer en la línea de órdenes.
- **`k6/salida.txt`:** guarda la salida de k6, para que el motivo de un abort llegue al artefacto (hallazgo C2).
- **`K6_WEB_DASHBOARD_PORT=-1`:** exporta el panel sin abrir un puerto.
- **El `.gitignore`:** `/k6/`, anclado a la raíz. `k6/` también ignoraba `pruebas/k6/`.
- **`CPUS_SISTEMA`:** las CPU del sistema (2 por defecto), para el diagnóstico de la sección siguiente. Otro valor marca el informe como corrida de prueba.
- **Las CPU al terminar:** quedan en `0-<última>`, que equivale a no tener `cpuset`.
- **Los permisos de las cuentas (hallazgo U1):** `consolidacion.demo` y `vicerrectorado.demo` respondieron 200 en todas sus acciones. No hubo que cambiar la mezcla.

## Pendiente

- **La release con el informe:** llega con el próximo tag `ola-*`; en la rama, el artefacto `zap-k6` ya trae `k6/`.
- **La memoria de `datos` y `distributivo`:** al 96 y 98 % de su tope en el pico. Es decisión del autor.
- **Los perfiles de prueba:** `mdd072prueba` y `mdd072completa` se bajaron con `down -v`, con el visto bueno del autor. No queda ningún volumen `mdd072*`; la demo siguió con sus 8 contenedores.
- **La meta de la validación:** la decisión de D-15 está en «Lo que dice la medición».

## Las horas

| | Estimado | Real |
|---|---|---|
| El escenario de carga (D-135 y D-136, con la feature 073) | 8 h de las 15 h de la planificación | **12 h**, según el autor: dentro de las 15 h de la planificación |

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-001: el cierre trae el informe de carga | Cumplido en la rama: el artefacto `zap-k6` trae `k6/`, y el informe va al resumen del run. La release, con el próximo tag |
| SC-002: al menos 50 usuarios en el tramo sostenido | Cumplido: 50 |
| SC-003: el p95 de la validación, frente a 1 s | Cumplido como medición: 1.574 ms, marcado «no cumplida» |
| SC-004: la importación, frente a 60 s | Cumplido: 1,7 s |
| SC-005: cada meta dice si se cumplió, y la ola no queda sin evidencia | Cumplido: el informe y el código 0 con aviso |
| SC-006: cabe en el cierre | Cumplido: 20 min en total, de ellos 7,3 min de k6, frente a 150 min |
