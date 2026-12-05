# Feature Specification: Ver el estado del periodo

**Feature Branch**: `069-estado-periodo`

**Created**: 2026-12-05

**Status**: Draft

**Input**: User description: "F02-H03."

**Origen**: issue #34 · historia (`tipo:historia`, prioridad must, `modulo:09-dashboard`) · feature F02 (Abrir el periodo con plazos y ver el tablero de preparación, #4) · milestone «Ola 4 · Publicado» · Ola del secuenciador: Incremento 1 · servicio 09-dashboard · tamaño M · persona: Vicerrector académico. Depende de F12-H02 (#57, el avance por etapas), F14-H03 (#64, la cadena de firmas) y F10-H01 (#53, el panel de inconsistencias). Las tres están terminadas. Las otras historias de F02, F02-H01 (#32) y F02-H02 (#33), están terminadas; esta es la última de F02 y de la ola 4.

**Historia (tal como está en el issue)**: Como Vicerrector académico, quiero ver en una pantalla los distributivos por estado, las firmas pendientes y las inconsistencias abiertas, para seguir el periodo sin preguntar a cada responsable.

**Criterio de aceptación del issue**: «Dado un periodo con un distributivo en CONGELADO_EN_FIRMA, con F1 aceptada, cuando abro la vista del estado del periodo, entonces veo el estado del distributivo, que F2 y F3 están pendientes y cuántas inconsistencias están abiertas.»

**Requerimientos que cubre**:
- **D-17:** el servicio Dashboard en su versión mínima: «una vista del estado del periodo: distributivos por estado, firmas pendientes e inconsistencias abiertas». Los gráficos con filtros (RF-49) y el mapa de calor (RF-50) son «Won't» y quedan como trabajo futuro (ERS, sección 8.5).
- **Glosario:** «Estado del periodo: vista con los distributivos por estado, las firmas pendientes y las inconsistencias abiertas (D-17)». No es el tablero de preparación (RF-56, F02-H02), que es de las cargas.
- **Riesgos R-08 y H-06 del Lean Inception:** si los usuarios no entran, el flujo se detiene sin que nadie lo note; un firmante sin certificado deja el proceso en CONGELADO_EN_FIRMA, y el Dashboard lo muestra como firma pendiente.

**Decisiones que aplica**:
- **D-17:** el alcance mínimo del Dashboard.
- **D-16:** quién lee el distributivo de toda la institución.
- **D-114:** el plazo de la etapa actual y las etapas activas de la configuración del distributivo.
- **D-110:** la cadena de firmas con el estado de cada paso, que trae la consulta del documento firmable.
- **MD-07 y D-127:** las inconsistencias abiertas son las duras más las blandas sin justificar.

**Principios de la constitución**: II, III, IV, V, VIII, IX, XIII y XIV.

**Punto de partida.** Hoy cada dato está en su pantalla y en su proceso:
- **La etapa del distributivo y su plazo:** en la tarjeta del flujo de «Consolidado del periodo».
- **La cadena de firmas:** en «Firmas pendientes», solo para quien firma.
- **Las inconsistencias abiertas:** en el panel de inconsistencias.
- **El estado de cada parcial de carrera:** en el consolidado.

El Vicerrector tiene que abrir tres o cuatro pantallas, o preguntar, para saber en qué va el periodo. El módulo Dashboard existe desde la ola 0, pero solo con su esquema vacío.

Esta historia agrega una sola pantalla de lectura, «Estado del periodo», que reúne esos datos para el periodo elegido. No cambia nada del distributivo ni de su flujo.

## Clarifications

### Session 2026-12-05

- Q: ¿«Distributivos por estado» es la vista de un periodo o una tabla de todos los periodos? → A: La vista de un periodo, con un selector: la etapa de su distributivo, el estado del parcial de cada carrera, las firmas y las inconsistencias. No hay tabla de todos los periodos.
- Q: ¿El Rector, los miembros del OCS y Secretaría general ven cuántas inconsistencias hay abiertas, aunque no pueden abrir el panel? → A: Sí. Los seis roles ven los totales (duras, blandas sin justificar y total), sin el detalle de cada una. El enlace al panel solo se muestra a quien puede abrirlo (Administrador, Responsable de consolidación y Vicerrector).
- Q: Tras un rechazo en firma, ¿hasta cuándo muestra la sección de firmas quién rechazó, cuándo y en qué paso? → A: Mientras la versión nueva no tenga documento para firmar. Cuando el distributivo vuelve a CONGELADO_EN_FIRMA, se ve la cadena nueva y el rechazo queda solo en el historial del flujo.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver de un vistazo en qué va el distributivo del periodo (Priority: P1)

