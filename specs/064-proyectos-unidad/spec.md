# Feature Specification: Ver los proyectos aprobados de mi unidad

**Feature Branch**: `064-proyectos-unidad`

**Created**: 2026-12-02

**Status**: Draft

**Input**: User description: "F08-H01"

**Origen**: issue #261 · historia (`tipo:historia`, RF-18, `modulo:04-docentes`, prioridad must) · feature F08 (Confirmar las horas de los proyectos de la unidad, #255) · milestone «Ola 4 · Publicado» · Ola del secuenciador: Incremento 1 · servicio 04-docentes · tamaño S · persona: Fernando Lema. Depende de F03-H04 (#38), cerrada. La necesita F08-H02 (#262), que confirma las horas.

**Nombre del rol**: el texto usa el del glosario, «Gestor de investigación o de vinculación», o «Gestor» a secas; `GESTOR_UNIDAD` es su identificador en la matriz D-16.

**Historia (tal como está en el issue)**: Como Gestor de investigación o vinculación, quiero ver los proyectos aprobados y vigentes de mi unidad, con sus participantes y sus horas aprobadas, para saber qué horas tengo que confirmar en el distributivo.

**Requerimientos que cubre**:
- **RF-18:** los proyectos aprobados, con nombre, tipo, resolución del OCS, estado, vigencia, carreras, director, participantes y horas semanales aprobadas. Su criterio: «Solo los proyectos aprobados y vigentes pueden recibir horas de investigación o vinculación».
- **D-16 (matriz de permisos):** el Gestor de investigación o de vinculación lee «su unidad y sus proyectos». «Propio» es «solo lo de su carrera, unidad o persona».
- **D-64:** cada permiso tiene un alcance, todo o solo lo propio, y cada historia que trae los datos aplica el filtro. La nota del issue: «D-64 deja "Proyectos: lectura" del Gestor de unidad como "solo lo propio"; hasta esta historia no ve los proyectos».
- **Glosario:** «Gestor de investigación o de vinculación: rol que confirma las horas de los proyectos de su unidad» (`GESTOR_UNIDAD`). «Proyecto aprobado», «Participante» y «Proyecto asignable: proyecto aprobado o en ejecución cuya vigencia se cruza con las fechas del periodo. Solo él recibe horas de investigación, vinculación o prácticas» (`asignableEn`). «Unidad orgánica» y «Gestión autorizada».

**Decisiones que aplica**: D-16 y D-65 (la matriz: el Gestor tiene «Proyectos: lectura» con alcance propio), D-62 (un cambio de roles vale desde la próxima renovación de la sesión), D-64, D-70 (permisos alternativos), D-72 (validación y catálogo de errores), D-73 (cada gestor tiene el cargo de su gestión autorizada: G06 vinculación, G07 investigación), D-74 (mensajes en «tú») y D-76 (la carrera del coordinador, que se indica en «Roles de usuarios»). **Principios de la constitución**: II, III, IV, V, VII, IX, XIII y XIV.

**Punto de partida.**
- Los proyectos aprobados se registran y se consultan desde F03-H05 (`specs/023-cargos-proyectos`), con su condición de asignable en un periodo y, si no lo son, por qué: su estado, su vigencia o los dos.
- Los consultan quienes tienen «Docentes: lectura», «Catálogos y datos maestros: lectura» o «Distributivo del periodo: lectura». El Gestor de unidad, con «Proyectos: lectura» solo de lo propio, no los ve: un proyecto no tiene unidad y un usuario no está ligado a ninguna (aclaración del 2026-10-25 de F03-H05).
- La estructura orgánica tiene la unidad de cada gestión autorizada: en los datos de prueba, `G-VIN` (G06, vinculación) y `G-INV` (G07, investigación).
- El Coordinador de carrera ya tiene su carrera, que el Administrador indica en «Roles de usuarios» (F06-H05); el Gestor de unidad no tiene nada equivalente.

Esta historia agrega:
- **La unidad del Gestor:** el Administrador indica, en «Roles de usuarios», la unidad de cada Gestor de investigación o de vinculación (aclaración del 2026-12-02).
- **La unidad de un proyecto:** sale de su tipo. Los de investigación son de la unidad de la gestión de investigación (G07); los de vinculación, prácticas preprofesionales y servicio comunitario, de la de vinculación (G06) (aclaración del 2026-12-02).
- **«Proyectos» para el Gestor:** la lista de todos los proyectos de su unidad en un periodo, con sus participantes, sus horas aprobadas y si son asignables, con un filtro, en solo lectura (aclaración del 2026-12-02). Nada de otra unidad.

