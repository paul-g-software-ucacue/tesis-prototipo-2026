# Feature Specification: Registrar el acuse de recibo

**Feature Branch**: `063-acuse-recibo`

**Created**: 2026-12-01

**Status**: Draft

**Input**: User description: "F21-H02"

**Origen**: issue #271 · historia (`tipo:historia`, RF-51, RF-44, `modulo:08-reporting`, prioridad must) · feature F21 (Consultar el distributivo y registrar el acuse, #260) · milestone «Ola 4 · Publicado» · Ola del secuenciador: Incremento 1 · servicio 08-reporting · tamaño S · persona: Adrián Guamán. Depende de F21-H01 (#270, «Mi distributivo») y F17-H01 (#69, la bitácora), las dos terminadas. Es la última historia de F21.

**Historia (tal como está en el issue)**: Como docente, quiero registrar el acuse de recibo de mi distributivo publicado, para dejar constancia de que conozco mi carga.

**Requerimientos que cubre**:
- **RF-51:** el docente consulta su distributivo y su estado, y registra un acuse de recibo. Su criterio en la ERS: «El docente solo ve su propio distributivo. El acuse queda registrado con fecha.» F21-H01 cubrió la consulta; esta historia, el acuse.
- **RF-44:** la bitácora de auditoría (quién, qué, cuándo), consultable por los usuarios autorizados y sin borrado. El acuse es un cambio y queda en ella.
- **C-06:** la aprobación por el docente está descartada; el docente solo consulta y acusa recibo. Es «el consenso final de las entrevistas y deja evidencia de que el docente conoció su carga».
- **V-09:** solo hay notificaciones internas; el docente entra al sistema para ver su distributivo y registrar el acuse.
- **Glosario:** «Acuse: constancia, con fecha, de que un docente vio su distributivo publicado. No es una aprobación.» «"Aprobación del docente" no se dice: se dice acuse (C-06).» «Mi distributivo: la consulta, por el docente, de su propio distributivo publicado y su estado. Ver no es acusar recibo.» «Versión publicada». El evento de dominio `AcuseRegistrado` (Publicación y consulta, RF-51).
- **Matriz de permisos (D-16):** el Docente tiene «Mi distributivo: escritura», con alcance propio: «Acuse de recibo». La matriz no tenía un permiso para consultar los acuses de todos; esta historia suma «Acuses: lectura» (aclaración del 2026-12-01).

**Decisiones que aplica**:
- MD-11: Publicación y consulta solo lee el distributivo; el acuse es lo único que registra sobre él, y no cambia la versión.
- D-113: durante una reforma, la versión publicada anterior sigue vigente hasta que se publique la de la reforma.
- D-115: «Mi distributivo» y el reporte individual salen de la versión publicada vigente y del contenido congelado por docente.
- D-122: el docente se identifica por la identificación de su cuenta, nunca por un dato del pedido; `docente.demo` tiene la de una docente ficticia con carga.
- D-16: los permisos son los de la matriz; cambiarla exige una decisión.

**Principios de la constitución**: I, II, III, IV, V, VII, IX, X, XIII y XIV.

**Punto de partida.**
- El docente abre «Mi distributivo» (F21-H01) y ve su carga de la versión publicada vigente, con su estado, y descarga su reporte individual. La pantalla no muestra nada del acuse (aclaración del 2026-11-28 de F21-H01).
- Nadie puede saber hoy si un docente conoce su carga: ver la pantalla no deja rastro, a propósito.
- La publicación de una reforma cambia la versión vigente, y con ella lo que el docente ve.

Esta historia agrega:
- **El acuse:** desde «Mi distributivo», el docente registra que conoce su carga de la versión publicada vigente, una sola vez por versión, con la fecha y la versión.
- **El seguimiento:** quienes dan seguimiento a la publicación ven qué docentes con carga acusaron recibo de la versión vigente, cuándo, y cuáles faltan.
- **La reforma:** cuando se publica una versión nueva, el acuse de la anterior queda como estaba, y el docente puede acusar la nueva.

## Clarifications

### Session 2026-12-01

