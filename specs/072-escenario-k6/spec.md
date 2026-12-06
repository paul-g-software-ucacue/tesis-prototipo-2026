# Feature Specification: El escenario de carga del cierre de ola

**Feature Branch**: `072-escenario-k6`

**Created**: 2026-12-06

**Status**: Draft

**Input**: pedido del autor del 2026-12-06, después de cerrar el MVP con el tag `ola-4`: «empieza por el k6». Hoy ningún cierre de ola mide la carga: el cierre busca el escenario de la ola y, como no existe, lo omite con un aviso (pasó en `ola-0` y en `ola-4`).

**Requerimientos que cubre**: RNF-REN-01 (la validación de una asignación en menos de 1 s; la importación de un CSV de 1.000 docentes en menos de 60 s) y RNF-REN-02 (al menos 50 usuarios concurrentes en el pico de inicio de periodo).

**Decisiones que aplica**: D-15 (medir y fijar la meta con lo medido), D-19 (un solo escenario de carga en el MVP), D-27 (ZAP y la carga al cerrar cada ola), el punto 4 de la decisión de B00-H08 (el cierre corre contra el sistema que levanta el propio runner, sin URL pública) y R-19 (los límites de memoria del perfil consolidado).

**Personas**: el autor, que necesita la evidencia de rendimiento para la tesis; indirectamente, los Coordinadores de carrera, el Vicerrector y el Responsable de consolidación, cuyas acciones se simulan.

## Clarifications

### Session 2026-12-06

- Q: Si el escenario no cumple una meta, ¿qué pasa con el cierre de ola? → A: El informe la marca como no cumplida y la release se publica igual; el cierre no falla por rendimiento (D-15: medir primero y fijar la meta con lo medido).
- Q: ¿Qué tasa de errores acepta el pico? → A: Menos del 1 % de las peticiones. Un error es una respuesta 5xx o un tiempo agotado; los avisos de reglas y los 4xx esperados no cuentan.
- Q: ¿La importación de 1.000 docentes entra en el mismo escenario? → A: Sí, como un paso medido antes del pico, con un archivo de 1.000 docentes ficticios; sigue siendo un solo escenario (D-19) y cubre RNF-REN-01 entero.
- Q: ¿Cómo se acerca la medición a la VM objetivo (2 vCPU y 4 GB)? → A: En el runner, con los límites de memoria del perfil (R-19) y el sistema limitado a 2 CPU en total; el generador de la carga queda fuera de ese límite. El informe lo dice. **Corregido por D-136:** el equipo de despliegue es de 4 núcleos y 8 GiB (D-36), así que la medición usa 4 CPU; con 2 CPU queda como historia en evidencia.md.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Medir el pico de inicio de periodo en cada cierre de ola (Priority: P1)

Como autor, al cerrar una ola quiero que el cierre simule el pico de inicio de periodo, con al menos 50 usuarios a la vez sobre un distributivo con los datos de prueba, y que deje en la evidencia de la ola cuánto tardaron las respuestas y cuántas fallaron, para demostrar RNF-REN-02 y la parte en línea de RNF-REN-01.

**Why this priority**: es la única evidencia que falta de dos requisitos no funcionales del MVP; sin ella, la tesis no puede afirmar que el sistema soporta su pico.

**Independent Test**: lanzar el cierre a mano sobre `main`: el sistema arranca vacío, se puebla con los datos de prueba, los usuarios simulados trabajan durante el tiempo fijado y la evidencia trae el informe con los tiempos y los errores.

**Acceptance Scenarios**:

1. **Given** el sistema recién levantado y vacío, **When** corre el cierre, **Then** primero se cargan los datos de prueba (las 10 cargas, el periodo 2026-I con su normativa y el distributivo) y solo después empieza la medición.
2. **Given** el sistema poblado, **When** se simula el pico, **Then** al menos 50 usuarios trabajan a la vez durante un tramo sostenido, con una mezcla de lo que hace cada rol al inicio del periodo: los Coordinadores ven las sugerencias y proponen docentes (cada propuesta se valida en línea), consultan los totales del docente; el Vicerrector y el Responsable consultan el panel, el estado del periodo y el tablero.
3. **Given** la medición terminada, **When** se mira la evidencia de la ola, **Then** el informe dice, por tipo de acción, el percentil 95 de los tiempos, la tasa de errores y el número de usuarios simultáneos alcanzado.
4. **Given** las metas de RNF-REN-01 y RNF-REN-02, **When** el percentil 95 de la validación de una asignación pasa de 1 s o la tasa de errores pasa del umbral, **Then** el informe lo marca como no cumplido; el cierre no falla por eso y la evidencia se publica igual.

---

### User Story 2 - Medir la importación de 1.000 docentes (Priority: P2)

Como autor, quiero medir en el mismo cierre, como un paso antes del pico, cuánto tarda la importación de un archivo de docentes con 1.000 filas, desde que se sube hasta que queda confirmado, para demostrar la otra parte de RNF-REN-01.

**Why this priority**: completa RNF-REN-01, pero no depende del pico y los datos de prueba tienen pocos docentes: necesita un archivo ficticio más grande.

**Independent Test**: con el sistema poblado, subir y confirmar el archivo de 1.000 docentes ficticios y ver en el informe el tiempo total frente a los 60 s.

**Acceptance Scenarios**:

1. **Given** el archivo de 1.000 docentes ficticios, válido, **When** se sube, se valida y se confirma, **Then** el informe da el tiempo total de esos pasos frente a la meta de 60 s.
2. **Given** la importación medida, **When** sigue el pico, **Then** los usuarios simulados trabajan con los 1.047 docentes (los 47 de prueba y los 1.000 importados), la escala de RNF-REN-01.