## Clarifications

### Session 2026-12-02

- Q: ¿Cómo sabe el sistema cuál es la unidad de cada Gestor de investigación o de vinculación? → A: La indica el Administrador en «Roles de usuarios», como la carrera del coordinador (D-76): solo las unidades activas de G06 y G07, una por Gestor. No se deduce del cargo vigente del docente de la cuenta.
- Q: ¿Cómo se sabe de qué unidad es un proyecto? → A: Por su tipo: investigación es de la unidad de la gestión de investigación (G07); vinculación, prácticas preprofesionales y servicio comunitario, de la de vinculación (G06). El proyecto no tiene un campo de unidad y la carga 9 no cambia.
- Q: ¿Qué proyectos lista «Proyectos» para el Gestor? → A: Todos los de su unidad, con su condición de asignable en el periodo y su motivo, y un filtro para ver todos, solo los asignables o solo los no asignables.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - El Gestor ve solo los proyectos de su unidad (Priority: P1)

Como Gestor de investigación o de vinculación, quiero ver los proyectos de mi unidad, con sus participantes y sus horas aprobadas, para saber qué horas tengo que confirmar en el distributivo.

**Why this priority**: es el primer escenario del issue y la razón de la historia. Sin él, F08-H02 no tiene sobre qué confirmar.

**Independent Test**:
1. Con la unidad `G-INV` indicada a `gestion.demo`, `gestion.demo` abre «Proyectos» con el periodo 2026-I.
2. Ve `INV-2025-01` e `INV-2026-02`, cada uno con sus participantes, el rol y las horas de cada uno, y sus horas semanales aprobadas.
3. No ve ningún proyecto de vinculación ni de prácticas.
4. Con la unidad cambiada a `G-VIN` y una sesión nueva, ve `VIN-2026-01`, `VIN-2026-02` y los siete de prácticas preprofesionales, y ninguno de investigación.

**Acceptance Scenarios**:

1. **Dado** dos unidades con proyectos aprobados, **cuando** el Gestor de una unidad abre «Proyectos», **entonces** ve solo los proyectos de su unidad, con sus participantes y sus horas aprobadas. *(issue)*
2. **Dado** un proyecto de la unidad, **cuando** el Gestor lo ve, **entonces** ve su código, su nombre, su tipo, su estado, su vigencia, su resolución del OCS con su fecha, sus carreras, su director y sus horas semanales aprobadas; y de cada participante, su identificación, su nombre, su rol y sus horas semanales, con la suma de esas horas.
3. **Dado** un proyecto de otra unidad, **cuando** el Gestor lo pide por su código, por la pantalla o por la API, **entonces** recibe la misma respuesta que para un proyecto que no existe: no se revela que existe.
4. **Dado** un Gestor, **cuando** abre «Proyectos», **entonces** la pantalla es de solo lectura: no ofrece registrar, corregir ni cambiar el estado de un proyecto, y si lo intenta por la API recibe el 403 común.
5. **Dado** un Gestor sin unidad indicada, **cuando** abre «Proyectos», **entonces** no ve ningún proyecto, y un aviso le dice que pida al Administrador que indique su unidad. Un dato sin configurar no abre todo.
6. **Dado** un usuario con el rol Gestor y otro rol que lee todos los proyectos (por ejemplo, Responsable de consolidación), **cuando** abre «Proyectos», **entonces** los ve todos: vale el alcance más amplio (RF-03).
7. **Dado** cualquier consulta de los proyectos, **cuando** termina, **entonces** no deja entrada en la bitácora: consultar no es un cambio.

---

### User Story 2 - El proyecto no vigente no puede recibir horas (Priority: P1)

Como Gestor, quiero ver qué proyectos de mi unidad no son asignables en el periodo y por qué, para no contar con horas que no puedo confirmar.

**Why this priority**: es el segundo escenario del issue y el criterio de RF-18. F08-H02 rechazará las horas de un proyecto no asignable; el Gestor tiene que saberlo antes.

**Independent Test**: con la unidad `G-VIN` y el periodo 2026-II (del 2026-10-05 al 2027-02-05), los siete proyectos de prácticas de 2026-I (vigentes hasta el 2026-08-14) aparecen como no asignables por su vigencia, y `VIN-2026-01` y `VIN-2026-02` como asignables.

