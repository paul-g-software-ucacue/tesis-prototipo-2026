# Implementation Plan: Consultar mi distributivo publicado

**Branch**: `062-mi-distributivo` | **Date**: 2026-11-29 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/062-mi-distributivo/spec.md`

## Summary

Es la primera historia de F21. «Mi distributivo» es el reporte individual de F20-H01 (D-115) para el docente de la sesión. No hay un cálculo nuevo ni una tabla nueva.

**Quién es el docente** (research §1): Reporting pide la identificación de la cuenta a Usuarios por su ruta interna, `consultarIdentificacion` (D-102), con un adaptador propio. Nunca la toma del pedido. Una cuenta sin identificación da `REPORTING_CUENTA_SIN_DOCENTE` (409).

**El caso de uso** (§2): `ConsultarMiDistributivoServicio` resuelve la identificación y delega en `ConsultarReportes` y `DescargarReporte`. Así el contenido, los errores y la entrada `REPORTE_INDIVIDUAL_DESCARGADO` de cada descarga son los de F20-H01.

**La API** (§3): cuatro operaciones con `MI_DISTRIBUTIVO:LECTURA`, sin identificación en la ruta: las publicaciones, el distributivo, el PDF y el CSV. «Reportes» no cambia.

**La notificación** (§5): Aprobación lleva al rol Docente a `/mi-distributivo` en la publicación y en el inicio de la reforma. Los demás roles no cambian.

**La demo** (§6): `docente.demo` recibe la identificación `0109990341`, una docente ficticia con carga.

**La pantalla** (§7): «Mi distributivo», con los componentes del reporte de «Reportes» reutilizados.

**La demostración** (§8): R12 nuevo, y R1 y R5 ampliados.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript (React 19) · Bash en el script

**Primary Dependencies**: ninguna nueva.

**Storage**: sin cambios. Ni migraciones ni tablas; la bitácora usa `eventos_salida`, que ya existe.

**Testing**:
- **Aplicación de Reporting (Mockito en los puertos):** `ConsultarMiDistributivoServicioTest`.
- **Adaptadores:** `ClientesDeReportingTest`, con Usuarios.
- **Contrato:** `MiDistributivoContratoTest` y `ErroresReportingTest`.
- **Aprobación** (dominio central, TDD): `MensajesDeTransicionTest`.
- **Usuarios:** `CargaUsuariosDemoTest` sobre el archivo real.
- **SPA:** Vitest (`MiDistributivo.test.tsx`, `Marco.test.tsx`, `Reportes.test.tsx`) y Playwright con axe-core.
- **Arquitectura:** `ArquitecturaTest` y `ApplicationModules.verify()`.
- **Punta a punta:** R1, R5 y R12 ([contracts/demostracion.md](contracts/demostracion.md)).

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web:
- Reporting, en `salida`;
- Aprobación, en `distributivo`;
- Usuarios, en `identidad`;
- la SPA y el script.

**Performance Goals**: SC-006, menos de 2 s. Es el reporte individual de F20-H01 más una llamada interna a Usuarios.

**Constraints**:
- **Principio V:** Reporting no usa clases de Usuarios ni de Firma; el adaptador de la identificación es propio.
- **Principio IX:** la identificación no viaja en el token ni en el pedido; el permiso se valida en el backend.
- **FR-013:** las operaciones de «Reportes» no cambian.

**Scale/Scope**:
- **Reporting:**
  - dominio: 1 error nuevo;
  - puertos: 1 de entrada y 1 de salida nuevos;
  - aplicación: 1 servicio nuevo;
  - adaptadores: 1 controlador y 1 cliente nuevos, y el catálogo.
- **Aprobación:** `MensajesDeTransicion`.
- **Usuarios:** `usuarios-demo.yaml`.
- **Contratos:**
  - `reporting`: 1 tag, 4 operaciones y 1 respuesta;
  - `errores.md`: 1 código nuevo y 4 ampliados.
- **SPA:** 1 pantalla, 1 enlace y la extracción de 4 piezas de «Reportes».
- **Script:** 1 paso nuevo y 2 ampliados.
- **La decisión D-122.**

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | La identificación de la cuenta es un puerto de salida con su adaptador HTTP; el caso de uso solo orquesta; el controlador traduce. Sin lógica nueva en el dominio. | ✅ |
| II. DDD | Reporting es soporte: un caso de uso que compone los de F20-H01, sin agregados nuevos. Aprobación, central, solo cambia un enlace, con TDD. | ✅ |
| III. Lenguaje ubicuo | «Mi distributivo» es el nombre de la funcionalidad en la matriz D-16; «Reporte individual», «Versión publicada» y «Acuse» son del glosario. No hacen falta términos nuevos. | ✅ |
| IV. API primero | Las cuatro operaciones y el código nuevo van en el OpenAPI y en el catálogo antes del código. El enlace de Aprobación no cambia ningún contrato. | ✅ |
| V. Límites | Reporting lee a Usuarios por su ruta interna, con el token de proceso (ADR-023), y con un adaptador propio. | ✅ |
| VI. Las reglas son datos | No hay reglas nuevas. | ✅ |
| VII. Inmutabilidad | Sale de la versión publicada y del contenido congelado; cada descarga, a la bitácora antes de responder. | ✅ |
| VIII. Pruebas | Mockito solo en la aplicación; TDD en Aprobación; el contrato con sus errores; R12 compara con el reporte del Rector. | ✅ |
| IX. Seguridad | `MI_DISTRIBUTIVO:LECTURA` en el backend; la identificación nunca sale del pedido ni del token; la cuenta de la demo usa una docente ficticia. | ✅ |
| X. Simplicidad | Sin tablas ni cálculos nuevos; se reutilizan los casos de uso y los componentes de la SPA. | ✅ |
| XI. Diseño pragmático | No se generaliza «Reportes» para el docente: un caso de uso pequeño que delega. Las piezas de la SPA se exportan, no se rediseñan. | ✅ |
| XII. JavaDoc | Explica por qué la identificación sale de la cuenta y no del pedido, y por qué el adaptador no se comparte con Firma. | ✅ |
| XIII. Errores | Un código nuevo con todos sus campos; los demás se reutilizan. | ✅ |
| XIV. Validación | La única entrada es `periodo`, con el patrón que ya tiene. | ✅ |

**Post-diseño:** sin violaciones. Un ajuste fuera del alcance escrito de la spec: la identificación de `docente.demo` en el archivo de la demo, sin la cual el escenario del issue no se puede mostrar (research §6). Se registra en D-122.

La decisión D-122 se registra antes de implementar, con research §1 a §10.

## Project Structure

### Documentation (this feature)

```text
specs/062-mi-distributivo/
├── spec.md, plan.md, research.md, data-model.md, quickstart.md
├── contracts/ (reporting.md, aprobacion.md, spa.md, demostracion.md)
├── checklists/requirements.md
└── tasks.md            (/speckit-tasks)
```

### Source Code (repository root)

```text
contratos/reporting/openapi.yaml        MiDistributivo: listarMisPublicaciones, consultarMiDistributivo,
                                        descargarMiDistributivoPdf, descargarMiDistributivoCsv;
                                        responses/SinDocenteOSinPublicacion
