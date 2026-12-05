# Feature Specification: Devolver el consolidado desde la revisión con observación

**Feature Branch**: `068-devolver-revision`

**Created**: 2026-12-05

**Status**: Draft

**Input**: User description: "F11-H02."

**Origen**: issue #265 · historia (`tipo:historia`, RF-36, RF-34, prioridad must) · feature F11 (Revisar, ajustar o devolver con observación, #257) · milestone «Ola 4 · Publicado» · Ola del secuenciador: Incremento 1 · servicio 06-validacion-ocs · tamaño S · persona: Vicerrector académico (Omar Guillén). Depende de F12-H02 (#57, el avance por etapas) y F16-H01 (#67, las notificaciones internas). Las dos están terminadas. La otra historia de F11, F11-H01 (#264, ajustar el consolidado en la revisión), está terminada.

**Historia (tal como está en el issue)**: Como Vicerrector académico, quiero devolver el consolidado a consolidación con una observación obligatoria, para que se corrija lo que no puedo ajustar yo.

**Requerimientos que cubre**:
- **RF-34:** el flujo configurable, «con devolución a cualquier etapa anterior y observaciones». Su criterio en la ERS: «Solo el rol de la etapa actual puede avanzar o devolver el distributivo, y cada transición queda auditada.»
- **RF-36:** «registrar observaciones por etapa, por docente o por asignatura, visibles para quien debe corregir». Su criterio: «Una devolución sin observación no se permite.»
- **Glosario:** «Devolución: regreso a una etapa anterior con una observación obligatoria. Si había firmas, crea una versión nueva y anula las firmas.» `ProcesoAprobacion`: «Solo el rol de la etapa avanza o devuelve. Devolver exige observación y solo va a una etapa anterior activa.»

**Decisiones que aplica**:
- **D-98:** la devolución desde EN_CONSOLIDACION: el rol de la etapa, solo si la etapa admite devolución en la copia de la configuración del distributivo, una transición `DEVOLUCION` con su observación, sin versión nueva y sin dejar el consolidado desactualizado. Dejó la devolución desde EN_REVISION_VRA para su historia, que es esta.
- **D-99 y D-127:** en EN_CONSOLIDACION el Responsable de consolidación consolida, justifica y adjunta el informe; en EN_REVISION_VRA solo el Vicerrector cambia el consolidado, con ajustes. La etapa se pregunta en el momento, así que volver a EN_CONSOLIDACION reabre lo que esa etapa permite.
- **D-97 y MD-07:** enviar a revisión exige el consolidado al día, su informe y cero inconsistencias abiertas.
- **D-108:** cada transición notifica al rol que debe actuar, con un mensaje que arma Aprobación.
- **D-83:** las operaciones sobre el proceso se hacen con su fila bloqueada.
- **D-16:** quién lee el estado del flujo.

**Principios de la constitución**: II, III, IV, V, VII, VIII, IX, XIII y XIV.

**Punto de partida.** Hoy, en EN_REVISION_VRA, el Vicerrector puede aprobar el contenido o ajustarlo (F11-H01). Si encuentra algo que no puede ajustar él, como un informe sustentado que no corresponde, una justificación que el Responsable debe rehacer o un problema que exige devolver parciales a las carreras, no tiene cómo pedir la corrección: la plantilla del flujo dice que EN_REVISION_VRA admite devolución, pero no hay operación para hacerlo.

Esta historia agrega:
- **La devolución:** el Vicerrector devuelve el distributivo de EN_REVISION_VRA a EN_CONSOLIDACION con una observación obligatoria.
- **La observación a la vista:** el Responsable de consolidación la ve en el estado del flujo y en «Consolidado del periodo», y recibe una notificación con ella.
- **Las reglas de siempre:** solo el rol de la etapa, solo si la etapa admite devolución en la configuración del distributivo, y la transición queda auditada.

## Clarifications

### Session 2026-12-05