**Acceptance Scenarios**:

1. **Dado** un proyecto de la unidad con la vigencia vencida, **cuando** el Gestor abre «Proyectos», **entonces** el proyecto aparece como no vigente **y** no se le pueden confirmar horas. *(issue)* En el lenguaje del glosario, aparece como **no asignable** en el periodo, con el motivo «vigencia»; la pantalla lo dice como «No asignable: fuera de vigencia en este periodo».
2. **Dado** un proyecto de la unidad finalizado o suspendido, **cuando** el Gestor lo ve, **entonces** aparece como no asignable por su estado; si además su vigencia no se cruza con el periodo, por los dos motivos.
3. **Dado** un proyecto aprobado o en ejecución cuya vigencia se cruza con las fechas del periodo, **cuando** el Gestor lo ve, **entonces** aparece como asignable.
4. **Dada** la lista, **cuando** el Gestor elige ver solo los asignables o solo los no asignables, **entonces** la lista muestra solo esos.
5. **Dada** la condición de asignable de un proyecto, **cuando** se calcula para el Gestor, **entonces** es la misma que ven en ese periodo quienes leen todos los proyectos (F03-H05): un solo cálculo.

---

### User Story 3 - El Administrador indica la unidad del Gestor (Priority: P1)

Como Administrador del sistema, quiero indicar la unidad de cada Gestor de investigación o de vinculación, para que cada uno vea solo los proyectos de la suya.

**Why this priority**: sin este dato no hay «lo propio» del Gestor, y US1 no se puede cumplir sin abrir todo.

**Independent Test**: el Administrador indica `G-INV` a `gestion.demo` en «Roles de usuarios», vuelve a abrir la pantalla y la ve; `gestion.demo` entra y ve los proyectos de investigación.

**Acceptance Scenarios**:

1. **Dado** un usuario con el rol Gestor de unidad, **cuando** el Administrador elige su unidad de la lista y guarda, **entonces** la pantalla la muestra junto a sus roles, y el cambio queda en la bitácora con el valor anterior y el nuevo.
2. **Dada** la lista de unidades que se ofrece, **cuando** el Administrador la abre, **entonces** solo tiene las unidades activas de las gestiones de investigación (G07) y de vinculación (G06).
3. **Dado** un Gestor con unidad, **cuando** el Administrador elige otra, **entonces** queda la nueva: un Gestor tiene una sola. El cambio vale desde la próxima renovación de su sesión (D-62).
4. **Dado** un usuario sin el rol Gestor de unidad, **cuando** se le intenta indicar una unidad, **entonces** el sistema lo rechaza con un error del catálogo, y la pantalla no lo ofrece.
5. **Dado** un Gestor al que se le quita el rol, **cuando** se guarda, **entonces** su unidad deja de valer, como la carrera del coordinador que deja de serlo.
6. **Dado** un usuario sin «Usuarios y roles: escritura», **cuando** intenta indicar la unidad por la API, **entonces** recibe el 403 común.

---

### Edge Cases

- **Un proyecto con participantes que también trabajan en proyectos de la otra unidad:** el Gestor ve a esos docentes solo en los proyectos de su unidad, con las horas de esos proyectos; no ve sus otros proyectos.
- **Un proyecto con carreras de varias coordinaciones:** su unidad sale de su tipo, no de sus carreras; aparece una sola vez, en la unidad que le corresponde.
- **Una estructura orgánica sin unidad activa para la gestión de investigación o de vinculación:** los proyectos de ese tipo no son de ningún Gestor; los siguen viendo quienes leen todos los proyectos.
- **La unidad indicada a un Gestor se desactiva en la estructura orgánica:** el Gestor no ve proyectos y el aviso le dice que su unidad no está activa, hasta que el Administrador le indique otra.
- **Un periodo que no existe:** responde con el error que ya usa la consulta de proyectos de un periodo (F03-H05).
- **Ningún periodo registrado:** la pantalla lo dice y no lista proyectos, como la de F03-H05.
- **Un proyecto de la unidad cuya suma de horas de participantes es menor que las aprobadas:** se muestra la suma y las aprobadas; no es un error (la carga 9 solo impide pasarlas).
- **El proceso del que se leen las unidades o los nombres de los docentes no responde:** la pantalla muestra el error del catálogo y no lista proyectos a medias.
- **Dos Gestores con la misma unidad:** los dos ven los mismos proyectos; esta historia no lo impide.

