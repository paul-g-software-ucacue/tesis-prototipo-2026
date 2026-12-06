---

description: "Tareas del escenario de carga del cierre de ola (D-15, D-19, D-135)"
---

# Tasks: El escenario de carga del cierre de ola

**Input**: los documentos de diseño de `specs/072-escenario-k6/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/cierre-ola.md](contracts/cierre-ola.md) y [quickstart.md](quickstart.md)

**Tests**: no hay código de producción ni dominio nuevo (plan, Testing). El escenario es en sí la prueba y se verifica con corridas:

- una corta y una completa, en el perfil aislado `mdd072prueba`;
- los casos de quickstart §2;
- el cierre a mano en la rama.

**Decisiones**: las cuatro aclaraciones de la spec; D-135, que se registra en T001; D-15, D-19, D-27 y D-81.

**Organization**:

- US1 (P1) es el pico, con la población y el cierre.
- US2 (P2) es la importación medida dentro del mismo `setup()`. Depende del esqueleto de US1, porque es un solo escenario (D-19).

**Reglas que valen para todas las tareas**:

- Nunca `docker compose -p mdd` ni `COMPOSE_PROJECT_NAME=mdd`: es la demo.
- `down -v` solo sobre `mdd072prueba`.
- No imprimir la clave ni los tokens.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede ir en paralelo (archivos distintos, sin dependencias pendientes).

---

## Phase 1: Setup

- [X] T001 Registrar D-135 en `docs/decisiones.md`, en la tabla del índice y en su sección, con el formato de D-134 y el texto de research §9. Debe registrar:
  - el escenario único `pruebas/k6/escenario.js`;
  - k6 2.4.0 en Docker por *digest* y antes que ZAP;
  - la población en `setup()`;
  - los 1.000 docentes ficticios con pasaporte `K6NNNN`;
  - la mezcla 35/10/5;
  - qué es un error: un 5xx o un estado 0;
  - las metas: p95 de validación < 1000 ms, importación < 60000 ms, errores < 1 %, al menos 50 usuarios y `checks` > 99 %;
  - que una meta no cumplida no falla el cierre;
  - las CPU 0 y 1 para el sistema y el generador aparte;
  - las 8 h de las 15 h de la planificación.
  
  Relacionadas: D-15, D-19, D-27, D-55, D-81, R-19.
- [X] T002 [P] Agregar `k6/` a `.gitignore`, junto a las demás salidas locales.

---

## Phase 2: Foundational (bloquea US1 y US2)

- [X] T003 [P] Escribir `pruebas/k6/generar_docentes.py` según contracts/cierre-ola.md y data-model.md («Archivo de 1.000 docentes»).
  - **Uso:** `python3 -I generar_docentes.py <06_docentes.csv> <salida.csv> [cantidad=1000]`, solo con la biblioteca estándar.
  - **Validación:** el encabezado debe tener las 26 columnas de `TraductorDocentesContratados.CAMPOS` más `numero_identificacion`; si no, termina con 1 y un mensaje.
  - **Las filas:** la fila *i* copia la fila `1 + (i mod 47)`. Cambia:
    - `tipo_identificacion=PASAPORTE`;
    - `numero_identificacion=K6` y 4 dígitos, de `K60001` a `K61000`;
    - los nombres y apellidos, de listas fijas, combinados según *i*;
    - `correo_institucional=k6.NNNN@instituto-prueba.edu.ec`;
    - `telefono=0991` y 6 dígitos.
  - **Determinista:** la misma entrada da el mismo archivo. Comentario de cabecera en español, como los scripts de `deploy/`.
- [X] T004 Probar el generador a mano, con `python3 -I` sobre `backend/servicios/cargas/src/test/resources/cargas/datos-de-prueba/06_docentes.csv`.
  - 1.001 líneas, con el encabezado.
  - Identificaciones y correos únicos.
  - El mismo hash en dos corridas.
  - Un archivo de entrada sin columnas termina con 1.
- [X] T005 Escribir `pruebas/k6/medir.sh` según contracts/cierre-ola.md («`pruebas/k6/medir.sh`»).
  - **Comienzo:** `set -euo pipefail` y `cd` a la raíz del repositorio.
  - **Comprobaciones:** `docker`, `python3`, `jq`, al menos 3 CPU y `URL_BASE` (por defecto `http://localhost:8080`) que responde. Que el proyecto de Compose tiene contenedores (`docker compose ps -q`). Si `COMPOSE_PROJECT_NAME` (o el proyecto que resuelve Compose) es `mdd`, termina con 1 sin tocar nada.
  - **La clave:** `MDD_USUARIOS_DEMO_CLAVE` de `.env`, si la tiene, o de `.env.ejemplo`, sin imprimirla.
  - **Los docentes:** se generan con T003 en `mktemp -d`.
  - **Las CPU:**
    - `docker update --cpuset-cpus 0,1` a los contenedores del proyecto;
    - un `trap` en EXIT que los devuelve a `0-$((nproc-1))` y borra la carpeta temporal.
  - **`MAQUINA` y `LIMITES`:**
    - `MAQUINA`: `nproc`, la memoria de `free -g` y `uname -sr`;
    - `LIMITES`: sistema en las CPU 0 y 1, la memoria de `compose.yaml` (R-19, 3 264 MiB) y el generador en las CPU 2 a N.
  - **k6:** `docker run --rm` con:
    - `--network host` y `--cpuset-cpus 2-$((nproc-1))`;
    - `-u "$(id -u):$(id -g)"`;
    - `pruebas/k6` montado como solo lectura, la carpeta temporal y `k6/`;
    - la imagen `grafana/k6:2.4.0@sha256:d41bb79cd8de5a7ad619b53570e3712633e8bff0937010a5c6c57a4747e7a276`;
    - `K6_WEB_DASHBOARD=true` y `K6_WEB_DASHBOARD_EXPORT=k6/informe-k6.html`;
    - `-e MDD_USUARIOS_DEMO_CLAVE` sin valor;
    - `URL_BASE`, `DOCENTES`, `SOSTENIDO`, `META_VALIDACION_MS`, `MAQUINA` y `LIMITES`.
  - **El código de salida**, con la tabla del contrato:
    - 0 → 0;
    - 99 → `::warning::` con las metas no cumplidas, sacadas de `k6/informe-k6.md`, y 0;
    - 108 → 1;
    - otro → el mismo.
