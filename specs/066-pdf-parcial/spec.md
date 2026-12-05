# Feature Specification: Generar el PDF del parcial al enviarlo

**Feature Branch**: `066-pdf-parcial`

**Created**: 2026-12-04

**Status**: Draft

**Input**: User description: "F09-H01."

**Origen**: issue #263 · historia (`tipo:historia`, RF-34, RF-36, prioridad must) · feature F09 (Aprobar y enviar el parcial de la carrera con su PDF, #256) · milestone «Ola 4 · Publicado» · Ola del secuenciador: Incremento 1 · servicio 05-generacion · tamaño S · persona: Coordinadora de carrera. Depende de F12-H02 (#57, el envío del parcial y el avance por etapas) y F13-H02 (#61, el PDF/A del consolidado). Las dos están terminadas. Es la única historia de F09.

**Nombre del rol**: el texto usa el del glosario, «Coordinador de carrera» (la persona del issue es «Coordinadora de carrera»). `COORDINADOR_CARRERA` es su identificador en la matriz D-16.

**Historia (tal como está en el issue)**: Como Coordinadora de carrera, quiero que al enviar el parcial de mi carrera se genere su PDF con lo que envié, para tener una constancia de lo que entregué y revisarlo fuera del sistema.

**Requerimientos que cubre**:
- **RF-34:** el flujo de estados del distributivo; el primer paso es el borrador de cada carrera, que su coordinador envía.
- **RF-36:** las observaciones por etapa; un parcial devuelto vuelve con su observación y se reenvía.
- **D-19 y ADR-007:** el recorte para una persona; el parcial se aprueba en el sistema y su PDF no se firma. Solo el consolidado lleva las firmas F1, F2 y F3.
- **ERS, tabla de documentos por etapa:** «1. Propuesta de carrera · Distributivo parcial de la carrera (PDF) · Coordinador de carrera · Aprobación en el sistema (D-19)».
- **Diseño de firmas, §2:** en `BORRADOR_CARRERA`, «Enviar a consolidación» «genera el PDF parcial de su carrera», con su hash y sin firma en el prototipo.
- **Glosario:** «Parcial de carrera: la parte del distributivo que arma una carrera y que su coordinador envía». «Versión del distributivo». «Hash».

**Decisiones que aplica**:
- **D-95:** el envío del parcial deja una sola entrada en la bitácora, la transición que registra Aprobación, con la versión y el hash del parcial.
- **D-98:** la devolución de un parcial y su reenvío.
- **D-88:** los archivos del negocio van en un volumen, fuera de la base, detrás de un puerto. El diseño de firmas (§3) agrega que se nombran por su hash y nunca se sobrescriben.
- **D-100 y F13-H02:** el PDF/A del consolidado, que se genera solo al congelar, con su pie, su hash original y su reintento si falla. Esta historia sigue el mismo patrón para el parcial.
- **D-16:** el Coordinador lee la oferta y el distributivo de lo propio; el Responsable de consolidación, el Vicerrector, el Rector, los miembros del OCS, la Secretaría General y el Administrador leen el distributivo de todas las carreras.
- **D-94:** generar lo que ya existe no deja entrada.

**Principios de la constitución**: I, II, III, IV, V, VII, VIII, IX, XIII y XIV.

**Punto de partida.**
- El Coordinador envía el parcial de su carrera desde la tarjeta del flujo en «Oferta y propuesta de docentes» (F12-H02). Al enviarlo, el parcial queda sin cambios y la transición guarda la versión del distributivo y el hash del contenido del parcial: sus propuestas, con su justificación, y sus actividades.
- Un parcial devuelto vuelve a editarse con su observación, y su carrera lo reenvía (F12-H05).
- Al congelar, el consolidado ya tiene su PDF/A con su pie y su hash, guardado en el almacén de archivos, con reintento si falla (F13-H02).
- Hoy el parcial enviado no tiene un documento: la Coordinadora no tiene una constancia de lo que entregó.

Esta historia agrega:
- **El PDF del parcial:** se genera solo, cada vez que la carrera envía su parcial, con lo que envió y el pie con la versión y el hash.
- **La descarga:** desde «Oferta y propuesta de docentes», el PDF del último envío y los de los envíos anteriores.
- **El reintento:** si el PDF no se pudo generar, el envío queda y la Coordinadora puede pedirlo otra vez.

## Clarifications

### Session 2026-12-04

