# Feature Specification: Consultar mi distributivo publicado

**Feature Branch**: `062-mi-distributivo`

**Created**: 2026-11-28

**Status**: Draft

**Input**: User description: "F21-H01"

**Origen**: issue #270 · historia (`tipo:historia`, RF-51, RF-45, RF-41, `modulo:08-reporting`) · feature F21 (Consultar el distributivo y registrar el acuse, #260) · milestone «Ola 4 · Publicado» · Ola del secuenciador: Incremento 1 · servicio 08-reporting · tamaño M · persona: Adrián Guamán. Depende de F18-H01 (#71, publicar) y F20-H01 (#268, el reporte individual), las dos terminadas. La sigue F21-H02 (#271): registrar el acuse de recibo.

**Historia (tal como está en el issue)**: Como docente, quiero consultar mi distributivo publicado y su estado, para conocer mi carga a tiempo.

**Requerimientos que cubre**:
- **RF-51:** el docente consulta su distributivo y su estado, y registra un acuse de recibo. Su criterio en la ERS: «El docente solo ve su propio distributivo. El acuse queda registrado con fecha.» Esta historia cubre la consulta; el acuse es de F21-H02.
- **RF-45:** el reporte individual por docente: asignaturas, paralelos, actividades y horas por componente, y su total.
- **RF-41:** las notificaciones internas de cada cambio de estado; la de la publicación lleva al docente a su distributivo.
- **Glosario:** «Reporte individual: distributivo de un docente: asignaturas, paralelos, actividades y horas por componente, en PDF y CSV». «Versión publicada». «Componente». «Carga horaria». «Acuse: constancia, con fecha, de que un docente vio su distributivo publicado. No es una aprobación.» «"Aprobación del docente" no se dice: se dice acuse (C-06).»
- **Matriz de permisos (D-16):** el Docente tiene «Mi distributivo: lectura» y «Mi distributivo: escritura», con alcance propio: «su distributivo y su estado» y el acuse de recibo.

**Decisiones que aplica**:
- MD-11: Publicación y consulta solo lee la versión publicada.
- D-111: la notificación de la publicación va por rol a DOCENTE, OPERADOR_DATOS y COORDINADOR_CARRERA; hoy los docentes llegan al inicio, «porque no pueden abrir otra pantalla del distributivo».
- D-113: durante una reforma, la versión publicada anterior sigue vigente hasta que se publique la de la reforma; la reforma también notifica a los docentes.
- D-115: el reporte individual sale de la versión publicada vigente y del contenido congelado por docente; cada descarga (PDF o CSV) queda en la bitácora antes de responder; ver el reporte en pantalla no se registra.
- D-102: la cuenta de un docente tiene la identificación de su persona, y Firma ya la usa para saber si quien pide es un docente.
- C-06: la aprobación del docente está descartada; el docente solo consulta y acusa recibo.

**Principios de la constitución**: I, III, IV, V, VII, IX, X, XIII y XIV.

**Punto de partida.**
- El distributivo del periodo llega a PUBLICADO cuando la Secretaría lo publica (F18-H01), y la publicación notifica a los docentes, con un enlace al inicio.
- El reporte individual de un docente (F20-H01) existe en pantalla, en PDF y en CSV, pero solo para quienes tienen «Reportes: lectura» (el Rector, el Vicerrector y otros roles de gestión), que eligen al docente de una lista.
- El docente no tiene ninguna pantalla del distributivo: no puede ver su propia carga.

Esta historia agrega:
- **«Mi distributivo»:** la pantalla del docente con su propio distributivo publicado (asignaturas, paralelos, actividades y horas por componente, con su total) y el estado de la versión.
- **Su reporte individual:** la descarga en PDF y en CSV de su propio reporte, sin poder pedir el de otro docente.
- **El enlace de la notificación:** la publicación y la reforma llevan al docente a «Mi distributivo».

## Clarifications

### Session 2026-11-28

- Q: ¿La lista de periodos de «Mi distributivo» ofrece todos los periodos con distributivo publicado, o solo aquellos donde el docente tiene carga? → A: Todos los publicados, como en «Reportes»; en los que no tiene carga, el aviso «no tiene carga en este distributivo».
- Q: ¿Talento Humano, que también recibe la notificación de la publicación, debe llegar a alguna pantalla nueva? → A: No: sigue llegando al inicio; solo cambia el enlace del rol Docente.
- Q: ¿«Mi distributivo» muestra ya algo del acuse de recibo de F21-H02? → A: No: ni un botón ni un espacio reservado; todo el acuse es de F21-H02.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - El docente ve su propio distributivo publicado (Priority: P1)

Como docente, quiero abrir «Mi distributivo» y ver mi carga del distributivo publicado, con el estado de la versión, para conocerla a tiempo.

