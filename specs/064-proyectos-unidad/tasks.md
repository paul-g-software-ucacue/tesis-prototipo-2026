---

description: "Tareas de F08-H01: ver los proyectos aprobados de mi unidad"
---

# Tasks: Ver los proyectos aprobados de mi unidad

**Input**: documentos de diseño en `specs/064-proyectos-unidad/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/cambios.md](contracts/cambios.md) y [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas: en cada grupo, la prueba va antes que el código que la hace pasar y tiene que fallar primero.

**Decisiones**:
- las 3 aclaraciones del autor del 2026-12-02 (en la spec);
- D-124, por escribir en T001 con la aprobación del autor;
- D-16, D-62, D-64, D-65, D-70, D-72, D-73, D-74, D-76 y D-94 en [`docs/decisiones.md`](../../docs/decisiones.md);
- RF-03 y RF-18 de la ERS;
- el glosario §7: «Unidad del gestor», nuevo, y «Proyecto aprobado», ampliado, por aplicar en T002 con la aprobación del autor.

**Organization**:
- **Fundacional:** D-124, el glosario, los contratos, los errores, `AutoridadesDelToken` y `AlcanceDeUnidad`.
- **US3, el Administrador indica la unidad:** va primero aunque en la spec es la tercera, porque US1 y US2 la necesitan. Incluye Roles, el token y «Roles de usuarios».
- **US1, solo los proyectos de su unidad:** Docentes y la pantalla «Proyectos».
- **US2, no asignable:** el filtro y el texto de la vigencia.
- **Cierre.**

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede hacerse en cualquier orden respecto de las otras [P] de su fase.
- **[Story]**: US1, US2 o US3.
- **Rutas:** relativas a la raíz. Abreviaturas:
  - `SEG` = `backend/plataforma/seguridad/src`;
  - `NUC` = `backend/plataforma/errores-nucleo/src`;
  - `ROL` = `backend/servicios/roles/src`;
  - `USU` = `backend/servicios/usuarios/src`;
  - `DOC` = `backend/servicios/docentes/src`;
  - `SPA` = `frontend/src`.

## Convenciones para todas las tareas

- **Capas (ADR-012):**
  - el token solo se lee en `AutoridadesDelToken`;
  - `AlcanceDeUnidad` solo se usa en los adaptadores de entrada;
  - la aplicación y el dominio reciben `Optional<String> unidad`, donde vacío significa todos.
- **Filtro en el servidor (FR-007):** la pantalla solo muestra lo que recibe. Un proyecto de otra unidad responde 404, sin revelar que existe.
- **Falla cerrada (FR-011):** sin unidad, con una unidad inactiva o con una que no es de G06 ni de G07, no se ve ningún proyecto.
- **Límites (principio V):** Roles guarda un código, sin llave foránea a Académico. Docentes usa sus `Referencias`.
- **Datos (principio IX):** la unidad es un código; el token no lleva ningún dato personal nuevo.
- **Nombre del rol:** en el texto, «Gestor de investigación o de vinculación» (glosario); `GESTOR_UNIDAD` solo como identificador.
- **Mensajes:** en «tú» (D-74). Los errores salen del catálogo, con sus 8 columnas (D-72).
- **Validación (principio XIV):** el código de la unidad cumple `^[A-Z0-9_-]{1,20}$`, la regla de `CodigoDeUnidad` de Académico, en el contrato y en el servidor. En la pantalla se elige de una lista.
- **Pruebas:**
  - Mockito, solo en la aplicación;
  - fuera de ahí, dobles escritos a mano;
  - el filtro, con tokens con reclamos reales, que pasan por `AutoridadesDelToken`.

---

## Phase 1: Setup

- [X] T001 Escribir D-124 en `docs/decisiones.md`, con su fila en el índice, según research §1 a §6 y §10. Contenido:
  - la unidad del Gestor, en Roles y en el token;
  - la unidad del proyecto, por su tipo (G07 investigación; G06 los demás);
  - la validación de la unidad como en D-76;
  - la lectura de las referencias con «Proyectos: lectura».

  Pasar «Siguiente número libre» a D-125.
- [X] T002 Con la aprobación del autor (principio III), agregar al glosario §7 de `~/Downloads/MDD_artefactos_desarrollo/requerimientos_mdd/sdd/modelo_dominio.md`, y a su `.docx`, los dos términos de research §10:
  - «Unidad del gestor», nuevo;
  - «Proyecto aprobado», ampliado con la unidad que le corresponde.

---

## Phase 2: Foundational

**Purpose**: los contratos, los errores, `AutoridadesDelToken` y `AlcanceDeUnidad`. Bloquea las historias.

- [X] T003 Contratos, según [contracts/cambios.md](contracts/cambios.md):
  - en `contratos/roles/openapi.yaml`:
    - las operaciones `indicarUnidad` y `quitarUnidad`;
    - los esquemas `CodigoDeUnidad` (`^[A-Z0-9_-]{1,20}$`) y `UnidadDelGestor`;
    - `unidad` en `RolesDeUsuario` y en `Autorizacion`;
    - la nota en `asignarRoles`;
  - en `contratos/docentes/openapi.yaml`:
    - `PROYECTOS:LECTURA` en `listarProyectos`, `consultarProyecto` y `consultarReferenciasDeDocentes`;
    - los 403 `COMUN_UNIDAD_SIN_INDICAR` y 409 `DOCENTES_UNIDAD_NO_VALIDA`;
    - el 404 de otra unidad;
  - en `contratos/comun/errores.md`, los 4 códigos, con sus 8 columnas.

  Actualizar el comentario de cabecera de cada contrato. Regenerar las interfaces con Gradle y la SPA con `generar:api`.
- [X] T004 Agregar `COMUN_UNIDAD_SIN_INDICAR` (403, Seguridad) a `NUC/main/java/ec/mdd/plataforma/errores/nucleo/CodigosComunes.java`, y ajustar `RespuestaErrorTest`.
- [X] T005 [P] Pruebas sin dobles:
  - En `SEG/test/java/ec/mdd/plataforma/seguridad/AutoridadesDelTokenTest.java`:
    - un token con el reclamo `unidad` da `UNIDAD_<código>`;
    - sin el reclamo, no la da;
    - la carrera y el token de proceso siguen igual.
  - En `NUC/test/java/ec/mdd/plataforma/errores/nucleo/AlcanceDeUnidadTest.java`, con los cuatro permisos `DOCENTES:LECTURA`, `CATALOGOS:LECTURA`, `DISTRIBUTIVO:LECTURA` y `PROYECTOS:LECTURA`:
    - solo `PROYECTOS:LECTURA` con alcance propio y unidad: esa unidad;
    - con alcance propio y sin unidad: `UnidadSinIndicar`;
    - `PROYECTOS:LECTURA` propio más `DOCENTES:LECTURA` sobre todo, como el Coordinador: todos (RF-03);
    - `PROYECTOS:LECTURA` sobre todo, como el Responsable: todos;
    - ninguno de los cuatro: todos;
    - una autoridad `CARRERA_…` no cuenta como unidad;
    - sin autoridades.
- [X] T006 Implementar los cambios de plataforma. Hace pasar T005.
  - `AutoridadesDelToken` (`UNIDAD_<código>`), en `SEG/main/java/ec/mdd/plataforma/seguridad/AutoridadesDelToken.java`.
  - `AlcanceDeUnidad`, en `NUC/main/java/ec/mdd/plataforma/errores/nucleo/AlcanceDeUnidad.java`. Tiene el prefijo `UNIDAD_` y `propia(Collection<String> autoridades, List<String> permisos)`, y reutiliza `AlcanceDeCarrera.PREFIJO_PROPIO`.
  - `UnidadSinIndicar`, en `NUC/main/java/ec/mdd/plataforma/errores/nucleo/UnidadSinIndicar.java`.
  - Su entrada en `backend/plataforma/errores/src/main/java/ec/mdd/plataforma/errores/ErroresDeAlcance.java`.

**Checkpoint**: `./gradlew :plataforma:seguridad:check :plataforma:errores-nucleo:check :plataforma:errores:check` en verde.

---

## Phase 3: User Story 3 - El Administrador indica la unidad del Gestor (Priority: P1)

**Goal**: el Administrador indica la unidad, queda en la bitácora y el token la lleva.

**Independent Test**: indicar `G-INV` a `gestion.demo` y verla en «Roles de usuarios»; iniciar sesión como `gestion.demo` y leer el reclamo `unidad`.

- [X] T007 [US3] Crear `ROL/main/resources/db/migration/roles/V11__unidad_del_gestor.sql`:
  - la tabla `unidad_de_gestor`: `nombre_usuario varchar(64) primary key`, `unidad varchar(20) not null`, `indicada_en timestamptz not null` e `indicada_por varchar(64) not null`;
  - sin llave foránea, con un comentario que cite el principio V y D-124;
  - `INDICAR_UNIDAD` y `QUITAR_UNIDAD`, sumadas a la restricción `registro_cambio_accion_check` junto a todas las actuales de V8.

  Ajustar `CambioDeRoles.Accion` (`INDICAR_UNIDAD` es `CREA_O_CAMBIA`) y `CambioDeRolesTest`.
- [X] T008 [US3] Pruebas en `ROL/test/java/ec/mdd/roles/aplicacion/AsignarUnidadServicioTest.java`, con Mockito:
  - indicar la unidad a un Gestor la guarda y registra `INDICAR_UNIDAD` con el valor anterior y el nuevo;
  - indicar otra la reemplaza;
  - indicar la misma no registra nada (D-94);
  - a quien no tiene el rol `GESTOR_UNIDAD`: `UnidadSinRol`, sin guardar;
  - un usuario con mayúsculas se normaliza;
  - quitarla la borra y registra `QUITAR_UNIDAD`;
  - quitarla a quien no tiene: `UsuarioSinUnidad`.
- [X] T009 [US3] Implementar, en Roles, el puerto `ROL/main/java/ec/mdd/roles/puertos/entrada/AsignarUnidad.java` con `UnidadSinRol` y `UsuarioSinUnidad`. Hace pasar T008.
  - Agregar `ROL/main/java/ec/mdd/roles/aplicacion/AsignarUnidadServicio.java` y el puerto `RepositorioUnidadesDeGestores`.
  - Agregar `ROL/main/java/ec/mdd/roles/adaptadores/salida/RepositorioUnidadesDeGestoresJdbc.java`, con su prueba de repositorio con Testcontainers. Sumar las acciones nuevas a `RepositoriosJdbcIntegrationTest`.
- [X] T010 [US3] Sumar a `AsignarRolesServicioTest`:
  - al quitar `GESTOR_UNIDAD`, la unidad se borra y se registra, en la misma transacción;
  - al quitar otro rol, no;
  - si borrar la unidad falla, los roles no cambian.

  Implementarlo en `ROL/main/java/ec/mdd/roles/aplicacion/AsignarRolesServicio.java`.
- [X] T011 [US3] Sumar a `ConsultarAutorizacionServicioTest`: la autorización trae la unidad; sin unidad, viene vacía. Implementarlo en `Autorizacion` y `ConsultarAutorizacionServicio`.
- [X] T012 [US3] Pruebas de contrato y permisos en `ROL/test/java/ec/mdd/roles/adaptadores/entrada/`:
  - `indicarUnidad`:
    - 200;
    - 400 por código inválido, con casos válidos e inválidos en los límites (`G-INV`, `G_INV`, 20 caracteres; vacío, 21 caracteres, minúsculas, espacio);
    - 409 `ROLES_UNIDAD_SIN_ROL`;
    - 403 con `gestion.demo`;
  - `quitarUnidad`: 200, 404 `ROLES_USUARIO_SIN_UNIDAD` y 403;
  - `listarRolesDeUsuarios` y `consultarAutorizacion` traen la unidad;
  - `VerificadorDePermisos` y `VerificadorDeCatalogo` cubren lo nuevo.
- [X] T013 [US3] Implementar en Roles. Hace pasar T012.
  - Las dos operaciones en `ROL/main/java/ec/mdd/roles/adaptadores/entrada/RolesControlador.java`.
  - La unidad en sus respuestas y en `AutorizacionControlador`.
  - Los 2 códigos en `ErroresRoles`, con sus beans en `ConfiguracionRoles`.
- [X] T014 [US3] Sumar a `USU/test/java/ec/mdd/usuarios/adaptadores/salida/EmisorJwtTest.java` y a la prueba de `AutorizacionDesdeRoles`: el reclamo `unidad` va si existe y no va si no existe, también al renovar. Implementarlo en `AutorizacionDeUsuario`, `AutorizacionDesdeRoles` y `USU/main/java/ec/mdd/usuarios/adaptadores/salida/EmisorJwt.java`.
- [X] T015 [US3] Pruebas en `SPA/pantallas/roles/Roles.test.tsx`:
  - la columna «Unidad» muestra el nombre de la unidad, o «Sin unidad»;
  - con escritura, «Indicar unidad» aparece solo en los Gestores;
  - la lista trae solo las unidades activas cuya gestión es G06 o G07, con los datos de `estructura/datosDePrueba.ts`;
  - se puede indicar y quitar;
  - un 409 muestra el aviso del catálogo;
  - sin escritura, no hay acción;
  - dice que vale desde la próxima sesión.
- [X] T016 [US3] Implementar la unidad en `SPA/pantallas/roles/RolesDeUsuarios.tsx`, con `DialogoDeUnidad` y la lista de `useUnidades` (`SPA/pantallas/estructura/consultas.ts`). Hace pasar T015.
- [X] T017 [US3] En `frontend/e2e/roles.spec.ts`, el recorrido de indicar la unidad, con `simularApi` y axe sobre el diálogo, ya en opacidad 1.

**Checkpoint**: la unidad se indica, se ve, queda en la bitácora y viaja en el token.

---

## Phase 4: User Story 1 - El Gestor ve solo los proyectos de su unidad (Priority: P1) 🎯 MVP

**Goal**: «Proyectos», con solo los proyectos de su unidad, sus participantes y sus horas, en solo lectura.

**Independent Test**: con `G-INV`, `gestion.demo` ve `INV-2025-01` e `INV-2026-02` con sus participantes. Con `G-VIN`, ve los 9 restantes. `VIN-2026-01`, pedido por su código, responde 404.

- [X] T018 [P] [US1] Pruebas en `DOC/test/java/ec/mdd/docentes/dominio/TipoDeProyectoTest.java`, nueva: `INVESTIGACION.gestion()` es `G07`; `VINCULACION`, `PRACTICAS_PREPROFESIONALES` y `SERVICIO_COMUNITARIO` son `G06`. Implementarlo en `DOC/main/java/ec/mdd/docentes/dominio/TipoDeProyecto.java`.
- [X] T019 [P] [US1] Pruebas en `DOC/test/java/ec/mdd/docentes/dominio/ReferenciasTest.java` para `gestionDeUnidad(codigo)`:
  - una unidad activa de G07 devuelve `G07`, y una de G06 devuelve `G06`;
  - una unidad que no existe, una inactiva o una de otra gestión (`G-TIC`, G20) lanzan `UnidadNoValida`.

  Implementarlo en `DOC/main/java/ec/mdd/docentes/dominio/Referencias.java` y `DOC/main/java/ec/mdd/docentes/dominio/UnidadNoValida.java`.
- [X] T020 [US1] Sumar a `DOC/test/java/ec/mdd/docentes/aplicacion/ProyectosServiciosTest.java`, con los 11 proyectos de prueba:
  - `listar(…, Optional.of("G-INV"))` da los 2 de investigación;
  - con `G-VIN`, los 9 restantes;
  - con `Optional.empty()`, los 11;
  - `proyecto("VIN-2026-01", …, Optional.of("G-INV"))` lanza `ProyectoNoEncontrado`;
  - una unidad no válida lanza `UnidadNoValida`;
  - la asignabilidad y los nombres no cambian con el filtro.

  Implementarlo en `DOC/main/java/ec/mdd/docentes/puertos/entrada/ConsultarProyectos.java` y `DOC/main/java/ec/mdd/docentes/aplicacion/ConsultarProyectosServicio.java`. Ajustar los demás usos de `listar` y `proyecto`.
- [X] T021 [US1] Sumar a `DOC/test/java/ec/mdd/docentes/adaptadores/entrada/ProyectosContratoTest.java`, con tokens con reclamos reales:
  - un Gestor con `PROYECTOS:LECTURA:PROPIO` y `unidad=G-INV` recibe solo los 2 de investigación;
  - `consultarProyecto` de `VIN-2026-01` responde 404;
  - sin unidad: 403 `COMUN_UNIDAD_SIN_INDICAR`, sin datos;
  - con `G-TIC`: 409 `DOCENTES_UNIDAD_NO_VALIDA`;
  - `registrarProyecto` y `corregirProyecto` responden 403;
  - el Responsable (`PROYECTOS:LECTURA` sobre todo) y el Coordinador (`DOCENTES:LECTURA` sobre todo) reciben los 11 (FR-012, FR-015).

  Sumar a `DocentesContratoTest`: `consultarReferenciasDeDocentes` con solo `PROYECTOS:LECTURA` responde 200. Actualizar `PermisosDocentesTest` y `ErroresDocentesTest`.
- [X] T022 [US1] Implementar en Docentes. Hace pasar T021.
  - En `DOC/main/java/ec/mdd/docentes/adaptadores/entrada/ProyectosControlador.java`:
    - `LECTURA` suma `PERMISO_PROYECTOS:LECTURA`;
    - la unidad se calcula con `AlcanceDeUnidad` y los cuatro permisos;
    - su JavaDoc deja de decir que «Proyectos: lectura» no basta.
  - En `DocentesControlador.consultarReferenciasDeDocentes`, sumar `PERMISO_PROYECTOS:LECTURA`.
  - Agregar `DOCENTES_UNIDAD_NO_VALIDA` (409) al catálogo de errores de Docentes.
- [X] T023 [US1] Pruebas en `SPA/navegacion/Marco.test.tsx`: con solo `PROYECTOS:LECTURA` (la sesión de `GESTOR_UNIDAD` en `SIN_BITACORA` y `SIN_REPORTES`), el menú ofrece «Proyectos» y la ruta `/proyectos` abre la pantalla en lugar de la de acceso no autorizado. Implementarlo con `LECTURA_DE_LOS_PROYECTOS` en `SPA/sesion/funcionalidades.ts` (los cuatro permisos), en `SPA/navegacion/Marco.tsx` y en `SPA/rutas.tsx`.
- [X] T024 [US1] Pruebas en `SPA/pantallas/proyectos/Proyectos.test.tsx`:
  - «Ver participantes» despliega el detalle de cada proyecto (FR-008):
    - la resolución del OCS con su fecha y las carreras, con su nombre;
    - la tabla de participantes, con la identificación, el nombre, el rol y las horas;
    - la suma de esas horas y las aprobadas;
  - sin escritura, no se pide la lista de docentes, ni aparece «Registrar proyecto» o «Corregir»;
  - el 403 `COMUN_UNIDAD_SIN_INDICAR` y el 409 `DOCENTES_UNIDAD_NO_VALIDA` muestran su aviso del catálogo, con `role="alert"` y sin tabla;
  - si falla `consultarReferenciasDeDocentes`, muestra el aviso del catálogo y no lista proyectos a medias;
  - sin periodos registrados, lo dice y no lista proyectos;
  - con escritura, todo sigue como en F03-H05.
- [X] T025 [US1] Implementar en `SPA/pantallas/proyectos/Proyectos.tsx`, sin quitar nada de lo que ya se ve. Hace pasar T024.
  - El detalle desplegable por fila (la resolución, su fecha, las carreras y los participantes), en un componente propio si pasa de 40 líneas.
  - `useDocentes` solo con escritura, con `enabled`.
  - El aviso de error.
- [X] T026 [US1] Crear `frontend/e2e/proyectos-unidad.spec.ts`: el recorrido del Gestor con `simularApi`, y axe sobre la tabla con los participantes desplegados.

**Checkpoint**: el primer escenario del issue pasa por la API y por la pantalla.

---

## Phase 5: User Story 2 - El proyecto no vigente no puede recibir horas (Priority: P1)

**Goal**: el Gestor ve qué proyectos de su unidad no son asignables y por qué, y puede filtrarlos.

**Independent Test**: con `G-VIN` en 2026-II, las 7 prácticas de 2026-I dicen «No asignable: fuera de vigencia en este periodo», y `VIN-2026-01` y `VIN-2026-02` dicen «Asignable».

- [X] T027 [US2] Sumar a `ProyectosContratoTest`: con `G-VIN` y `periodo=2026-II`, las 7 prácticas traen `asignable=false` y el motivo `VIGENCIA`, y los 2 de vinculación `asignable=true`. Es la misma condición que recibe un usuario con alcance total (SC-003).
- [X] T028 [US2] Pruebas en `Proyectos.test.tsx`:
  - el filtro «Todos», «Asignables» o «No asignables» deja solo los que corresponden, y sin periodo está desactivado;
  - un proyecto con motivo de vigencia dice «No asignable: fuera de vigencia en este periodo»;
  - uno con estado y vigencia nombra los dos motivos.

  Implementarlo en `Proyectos.tsx` y en `SPA/pantallas/proyectos/nombres.ts`.

**Checkpoint**: los dos escenarios del issue pasan.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T029 En `deploy/equipo/poblar_demo.sh`, después de confirmar la estructura orgánica, que `admin.demo` le indique a `gestion.demo` la unidad `G-INV`, como ya lo hace con la carrera de `coordinacion.demo`. Actualizar el comentario de cabecera.
- [X] T030 Crear `deploy/probar_proyectos_unidad.sh` según [quickstart.md](quickstart.md), con los procesos reales, y sumar su paso a `.github/workflows/perfil-consolidado.yml`. Debe cubrir:
  - sin unidad: 403 `COMUN_UNIDAD_SIN_INDICAR`;
  - indicar `G-INV` con `admin.demo`, más su 409 y su 403;
  - en la sesión siguiente, 2 proyectos, contados aparte a partir del CSV (SC-002);
  - `VIN-2026-01` por su código: 404;
  - con `G-VIN`, 9 proyectos;
  - en 2026-II, las 7 prácticas no asignables, igual que las ve `vicerrectorado.demo` (SC-003);
  - con `G-TIC`: 409;
  - `POST` de un proyecto con `gestion.demo`: 403 (SC-005);
  - la entrada `INDICAR_UNIDAD` en la bitácora, y ninguna por las consultas (SC-006);
  - la lista en menos de 2 s (SC-007);
  - quitar el rol, para que la unidad deje de valer;
  - la base como estaba al terminar, incluidos los roles y la unidad de `gestion.demo`.

  Pasar shellcheck.
- [X] T031 Crear `specs/064-proyectos-unidad/evidencia.md` y verificar:
  - todas las pruebas del backend y de la SPA, con su cobertura por módulo, regenerando JaCoCo;
  - Spotless, SpotBugs, ESLint y TypeScript;
  - los scripts de `deploy/`, shellcheck y Gitleaks;
  - `deploy/equipo/probar_equipo.sh`;
  - los criterios de terminado de la constitución (§6).

  Hacer commit y push, abrir un PR en borrador con `Refs #261`, y marcarlo listo cuando sus comprobaciones pasen.
