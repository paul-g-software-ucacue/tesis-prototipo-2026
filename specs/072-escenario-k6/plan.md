# Implementation Plan: El escenario de carga del cierre de ola

**Branch**: `072-escenario-k6` | **Date**: 2026-12-06 | **Spec**: [spec.md](spec.md)

**Input**: el pedido del autor del 2026-12-06, después del tag `ola-4`: el escenario de k6 que comprometen D-15, D-19 y D-27, con las cuatro aclaraciones de la spec.

## Summary

Un escenario de k6, el mismo para todos los cierres de ola. Puebla el sistema vacío del runner, mide la importación de 1.000 docentes ficticios y simula 50 usuarios en el pico de inicio de periodo, con el sistema limitado a 2 CPU. Deja un informe que dice, meta por meta, si se cumplió.

- **El escenario** (research §1, §3, §5): `pruebas/k6/escenario.js`.
  - `setup()` comprueba que el sistema está vacío y lo puebla: las 10 cargas, los 1.000 docentes medidos, la política, los coordinadores y el distributivo.
  - El pico tiene tres perfiles con `ramping-vus`: 35 Coordinadores, 10 Vicerrector y Responsable, y 5 Talento Humano.
- **Las metas** (§6):
  - la validación en línea, con un p95 menor de 1 s;
  - la importación, en menos de 60 s;
  - los errores (5xx o tiempo agotado), menos del 1 %;
  - al menos 50 usuarios;
  - y los checks, para que un escenario roto no parezca cumplido.
  
  Una meta no cumplida no falla el cierre.
- **Los docentes ficticios** (§4): `pruebas/k6/generar_docentes.py` copia filas válidas de `06_docentes.csv` con pasaporte `K6NNNN`.
- **La ejecución** (§2, §7): `pruebas/k6/medir.sh`. Corre k6 en Docker con el generador en otras CPU, y pone el perfil en las CPU 0 y 1 mientras mide.
- **El cierre** (contracts/cierre-ola.md): k6 siempre y antes que ZAP; el informe va en `k6/` y en el resumen del run.
- **D-135** (§9) registra todo esto. No amplía el alcance.

## Technical Context

**Language/Version**: JavaScript (k6 2.4.0, módulos ES) · Bash · Python 3 (biblioteca estándar) · YAML de GitHub Actions

**Primary Dependencies**:
- La imagen `grafana/k6:2.4.0`, fijada por *digest*. Es del 2026-11-12, así que cumple D-81.
- Se quitan las acciones `grafana/setup-k6-action` y `grafana/run-k6-action`.
- Sin bibliotecas remotas de k6 (`jslib.k6.io`).

**Storage**: ninguno. El archivo de docentes es temporal y el informe va a `k6/`, que Git ignora.

**Testing**: no hay código de producción nuevo.
- **El generador:** se prueba con su salida. La subida real de los 1.000 en la corrida local es la prueba de que el archivo es válido.
- **El escenario:** se prueba corriéndolo. Primero una corrida corta (`SOSTENIDO=30s`), después la completa en el perfil aislado `mdd072prueba`, y por último el cierre a mano en la rama (quickstart §1 a §3).
- **Los casos de quickstart §2:** el sistema no vacío, una meta no cumplida, las CPU devueltas, sin secretos y la demo protegida.
- **Shellcheck** de `medir.sh`, **actionlint** del workflow y **Gitleaks** de la rama.

**Target Platform**:
- el runner `ubuntu-latest` (4 vCPU), con el perfil consolidado de `.env.ejemplo`;
- el equipo del autor (12 CPU), con un perfil aislado.

**Project Type**: herramientas de prueba y CI en el monorepo: `pruebas/k6/` y `.github/workflows/cierre-ola.yml`.

**Performance Goals**: las del escenario, como metas que se miden. No son las de este código.
- La corrida completa, con la población, dura de 10 a 12 min.
- El cierre, con ZAP, sigue por debajo de los 150 min del job.

**Constraints**:
- Ni secretos reales ni datos personales: la clave ficticia del ejemplo, pasaportes `K6` y nombres de una lista fija (FR-008).
- Nunca correr contra la demo (`-p mdd`).
- Las CPU vuelven a su estado aunque la corrida falle.
- Los límites de memoria del perfil (R-19) no cambian.