**Why this priority**: es el primer escenario del issue y el criterio de RF-51 («El docente solo ve su propio distributivo»). Con solo notificaciones internas, es la única vía para que el docente conozca su carga.

**Independent Test**:
1. Con el distributivo de 2026-I publicado, `docente.demo` abre «Mi distributivo».
2. Ve sus asignaturas, paralelos, actividades y horas por componente, con su total, iguales a su reporte individual de la misma versión.
3. Ve el estado de la versión: «Versión 1, publicada el aaaa-mm-dd».
4. No hay ninguna forma de ver el distributivo de otro docente.

**Acceptance Scenarios**:

1. **Dado** el distributivo publicado del periodo, **cuando** un docente abre «Mi distributivo», **entonces** ve solo su propio distributivo: asignaturas, paralelos, actividades y horas por componente, con el estado de la versión, **y** puede descargar su reporte individual. *(issue)*
2. **Dado** un periodo cuyo distributivo no está publicado, **cuando** el docente abre «Mi distributivo», **entonces** ve que todavía no hay un distributivo publicado. *(issue)*
3. **Dado** el distributivo publicado, **cuando** el docente compara su distributivo con su reporte individual de la misma versión, **entonces** las asignaturas, las actividades, las horas por componente y el total son los mismos.
4. **Dado** el distributivo en reforma, **cuando** el docente abre «Mi distributivo», **entonces** ve la versión publicada vigente, la anterior a la reforma, y un aviso de que hay una reforma en curso; los cambios en curso de la reforma no aparecen.
5. **Dado** un docente que no tiene asignaciones en la versión publicada del periodo, **cuando** abre «Mi distributivo», **entonces** ve que no tiene carga en el distributivo publicado de ese periodo.
6. **Dados** varios periodos con distributivo publicado, **cuando** el docente abre «Mi distributivo», **entonces** ve el más reciente y puede elegir otro de esos periodos.
7. **Dado** un usuario sin «Mi distributivo: lectura», por ejemplo el Rector o un coordinador de carrera, **cuando** pide «Mi distributivo» por la API, **entonces** recibe el 403 común, y la pantalla no le ofrece la opción.
8. **Dado** cualquier pedido de «Mi distributivo», **cuando** se resuelve, **entonces** el docente se identifica por su cuenta, nunca por un dato del pedido: no puede pedir el distributivo de otra identificación.

---

### User Story 2 - El docente descarga su reporte individual (Priority: P1)

Como docente, quiero descargar mi reporte individual en PDF y en CSV, para guardarlo o imprimirlo.

**Why this priority**: es la segunda parte del primer escenario del issue («puede descargar su reporte individual») y lo que RF-45 ya da a otros roles.

**Independent Test**: desde «Mi distributivo», `docente.demo` descarga su reporte en PDF y en CSV: son los mismos archivos que obtiene el Rector para ese docente y esa versión, y cada descarga queda en la bitácora.

**Acceptance Scenarios**:

1. **Dado** el distributivo publicado, **cuando** el docente descarga su reporte en PDF o en CSV, **entonces** recibe su reporte individual de la versión publicada vigente, igual al que obtiene el Rector para él.
2. **Dada** una descarga, **cuando** termina, **entonces** queda una entrada en la bitácora con quién, cuándo, el periodo, la versión, el docente y el formato, registrada antes de entregar el archivo, como en F20-H01. Ver «Mi distributivo» en pantalla no se registra.
3. **Dado** el CSV descargado, **cuando** el docente lo abre en una hoja de cálculo, **entonces** la pantalla le dijo antes cómo conservar el cero inicial de la cédula, como en «Reportes».
4. **Dado** un periodo sin distributivo publicado, o un docente sin carga en él, **cuando** se pide la descarga, **entonces** responde con el error del catálogo que ya usan los reportes y no entrega nada.

---

### User Story 3 - La notificación lleva a «Mi distributivo» (Priority: P2)

Como docente, quiero que la notificación de la publicación me lleve a «Mi distributivo», para ver mi carga sin buscarla.

**Why this priority**: es el tercer escenario del issue. Hoy la notificación lleva al inicio, y en el recorrido del autor del 2026-11-19 «el clic no lleva a ninguna parte» (D-111).

**Independent Test**: se publica el distributivo de 2026-I; `docente.demo` abre su bandeja, pulsa la notificación de la publicación y llega a «Mi distributivo» con ese periodo.

**Acceptance Scenarios**:

1. **Dada** la notificación de la publicación, **cuando** el docente la abre, **entonces** llega a «Mi distributivo». *(issue)*
2. **Dada** la notificación del inicio de una reforma, **cuando** el docente la abre, **entonces** también llega a «Mi distributivo», donde ve la versión vigente y el aviso de la reforma en curso.
3. **Dadas** las notificaciones de los otros roles (Talento Humano, coordinaciones y el rol de la etapa), **cuando** se envían, **entonces** sus enlaces no cambian.
4. **Dada** una notificación enviada antes de esta historia, con el enlace al inicio, **cuando** el docente la abre, **entonces** llega al inicio, como antes; no se reescriben las notificaciones ya enviadas.