- [ ] T032 Fusionar solo con la aprobación del autor.
  - Verificar el despliegue en el equipo de demostración, con evidencia: el entorno `demostracion` de GitHub y los 8 contenedores sanos con la versión nueva.
  - Después, la comprobación del autor con `admin.demo` y `gestion.demo`, y el PR de evidencia con `Closes #261`.
  - El autor mide cuánto tarda en encontrar los proyectos asignables de su unidad (SC-001). Si no lo mide, la evidencia lo dice.

---

## Dependencies & Execution Order

- **T001 y T002:** antes de todo el código (principio III y §6.4).
- **Fundacional:** T003 antes de todo el código; T004 antes de T006; T005 antes de T006.
- **US3:**
  - T007 antes de T009;
  - T008 a T013, en orden;
  - T014 depende de T011;
  - T015 a T017 dependen de T013.
- **US1:**
  - depende de T006 y, para el token, de T014;
  - T018 y T019 son [P];
  - T020 depende de los dos, y T021 y T022 de T020;
  - T023 a T026 dependen de T022.
- **US2:** depende de US1. T027 antes de T028.
- **Cierre:** T029 y T030 después de US2, y T031 y T032 al final.

## Parallel Example

```text
Después de T006: T018 (TipoDeProyecto) y T019 (Referencias.gestionDeUnidad) a la vez,
mientras avanza US3 en Roles (T007 a T013), que toca otros módulos.
T015 (SPA de Roles) puede ir a la par de T020 a T022 (Docentes).
```

## Implementation Strategy

- **MVP:** las fases 1 a 4. Dan el primer escenario del issue de punta a punta: la unidad se indica, viaja en el token y filtra los proyectos.
- **Después:** la fase 5, con el escenario de no vigente y el filtro, y el cierre. Cada fase deja el sistema en verde.