- Q: ¿Con qué permiso se consulta el seguimiento de los acuses? → A: Un permiso nuevo en la matriz D-16, «Acuses: lectura», para el Vicerrector, Talento Humano y el Administrador, con su decisión.
- Q: ¿Puede el docente registrar el acuse mientras hay una reforma en curso, sin publicar? → A: Sí, de la versión publicada vigente, la anterior a la reforma (D-113); no se bloquea.
- Q: ¿Cómo aparece en el seguimiento un docente que solo acusó una versión anterior del periodo? → A: Como pendiente de la versión vigente, con la indicación de la versión anterior que acusó y su fecha.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - El docente acusa recibo de su distributivo (Priority: P1)

Como docente, quiero registrar el acuse de recibo de mi distributivo publicado, para dejar constancia de que conozco mi carga.

**Why this priority**: es el primer escenario del issue y el criterio de RF-51 («El acuse queda registrado con fecha»). Sin él, F21 no se cierra.

**Independent Test**:
1. Con el distributivo de 2026-I publicado, `docente.demo` abre «Mi distributivo» y registra el acuse, después de confirmar.
2. La pantalla dice «Acusaste recibo de la versión 1 el aaaa-mm-dd hh:mm» y ya no ofrece registrarlo.
3. Un segundo intento, por la pantalla o por la API, no crea otro acuse.
4. La bitácora tiene una entrada del acuse con quién, cuándo, el periodo, la versión y el docente.

**Acceptance Scenarios**:

1. **Dado** mi distributivo publicado, **cuando** registro el acuse, **entonces** queda registrado con la fecha y la versión. *(issue)*
2. **Dado** un acuse ya registrado para la versión vigente, **cuando** intento registrarlo otra vez, **entonces** no se registra un segundo: la respuesta dice que ya estaba registrado, con su fecha, y el acuse original no cambia. *(issue)*
3. **Dado** el botón del acuse, **cuando** el docente lo pulsa, **entonces** la pantalla le pide confirmar, diciendo que el acuse deja constancia de que conoce su carga de esa versión y que no es una aprobación ni se puede deshacer; si cancela, no se registra nada.
4. **Dado** un acuse registrado, **cuando** el docente vuelve a abrir «Mi distributivo» de ese periodo, **entonces** ve la fecha y la versión de su acuse, y no ve el botón.
5. **Dado** un acuse registrado, **cuando** termina, **entonces** queda una entrada en la bitácora con quién, cuándo, el periodo, la versión y el docente, en el mismo momento en que el acuse queda registrado: o quedan los dos, o ninguno.
6. **Dado** un periodo sin distributivo publicado, un docente sin carga en la versión publicada, o una cuenta sin docente, **cuando** se pide registrar el acuse, **entonces** responde con el mismo error del catálogo que «Mi distributivo» y no registra nada.
7. **Dado** cualquier pedido de acuse, **cuando** se resuelve, **entonces** el docente se identifica por su cuenta y la versión es la publicada vigente del periodo; el pedido no puede elegir otro docente ni otra versión.
8. **Dado** un usuario sin «Mi distributivo: escritura», **cuando** pide registrar un acuse por la API, **entonces** recibe el 403 común.

---

### User Story 2 - El seguimiento de los acuses (Priority: P1)

Como Vicerrector o Talento Humano, quiero ver qué docentes acusaron recibo del distributivo publicado, cuándo, y cuáles faltan, para saber quiénes conocen su carga.

**Why this priority**: es el segundo escenario del issue. El acuse solo sirve si alguien puede ver quiénes lo registraron.

**Independent Test**: con el distributivo de 2026-I publicado y el acuse de `docente.demo` registrado, `vicerrectorado.demo` abre el seguimiento de 2026-I: ve los docentes con carga en la versión 1, con `docente.demo` como acusado (con su fecha) y los demás como pendientes, y el conteo de acusados sobre el total.

**Acceptance Scenarios**:

1. **Dado** el distributivo publicado, **cuando** el Vicerrector o Talento Humano consultan los acuses, **entonces** ven qué docentes acusaron recibo, cuándo, y cuáles faltan. *(issue)*
2. **Dado** el seguimiento de un periodo, **cuando** se muestra, **entonces** lista a cada docente con carga en la versión publicada vigente, con su identificación, su nombre, si acusó recibo de esa versión y cuándo, y un resumen: cuántos acusaron y cuántos faltan sobre el total.
3. **Dado** el seguimiento, **cuando** quien lo consulta elige ver solo los pendientes o solo los acusados, **entonces** la lista muestra solo esos, con el resumen sin cambiar.
4. **Dados** varios periodos con distributivo publicado, **cuando** se abre el seguimiento, **entonces** propone el más reciente y permite elegir otro de esos periodos.
5. **Dado** un periodo sin distributivo publicado, **cuando** se pide su seguimiento, **entonces** responde con el 409 que ya usan los reportes.
6. **Dado** un usuario sin «Acuses: lectura» (por ejemplo, el Rector, un docente o un coordinador de carrera), **cuando** pide el seguimiento por la API, **entonces** recibe el 403 común, y el menú no le ofrece la opción.
7. **Dada** una consulta del seguimiento, **cuando** termina, **entonces** no deja entrada en la bitácora: consultar no es un cambio.

---

### User Story 3 - El acuse de la versión nueva tras una reforma (Priority: P2)

Como docente, quiero poder acusar recibo de la versión nueva cuando se publica una reforma, para dejar constancia de que conozco mi carga vigente.

**Why this priority**: es el tercer escenario del issue. Una reforma puede cambiar la carga; el acuse de la versión anterior no dice que el docente conoce la nueva.

**Independent Test**: `docente.demo` acusa la versión 1 de 2026-I; se inicia y se publica una reforma (versión 2); «Mi distributivo» muestra la versión 2 con el acuse pendiente y la constancia del acuse de la versión 1; `docente.demo` acusa la versión 2; los dos acuses quedan, cada uno con su versión y su fecha.

**Acceptance Scenarios**:

1. **Dada** una reforma publicada después del acuse, **cuando** el docente abre su distributivo, **entonces** puede registrar el acuse de la versión nueva. *(issue)*
2. **Dada** la versión nueva publicada, **cuando** el docente abre «Mi distributivo», **entonces** ve que su acuse de la versión vigente está pendiente, y que acusó la versión anterior el aaaa-mm-dd.
3. **Dado** el acuse de la versión anterior, **cuando** se publica la reforma, **entonces** ese acuse no cambia ni se borra: sigue registrado con su versión y su fecha.
4. **Dada** una reforma en curso, sin publicar, **cuando** el docente abre «Mi distributivo», **entonces** el acuse es de la versión publicada vigente (aclaración del 2026-12-01), la anterior a la reforma: puede registrarlo si no lo había hecho, y si ya lo hizo, su acuse sigue valiendo para esa versión.
5. **Dada** la versión nueva publicada, **cuando** se consulta el seguimiento, **entonces** es el de la versión nueva: los docentes que solo acusaron la anterior aparecen como pendientes, con la versión anterior que acusaron y su fecha (aclaración del 2026-12-01).

---

### Edge Cases

- **Dos pedidos de acuse simultáneos del mismo docente para la misma versión** (dos pestañas, un doble clic): queda un solo acuse; el otro pedido recibe la respuesta de «ya registrado».
- **El docente acusa justo cuando se publica la reforma:** el acuse es de la versión vigente en el momento de registrarlo, y la respuesta dice cuál; si ya es la nueva, es de la nueva.
- **Un docente con carga en la versión publicada que no tiene cuenta en el sistema, o cuya cuenta no tiene identificación:** aparece en el seguimiento como pendiente; no puede acusar hasta que el administrador le dé una cuenta con su identificación (D-122).
- **Un docente sin carga en la versión nueva que sí la tenía en la anterior:** no aparece en el seguimiento de la versión nueva, y no puede acusarla; su acuse de la anterior sigue registrado.
- **Un docente desactivado después de acusar:** su acuse sigue registrado y aparece en el seguimiento.
- **Un docente que además tiene el permiso del seguimiento:** acusa el suyo desde «Mi distributivo» y ve el seguimiento con el permiso del otro rol; nadie registra el acuse de otro.
- **El proceso del que se lee la versión o la cuenta no responde:** no se registra nada; la pantalla dice el error del catálogo, y el docente puede intentarlo de nuevo.
- **Un periodo publicado en el que el docente no tiene carga:** «Mi distributivo» dice que no tiene carga (F21-H01) y no ofrece el acuse.

## Requirements *(mandatory)*

### Functional Requirements

**El acuse**