- Q: Cuando la Coordinadora reenvía un parcial devuelto sin cambiarle nada, ¿se genera otro PDF para ese reenvío o se reutiliza el del envío anterior, que tiene el mismo hash? → A: Un PDF por envío, aunque el contenido sea el mismo; cada uno con la fecha de su envío.
- Q: ¿Quién descarga el PDF del parcial de una carrera, además de su Coordinador? → A: Quienes leen el distributivo de todas las carreras (D-16); el Coordinador de otra carrera y el Docente, no.
- Q: ¿Entra en esta historia el anexo del consolidado con la lista de parciales y la huella de cada PDF? → A: No; queda fuera de alcance.
- Q: ¿Se generan los PDF de los envíos hechos antes de esta historia? → A: No; esos envíos quedan sin PDF y sin «Generar el PDF», y el próximo envío de la carrera tiene el suyo.
- Q: ¿Dónde descargan el PDF quienes leen el distributivo de todas las carreras? → A: En «Consolidado del periodo», en la tarjeta del flujo: cada carrera enviada ofrece el PDF de su último envío.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - El PDF se genera al enviar (Priority: P1)

Como Coordinadora de carrera, quiero que al enviar el parcial de mi carrera se genere su PDF sin hacer nada más, para tener la constancia de lo que entregué.

**Why this priority**: es el primer escenario del issue y el núcleo de la historia; sin el PDF no hay nada que descargar.

**Independent Test**: enviar el parcial de una carrera. Sin hacer nada más, ese envío tiene su PDF, y el PDF muestra los docentes del parcial con sus asignaturas, sus paralelos, sus actividades y sus horas por componente.

**Acceptance Scenarios**:

1. **Dado** el parcial de mi carrera listo para enviar, **cuando** lo envío, **entonces** se genera un PDF con los docentes, sus asignaturas, sus paralelos, sus actividades y sus horas por componente. *(issue)*
2. **Dado** el PDF generado, **cuando** lo leo, **entonces** el encabezado dice el periodo, la carrera, la versión del distributivo, quién envió el parcial y cuándo.
3. **Dado** el PDF generado, **cuando** lo leo, **entonces** tiene primero el resumen de la carrera (cuántos docentes y paralelos, y las horas por componente) y después el detalle por docente.
4. **Dado** un docente del parcial, **cuando** leo su detalle, **entonces** veo sus asignaturas con su paralelo y sus horas; sus actividades con su proyecto, si lo tienen, y sus horas; la justificación de las propuestas que la tienen; y sus horas por componente en este parcial.
5. **Dado** un parcial que ya tiene el PDF de un envío, **cuando** algo vuelve a pedir el PDF de ese mismo envío, **entonces** no se crea otro: queda el mismo, con el mismo archivo.

---

### User Story 2 - El pie con la versión y el hash (Priority: P1)

Como Coordinadora de carrera, quiero que el pie del PDF lleve la versión del distributivo y el hash del parcial, para que cualquiera pueda comprobar que el PDF corresponde a lo que envié.

**Why this priority**: es la segunda parte del primer escenario del issue; es lo que hace del PDF una constancia y no un simple listado.

**Independent Test**: enviar un parcial y abrir su PDF. Cada página lleva en el pie la versión del distributivo y el hash del parcial, el mismo que guardó la transición del envío.

**Acceptance Scenarios**:

1. **Dado** el PDF generado, **cuando** miro el pie, **entonces** cada página lleva la versión del distributivo y el hash del parcial. *(issue)*
2. **Dado** el hash del pie, **cuando** lo comparo con el de la transición del envío en la bitácora, **entonces** son el mismo.
3. **Dado** el PDF, **cuando** miro el pie, **entonces** también dice la página y el total de páginas.
4. **Dado** el PDF, **cuando** lo leo, **entonces** dice que es el parcial de la carrera, aprobado en el sistema y sin firma (D-19), para que no se confunda con el documento firmable del consolidado.

---

### User Story 3 - Descargar el PDF (Priority: P1)

Como Coordinadora de carrera, quiero descargar el PDF del parcial enviado desde «Oferta y propuesta de docentes», para revisarlo fuera del sistema.

**Why this priority**: es el segundo escenario del issue; sin la descarga, el PDF no le sirve a la Coordinadora.

**Independent Test**: con el parcial enviado, abrir «Oferta y propuesta de docentes» y descargar el PDF. El archivo descargado es idéntico al generado.

**Acceptance Scenarios**:

