# Feature Specification: Confirmar las horas de los participantes de los proyectos de la unidad

**Feature Branch**: `065-confirmar-horas-proyectos`

**Created**: 2026-12-02

**Status**: Draft

**Input**: User description: "F08-H02"

**Origen**: issue #262 · historia (`tipo:historia`, RF-26, RF-28, RN-25, prioridad must) · feature F08 (Confirmar las horas de los proyectos de la unidad, #255) · milestone «Ola 4 · Publicado» · Ola del secuenciador: Incremento 1 · servicio 05-generacion · tamaño M · persona: Fernando Lema. Depende de F08-H01 (#261, «Ver los proyectos aprobados de mi unidad»), F07-H01 (#50, los totales del docente) y F12-H02 (#57, el avance por etapas). Las tres están terminadas. Es la última historia de F08.

**Nombre del rol**: el texto usa el del glosario, «Gestor de investigación o de vinculación», o «Gestor» a secas. `GESTOR_UNIDAD` es su identificador en la matriz D-16.

**Historia (tal como está en el issue)**: Como Gestor de investigación o vinculación, quiero confirmar en el distributivo las horas de investigación o vinculación de cada participante de los proyectos de mi unidad, para que queden registradas y validadas contra la dedicación del docente.

**Requerimientos que cubre**:
- **RF-26:** asignar actividades no lectivas con horas semanales: investigación, vinculación y las demás, cada una con su componente.
- **RF-28:** cada asignación se valida contra las reglas parametrizadas. Una violación dura bloquea; una blanda pide justificación. La validación usa el total del docente en todas las carreras y unidades, no solo en la que asigna (D-01). Criterio de la ERS: «Una asignación que lleva a 42 h a un docente TC no se guarda y muestra "horas laborales excedidas"».
- **RN-25:** las horas de investigación, vinculación y tutoría de prácticas solo se asignan contra un proyecto aprobado y vigente.
- **D-16:** el Gestor tiene «Proyectos aprobados y horas de sus participantes» de escritura y «Envía su planificación» de aprobación, sobre lo propio.
- **Glosario:** «Planificación de la unidad: las horas de los proyectos que confirma el gestor de una unidad (incremento 1)». «Gestor de investigación o de vinculación: rol que confirma las horas de los proyectos de su unidad». «Unidad del gestor» y «Proyecto aprobado», con su unidad (D-124). `ActividadNoLectiva`: «Investigación y vinculación solo contra un proyecto aprobado y vigente».

**Decisiones que aplica**:
- **D-124:** la unidad del Gestor, el alcance «lo propio» y la unidad de un proyecto por su tipo.
- **D-89 y ADR-007:** la configuración del flujo y sus etapas; `BORRADOR_UNIDADES` está desactivada por defecto «porque las unidades no tienen parcial».
- **F12-H02:** el avance genérico de las etapas por el rol de cada una.
- **D-01:** la validación con el total del docente.
- **D-78:** la asignación sin horas suficientes, con aviso.
- **D-94:** un guardado que no cambia nada no deja entrada.
- **D-62, D-64, D-72 y D-74.**

**Principios de la constitución**: I, II (Generación es dominio central: DDD táctico), III, IV, V, VI, VII, VIII, IX, XIII y XIV.

**Punto de partida.**
- El Gestor ve los proyectos de su unidad, con sus participantes, sus horas aprobadas y si son asignables en el periodo (F08-H01). No puede registrar nada.
- El Coordinador de carrera ya asigna actividades no lectivas en el parcial de su carrera (F06-H04), también las de investigación, vinculación y tutoría de prácticas contra un proyecto del docente. Esas asignaciones pasan por las reglas duras y blandas (F07-H02 y F07-H03), y los totales del docente las suman en todas las carreras (F07-H01).
- La etapa `BORRADOR_UNIDADES` («Planificación de investigación y vinculación», rol `GESTOR_UNIDAD`) existe en el flujo, pero está desactivada por defecto. El avance genérico ya la mueve si está activa (F12-H02).