---

### Edge Cases

- **Una cuenta de docente sin identificación registrada:** «Mi distributivo» dice que su cuenta no está asociada a un docente y que se comunique con el administrador; no muestra la carga de nadie.
- **Un docente desactivado o con licencia después de publicar:** sigue viendo su distributivo de la versión publicada, que no cambia.
- **Un docente que tiene además otro rol con «Reportes: lectura»:** ve «Mi distributivo» con su propia carga, y «Reportes» con los demás, cada uno con su permiso.
- **Un docente que dicta en más de una carrera o tiene actividades en otras unidades:** ve todas sus asignaciones de la versión, cada una con su carrera o su unidad, como en su reporte individual.
- **La reforma se publica:** desde ese momento, «Mi distributivo» muestra la versión nueva, que es la publicada vigente.
- **El contenido guardado no coincide con el hash de la versión publicada, o el proceso del que se lee no responde:** no se muestra nada a medias; la pantalla dice el error del catálogo, como los reportes.
- **Un periodo publicado en el que el docente no tiene carga y otro en el que sí:** la lista de periodos ofrece los periodos con distributivo publicado; en el que no tiene carga, ve el aviso de US1, escenario 5.
- **Un docente que además es el rol de la etapa de llegada de la reforma** (por ejemplo, el Responsable de consolidación designado): recibe una sola notificación, y lo lleva a la pantalla de su etapa («Consolidado»), donde le toca trabajar; la de la publicación sí lo lleva a «Mi distributivo» (ajuste al implementar, 2026-12-01).
- **El docente con la sesión vencida que abre la notificación:** inicia sesión y llega a «Mi distributivo».

## Requirements *(mandatory)*

### Functional Requirements

**La consulta**

- **FR-001**: El sistema DEBE ofrecer al docente «Mi distributivo»: su propio contenido de la versión publicada vigente del periodo elegido, con sus datos (nombre, identificación y dedicación), sus asignaturas y paralelos con su carrera, sus actividades con su unidad, y sus horas por componente con su total.
- **FR-002**: «Mi distributivo» DEBE mostrar el estado de la versión: su número, la fecha de publicación y, si hay una reforma en curso, que la versión mostrada sigue vigente hasta que se publique la reforma.
- **FR-003**: El contenido DEBE ser el mismo del reporte individual (F20-H01) de ese docente y esa versión: las mismas asignaciones, las mismas horas y el mismo total.
- **FR-004**: El docente DEBE identificarse por su cuenta de usuario. El sistema NO DEBE aceptar una identificación ni otro dato del pedido para elegir de quién es el distributivo.
- **FR-005**: La pantalla DEBE proponer el periodo con distributivo publicado más reciente y permitir elegir otro de los periodos con distributivo publicado, todos, tenga o no carga el docente en ellos (aclaración del 2026-11-28).
- **FR-006**: Un periodo sin distributivo publicado DEBE mostrar que todavía no hay un distributivo publicado; por la API, el 409 que ya usan los reportes.
- **FR-007**: Un docente sin carga en la versión publicada del periodo DEBE ver que no tiene carga en ese distributivo; por la API, el 404 que ya usan los reportes.
- **FR-008**: Una cuenta sin identificación registrada DEBE ver que no está asociada a un docente, con la acción de comunicarse con el administrador, sin mostrar la carga de nadie.

**El reporte individual**

- **FR-009**: Desde «Mi distributivo», el docente DEBE poder descargar su reporte individual en PDF y en CSV, idénticos a los que obtiene quien tiene «Reportes: lectura» para él y esa versión.
- **FR-010**: Cada descarga DEBE dejar una entrada en la bitácora con quién, cuándo, el periodo, la versión, el docente y el formato, antes de entregar el archivo, como en F20-H01. Ver «Mi distributivo» en pantalla NO DEBE registrarse.
- **FR-011**: Junto a la descarga del CSV, la pantalla DEBE dar el mismo aviso de «Reportes» para conservar el cero inicial de la cédula en una hoja de cálculo.

**El acceso**

- **FR-012**: Solo quien tiene «Mi distributivo: lectura» (D-16), el rol Docente, DEBE poder usar «Mi distributivo» y sus descargas. Cualquier otro usuario DEBE recibir el 403 común, y el menú no DEBE mostrarle la opción.
- **FR-013**: Lo que ya ofrece «Reportes» con «Reportes: lectura» NO DEBE cambiar.
- **FR-014**: Reporting NO DEBE cambiar nada del distributivo, de la versión ni de sus datos: solo lee.
- **FR-014a**: «Mi distributivo» NO DEBE mostrar nada del acuse de recibo en esta historia, ni un botón ni un espacio reservado: el acuse es entero de F21-H02 (aclaración del 2026-11-28).