## Requirements *(mandatory)*

### Functional Requirements

**La unidad del Gestor**

- **FR-001**: El Administrador DEBE poder indicar, en «Roles de usuarios», una unidad para cada usuario con el rol Gestor de unidad, y cambiarla. Un Gestor tiene como mucho una. La unidad NO DEBE deducirse del cargo del docente de la cuenta (aclaración del 2026-12-02).
- **FR-002**: La pantalla DEBE ofrecer solo las unidades activas de la estructura orgánica cuya gestión autorizada es la de investigación (G07) o la de vinculación (G06). Al guardar, el sistema DEBE validar el formato del código; una unidad que no existe, está inactiva o es de otra gestión NO DEBE dar acceso a ningún proyecto (FR-011), como la carrera del coordinador (D-76).
- **FR-003**: Indicar una unidad a un usuario sin el rol Gestor de unidad DEBE rechazarse con un error del catálogo; quitarle el rol DEBE dejar sin efecto su unidad.
- **FR-004**: Indicar o cambiar la unidad de un Gestor DEBE dejar una entrada en la bitácora con quién, cuándo, el usuario, la unidad anterior y la nueva (principio VII).
- **FR-005**: La unidad del Gestor DEBE valer desde la próxima renovación de su sesión (D-62).

**La unidad de un proyecto**

- **FR-006**: La unidad de un proyecto DEBE salir de su tipo: los de investigación son de la unidad de la gestión de investigación (G07); los de vinculación, prácticas preprofesionales y servicio comunitario, de la unidad de la gestión de vinculación (G06). El proyecto no tiene un campo de unidad: la carga 9 y el registro de proyectos (F03-H05) NO DEBEN cambiar (aclaración del 2026-12-02).

**«Proyectos» para el Gestor**

- **FR-007**: Un usuario con «Proyectos: lectura» de alcance propio DEBE poder consultar los proyectos de su unidad en un periodo, y NO DEBE ver ni poder pedir los de otra unidad. Un proyecto de otra unidad DEBE responder como uno que no existe.
- **FR-008**: De cada proyecto, la consulta DEBE dar su código, su nombre, su tipo, su estado, su vigencia, su resolución del OCS con su fecha, sus carreras, su director, sus horas semanales aprobadas y sus participantes con su identificación, su nombre, su rol y sus horas semanales, y la suma de esas horas.
- **FR-009**: De cada proyecto, la consulta DEBE decir si es asignable en el periodo y, si no, por qué: su estado, su vigencia o los dos. El cálculo DEBE ser el mismo de F03-H05.
- **FR-010**: La pantalla DEBE listar todos los proyectos de la unidad, sea cual sea su estado o su vigencia, proponer el periodo más reciente y permitir elegir otro, y permitir ver todos, solo los asignables o solo los no asignables (aclaración del 2026-12-02).
- **FR-011**: Un Gestor sin unidad indicada, o con una unidad que ya no está activa, NO DEBE ver ningún proyecto, y la pantalla DEBE decirle qué pedir al Administrador.
- **FR-012**: Un usuario con varios roles DEBE ver los proyectos con el alcance más amplio de sus permisos (RF-03): si uno de sus roles lee todos, los ve todos.
- **FR-013**: Para el Gestor, «Proyectos» DEBE ser de solo lectura. Registrar, corregir o cambiar el estado de un proyecto DEBE seguir exigiendo los permisos de F03-H05; el Gestor recibe el 403 común.
- **FR-014**: Consultar los proyectos NO DEBE dejar entrada en la bitácora.
- **FR-015**: Lo que ya ven en «Proyectos» quienes leen todos los proyectos NO DEBE cambiar.
- **FR-016**: El menú DEBE ofrecer «Proyectos» al Gestor de unidad.

**Pantallas y errores**

- **FR-017**: La pantalla de proyectos del Gestor y la unidad en «Roles de usuarios» DEBEN cumplir WCAG 2.1 AA; el aviso del Gestor sin unidad DEBE anunciarse a los lectores de pantalla.
- **FR-018**: El código de la unidad indicada DEBE validarse por su tipo y su largo (principio XIV, D-72), y cada error nuevo DEBE estar en el catálogo, con su clasificación, causa, acción y descripción técnica (principio XIII).