- [X] T006 Shellcheck de `pruebas/k6/medir.sh` con `koalaman/shellcheck:stable`, sin hallazgos.

**Checkpoint**: el generador funciona y `medir.sh` corre con un escenario vacío: el perfil queda en las CPU 0 y 1 durante la corrida y vuelve a todas al terminar (quickstart §2, «CPU devueltas»).

---

## Phase 3: User Story 1 — El pico de inicio de periodo en cada cierre (Priority: P1) 🎯 MVP

**Goal**: el cierre puebla el sistema vacío y simula 50 usuarios con la mezcla de research §5. Deja `k6/informe-k6.{html,md}` y `k6/resumen-k6.json`, con las metas de errores, validación, usuarios y checks.

**Independent Test**: quickstart §1 sobre un `mdd072prueba` recién levantado. `medir.sh` termina con 0 (o con 0 y el aviso), y `k6/informe-k6.md` dice las metas, la tabla por acción, al menos 50 usuarios, la máquina y los límites.

- [X] T007 [US1] El esqueleto de `pruebas/k6/escenario.js`:
  - **Encabezado:** un comentario en español con lo que mide y cómo se corre.
  - **Al cargar:** lee `__ENV`. Si falta `MDD_USUARIOS_DEMO_CLAVE` o `DOCENTES`, lanza un error que diga cuál falta, sin su valor.
  - **Helpers:**
    - `iniciar(usuario)`, que hace `POST /api/usuarios/sesion` con la acción `inicio_sesion` y devuelve el token;
    - `pedir(método, ruta, cuerpo, token, accion, esperados)`, que etiqueta `accion`, hace el `check` del estado esperado y suma a la Rate `errores` cuando el estado es 0 o de 500 a 599;
    - `hasta(fn, segundos=60)`, que repite cada 2 s.
  - **Respuestas:** `http.setResponseCallback(http.expectedStatuses({ min: 200, max: 499 }))`.
  - **Opciones:**
    - `setupTimeout: '10m'`;
    - tres escenarios `ramping-vus`, `coordinadores` (35), `autoridades` (10) y `talento_humano` (5), cada uno con `exec`, 1 min de subida, `SOSTENIDO` (5 min por defecto) sostenido y 30 s de bajada;
    - los umbrales de data-model.md («Metas»): `http_req_duration{accion:validacion}: p(95)<${META_VALIDACION_MS||1000}`, `errores: rate<0.01` y `checks: rate>0.99`, todos con `abortOnFail: false`.