---

### Edge Cases

- **Un paso de la carga de datos falla** (un archivo rechazado, un evento que no llega a tiempo): no se mide nada, el cierre dice qué paso falló y la evidencia lo registra; no se publica una medición sobre datos incompletos.
- **Dos usuarios simulados proponen para la misma asignatura-paralelo**: es una situación real del pico; la respuesta esperada (el reemplazo de la propuesta o el aviso de la regla) cuenta como éxito, no como error.
- **Una regla dura impide la propuesta**: el aviso de la regla es una respuesta correcta y rápida, y cuenta como éxito; solo un error del servidor o un tiempo agotado cuenta como error.
- **El runner es más grande que el equipo objetivo** (2 vCPU y 4 GB, RNF-POR-02): durante la medición el sistema corre con los límites de memoria del perfil consolidado (R-19) y con 2 CPU en total; el generador de la carga queda fuera de ese límite, y el informe dice en qué máquina corrió y con qué límites.
- **Una ola sin escenario propio**: el cierre usa el mismo escenario para cualquier ola, desde que el MVP está completo.
- **Los secretos**: el sistema del runner usa solo los valores ficticios del ejemplo; el informe no muestra claves ni tokens.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El cierre de ola DEBE correr el escenario de carga en cada cierre, sin omitirlo, contra el sistema que levanta el propio runner.
- **FR-002**: Antes de medir, el cierre DEBE poblar el sistema vacío con los datos de prueba ficticios: las 10 cargas confirmadas, el periodo 2026-I con su normativa, la carrera del coordinador y el distributivo creado. Si un paso falla, NO DEBE medir.
- **FR-003**: El escenario DEBE simular al menos 50 usuarios simultáneos durante un tramo sostenido, con la mezcla de acciones del inicio de periodo del escenario 2 de la historia 1, cada usuario con su sesión y su rol.
- **FR-004**: El escenario DEBE medir, por tipo de acción, el percentil 95 de los tiempos y la tasa de errores, y el número máximo de usuarios simultáneos alcanzado. Un error es una respuesta 5xx o un tiempo agotado; los avisos de reglas y las demás respuestas 4xx esperadas no cuentan.
- **FR-005**: El escenario DEBE comparar la validación de una asignación con la meta de 1 s (percentil 95), la importación con la de 60 s y la tasa de errores con su umbral (menos del 1 % de las peticiones), y marcar cada una como cumplida o no cumplida. Una meta no cumplida NO DEBE hacer fallar el cierre ni impedir la publicación de la evidencia.
- **FR-006**: El escenario DEBE medir, como un paso antes del pico y dentro del mismo escenario (D-19), una importación de 1.000 docentes ficticios, desde la subida hasta la confirmación, frente a la meta de 60 s.
- **FR-007**: El informe DEBE quedar en la evidencia de la ola (la release), legible sin herramientas especiales, con la máquina en la que corrió y los límites que tenía.
- **FR-008**: El escenario NO DEBE usar datos personales reales ni secretos reales (RNF-SEG-06, principio IX): solo los datos de prueba ficticios y los valores del ejemplo.
- **FR-009**: El escenario DEBE poder correrse a mano, fuera del cierre, sobre un perfil local aislado, con el mismo resultado de forma.
- **FR-010**: Durante la medición, el sistema DEBE correr con los límites de memoria del perfil consolidado (R-19) y con 4 CPU en total, como el equipo de despliegue (D-36, D-136); el generador de la carga NO DEBE compartir esas CPU si la máquina tiene más.

### Key Entities

- **Escenario de carga**: los usuarios simulados, su mezcla de acciones, la duración del tramo sostenido y las metas.
- **Resultado de la medición**: por tipo de acción, el percentil 95, la tasa de errores y el número de peticiones; el pico de usuarios; el tiempo de la importación; cumplido o no frente a cada meta; la máquina y sus límites.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El próximo cierre de ola trae en su evidencia el informe de carga, en lugar del aviso de que se omitió.
- **SC-002**: El informe muestra al menos 50 usuarios simultáneos durante el tramo sostenido.
- **SC-003**: El informe da el percentil 95 de la validación de una asignación y dice si está por debajo de 1 s.
- **SC-004**: El informe da el tiempo de la importación de 1.000 docentes y dice si está por debajo de 60 s.
- **SC-005**: El informe dice, para cada meta, si se cumplió; una meta no cumplida no deja la ola sin evidencia.
- **SC-006**: El escenario completo, con la carga de datos, cabe en el tiempo del cierre (150 min) junto con ZAP.

## Assumptions

- Un solo escenario sirve para todos los cierres a partir de la ola 4 (D-19); no hay un escenario distinto por ola.
- La meta de errores (menos del 1 %), que la ERS no fija, se ajusta con lo medido (D-15).
- La duración del tramo sostenido es de unos minutos, suficiente para estabilizar los tiempos sin alargar demasiado el cierre.
- El runner del cierre es más grande que el equipo objetivo; con el sistema limitado a 2 CPU y a la memoria de R-19, la medición se acerca a la VM objetivo sin ser idéntica (disco y red son los del runner), y la evidencia lo dice.
- Los usuarios simulados usan las cuentas de demostración del perfil (con la clave ficticia del ejemplo); varios usuarios simulados pueden compartir una cuenta.
- Las 50 conexiones simultáneas son de usuarios activos, no de pestañas abiertas sin uso.
