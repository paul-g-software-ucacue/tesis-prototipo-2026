# Implementation Plan: Ver el estado del periodo

**Branch**: `069-estado-periodo` | **Date**: 2026-12-05 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/069-estado-periodo/spec.md` (issue #34, F02-H03)

## Summary

Una pantalla de solo lectura, «Estado del periodo», junta para el periodo elegido:
- la etapa del distributivo con su versión y su plazo;
- el estado del parcial de cada carrera;
- la cadena de firmas;
- las inconsistencias abiertas.

La abren los seis roles con lectura del distributivo de toda la institución.

- **Dónde** (research §1): el servicio Dashboard (proceso `salida`), con su primera operación de negocio, `GET /api/dashboard/periodos/{periodo}/estado`. No guarda nada.
- **Las fuentes** (§1 y §2): tres rutas internas nuevas, cada una sobre el caso de uso de su pantalla, con una respuesta mínima:
  - Aprobación: el flujo;
  - Firma: el documento y su cadena;
  - Generación: la cuenta de inconsistencias abiertas.

  Se suma la ruta interna de nombres de carreras de Académico, que ya existe.
- **Quién** (§3): `DISTRIBUTIVO:LECTURA` sobre toda la institución. Lo dice un método nuevo, `AlcanceDeCarrera.sobreTodo`, en la plataforma; en la SPA, `sobreTodo` en `PermisoRequerido`.
- **El enlace al panel** (§4): solo si la sesión puede abrirlo; lo decide la SPA.
- **Fallas** (§5):
  - dos tandas en paralelo, con hilos virtuales y 5 s de plazo cada consulta;
  - una sección que falla va en `seccionesSinCargar`, y las demás se responden;
  - siempre un 200.
- **El selector** (§6): `listarPeriodos` y `usePeriodoElegido`, como las otras pantallas. El estado académico sale de esa lista.
- **Sin bitácora** (§8).
- **El script** (§9): `probar_estado_periodo.sh` y su paso en CI.
- **D-130** (§10), aprobada por el autor y registrada en `docs/decisiones.md`.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript 5.9 (React 19) · Bash

**Primary Dependencies**:
- **Dashboard:** `project(':plataforma:eventos')`, para `ConsultasEntreProcesos` y el token de proceso, como Reporting.
- **Nada externo nuevo.**

**Storage**: ninguno. Ni el Dashboard ni los dueños cambian su esquema.

**Testing**:
- **Dominio del Dashboard** (TDD, principio VIII):
  - `EstadoDelPeriodoTest`: las invariantes de `creado` y de las secciones;
  - `FirmasDelPeriodoTest`: `pendientes()`;
  - `DistributivoDelPeriodoTest`: los conteos por estado.
- **Aplicación (con dobles de los puertos):** `EstadoDelPeriodoServicioTest`:
  - sin distributivo, sin consultas a Firma ni Generación;
  - cada puerto que falla con `ProcesoConError` o `ProcesoSinRespuesta`;
  - los nombres que fallan;
  - el flujo que falla;
  - las dos tandas en paralelo: un doble lento no suma su espera a la de los demás.
- **Adaptadores del Dashboard:**
  - los cuatro `…Desde…`, con un `ConsultasEntreProcesos` simulado, como en Reporting: respuestas válidas, campos faltantes, enums desconocidos y 404;
  - `EstadoDelPeriodoContratoTest`: swagger-request-validator y tokens con reclamos reales.
- **Rutas internas:** pruebas de contrato en Validación OCS, Firma y Generación (contracts/internas.md).
- **Plataforma:** `AlcanceDeCarreraTest` con `sobreTodo`; `AutoridadesDelTokenTest` no cambia.
- **SPA:**
  - Vitest: `EstadoDelPeriodo.test.tsx`, `permisos.test.ts` y `Marco.test.tsx`;
  - Playwright con axe: `e2e/estado-del-periodo.spec.ts`.
- **Punta a punta:** `probar_estado_periodo.sh` y los demás scripts en el perfil consolidado aislado.

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web, con estas partes:
- el módulo `dashboard` (proceso `salida`);
- una ruta interna en tres módulos del proceso `distributivo`;
- la plataforma (`errores-nucleo`);
- los contratos, la SPA y los scripts.

**Performance Goals**:
- **Normal:** la vista responde en una consulta HTTP más cuatro internas en dos tandas, en una fracción de segundo con la demo.
- **Peor caso:** con un proceso colgado, 10 s.
- **SC-001** (menos de 30 s) es del usuario y lo mide el autor.

**Constraints**:
- **Principio V:** el Dashboard solo usa contratos y no lee tablas ajenas; toda llamada entre procesos tiene plazo.
- **Principio IX:** las respuestas internas son mínimas (sin observaciones, transiciones ni detalle de inconsistencias).
- **FR-010:** consultar no deja entradas en la bitácora.
- **Principio VIII:** 60 % de líneas por módulo.

**Scale/Scope**:
- **Operaciones HTTP:** 1 pública (Dashboard) y 3 internas (Validación OCS, Firma y Generación).
- **Plataforma:** 1 método nuevo (`AlcanceDeCarrera.sobreTodo`).
- **Dashboard:**
  - 1 caso de uso con su puerto de entrada;
  - 4 puertos de salida con sus adaptadores;
  - el dominio: `EstadoDelPeriodo` y sus partes.
- **SPA:** 1 pantalla, 1 ruta, 1 entrada del menú y `sobreTodo` en los permisos.
- **Script:** 1 nuevo, más su paso en CI.
- **Decisión:** 1 (D-130).
- **Códigos de error:** ninguno nuevo.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | El dominio del Dashboard son records sin Spring. El caso de uso orquesta los puertos. Los adaptadores de salida traducen las respuestas internas, y el de entrada lee el token. | ✅ |
| II. DDD según el subdominio | Publicación y consulta es de soporte: un modelo de lectura simple, sin agregados. Cada dato sigue siendo de su dueño (MD-01, MD-04, MD-05). | ✅ |
| III. Lenguaje ubicuo | «Estado del periodo» ya está en el glosario (D-17); también «firma pendiente» e «inconsistencia abierta». Ningún término nuevo. | ✅ |
| IV. API primero | Los contratos del Dashboard y de las tres rutas internas van antes del código ([contracts/](contracts/)). | ✅ |
| V. Límites | Solo por HTTP, con contratos, token de proceso y plazo. Ninguna transacción cruza servicios: no hay escrituras. | ✅ |
| VI. Las reglas son datos | El plazo y las severidades se leen de sus dueños, que los toman de la configuración y de la normativa. El Dashboard no recalcula nada. | ✅ |
| VII. Inmutabilidad y trazabilidad | Solo lectura. Nada que auditar (FR-010), como las otras consultas. | ✅ |
| VIII. Pruebas | Primero el dominio y el caso de uso, con dobles. Los contratos, con swagger-request-validator. | ✅ |
| IX. Seguridad y datos personales | Mínimo privilegio: la lectura sobre toda la institución, sin permiso nuevo. Las rutas internas solo con el rol `PROCESO`. Respuestas mínimas: los firmantes son los nombres impresos en el PDF, sin identificación ni usuario. | ✅ |
| X. Simplicidad | Sin tablas, eventos ni sondeo. Reusa los casos de uso de las pantallas, `ConsultasEntreProcesos`, `usePeriodoElegido` y `AvisoDeError`. | ✅ |
| XI y XII | Sin módulos nuevos: el Dashboard ya existe. JavaDoc en español. | ✅ |
| XIII. Errores | Sin códigos nuevos. Las fallas de otros procesos no son errores de la operación (`seccionesSinCargar`), y las rutas internas reusan los 404 y 409 que ya existen. | ✅ |
| XIV. Validación de las entradas | El periodo, con el patrón común. Las respuestas internas se leen con su esquema; una inválida es `ProcesoConError` y su sección queda sin cargar. | ✅ |
| §6.4 Decisiones | D-130, aprobada por el autor el 2026-12-05 y registrada en `docs/decisiones.md`. Precisa D-17. | ✅ |

**Resultado del gate antes de la fase 0:** pasa. D-130 quedó aprobada y registrada. No hay violaciones que justificar.

**Revisión después de la fase 1:** pasa. El diseño no agregó tablas, eventos ni dependencias externas. Al implementar hay que revisar dos cosas:
- que `ApplicationModules.verify()` del proceso `salida` acepte que el Dashboard use `plataforma:eventos`, como Reporting;
- que el Dashboard tenga la clave de proceso de `salida`, `MDD_CLAVE_PROCESO_SALIDA`, que ya comparte con Reporting.

## Project Structure

### Documentation (this feature)

```text
specs/069-estado-periodo/
├── spec.md
├── plan.md                  # este archivo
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
├── evidencia.md             # se crea al implementar
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
backend/plataforma/errores-nucleo/     # AlcanceDeCarrera.sobreTodo
backend/servicios/dashboard/           # build.gradle (plataforma:eventos)
  dominio/                             # EstadoDelPeriodo, DistributivoDelPeriodo, FirmasDelPeriodo,
                                       # InconsistenciasAbiertas, Seccion y sus partes
  puertos/entrada/                     # ConsultarEstadoDelPeriodo
  puertos/salida/                      # FlujoDelPeriodo, DocumentoDelPeriodo, InconsistenciasDelPeriodo,
                                       # NombresDeCarreras
  aplicacion/                          # ConsultarEstadoDelPeriodoServicio (las dos tandas)
  adaptadores/entrada/                 # EstadoDelPeriodoControlador
  adaptadores/salida/                  # FlujoDesdeAprobacion, DocumentoDesdeFirma,
                                       # InconsistenciasDesdeGeneracion, NombresDesdeAcademico
  infraestructura/                     # ConfiguracionDashboard
