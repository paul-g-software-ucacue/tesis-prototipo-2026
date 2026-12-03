# Research: Ver los proyectos aprobados de mi unidad

Ninguna incógnita técnica queda abierta. Las tres aclaraciones del 2026-12-02 fijaron el alcance, y el diseño sigue a F06-H05 (`specs/030-carrera-coordinador`), que resolvió el mismo problema para la carrera del coordinador.

## 1. Dónde vive la unidad del Gestor

- **Decisión:** en Roles, en una tabla propia, `unidad_de_gestor`, con el nombre de usuario como llave. Es la misma forma que `carrera_de_coordinador` (V8).
- **Por qué:** los alcances son de Roles (D-64), y la regla «solo con el rol Gestor de unidad» necesita las asignaciones de rol. Lo aclaró el autor el 2026-12-02.
- **Alternativas:**
  - **Generalizar `carrera_de_coordinador` a «lo propio de un usuario»**, con un tipo y un código. Mezcla dos reglas de rol distintas en una tabla y obliga a migrar los datos de F06-H05 sin ganar nada.
  - **Deducirla del cargo vigente del docente de la cuenta.** La aclaración la descartó.
- **Transacción:** `AsignarRolesServicio` ya tiene una desde F06-H05. Al quitar el rol, borra también la unidad y lo registra.

## 2. Validar la unidad al guardar (como D-76)

- **Decisión:** Roles valida el formato del código, con la regla de Académico `^[A-Z0-9_-]{1,20}$`, pero no comprueba que la unidad exista ni que sea de G06 o G07. La pantalla solo ofrece las unidades activas de esas dos gestiones (FR-002).
- **Por qué:** es el mismo caso que D-76. Roles corre en `identidad`, que no llama a `datos`.
- **El filtro falla cerrado.** Si la unidad no existe, está inactiva o no es de G06 ni de G07, Docentes responde `DOCENTES_UNIDAD_NO_VALIDA` y el Gestor no ve ningún proyecto (FR-011). Solo se llega ahí llamando a la API a mano con permiso de Administrador, o si la estructura cambia después.
- **Alternativa:** que `identidad` consulte a `datos`. Se descartó en D-76 por las mismas razones: un secreto nuevo y `preparar.sh`.

## 3. La unidad en el token

- **Decisión:**
  - `Autorizacion` suma `unidad`, opcional.
  - `EmisorJwt` agrega el reclamo `unidad`, solo si existe.
  - `AutoridadesDelToken` agrega la autoridad `UNIDAD_<código>`.
- **Por qué:** igual que la carrera. Docentes decide sin llamar a Roles, y el cambio vale desde la próxima renovación (D-62, FR-005).
- **Principio IX:** es un código de unidad, no un dato personal.

## 4. Quién ve qué: `AlcanceDeUnidad`

- **Decisión:** `AlcanceDeUnidad`, en `:plataforma:errores-nucleo`, es una función pura sobre los nombres de las autoridades, como `AlcanceDeCarrera`. Recibe los permisos que abren la operación. Para leer proyectos son cuatro, alternativos: `DOCENTES:LECTURA`, `CATALOGOS:LECTURA`, `DISTRIBUTIVO:LECTURA` y `PROYECTOS:LECTURA`.
  - Si tiene alguno de ellos sobre todo, ve todos los proyectos. Así quedan el Coordinador de carrera (`DOCENTES:LECTURA` sobre todo), el Responsable, el Vicerrector, Talento Humano y el Administrador (FR-012 y FR-015).
  - Si todos los suyos son solo sobre lo propio, ve solo los de su unidad. Sin unidad, lanza `UnidadSinIndicar` (FR-011).
  - Si no tiene ninguno, no llega: el `@PreAuthorize` responde 403.