Como Vicerrector académico, abro «Estado del periodo», elijo el periodo y veo en qué etapa está su distributivo, con su versión y su plazo, y cómo está el parcial de cada carrera, para saber en qué va sin preguntar.

**Why this priority**: es el primer dato del issue («el estado del distributivo») y el que da sentido a los demás.

**Independent Test**: con un periodo cuyo distributivo está en EN_CONSOLIDACION, con una carrera enviada y otra devuelta, abrir «Estado del periodo» con `vicerrectorado.demo`: se ven la etapa, la versión, el plazo y cuántas carreras hay en cada estado, con el nombre de cada una.

**Acceptance Scenarios**:

1. **Dado** un periodo con su distributivo en una etapa, **cuando** abro la vista y elijo ese periodo, **entonces** veo el nombre de la etapa, la versión vigente, el plazo de la etapa (a tiempo, vence hoy o vencido, con su fecha límite) y el estado del periodo académico.
2. **Dado** un periodo con parciales de carrera en elaboración, enviados y devueltos, **cuando** abro la vista, **entonces** veo cuántas carreras hay en cada estado y cuáles son, con su nombre.
3. **Dado** un periodo sin distributivo, **cuando** lo elijo, **entonces** la vista dice que el periodo todavía no tiene distributivo, sin error, y no muestra firmas ni inconsistencias.
4. **Dado** el distributivo publicado, **cuando** abro la vista, **entonces** veo que está publicado, con la versión publicada y su fecha.

---

### User Story 2 - Ver qué firmas faltan y quién las tiene en su turno (Priority: P1)

Como Vicerrector académico, en la misma vista veo la cadena de firmas del distributivo: qué pasos están firmados, cuál está en turno y cuáles faltan, para saber a quién hay que recordarle que firme.

**Why this priority**: es el escenario del issue y la mitigación de R-08 y H-06: una firma detenida es lo que más demora el periodo.

**Independent Test**: con el distributivo en CONGELADO_EN_FIRMA y F1 firmada, abrir la vista: F1 aparece firmada con quién y cuándo, F2 en turno y F3 pendiente; el total dice «2 firmas pendientes».

**Acceptance Scenarios**:

1. **Dado** el distributivo en CONGELADO_EN_FIRMA con F1 firmada, **cuando** abro la vista, **entonces** veo F1 firmada (con quién y cuándo), F2 en turno, F3 pendiente y que faltan 2 firmas.
2. **Dado** el distributivo antes de la firma (de BORRADOR_CARRERA a EN_REVISION_VRA) y sin un rechazo previo, **cuando** abro la vista, **entonces** la sección de firmas dice que todavía no hay documento para firmar.
3. **Dado** un rechazo en firma, **cuando** abro la vista, **entonces** veo qué paso rechazó, quién y cuándo, y que el distributivo volvió a la revisión, en lugar de firmas pendientes.
4. **Dado** que, después del rechazo, el distributivo vuelve a CONGELADO_EN_FIRMA con su versión nueva, **cuando** abro la vista, **entonces** veo la cadena nueva, sin el rechazo anterior.
5. **Dado** que la generación del documento firmable falló, **cuando** abro la vista, **entonces** veo que el documento no se pudo generar, para que alguien lo genere otra vez.

---

### User Story 3 - Ver cuántas inconsistencias quedan abiertas (Priority: P1)

Como Vicerrector académico, en la misma vista veo cuántas inconsistencias están abiertas, duras y blandas sin justificar, con un enlace al panel, para saber si el consolidado puede pasar a revisión o aprobarse.

**Why this priority**: es el tercer dato del issue; las inconsistencias abiertas impiden enviar a revisión y aprobar (MD-07).

**Independent Test**: con un consolidado con 2 duras y 3 blandas sin justificar, abrir la vista: dice «5 inconsistencias abiertas: 2 duras y 3 blandas sin justificar», y el enlace lleva al panel de ese periodo.

**Acceptance Scenarios**:

