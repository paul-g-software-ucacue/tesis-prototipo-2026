# Implementation Plan: Tablero · Carga docente

**Branch**: `071-carga-docente` | **Date**: 2026-12-06 | **Spec**: [spec.md](spec.md)

**Input**: la historia 3 de D-131 (User Story 3 y FR-006 de [la spec del tablero](../070-tablero-visual/spec.md)), como tercera pestaña (pedido del autor del 2026-12-06).

## Summary

Una tercera pestaña del tablero, «Carga docente», con las horas por carrera y por dedicación y la lista de docentes a los que les faltan o les sobran horas frente a su límite.

- **Quién calcula** (research §1 a §3): Generación, en una ruta interna nueva `…/carga-docente`, con las mismas funciones de los totales del docente (RF-27, D-75). Docentes agrega `carreraBase` a `/interno/docentes/activos`.
- **Qué viaja** (§4): una fila por docente, sin identificación; la SPA agrega por los filtros sin consultar.
- **El Dashboard** (§5): `GET /api/dashboard/periodos/{periodo}/carga`, con el permiso de D-130; Generación que falla va en `seccionesSinCargar`.
- **La SPA:** la pestaña `?vista=carga`, con cuatro indicadores, dos gráficos de barras y la lista.
- **El script:** pasos 19 a 22 en `probar_estado_periodo.sh`.
- **D-134** (§6): aprobada por el autor el 2026-12-06 y registrada.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript 5.9 (React 19) · Bash

**Primary Dependencies**: ninguna nueva. Los gráficos con `@mui/x-charts` 9.18.1, que ya está (D-132).

**Storage**: ninguno.

**Testing**:
- **Generación** (TDD, principio VIII): `CargaDocenteDelPeriodoTest` (la clase en la carrera de cada propuesta, un paralelo retirado que no cuenta, las no lectivas en la carrera base, un docente que ya no está activo, uno sin asignaciones, faltan y sobran, la invariante contra `CargaHoraria.calcular`) y la prueba de contrato de la ruta interna.
- **Docentes:** la prueba de contrato de `/interno/docentes/activos` con `carreraBase`.
- **Dashboard:** `CargaDocenteDelTableroTest` (las invariantes), `ConsultarCargaDocenteServicioTest`, `ClientesDelTableroTest` (+3) y `CargaDocenteContratoTest`.
- **SPA:** `carga.test.ts`, `Tablero.test.tsx` (+8) y Playwright con axe.
- **Punta a punta:** los pasos 19 a 22 y los demás scripts en el perfil aislado.

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web: Generación (`distributivo`), Docentes (`datos`), el Dashboard (`salida`), los contratos, la SPA y el script.

**Performance Goals**: una consulta HTTP más una interna, en una fracción de segundo con la demo. Los filtros no consultan. Peor caso, con Generación colgado: 5 s.

**Constraints**: principio V (solo contratos y token de proceso); VI (el límite y el tope son de la normativa del periodo, por `ReglasDelPeriodo`); IX (sin identificación); FR-007 (sin bitácora).

**Scale/Scope**:
- **HTTP:** 1 operación pública; 1 ruta interna nueva y 1 ampliada con un campo.
- **Dominio nuevo:** `CargaDocenteDelPeriodo` (Generación) y `CargaDocenteDelTablero` (Dashboard).
- **SPA:** 1 pestaña, 1 módulo de funciones puras. **Script:** 4 pasos. **Códigos de error:** ninguno nuevo.
- **Estimación:** 12 h (D-131): Generación y Docentes 3,5 h; Dashboard 2,5 h; SPA 4,5 h; script, verificación y evidencia 1,5 h.

## Constitution Check

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | Dominio sin Spring en Generación y en el Dashboard; casos de uso que orquestan puertos. | ✅ |
| II. DDD según el subdominio | La carga es de Generación (subdominio central); el Dashboard es un modelo de lectura. | ✅ |
| III. Lenguaje ubicuo | «Carga horaria», «límite», «dedicación» y «carrera base» ya están en el glosario. | ✅ |
| IV. API primero | Los contratos antes del código. | ✅ |
| V. Límites | Solo HTTP con contratos, token de proceso y plazo. Sin escrituras. | ✅ |
| VI. Las reglas son datos | El tope de RN-02 sale de la normativa del periodo; el Dashboard y la SPA no lo conocen. | ✅ |
| VII. Trazabilidad | Solo lectura. | ✅ |
| VIII. Pruebas | Primero `CargaDocenteDelPeriodoTest` y `CargaDocenteDelTableroTest`; contratos con swagger-request-validator. | ✅ |
| IX. Seguridad y datos personales | El permiso de D-130; la ruta interna solo con `PROCESO`; sin números de identificación. | ✅ |
| X. Simplicidad y alcance | La historia 3 entra con D-134 (aprobada), 12 h de la holgura. Sin tablas, eventos ni dependencias. | ✅ |
| XI y XII | Sin módulos nuevos. JavaDoc en español. | ✅ |
| XIII. Errores | Sin códigos nuevos. | ✅ |
| XIV. Validación de las entradas | El periodo con el patrón común; las respuestas internas se leen con su esquema. | ✅ |
| §6.4 Decisiones | D-134, aprobada por el autor el 2026-12-06 y registrada. | ✅ |

**Resultado del gate:** pasa, con D-134 registrada.

## Project Structure

```text
contratos/
├── generacion/openapi.yaml        # /interno/…/carga-docente y sus esquemas
├── docentes/openapi.yaml          # DocenteActivo.carreraBase
└── dashboard/openapi.yaml         # /api/dashboard/periodos/{periodo}/carga
backend/servicios/
├── docentes/…/InternoDocentesControlador.java
├── generacion/…/dominio/{CargaDocenteDelPeriodo,CargaDeDocente,HorasEnCarrera,DocenteActivo}.java
├── generacion/…/puertos/entrada/ConsultarCargaDocente.java
├── generacion/…/aplicacion/ConsultarCargaDocenteServicio.java
├── generacion/…/adaptadores/{entrada/InternoGeneracionControlador,salida/DatosDesdeProcesoDatos}.java
└── dashboard/…/{dominio/CargaDocenteDelTablero,SeccionDeLaCarga, puertos/…/ConsultarCargaDocente, CargaDocenteDeGeneracion,
                aplicacion/ConsultarCargaDocenteServicio, adaptadores/salida/CargaDocenteDesdeGeneracion,
                adaptadores/entrada/RecorridoDelPeriodoControlador}.java
frontend/src/pantallas/tablero/
├── carga.ts, carga.test.ts, CargaDocente.tsx
├── consultas.ts (useCarga), datosDePrueba.ts, Tablero.tsx, Tablero.test.tsx
frontend/e2e/tablero.spec.ts
deploy/probar_estado_periodo.sh    # pasos 19 a 22
docs/decisiones.md                 # D-134
```

**Structure Decision**: la misma de las historias 1 y 2; nada nuevo fuera de estos archivos.

## Complexity Tracking

Sin violaciones que justificar.