Esta historia agrega:
- **La etapa de unidades activa:** después de la propuesta de las carreras, el distributivo pasa a `BORRADOR_UNIDADES`, que el Gestor avanza al terminar.
- **La planificación de la unidad:** la parte del distributivo con las horas que confirma el Gestor de cada unidad, como el parcial de una carrera.
- **Confirmar las horas de un participante:** en un proyecto asignable de su unidad, con un tope en sus horas aprobadas, y con las mismas reglas que cualquier asignación.

## Clarifications

### Session 2026-12-02

- Q: ¿Dónde quedan guardadas las horas que confirma el Gestor dentro del distributivo? → A: En una «planificación de la unidad», una por cada unidad activa de G06 y G07 dentro de cada versión, como el parcial de una carrera.
- Q: ¿Qué pasa con las horas que el Coordinador de carrera ya asigna contra un proyecto (F06-H04)? → A: Esa vía se mantiene, y el tope de las horas aprobadas del participante es común: la suma de lo confirmado por el Gestor y lo asignado por las carreras contra el mismo proyecto no lo pasa.
- Q: ¿La etapa de unidades queda activa en la configuración por defecto del flujo? → A: Sí. `BORRADOR_UNIDADES` pasa a activa por defecto; un periodo que quiera saltarla carga una configuración que la desactive.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Confirmar las horas de un participante (Priority: P1)

Como Gestor, quiero confirmar las horas de cada participante de un proyecto asignable de mi unidad, para que queden en el distributivo y cuenten en la carga del docente.

**Why this priority**: es el primer escenario del issue y la razón de la historia. Sin él, las horas de investigación y vinculación de los proyectos no llegan al distributivo por la vía que define D-16.

**Independent Test**:
1. Con 2026-I en `BORRADOR_UNIDADES` y la unidad `G-INV`, `gestion.demo` abre «Proyectos».
2. En `INV-2026-02` confirma 10 h de investigación para el investigador.
3. La planificación de la unidad lo muestra.
4. Los totales del docente suben 10 h de investigación en todas las carreras.
5. La bitácora tiene la entrada.

**Acceptance Scenarios**:

1. **Dado** un participante con 4 h semanales aprobadas en un proyecto vigente de mi unidad, **cuando** confirmo sus 4 h en la etapa de unidades, **entonces** el distributivo registra 4 h de investigación o vinculación para ese docente **y** los totales del docente se recalculan en todas las carreras y unidades. *(issue)*
2. **Dado** un participante, **cuando** confirmo sus horas, **entonces** elijo la actividad del catálogo que corresponde al tipo del proyecto: una de investigación para un proyecto de investigación; una de vinculación para uno de vinculación o de servicio comunitario; la tutoría de prácticas para uno de prácticas preprofesionales.
3. **Dado** un participante con horas ya confirmadas, **cuando** confirmo otras horas para el mismo proyecto y la misma actividad, **entonces** queda una sola confirmación, con las horas nuevas, y el cambio queda en la bitácora con el valor anterior y el nuevo.
4. **Dada** una confirmación, **cuando** la quito, **entonces** sus horas dejan de contar en los totales y el cambio queda en la bitácora.
5. **Dadas** unas horas vacías, en 0, negativas, con más de dos decimales o que no son un número, **cuando** confirmo, **entonces** veo qué corregir y no se guarda nada.
6. **Dada** una confirmación igual a la que ya estaba, **cuando** la guardo, **entonces** no cambia nada ni deja entrada (D-94).

---

### User Story 2 - No pasar de las horas aprobadas (Priority: P1)

Como Gestor, quiero que el sistema no acepte más horas que las aprobadas para el participante, para que el distributivo respete lo que aprobó el OCS.

**Why this priority**: es el segundo escenario del issue y el sentido de «confirmar»: las horas salen de un proyecto aprobado.