- **Por qué no se reutiliza `AlcanceDeCarrera`:** su lista de permisos es la de la oferta, y su autoridad es la carrera. Una clase hermana mantiene a cada una corta y sin parámetros de más. F08-H02 la reutilizará en Generación.
- **Hoy solo el Gestor de unidad** tiene `PROYECTOS:LECTURA` sobre lo propio. Lo comprobé en `V2__matriz_d16.sql`.

## 5. De qué unidad es un proyecto

- **Decisión:** `TipoDeProyecto.gestion()` devuelve `G07` para `INVESTIGACION` y `G06` para los otros tres (aclaración del 2026-12-02). Es una regla del dominio de Docentes, probada sin dobles.
- **El filtro:**
  - `ConsultarProyectosServicio` recibe `Optional<String> unidad`.
  - Si viene con valor, busca la unidad en `Referencias.unidades()`, que ya tiene la gestión y si está activa.
  - Si no existe, está inactiva o su gestión no es G06 ni G07, lanza `UnidadNoValida`.
  - Si no, deja solo los proyectos cuyo `tipo.gestion()` es la gestión de la unidad.
- **Un proyecto de otra unidad, por su código:** `ProyectoNoEncontrado`, que el controlador responde 404, como uno que no existe (FR-007).
- **Sin cambios** en la carga 9, en la tabla de proyectos ni en el registro (FR-006).
- **Alternativas:**
  - **Comparar el código de la unidad con una lista fija (`G-INV`, `G-VIN`).** Los códigos son datos de la estructura orgánica, no de POL 6. La gestión autorizada sí es fija.
  - **Filtrar en la SPA.** FR-007 exige el filtro en el servidor.

## 6. Lo que el Gestor necesita leer para la pantalla

- **Problema:** hoy «Proyectos» llama a `consultarReferenciasDeDocentes` (para los periodos) y a `buscarDocentes` (para el diálogo). Las dos exigen `DOCENTES`, `DISTRIBUTIVO` o `CATALOGOS` de lectura, y el Gestor no tiene ninguno.
- **Decisión:**
  - `consultarReferenciasDeDocentes` suma `PROYECTOS:LECTURA` a sus permisos alternativos. Devuelve carreras, asignaturas, unidades y periodos: catálogos, sin datos personales (principio IX).
  - `buscarDocentes` no cambia. La SPA lo pide solo con permiso de escritura, porque solo lo usa el diálogo.
- **Los nombres de los participantes y del director** ya vienen en `listarProyectos` (`nombre`, `nombreDelDirector`). El Gestor los ve solo en los proyectos de su unidad.
- **Alternativa:** una operación nueva solo con los periodos. Es una operación más para un dato que ya se sirve.

## 7. Los errores

| Código | HTTP | Cuándo | Dónde |
|---|---|---|---|
| `COMUN_UNIDAD_SIN_INDICAR` | 403 | Quien solo tiene «lo propio» sobre los proyectos no tiene unidad. | Común, como `COMUN_CARRERA_SIN_INDICAR`, porque F08-H02 la usará en Generación. Lo traduce `ErroresDeAlcance`. |
| `DOCENTES_UNIDAD_NO_VALIDA` | 409 | Su unidad no existe, está inactiva o no es de investigación ni de vinculación. | Docentes. |
| `ROLES_UNIDAD_SIN_ROL` | 409 | Indicar una unidad a quien no tiene el rol Gestor de unidad. | Roles. |
| `ROLES_USUARIO_SIN_UNIDAD` | 404 | Quitar la unidad a quien no tiene. | Roles. |

- **Un formato inválido** es `COMUN_SOLICITUD_INVALIDA` y no necesita código nuevo.
- **Escribir sin permiso** es el 403 de siempre (FR-013). El Gestor tiene `PROYECTOS:ESCRITURA` sobre lo propio, pero registrar y corregir siguen pidiendo `DOCENTES`, `CATALOGOS` o `DISTRIBUTIVO` de escritura (F03-H05). Su escritura es para F08-H02.
- **Los mensajes** van en «tú» (D-74), con sus 8 columnas (principio XIII).