- Q: Si la configuración del flujo de un periodo tiene la consolidación desactivada, ¿qué hace la devolución desde la revisión? → A: Solo se devuelve a EN_CONSOLIDACION. Si está desactivada en la configuración del distributivo, la acción no se ofrece y la devolución se rechaza con un 409 (`VALIDACIONOCS_REVISION_SIN_DEVOLUCION`).
- Q: ¿La devolución desde la revisión lleva una sola observación sobre el consolidado o una por carrera? → A: Una sola, sobre el consolidado. El texto puede nombrar la carrera, el docente o la asignatura; si hay que corregir una carrera, el Responsable la devuelve desde EN_CONSOLIDACION con la devolución de D-98.
- Q: ¿Hasta cuándo se muestra la observación del Vicerrector en «Consolidado del periodo»? → A: Mientras el distributivo siga en EN_CONSOLIDACION por esa devolución, junto al estado del flujo. Cuando vuelve a la revisión, deja de mostrarse ahí y queda en el historial de transiciones.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Devolver el consolidado con una observación (Priority: P1)

Como Vicerrector académico, con el distributivo en EN_REVISION_VRA, lo devuelvo a consolidación con una observación, para que el Responsable de consolidación corrija lo que yo no puedo ajustar.

**Why this priority**: es el primer escenario del issue y el núcleo de la historia.

**Independent Test**: con el distributivo en EN_REVISION_VRA, desde «Consolidado del periodo», devolverlo con una observación. El distributivo queda en EN_CONSOLIDACION en la misma respuesta, y la devolución queda en el historial y en la bitácora con quién, cuándo y la observación.

**Acceptance Scenarios**:

1. **Dado** el distributivo en EN_REVISION_VRA, **cuando** lo devuelvo con una observación de al menos 10 caracteres, **entonces** vuelve a EN_CONSOLIDACION, con una sola transición de devolución que lleva quién, cuándo, la versión, el hash y la observación.
2. **Dado** el distributivo en EN_REVISION_VRA con ajustes míos en la versión vigente, **cuando** lo devuelvo, **entonces** la versión y sus ajustes se conservan tal como estaban y siguen visibles en el consolidado.
3. **Dado** el distributivo devuelto a EN_CONSOLIDACION, **cuando** intento ajustarlo o aprobarlo, **entonces** el sistema lo rechaza, porque ya no está en la revisión.

---

### User Story 2 - Quien consolida ve la observación y recibe una notificación (Priority: P1)

Como Responsable de consolidación, cuando el Vicerrector devuelve el consolidado, quiero ver su observación y recibir un aviso, para saber qué corregir sin preguntar.

**Why this priority**: es el segundo «Entonces» del primer escenario del issue; sin él, la devolución no le sirve a quien debe corregir.

**Independent Test**: después de una devolución, con `consolidacion.demo`, la campana muestra una notificación con la observación, y «Consolidado del periodo» la muestra junto al estado del flujo, con quién la escribió y cuándo.

**Acceptance Scenarios**:

1. **Dado** que el Vicerrector devolvió el consolidado, **cuando** el Responsable de consolidación abre su bandeja, **entonces** tiene una notificación que dice que el consolidado volvió a consolidación y trae la observación, con un enlace a «Consolidado del periodo».
2. **Dado** el distributivo devuelto, **cuando** el Responsable abre «Consolidado del periodo», **entonces** ve la observación del Vicerrector, quién la escribió y cuándo, sin abrir la bitácora.
3. **Dado** el distributivo devuelto, **cuando** el Responsable corrige y lo envía otra vez a revisión, **entonces** el envío sigue las reglas de siempre (consolidado al día, informe y cero inconsistencias abiertas), y la observación deja de mostrarse en «Consolidado del periodo» y queda en el historial.

---

### User Story 3 - Sin observación, no hay devolución (Priority: P1)

Como Vicerrector, si intento devolver sin escribir la observación, el sistema me lo impide, para que quien corrige siempre sepa por qué.

**Why this priority**: es el segundo escenario del issue y el criterio de RF-36.

**Independent Test**: intentar devolver con la observación vacía, solo con espacios o con menos de 10 caracteres. Se rechaza con un error de validación del campo, y el distributivo sigue en EN_REVISION_VRA sin transición nueva.