1. **Dado** un consolidado con inconsistencias duras y blandas sin justificar, **cuando** abro la vista, **entonces** veo cuántas hay de cada clase y el total, con un enlace al panel de inconsistencias del periodo.
2. **Dado** el Rector, que no abre el panel, **cuando** abre la vista, **entonces** ve los mismos totales, sin el enlace al panel.
3. **Dado** un consolidado sin inconsistencias abiertas, **cuando** abro la vista, **entonces** dice que no hay inconsistencias abiertas.
4. **Dado** un periodo cuyo distributivo todavía está en las carreras (BORRADOR_CARRERA), **cuando** abro la vista, **entonces** veo las inconsistencias abiertas de la versión vigente, las mismas que muestra el panel en ese momento.

---

### User Story 4 - Solo quien lee el distributivo de toda la institución (Priority: P2)

Como institución, quiero que la vista la vean solo los roles que ya leen el distributivo de toda la institución, para no mostrar el estado de todas las carreras a quien solo lee la suya.

**Why this priority**: protege la regla de D-16 sin agregar permisos nuevos; la vista no da acceso a nada que esos roles no lean ya.

**Independent Test**: con `coordinacion.demo` (lee solo su carrera) la opción no aparece en el menú y la dirección responde que no tiene permiso; con `vicerrectorado.demo`, `rectorado.demo` y `consolidacion.demo` la vista se abre.

**Acceptance Scenarios**:

1. **Dado** un usuario con lectura del distributivo de toda la institución, **cuando** entra, **entonces** ve «Estado del periodo» en el menú y la vista se abre.
2. **Dado** un usuario que solo lee su carrera o que no lee el distributivo (Coordinador de carrera, Gestor de unidad, Talento Humano, Docente), **cuando** entra, **entonces** no ve la opción, y si abre la dirección, recibe el aviso de que no tiene permiso.

### Edge Cases

- **Un proceso que no responde.** Si no se puede leer una de las partes (las firmas o las inconsistencias), la vista muestra las demás y, en esa sección, un aviso de que no se pudo cargar, sin inventar ceros.
- **El periodo cerrado.** La vista se abre igual, en solo lectura como siempre, con el estado del periodo académico «Cerrado».
- **Una reforma en curso (D-113).** Mientras se prepara la reforma, la vista muestra la etapa y la versión de la reforma, y dice que la versión publicada sigue vigente hasta que se publique la nueva. Las firmas y las inconsistencias son las de la versión de la reforma.
- **La versión nueva tras un rechazo en firma (D-106).** Las firmas que se muestran son las de la versión vigente; las de la versión anulada no cuentan como pendientes.
- **El firmante sin certificado (H-06).** El paso queda en turno sin fecha: se ve como firma pendiente, con el plazo de la etapa vencido si ya pasó.
- **Un periodo sin configuración de firmantes.** Si la cadena todavía no tiene firmantes, la sección lo dice en lugar de mostrar pasos vacíos.
- **Datos que cambian mientras se mira.** La vista muestra lo que había al abrirla o al cambiar de periodo, con la hora de la consulta; para ver cambios, se recarga.
- **Sin periodos.** Sin ningún periodo académico, la vista lo dice y no muestra el selector.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema DEBE ofrecer una vista «Estado del periodo», de solo lectura, con un selector de periodo académico. Por omisión elige el periodo con el mismo criterio que las demás pantallas con selector: el de la dirección (`?periodo=`) si existe; si no, el más reciente en Planificación; y si no hay, el más reciente.
- **FR-002**: La vista DEBE mostrar, del periodo elegido, su estado académico (Planificación, En aprobación, Vigente o Cerrado) y, si tiene distributivo, el nombre de la etapa actual, la versión vigente y el plazo de la etapa (a tiempo, vence hoy o vencido, con su fecha límite), tal como los da el flujo del distributivo (D-114).
- **FR-003**: La vista DEBE mostrar el estado del parcial de cada carrera (en elaboración, enviado o devuelto), con cuántas carreras hay en cada estado y el nombre de cada carrera.
- **FR-004**: La vista DEBE mostrar la cadena de firmas de la versión vigente: cada paso con su rótulo, su firmante esperado y su estado (firmado, en turno, pendiente o rechazado), con quién y cuándo firmó cada paso firmado, y el total de firmas pendientes (en turno más pendientes).
- **FR-005**: Antes de que exista el documento firmable, la sección de firmas DEBE decir que todavía no hay documento para firmar. Si la generación del documento falló, DEBE decirlo. Si hubo un rechazo en firma y la versión nueva todavía no tiene documento para firmar, DEBE mostrar el paso que rechazó, quién y cuándo; cuando la versión nueva llega a la firma, DEBE mostrar solo su cadena.
- **FR-006**: La vista DEBE mostrar cuántas inconsistencias están abiertas en la versión vigente del distributivo, evaluadas como las evalúa el panel de inconsistencias al abrirlo (F10-H01): las duras, las blandas sin justificar y el total, con un enlace al panel de ese periodo. Los seis roles de FR-007 ven los totales, nunca el detalle de cada inconsistencia; el enlace solo se muestra a quien puede abrir el panel. Sin distributivo, la sección no se muestra.
- **FR-007**: La vista DEBE estar disponible solo para los roles con lectura del distributivo de toda la institución en la matriz D-16 (Administrador, Responsable de consolidación, Vicerrector, Rector, Miembro del OCS y Secretaría general). Los demás no ven la opción en el menú, y la consulta les responde que no tienen permiso.
- **FR-008**: Si una de las secciones no se puede leer, la vista DEBE mostrar las demás y, en esa sección, un aviso de que no se pudo cargar. Nunca DEBE mostrar un cero ni un «sin pendientes» que no venga de los datos.
- **FR-009**: La vista DEBE decir a qué hora se consultaron los datos y permitir actualizarlos sin recargar la página.
- **FR-010**: La vista NO DEBE cambiar nada: no ofrece acciones sobre el distributivo, las firmas ni las inconsistencias, y no deja entradas en la bitácora. Solo enlaza a las pantallas donde se actúa.
- **FR-011**: Los estados DEBEN decirse con texto, no solo con color, y la vista DEBE poder usarse completa con el teclado y con un lector de pantalla.