- **FR-001**: Desde «Mi distributivo», el docente DEBE poder registrar el acuse de recibo de su distributivo de la versión publicada vigente del periodo elegido.
- **FR-002**: Antes de registrar, la pantalla DEBE pedir confirmación, diciendo que el acuse deja constancia de que el docente conoce su carga de esa versión, que no es una aprobación (C-06) y que no se puede deshacer.
- **FR-003**: El acuse DEBE guardar el docente (su identificación), la cuenta que lo registró, el periodo, la versión y la fecha y hora en que se registró, tomada del servidor.
- **FR-004**: El docente y la versión DEBEN salir de la cuenta y de la versión publicada vigente al momento de registrar. El sistema NO DEBE aceptar del pedido una identificación ni una versión.
- **FR-005**: DEBE haber como mucho un acuse por docente, periodo y versión. Un segundo pedido NO DEBE crear otro ni cambiar el primero, y DEBE responder que ya estaba registrado, con su fecha, aunque los dos pedidos lleguen a la vez.
- **FR-006**: Un acuse registrado NO DEBE poder modificarse ni borrarse, ni por el docente ni por otro usuario.
- **FR-007**: Solo un docente con carga en la versión publicada vigente DEBE poder acusarla. Un periodo sin distributivo publicado, un docente sin carga o una cuenta sin docente DEBEN responder con los mismos errores del catálogo que «Mi distributivo», sin registrar nada.
- **FR-008**: Cada acuse DEBE dejar una entrada en la bitácora con quién, cuándo, el periodo, la versión y el docente, de forma atómica con el registro del acuse (RF-44).
- **FR-009**: «Mi distributivo» DEBE mostrar el estado del acuse de la versión mostrada: pendiente, con el botón; o registrado, con su fecha y sin el botón. Si el docente acusó una versión anterior del mismo periodo, DEBE decirlo, con su versión y su fecha.

**La reforma**

- **FR-010**: Publicar una versión nueva NO DEBE modificar ni borrar los acuses de las versiones anteriores.
- **FR-011**: Con una versión nueva publicada, el docente con carga en ella DEBE poder acusarla, aunque haya acusado la anterior.
- **FR-012**: Durante una reforma sin publicar, el acuse DEBE ser de la versión publicada vigente, la anterior a la reforma (D-113); NO DEBE bloquearse (aclaración del 2026-12-01).

**El seguimiento**

- **FR-013**: El sistema DEBE ofrecer el seguimiento de los acuses de un periodo con distributivo publicado: cada docente con carga en la versión publicada vigente, con su identificación, su nombre, si acusó recibo de esa versión y cuándo, y, si no, la última versión anterior que acusó y su fecha, si la hay (aclaración del 2026-12-01).
- **FR-014**: El seguimiento DEBE dar el resumen de la versión: cuántos docentes acusaron, cuántos faltan y el total.
- **FR-015**: El seguimiento DEBE permitir ver todos los docentes, solo los pendientes o solo los acusados.
- **FR-016**: El seguimiento DEBE proponer el periodo con distributivo publicado más reciente y permitir elegir otro de esos periodos. Un periodo sin distributivo publicado DEBE responder con el 409 que ya usan los reportes.
- **FR-017**: Consultar el seguimiento NO DEBE dejar entrada en la bitácora.

**El acceso**

- **FR-018**: Registrar el acuse DEBE exigir «Mi distributivo: escritura» (D-16), el del rol Docente. Cualquier otro usuario DEBE recibir el 403 común.
- **FR-019**: Consultar el seguimiento DEBE exigir «Acuses: lectura», un permiso nuevo de la matriz D-16 que tienen el Vicerrector, Talento Humano y el Administrador (aclaración del 2026-12-01). Cualquier otro usuario DEBE recibir el 403 común, y el menú no DEBE mostrarle la opción.
- **FR-020**: Lo que ya ofrecen «Mi distributivo» y «Reportes» NO DEBE cambiar, salvo el estado del acuse y su botón en «Mi distributivo».
- **FR-021**: El acuse NO DEBE cambiar nada del distributivo, de la versión ni de su estado.

**Pantallas y errores**