**Acceptance Scenarios**:

1. **Dado** el distributivo en EN_REVISION_VRA, **cuando** intento devolverlo sin observación, **entonces** el sistema lo rechaza y el distributivo sigue en EN_REVISION_VRA.
2. **Dado** el distributivo en EN_REVISION_VRA, **cuando** escribo una observación de 9 caracteres o solo de espacios, **entonces** el sistema lo rechaza con el mismo error, sin transición ni entrada en la bitácora.

---

### User Story 4 - Solo el rol de la etapa, y solo si la etapa admite devolución (Priority: P1)

Como institución, quiero que solo el rol de EN_REVISION_VRA pueda devolver desde la revisión, y solo si la configuración del flujo del distributivo lo admite, para que la devolución siga las reglas configuradas.

**Why this priority**: es el tercer escenario del issue y la regla de RF-34.

**Independent Test**: con la configuración del distributivo en la que EN_REVISION_VRA no admite devolución, intentar devolver: se rechaza con un error del catálogo y la pantalla no ofrece la acción. Con otro rol, intentar devolver: 403.

**Acceptance Scenarios**:

1. **Dado** una configuración del flujo en la que EN_REVISION_VRA no admite devolución, **cuando** el Vicerrector intenta devolver, **entonces** el sistema lo rechaza y el distributivo sigue en EN_REVISION_VRA.
2. **Dado** el distributivo en EN_REVISION_VRA, **cuando** un usuario sin el rol de esa etapa intenta devolver, **entonces** recibe el 403 común, sin saber qué rol falta.
3. **Dado** el distributivo en otra etapa, **cuando** el Vicerrector intenta devolver desde la revisión, **entonces** el sistema lo rechaza con un 409 del catálogo.
4. **Dado** el distributivo en EN_REVISION_VRA, **cuando** el Vicerrector consulta el estado del flujo, **entonces** ve la acción de devolver solo si la etapa admite devolución; los demás usuarios no la ven.
5. **Dado** una configuración del flujo con EN_CONSOLIDACION desactivada, **cuando** el Vicerrector consulta el estado del flujo en EN_REVISION_VRA o intenta devolver, **entonces** no ve la acción y la devolución se rechaza con el mismo 409.

---

### Edge Cases

- **Dos devoluciones al mismo tiempo, o una devolución y una aprobación:** se atienden una después de otra con el proceso bloqueado (D-83). La segunda encuentra el distributivo fuera de EN_REVISION_VRA y se rechaza; el distributivo sale de la revisión una sola vez.
- **Un ajuste del Vicerrector en curso cuando se devuelve:** el ajuste pregunta la etapa en el momento (D-99, D-127). Si la devolución ganó, el ajuste se rechaza por estar fuera de la revisión; si el ajuste ganó, queda en la versión y la devolución lo conserva.
- **Volver a la revisión después de una devolución:** es otra revisión. El primer ajuste de esa revisión abre otra versión, como dice D-127 para el rechazo en firma.
- **La devolución después de un rechazo en firma (D-106):** el distributivo está en EN_REVISION_VRA con la versión del rechazo. Con la versión nueva de D-106, devolverlo a consolidación se permite como cualquier otra devolución (si faltara la versión nueva, se rechaza con `VALIDACIONOCS_REQUIERE_VERSION_NUEVA`); la observación del rechazo queda en el historial, y la condición de aprobar con una versión nueva sigue la regla de D-106 cuando vuelva a la revisión.
- **EN_CONSOLIDACION desactivada en la configuración del distributivo:** la etapa anterior activa a la revisión no es la consolidación. La devolución desde la revisión no se ofrece y se rechaza con el 409 `VALIDACIONOCS_REVISION_SIN_DEVOLUCION` (FR-009).
- **Un periodo cerrado:** se rechaza, como cualquier cambio del periodo.
- **El plazo de la etapa:** el plazo de EN_CONSOLIDACION corre otra vez desde la llegada de la devolución, como en cualquier llegada a una etapa (D-114).
- **Varios usuarios con el rol de EN_CONSOLIDACION:** todos reciben la notificación, como en cualquier transición (D-108).

