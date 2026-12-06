# Implementation Plan: Tablero visual del distributivo (historia 1)

**Branch**: `070-tablero-visual` | **Date**: 2026-12-05 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/070-tablero-visual/spec.md` (RF-49, D-131)

## Summary

D-131 trae RF-49 al prototipo en dos historias. Este plan es el de la **historia 1**: la pestaña «Tablero» junto a «Estado del periodo», sus filtros por periodo, unidad y carrera, la lectura de cada gráfico como tabla y el bloque «Etapas y aprobaciones» (User Stories 1 y 5). La historia 2 («Avance por carrera») tendrá su propio plan, sobre esta.

- **Dónde** (research §1): el Dashboard (proceso `salida`), con `GET /api/dashboard/periodos/{periodo}/recorrido`. No guarda nada (D-130).
- **Las fuentes** (§2 a §5):
  - **Validación OCS**, ruta interna nueva `…/recorrido`: los tramos de cada etapa con su plazo evaluado por su dueño (`Plazo`, D-114) y los eventos con el rol con el que actuó cada quien;
  - **Usuarios**, ruta interna nueva `/interno/usuarios/nombres`: el nombre de cada cuenta;
  - **Firma**, la ruta por versión de D-120, con el rótulo, el firmante y la fecha de cada paso como campos opcionales;
  - **Académico**, la ruta de carreras, con la sede como campo opcional.
- **Quién** (§1): los mismos seis roles que «Estado del periodo», con `AlcanceDeCarrera.sobreTodo`.
- **Filtros** (§6): el periodo consulta de nuevo; la unidad y la carrera filtran en la SPA; todo queda en la dirección.
- **Fallas** (§7): dos tandas en paralelo, `RECORRIDO` y `FIRMAS` en `seccionesSinCargar`, siempre un 200.
- **SPA** (§8): las pestañas, `@mui/x-charts` 9.18.1 para las barras y `@mui/x-tree-view` 9.18.0 para el árbol, con carga diferida.
- **El script** (§9): pasos nuevos en `probar_estado_periodo.sh`.
- **D-132** (§10): el diseño, aprobado y registrado.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript 5.9 (React 19) · Bash

**Primary Dependencies**:
- **Backend:** nada externo nuevo. El Dashboard ya usa `plataforma:eventos` (D-130).
- **SPA:** `@mui/x-charts` 9.18.1 y `@mui/x-tree-view` 9.18.0 (MIT, de MUI; piden MUI 7.3 o 9 y React 17 a 19).

**Storage**: ninguno. Ningún servicio cambia su esquema.

**Testing**:
- **Validación OCS** (TDD, principio VIII): `RecorridoDelProcesoTest` (los tramos, una etapa repetida tras una devolución desde la revisión o un rechazo en firma, el plazo de un tramo cerrado a tiempo y vencido, el actual, PUBLICADO sin plazo, el rol de cada tipo de evento) y la prueba de contrato de la ruta interna.
- **Usuarios, Firma y Académico:** las pruebas de contrato de sus rutas internas (contracts/internas.md).
- **Dashboard:**
  - `RecorridoDelPeriodoTest`: las invariantes;
  - `ConsultarRecorridoDelPeriodoServicioTest`: sin distributivo (sin la segunda tanda), cada puerto que falla, las dos tandas en paralelo, «sistema» sin consultar a Usuarios, las versiones que llegaron a firma;
  - los adaptadores, con `ConsultasEntreProcesos` simulado;
  - `RecorridoDelPeriodoContratoTest`: swagger-request-validator y tokens de la matriz D-16.
- **SPA:** Vitest (`Tablero.test.tsx`, `PestanasDelDashboard.test.tsx`) y Playwright con axe (`e2e/tablero.spec.ts`).
- **Punta a punta:** los pasos 9 a 14 de `probar_estado_periodo.sh` y los demás scripts en el perfil aislado.

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web: el Dashboard (`salida`), una ruta interna en Validación OCS y en Firma (`distributivo`), en Usuarios (`identidad`) y en Académico (`datos`), los contratos, la SPA y el script.

**Performance Goals**:
- **Normal:** una consulta HTTP más 4 internas o más (una por versión que llegó a firma), en dos tandas: una fracción de segundo con la demo. Los filtros de unidad y carrera no consultan (SC-003).
- **Peor caso:** con un proceso colgado, 10 s, como el estado del periodo.

**Constraints**:
- **Principio V:** solo contratos y token de proceso, con plazo.
- **Principio VI:** los plazos los evalúa Validación OCS con su `Plazo`; el Dashboard no recalcula.
- **Principio IX:** la ruta de nombres devuelve solo cuenta y nombre; las observaciones ya las leen estos roles en el flujo público.
- **FR-013:** sin bitácora.
- **Regla de versiones** (D-81): dependencias con dos semanas o más de publicadas.

**Scale/Scope**:
- **HTTP:** 1 operación pública; 2 rutas internas nuevas y 2 ampliadas con campos opcionales.
- **Dominio nuevo:** `RecorridoDelProceso` (Validación OCS) y `RecorridoDelPeriodo` (Dashboard).
- **Dashboard:** 1 caso de uso, 4 puertos de salida (2 reusados de D-130 con campos nuevos).
- **SPA:** 1 pantalla, 1 ruta diferida, las pestañas, 2 dependencias.
- **Script:** 6 pasos nuevos. **Decisión:** D-132. **Códigos de error:** ninguno nuevo.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | Dominio sin Spring en Validación OCS y en el Dashboard; el caso de uso orquesta puertos; los adaptadores traducen. | ✅ |
| II. DDD según el subdominio | Los tramos y sus plazos son del flujo (subdominio central de Aprobación); el Dashboard es un modelo de lectura. | ✅ |
| III. Lenguaje ubicuo | «Tablero» entra al glosario (D-131). «Recorrido» y «tramo» se definen en data-model; ningún término choca con el glosario. | ✅ |
| IV. API primero | El contrato del Dashboard y los de las rutas internas van antes del código. | ✅ |
| V. Límites | Solo HTTP con contratos, token de proceso y plazo. Sin escrituras. | ✅ |
| VI. Las reglas son datos | El plazo de cada tramo lo evalúa Validación OCS con los días de la configuración del proceso. | ✅ |
| VII. Trazabilidad | Solo lectura; los eventos son las transiciones que ya se guardan. | ✅ |
| VIII. Pruebas | Primero `RecorridoDelProcesoTest` y `RecorridoDelPeriodoTest`; contratos con swagger-request-validator. | ✅ |
| IX. Seguridad y datos personales | El mismo permiso de D-130; las rutas internas solo con `PROCESO`; los nombres sin identificación. | ✅ |
| X. Simplicidad y alcance | RF-49 entra por D-131 (aprobada, 26 h). Sin tablas, eventos ni sondeo; los filtros de unidad y carrera no consultan. Dos dependencias de la misma familia que la SPA ya usa. | ✅ |
| XI y XII | Sin módulos nuevos. JavaDoc en español. | ✅ |
| XIII. Errores | Sin códigos nuevos: `VALIDACIONOCS_SIN_DISTRIBUTIVO` y `COMUN_SOLICITUD_INVALIDA` ya existen. | ✅ |
| XIV. Validación de las entradas | El periodo con el patrón común; la lista de cuentas de 1 a 200, con su patrón; las respuestas internas se leen con su esquema. | ✅ |
| §6.4 Decisiones | D-131 y D-132, aprobadas por el autor el 2026-12-05 y registradas en `docs/decisiones.md`. | ✅ |

**Resultado del gate antes de la fase 0:** pasa con D-131 aprobada.

**Revisión después de la fase 1:** pasa, con D-132 registrada. Al implementar hay que revisar:
- que `ApplicationModules.verify()` de `identidad` acepte el controlador interno nuevo de Usuarios;
- el peso del paquete de la SPA: la ruta `/tablero` diferida no debe sumar los gráficos al paquete inicial;
- Grype y el SBOM con las dos dependencias nuevas.

## Project Structure

### Documentation (this feature)

```text
specs/070-tablero-visual/
├── spec.md
├── plan.md                  # este archivo (historia 1)
├── research.md              # fase 0
├── data-model.md            # fase 1
├── quickstart.md            # fase 1
├── contracts/
│   ├── dashboard.md
│   ├── internas.md
│   ├── spa.md
│   └── demostracion.md
├── checklists/
│   └── requirements.md
├── evidencia.md             # al implementar
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
backend/servicios/validacionocs/
  dominio/                             # RecorridoDelProceso, TramoDeEtapa, EventoDelRecorrido
  adaptadores/entrada/                 # InternoValidacionocsControlador: …/recorrido
