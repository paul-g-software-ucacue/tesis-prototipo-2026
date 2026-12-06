# Contrato: el escenario de carga en el cierre de ola

Cambia el job `ZAP y k6 sobre el perfil` de `.github/workflows/cierre-ola.yml`. Precisa el contrato de B00-H08 (`specs/009-publicacion-despliegue/contracts/cierre-ola.md`): k6 deja de ser opcional. El disparo y el job `Evidencia de la ola` no cambian.

## Job `ZAP y k6 sobre el perfil`

| Paso | Qué hace | Si falla |
|---|---|---|
| Sistema | Sin cambios: `docker compose build && docker compose up -d --wait` con `.env.ejemplo` | El job falla |
| **Escenario de carga (k6)** | `pruebas/k6/medir.sh` (abajo), y después agrega `k6/informe-k6.md` a `$GITHUB_STEP_SUMMARY` | El paso falla si la población o Docker fallan. Una meta no cumplida solo deja un `::warning::` |
| ZAP · SPA | Sin cambios, pero con `if: ${{ !cancelled() }}`, para que corra aunque k6 haya fallado | Como antes |
| ZAP · API de cada contrato | Igual que ZAP · SPA | Como antes |
| Artefactos | `zap/` y **`k6/`** (antes, `informe-k6.html` en la raíz), con `if: always()` | — |

Se quitan el paso «¿Hay escenario de carga para esta ola?» y las acciones `grafana/setup-k6-action` y `grafana/run-k6-action`. El job `evidencia` sigue con `if: always()` y mete `k6/` en `informes.tgz`, dentro de la release.

## `pruebas/k6/medir.sh`

**Uso:** `pruebas/k6/medir.sh`, desde cualquier directorio, con el perfil levantado.

**Entrada (entorno):**

| Variable | Por defecto | Para qué |
|---|---|---|
| `URL_BASE` | `http://localhost:8080` | El API Gateway |
| `COMPOSE_PROJECT_NAME` | El de `docker compose` en la raíz del repositorio | Para encontrar los contenedores del perfil que se limitan |
| `SOSTENIDO` | `5m` | Solo para una prueba rápida |
| `CPUS_SISTEMA` | `4` | Las CPU del sistema, como el equipo de D-36 (D-136). Si la máquina no tiene más, k6 las comparte. Otro valor es un diagnóstico: el informe lo marca como corrida de prueba |

La clave sale de `MDD_USUARIOS_DEMO_CLAVE` en `.env`, si existe y la tiene, o en `.env.ejemplo`. Es el mismo orden que `env_file` en `compose.yaml`. No se imprime.

**Qué hace, en orden:**

1. **Comprueba** que hay Docker, `python3`, `jq`, `curl` y al menos 3 CPU. Comprueba también que `URL_BASE` responde y que el proyecto de Compose tiene contenedores corriendo. Si alguno es del proyecto `mdd` (la demo) o de otro directorio (la etiqueta `com.docker.compose.project.working_dir`), termina con 1 sin tocar nada. Lo mismo si `URL_BASE` no responde.
2. **Genera** los 1.000 docentes con `generar_docentes.py` en una carpeta temporal, que se borra al salir.
3. **Limita** los contenedores del proyecto a las CPU 0 a 3 (`docker update --cpuset-cpus 0-3`; eran 0 y 1 hasta D-136). Un `trap` los devuelve a todas (`0-<última>`, lo mismo que sin `cpuset`) al salir, también si algo falla.
4. **Corre** `grafana/k6:2.4.0@sha256:d41bb79c…` con:
   - `--network host` y `--cpuset-cpus 2-<última>`;
   - el usuario del equipo;
   - la raíz del repositorio montada como solo lectura en `/repo` (el escenario lee los CSV de `backend/…`), `k6/` montada con escritura encima y la carpeta temporal en `/docentes`;
   - `--include-system-env-vars`, porque k6 2.x no pasa el entorno a `__ENV` sin la opción;
   - `K6_WEB_DASHBOARD_PORT=-1`, para exportar el panel sin abrir un puerto;
   - la salida de k6 también en `k6/salida.txt`, para que el motivo de un abort llegue al artefacto;
   - `K6_WEB_DASHBOARD=true` y `K6_WEB_DASHBOARD_EXPORT=k6/informe-k6.html`;
   - `MAQUINA`, `LIMITES`, `URL_BASE`, `DOCENTES`, `SOSTENIDO` y la clave, esta con `-e` sin valor.
5. **Traduce** el código de salida de k6:

| k6 | `medir.sh` | Mensaje |
|---|---|---|
| 0 | 0 | «Todas las metas se cumplieron.» |
| 99 (umbral no cumplido) | 0 | `::warning::` con las metas no cumplidas, tomadas de `informe-k6.md` |
| 108 (`abort` en la población) | 1 | El paso que falló, como lo dijo k6 |
| Otro | El mismo | «k6 terminó con N.» |

**Salida:** `k6/informe-k6.html`, `k6/informe-k6.md`, `k6/resumen-k6.json` (data-model.md) y `k6/salida.txt`. Cada corrida sobrescribe la carpeta `k6/`, que Git ignora.

**Lo que no hace:**
- no levanta ni baja el perfil;
- no lee la base;
- no escribe fuera de `k6/` y de su carpeta temporal;
- no corre contra la demo.

## `pruebas/k6/generar_docentes.py`

**Uso:** `python3 -I pruebas/k6/generar_docentes.py <06_docentes.csv> <salida.csv> [cantidad=1000]`.

- Sin dependencias fuera de la biblioteca estándar.
- Determinista: la misma entrada da el mismo archivo.
- Las reglas de las filas están en data-model.md. Termina con 0, o con 1 y un mensaje si la entrada no tiene las 26 columnas.
