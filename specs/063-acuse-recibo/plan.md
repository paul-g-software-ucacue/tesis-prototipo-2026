# Implementation Plan: Registrar el acuse de recibo

**Branch**: `063-acuse-recibo` | **Date**: 2026-12-01 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/063-acuse-recibo/spec.md`

## Summary

Es la última historia de F21. El acuse es lo único que Publicación y consulta registra sobre el distributivo publicado, y no cambia la versión.

**El acuse** (research §1 a §3): una tabla `reporting.acuse` que solo admite agregar, con una restricción única por docente, periodo y versión. `RegistrarAcuseServicio` toma la identificación de la cuenta (D-122) y la versión publicada vigente, exige que el docente tenga carga en ella, y en una transacción inserta el acuse y su entrada `ACUSE_REGISTRADO` en la bitácora. Un segundo pedido, aunque llegue a la vez, responde 409 `REPORTING_ACUSE_YA_REGISTRADO` con la fecha del primero.

**En «Mi distributivo»** (§4): el estado del acuse (pendiente, registrado o con una versión anterior acusada) y el botón «Acusar recibo» con su confirmación, en dos operaciones nuevas del tag `MiDistributivo`.

**El seguimiento** (§5): el tag nuevo `Acuses`, con la lista de periodos y, por periodo, cada docente con carga en la versión vigente, su acuse y el resumen. La pantalla «Acuses» filtra por pendientes o acusados.

**El permiso** (§6): «Acuses: lectura», nuevo en la matriz D-16 por una migración de Roles, para el Vicerrector, Talento Humano y el Administrador (aclaración del 2026-12-01, D-123).

**La demostración** (§8): R13 nuevo; R1, R5 y R6 ampliados.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript (React 19) · SQL (PostgreSQL, Flyway) · Bash en el script

**Primary Dependencies**: ninguna nueva.

**Storage**:
- Reporting: `V4__acuse.sql`, la tabla `reporting.acuse` con su restricción única y su disparador.
- Roles: `V10__acuses_lectura.sql`, la funcionalidad y sus tres permisos.
- La bitácora usa `eventos_salida`, que ya existe.

**Testing**:
- **Dominio de Reporting:** `AcuseTest` y `SeguimientoDeAcusesTest`.
- **Aplicación (Mockito en los puertos):** `RegistrarAcuseServicioTest` y `ConsultarAcusesServicioTest`.
- **Adaptadores (Testcontainers):** `AcusesJdbcIntegrationTest`, con dos hilos a la vez y el disparador.
- **Contrato:** `MiDistributivoContratoTest` (ampliada), `AcusesContratoTest` y `ErroresReportingTest`.
- **Roles:** `MatrizD16IntegrationTest`.
- **SPA:** Vitest (`MiDistributivo.test.tsx`, `Acuses.test.tsx`, `Marco.test.tsx`) y Playwright con axe-core (`mi-distributivo.spec.ts`, `acuses.spec.ts`).
- **Arquitectura:** `ArquitecturaTest` y `ApplicationModules.verify()`.
- **Punta a punta:** R1, R5, R6 y R13 ([contracts/demostracion.md](contracts/demostracion.md)).

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web:
- Reporting, en `salida`;
- Roles, en `identidad`;
- la SPA y el script.

**Performance Goals**: SC-007, el seguimiento en menos de 2 s: una lectura de los docentes de la versión (la misma del reporte general) y una consulta indexada de los acuses del periodo.

**Constraints**:
- **Principio V:** Reporting no usa clases de Usuarios ni de Roles; el acuse es suyo.
- **Principio VII:** el acuse no se modifica ni se borra (disparador); con su entrada en la bitácora, en una transacción.
- **Principio IX:** el docente y la versión salen del servidor; los permisos se validan en el backend; el seguimiento, solo con «Acuses: lectura».
- **FR-020:** «Reportes» y lo que ya hace «Mi distributivo» no cambian.

**Scale/Scope**:
- **Reporting:**
  - dominio: `Acuse`, `AcuseYaRegistrado`, `EstadoDelAcuse` y `SeguimientoDeAcuses`;
  - puertos: 2 de entrada (`RegistrarAcuse`, `ConsultarAcuses`) y 1 de salida (`Acuses`) nuevos, y `RegistroEnBitacora` ampliado;
  - aplicación: 2 servicios nuevos;
  - adaptadores: `AcusesJdbc`, `AcusesControlador`, `MiDistributivoControlador` ampliado, la entrada de la bitácora y el catálogo;
  - una migración.
- **Roles:** una migración.
- **Contratos:**
  - `reporting`: 2 operaciones en `MiDistributivo`, el tag `Acuses` con 2, 4 esquemas y 1 respuesta;
  - `errores.md`: 1 código nuevo y 3 ampliados.
- **SPA:** la sección del acuse en «Mi distributivo», la pantalla «Acuses», 1 entrada del menú, 1 ruta y 1 funcionalidad.
- **Script:** 1 paso nuevo y 3 ampliados.
- **La decisión D-123** y el glosario («Seguimiento de los acuses»).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | El acuse es un tipo del dominio; el caso de uso orquesta los puertos y la transacción; la tabla y la bitácora están detrás de puertos de salida; los controladores traducen. | ✅ |
| II. DDD | Publicación y consulta, soporte: un registro que solo se agrega y un cálculo de seguimiento en el dominio, con pruebas unitarias. No toca agregados de Aprobación ni de Distributivo. | ✅ |
| III. Lenguaje ubicuo | `Acuse` y `AcuseRegistrado` son del glosario; «Seguimiento de los acuses» y «Acuses: lectura» entran al glosario antes del código. «Aprobación del docente» no se usa (C-06). | ✅ |
| IV. API primero | Las cuatro operaciones, sus esquemas y el código nuevo van en el OpenAPI y en el catálogo antes del código. | ✅ |
| V. Límites | Reporting lee a Usuarios, Aprobación y Generación por sus rutas internas, como en F21-H01; el permiso nuevo es un dato de Roles. | ✅ |
| VI. Las reglas son datos | El permiso nuevo es una fila de la matriz, no código. | ✅ |
| VII. Inmutabilidad | El acuse no se modifica ni se borra (disparador); su entrada en la bitácora va en la misma transacción. | ✅ |
| VIII. Pruebas | Unitarias en el dominio; Mockito solo en la aplicación; Testcontainers para la concurrencia y el disparador; contrato con todos sus errores; el script. | ✅ |
| IX. Seguridad | Identificación y versión del servidor; `MI_DISTRIBUTIVO:ESCRITURA` para registrar; `ACUSES:LECTURA`, el mínimo para el seguimiento. | ✅ |
| X. Simplicidad | Una tabla y un cálculo; el filtro, en la pantalla; reutiliza las piezas de «Mi distributivo» y «Reportes». | ✅ |
| XI. Diseño pragmático | No generaliza la bitácora ni las publicaciones: un tag pequeño con su propia lista de periodos. | ✅ |
| XII. JavaDoc | Explica por qué la restricción única y no una lectura previa, y por qué la versión no viene del pedido. | ✅ |
| XIII. Errores | Un código nuevo con todos sus campos y sus detalles; los demás se reutilizan. | ✅ |
| XIV. Validación | La única entrada es `periodo`, con el patrón que ya tiene; el `POST` no tiene cuerpo. | ✅ |

**Post-diseño:** sin violaciones. El cambio a la matriz D-16 está justificado por la aclaración del 2026-12-01 y se registra en D-123 antes de implementar.

## Project Structure

### Documentation (this feature)

```text
specs/063-acuse-recibo/
├── spec.md, plan.md, research.md, data-model.md, quickstart.md
├── contracts/ (reporting.md, roles.md, spa.md, demostracion.md)
├── checklists/requirements.md
└── tasks.md            (/speckit-tasks)
```

### Source Code (repository root)

```text
contratos/reporting/openapi.yaml        MiDistributivo: consultarMiAcuse, registrarMiAcuse;
                                        Acuses: listarPublicacionesDeAcuses, consultarAcuses;
                                        Acuse, AcuseDelDocente, EstadoDelAcuse, SeguimientoDeAcuses;
                                        responses/AcuseOSinDocenteOSinPublicacion