backend/servicios/usuarios/            # la ruta interna de nombres
backend/servicios/firma/               # PasoDeLaVersion: rótulo, firmante y fecha
backend/servicios/academico/           # NombreDeCarrera: la sede
backend/servicios/dashboard/
  dominio/                             # RecorridoDelPeriodo y sus partes, SeccionDelRecorrido
  puertos/entrada/                     # ConsultarRecorridoDelPeriodo
  puertos/salida/                      # RecorridoDelProceso, FirmasDeVersiones, NombresDeUsuarios,
                                       # NombresDeCarreras (con la sede)
  aplicacion/                          # ConsultarRecorridoDelPeriodoServicio (dos tandas)
  adaptadores/entrada/                 # RecorridoDelPeriodoControlador
  adaptadores/salida/                  # RecorridoDesdeAprobacion, FirmasDesdeFirma,
                                       # NombresDesdeUsuarios, NombresDesdeAcademico
                                       # (salida ya conoce identidad, distributivo y datos)
contratos/dashboard, validacionocs, usuarios, firma, academico (openapi.yaml)
frontend/package.json                  # @mui/x-charts, @mui/x-tree-view, generar:api
frontend/src/pantallas/tablero/        # Tablero.tsx, consultas.ts, sus pruebas
frontend/src/pantallas/estado-del-periodo/PestanasDelDashboard.tsx
frontend/src/rutas.tsx                 # /tablero con React.lazy
frontend/e2e/tablero.spec.ts
deploy/probar_estado_periodo.sh        # pasos 9 a 14
docs/decisiones.md                     # D-131 (registrada) y D-132
```

**Structure Decision**: el tablero es del Dashboard (D-17, D-131), que solo junta; los tramos y sus plazos se calculan en Validación OCS, dueño del flujo, para que coincidan con la tarjeta del flujo. La SPA filtra lo que ya tiene y solo vuelve a consultar al cambiar de periodo.

## Fases de implementación (guía para /speckit-tasks)

1. **Base:** D-131 y D-132 ya registradas; los contratos; los tipos generados del backend y de la SPA; las dos dependencias.
2. **Rutas internas,** con sus pruebas: Validación OCS (dominio primero), Usuarios, Firma y Académico.
3. **Dashboard:** el dominio, el caso de uso con las dos tandas, los adaptadores, el controlador, la prueba de contrato y la cobertura.
4. **SPA:** las pestañas, la ruta diferida, la pantalla con sus filtros, el gráfico con su tabla y el árbol; Vitest y Playwright con axe.
5. **Script y cierre:** los pasos 9 a 14; todos los scripts en el perfil aislado; la evidencia con las horas reales (D-131); el PR, la fusión con tu aprobación, el despliegue y el PR de evidencia.

## Historia 2 y rediseño (D-133, agregado el 2026-12-05)

Después de revisar la historia 1 en el perfil local, el autor pidió que el filtro de carrera cambie las métricas, más métricas y un aspecto más visual, todo en el mismo PR (D-133). Sobre lo de la historia 1:

- **Generación:** ruta interna `GET /interno/generacion/periodos/{periodo}/inconsistencias/por-carrera` (`InconsistenciasPorCarrera`: `periodo`, `creado`, `version` y `carreras`, cada una con `carrera` opcional, `duras`, `blandas` y `justificadas`). El dominio `InconsistenciasPorCarrera.de(panel, version, oferta)` reparte cada entrada del panel según la regla de D-133; el servicio del panel comparte con él la carga de la versión y la oferta.
- **Dashboard:** `GET /api/dashboard/periodos/{periodo}/avance` (`AvanceDelPeriodo`: `periodo`, `consultadoEn`, `creado`, `seccionesSinCargar` [PARCIALES, INCONSISTENCIAS], y con `creado`, `parciales` y `inconsistencias`). Dos lecturas en paralelo, con `Lectura` y la ruta de Validación OCS que ya usa el estado del periodo.
- **SPA:** `useAvance(periodo)`; los indicadores se recalculan con las carreras visibles (etapa actual, parciales enviados, inconsistencias abiertas y devoluciones); el bloque «Avance por carrera» con la dona de parciales (al elegir un estado, sus carreras), la serie de envíos acumulados (`LineChart`), el histograma de puntualidad, las devoluciones por carrera y las inconsistencias en barras apiladas. Cada gráfico con «Ver como tabla». Estilo macOS solo en la pestaña: fondo blanco, `-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto`, filtros centrados, paleta con contraste de 3:1 o más.
- **Script:** pasos 15 a 18 en `deploy/probar_estado_periodo.sh`: el avance sin distributivo; los parciales iguales al flujo; las inconsistencias por carrera que suman el panel, con 403 y 401; y sin bitácora.

## Complexity Tracking

| Pieza | Por qué hace falta | Alternativa más simple descartada porque |
|---|---|---|
| Una ruta interna nueva en Validación OCS | Los plazos de cada tramo son una regla del flujo (principio VI). | Calcularlos en el Dashboard: dos lugares con la misma regla, que pueden no coincidir. |
| Una ruta interna nueva en Usuarios | Las transiciones guardan la cuenta, no el nombre. | Mostrar la cuenta: «vicerrectorado.demo» no dice nada a quien lee el tablero. |
| Dos dependencias de la SPA | Ejes, escalas, árbol y accesibilidad para cuatro bloques. | Dibujar con CSS y `List`: hay que escribir a mano el patrón de árbol accesible y los gráficos. |