### Key Entities

- **Estado del periodo**: la vista de un periodo en un momento. Junta el estado académico del periodo (que la vista toma de la lista de periodos), la etapa del distributivo con su versión y su plazo, el estado de cada parcial de carrera, la cadena de firmas de la versión vigente y las inconsistencias abiertas. No se guarda: se arma al consultarla con los datos de los servicios dueños.
- **Paso de la cadena de firmas**: el rótulo (F1, F2, F3), el firmante esperado, el estado (firmado, en turno, pendiente o rechazado) y, si firmó, quién y cuándo. Es de Firma.
- **Resumen de inconsistencias**: las duras y las blandas sin justificar de la versión vigente del distributivo. Es de Generación.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El Vicerrector sabe en qué etapa está el distributivo, cuántas firmas faltan y cuántas inconsistencias están abiertas en menos de 30 segundos desde que abre la vista, sin abrir otra pantalla.
- **SC-002**: En el escenario del issue (CONGELADO_EN_FIRMA con F1 firmada), la vista muestra F2 y F3 pendientes y el número de inconsistencias abiertas igual al del panel de inconsistencias, en el 100 % de las pruebas.
- **SC-003**: Los números de la vista coinciden con los de sus pantallas de origen (la tarjeta del flujo, el documento firmable y el panel) en el 100 % de los casos probados.
- **SC-004**: El 100 % de los roles de la matriz D-16 sin lectura del distributivo de toda la institución no ven la opción y reciben el aviso de permiso; los seis que la tienen la abren.
- **SC-005**: Con un proceso detenido, la vista se abre igual y muestra el aviso solo en la sección afectada.
- **SC-006**: La vista y el selector de periodo no tienen fallas de accesibilidad WCAG 2.1 AA en la revisión automática.

## Assumptions

- **Un distributivo por periodo.** Cada periodo tiene a lo sumo un distributivo con sus versiones. «Los distributivos por estado» de la historia son la etapa del distributivo del periodo elegido y el estado del parcial de cada carrera (decidido por el autor: la vista es de un periodo, sin una tabla de todos los periodos).
- **Sin permiso nuevo.** La vista usa la lectura del distributivo de toda la institución que ya da D-16; no hace falta una decisión nueva de permisos.
- **Sin datos propios.** El Dashboard no guarda nada: consulta a los servicios dueños (Académico, Validación OCS, Firma y Generación) en el momento. El esquema del Dashboard sigue vacío.
- **Sin actualización automática.** Los datos se ven al abrir y al pedir «Actualizar»; las notificaciones (F16-H01) siguen siendo el aviso en vivo.
- **Fuera de alcance.** Los gráficos con filtros (RF-49), el mapa de calor (RF-50), las alertas de plazo (RF-54) y una tabla para comparar periodos entre sí.
- **El menú.** La opción «Estado del periodo» va en el menú del marco junto a las del distributivo; la pantalla de Inicio no cambia.
