# Quickstart: El escenario de carga del cierre de ola

## 1. A mano, en el equipo del autor (FR-009)

Usa un proyecto de Compose aparte, con volúmenes nuevos. **Nunca `-p mdd`**: es la demo, que corre en el mismo equipo y solo publica el 443. Antes de bajar un proyecto, revisa de dónde vienen sus contenedores.

```bash
export COMPOSE_PROJECT_NAME=mdd072prueba
docker compose build && docker compose up -d --wait
pruebas/k6/medir.sh
```

**Lo esperado**, en unos 10 a 12 min:

- La población en el `setup()`, con un mensaje por paso. La importación de los 1.000 docentes, con su tiempo.
- El pico: 50 usuarios durante 5 min.
- `k6/informe-k6.md` con las cuatro metas y la tabla por acción. `k6/informe-k6.html` se abre en el navegador.
- `medir.sh` termina con 0. Si una meta no se cumplió, termina con 0 y deja un aviso con la meta.

**Una prueba rápida**, que no vale como evidencia porque el informe dice la duración:

```bash
SOSTENIDO=30s pruebas/k6/medir.sh
```

Corre sobre un perfil recién levantado: la segunda corrida sobre el mismo perfil aborta en el paso 0, porque el sistema ya no está vacío.

**Al terminar:** `docker compose down -v`, con `COMPOSE_PROJECT_NAME=mdd072prueba` todavía en el entorno.

## 2. Casos que hay que ver

| Caso | Cómo | Lo esperado |
|---|---|---|
| Sistema no vacío | Correr `medir.sh` dos veces sobre el mismo perfil | La segunda aborta en el paso 0 sin escribir nada. `medir.sh` termina con 1 |
| Meta no cumplida | Correr con un umbral imposible, por ejemplo `META_VALIDACION_MS=1`, solo en la prueba local | El informe marca «no cumplida», `medir.sh` deja el aviso y termina con 0 |
| CPU devueltas | Después de cualquier corrida, también una abortada: `docker inspect -f '{{.HostConfig.CpusetCpus}}' $(docker compose ps -q)` | `0-<última>`: todas las CPU |
| Sin secretos | `grep` de la clave en `k6/` y en la salida | Nada |
| Demo protegida | `COMPOSE_PROJECT_NAME=mdd pruebas/k6/medir.sh` | Termina sin tocar nada |

## 3. En el cierre de ola

```bash
gh workflow run cierre-ola.yml --ref 072-escenario-k6
```

**Lo esperado:**

- El paso «Escenario de carga (k6)» en verde, o con un aviso si una meta no se cumplió.
- El resumen del run con la tabla de las metas.
- El artefacto `zap-k6` con `k6/`.
- ZAP corre después de k6, como siempre.

Con `workflow_dispatch` en una rama, el job `evidencia` no publica release: solo lo hace con un tag. La release con `informes.tgz` llega con el próximo tag `ola-*`.

## 4. La evidencia

`specs/072-escenario-k6/evidencia.md` registra:

- las dos corridas: la local y la del cierre en el runner;
- las metas con sus valores, la máquina y los límites;
- lo que se aprende para fijar la meta (D-15).