1. **Dado** el parcial de mi carrera enviado, **cuando** abro «Oferta y propuesta de docentes», **entonces** puedo descargar el PDF del parcial enviado. *(issue)*
2. **Dado** el PDF descargado, **cuando** calculo su huella, **entonces** es la registrada al generarlo: el archivo no cambió.
3. **Dado** el Coordinador de otra carrera, **cuando** pide el PDF del parcial de mi carrera, **entonces** no lo obtiene, como con cualquier dato de otra carrera.
4. **Dado** quien lee el distributivo de todas las carreras (por ejemplo, el Responsable de consolidación o el Vicerrector académico), **cuando** pide el PDF del parcial de una carrera, **entonces** lo descarga.
5. **Dado** el parcial de mi carrera sin enviar todavía, **cuando** abro «Oferta y propuesta de docentes», **entonces** no hay PDF que descargar.
6. **Dado** quien lee el distributivo de todas las carreras (por ejemplo, el Responsable de consolidación), **cuando** abre «Consolidado del periodo», **entonces** cada carrera que envió su parcial ofrece en la tarjeta del flujo el PDF de su último envío.

---

### User Story 4 - El reenvío genera otro PDF y conserva el anterior (Priority: P1)

Como Coordinadora de carrera, quiero que al reenviar un parcial devuelto se genere un PDF nuevo y se conserve el anterior, para tener la constancia de cada entrega.

**Why this priority**: es el tercer escenario del issue; sin él, un reenvío borraría la constancia de lo que se entregó antes.

**Independent Test**: enviar un parcial, devolverlo, corregirlo y reenviarlo. Hay dos PDF: el del primer envío, sin cambios, y el del reenvío, con su propio hash en el pie.

**Acceptance Scenarios**:

1. **Dado** un parcial devuelto que corrijo y vuelvo a enviar, **cuando** lo reenvío, **entonces** se genera un PDF nuevo, y el anterior se conserva. *(issue)*
2. **Dado** los dos PDF, **cuando** abro «Oferta y propuesta de docentes», **entonces** se ofrece primero el del último envío, y los anteriores se pueden descargar desde la lista de envíos, cada uno con su fecha, su versión y su hash.
3. **Dado** un parcial devuelto que reenvío sin cambios, **cuando** lo reenvío, **entonces** también se genera el PDF de ese envío, con el mismo hash del parcial que el anterior y la fecha del nuevo envío.
4. **Dado** el PDF de un envío anterior, **cuando** lo descargo después del reenvío, **entonces** es idéntico al que se generó entonces.

---

### User Story 5 - Si falla, el envío queda y se reintenta (Priority: P2)

Como Coordinadora de carrera, quiero saber si el PDF no se pudo generar y poder pedirlo otra vez, para que un fallo no deshaga mi envío ni me deje sin constancia.

**Why this priority**: la generación depende de datos de otros procesos (los nombres de los docentes, las asignaturas y la carrera); un fallo no debe deshacer el envío ni detener el flujo.

**Independent Test**: enviar un parcial con un proceso del que depende el PDF detenido. El envío queda hecho; la tarjeta del flujo dice que el PDF no se pudo generar y ofrece pedirlo otra vez. Con el proceso de vuelta, el reintento genera el PDF.

**Acceptance Scenarios**:

1. **Dado** un envío cuyo PDF no se pudo generar, **cuando** miro la tarjeta del flujo, **entonces** el parcial sigue enviado y dice «El PDF no se pudo generar», con la acción «Generar el PDF».
2. **Dado** ese estado, **cuando** pido «Generar el PDF» y todo responde, **entonces** se genera el PDF del mismo envío, con la misma versión y el mismo hash.
3. **Dado** un envío cuyo PDF se está generando, **cuando** miro la tarjeta, **entonces** dice que se está generando, sin la acción de descargar.
4. **Dado** un envío que ya tiene su PDF, **cuando** se pide generarlo otra vez, **entonces** no se crea otro.

---

### Edge Cases