**Independent Test**: con un participante de 10 h aprobadas, confirmar 12 h y ver el rechazo con las 10 h; confirmar 10 h y ver que se guarda.

**Acceptance Scenarios**:

1. **Dado** un participante con 4 h aprobadas, **cuando** intento confirmar 6 h, **entonces** el sistema lo rechaza indicando las horas aprobadas. *(issue)*
2. **Dado** un participante al que un Coordinador de carrera ya le asignó horas contra el mismo proyecto en el parcial de su carrera (F06-H04), **cuando** confirmo horas, **entonces** el tope es lo aprobado menos lo ya asignado, y la pantalla dice cuánto asignó cada carrera.
3. **Dado** un proyecto que no es asignable en el periodo (por su estado o su vigencia, F08-H01), **cuando** intento confirmar horas de un participante, **entonces** el sistema lo rechaza con el motivo, y la pantalla no lo ofrece.
4. **Dado** un docente que no es participante del proyecto, **cuando** se pide confirmar horas para él, **entonces** el sistema lo rechaza.

---

### User Story 3 - Las reglas de cualquier asignación (Priority: P1)

Como Gestor, quiero que la confirmación pase por las mismas reglas que cualquier asignación, para no sobrecargar a un docente que ya tiene su dedicación completa.

**Why this priority**: es el tercer escenario del issue y el criterio de RF-28.

**Independent Test**: con un docente de tiempo completo que ya tiene 40 h entre clases y actividades, confirmar 4 h de un proyecto y ver la regla dura incumplida.

**Acceptance Scenarios**:

1. **Dado** un docente cuya dedicación ya está completa con sus horas de clase, **cuando** confirmo horas de un proyecto para él, **entonces** el sistema muestra la regla que se incumple, como en cualquier asignación. *(issue)* Si la regla es dura, no se guarda.
2. **Dada** una regla blanda que vería el panel al consolidar, **cuando** confirmo, **entonces** se guarda, como cualquier actividad no lectiva: sus blandas se justifican al consolidar (D-85). Solo las reglas duras y el tope del proyecto impiden guardar (cambio del plan, research §10).
3. **Dado** un docente con proyecto aprobado y más de 16 h de docencia (RN-13), **cuando** confirmo, **entonces** se aplica la regla igual que si la asignara un Coordinador.
4. **Dado** un docente sin horas suficientes, **cuando** confirmo, **entonces** se guarda con el aviso (D-78), si ninguna regla dura lo impide.

---

### User Story 4 - Solo en la etapa de unidades (Priority: P1)

Como Gestor, quiero confirmar las horas solo mientras el distributivo está en la etapa de unidades, para que mis cambios no alteren lo que ya se consolidó o se revisa.

**Why this priority**: es el cuarto escenario del issue. Sin el límite, el Gestor cambiaría el distributivo en cualquier momento.

**Independent Test**: con el distributivo en `BORRADOR_CARRERA` o en `EN_CONSOLIDACION`, intentar confirmar y ver el rechazo; avanzarlo a `BORRADOR_UNIDADES` y confirmar.

**Acceptance Scenarios**:

1. **Dado** el distributivo fuera de la etapa de unidades, **cuando** el Gestor intenta confirmar horas, **entonces** el sistema lo rechaza, porque solo esa etapa admite sus cambios. *(issue)*
2. **Dado** el distributivo en `BORRADOR_CARRERA`, **cuando** se completa la propuesta de las carreras y se avanza, **entonces** pasa a `BORRADOR_UNIDADES`, y la bandeja del Gestor le dice que su planificación está abierta.
3. **Dado** el distributivo en `BORRADOR_UNIDADES`, **cuando** el Gestor termina, **entonces** lo avanza a `EN_CONSOLIDACION` (F12-H02), y desde ahí sus confirmaciones ya no cambian.
4. **Dado** un periodo sin distributivo o cerrado, **cuando** el Gestor abre «Proyectos», **entonces** ve sus proyectos (F08-H01) sin la acción de confirmar, y la pantalla dice por qué.
5. **Dado** un Coordinador de carrera, **cuando** el distributivo está en `BORRADOR_UNIDADES`, **entonces** lo que ya podía hacer en su parcial no cambia por esta historia.

