# Feature Specification: Ajustar el consolidado en la revisión del Vicerrectorado

**Feature Branch**: `067-ajustar-consolidado`

**Created**: 2026-12-05

**Status**: Draft

**Input**: User description: "F09-H02." La historia F09-H02 no existe: la feature F09 (#256) tiene una sola historia, F09-H01, ya cerrada. El autor eligió especificar F11-H01 (#264), la siguiente historia abierta de la Ola 4.

**Origen**: issue #264 · historia (`tipo:historia`, RF-28, RF-35, prioridad must) · feature F11 (Revisar, ajustar o devolver con observación, #257) · milestone «Ola 4 · Publicado» · Ola del secuenciador: Incremento 1 · servicio 05-generacion · tamaño M · persona: Vicerrector académico. Depende de F12-H02 (#57, el avance por etapas), F07-H01 (#50, los totales del docente al instante) y F13-H01 (#60, aprobar el contenido y congelar la versión). Las tres están terminadas. La otra historia de F11 es F11-H02 (#265, devolver el consolidado desde la revisión).

**Historia (tal como está en el issue)**: Como Vicerrector académico, quiero ajustar asignaciones y actividades del consolidado mientras lo reviso, para corregirlo sin devolverlo cuando el cambio es pequeño.

**Requerimientos que cubre**:
- **RF-35:** el Vicerrector revisa la propuesta, la ajusta y la envía a la siguiente etapa. Su criterio en la ERS: «Las modificaciones generan una nueva versión.»
- **RF-28:** cada asignación se valida contra las reglas parametrizadas. Las violaciones duras bloquean; las blandas exigen una justificación. La validación usa el total del docente en todas las carreras y unidades (D-01).
- **RF-59:** el versionado interno: «cada ajuste del Vicerrector (RF-35), devolución o reforma (RF-40) crea una versión, y la firma se aplica siempre sobre una versión congelada (RF-38)».
- **Glosario:** «Ajuste del Vicerrector: cambio que el Vicerrector hace en EN_REVISION_VRA. Crea una versión nueva.» «Versión del distributivo: EDITABLE, CONGELADA o ANULADA. Una versión nueva copia las asignaciones de la anterior y registra el motivo (ajuste, devolución, reforma o rechazo en firma).»

**Decisiones que aplica**:
- **D-99:** desde EN_REVISION_VRA el consolidado no cambia. Esta historia lo precisa: en EN_REVISION_VRA, el rol de la etapa puede ajustarlo; los demás siguen sin poder cambiarlo. Lo dice la nota del issue.
- **D-100:** aprobar el contenido es del rol de EN_REVISION_VRA (VICERRECTOR) y congela la versión vigente. Esta historia le suma una condición: no aprobar con inconsistencias abiertas.
- **MD-07:** enviar a revisión exige 0 inconsistencias duras y 0 blandas sin justificar.
- **D-106 y D-113:** cómo se crea hoy una versión nueva (rechazo en firma y reforma): copia las asignaciones, las actividades, el consolidado y su informe, y registra el motivo.
- **D-83 y MD-01:** la versión es un solo agregado y se bloquea al guardar.
- **D-16:** el Vicerrector lee el distributivo de todas las carreras.
- **D-94:** guardar lo que ya existe no deja entrada en la bitácora.

**Principios de la constitución**: II, III, IV, V, VII, VIII, IX, XIII y XIV.

**Punto de partida.** Hoy, en EN_REVISION_VRA, el Vicerrector solo puede aprobar el contenido, y desde F11-H02 podrá devolverlo. Si encuentra un error pequeño, como un docente equivocado en un paralelo o unas horas de más en una actividad, la única salida es devolver los parciales y esperar que las carreras los corrijan y los vuelvan a enviar.

Esta historia agrega:
- **El ajuste:** el Vicerrector cambia una asignación o una actividad de un docente desde el consolidado, con el motivo, y el cambio queda en una versión nueva.
- **La validación de siempre:** cada ajuste pasa por las mismas reglas que el trabajo de las carreras, con el total del docente en todas las carreras y unidades. El panel de inconsistencias se recalcula.
- **Aprobar sin inconsistencias:** aprobar el contenido exige, como enviar a revisión, que no queden inconsistencias abiertas.

## Clarifications

### Session 2026-12-05

- Q: ¿Cada ajuste crea su propia versión, o la revisión abre una versión que recibe todos sus ajustes? → A: El primer ajuste de la revisión crea la versión nueva, con el motivo «ajuste del Vicerrector», y los siguientes de la misma revisión la editan. Cada ajuste queda con su motivo en la bitácora y en el consolidado. Si el distributivo sale de EN_REVISION_VRA y vuelve (por un rechazo en firma), el primer ajuste de esa revisión abre otra versión.
- Q: ¿Desde qué pantalla hace el Vicerrector los ajustes? → A: Desde «Oferta y propuesta de docentes» y «Actividades», las mismas de las carreras, con su sugerencia, su validación al instante y su justificación. En EN_REVISION_VRA le dejan elegir cualquier carrera o unidad y piden el motivo. «Consolidado del periodo» lista los ajustes y enlaza a esas pantallas.
- Q: ¿El documento firmable del consolidado lista los ajustes del Vicerrector? → A: No. Muestra el contenido de la versión congelada, como hasta ahora; los ajustes quedan en la versión, en el consolidado y en la bitácora.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ajustar una asignación o una actividad (Priority: P1)

Como Vicerrector académico, con el distributivo en EN_REVISION_VRA, cambio una asignación o una actividad de un docente y escribo por qué, para corregir el consolidado sin devolverlo.

**Why this priority**: es el primer escenario del issue y el núcleo de la historia.

**Independent Test**: con el distributivo en EN_REVISION_VRA, desde «Oferta y propuesta de docentes», que muestra todas las carreras, cambiar el docente de un paralelo con un motivo. El consolidado muestra el docente nuevo, la versión vigente es otra, y el cambio queda con quién, cuándo y el motivo.

**Acceptance Scenarios**:

1. **Dado** el distributivo en EN_REVISION_VRA sin ajustes, **cuando** cambio el docente propuesto de una asignatura y paralelo y escribo el motivo, **entonces** el cambio queda en una versión nueva, con quién, cuándo y el motivo, y la anterior se conserva.
2. **Dado** que ya hice un ajuste en esta revisión, **cuando** hago otro, **entonces** queda en la misma versión nueva, con su propio motivo, sin crear otra.
3. **Dado** el distributivo en EN_REVISION_VRA, **cuando** quito la propuesta de un paralelo, o agrego, cambio o quito una actividad de un docente, con el motivo, **entonces** pasa lo mismo.
4. **Dado** un ajuste sin motivo, o con un motivo de menos de 10 caracteres sin contar los espacios de los extremos, **cuando** lo guardo, **entonces** no se guarda y se me dice por qué.
5. **Dado** un ajuste guardado, **cuando** veo el consolidado, **entonces** veo el número de la versión vigente y la lista de ajustes de la revisión, cada uno con el docente, la carrera o la unidad, qué cambió, quién, cuándo y el motivo.
6. **Dado** un ajuste guardado, **cuando** reviso la bitácora, **entonces** hay una entrada del ajuste con el periodo, la versión, el docente, lo anterior, lo nuevo y el motivo.
7. **Dado** un ajuste que no cambia nada (el mismo docente o las mismas horas), **cuando** lo guardo, **entonces** no se crea una versión ni una entrada (D-94).

---

### User Story 2 - La validación y el panel se recalculan (Priority: P1)

Como Vicerrector académico, veo al instante si mi ajuste viola una regla, con los totales del docente en todas las carreras y unidades, y el panel de inconsistencias al día.

**Why this priority**: es el resto del primer escenario del issue; un ajuste sin validar podría romper una regla que las carreras sí cumplieron.

**Independent Test**: ajustar las horas de una actividad para que el docente pase su tope. El ajuste no se guarda con la violación dura. Con una blanda, se guarda solo con la justificación. El panel refleja el ajuste.

**Acceptance Scenarios**:

1. **Dado** un ajuste que deja al docente con una violación dura de una regla de carga (por ejemplo, más horas que su dedicación), **cuando** lo guardo, **entonces** no se guarda, y se me dice la regla y los totales del docente, como a una carrera (RF-28).
2. **Dado** un ajuste que deja al docente con una violación blanda, **cuando** lo guardo, **entonces** se me pide la justificación, y con ella se guarda.
3. **Dado** un ajuste guardado, **cuando** veo los totales del docente, **entonces** suman sus horas en todas las carreras y unidades, con el ajuste.
4. **Dado** un ajuste guardado, **cuando** veo el panel de inconsistencias, **entonces** está recalculado con la versión nueva.

---

### User Story 3 - No aprobar con inconsistencias abiertas (Priority: P1)

Como Vicerrector académico, no puedo aprobar el contenido si un ajuste dejó una inconsistencia abierta, para no congelar ni mandar a firmar un distributivo que no cumple.

**Why this priority**: es el segundo escenario del issue; sin esta condición, un ajuste podría llegar a la firma con una inconsistencia que el envío a revisión ya no dejaba pasar.

**Independent Test**: quitar la propuesta de un paralelo (queda sin docente, una inconsistencia dura del panel) e intentar aprobar. No se aprueba y se dice cuántas inconsistencias hay. Asignar de nuevo y aprobar.

**Acceptance Scenarios**:

1. **Dado** un ajuste que deja una inconsistencia dura abierta en el panel (por ejemplo, un paralelo sin docente), **cuando** intento aprobar el contenido, **entonces** no se aprueba, y se me dice cuántas duras y cuántas blandas sin justificar hay, con un enlace al panel.
2. **Dada** una inconsistencia blanda sin justificar, **cuando** intento aprobar, **entonces** tampoco se aprueba (MD-07).
3. **Dado** que corregí las inconsistencias con otro ajuste, **cuando** apruebo, **entonces** se congela la versión vigente, la de los ajustes, y el flujo sigue como hasta ahora (D-100).
4. **Dado** el distributivo en EN_REVISION_VRA sin ajustes, **cuando** apruebo, **entonces** se aprueba como hasta ahora.

---

### User Story 4 - Solo el rol de la etapa (Priority: P1)

Como institución, solo quien tiene el rol de EN_REVISION_VRA ajusta el consolidado, y solo en esa etapa, para que nadie cambie el distributivo en revisión sin dejar constancia.

**Why this priority**: es el tercer escenario del issue; D-99 protege el consolidado en revisión y esta historia solo lo abre al rol de la etapa.

**Independent Test**: con el distributivo en EN_REVISION_VRA, intentar un ajuste con cada uno de los otros roles: todos reciben el mismo rechazo. Intentar ajustar fuera de EN_REVISION_VRA: rechazo.

**Acceptance Scenarios**:

1. **Dado** el distributivo en EN_REVISION_VRA, **cuando** otro rol (el Coordinador de carrera, el Responsable de consolidación, el Gestor de la unidad u otro) intenta ajustarlo, **entonces** se rechaza, y nada cambia.
2. **Dado** el distributivo en EN_REVISION_VRA, **cuando** un Coordinador intenta editar su parcial como siempre, **entonces** sigue rechazado, como hasta ahora (D-99).
3. **Dado** el distributivo en otra etapa (por ejemplo, EN_CONSOLIDACION o CONGELADO_EN_FIRMA), **cuando** el Vicerrector intenta un ajuste, **entonces** se rechaza y se le dice que solo se ajusta en EN_REVISION_VRA.
4. **Dada** una configuración del flujo con EN_REVISION_VRA desactivada, **cuando** el distributivo pasa de la consolidación a la firma, **entonces** no hay revisión ni ajustes.

---

### Edge Cases

- **Dos ajustes al mismo tiempo sobre la misma versión:** se guardan uno después del otro (D-83). El segundo espera al primero y se valida sobre lo que dejó; si entonces viola una regla, se rechaza.
- **Un ajuste en un periodo cerrado:** se rechaza, como cualquier cambio del periodo.
- **El rechazo en firma (D-106):** deja el distributivo en EN_REVISION_VRA con una versión nueva por el rechazo. Es otra revisión: el primer ajuste abre otra versión, con el motivo «ajuste del Vicerrector», sobre la del rechazo.
- **El informe sustentado y el consolidado:** la versión nueva los conserva. Un ajuste no deja el consolidado «desactualizado» para la aprobación: el Vicerrector no consolida, y sus cambios quedan en la versión con su motivo.
- **Un docente inactivo o un proyecto que dejó de ser asignable:** el ajuste no puede asignarlos, con las mismas reglas que una carrera.
- **Una actividad de la planificación de la unidad (D-125):** se ajusta igual que una de una carrera; queda con su dueño, la unidad.
- **Un ajuste que devuelve una asignación a como estaba:** es un ajuste más; queda con su motivo.
- **Las versiones anteriores:** se conservan; la vigente es la de los ajustes de la revisión. Compararlas es de RF-42, fuera de alcance.
- **Las notificaciones:** el Coordinador de la carrera afectada no recibe un aviso; lo ve en el consolidado y en la bitácora.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Con el distributivo en EN_REVISION_VRA, el rol de esa etapa en la configuración del flujo (VICERRECTOR) MUST poder proponer, cambiar o quitar el docente de una asignatura y paralelo, y agregar, cambiar o quitar una actividad no lectiva de un docente, de cualquier carrera o unidad. Lo hace desde «Oferta y propuesta de docentes» y «Actividades», las pantallas de las carreras, que en esa etapa le muestran todas las carreras y unidades y le piden el motivo.
- **FR-002**: Cada ajuste MUST llevar un motivo de 10 a 500 caracteres, sin contar los espacios del principio y del final.
- **FR-003**: El primer ajuste de una revisión MUST crear una versión nueva del distributivo, con el motivo «ajuste del Vicerrector», que copia el contenido de la vigente: asignaciones, actividades, justificaciones, el consolidado y su informe sustentado. La anterior MUST conservarse sin cambios. Los ajustes siguientes de la misma revisión MUST quedar en esa versión. Una revisión nueva (el distributivo salió de EN_REVISION_VRA y volvió) MUST abrir otra versión con su primer ajuste.
- **FR-004**: Cada ajuste MUST pasar por las mismas validaciones que el trabajo de las carreras (RF-28), con el total del docente en todas las carreras y unidades (D-01): una violación dura MUST impedir guardarlo; una blanda MUST exigir la justificación.
- **FR-005**: Después de un ajuste, los totales del docente y el panel de inconsistencias MUST mostrar la versión nueva.
- **FR-006**: Cada ajuste MUST dejar una entrada en la bitácora con el periodo, la versión, la carrera o la unidad, el docente, lo anterior, lo nuevo, el motivo, quién y cuándo.
- **FR-007**: Un ajuste que no cambia nada MUST no crear versión ni dejar entrada (D-94).
- **FR-008**: El consolidado MUST mostrar el número de la versión vigente y la lista de los ajustes de la revisión, cada uno con el docente, la carrera o la unidad, qué cambió, quién, cuándo y el motivo. Al Vicerrector, en EN_REVISION_VRA, MUST ofrecerle ir a ajustar una carrera o una unidad.
- **FR-009**: Cualquier otro rol MUST recibir el mismo rechazo de acceso al intentar un ajuste, sin que cambie nada. Las ediciones de las carreras y del Responsable de consolidación MUST seguir rechazadas en EN_REVISION_VRA (D-99).
- **FR-010**: Fuera de EN_REVISION_VRA, un ajuste MUST rechazarse con un código del catálogo que diga que solo se ajusta en la revisión.
- **FR-011**: Aprobar el contenido MUST exigir 0 inconsistencias duras y 0 blandas sin justificar en la versión vigente (MD-07), y si no, MUST rechazarse con cuántas hay de cada una, sin congelar nada.
- **FR-012**: Aprobar el contenido MUST congelar la versión vigente, la de los ajustes de la revisión, como hasta ahora (D-100).
- **FR-013**: Un ajuste en un periodo cerrado MUST rechazarse.
- **FR-014**: Dos ajustes simultáneos MUST guardarse uno después del otro sobre la versión bloqueada (D-83); ninguno MUST perder el otro.
- **FR-015**: La pantalla del ajuste MUST cumplir WCAG 2.1 AA: se usa con el teclado, los errores y la validación se anuncian a los lectores de pantalla, y el motivo tiene su etiqueta y su ayuda.
- **FR-016**: Con el distributivo en EN_REVISION_VRA, el rol de esa etapa MUST poder justificar una inconsistencia blanda abierta del panel como un ajuste más, con el texto de la justificación como motivo (10 a 500 caracteres). El Responsable de consolidación MUST seguir sin poder justificar en esa etapa (D-99).

### Key Entities

- **Ajuste del Vicerrector**: un cambio en una asignación o una actividad de un docente, o la justificación de una blanda del panel, hecho en EN_REVISION_VRA por el rol de la etapa. Sabe quién, cuándo, el motivo, la versión en la que quedó, la carrera o la unidad, el docente, lo anterior y lo nuevo.
- **Versión del distributivo**: el agregado de todas las asignaciones (MD-01). El primer ajuste de una revisión crea una versión nueva con el motivo «ajuste del Vicerrector», que recibe los demás ajustes de esa revisión; la anterior se conserva.
- **Inconsistencia**: lo que muestra el panel (F10-H01), dura o blanda; una blanda justificada deja de estar abierta (MD-07).
- **Proceso de aprobación**: la etapa del distributivo (MD-04). Decide quién ajusta y si se puede aprobar.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El Vicerrector cambia el docente de un paralelo desde el consolidado en menos de 2 minutos, con el motivo, sin devolver el distributivo.
- **SC-002**: El 100 % de los ajustes queda con quién, cuándo, el motivo y la versión, en el consolidado y en la bitácora.
- **SC-003**: El 100 % de los ajustes con una violación dura se rechaza, y ninguno con una blanda se guarda sin su justificación.
- **SC-004**: Ningún distributivo se aprueba con una inconsistencia dura o una blanda sin justificar.
- **SC-005**: Ningún rol distinto del de la etapa, y ninguna etapa distinta de EN_REVISION_VRA, deja guardar un ajuste.
- **SC-006**: La validación y los totales del docente se muestran en menos de 2 segundos después de guardar un ajuste, con los datos de prueba.
- **SC-007**: La pantalla del ajuste no tiene fallas de accesibilidad WCAG 2.1 AA en la revisión automática.

## Assumptions

- **El permiso:** el Vicerrector ya tiene «Distributivo: escritura» con alcance todo (D-16). Ajustar exige ese permiso y, además, ser el rol de EN_REVISION_VRA en la configuración del flujo. No hace falta un permiso nuevo. El rol que la configuración asigne a EN_REVISION_VRA debe tener «Distributivo: escritura»; con la matriz D-16, solo VICERRECTOR lo tiene.
- **Qué se ajusta:** las propuestas (el docente de una asignatura y paralelo) y las actividades no lectivas, de las carreras y de las unidades (D-125). No se ajustan la oferta, la normativa ni los datos de los docentes.
- **Las violaciones duras de una regla de carga** se rechazan al guardar, como en las carreras. **Las inconsistencias del panel** que no son de una sola asignación (por ejemplo, un paralelo sin docente) se pueden dejar con un ajuste y bloquean la aprobación. Es la lectura del segundo escenario del issue.
- **La justificación de una blanda** la escribe el Vicerrector al guardar el ajuste, como la escribiría el Coordinador.
- **El motivo** tiene la misma regla que una observación de devolución (10 a 500 caracteres útiles).
- **Los parciales** siguen enviados: un ajuste no los devuelve ni cambia su estado. El PDF del parcial (F09-H01) conserva lo que envió la carrera.
- **Aprobar sin inconsistencias** es una condición nueva de aprobar, la misma de MD-07 para enviar a revisión. El consolidado desactualizado y el informe no se vuelven a exigir: ya se cumplieron al enviar a revisión.
- **Sin notificaciones** nuevas: el Coordinador ve los ajustes en el consolidado y en la bitácora.
- **Datos ficticios** (principio IX).
- **Fuera de alcance:**
  - devolver el consolidado desde la revisión (F11-H02, #265);
  - comparar versiones o ver su historial completo (RF-42);
  - ajustes en otras etapas (EN_OCS, la reforma);
  - la opción 2 de propuestas (C-05, D-19);
  - listar los ajustes en el documento firmable del consolidado (aclaración del 2026-12-05).