### Key Entities

- **Unidad del Gestor** (de Identidad y acceso, nueva): la unidad orgánica que el Administrador indica a un usuario con el rol Gestor de unidad. Una como mucho; es «lo propio» de su «Proyectos: lectura».
- **Unidad orgánica** (de Académico, existente): la de la gestión autorizada de investigación (G07) o de vinculación (G06), activa.
- **Proyecto aprobado** (de Datos maestros, existente): su tipo dice de qué unidad es.
- **Participante** (de Datos maestros, existente): el docente, su rol y sus horas semanales en el proyecto.
- **Proyecto asignable** (de Datos maestros, existente, calculado): la condición del proyecto en un periodo, con su motivo.
- **Periodo académico** (de Académico, existente): contra el que se decide si un proyecto es asignable.
- **Entrada de bitácora** (existente): la de cada cambio de la unidad de un Gestor.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El Gestor encuentra los proyectos asignables de su unidad en un periodo, con sus participantes y sus horas, en menos de 1 minuto y sin ayuda.
- **SC-002**: Con los 11 proyectos de los datos de prueba, el Gestor de investigación ve exactamente los 2 de investigación y el de vinculación exactamente los 9 restantes; ninguno ve un proyecto de la otra unidad, ni por la pantalla ni pidiéndolo por su código.
- **SC-003**: En cada periodo de prueba, la condición de asignable de cada proyecto que ve el Gestor coincide en el 100 % de los casos con la que ven quienes leen todos los proyectos.
- **SC-004**: Un Gestor sin unidad indicada no ve ningún proyecto, probado por la pantalla y por la API.
- **SC-005**: El 100 % de los intentos del Gestor de registrar o corregir un proyecto se rechazan con el 403 común.
- **SC-006**: Cada cambio de la unidad de un Gestor aparece en la bitácora con el valor anterior y el nuevo, y ninguna consulta de los proyectos deja entrada.
- **SC-007**: La lista de proyectos de una unidad, con los datos de prueba, carga en menos de 2 segundos.
- **SC-008**: Las pantallas no tienen fallas de accesibilidad WCAG 2.1 AA en la revisión automática.

## Assumptions

- **Quién indica la unidad:** el Administrador, en «Roles de usuarios», como la carrera del coordinador (F06-H05, D-76; aclaración del 2026-12-02). No se deduce del cargo vigente del docente de la cuenta: la cuenta del Gestor de la demo no tiene identificación, y la del coordinador tampoco se deduce.
- **La unidad de un proyecto sale de su tipo** (aclaración del 2026-12-02): la carga 9 no trae unidad, y el Gestor de vinculación es quien organiza también las prácticas preprofesionales y el servicio comunitario. No se agrega un campo al proyecto.
- **Qué unidades se ofrecen:** solo las de las gestiones G06 y G07, porque el rol es «Gestor de investigación o de vinculación» (D-16) y solo esos tipos de proyecto existen.
- **Qué se lista:** todos los proyectos de la unidad, también los finalizados, los suspendidos y los de vigencia vencida, para que el Gestor vea por qué no puede contar con ellos (aclaración del 2026-12-02).
- **«Vigente» en el issue:** es la condición «asignable» del glosario en el periodo elegido, que ya mira el estado y la vigencia (F03-H05). No se crea otro cálculo.
- **«No se le pueden confirmar horas»:** la confirmación es de F08-H02. Aquí la condición de no asignable queda visible y es la que F08-H02 usará para rechazar.
- **Qué periodo:** el más reciente, como en la pantalla de proyectos de F03-H05; el Gestor puede elegir otro.
- **Los nombres de los participantes:** el Gestor los ve solo en los proyectos de su unidad; los datos de prueba son ficticios (principio IX).
- **La demo:** `gestion.demo` recibe la unidad `G-INV` al poblar la demo (`deploy/equipo/poblar_demo.sh`), después de confirmar la estructura orgánica, para mostrar el primer escenario; el Administrador la cambia a `G-VIN` para mostrar la otra unidad.
- **Fuera de alcance:**
  - confirmar las horas de los participantes y la etapa de unidades (F08-H02);
  - que el Gestor registre o corrija proyectos;
  - las unidades de otras gestiones (G08 a G21) y sus horas de gestión;
  - deducir la unidad del Gestor de su cargo;
  - exportar la lista de proyectos.