**La notificación**

- **FR-015**: La notificación de la publicación y la del inicio de una reforma DEBEN llevar al rol Docente a «Mi distributivo». Los enlaces de los demás roles NO DEBEN cambiar: Talento Humano sigue llegando al inicio (aclaración del 2026-11-28).
- **FR-016**: Las notificaciones ya enviadas NO DEBEN modificarse.

**Pantalla y errores**

- **FR-017**: «Mi distributivo» DEBE cumplir WCAG 2.1 AA.
- **FR-018**: Cada error nuevo DEBE estar en el catálogo, con su clasificación, causa, acción y descripción técnica (principio XIII). Si la versión publicada no se puede leer o su contenido no coincide con su hash, «Mi distributivo» DEBE mostrar el error del catálogo, sin un contenido a medias.

### Key Entities

- **Versión publicada** (de Aprobación, existente): la versión congelada vigente del periodo. Reporting la lee; no la cambia.
- **Contenido congelado del docente** (de Distributivo, existente desde F20-H01): sus datos, sus asignaturas y paralelos, sus actividades y su carga horaria por componente en esa versión.
- **Reporte individual** (de Publicación y consulta, existente desde F20-H01): el mismo contenido en pantalla, en PDF y en CSV.
- **Cuenta del docente** (de Identidad y acceso, existente): su usuario y la identificación de su persona (D-102), que dice de quién es «Mi distributivo».
- **Notificación** (de Notificaciones, existente): su enlace para el rol Docente pasa a ser «Mi distributivo».
- **Entrada de bitácora** (existente): la de cada descarga del reporte individual.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: «Mi distributivo» es el reporte individual del docente de la cuenta: la prueba automática comprueba que lo pide al mismo cálculo con la identificación de la cuenta, y en los datos de prueba el docente de la demo ve las mismas asignaciones, horas por componente y total que su reporte individual pedido por el Rector.
- **SC-002**: Ningún docente obtiene, por la pantalla ni por la API, el distributivo ni el reporte de otro docente, probado con un intento por cada vía.
- **SC-003**: Ningún rol sin «Mi distributivo: lectura» usa «Mi distributivo» ni sus descargas.
- **SC-004**: El docente llega desde la notificación de la publicación a su distributivo en menos de 30 segundos y con un solo clic, sin buscarlo.
- **SC-005**: El 100 % de las descargas del docente quedan en la bitácora con su formato, y ninguna consulta en pantalla deja entrada.
- **SC-006**: «Mi distributivo» carga en menos de 2 segundos con un docente de 10 asignaciones.
- **SC-007**: La pantalla no tiene fallas de accesibilidad WCAG 2.1 AA en la revisión automática.

## Assumptions

- **Qué versión:** solo la publicada vigente de cada periodo, como los reportes (D-115). Durante una reforma, la anterior (D-113). Las versiones históricas y el historial del docente quedan fuera (D-01, W).
- **Quién es el docente:** el de la identificación de su cuenta (D-102). En los datos de la demo, hoy solo las cuentas de los cargos firmantes la tienen; esta historia se la da a `docente.demo`, con una docente ficticia con carga, para poder mostrar «Mi distributivo» (D-122).
- **El permiso:** «Mi distributivo: lectura» del rol Docente ya está en la matriz D-16; no hace falta cambiarla. «Mi distributivo: escritura» es para el acuse de F21-H02.
- **La bitácora:** como en F20-H01, las descargas se registran y la consulta en pantalla no (aclaración de F20-H01). Las descargas del docente usan la misma acción que las del Rector, porque son el mismo reporte.
- **Los periodos:** los que tienen distributivo publicado, como en «Reportes». La pantalla no filtra los periodos donde el docente no tiene carga: en esos dice que no tiene carga (aclaración del 2026-11-28).
- **La notificación:** cambia solo el enlace para el rol Docente, en la publicación y en el inicio de la reforma. Talento Humano sigue llegando al inicio: no tiene una pantalla del distributivo publicado en esta historia.
- **El acuse:** el botón, su registro y su estado son de F21-H02. Esta historia no muestra nada del acuse (aclaración del 2026-11-28).
- **Datos ficticios:** las identificaciones y los nombres de la demo son ficticios (principio IX).
- **Fuera de alcance:**
  - registrar el acuse y su seguimiento (F21-H02);
  - la aprobación del docente (C-06);
  - las versiones históricas y el historial del docente (D-01, W);
  - el aviso por correo (V-09);
  - una pantalla del distributivo para Talento Humano.