---

### User Story 5 - Ver la planificación de la unidad (Priority: P2)

Como Gestor, quiero ver lo que ya confirmé en mi unidad, por proyecto y por participante, para saber qué me falta.

**Why this priority**: sin esta vista, el Gestor no sabe qué confirmó.

**Independent Test**: confirmar horas a dos participantes de dos proyectos y verlos en la planificación de la unidad, con la suma por proyecto frente a sus horas aprobadas.

**Acceptance Scenarios**:

1. **Dados** dos proyectos de mi unidad con confirmaciones, **cuando** abro «Proyectos» en el periodo del distributivo, **entonces** cada participante muestra sus horas aprobadas, las confirmadas por mí, las asignadas por las carreras contra ese proyecto y lo que le queda.
2. **Dado** un proyecto sin confirmaciones, **cuando** lo veo, **entonces** sus participantes dicen que están pendientes.
3. **Dado** quien lee todo el distributivo (por ejemplo, el Responsable de consolidación), **cuando** consulta las actividades del docente, **entonces** ve las confirmadas por el Gestor como las de cualquier carrera, con la unidad que las registró.

---

### Edge Cases

- **Un docente que participa en proyectos de las dos unidades:** cada Gestor confirma solo los de su unidad. Los totales del docente suman las dos.
- **Dos Gestores con la misma unidad:** los dos editan la misma planificación de la unidad. La última confirmación vale, y la bitácora dice quién hizo cada una.
- **El docente pasa a inactivo o se le quita del proyecto después de confirmar:** la confirmación sigue hasta que el Gestor la quite. Al consolidar, el panel de inconsistencias la muestra, como a cualquier asignación (F10-H01).
- **El proyecto deja de ser asignable después de confirmar** (por ejemplo, se suspende): igual que el caso anterior; no se puede confirmar de nuevo.
- **El Coordinador asigna horas contra el mismo proyecto después de que el Gestor confirmó:** el tope del participante vale también para él; la suma de los dos no pasa lo aprobado.
- **Un Gestor sin unidad o con una unidad no válida:** los avisos de F08-H01 (`COMUN_UNIDAD_SIN_INDICAR`, `DOCENTES_UNIDAD_NO_VALIDA`), sin la acción de confirmar.
- **Una reforma del distributivo publicado:** la versión nueva vuelve a `EN_CONSOLIDACION`, como cualquier reforma (D-113), sin pasar por la etapa de unidades. Las confirmaciones de la versión anterior se copian a la nueva como las demás asignaciones (cambio del plan, research §10).
- **El proceso del que se leen los proyectos o la etapa no responde:** no se guarda nada, y la pantalla muestra el error del catálogo.
- **Dos confirmaciones simultáneas del mismo participante:** queda una, como en cualquier guardado del agregado de la versión (D-83).

## Requirements *(mandatory)*

### Functional Requirements

**La etapa de unidades**

- **FR-001**: La configuración del flujo por defecto DEBE tener `BORRADOR_UNIDADES` activa (aclaración del 2026-12-02), después de `BORRADOR_CARRERA` y antes de `EN_CONSOLIDACION`, con el rol `GESTOR_UNIDAD`. Una configuración cargada que la desactive DEBE seguir valiendo (ADR-007).
- **FR-002**: Confirmar, corregir o quitar horas DEBE estar permitido solo con el distributivo del periodo en `BORRADOR_UNIDADES`. Fuera de ella, el sistema DEBE rechazarlo con un error del catálogo que diga en qué etapa está.
- **FR-003**: El avance de `BORRADOR_UNIDADES` DEBE seguir siendo el de F12-H02: lo hace quien tiene el rol de la etapa, y deja su notificación.

**La planificación de la unidad**