## Requirements *(mandatory)*

### Functional Requirements

**Devolver**

- **FR-001**: El rol de EN_REVISION_VRA en la configuración del distributivo (VICERRECTOR) DEBE poder devolver el distributivo de EN_REVISION_VRA a EN_CONSOLIDACION, con una observación.
- **FR-002**: Al devolver, el distributivo DEBE quedar en EN_CONSOLIDACION en la misma respuesta, con una sola transición de devolución. Los parciales de las carreras siguen enviados.
- **FR-003**: La devolución NO DEBE crear una versión nueva ni cambiar el contenido de la vigente: no hay firmas que anular (RF-59 aplica después de firmar). Los ajustes del Vicerrector de esa versión se conservan.
- **FR-004**: La devolución NO DEBE dejar el consolidado desactualizado. Lo que el Responsable cambie después (consolidar otra vez, justificar, reemplazar el informe o devolver parciales a las carreras) sigue las reglas de EN_CONSOLIDACION.
- **FR-005**: Con el distributivo devuelto, ajustar y aprobar el contenido DEBEN rechazarse como fuera de la revisión, y lo que EN_CONSOLIDACION permite DEBE volver a estar permitido.

**Observación**

- **FR-006**: La devolución DEBE llevar una observación de 10 a 500 caracteres, sin contar los espacios del principio y del final. Sin ella, se rechaza con un error de validación del campo (RF-36).
- **FR-007**: La observación es una sola, sobre el consolidado. El Vicerrector nombra en el texto la carrera, el docente o la asignatura que corresponda.

**Quién y cuándo**

- **FR-008**: Solo un usuario con el rol de EN_REVISION_VRA en la configuración del distributivo DEBE poder devolver desde la revisión. Cualquier otro recibe `SEGURIDAD_ACCESO_NO_AUTORIZADO` (403), sin saber qué rol falta.
- **FR-009**: La devolución DEBE rechazarse con un 409 del catálogo: `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION` si el distributivo no está en EN_REVISION_VRA; `VALIDACIONOCS_REVISION_SIN_DEVOLUCION` si EN_REVISION_VRA no admite devolución en la configuración del distributivo o EN_CONSOLIDACION está desactivada en ella; `VALIDACIONOCS_REQUIERE_VERSION_NUEVA` si hay un rechazo en firma pendiente sin su versión nueva (con D-106 no se alcanza en el flujo normal).
- **FR-010**: Un intento rechazado (por rol, por etapa, por configuración, por validación o por periodo cerrado) NO DEBE dejar transición, entrada en la bitácora ni notificación.

**Quien consolida ve la observación**

- **FR-011**: La devolución DEBE notificar a los usuarios con el rol de EN_CONSOLIDACION, con un mensaje que dice que el consolidado volvió a consolidación, la observación y un enlace a «Consolidado del periodo» (D-108).
- **FR-012**: El estado del flujo DEBE mostrar, desde una devolución desde la revisión hasta que el distributivo vuelve a EN_REVISION_VRA (también si mientras tanto el Responsable devuelve parciales a las carreras), la observación, quién devolvió y cuándo, a quien puede leer el flujo. «Consolidado del periodo» DEBE mostrarla junto al estado. Cuando el distributivo vuelve a la revisión, deja de mostrarse ahí y queda en el historial de transiciones (FR-016).
- **FR-013**: Quien consulta el estado del flujo en EN_REVISION_VRA DEBE ver la acción de devolver solo si tiene el rol de la etapa, la etapa admite devolución y EN_CONSOLIDACION está activa en la configuración del distributivo.
- **FR-014**: La pantalla «Consolidado del periodo» DEBE permitir al Vicerrector escribir la observación y confirmar la devolución, con la ayuda de la longitud y el error junto al campo.

**Auditoría**

- **FR-015**: La devolución DEBE quedar en la bitácora como una transición, con quién, cuándo, desde qué estado, hacia cuál, la versión, el hash y la observación (RF-44, D-95).
- **FR-016**: La devolución DEBE quedar en el historial de transiciones del distributivo, y seguir ahí después de que vuelva a la revisión.
- **FR-017**: Cada error nuevo DEBE estar en el catálogo, con sus 8 columnas (principio XIII).