contratos/comun/errores.md              REPORTING_CUENTA_SIN_DOCENTE; 4 ampliados

backend/servicios/reporting/
├── dominio/            CuentaSinDocente (nuevo)
├── puertos/entrada/    ConsultarMiDistributivo (nuevo)
├── puertos/salida/     IdentificacionDeCuentas (nuevo)
├── aplicacion/         ConsultarMiDistributivoServicio (nuevo)
├── adaptadores/entrada/ MiDistributivoControlador (nuevo), ErroresReporting
├── adaptadores/salida/ IdentificacionDesdeUsuarios (nuevo)
└── infraestructura/    ConfiguracionReporting

backend/servicios/validacionocs/dominio/  MensajesDeTransicion
backend/servicios/usuarios/src/main/resources/usuarios-demo.yaml

frontend/src/pantallas/mi-distributivo/   MiDistributivo.tsx, consultas.ts, MiDistributivo.test.tsx
frontend/src/pantallas/reportes/          Reportes.tsx (exporta Reporte, Descargas, DeLaPublicacion, AVISO_DEL_CSV)
frontend/src/navegacion/                  Marco.tsx (el enlace) y el router
frontend/e2e/mi-distributivo.spec.ts
deploy/probar_documento_firmable.sh       R12; R1 y R5 ampliados
docs/decisiones.md                        D-122
```

**Structure Decision**:
- «Mi distributivo» es de Publicación y consulta (Reporting, `salida`), donde ya está el reporte individual.
- Aprobación solo cambia el enlace del mensaje, y Usuarios, una cuenta de la demo.
- Firma, Generación, Notificaciones, el API Gateway y el despliegue no cambian.

## Riesgos

| Riesgo | Mitigación |
|---|---|
| Darle identificación a `docente.demo` cambia algo de Firma, que también la usa. | La docente elegida no ocupa un cargo firmante, y F1 se asigna por usuario, no por identificación (D-102). El script completo (R1 a R12 y los pasos de firma) lo confirma. |
| En el equipo de demostración, `docente.demo` ya existe con otra configuración. | `CargaUsuariosDemo` actualiza la identificación al arrancar. La verificación del equipo lo comprueba después de fusionar. |
| Extraer las piezas de «Reportes» cambia esa pantalla. | Es una exportación, sin cambiar el código; `Reportes.test.tsx` y su Playwright siguen igual. |
| Usuarios no responde y «Mi distributivo» no carga. | Es el error de proceso del catálogo (502 o 504), como cualquier consulta interna; la pantalla lo dice. |
| Un docente con dos cuentas, o una cuenta con la identificación de otro. | La identificación es única en Usuarios (`CargaUsuariosDemo` y la base lo exigen). Asociar una cuenta a una persona es del administrador. |

## Complexity Tracking

Sin violaciones que justificar.