- [X] T008 [US1] El `setup()` en `pruebas/k6/escenario.js` (research §3). Cada paso, si falla, llama a `exec.test.abort('Paso N: … (estado, código)')` sin el cuerpo entero. Los pasos:
  0. **El sistema está vacío:** `GET /api/academico/periodos` vacío con `vicerrectorado.demo`, y `GET /api/generacion/periodos/2026-I/distributivo` con 404 `GENERACION_DISTRIBUTIVO_NO_ENCONTRADO`.
  1. **Las 10 cargas de `datos-de-prueba`**, en el orden de `deploy/equipo/poblar_demo.sh`, con `datos.demo`. Para cada una, `POST /api/cargas/plantillas/{codigo}/archivo` (multipart, sin errores y con huella) y `…/archivo/confirmacion` con la huella, que debe responder `APLICADA`. Los archivos se abren con `open(…, 'b')` al cargar el script, desde `pruebas/k6/../../backend/…`. Si el montaje no lo permite, se ajusta el montaje en `medir.sh` y se anota en la evidencia.
  2. **Hueco para US2** (T013).
  3. **La política del periodo:** el número de la versión de `07_politica_carga_horaria.csv`, tomado de `GET /api/normativa/versiones` con `hasta`. Luego `PUT /api/academico/periodos/2026-I/normativa` con `vicerrectorado.demo`, y `GET /api/cargas/preparacion?periodo=2026-I` con `listo: true`.
  4. **Las carreras de los coordinadores:** las dos con más oferta en `GET /api/academico/periodos/2026-I/oferta`. Con `admin.demo`, `PUT /api/roles/usuarios/{coordinacion.demo|docente.coordinador.demo}/carrera` con `hasta`.
  5. **El distributivo:** `POST /api/generacion/periodos/2026-I/distributivo`, que debe responder 201, con `vicerrectorado.demo`.
  
  Devuelve las dos carreras con sus asignaturas-paralelo y la duración real de la población.
- [X] T009 [US1] Las funciones de los perfiles en `pruebas/k6/escenario.js` (research §5, data-model.md «Acción»). Cada usuario inicia sesión en su primera vuelta y guarda su token en una variable del VU.
  - **`coordinadores`:**
    - la cuenta y la carrera salen de `__VU`: 18 son `coordinacion.demo` y 17 `docente.coordinador.demo`;
    - en cada vuelta: `parciales`; luego `sugerencia` de una asignatura-paralelo de su carrera, al azar;
    - `validacion`: `PUT …/propuesta` con uno de los tres primeros `candidatos`. Los estados esperados son 200 y 409;
    - `totales_docente`, solo si `guardada: true`;
    - una pausa de 5 a 10 s.
  - **`autoridades`:**
    - las cuentas: `vicerrectorado.demo` (5) y `consolidacion.demo` (5);
    - las acciones: `estado`, `avance`, `carga`, `inconsistencias` y `consolidado`;
    - una pausa de 10 a 20 s.
  - **`talento_humano`:**
    - la cuenta: `datos.demo`;
    - las acciones: `estado_cargas` y `docentes`;
    - una pausa de 10 a 20 s.
  
  Si un permiso de `consolidacion.demo` responde 403, se cambia esa cuenta por la que sí tenga el permiso y se anota en research §5.