- **FR-004**: Cada versión del distributivo DEBE tener una planificación por cada unidad de las gestiones G06 y G07 que confirmó horas: existe desde la primera confirmación de esa unidad, con las horas que confirma su Gestor, como el parcial de una carrera (aclaración del 2026-12-02; research §1). Las horas NO DEBEN guardarse en el parcial de una carrera.
- **FR-005**: Una confirmación DEBE registrar el docente, el proyecto, la actividad del catálogo, las horas semanales, quién y cuándo, y DEBE contar como una actividad no lectiva del docente en su componente.

**Confirmar**

- **FR-006**: El Gestor DEBE poder confirmar horas solo para un participante de un proyecto de su unidad (D-124) que sea asignable en el periodo (F08-H01). Un proyecto de otra unidad DEBE responder como uno que no existe.
- **FR-007**: La actividad DEBE ser del catálogo de la versión de normativa del periodo y del tipo del proyecto: de investigación para uno de investigación; de vinculación para uno de vinculación o de servicio comunitario; la tutoría de prácticas (140 f) para uno de prácticas preprofesionales.
- **FR-008**: Las horas DEBEN ser mayores que 0, con hasta dos decimales (D-77). La suma de las horas del participante en ese proyecto, en todas las planificaciones y los parciales de la versión, NO DEBE pasar sus horas semanales aprobadas: el tope es común al Gestor y a las carreras (aclaración del 2026-12-02). El rechazo DEBE decir las horas aprobadas y las ya asignadas.
- **FR-009**: Cada confirmación DEBE pasar por las mismas reglas que una actividad no lectiva del Coordinador (F07-H02), con el total del docente en todas las carreras y unidades (D-01). Una regla dura DEBE impedir guardar. Las blandas se justifican al consolidar (D-85), como las de cualquier actividad (cambio del plan, research §10).
- **FR-010**: Confirmar de nuevo el mismo docente, proyecto y actividad DEBE reemplazar las horas. Quitar una confirmación DEBE estar permitido en la etapa.
- **FR-011**: Cada confirmación, corrección o retiro DEBE dejar una entrada en la bitácora con quién, cuándo, la unidad, el docente, el proyecto, la actividad y las horas anteriores y nuevas. Un guardado sin cambios NO DEBE dejarla (D-94).
- **FR-012**: Los totales del docente (F07-H01) DEBEN incluir las horas confirmadas, en todas las carreras y unidades.

**Ver**

- **FR-013**: «Proyectos» DEBE mostrar al Gestor, por participante, sus horas aprobadas, las confirmadas en su unidad, las asignadas por las carreras contra ese proyecto y lo que queda. DEBE ofrecer confirmar, corregir y quitar solo en la etapa de unidades; fuera de ella, la pantalla DEBE decir por qué no.
- **FR-014**: Quienes leen el distributivo DEBEN ver las horas confirmadas en las actividades del docente, con la unidad que las registró.

**El acceso**

- **FR-015**: Confirmar, corregir y quitar DEBE exigir «Proyectos: escritura» (el del Gestor, sobre lo propio). Con alcance propio, solo en su unidad; sin unidad, `COMUN_UNIDAD_SIN_INDICAR`. Cualquier otro usuario DEBE recibir el 403 común.
- **FR-016**: Lo que ya hacen el Coordinador en su parcial y quienes leen o mantienen los proyectos NO DEBE cambiar, salvo el tope de FR-008, que también vale para el Coordinador.

**Pantallas y errores**

- **FR-017**: La confirmación DEBE cumplir WCAG 2.1 AA, y su resultado o su rechazo DEBEN anunciarse a los lectores de pantalla.
- **FR-018**: Las horas DEBEN validarse por su tipo y su largo en el servidor y en la pantalla (principio XIV), y cada error nuevo DEBE estar en el catálogo con sus 8 columnas (principio XIII).

### Key Entities