backend/apps/salida/…/application.yaml # mdd.procesos.datos
backend/servicios/validacionocs/       # InternoValidacionocsControlador: la ruta del flujo
backend/servicios/firma/               # la ruta interna del documento
backend/servicios/generacion/          # la ruta interna de las inconsistencias abiertas
contratos/dashboard/openapi.yaml, contratos/{validacionocs,firma,generacion}/openapi.yaml
frontend/src/api/generado/             # tipos regenerados
frontend/src/sesion/                   # permisos.ts (sobreTodo), funcionalidades.ts
frontend/src/navegacion/Marco.tsx, frontend/src/rutas.tsx
frontend/src/pantallas/estado-del-periodo/
frontend/e2e/estado-del-periodo.spec.ts
deploy/probar_estado_periodo.sh, .github/workflows/perfil-consolidado.yml
docs/decisiones.md                     # D-130
```

**Structure Decision**: la vista es del Dashboard (D-17), que solo junta. Cada dato se sigue calculando en su dueño, con el mismo caso de uso de su pantalla, así que los números coinciden por construcción (SC-003). Las rutas internas son mínimas, para no atar al Dashboard a las respuestas públicas.

## Fases de implementación (guía para /speckit-tasks)

1. **Base:**
   - D-130 ya está registrada (aprobada el 2026-12-05);
   - los cuatro contratos, los tipos generados del backend y de la SPA, y `mdd.procesos.datos` en `salida`.
2. **Rutas internas,** con sus pruebas de contrato:
   - Validación OCS (el flujo y el estado de cada parcial);
   - Firma (el documento);
   - Generación (la cuenta).
3. **Dashboard:**
   - el dominio (TDD) y el caso de uso con las dos tandas y las fallas parciales;
   - los adaptadores de salida;
   - `AlcanceDeCarrera.sobreTodo` y el controlador;
   - la configuración y la prueba del contrato;
   - `ArquitecturaTest` y la cobertura.
4. **SPA:**
   - `sobreTodo` en los permisos;
   - la pantalla, la ruta y el menú;
   - Vitest, y Playwright con axe.
5. **Script y cierre:**
   - `probar_estado_periodo.sh` y su paso en CI;
   - la corrida completa en el perfil aislado;
   - la evidencia, el PR, la fusión con tu aprobación, el despliegue, tu comprobación (SC-001) y el PR de evidencia con `Closes #34`. Al cerrar #34 se pueden cerrar F02 (#4) y el hito de la ola 4.

## Complexity Tracking

| Pieza | Por qué hace falta | Alternativa más simple descartada porque |
|---|---|---|
| Tres rutas internas nuevas | El Rector, el OCS y Secretaría no pueden abrir el panel ni el documento firmable, y la vista no debe darles el detalle. | Que la SPA llame a las rutas públicas obliga a ampliar sus permisos. |
| Dos tandas en paralelo | Tres de las consultas van al mismo proceso; en serie, uno colgado cuesta 20 s. | En serie: la vista tarda hasta 20 s justo cuando algo falla. |
| `sobreTodo` en la plataforma y en la SPA | El Coordinador tiene `DISTRIBUTIVO:LECTURA:PROPIO`, y la vista es de toda la institución. | Un permiso nuevo cambia la matriz D-16 para un subconjunto que ya existe. |