- [X] T010 [US1] `handleSummary(data)` en `pruebas/k6/escenario.js`. Devuelve `k6/informe-k6.md`, `k6/resumen-k6.json` (el `data` sin cambios) y `stdout`, con el mismo Markdown.
  - **El Markdown tiene:**
    - una tabla de las metas, con el valor medido y «cumplida» o «no cumplida». La de usuarios compara `vus_max` con 50;
    - una tabla por acción, con las peticiones, el p95 en ms y la tasa de errores. Lee las submétricas `http_req_duration{accion:X}` y `errores{accion:X}`, que declara `options.thresholds` con umbrales neutros para que k6 las calcule;
    - la duración del tramo sostenido, más un aviso si no es `5m` o si `META_VALIDACION_MS` no es 1000;
    - la máquina y los límites (`MAQUINA` y `LIMITES`), la versión de k6 y la fecha.
  - **No incluye** la clave, los tokens ni los nombres de docentes.
- [X] T011 [US1] Corrida corta, sin evidencia: `COMPOSE_PROJECT_NAME=mdd072prueba docker compose build && … up -d --wait`, y luego `SOSTENIDO=30s pruebas/k6/medir.sh`.
  - Corregir hasta que la población pase y los checks superen el 99 %.
  - Revisar `k6/informe-k6.md` y `k6/informe-k6.html`.
  - `down -v` y otra vez `up` para la corrida siguiente.
- [X] T012 [US1] Cambiar `.github/workflows/cierre-ola.yml` según contracts/cierre-ola.md:
  - **Se quitan:** el paso «¿Hay escenario de carga para esta ola?» y las dos acciones `grafana/*-k6-action`, con su comentario.
  - **Después de «Sistema en el runner»,** un paso nuevo, «Escenario de carga (k6)», que corre `pruebas/k6/medir.sh` y después `cat k6/informe-k6.md >> "$GITHUB_STEP_SUMMARY"` (si existe).
  - **ZAP · SPA y ZAP · API de cada contrato** llevan `if: ${{ !cancelled() }}`.
  - **El artefacto `zap-k6`** sube `zap/` y `k6/`.
  - **La cabecera del workflow** dice que k6 corre siempre (D-135).
  - Validar con `rhysd/actionlint` en Docker, si está disponible, o con el *dry-run* de la CI.

**Checkpoint**: US1 funciona a mano. El cierre la corre siempre, antes de ZAP.

---

## Phase 4: User Story 2 — La importación de 1.000 docentes (Priority: P2)

**Goal**: el paso 2 del `setup()` mide la subida y la confirmación de 1.000 docentes ficticios frente a 60 s. El pico trabaja después con 1.047 docentes.

**Independent Test**: en la corrida de quickstart §1, `k6/informe-k6.md` da el tiempo de la importación con «cumplida» o «no cumplida». `GET /api/docentes/docentes` con `datos.demo` cuenta 1.047.

- [X] T013 [US2] En `pruebas/k6/escenario.js`, el paso 2 del `setup()`:
  - abre `__ENV.DOCENTES` al cargar, con `open(…, 'b')`;
  - con `datos.demo`, toma el tiempo de `POST /api/cargas/plantillas/docentes/archivo` (sin errores y con huella) más el de `…/archivo/confirmacion` (`APLICADA`);
  - suma el total a la Trend `importacion_docentes`, en ms;
  - si algo falla, aborta como en T008;
  - agrega el umbral `importacion_docentes: ['max<60000']`.
- [X] T014 [US2] En `handleSummary` (T010), la fila de la meta de la importación, con su tiempo y «cumplida» o «no cumplida», y el número de docentes con que trabajó el pico (1.047).