- **El último parcial congela la versión** (con la etapa de consolidación desactivada): el PDF del parcial se genera igual, además del documento firmable del consolidado.
- **El último parcial lleva el distributivo a otra etapa** (`BORRADOR_UNIDADES` o `EN_CONSOLIDACION`): el PDF se genera igual; no depende de la etapa a la que se pasa.
- **Una versión nueva por un rechazo en firma o una reforma:** los PDF de la versión anterior se conservan. Si en la nueva versión la carrera vuelve a enviar su parcial, ese envío tiene su propio PDF, con la versión nueva en el pie.
- **Un parcial sin docentes ni actividades** (una carrera sin oferta asignada que envía igual): el PDF se genera con el resumen en cero y un aviso de que el parcial no tiene asignaciones.
- **Un docente que dejó de estar activo o un proyecto que dejó de ser asignable después del envío:** el PDF muestra lo que se envió, con los nombres de entonces si se pueden leer; no se regenera.
- **Un parcial con muchos docentes:** el PDF tiene las páginas que hagan falta, y cada una lleva el pie.
- **Dos pedidos simultáneos de generar el PDF del mismo envío:** queda uno.
- **El periodo cerrado:** los PDF se pueden descargar; no se generan envíos nuevos porque el periodo no los admite.
- **Un envío hecho antes de esta historia:** no tiene PDF ni «Generar el PDF»; la tarjeta dice que ese envío no tiene PDF. El próximo envío de la carrera tiene el suyo.
- **La planificación de la unidad (D-125):** las horas que confirmó el Gestor no son del parcial de la carrera y no salen en su PDF; el docente las ve en sus totales.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Cada envío del parcial de una carrera MUST generar el PDF de ese envío sin una acción adicional, después de que el envío quede registrado.
- **FR-002**: El PDF MUST mostrar el contenido del parcial tal como se envió, el mismo del que sale su hash: por docente, sus asignaturas con su paralelo y sus horas, sus actividades con su proyecto y sus horas, la justificación de las propuestas que la tienen, y sus horas por componente en este parcial.
- **FR-003**: El PDF MUST tener un encabezado con el periodo, la carrera (nombre y código), la versión del distributivo, quién envió el parcial y cuándo, y un resumen de la carrera con el número de docentes y de paralelos y las horas por componente.
- **FR-004**: Cada página del PDF MUST llevar en el pie la versión del distributivo y el hash del parcial, el mismo de la transición del envío, y el número de página con el total.
- **FR-005**: El PDF MUST decir que es el parcial de la carrera, aprobado en el sistema y sin firma (D-19).
- **FR-006**: El PDF MUST cumplir el estándar de archivo a largo plazo que ya cumple el documento firmable del consolidado (PDF/A).
- **FR-007**: El archivo MUST guardarse fuera de la base de datos, en el almacén de archivos, nombrado por su huella y sin sobrescribirse nunca (D-88; diseño de firmas, §3). La base MUST registrar de qué periodo, carrera, versión y envío es, el hash del parcial, la huella del archivo, quién pidió la generación (el sistema o quien pidió el reintento) y cuándo.
- **FR-008**: Cada envío MUST tener a lo sumo un PDF. Pedir otra vez el PDF de un envío que ya lo tiene MUST no crear otro, ni dejar entrada en la bitácora (D-94).
- **FR-009**: Un reenvío del parcial MUST generar un PDF nuevo y conservar sin cambios los de los envíos anteriores, aunque el contenido sea el mismo.
- **FR-010**: La generación del PDF MUST dejar una entrada en la bitácora con el periodo, la carrera, la versión, el hash del parcial y la huella del PDF.
- **FR-011**: Si la generación falla, el envío MUST quedar hecho y el flujo MUST seguir: el fallo no deshace la transición ni bloquea el avance de la etapa.
- **FR-012**: La tarjeta del flujo en «Oferta y propuesta de docentes» MUST mostrar, para el parcial de la carrera, el estado del PDF de su último envío: generándose, disponible para descargar, «El PDF no se pudo generar», o sin PDF si el envío es anterior a esta historia.
- **FR-013**: Con el PDF fallido, el Coordinador de la carrera MUST poder pedir «Generar el PDF» de ese envío. El reintento MUST generar el PDF con la versión y el hash de ese envío, no con el contenido actual.
- **FR-014**: El Coordinador de la carrera MUST poder descargar desde «Oferta y propuesta de docentes» el PDF del último envío, y los de los envíos anteriores desde la lista de envíos, cada uno con su fecha, su versión y su hash.
- **FR-015**: En «Consolidado del periodo», la tarjeta del flujo MUST ofrecer a quien lee el distributivo de todas las carreras el PDF del último envío de cada carrera que envió su parcial.
- **FR-016**: Solo MUST poder descargar el PDF del parcial de una carrera su Coordinador y quien lee el distributivo de todas las carreras (D-16). El Coordinador de otra carrera MUST recibir el mismo rechazo que con cualquier dato de otra carrera.
- **FR-017**: El archivo descargado MUST ser idéntico al guardado: su huella es la registrada al generarlo.
- **FR-018**: Consultar el estado o descargar el PDF MUST no dejar entradas en la bitácora.
- **FR-019**: La tarjeta, la lista de envíos y la descarga MUST cumplir WCAG 2.1 AA: se usan con el teclado, y el estado del PDF se anuncia a los lectores de pantalla.