- **FR-022**: El acuse en «Mi distributivo» y la pantalla del seguimiento DEBEN cumplir WCAG 2.1 AA; el resultado del acuse DEBE anunciarse a los lectores de pantalla.
- **FR-023**: Cada error nuevo DEBE estar en el catálogo, con su clasificación, causa, acción y descripción técnica (principio XIII).

### Key Entities

- **Acuse** (de Publicación y consulta, nuevo): la constancia de que un docente conoce su carga de una versión publicada. Lleva el docente (su identificación), la cuenta que lo registró, el periodo, la versión y la fecha y hora. Uno como mucho por docente, periodo y versión; no se modifica ni se borra. Al registrarse emite `AcuseRegistrado`.
- **Seguimiento de los acuses** (de Publicación y consulta, nuevo, calculado): para la versión publicada vigente de un periodo, cada docente con carga y el estado de su acuse, con el resumen. No se guarda.
- **Versión publicada** (de Aprobación, existente): la vigente del periodo; el acuse se refiere a ella y no la cambia.
- **Contenido congelado del docente** (de Distributivo, existente desde F20-H01): dice qué docentes tienen carga en la versión.
- **Cuenta del docente** (de Identidad y acceso, existente): su identificación dice de quién es el acuse (D-122).
- **Entrada de bitácora** (existente): la de cada acuse.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El docente registra su acuse desde «Mi distributivo» en menos de 30 segundos y con dos acciones (el botón y la confirmación).
- **SC-002**: Ningún docente tiene dos acuses de la misma versión, probado con dos pedidos simultáneos y con un segundo pedido después del primero.
- **SC-003**: Ningún usuario registra el acuse de otro docente ni el de una versión que no es la publicada vigente, probado con un intento por cada vía.
- **SC-004**: El 100 % de los acuses quedan en la bitácora, y ninguna consulta del seguimiento deja entrada.
- **SC-005**: En los datos de prueba, el seguimiento de la versión publicada lista a todos los docentes con carga de esa versión, una sola vez cada uno, y su resumen suma el total.
- **SC-006**: Después de publicar una reforma, el acuse de la versión anterior sigue registrado sin cambios y el docente registra el de la nueva.
- **SC-007**: El seguimiento de un periodo con los docentes de los datos de prueba carga en menos de 2 segundos.
- **SC-008**: Las pantallas no tienen fallas de accesibilidad WCAG 2.1 AA en la revisión automática.

## Assumptions

- **Qué versión:** solo la publicada vigente de cada periodo, como «Mi distributivo» (D-115). Durante una reforma, la anterior (D-113). El acuse no se puede registrar para versiones históricas.
- **Quién es el docente:** el de la identificación de su cuenta (D-122), como en «Mi distributivo».
- **El permiso del acuse:** «Mi distributivo: escritura» del rol Docente ya está en la matriz D-16, con la descripción «Acuse de recibo»; no hace falta cambiarla.
- **El permiso del seguimiento:** la matriz D-16 no tenía un permiso para consultar los acuses de todos, y el issue lo pide para el Vicerrector y Talento Humano, que no tiene «Reportes: lectura». Se suma a la matriz un permiso propio, «Acuses: lectura», para el Vicerrector, Talento Humano y el Administrador, que lee todo, con su decisión, como D-16 exige (aclaración del 2026-12-01). Los demás roles con «Reportes: lectura» no ven el seguimiento.
- **Qué es «faltan»:** los docentes con carga en la versión publicada vigente sin acuse de esa versión, tengan o no cuenta en el sistema.
- **La bitácora:** el acuse es un cambio y se registra (RF-44); el seguimiento es una consulta y no.
- **La notificación:** el acuse no notifica a nadie; la publicación ya lleva al docente a «Mi distributivo» (F21-H01), donde verá el acuse pendiente.
- **Sin recordatorios:** el sistema no recuerda a los pendientes que acusen; el seguimiento dice quiénes son.
- **Datos ficticios:** las identificaciones y los nombres de la demo son ficticios (principio IX).
- **Fuera de alcance:**
  - la aprobación o el rechazo del distributivo por el docente (C-06);
  - deshacer un acuse;
  - los recordatorios y el aviso por correo (V-09);
  - exportar el seguimiento a PDF o CSV;
  - el seguimiento de versiones anteriores, salvo la indicación de la última versión anterior que acusó cada docente;
  - los acuses en el tablero del periodo (F02).