**Checkpoint**: US1 y US2 juntas, un solo escenario.

---

## Phase 5: Polish y verificación

- [X] T015 Corrida completa, la evidencia local: un `mdd072prueba` recién levantado y `pruebas/k6/medir.sh` con `SOSTENIDO` por defecto.
  - Guardar el Markdown y los números para `evidencia.md`.
  - Sin `down -v` todavía (T016).
- [X] T016 Los casos de quickstart §2, sobre el perfil de T015:
  - otra corrida sobre el mismo perfil: aborta en el paso 0 y termina con 1;
  - `docker inspect` de `CpusetCpus`: vacío;
  - `grep` de la clave en `k6/` y en la salida: nada;
  - `COMPOSE_PROJECT_NAME=mdd pruebas/k6/medir.sh` termina sin tocar nada.
  
  Después, `down -v` y otro `up` limpio, y una corrida corta con `META_VALIDACION_MS=1`: el informe dice «no cumplida», hay un aviso y el código es 0. Al final, `down -v` sobre `mdd072prueba`.
- [X] T017 [P] Gitleaks (`ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact`) sobre los archivos de la rama, copiados aparte, con `.gitleaks.toml`.
- [X] T018 Poner al día los documentos:
  - `specs/009-publicacion-despliegue/contracts/cierre-ola.md`: la fila de k6 apunta a D-135 y a `specs/072-escenario-k6/contracts/cierre-ola.md`;
  - research.md o data-model.md, si las corridas cambiaron algo, como las cuentas de T009 o el montaje de T008.
- [X] T019 Escribir `specs/072-escenario-k6/evidencia.md`, con el formato de `specs/071-carga-docente/evidencia.md`:
  - las comprobaciones (shellcheck, actionlint y Gitleaks);
  - la corrida local con su informe (las metas, la tabla por acción, la máquina y los límites);
  - los casos de quickstart §2;
  - lo que cambió respecto del plan;
  - las horas: 8 h estimadas y las reales, según el autor;
  - los criterios SC-001 a SC-006.
  
  La corrida del cierre en el runner queda pendiente hasta T020.
- [ ] T020 Solo con el visto bueno del autor, porque publica en GitHub: hacer push de la rama y correr `gh workflow run cierre-ola.yml --ref 072-escenario-k6` (quickstart §3). Cuando termine:
  - bajar el artefacto `zap-k6`;
  - comprobar que k6 corrió antes que ZAP, el resumen del run y `k6/`;
  - completar `evidencia.md` con la corrida en el runner de 4 vCPU.

---

## Dependencies & Execution Order

- **Phase 1:** T001 primero, porque la constitución pide la decisión antes de aplicar. T002 puede ir en paralelo.
- **Phase 2:**
  - T003 → T004;
  - T005 → T006;
  - T003 y T005 pueden ir en paralelo.
- **US1:** T007 → T008 → T009 → T010 → T011 → T012. Necesita la Phase 2. T012 puede ir junto con T009 a T011, porque es otro archivo.
- **US2:** T013 → T014. Necesita T008 (el `setup()`) y T010 (el informe).
- **Polish:** T015 y T016 necesitan US1 y US2. T017 puede ir en paralelo con T015. T018 → T019 → T020.

## Parallel Example

```text
# Phase 2:
T003 generar_docentes.py  ‖  T005 medir.sh

# Con US1 en marcha:
T012 cierre-ola.yml  ‖  T009–T011 escenario.js
```

## Implementation Strategy

1. **El MVP (US1):** el pico con la población, sin la importación. T011 ya da una medición útil de la validación en línea y de los 50 usuarios.
2. **US2:** la importación entra en el mismo `setup()` antes de la corrida completa. La evidencia sale con el pico sobre 1.047 docentes, que es lo que el plan quiere medir.
3. **No hay commit, push ni PR** sin que el autor lo pida. T020 espera su visto bueno.