contratos/comun/errores.md              REPORTING_ACUSE_YA_REGISTRADO; 3 ampliados

backend/servicios/reporting/
├── dominio/            Acuse, AcuseYaRegistrado, EstadoDelAcuse, SeguimientoDeAcuses (nuevos)
├── puertos/entrada/    RegistrarAcuse, ConsultarAcuses (nuevos)
├── puertos/salida/     Acuses (nuevo), RegistroEnBitacora
├── aplicacion/         RegistrarAcuseServicio, ConsultarAcusesServicio (nuevos)
├── adaptadores/entrada/ AcusesControlador (nuevo), MiDistributivoControlador, ErroresReporting
├── adaptadores/salida/ AcusesJdbc (nuevo), RegistroEnBitacoraEventos
├── infraestructura/    ConfiguracionReporting
└── resources/db/migration/reporting/V4__acuse.sql

backend/servicios/roles/src/main/resources/db/migration/roles/V10__acuses_lectura.sql

frontend/src/pantallas/mi-distributivo/   la sección del acuse y su diálogo
frontend/src/pantallas/acuses/            Acuses.tsx, consultas.ts, Acuses.test.tsx
frontend/src/sesion/funcionalidades.ts    ACUSES
frontend/src/navegacion/Marco.tsx, rutas.tsx
frontend/e2e/mi-distributivo.spec.ts, acuses.spec.ts
deploy/probar_documento_firmable.sh       R13; R1, R5 y R6 ampliados
docs/decisiones.md                        D-123
```

**Structure Decision**:
- El acuse y el seguimiento son de Publicación y consulta (Reporting, `salida`), donde están «Mi distributivo» y los reportes.
- Roles solo suma una fila de la matriz.
- Aprobación, Generación, Firma, Notificaciones, Usuarios, el API Gateway y el despliegue no cambian.

## Riesgos

| Riesgo | Mitigación |
|---|---|
| Dos pedidos a la vez crean dos acuses. | La restricción única en la base y `on conflict do nothing`; probado con dos hilos (Testcontainers) y en R13 con dos pedidos simultáneos. |
| El acuse se guarda y su entrada en la bitácora no, o al revés. | Las dos en la misma transacción; el evento se guarda en `eventos_salida` y se entrega después (ADR-018), como en F19-H02. |
| La reforma se publica mientras el docente confirma. | La versión se lee al registrar, y la respuesta dice cuál se acusó; la pantalla vuelve a pedir el estado. |
| El permiso nuevo no llega a quien ya tenía sesión. | Las sesiones nuevas lo traen; la demo inicia sesión en cada paso. Se anota en las consecuencias de D-123. |
| Un docente de la versión sin cuenta en el sistema queda siempre pendiente. | Es lo que pide la spec (caso límite); el seguimiento lo dice, y darle una cuenta es del administrador. |
| `docente.demo` ya acusó en una corrida conservada del script. | R13 corre sobre una base vacía (el paso 0 lo exige); el quickstart lo advierte. |

## Complexity Tracking

Sin violaciones que justificar.
