# Implementation Plan: Ver los proyectos aprobados de mi unidad

**Branch**: `064-proyectos-unidad` | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/064-proyectos-unidad/spec.md` (issue #261, F08-H01)

## Summary

Es la primera historia de F08. Sigue el camino de la carrera del coordinador (F06-H05, `specs/030-carrera-coordinador`), ahora con la unidad del Gestor.

- **El dato, en Roles** (research §1 y §2): la tabla `unidad_de_gestor`, y dos operaciones para indicar y quitar la unidad. `asignarRoles` la borra al quitar el rol. Roles revisa el formato, pero no consulta a Académico, como en D-76.
- **El token la lleva** (§3): el reclamo `unidad` y la autoridad `UNIDAD_<código>`. Vale desde la próxima renovación de la sesión (D-62).
- **El alcance** (§4): `AlcanceDeUnidad`, hermana de `AlcanceDeCarrera`, con los cuatro permisos que abren la lectura de proyectos. Sin unidad: `COMUN_UNIDAD_SIN_INDICAR`.
- **La unidad de un proyecto** (§5): `TipoDeProyecto.gestion()`. Investigación es G07 y lo demás G06. Docentes filtra con la gestión de la unidad, que ya conoce por `Referencias`. Un proyecto de otra unidad responde 404, y una unidad no válida, `DOCENTES_UNIDAD_NO_VALIDA`.
- **Lo que el Gestor lee** (§6): `listarProyectos`, `consultarProyecto` y `consultarReferenciasDeDocentes` suman `PROYECTOS:LECTURA`. La escritura no cambia.
- **SPA** (§9):
  - «Proyectos» se abre con `PROYECTOS:LECTURA`, despliega los participantes de cada fila y filtra por asignabilidad;
  - «Roles de usuarios» suma la unidad.
- **D-124** y el término «Unidad del gestor» en el glosario (§10).
- **Demo y prueba** (§11): `poblar_demo.sh` le da `G-INV` a `gestion.demo`, y entra el script nuevo `deploy/probar_proyectos_unidad.sh`.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript 5.9 (React 19) · Bash

**Primary Dependencies**: ninguna nueva.

**Storage**: la migración `V11__unidad_del_gestor.sql` en el esquema `roles`, con la tabla nueva y las dos acciones nuevas de `registro_cambio`. Docentes no cambia su esquema.

**Testing**:
- **Dominio y plataforma, sin dobles:**
  - `TipoDeProyectoTest` (la gestión de cada tipo);
  - `ReferenciasTest` (`gestionDeUnidad`);
  - `AlcanceDeUnidadTest`;
  - `AutoridadesDelTokenTest`.
- **Aplicación, con Mockito:**
  - `AsignarUnidadServicioTest`;
  - `AsignarRolesServicioTest` (quitar el rol);
  - `ProyectosServiciosTest` (el filtro, el 404 de otra unidad, la unidad no válida);
  - `ConsultarAutorizacionServicioTest`.
- **Repositorio:** Testcontainers. Son `RepositoriosJdbcIntegrationTest` de Roles, con las acciones nuevas, y `RepositorioUnidadesDeGestoresJdbcIntegrationTest`.
- **Contrato y permisos:**
  - `ValidadorDeContrato` y `VerificadorDePermisos`;
  - `ProyectosContratoTest` (el Gestor, sus 403, 404 y 409, y el alcance total);
  - `RolesContratoTest`;
  - el emisor del token en Usuarios.
- **SPA:**
  - Vitest: `Proyectos.test.tsx`, `Roles.test.tsx` y `Marco.test.tsx`, donde el Gestor ahora ve «Proyectos»;
  - Playwright con axe.
- **Punta a punta:** `deploy/probar_proyectos_unidad.sh`.
- **Arquitectura:** `ArquitecturaTest` y `ApplicationModules.verify()`.

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web: 3 módulos de plataforma, 3 servicios (Roles, Usuarios y Docentes), los contratos, la SPA y los scripts.

**Performance Goals**: la lista de una unidad, en menos de 2 s (SC-007). Es la consulta de F03-H05 con un filtro en memoria sobre 11 proyectos.

**Constraints**:
- el filtro, siempre en el servidor (FR-007);
- ningún dato personal nuevo en el token, porque la unidad es un código;
- sin secretos nuevos ni cambios en el equipo, salvo `poblar_demo.sh`;
- la matriz D-16 no cambia;
- 60 % de líneas por módulo (principio VIII).

**Scale/Scope**:
- 2 operaciones nuevas en Roles, 3 operaciones de Docentes con un permiso más y 1 operación entre módulos ampliada (`consultarAutorizacion`);
- 1 migración;
- 1 reclamo nuevo en el token;
- 4 códigos de error;
- 2 clases nuevas de plataforma y 1 ampliada;
- 2 pantallas que cambian;
- 1 script nuevo y 1 ajustado;
- 1 decisión (D-124), 1 término nuevo del glosario y 1 ampliado.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | La regla del rol vive en la aplicación de Roles, y la unidad del proyecto en el dominio de Docentes. El token solo se lee en `AutoridadesDelToken`. El controlador calcula el alcance y el servicio recibe un `Optional`. | ✅ |
| II. DDD según el subdominio | Roles y Docentes (datos maestros) son de soporte, con CRUD rico. | ✅ |
| III. Lenguaje ubicuo | «Unidad del gestor» y la ampliación de «Proyecto aprobado» van al glosario antes del código. Los aprueba el autor al aprobar este plan (research §10). | ⏳ pendiente de aprobación |
| IV. API primero | Los contratos ([contracts/cambios.md](contracts/cambios.md)) van antes del código. | ✅ |
| V. Límites | Roles guarda un código, sin llave foránea a Académico. Docentes usa sus `Referencias`. Nadie importa tipos de otro servicio. | ✅ |
| VI. Las reglas son datos | La gestión de cada tipo de proyecto no es una regla de normativa: sale de POL 6, que es fija (V-02), como el catálogo de gestiones. | ✅ |
| VII. Inmutabilidad y trazabilidad | Cada cambio de la unidad queda en `roles.registro_cambio`, y una consulta no deja nada. | ✅ |
| VIII. Pruebas | Primero `TipoDeProyecto.gestion()`, `gestionDeUnidad`, `AlcanceDeUnidad` y la regla del rol. | ✅ |
| IX. Seguridad y datos personales | Mínimo privilegio: sin unidad no se ve nada, y una unidad de otra gestión tampoco. El filtro está en el servidor. Un proyecto ajeno da 404. Las referencias que se abren son catálogos, sin datos personales. | ✅ |
| X. Simplicidad | Un reclamo en el token, sin columnas nuevas en el proyecto ni llamadas nuevas entre procesos. | ✅ |
| XI y XII | Sin módulos nuevos. JavaDoc en español. | ✅ |
| XIII. Errores | 4 códigos con sus 8 columnas, en «tú». | ✅ |
| XIV. Validación de las entradas | El código de unidad, con la regla de Académico, en el contrato y en el servidor. En la pantalla se elige de una lista. | ✅ |
| §6.4 Decisiones | D-124 se escribe en la fase 1 de la implementación, con la aprobación del autor. | ⏳ pendiente de aprobación |

**Resultado del gate antes de la fase 0:** pasa con dos condiciones. El término del glosario y D-124 deben estar aprobados antes de escribir código. No hay violaciones que justificar.

**Revisión después de la fase 1:** pasa. [data-model.md](data-model.md) y [contracts/cambios.md](contracts/cambios.md) solo agregan lo listado, y la matriz D-16 no cambia.

## Project Structure

### Documentation (this feature)

```text
specs/064-proyectos-unidad/
├── spec.md
├── plan.md                  # este archivo
├── research.md              # fase 0
├── data-model.md            # fase 1
├── quickstart.md            # fase 1
├── contracts/
│   └── cambios.md           # roles, docentes, errores y token
├── checklists/
│   └── requirements.md
├── evidencia.md             # se crea al implementar
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
backend/plataforma/seguridad/                       # AutoridadesDelToken: UNIDAD_<código>
backend/plataforma/errores-nucleo/                  # AlcanceDeUnidad, UnidadSinIndicar, CodigosComunes
backend/plataforma/errores/                         # ErroresDeAlcance
backend/servicios/roles/                            # V11, AsignarUnidad, la regla del rol, Autorizacion
backend/servicios/usuarios/                         # el reclamo unidad del token
backend/servicios/docentes/                         # TipoDeProyecto.gestion, Referencias.gestionDeUnidad,
                                                    # UnidadNoValida, el filtro y los permisos