### Key Entities

- **Proceso de aprobación** (`ProcesoAprobacion`, de F12-H02): su etapa y el historial de transiciones. Esta historia le agrega la devolución desde EN_REVISION_VRA.
- **Transición** (`Transicion`): desde qué estado, hacia cuál, quién, cuándo, la versión, el hash y, en una devolución, la observación.
- **Observación** (`Observacion`): el texto que explica qué corregir. En la devolución desde la revisión es una, sobre el consolidado, con quién y cuándo.
- **Etapa** (`Etapa`, de F12-H01): con su rol y si admite devolución.
- **Notificación** (de F16-H01): el aviso al rol de EN_CONSOLIDACION, con la observación y el enlace.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El Vicerrector devuelve el consolidado con su observación en menos de 1 minuto desde que abre «Consolidado del periodo».
- **SC-002**: El 100 % de los intentos de devolver sin una observación válida (vacía, solo de espacios o de menos de 10 caracteres) se rechazan, sin transición ni entrada en la bitácora.
- **SC-003**: Tras una devolución, el distributivo está en EN_CONSOLIDACION en la misma respuesta, con exactamente una transición y una entrada en la bitácora que llevan la observación.
- **SC-004**: El 100 % de los intentos de devolver desde la revisión con un rol que no es el de EN_REVISION_VRA reciben 403: los demás roles de la matriz D-16.
- **SC-005**: Con dos devoluciones simultáneas, o una devolución y una aprobación, el distributivo sale de EN_REVISION_VRA exactamente una vez.
- **SC-006**: Después de una devolución, cada usuario con el rol de EN_CONSOLIDACION tiene exactamente una notificación de ella en su bandeja, con la observación, y la ve en la campana en menos de 1 minuto sin recargar (SC-004 de F16-H01).
- **SC-007**: El Responsable de consolidación ve la observación en «Consolidado del periodo» sin abrir la bitácora.
- **SC-008**: El diálogo de devolución y la observación en «Consolidado del periodo» no tienen fallas de accesibilidad WCAG 2.1 AA en la revisión automática.

## Assumptions

- **A dónde vuelve:** solo a EN_CONSOLIDACION, como dice el issue (Clarifications). Es la etapa anterior activa a la revisión con la plantilla del flujo. Devolver a BORRADOR_UNIDADES o a BORRADOR_CARRERA desde la revisión exige elegir unidades o carreras y queda fuera de esta historia.
- **Una sola observación:** la devolución desde la revisión va al Responsable de consolidación, así que lleva una observación sobre el consolidado, no una por carrera como en D-98 (Clarifications). Las observaciones estructuradas por docente o por asignatura (RF-36) quedan fuera; el texto puede nombrarlos.
- **La longitud de la observación:** de 10 a 500 caracteres, como la de D-98 y el motivo de D-127.
- **Sin versión nueva:** en EN_REVISION_VRA no hay firmas; la versión vigente no cambia. La siguiente revisión abre su propia versión con su primer ajuste (D-127).
- **Los parciales:** siguen enviados. Si hace falta corregir una carrera, el Responsable la devuelve desde EN_CONSOLIDACION, con la devolución de D-98.
- **La notificación:** usa el mecanismo de D-108 y llega a quienes tienen el rol de EN_CONSOLIDACION en la configuración del distributivo. No se notifica a los coordinadores.
- **Los datos de la demo:** 2026-I está en EN_CONSOLIDACION; para ver la devolución hay que llevarlo a EN_REVISION_VRA, como en F11-H01.

## Out of Scope

- Devolver desde la revisión a una etapa distinta de EN_CONSOLIDACION.
- Observaciones estructuradas por docente o por asignatura.
- Devolver desde CONGELADO_EN_FIRMA o desde EN_OCS, con versión nueva y anulación de firmas (F12-H04, F14-H04).
- Notificar a los coordinadores de las carreras.
- Cambiar la configuración del flujo (F12-H01).