**Scale/Scope**:
- **Archivos nuevos:** `pruebas/k6/escenario.js`, `pruebas/k6/medir.sh` y `pruebas/k6/generar_docentes.py`.
- **Archivos que cambian:** `cierre-ola.yml`, `.gitignore` y `docs/decisiones.md` (D-135).
- **Endpoints nuevos:** ninguno. **Códigos de error:** ninguno.
- **Estimación:** 8 h de las 15 h que la planificación tiene para «Medición con k6 de un solo escenario (D-19)»:
  - el escenario y el generador, 4 h;
  - `medir.sh` y el workflow, 1,5 h;
  - las corridas, 1,5 h;
  - la decisión, la evidencia y los documentos, 1 h.

## Constitution Check

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I y II. Capas y DDD | No toca el backend. | ✅ N/A |
| III. Lenguaje ubicuo | «Validación en línea», «sugerencia», «propuesta», «parcial» y «carga» como en el glosario y en los contratos. Las acciones del informe se nombran así. | ✅ |
| IV. API primero | El escenario usa solo operaciones públicas de los contratos, por el API Gateway. No usa rutas internas. | ✅ |
| V. Límites | Sin acceso a la base. Cada proceso se ejercita por su API. | ✅ |
| VI. Las reglas son datos | La política sale de la carga 07 de los datos de prueba. El escenario no conoce reglas: acepta el 409 de una regla dura como respuesta esperada. | ✅ |
| VII. Trazabilidad | El escenario escribe como cualquier usuario, y la bitácora registra lo suyo. El sistema del runner se descarta al terminar. | ✅ |
| VIII. Pruebas | No hay dominio nuevo. El escenario es en sí una prueba, y se verifica con corridas (quickstart). | ✅ |
| IX. Seguridad y datos personales | Datos ficticios (RNF-SEG-06): pasaportes `K6`, sin cédulas generadas. La clave entra por variable de entorno, sin valor en la línea de órdenes, y no va a ningún informe. Los tokens tampoco. | ✅ |
| X. Simplicidad y alcance | El escenario ya está en D-19, D-27 y la planificación (15 h). Sin infraestructura nueva: Docker, como ZAP. | ✅ |
| XI y XII | Sin módulos Java. Los scripts tienen su comentario de cabecera en español, como los de `deploy/`. | ✅ |
| XIII. Errores | Sin códigos nuevos. El escenario cuenta como esperados los códigos del catálogo de cada acción. | ✅ |
| XIV. Validación de las entradas | `medir.sh` valida su entorno antes de tocar nada. El generador valida las 26 columnas. | ✅ |
| §3 Rendimiento | «Se mide con k6 sobre el perfil consolidado y la meta se fija con lo medido» (D-15): es exactamente esto. | ✅ |
| §6.4 Decisiones | D-135 se registra antes de aplicar (T001). | ⏳ T001 |

**Resultado del gate:** pasa, con D-135 como primera tarea.

**Después del diseño:** sin cambios. Ninguna decisión de Phase 1 toca un principio.

## Project Structure

### Documentation (this feature)

```text
specs/072-escenario-k6/
├── spec.md
├── plan.md              # este archivo
├── research.md          # Phase 0
├── data-model.md        # Phase 1: el escenario, las acciones, las metas, el resultado
├── quickstart.md        # Phase 1
├── contracts/
│   └── cierre-ola.md    # el job, medir.sh y generar_docentes.py
├── checklists/requirements.md
└── tasks.md             # /speckit-tasks
```

### Source Code (repository root)

```text
pruebas/k6/
├── escenario.js           # setup() con la población y la importación; tres perfiles; metas; handleSummary
├── medir.sh               # comprueba, genera, limita CPU, corre k6 en Docker, traduce el código
└── generar_docentes.py    # 1.000 docentes ficticios a partir de 06_docentes.csv
.github/workflows/cierre-ola.yml   # k6 siempre, antes que ZAP; k6/ en el artefacto y en el resumen
.gitignore                         # k6/
docs/decisiones.md                 # D-135
```

**Structure Decision:** `pruebas/k6/` ya era la carpeta que el cierre buscaba. Los tres archivos van juntos porque solo se usan juntos. Los de `deploy/` son para los procesos y la demo.

## Complexity Tracking

Sin violaciones de la constitución que justificar.