contratos/{roles,docentes}/openapi.yaml, contratos/comun/errores.md
frontend/src/sesion/funcionalidades.ts              # LECTURA_DE_LOS_PROYECTOS
frontend/src/rutas.tsx, frontend/src/navegacion/Marco.tsx
frontend/src/pantallas/proyectos/Proyectos.tsx      # participantes, filtro, aviso
frontend/src/pantallas/roles/RolesDeUsuarios.tsx    # la unidad del gestor
deploy/probar_proyectos_unidad.sh, deploy/equipo/poblar_demo.sh
.github/workflows/perfil-consolidado.yml            # el script nuevo
docs/decisiones.md                                  # D-124
```

**Structure Decision**: el dato es de Roles, porque ahí están los alcances (D-64). El filtro es de Docentes, dueño de los proyectos (D-64: cada servicio aplica su filtro). Generación lo reutilizará en F08-H02.

## Fases de implementación (guía para /speckit-tasks)

1. **Base:**
   - D-124 y el glosario, con la aprobación del autor;
   - los contratos y los 4 códigos;
   - `AlcanceDeUnidad` y `AutoridadesDelToken`, probados sin dobles.
2. **Roles y el token:**
   - V11 y `AsignarUnidad`;
   - la regla del rol al quitar el rol;
   - `Autorizacion` y el reclamo `unidad` en Usuarios.
3. **Docentes:**
   - `TipoDeProyecto.gestion()` y `Referencias.gestionDeUnidad()`, con TDD;
   - el filtro en `ConsultarProyectosServicio`;
   - los permisos y el alcance en los controladores.
4. **SPA:**
   - «Proyectos», con la ruta, el menú, los participantes, el filtro y el aviso;
   - «Roles de usuarios», con la unidad;
   - Vitest, y Playwright con axe.
5. **Punta a punta y cierre:**
   - `probar_proyectos_unidad.sh` y `poblar_demo.sh`;
   - la evidencia;
   - el PR;
   - la fusión con tu aprobación;
   - el despliegue;
   - tu comprobación con `admin.demo` y `gestion.demo`;
   - el PR de evidencia con `Closes #261`.

## Complexity Tracking

| Pieza | Por qué hace falta | Alternativa más simple descartada porque |
|---|---|---|
| Reclamo `unidad` en el token | Docentes, y después Generación en F08-H02, filtran sin consultar a Roles en cada petición. El cambio vale como los roles (D-62). | Preguntar a Roles en cada petición agrega una llamada entre procesos a cada lectura. |
| `AlcanceDeUnidad` aparte de `AlcanceDeCarrera` | Cada alcance mira sus propios permisos y su propia autoridad. | Generalizar `AlcanceDeCarrera` cambia una pieza probada que usan Académico y Generación, para un segundo caso. |
