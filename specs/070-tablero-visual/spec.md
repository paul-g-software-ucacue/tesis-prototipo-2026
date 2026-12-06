# Feature Specification: Tablero visual del distributivo

**Feature Branch**: `070-tablero-visual`

**Created**: 2026-12-05

**Status**: Draft

**Input**: User description: "Tablero visual del distributivo (RF-49, que hoy está en W): una pestaña «Tablero» en el Dashboard, de estilo Grafana o Google, con gráficos y filtros dinámicos por periodo, carrera y unidad. Primera versión con cuatro bloques: etapas y aprobaciones, avance por carrera, carga docente y comparación entre periodos."

**Origen**: pedido del autor del 2026-12-05, después de desplegar F02-H03 (#311). No tiene issue todavía. Servicio 09-dashboard. Persona: Vicerrector académico. Se apoya en lo que ya existe y está terminado:
- F02-H03 (#34): el estado de un periodo;
- F12 (el flujo por etapas, con sus transiciones y plazos, D-114);
- F14 (la cadena de firmas, D-110);
- F10-H01 (el panel de inconsistencias);
- la carga horaria de cada docente y la política de carga por dedicación (los totales del docente y las reglas duras).

**Requerimientos que cubre**:
- **RF-49:** «El sistema debe ofrecer un tablero con gráficos de barras y pastel y filtros dinámicos.» Criterio de la ERS: «Los gráficos se recalculan al aplicar filtros.» Hoy tiene prioridad **W** (D-01) y la ERS lo deja como trabajo futuro (sección 8.5).
- **D-17:** el Dashboard del prototipo en su versión mínima, el estado del periodo. Esta feature la amplía.
- **RF-50** (el mapa de calor de la carga horaria por docente y por unidad, W) **no** entra. La carga docente de esta feature usa barras y listas, no un mapa de calor.

**Requisito previo de gobernanza (bloquea el plan)**: el principio X de la constitución dice que los RF W no se construyen y que toda funcionalidad nueva requiere una decisión registrada y su estimación. Antes de `/speckit-plan` hace falta **D-131**, aprobada por el autor, que:
- pase RF-49 de W a Must para el prototipo, con su estimación en horas y de dónde salen (la holgura de la ola 4 u otra fuente);
- revise D-17: el Dashboard del prototipo es el estado del periodo más este tablero;
- deje RF-50 en W.

**Decisiones que aplica**: D-16 (quién lee qué), D-114 (las etapas activas y sus plazos), D-110 (la cadena de firmas), MD-07 y D-127 (las inconsistencias abiertas son las duras más las blandas sin justificar), D-106 (el rechazo en firma y la versión nueva), D-113 (la reforma) y D-130 (el Dashboard lee de los dueños y no guarda nada).

**Principios de la constitución**: II, III, IV, V, VIII, IX, X (con D-131), XIII y XIV.

**Punto de partida.** «Estado del periodo» (F02-H03) responde en qué va un periodo, con texto y números. No muestra:
- cómo llegó el periodo a su etapa: quién envió, devolvió, aprobó o firmó y cuándo;
- qué carreras van atrasadas o concentran las inconsistencias, en un gráfico;
- cómo está repartida la carga docente;
- cómo se compara un periodo con los anteriores.

Esta feature agrega una pestaña «Tablero» junto a «Estado del periodo», con gráficos de barras, de pastel y una línea de tiempo, y con filtros por periodo, carrera y unidad que recalculan todo. Es de solo lectura: no cambia nada del distributivo ni de su flujo.

## Clarifications

### Session 2026-12-05

- Q: ¿Quién abre el tablero y con qué alcance? → A: Solo los seis roles que leen el distributivo de toda la institución, como «Estado del periodo». El Coordinador y el Gestor no lo ven; no hay recorte por carrera o unidad según el rol.
- Q: ¿La disposición es fija o la configura cada usuario? → A: Fija, como un informe: los cuatro bloques en el mismo orden, con filtros. No se guardan preferencias por usuario.
- Q: ¿Cómo se muestra el recorrido de aprobaciones de un periodo? → A: Una línea de tiempo por etapas del distributivo y, al abrir una etapa, un árbol con su detalle: en el borrador, cada carrera con sus envíos y devoluciones; en firma, cada paso con su firmante.
- Q: ¿El tablero se entrega en una sola historia o en varias? → A: En cuatro historias, en orden, bajo un issue épico, con un PR y un despliegue cada una: (1) la pestaña, los filtros y «Etapas y aprobaciones»; (2) «Avance por carrera»; (3) «Carga docente»; (4) «Comparación entre periodos». Esta especificación es la de la feature; cada historia se planifica e implementa aparte.
- Q: En «Carga docente», ¿a qué carrera se cuentan las horas de cada docente? → A: Las horas de clase, a la carrera de cada asignatura; las actividades no lectivas, a la carrera base del docente. Cada hora cuenta una sola vez.
- Q: ¿El filtro de carrera debe cambiar las métricas, y qué más se muestra? (revisión de la historia 1, D-133) → A: Sí. La historia 2 entra en el mismo PR que la 1, con los parciales por estado y las inconsistencias por carrera, y además los envíos acumulados en el tiempo, la puntualidad de cada carrera y sus devoluciones, calculados del recorrido. El tablero usa un estilo macOS: fondo blanco, letra del sistema, filtros centrados. Esto reemplaza, para las historias 1 y 2, la respuesta de «un PR por historia».

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver el recorrido de un periodo por sus etapas (Priority: P1)

Como Vicerrector académico, abro el tablero, elijo un periodo y veo en una línea de tiempo por qué etapas pasó su distributivo, cuánto tiempo estuvo en cada una contra su plazo, y quién envió, devolvió, aprobó, rechazó o firmó en cada paso y cuándo, para saber dónde se atrasó el proceso.

**Why this priority**: es lo que hoy no se ve en ninguna pantalla sin abrir el historial del flujo, y es la pregunta que el Vicerrector hace en cada reunión: «¿dónde se trabó?».

**Independent Test**: con un periodo que pasó por BORRADOR_CARRERA, EN_CONSOLIDACION, EN_REVISION_VRA (con una devolución a consolidación) y CONGELADO_EN_FIRMA con F1 firmada, abrir el tablero con `vicerrectorado.demo`: la línea de tiempo muestra cada etapa con su entrada, su salida y su plazo; la devolución, con quién y cuándo; y la firma F1, con el firmante y la fecha.

**Acceptance Scenarios**:

1. **Given** un periodo con su distributivo en CONGELADO_EN_FIRMA, **When** el Vicerrector lo elige en el tablero, **Then** ve cada etapa por la que pasó, en orden, con su fecha de entrada y de salida, los días que estuvo y si cumplió el plazo de esa etapa, dicho con texto («A tiempo», «Vencida por N días»).
2. **Given** ese periodo, **When** abre la etapa del borrador de las carreras, **Then** ve un árbol con una rama por carrera y, en cada una, sus envíos y devoluciones del parcial, con quién (rol y nombre), cuándo y, en una devolución, su observación.
3. **Given** ese periodo, **When** abre la etapa de firma, **Then** ve una rama por paso de la cadena: F1 firmada, con su firmante y la fecha; F2 en turno y F3 pendiente.
4. **Given** un distributivo con un rechazo en firma y una versión nueva (D-106), **When** se ve la línea de tiempo, **Then** se distinguen la versión anulada y la nueva, y las firmas de la anulada se muestran como anuladas.
5. **Given** un distributivo en reforma (D-113), **When** se ve la línea de tiempo, **Then** la reforma aparece como un tramo nuevo después de la publicación, y se dice que la versión publicada sigue vigente.
6. **Given** un periodo sin distributivo, **When** se elige, **Then** el tablero lo dice y no muestra una línea de tiempo vacía.

---

### User Story 2 - Ver el avance de cada carrera (Priority: P2)

Como Vicerrector académico, veo en un gráfico cuántas carreras tienen su parcial enviado, devuelto o en elaboración, y en otro cuántas inconsistencias duras y blandas abiertas tiene cada carrera, para saber a qué coordinación llamar.

**Why this priority**: convierte los totales de «Estado del periodo» en una comparación entre carreras, que es donde se ve quién va atrasado.

**Independent Test**: con un periodo en BORRADOR_CARRERA con dos carreras enviadas, una devuelta y una en elaboración, y con inconsistencias abiertas en dos de ellas, abrir el tablero: el gráfico de estados dice 2, 1 y 1, y el de inconsistencias muestra una barra por carrera con sus duras y sus blandas, iguales al panel de inconsistencias.

**Acceptance Scenarios**:

1. **Given** un periodo con parciales en los tres estados, **When** se abre el tablero, **Then** un gráfico de pastel (o de barras) muestra cuántas carreras hay en cada estado, con el número y el porcentaje escritos, y al elegir un estado se listan sus carreras por nombre.
2. **Given** inconsistencias abiertas en la versión vigente, **When** se abre el tablero, **Then** un gráfico de barras muestra, por carrera, las duras y las blandas sin justificar, ordenadas de la que tiene más a la que tiene menos, y la suma de todas las barras es igual al total del panel de inconsistencias.
3. **Given** el filtro de unidad, **When** el usuario elige una unidad, **Then** los dos gráficos se recalculan solo con las carreras de esa unidad.
4. **Given** las inconsistencias que no son de una carrera (por ejemplo, las de un docente con clases en varias), **When** se muestran, **Then** van en una barra aparte, «Sin carrera», y no se reparten.

---

### User Story 3 - Ver cómo está repartida la carga docente (Priority: P3)

Como Vicerrector académico, veo las horas asignadas por carrera y por dedicación, y la lista de docentes que están por encima o por debajo de lo que pide la política de carga horaria del periodo, para corregir el reparto antes de aprobar.

**Why this priority**: es la medida que más discute el OCS al aprobar, pero depende de que el distributivo ya tenga propuestas; por eso va después de las etapas y del avance.

**Independent Test**: con un periodo cuyo distributivo tiene propuestas guardadas, con un docente a tiempo completo por debajo de su mínimo y otro por encima de su máximo, abrir el tablero: las barras dan las horas por carrera y por dedicación, y la lista muestra a esos dos docentes con sus horas, su dedicación y cuánto les falta o les sobra, igual que en los totales del docente.

**Acceptance Scenarios**:

1. **Given** un distributivo con propuestas, **When** se abre el bloque de carga docente, **Then** un gráfico de barras muestra las horas asignadas por carrera, separadas en horas de clase (por la carrera de la asignatura) y actividades no lectivas (por la carrera base del docente), y otro el número de docentes y sus horas por dedicación (tiempo completo, medio tiempo y tiempo parcial).
2. **Given** la política de carga horaria del periodo, **When** un docente tiene menos horas que el mínimo de su dedicación o más que el máximo, **Then** aparece en la lista «Fuera de la política», con su nombre, su dedicación, sus horas y la diferencia, dicha con texto («Faltan 4 h», «Sobran 2 h»).
3. **Given** el filtro de carrera, **When** el usuario elige una carrera, **Then** las barras y la lista se recalculan con los docentes que tienen clases en esa carrera o la tienen como carrera base, y cada docente sigue mostrando su carga total en el periodo.
4. **Given** un distributivo sin propuestas, **When** se abre el bloque, **Then** dice que todavía no hay carga asignada, en lugar de mostrar barras en cero.

---

### User Story 4 - Comparar periodos (Priority: P4)

Como Vicerrector académico, elijo varios periodos y veo lado a lado sus números principales, para saber si este periodo va mejor o peor que los anteriores.

**Why this priority**: necesita al menos dos periodos con distributivo; en la demo hoy hay uno, así que aporta menos al principio.

**Independent Test**: con dos periodos con distributivo, elegir los dos en el tablero: una tabla y un gráfico de barras agrupadas muestran, de cada uno, los días que tardó o lleva en cada etapa, las carreras por estado del parcial, las inconsistencias abiertas y las horas asignadas por dedicación.

**Acceptance Scenarios**:

1. **Given** dos o más periodos con distributivo, **When** el usuario los elige, **Then** ve sus números lado a lado, en el mismo orden y con la misma escala, con el nombre de cada periodo.
2. **Given** un periodo elegido sin distributivo, **When** se compara, **Then** su columna dice «Sin distributivo» y no muestra ceros.
3. **Given** más periodos de los que caben en la comparación, **When** el usuario intenta agregar otro, **Then** el tablero le dice cuál es el máximo y no lo agrega.

---

### User Story 5 - Filtrar y leer el tablero con cualquier medio (Priority: P1)

Como cualquier usuario con acceso, filtro por periodo, carrera y unidad, y cada gráfico se recalcula; y puedo leer cada gráfico como una tabla, con el teclado y con un lector de pantalla.

**Why this priority**: es el criterio de RF-49 («los gráficos se recalculan al aplicar filtros») y la condición para que el tablero sea accesible; va con la primera historia.

**Independent Test**: en el tablero, elegir una unidad y después una carrera: todos los bloques cambian; con el teclado, abrir la tabla de cada gráfico y leer sus valores; la revisión automática de accesibilidad, sin fallas.

**Acceptance Scenarios**:

1. **Given** el tablero abierto, **When** el usuario cambia el periodo, la unidad o la carrera, **Then** todos los bloques se recalculan con ese filtro y los filtros aplicados se ven arriba, con una forma de quitarlos.
2. **Given** cualquier gráfico, **When** el usuario pide verlo como tabla, **Then** ve los mismos valores en una tabla con sus encabezados; ningún dato se dice solo con color.
3. **Given** un enlace con los filtros puestos, **When** otro usuario con acceso lo abre, **Then** ve el tablero con esos mismos filtros.
4. **Given** el tablero, **When** pasa el tiempo, **Then** dice a qué hora se consultaron los datos y tiene «Actualizar», como «Estado del periodo».

### Edge Cases

- **Un proceso que no responde.** Si no se pueden leer los datos de un bloque, ese bloque dice que no se pudo cargar y los demás se muestran; nunca se dibujan ceros (como en F02-H03).
- **Un periodo sin distributivo** o **un distributivo sin propuestas**: el bloque lo dice con texto, sin gráficos vacíos.
- **Un filtro que deja todo vacío** (una carrera sin oferta en el periodo): el tablero dice que no hay datos con esos filtros y ofrece quitarlos.
- **Una carrera o unidad inactiva** que tuvo distributivo en un periodo anterior: aparece en ese periodo con su nombre y la marca «inactiva».
- **El rechazo en firma (D-106) y la reforma (D-113)**: la línea de tiempo muestra la versión anulada y la nueva, y el tramo de la reforma; la carga y las inconsistencias son las de la versión vigente.
- **Muchas carreras**: con más carreras de las que caben a lo ancho, los gráficos por carrera se pueden recorrer y siguen ordenados; la tabla las muestra todas.
- **Un docente con clases en varias carreras**: cuenta una sola vez en los totales por dedicación; en cada carrera, con sus horas de clase de esa carrera, y sus actividades no lectivas solo en su carrera base.
- **Datos que cambian mientras se mira**: el tablero muestra lo que había al consultar, con la hora; para ver cambios, «Actualizar».
- **Una pantalla angosta**: los bloques se apilan en una columna y cada gráfico conserva su tabla.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El Dashboard DEBE ofrecer una pestaña «Tablero» junto a «Estado del periodo», de solo lectura, con filtros por periodo, unidad y carrera. Por omisión elige el mismo periodo que «Estado del periodo» y ninguna unidad ni carrera.
- **FR-002**: Cada vez que cambia un filtro, el tablero DEBE recalcular todos sus bloques con ese filtro (RF-49) y mostrar los filtros aplicados, con una forma de quitar cada uno.
- **FR-003**: El bloque «Etapas y aprobaciones» DEBE mostrar, del periodo elegido, una línea de tiempo con cada etapa por la que pasó el distributivo (fecha de entrada, de salida o «en curso», días y su plazo, D-114). Al abrir una etapa, DEBE mostrar un árbol con su detalle:
  - en el borrador de las carreras, una rama por carrera con sus envíos y devoluciones del parcial;
  - en firma, una rama por paso de la cadena (F1, F2, F3…) con su firmante y su estado;
  - en las demás, los pasos de etapa, la devolución desde la revisión, la aprobación, el rechazo en firma, la publicación y la reforma.
  Cada evento dice quién (rol y nombre), cuándo y, si la tiene, la observación. Las etapas se pueden abrir y cerrar con el teclado.
- **FR-004**: La línea de tiempo DEBE distinguir las versiones del distributivo: las firmas de una versión anulada se muestran como anuladas (D-106), y la reforma como un tramo aparte (D-113).
- **FR-005**: El bloque «Avance por carrera» DEBE mostrar cuántas carreras tienen su parcial en cada estado (en elaboración, enviado, devuelto), con número y porcentaje, y la lista de carreras de cada estado; y, por carrera, las inconsistencias duras y blandas sin justificar de la versión vigente, evaluadas como el panel de inconsistencias (MD-07, D-127), con las que no son de una carrera en «Sin carrera».
- **FR-005a** (D-133): El bloque «Avance por carrera» DEBE mostrar también, del recorrido, los parciales enviados acumulados por día frente a la fecha límite del borrador; la puntualidad de cada carrera (días antes o después de esa fecha, o sin enviar) en un histograma; y cuántas devoluciones tuvo cada carrera, con su observación. Los indicadores de arriba DEBEN cambiar con la unidad y la carrera.
- **FR-005b** (D-133): para quien tiene el permiso del tablero, la pantalla de inicio es el tablero; los demás roles siguen viendo su saludo, sus roles y sus funciones.
- **FR-006**: El bloque «Carga docente» DEBE mostrar, de la versión vigente, las horas asignadas por carrera y por dedicación (número de docentes y horas), y la lista de docentes fuera de la política de carga horaria del periodo, con su nombre, su dedicación, sus horas y la diferencia con el mínimo o el máximo. Por carrera, las horas de clase cuentan en la carrera de cada asignatura y las actividades no lectivas en la carrera base del docente; cada hora cuenta una sola vez, así que la suma de las carreras es el total del periodo.
- **FR-007**: El bloque «Comparación entre periodos» DEBE mostrar lado a lado, para los periodos elegidos (de 2 a 4), los días en cada etapa, las carreras por estado del parcial, las inconsistencias abiertas y las horas por dedicación.
- **FR-008**: Los números del tablero DEBEN coincidir con los de sus pantallas de origen: el flujo del distributivo, el documento firmable, el panel de inconsistencias, los totales del docente y «Estado del periodo».
- **FR-009**: Cada gráfico DEBE poder leerse como tabla con los mismos valores; los estados y los valores DEBEN decirse con texto o con número, no solo con color; y el tablero DEBE poder usarse completo con el teclado y con un lector de pantalla.
- **FR-010**: Si un bloque no se puede leer, el tablero DEBE mostrar los demás y, en ese bloque, un aviso de que no se pudo cargar; nunca DEBE dibujar ceros que no son.
- **FR-011**: El tablero DEBE decir a qué hora se consultaron los datos y permitir actualizarlos sin recargar la página.
- **FR-012**: Los filtros DEBEN quedar en la dirección de la página, para que un enlace abra el tablero con los mismos filtros, siempre dentro de lo que el usuario puede leer.
- **FR-013**: El tablero NO DEBE cambiar nada ni dejar entradas en la bitácora; solo enlaza a las pantallas de origen, y solo a las que el usuario puede abrir.
- **FR-014**: El tablero DEBE estar disponible solo para los roles que leen el distributivo de toda la institución en la matriz D-16, los mismos de «Estado del periodo»: Administrador, Responsable de consolidación, Vicerrector, Rector, Miembro del OCS y Secretaría General. Quien tiene ese permiso solo sobre lo propio (el Coordinador de carrera) o no lo tiene (Gestor de unidad, Operador de datos, Docente) no ve la pestaña y, si entra por la dirección, ve el aviso de permiso.
- **FR-015**: La disposición del tablero DEBE ser fija, como un informe: los cuatro bloques siempre en el mismo orden (etapas y aprobaciones, avance por carrera, carga docente y comparación entre periodos), con los filtros arriba. El usuario no mueve, oculta ni redimensiona paneles, y el tablero no guarda preferencias.

### Key Entities

- **Tablero**: la vista de lectura con sus filtros (periodo, unidad, carrera, periodos a comparar) y la hora de la consulta. No se guarda.
- **Tramo de etapa**: una etapa por la que pasó el distributivo de un periodo, con su entrada, su salida o «en curso», sus días, su plazo y si se cumplió.
- **Rama del árbol**: el detalle de una etapa: una carrera con sus eventos del parcial, o un paso de la cadena de firmas con su firmante y su estado.
- **Evento del recorrido**: un envío, una devolución, un paso de etapa, una aprobación, un rechazo, una firma, una publicación o una reforma, con quién, cuándo, en qué versión y, si la tiene, la observación.
- **Avance de carrera**: el estado del parcial de una carrera y sus inconsistencias duras y blandas abiertas.
- **Carga por grupo**: las horas y el número de docentes de una carrera o de una dedicación.
- **Docente fuera de la política**: un docente con sus horas, su dedicación y la diferencia con el mínimo o el máximo de la política del periodo.
- **Resumen de periodo**: los números de un periodo que se comparan con otros.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El Vicerrector dice en qué etapa se atrasó un periodo, y quién tenía que actuar, en menos de 1 minuto desde que abre el tablero, sin abrir otra pantalla.
- **SC-002**: El Vicerrector nombra las tres carreras con más inconsistencias abiertas, y los docentes fuera de la política, en menos de 1 minuto.
- **SC-003**: Al cambiar un filtro, todos los bloques muestran los datos nuevos en menos de 2 segundos con los datos de la demo.
- **SC-004**: Los números del tablero coinciden con los de sus pantallas de origen en el 100 % de los casos probados.
- **SC-005**: El 100 % de los roles sin acceso no ven la pestaña y reciben el aviso de permiso al entrar por la dirección; los que tienen acceso la abren.
- **SC-006**: El tablero, sus filtros y las tablas de cada gráfico no tienen fallas de accesibilidad WCAG 2.1 AA en la revisión automática, y cada gráfico se puede leer completo como tabla con el teclado.
- **SC-007**: Con un proceso detenido, el tablero se abre igual y muestra el aviso solo en los bloques afectados.

## Assumptions

- **D-131 se aprueba antes del plan.** Sin ella, esta especificación no se planifica (principio X).
- **Es una ampliación del Dashboard**, en la misma línea de D-130: el Dashboard lee de los dueños en el momento y no guarda copias ni históricos propios. Si leer en el momento no alcanza para SC-003, el plan lo dirá y propondrá otra cosa en una decisión.
- **La versión que cuenta** para el avance, las inconsistencias y la carga es la versión vigente del distributivo de cada periodo, como en «Estado del periodo».
- **La política de carga** es la que el periodo tiene asignada (normativa del periodo); los mínimos y máximos por dedicación salen de ella, no del tablero.
- **«Fuera de la política»** es lo mismo que marcan las reglas duras de carga horaria del panel de inconsistencias: horas de clase por debajo del mínimo o por encima del máximo de su perfil, u horas totales distintas de su dedicación. El tablero no tiene una regla propia; si el panel cambia, el tablero cambia con él.
- **Los nombres de los docentes** se muestran a quien ya puede leer el distributivo, como en los reportes (D-16). En la demo los datos son ficticios (RNF-SEG-06).
- **La comparación** admite de 2 a 4 periodos, que es lo que cabe a lo ancho sin perder la lectura.
- **Los filtros de unidad y carrera** usan la estructura orgánica y las carreras de Académico, incluidas las inactivas que tuvieron distributivo.
- **Las exportaciones** (PDF, CSV, imagen) de los gráficos no entran; los reportes ya existen en Reporting (F20).
- **Las alertas, los umbrales configurables y la actualización automática** no entran: el tablero se actualiza al abrirlo, al cambiar un filtro o con «Actualizar».
- **El mapa de calor (RF-50)** sigue en W.
- **Se entrega en cuatro historias**, bajo un issue épico, cada una con su plan, sus tareas, su PR y su despliegue:
  1. la pestaña «Tablero», los filtros, la lectura como tabla, la hora y «Actualizar» (User Story 5) y «Etapas y aprobaciones» (User Story 1);
  2. «Avance por carrera» (User Story 2);
  3. «Carga docente» (User Story 3);
  4. «Comparación entre periodos» (User Story 4).
  Cada historia deja el tablero usable con lo que ya tiene; los bloques que faltan no se muestran.