- **Planificación de la unidad** (de Distributivo, nueva): la parte de una versión del distributivo con las horas que confirma el Gestor de una unidad. Una por unidad activa de G06 y G07. Es el término del glosario.
- **Confirmación de horas**: no es una entidad aparte, sino una actividad no lectiva de la planificación de la unidad, con su proyecto (research §2). Lleva el docente, el proyecto, la actividad del catálogo, las horas, quién y cuándo.
- **Actividad no lectiva** (existente): la de un parcial de carrera o de la planificación de una unidad. Cuenta en los totales del docente.
- **Proyecto aprobado y participante** (de Datos maestros, existentes): el tipo dice la unidad y la actividad posible; las horas del participante son el tope.
- **Etapa del flujo** (de Aprobación, existente): `BORRADOR_UNIDADES` es la única que admite las confirmaciones.
- **Entrada de bitácora** (existente).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El Gestor confirma las horas de un participante en menos de 1 minuto y con tres acciones como mucho (elegir el participante, la actividad y las horas, y confirmar).
- **SC-002**: Ninguna confirmación deja a un participante con más horas que las aprobadas en su proyecto, sumando las de las carreras, probado al confirmar y al asignar desde una carrera.
- **SC-003**: El 100 % de las confirmaciones fuera de `BORRADOR_UNIDADES`, de un proyecto de otra unidad o no asignable, o para quien no es participante, se rechazan sin guardar nada.
- **SC-004**: Una confirmación que lleva a un docente de tiempo completo por encima de su dedicación no se guarda, con el mismo mensaje que una asignación de una carrera.
- **SC-005**: Los totales del docente reflejan una confirmación en la siguiente consulta, en todas las carreras y unidades.
- **SC-006**: El 100 % de las confirmaciones, correcciones y retiros quedan en la bitácora, y ninguna consulta deja entrada.
- **SC-007**: Confirmar unas horas, con la validación de las reglas, responde en menos de 2 segundos con los datos de prueba.
- **SC-008**: La pantalla no tiene fallas de accesibilidad WCAG 2.1 AA en la revisión automática.

## Assumptions

- **Dónde quedan las horas** (aclaración del 2026-12-02): en una planificación por unidad, dentro de la versión del distributivo, como el parcial de una carrera. Es el término del glosario («Planificación de la unidad») y lo que D-89 decía que faltaba para activar la etapa. No se guardan en el parcial de la carrera del docente.
- **Las horas de las carreras contra un proyecto** (aclaración del 2026-12-02): siguen permitidas (F06-H04, FR-016), y el tope de lo aprobado es común a todas. Así no se cuentan dos veces las horas de un participante.
- **La etapa activa por defecto** (aclaración del 2026-12-02): la configuración por defecto cambia `BORRADOR_UNIDADES` a activa. Las configuraciones ya cargadas en un periodo no cambian; un periodo que quiera saltarla carga una configuración que la desactive.
- **Qué actividad:** el Gestor elige una del catálogo del tipo del proyecto. Para prácticas preprofesionales solo hay una, la tutoría (140 f), y se elige sola.
- **«Horas aprobadas»:** las del participante en el proyecto (carga 9), no las totales del proyecto.
- **Las reglas:** las duras de F07-H02, sin reglas nuevas (principio VI). El tope del proyecto es un dato del proyecto, no una regla parametrizada.
- **El envío:** «Envía su planificación» (D-16) es el avance de la etapa de F12-H02. No hay un envío ni un PDF propio de la planificación de la unidad.
- **La demo:** `gestion.demo` tiene la unidad `G-INV` (F08-H01), y `poblar_demo.sh` deja el distributivo en la etapa de carreras; avanzar a la de unidades es parte de la comprobación.
- **Datos ficticios** (principio IX).
- **Fuera de alcance:**
  - que el Coordinador deje de asignar horas contra proyectos;
  - las horas de gestión de los cargos (F07);
  - un PDF o un envío propio de la planificación de la unidad;
  - devolver la planificación al Gestor desde la consolidación;
  - las unidades de otras gestiones.