## 8. La bitácora

- **Decisión:** las acciones `INDICAR_UNIDAD` y `QUITAR_UNIDAD` de `roles.registro_cambio`, con el valor anterior y el nuevo (FR-004).
  - `INDICAR_UNIDAD` es de la clase `CREA_O_CAMBIA`.
  - Si la unidad no cambia, no se escribe nada, como `INDICAR_CARRERA` (D-94).
- **Consultar no escribe** (FR-014).

## 9. La pantalla

- **Ruta y menú:** `/proyectos` y su enlace se abren también con `PROYECTOS:LECTURA` (FR-016). `LECTURA_DE_LOS_PROYECTOS` es la lista de los cuatro permisos.
- **Participantes:** cada fila tiene un botón «Ver participantes» que despliega su tabla, con la identificación, el nombre, el rol, las horas, la suma y las horas aprobadas (FR-008). Lo ven todos los que leen proyectos: se agrega, no se quita nada (FR-015).
- **Filtro:** «Todos», «Asignables» o «No asignables», en la SPA, sobre la lista que ya llegó filtrada por unidad (FR-010). Se desactiva sin periodo.
- **El texto de «no asignable»:** con el motivo «vigencia» dice «No asignable: fuera de vigencia en este periodo» (US2, escenario 1). `POR_QUE_NO_ES_ASIGNABLE` ya tiene los motivos.
- **Sin unidad o con una unidad no válida:** el aviso del catálogo, con `role="alert"`, y ninguna tabla (FR-011 y FR-017).
- **«Roles de usuarios»:**
  - una columna «Unidad»;
  - el botón «Indicar unidad», solo para quien tiene el rol Gestor de unidad;
  - un diálogo con las unidades activas de G06 y G07 (de `useUnidades`, que el Administrador lee con `CATALOGOS:LECTURA`).

## 10. El glosario y la decisión

Antes del código y con la aprobación del autor (principio III), en `sdd/modelo_dominio.md` §7 (y en su `.docx`):

- **«Unidad del gestor»** (nuevo): «La unidad orgánica con la que trabaja un usuario con el rol Gestor de investigación o de vinculación. La indica el Administrador; hay una por gestor y decide qué es "lo propio" de su alcance.» · `unidad` · Identidad y acceso · D-64, D-124.
- **«Proyecto aprobado»** (se amplía): «Es de la unidad de la gestión de investigación si es de investigación, y de la de vinculación en los demás casos.»

**D-124** en `docs/decisiones.md` recoge:
- la unidad del Gestor en Roles y en el token;
- la unidad del proyecto por su tipo;
- la validación como D-76;
- la lectura de las referencias con «Proyectos: lectura».

## 11. La demo y la prueba punta a punta

- **`deploy/equipo/poblar_demo.sh`:** con `admin.demo`, le indica la unidad `G-INV` a `gestion.demo`, como ya le indica la carrera a `coordinacion.demo`. Lo hace después de confirmar la estructura orgánica.
- **`deploy/probar_proyectos_unidad.sh`:** usa los datos de prueba y los 11 proyectos. Cubre:
  - el Gestor sin unidad (403 `COMUN_UNIDAD_SIN_INDICAR`);
  - indicarle `G-INV` con `admin.demo` y renovar la sesión: 2 proyectos;
  - pedir `VIN-2026-01` por su código: 404;
  - cambiar a `G-VIN`: 9 proyectos;
  - una unidad que no es de G06 ni de G07 (`G-TIC`): 409 `DOCENTES_UNIDAD_NO_VALIDA`;
  - registrar un proyecto con `gestion.demo`: 403;
  - la misma condición de asignable que ve `vicerrectorado.demo`;
  - quitar el rol, para que la unidad deje de valer;
  - dejar la base como estaba.
- **Los scripts existentes no cambian:** ninguno lee proyectos con `gestion.demo`.