### Key Entities

- **PDF del parcial**: el documento de un envío del parcial de una carrera. Sabe de qué periodo, carrera, versión y envío es, el hash del parcial, la huella del archivo, su estado (generándose, generado o fallido), quién lo generó y cuándo. No se firma. Uno por envío.
- **Envío del parcial**: la transición que ya registra Aprobación al enviar o reenviar el parcial, con quién, cuándo, la versión y el hash del parcial (D-95). Cada envío tiene a lo sumo un PDF.
- **Parcial de carrera**: la parte del distributivo que arma una carrera; su contenido enviado es lo que muestra el PDF.
- **Almacén de archivos**: donde quedan los PDF, fuera de la base, nombrados por su huella y sin sobrescribirse (D-88; diseño de firmas, §3).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: La Coordinadora descarga el PDF de su parcial en menos de 1 minuto después de enviarlo, con dos acciones como mucho desde «Oferta y propuesta de docentes».
- **SC-002**: El 100 % de los envíos del parcial termina con un PDF disponible o con el estado «El PDF no se pudo generar» y su reintento; ninguno queda sin estado.
- **SC-003**: En el 100 % de los PDF, el hash del pie es el de la transición del envío, y el contenido coincide con el parcial enviado.
- **SC-004**: Después de un reenvío, el 100 % de los PDF anteriores se descarga con la misma huella con la que se generó.
- **SC-005**: El PDF de un parcial con los datos de prueba está disponible en menos de 30 segundos después del envío.
- **SC-006**: El 100 % de los PDF pasa la verificación del estándar de archivo a largo plazo.
- **SC-007**: Un fallo de la generación no deshace ningún envío ni detiene el avance de la etapa.
- **SC-008**: La tarjeta, la lista de envíos y la descarga no tienen fallas de accesibilidad WCAG 2.1 AA en la revisión automática.

## Assumptions

- **Uno por envío** (aclaración del 2026-12-04): cada envío y cada reenvío tienen su PDF, aunque el contenido no cambie. Así la constancia dice cuándo se entregó cada vez, como pide el tercer escenario del issue.
- **El contenido:** es el que entra en el hash del parcial (sus propuestas con su justificación y sus actividades), más los nombres y las horas que se derivan de los códigos. Las horas de clase son las de cada paralelo en la oferta del periodo.
- **Las horas por componente:** las de este parcial, no los totales del docente en todas las carreras y unidades (esos los muestra el consolidado).
- **Sin firma:** el PDF no lleva bloque ni campos de firma (D-19, ADR-007).
- **El mismo estándar que el consolidado:** PDF/A, para que se conserve igual que el documento firmable.
- **Quién lo ve** (aclaración del 2026-12-04): el Coordinador de la carrera, sobre lo propio, y quien lee el distributivo de todas las carreras (el Responsable de consolidación y el Vicerrector académico, entre otros, según D-16). El Docente no lo ve: tiene su distributivo publicado (F21-H01). Quien lee todas las carreras lo descarga desde «Consolidado del periodo».
- **El reintento lo pide el Coordinador de la carrera**, desde la misma tarjeta, como el del documento firmable (F13-H02).
- **Los envíos anteriores** (aclaración del 2026-12-04): no se les genera el PDF. Su contenido de entonces no se guardó, y generarlo con el de ahora podría no coincidir con su hash.
- **La demo:** `poblar_demo.sh` deja 2026-I con los parciales ya enviados antes de esta historia, así que esos envíos no tienen PDF. La comprobación del autor se hace con un envío nuevo.
- **Datos ficticios** (principio IX).
- **Fuera de alcance:**
  - el anexo del consolidado con la lista de parciales y la huella de cada PDF (diseño de firmas, §7; aclaración del 2026-12-04);
  - firmar el PDF del parcial;
  - generar los PDF de los envíos hechos antes de esta historia (aclaración del 2026-12-04);
  - un PDF de la planificación de la unidad (D-125);
  - notificar la generación del PDF.
